package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.os.Environment;
import android.text.TextUtils;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Constants;
import com.lrqibazc.apkexport.model.AppInfo;
import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Names and writes exported APK files. */
public final class ExportUtil {
	private ExportUtil() {
	}

	public static String getRealFileName(AppInfo item,int sqNum,String rule) {
		return formatName(item, sqNum, rule, Calendar.getInstance());
	}

	static String formatName(AppInfo item, int sqNum, String rule, Calendar time) {
		String result = rule;
		result = result.replace(Constants.FONT_APP_NAME,EnvironmentUtil.removeIllegalFileNameCharacters(item.getLabel()));
		result = result.replace(Constants.FONT_APP_PACKAGE_NAME,item.getPkgName());
		result = result.replace(Constants.FONT_APP_VERSIONCODE,String.valueOf(item.getVersionCode()));
		result = result.replace(Constants.FONT_APP_VERSIONNAME,item.getVersionName() == null || item.getVersionName().trim().isEmpty()
				? "Unknown" : EnvironmentUtil.removeIllegalFileNameCharacters(item.getVersionName()));
		result = result.replace(Constants.FONT_YEAR,EnvironmentUtil.getTimeValue(time, Calendar.YEAR));
		result = result.replace(Constants.FONT_MONTH,EnvironmentUtil.getTimeValue(time, Calendar.MONTH));
		result = result.replace(Constants.FONT_DAY_OF_MONTH,EnvironmentUtil.getTimeValue(time, Calendar.DAY_OF_MONTH));
		result = result.replace(Constants.FONT_HOUR_OF_DAY,EnvironmentUtil.getTimeValue(time, Calendar.HOUR_OF_DAY));
		result = result.replace(Constants.FONT_MINUTE,EnvironmentUtil.getTimeValue(time, Calendar.MINUTE));
		result = result.replace(Constants.FONT_SECOND,EnvironmentUtil.getTimeValue(time, Calendar.SECOND));
		if (result.contains(Constants.FONT_AUTO_SEQUENCE_NUMBER)) {
			result = result.replace(Constants.FONT_AUTO_SEQUENCE_NUMBER,String.valueOf(sqNum));
		}
		return result;
	}

	//██ 导出是否成功 ██ 及文件名
	public static boolean exportApk(Context c,String fileNameRule,String dir,AppInfo info,int i) {
		if (TextUtils.isEmpty(info.getSourceDir())) {
			return false;
		}
		return exportApp(c,info,Environment.getExternalStorageDirectory().toString() + dir,getRealFileName(info,i,fileNameRule));
	}

	/** Returns whether an app needs more than its base APK to install. */
	public static boolean isSplit(AppInfo info) {
		return info.getSplitSourceDirs() != null && info.getSplitSourceDirs().length > 0;
	}

	public static String packageSummary(Context context, String[] splits, long bytes) {
		String size = SettingUtil.getFormatSize(bytes);
		return splits == null || splits.length == 0 ? context.getString(R.string.apk_single_info, size)
				: context.getResources().getQuantityString(R.plurals.apk_split_info, splits.length, splits.length, size);
	}

	/** Returns the combined size of an app's base and split APKs. */
	public static long totalApkSize(String basePath,String[] splitPaths) {
		long total = new File(basePath).length();
		if (splitPaths != null) {
			for (String split : splitPaths) {
				total += new File(split).length();
			}
		}
		return total;
	}

	/** Saves an app to a folder: a plain APK if that's all it needs, otherwise a bundle with all of its splits. */
	public static boolean exportApp(Context c,AppInfo info,String destDir,String fileName) {
		if (!isSplit(info)) {
			return FileUtil.copyFile(c,new File(info.getSourceDir()),destDir,fileName);
		}
		try {
			File dest = FileUtil.makeFilePath(destDir, FileNames.toSafeFileName(fileName), ApkBundle.EXTENSION);
			return ApkBundle.writeReserved(info.getSourceDir(), info.getSplitSourceDirs(), dest);
		} catch (java.io.IOException | SecurityException failed) {
			return false;
		}
	}

	public static File shareCache(Context context) {
		return new File(context.getCacheDir(), "shared");
	}

	/** Keep files available to the receiving activity after the chooser returns. */
	public static void pruneShareCache(File cache) {
		File[] entries = cache.listFiles();
		if (entries == null) {
			return;
		}
		long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1);
		for (File entry : entries) {
			if (entry.isDirectory() && entry.lastModified() < cutoff) {
				FileUtil.deleteFolder(entry);
			}
		}
	}

	/** Build a separate batch for each request. Never hand off a partial list. Run on a worker thread. */
	public static List<File> prepareForSharing(List<AppInfo> apps, File cache, String rule) {
		File batch = new File(cache, UUID.randomUUID().toString());
		List<File> files = new ArrayList<>();
		for (int i = 0; i < apps.size(); i++) {
			AppInfo app = apps.get(i);
			String name = getRealFileName(app, i + 1, rule);
			String path = fileForSharing(app, batch.getPath(), name);
			if (path == null) {
				FileUtil.deleteFolder(batch);
				return Collections.emptyList();
			}
			files.add(new File(path));
		}
		return files;
	}

	/** Handles equal labels and repeated naming rules within one batch. */
	static synchronized String fileForSharing(AppInfo app, String cacheDir, String fileName) {
		String source = app.getSourceDir();
		File dir = new File(cacheDir);
		if (source == null || !new File(source).isFile() || (!dir.isDirectory() && !dir.mkdirs())) {
			return null;
		}
		boolean split = isSplit(app);
		try {
			File dest = FileUtil.makeFilePath(cacheDir, FileNames.toSafeFileName(fileName),
					split ? ApkBundle.EXTENSION : ".apk");
			boolean success = split ? ApkBundle.writeReserved(source, app.getSplitSourceDirs(), dest)
					: FileUtil.copyContents(new File(source), dest);
			return success ? dest.getPath() : null;
		} catch (java.io.IOException | SecurityException failed) {
			return null;
		}
	}

	public static File cacheForInstaller(Context context, File file) {
		File batch = new File(shareCache(context), UUID.randomUUID().toString());
		File target = new File(batch, file.getName());
		if (batch.mkdirs() && FileUtil.copyContents(file, target)) {
			return target;
		}
		batch.delete();
		return null;
	}
}
