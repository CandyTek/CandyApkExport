package com.lrqibazc.apkexport.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/**
 * 数据存储工具类，专门存放持续（整个APP生命周期的）数据
 * @must
 * <br> 1.将fileRootPath中的包名（这里是zblibrary.demo）改为你的应用包名
 * <br> 2.在Application中调用init方法
 */
public class DataKeeper {
	private static final String TAG = "DataKeeper";	// 是否 已经获得了本应用的 PackgeInfo			// 本应用的 PackgeInfo
	/** 不能实例化*/
	private DataKeeper() {}
	@SuppressLint("StaticFieldLeak")
	private static Context context;

	/** 初始化*/
	public static void init(Context context1) {
		context = context1;
	}

	public static final Handler mHandler = new Handler(Looper.getMainLooper());
}
