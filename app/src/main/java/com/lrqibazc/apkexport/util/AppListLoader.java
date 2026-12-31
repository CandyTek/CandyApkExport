package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.content.ContentValues;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import com.lrqibazc.apkexport.data.DatabaseHelper;
import com.lrqibazc.apkexport.model.AppInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;


/** The caller owns the helper. Return fully populated rows so sorting and search see one snapshot. */
public final class AppListLoader {
	public interface IconRequest {
		void load(AppInfo row, ApplicationInfo application);
	}

	private final PackageManager pm;
	private final List<PackageInfo> packages;
	private final SQLiteDatabase db;
	private final long updateTime, now = System.currentTimeMillis();
	private final HashMap<String, String> labels = new HashMap<>();
	private final HashSet<String> hidden = new HashSet<>();
	private final boolean installTime = SettingUtil.showInstallTime();
	private final ListTimeFormatter dates;

	public static List<AppInfo> load(Context context, DatabaseHelper helper, long updateTime) {
		return new AppListLoader(context, helper, updateTime).readAll(null);
	}

	public AppListLoader(Context context, DatabaseHelper helper, long updateTime) {
		this.updateTime = updateTime;
		pm = context.getPackageManager();
		packages = pm.getInstalledPackages(0);
		dates = ListTimeFormatter.forApps(context.getResources(), SettingUtil.isUseSmartTime);
		db = helper.getWritableDatabase();
		try (Cursor cursor = db.rawQuery("SELECT PkgName, AppName FROM appinfo", null)) {
			while (cursor.moveToNext()) labels.put(cursor.getString(0), cursor.getString(1));
		}
		try (Cursor cursor = db.rawQuery("SELECT PkgHide FROM hideinfo", null)) {
			while (cursor.moveToNext()) hidden.add(cursor.getString(0));
		}
	}

	public int packageCount() {
		return packages.size();
	}

	/** Do not wait for a list row or a frame callback to start reading an app. */
	public List<AppInfo> readAll(IconRequest icons) {
		List<FutureTask<AppInfo>> tasks = new ArrayList<>(packages.size());
		for (PackageInfo pkg : packages) {
			if (pkg.applicationInfo == null || pkg.applicationInfo.sourceDir == null || !hidden.add(pkg.packageName)) continue;
			String cached = pkg.lastUpdateTime > updateTime ? null : labels.get(pkg.packageName);
			tasks.add(new FutureTask<>(() -> read(pkg, cached, icons)));
		}

		// Bound concurrent resource decoding. The caller helps from the other end of the
		// queue. FutureTask.run guarantees each package is handled exactly once.
		int helpers = Math.min(3, Runtime.getRuntime().availableProcessors() - 1);
		ExecutorService workers = helpers > 0 && tasks.size() > 8 ? Executors.newFixedThreadPool(helpers) : null;
		List<AppInfo> rows = new ArrayList<>(tasks.size());
		List<AppInfo> changed = new ArrayList<>();
		try {
			if (workers != null) for (FutureTask<AppInfo> task : tasks) workers.execute(task);
			for (int index = tasks.size() - 1; index >= 0; index--) {
				checkCanceled();
				tasks.get(index).run();
			}
			// Keep package order stable and confine date formatting and SQLite to the caller.
			for (FutureTask<AppInfo> task : tasks) {
				AppInfo row = task.get();
				if (row == null) continue;
				row.setTimeStr(dates.format(now, installTime ? row.getInstallTime() : row.getUpdateTime()));
				rows.add(row);
				if (!row.getLabel().equals(labels.remove(row.getPkgName()))) changed.add(row);
			}
		} catch (InterruptedException canceled) {
			Thread.currentThread().interrupt();
			throw new CancellationException();
		} catch (ExecutionException failed) {
			if (failed.getCause() instanceof Error) throw (Error) failed.getCause();
			throw new IllegalStateException(failed.getCause());
		} finally {
			if (workers != null) workers.shutdownNow();
		}
		checkCanceled();
		if (changed.isEmpty() && labels.isEmpty()) return rows;
		db.beginTransaction();
		try {
			for (AppInfo row : changed) {
				checkCanceled();
				ContentValues values = new ContentValues();
				values.put("AppName", row.getLabel());
				values.put("PkgName", row.getPkgName());
				db.insertWithOnConflict("appinfo", null, values, SQLiteDatabase.CONFLICT_REPLACE);
			}
			for (String pkg : labels.keySet()) db.delete("appinfo", "PkgName = ?", new String[]{pkg});
			checkCanceled();
			db.setTransactionSuccessful();
		} finally {
			db.endTransaction();
		}
		return rows;
	}

	private AppInfo read(PackageInfo pkg, String cached, IconRequest icons) {
		checkCanceled();
		ApplicationInfo info = pkg.applicationInfo;
		AppInfo row = new AppInfo();
		try {
			row.setLabel(cached == null ? pm.getApplicationLabel(info).toString() : cached);
			row.setInstaller(pm.getInstallerPackageName(pkg.packageName));
			// Enabled apps cannot be frozen. Avoid a separate binder call for each of them.
			row.setFrozenApp(!info.enabled && pm.getApplicationEnabledSetting(pkg.packageName)
					== PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER);
		} catch (IllegalArgumentException removedDuringScan) {
			return null;
		}
		row.setPkgName(pkg.packageName);
		row.setLabelPinyin(Han2Pin.getSelling(row.getLabel()));
		row.setSystemApp((ApplicationInfo.FLAG_SYSTEM & info.flags) != 0);
		row.setTargetSdk(info.targetSdkVersion);
		if (Build.VERSION.SDK_INT >= 24) row.setMinSdk(info.minSdkVersion);
		row.setSourceDir(info.sourceDir);
		String[] parts = info.sourceDir.split("/", 4);
		row.setTwoFolderPath(parts.length >= 3 ? "/" + parts[1] + "/" + parts[2] : info.sourceDir);
		row.setSplitSourceDirs(info.splitSourceDirs);
		row.setSize(ExportUtil.totalApkSize(info.sourceDir, info.splitSourceDirs));
		row.setSizeStr(SettingUtil.getFormatSize(row.getSize()));
		row.setInstallTime(pkg.firstInstallTime);
		row.setUpdateTime(pkg.lastUpdateTime);
		row.setVersionStr((pkg.versionName == null ? "" : pkg.versionName) + "(" + pkg.versionCode + ")");
		row.setVersionCode(pkg.versionCode);
		row.setVersionName(pkg.versionName);
		if (icons != null) icons.load(row, info);
		return row;
	}

	private static void checkCanceled() {
		if (Thread.currentThread().isInterrupted()) throw new CancellationException();
	}
}
