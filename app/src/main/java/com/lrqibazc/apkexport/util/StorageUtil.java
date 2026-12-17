package com.lrqibazc.apkexport.util;

import android.os.Environment;

import androidx.annotation.NonNull;

public class StorageUtil {
	/**
	 * 获取外部存储主路径
	 */
	public static @NonNull String getMainExternalStoragePath(){
		try{
			return Environment.getExternalStorageDirectory().getAbsolutePath();
		}catch (Exception e){android.util.Log.w("StorageUtil", e.getClass().getSimpleName());}
		return "";
	}
}
