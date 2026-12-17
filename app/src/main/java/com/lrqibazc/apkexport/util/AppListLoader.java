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


/** The caller owns the helper. Return fully populated rows so sorting and search see one snapshot. */
public final class AppListLoader {
	private AppListLoader() {}

	public static List<AppInfo> load(Context context, DatabaseHelper helper, long updateTime) {
		PackageManager pm = context.getPackageManager();
		List<PackageInfo> packages = pm.getInstalledPackages(0);
		SQLiteDatabase db = helper.getWritableDatabase();
		HashMap<String, String> labels = new HashMap<>();
		HashSet<String> hidden = new HashSet<>();
		try (Cursor cursor = db.rawQuery("SELECT PkgName, AppName FROM appinfo", null)) {
			while (cursor.moveToNext()) labels.put(cursor.getString(0), cursor.getString(1));
		}
		try (Cursor cursor = db.rawQuery("SELECT PkgHide FROM hideinfo", null)) {
			while (cursor.moveToNext()) hidden.add(cursor.getString(0));
		}
		List<AppInfo> rows = new ArrayList<>();
		List<AppInfo> changed = new ArrayList<>();
		boolean installTime = SettingUtil.showInstallTime();
		ListTimeFormatter dates = ListTimeFormatter.forApps(context.getResources(), SettingUtil.isUseSmartTime);
		long now = System.currentTimeMillis();
		for (PackageInfo pkg : packages) {
			checkCanceled();
			ApplicationInfo info = pkg.applicationInfo;
			if (info == null || info.sourceDir == null || !hidden.add(pkg.packageName)) continue;
			String cached = labels.remove(pkg.packageName);
			boolean refresh = cached == null || pkg.lastUpdateTime > updateTime;
			AppInfo row = new AppInfo();
			try {
				row.setLabel(refresh ? pm.getApplicationLabel(info).toString() : cached);
				row.setInstaller(pm.getInstallerPackageName(pkg.packageName));
				row.setFrozenApp(pm.getApplicationEnabledSetting(pkg.packageName)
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
			row.setVersionStr(pkg.versionName + "(" + pkg.versionCode + ")");
			row.setVersionCode(pkg.versionCode);
			row.setVersionName(pkg.versionName);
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
