package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.content.ContentValues;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.SystemClock;
import com.lrqibazc.apkexport.data.DatabaseHelper;
import com.lrqibazc.apkexport.model.AppInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CancellationException;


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
	private final List<AppInfo> rows = new ArrayList<>();
	private final List<AppInfo> changed = new ArrayList<>();
	private final boolean installTime = SettingUtil.showInstallTime();
	private final ListTimeFormatter dates;
	private int next;

	public static List<AppInfo> load(Context context, DatabaseHelper helper, long updateTime) {
		return new AppListLoader(context, helper, updateTime).readUntil(Long.MAX_VALUE, null);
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

	/** A short main-thread slice may return null. Never keep a transaction open between slices. */
	public List<AppInfo> readUntil(long deadline, IconRequest icons) {
		while (next < packages.size()) {
			if (deadline != Long.MAX_VALUE && SystemClock.uptimeMillis() >= deadline) return null;
			PackageInfo pkg = packages.get(next++);
			checkCanceled();
			ApplicationInfo info = pkg.applicationInfo;
			if (info == null || info.sourceDir == null || !hidden.add(pkg.packageName)) continue;
			String cached = labels.remove(pkg.packageName);
			boolean refresh = cached == null || pkg.lastUpdateTime > updateTime;
			AppInfo row = new AppInfo();
			try {
				row.setLabel(refresh ? pm.getApplicationLabel(info).toString() : cached);
				row.setInstaller(pm.getInstallerPackageName(pkg.packageName));
				// Enabled apps cannot be frozen. Avoid a separate binder call for each of them.
				row.setFrozenApp(!info.enabled && pm.getApplicationEnabledSetting(pkg.packageName)
						== PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER);
			} catch (IllegalArgumentException removedDuringScan) {
				continue;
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
			row.setTimeStr(dates.format(now, installTime ? pkg.firstInstallTime : pkg.lastUpdateTime));
			row.setVersionStr((pkg.versionName == null ? "" : pkg.versionName) + "(" + pkg.versionCode + ")");
			row.setVersionCode(pkg.versionCode);
			row.setVersionName(pkg.versionName);
			if (icons != null) icons.load(row, info);
			rows.add(row);
			if (refresh) changed.add(row);
		}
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

	private static void checkCanceled() {
		if (Thread.currentThread().isInterrupted()) throw new CancellationException();
	}
}
