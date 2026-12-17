package com.lrqibazc.apkexport.common;

import com.lrqibazc.apkexport.util.BackgroundWork;

import com.lrqibazc.apkexport.R;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.ShowToast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Global {
	private Global() {}

	/**
	 * 执行分享应用操作
	 */
	public static void shareCertainFiles(@NonNull Context context, @NonNull List<Uri>uris, @NonNull String title){
		if(uris.size()==0)return;
		Intent intent=new Intent();
		intent.setType("application/*");
		if(uris.size()>1){
			intent.setAction(Intent.ACTION_SEND_MULTIPLE);
			intent.putExtra(Intent.EXTRA_STREAM, new ArrayList<>(uris));
		}else{
			intent.setAction(Intent.ACTION_SEND);
			intent.putExtra(Intent.EXTRA_STREAM,uris.get(0));
		}
		intent.putExtra(Intent.EXTRA_SUBJECT, title);
		intent.putExtra(Intent.EXTRA_TEXT, title);
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		ClipData data = ClipData.newRawUri(title, uris.get(0));
		for (int i = 1; i < uris.size(); i++) {
			data.addItem(new ClipData.Item(uris.get(i)));
		}
		intent.setClipData(data);
		intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		try{
			context.startActivity(Intent.createChooser(intent,title));
		}catch (Exception e){
			android.util.Log.w("Global", e.getClass().getSimpleName());
			ShowToast.toast(context, context.getString(R.string.share_failed));
		}
	}

	/**
	 * 通过系统分享接口分享本应用
	 */
	public static void shareThisApp(@NonNull Activity activity) {
		ApplicationInfo application = activity.getApplicationInfo();
		AppInfo app = new AppInfo();
		app.setLabel(activity.getString(R.string.share_title));
		app.setPkgName(activity.getPackageName());
		app.setSourceDir(application.sourceDir);
		app.setSplitSourceDirs(application.splitSourceDirs);
		File cache = ExportUtil.shareCache(activity);
		BackgroundWork.submit(activity,
				() -> ExportUtil.prepareForSharing(Collections.singletonList(app), cache, "?P"),
				(screen, files) -> {
					if (files.isEmpty()) {
						ShowToast.toast(screen, screen.getString(R.string.share_prepare_failed));
						return;
					}
					Uri uri = AppUtil.shareUri(screen, files.get(0));
					shareCertainFiles(screen, Collections.singletonList(uri), screen.getString(R.string.share_title));
				});
	}
}
