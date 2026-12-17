package com.lrqibazc.apkexport;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.lrqibazc.apkexport.util.DataKeeper;
import com.lrqibazc.apkexport.util.SettingUtil;

public class MyApplication extends Application {
	private static Application instance;
	public static Application getInstance() {
		return instance;
	}

	@Override
	public void onCreate() {
		super.onCreate();
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationChannel mChannel = new NotificationChannel("0",getString(R.string.status_channel),NotificationManager.IMPORTANCE_LOW);
			((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(mChannel);
		}

		instance = this;
		DataKeeper.init(instance);
		SettingUtil.init(instance);
		AppUpdates.init(this);
	}
}
