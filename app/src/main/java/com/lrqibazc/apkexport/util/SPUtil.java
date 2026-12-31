package com.lrqibazc.apkexport.util;

import com.lrqibazc.apkexport.R;

import com.lrqibazc.apkexport.common.Constants;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;

public class SPUtil {
	public static String getDisplayingExportPath(@NonNull Context context) {
		if (getIsSaved2ExternalStorage(context)) {
			String segment = getSaveSegment(context);
			if (segment == null) segment = "";
			return context.getString(R.string.external_folder, segment);
		} else return getInternalSavePath(context);
	}

	//获取当前应用导出的内置主路径, 最后没有文件分隔符，例如 /storage/emulated/0
	public static String getInternalSavePath(@NonNull Context context) {
		return StorageUtil.getMainExternalStoragePath() + exportFolder(context);
	}

	public static String exportFolder(Context context) {
		return PreferenceValues.folder(stringValue(context, "User_MainFolder"));
	}

	private static String stringValue(Context context, String key) {
		try {
			return getGlobalSharedPreferences(context).getString(key, null);
		} catch (ClassCastException invalidType) {
			return null;
		}
	}

	public static boolean allowWebUploads(Context context) {
		SharedPreferences prefs = getGlobalSharedPreferences(context);
		if (!prefs.contains("webUploadEnabled")) return booleanValue(context, "allowUpload", true);
		return booleanValue(context, "webUploadEnabled", false);
	}

	public static boolean useWebCode(Context context) {
		return booleanValue(context, "webCodeEnabled", true);
	}

	public static File webFolder(Context context) {
		SharedPreferences prefs = getGlobalSharedPreferences(context);
		if (!prefs.contains("webFolder")) return Environment.getExternalStorageDirectory();
		// A missing or invalid custom folder must never broaden the share to all storage.
		String path = stringValue(context, "webFolder");
		return new File(path == null ? "" : path);
	}

	public static boolean allowRangeDownloads(Context context) {
		return booleanValue(context, "multiThread", false);
	}

	private static boolean booleanValue(@NonNull Context context, String key, boolean fallback) {
		try {
			return getGlobalSharedPreferences(context).getBoolean(key, fallback);
		} catch (ClassCastException invalidType) {
			return fallback;
		}
	}

	public static int webPort(Context context, boolean loopback) {
		return PreferenceValues.port(stringValue(context, "serverPort"), 8080, loopback);
	}

	public static SharedPreferences getGlobalSharedPreferences(@NonNull Context context) {
		return PreferenceManager.getDefaultSharedPreferences(context);
	}

	/**
	 * 判断是否存储到了外置设备上
	 *
	 * @return true-存储到了外置存储上
	 */
	public static boolean getIsSaved2ExternalStorage(@NonNull Context context) {
		return booleanValue(context, Constants.PREF_STORAGE_PATH_EXTERNAL, Constants.PREF_STORAGE_PATH_EXTERNAL_DEFAULT);
	}

	// 获取外置存储的uri值
	public static String getExternalStorageUri(@NonNull Context context) {
		String uri = stringValue(context, Constants.PREF_SAVE_PATH_URI);
		return uri == null ? "" : uri;
	}

	// 获取存储到外置存储的路径片段
	public static @Nullable
	String getSaveSegment(@NonNull Context context) {
		String value = stringValue(context, Constants.PREF_SAVE_PATH_SEGMENT);
		if (TextUtils.isEmpty(value)) return null;
		return value;
	}

	// 发送/接收 端口号，默认6565
	public static int getPortNumber(@NonNull Context context) {
		return PreferenceValues.port(stringValue(context, Constants.PREF_NET_PORT),
				Integer.parseInt(Constants.PREF_NET_PORT_DEFAULT2), false);
	}

	// 获取设备名称
	public static String getDeviceName(@NonNull Context context) {
		try {
			return getGlobalSharedPreferences(context)
					.getString(Constants.PREF_DEVICE_NAME, Build.BRAND);
		} catch (Exception e) {
			android.util.Log.w("SPUtil", e.getClass().getSimpleName());
		}
		return Constants.PREF_DEVICE_NAME_DEFAULT;
	}
}
