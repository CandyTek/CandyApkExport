package com.lrqibazc.apkexport.util;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.widget.Toast;
import androidx.annotation.MainThread;
import com.lrqibazc.apkexport.MyApplication;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Constants;

/** Shared dialogs and toasts. */
public final class DialogUtil {
	private DialogUtil() {
	}


	public static void showContinueTipsDialog(Context a) {
		new AlertDialog.Builder(a)
				.setTitle(R.string.range_selection_title)
				.setMessage(R.string.range_selection_info)
				.setPositiveButton(R.string.close_dialog,null)
				.show();
	}

	public static void showPrivacyDialog(Activity c,boolean mOpenFirst_01,boolean isWatchDevice,Runnable accepted) {
		new AlertDialog.Builder(c)
				.setMessage(c.getResources().getString(R.string.app_PrivacyPolicy))
				.setPositiveButton(R.string.notice_accept,(dialog,which) -> {
					dialog.dismiss();
					SettingUtil.setPrivacyAccepted(true);
					accepted.run();
					if (mOpenFirst_01) {
						showGetPermissionMenu(c,isWatchDevice);
					}
				})
				.setOnCancelListener(dialog -> c.finish())
				.setNeutralButton(R.string.notice_decline,(dialogInterface,i) -> {
					SettingUtil.setPrivacyAccepted(false);
					c.finish();
				})
				.create()
				.show();
	}

	public static void showGetPermissionMenu(Activity activity, boolean watch) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || watch) return;
		Runnable request = () -> {
			if (activity.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
					!= PackageManager.PERMISSION_GRANTED) {
				activity.requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE,
						Manifest.permission.READ_EXTERNAL_STORAGE}, 0);
			} else if (!Constants.IS_TEST_MODE_DONT_DISPLAY_FIRSTOPEN_TIPS) {
				ShowToast.toast(activity.getString(R.string.storage_granted));
			}
		};
		if (Constants.IS_TEST_MODE_DONT_DISPLAY_FIRSTOPEN_TIPS) {
			request.run();
			return;
		}
		new AlertDialog.Builder(activity)
				.setTitle(R.string.storage_access)
				.setMessage(R.string.open_permission_tips)
				.setPositiveButton(R.string.storage_acknowledge, (dialog, which) -> request.run())
				.show();
	}

	@MainThread
	public static void toast(String s) {
		Toast.makeText(MyApplication.getInstance(),s,Toast.LENGTH_SHORT).show();
	}

	//██ 展示 导出文件夹 ██
	public static void showBackUpDirDialog(Context context,String backupFolderPath) {
		new AlertDialog.Builder(context)
				.setTitle(R.string.export_location)
				.setMessage(context.getString(R.string.internal_folder, backupFolderPath))
				.setPositiveButton(R.string.copy_button,(dialog,which) -> {
					AppUtil.copyCip(context,Environment.getExternalStorageDirectory().toString() + backupFolderPath);
					ShowToast.toast(context,context.getString(R.string.copied_value));
				})
				.create().show();
	}
}
