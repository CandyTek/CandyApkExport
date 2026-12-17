package com.lrqibazc.apkexport.common;

import com.lrqibazc.apkexport.util.StorageUtil;

import android.annotation.SuppressLint;

import java.text.SimpleDateFormat;

public class Constants {
	public static final boolean IS_TEST_MODE_DONT_DISPLAY_FIRSTOPEN_TIPS = false;
	public static final String PREF_SAVE_PATH_DEFAULT = StorageUtil.getMainExternalStoragePath()+"/备份ApkExport";
	//    // 获取本应用一定可使用的储存路径，android/data...
	//    // 获取用户输入的备份路径 设置项
	//    // 判断字符串前后有没有斜杠

	/**
	 * this preference stands for a boolean value;
	 */
	public static final String PREF_STORAGE_PATH_EXTERNAL ="save_external";
	public static final boolean PREF_STORAGE_PATH_EXTERNAL_DEFAULT =false;

	/**
	 * this stands for a String value
	 */
	public static final String PREF_SAVE_PATH_URI ="savepath_uri";
	/**
	 * this stands for a string value
	 */
	public static final String PREF_SAVE_PATH_SEGMENT ="savepath_segment";

	/**
	 * this preference stands for a string value;
	 */
	public static final String PREF_FILENAME_FONT_APK ="font_apk";
	/**
	 * this preference stands for a string value;
	 */
	public static final String PREF_FILENAME_FONT_ZIP ="font_zip";

	public static final String PREF_FILENAME_FONT_SHARE_APK ="font_share_apk";
	/**
	 * this preference stands for a int value;
	 */
	public static final String PREF_ZIP_COMPRESS_LEVEL ="zip_level";
	public static final int PREF_ZIP_COMPRESS_LEVEL_DEFAULT =-1;
	/**
	 * stands for a boolean value
	 */
	public static final String PREF_LOAD_STATIC_LOADERS ="load_static_receivers";
	public static final boolean PREF_LOAD_STATIC_LOADERS_DEFAULT =false;

	public static final String FONT_AUTO_SEQUENCE_NUMBER="?A";
	public static final String FONT_APP_NAME="?N";
	public static final String FONT_APP_PACKAGE_NAME="?P";
	public static final String FONT_APP_VERSIONCODE="?C";
	public static final String FONT_APP_VERSIONNAME="?V";
	public static final String FONT_YEAR="?Y";
	public static final String FONT_MONTH="?M";
	public static final String FONT_DAY_OF_MONTH="?D";
	public static final String FONT_HOUR_OF_DAY="?H";
	public static final String FONT_MINUTE="?I";
	public static final String FONT_SECOND="?S";

	public static final int ZIP_LEVEL_STORED=0;
	public static final int ZIP_LEVEL_LOW=1;
	public static final int ZIP_LEVEL_NORMAL=5;
	public static final int ZIP_LEVEL_HIGH=9;

	public static final String PREF_FILENAME_FONT_DEFAULT =FONT_APP_PACKAGE_NAME+"-"+FONT_APP_VERSIONCODE;
	public static final String ACTION_REFRESH_AVAILIBLE_STORAGE="com.github.ghmxr.apkextractor.refresh_storage";

	/**
	 * 绑定的端口号，1024~65535之间，int值
	 */
	public static final String PREF_NET_PORT ="port_number";
	public static final String PREF_NET_PORT_DEFAULT2 ="6565";
	/**
	 * 设备名称
	 */
	public static final String PREF_DEVICE_NAME ="device_name";
	public static final String PREF_DEVICE_NAME_DEFAULT ="MyDevice";
	@SuppressLint({"ConstantLocale","SimpleDateFormat"})
	public static final SimpleDateFormat SIMPLE_DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd　HH:mm:ss");
}
