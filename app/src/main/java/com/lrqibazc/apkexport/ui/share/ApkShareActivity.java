package com.lrqibazc.apkexport.ui.share;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.server.FileServerService;
import com.lrqibazc.apkexport.server.ServerUtils;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.util.EnvironmentUtil;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityQrcodetestBinding;
import com.lrqibazc.apkexport.util.ShowToast;

import java.util.Hashtable;

public class ApkShareActivity extends BaseActivity {
	private final Handler mHandler = new Handler(Looper.getMainLooper());

	private Intent selection;
	private boolean startRequested;
	private boolean bound;
	private FileServerService server;
	private String mStrHelpDialogMsg = "";
	private String mNowUrl = "about:blank";

	private final MyConnection conn = new MyConnection();
	private ActivityQrcodetestBinding binding;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		binding = ActivityQrcodetestBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
			binding.ivQrcodeSharingHugeIllustrations.setVisibility(View.GONE);
			binding.spaceLessAndroidM.setVisibility(View.VISIBLE);
		}

		selection = getIntent();
		startRequested = savedInstanceState == null && selection.getIntExtra("refresh1", 0) == 1;
		if (Build.VERSION.SDK_INT >= 23) {
			getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
		}
		getWindow().getDecorView().setBackgroundColor(0xff7F01E9);
		getWindow().setNavigationBarColor(0xff7F01E9);
		ThemeUtil.setActionBarHomeIndicator(this);

		// 长按按钮 复制链接
		binding.qrcodeImgbtn1.setOnLongClickListener(v -> {
			copyUrl();
			return true;
		});
		// 点击按钮 刷新二维码
		binding.qrcodeImgbtn1.setOnClickListener(v -> {
			ShowToast.toast(ApkShareActivity.this,getString(R.string.share_refreshed));
			binding.qrcodeImgbtn1.setVisibility(View.INVISIBLE);
			if (binding.fragmentStatusSwitch.isChecked()) {
				mHandler.postDelayed(this::refreshQR,100);
			}
		});
		// 开关 switch 事件
		binding.fragmentStatusSwitch.setOnClickListener(view -> {
			if (binding.fragmentStatusSwitch.isChecked()) {
				connect(true);
			} else {
				stopSharing();
			}
		});
	}

	@Override protected void onNewIntent(Intent intent) {
		super.onNewIntent(intent);
		if (intent.getIntExtra("refresh1", 0) != 1) return;
		setIntent(intent);
		selection = intent;
		disconnect();
		connect(true);
	}

	private void connect(boolean start) {
		Intent service = new Intent(this, FileServerService.class);
		if (start) {
			service.putExtras(selection);
			startService(service);
		}
		if (!bound) {
			bound = bindService(service, conn, 0);
		}
		if (bound) {
			binding.progressBar.setVisibility(View.VISIBLE);
			binding.fragmentStatusSwitch.setChecked(true);
			binding.fragmentStatusSwitch.setEnabled(false);
		} else {
			showStopped();
		}
	}

	private void showStopped() {
		binding.progressBar.setVisibility(View.INVISIBLE);
		binding.fragmentStatusSwitch.setChecked(false);
		binding.fragmentStatusSwitch.setEnabled(true);
		binding.qrcodeImgbtn1.setImageBitmap(null);
		binding.qrcodeImgbtn1.setVisibility(View.INVISIBLE);
		binding.fragmentMainIpTextview.setText(R.string.share_stopped);
		binding.shareScope.setText(R.string.share_notice);
		mNowUrl = "about:blank";
		mStrHelpDialogMsg = getString(R.string.share_notice);
	}

	private void disconnect() {
		mHandler.removeCallbacksAndMessages(null);
		if (bound) {
			unbindService(conn);
			bound = false;
		}
		server = null;
		showStopped();
	}

	private void stopSharing() {
		disconnect();
		stopService(new Intent(this, FileServerService.class));
	}

	private void updateStatus() {
		if (server == null || isFinishing() || isDestroyed()) {
			return;
		}
		String error = server.getError();
		if (!error.isEmpty()) {
			stopSharing();
			new AlertDialog.Builder(this).setTitle(R.string.share_failed)
					.setMessage(error).setPositiveButton(R.string.action_retry, (dialog, which) -> connect(true))
					.setNegativeButton(android.R.string.cancel, null).show();
			return;
		}
		String code = server.getCode();
		if (code.isEmpty()) {
			mHandler.postDelayed(this::updateStatus, 100);
			return;
		}
		binding.fragmentMainIpTextview.setText(getString(R.string.share_code, code));
		if (!binding.fragmentStatusSwitch.isEnabled()) {
			selection = server.getSelection();
			binding.progressBar.setVisibility(View.INVISIBLE);
			binding.fragmentStatusSwitch.setEnabled(true);
			binding.shareScope.setText(getString(R.string.share_scope_notice, server.getScope(), getString(R.string.share_notice)));
			refreshQR();
		}
		mHandler.postDelayed(this::updateStatus, 1000);
	}

	@Override
	protected void onStart() {
		super.onStart();
		if (startRequested || ServerUtils.isMainServiceRunning(this)) {
			connect(startRequested);
			startRequested = false;
		} else {
			showStopped();
		}
	}

	@Override
	protected void onStop() {
		disconnect();
		super.onStop();
	}

	private class MyConnection implements ServiceConnection {
		@Override
		public void onServiceConnected(ComponentName name, IBinder binder) {
			if (!bound || isFinishing() || isDestroyed()) return;
			server = ((FileServerService.mBinder) binder).getService();
			updateStatus();
		}

		@Override
		public void onServiceDisconnected(ComponentName name) {
			disconnect();
		}
	}

	//██ 刷新二维码 ██
	private void refreshQR() {
		if (server != null) {
			String ip = selection.getBooleanExtra("loopbackOnly", false) ? "127.0.0.1" : ServerUtils.getLocalIpAddress();
			if (ip.equals("0")) {
				ShowToast.toast(this,getString(R.string.no_internet));
				binding.qrcodeImgbtn1.setVisibility(View.GONE);
			} else {
				String url = "http://" + ip + ":" + server.getPort();
				mStrHelpDialogMsg = String.format(getString(R.string.server_started),url);
				mNowUrl = url;
				Hashtable<EncodeHintType,Object> hints = new Hashtable<>();
				hints.put(EncodeHintType.CHARACTER_SET,"utf-8");
				hints.put(EncodeHintType.MARGIN,0);  // 设置二维码的边距为0
				//图像数据转换，使用了矩阵转换
				try {
					int qrcodeWidth = binding.qrcodeImgbtn1.getWidth();
					int qrcodeHeight = binding.qrcodeImgbtn1.getHeight();
					if (qrcodeWidth <= 0 || qrcodeHeight <= 0) {
						qrcodeWidth = 200;
						qrcodeHeight = 200;
					}

					BitMatrix bitMatrix = new QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,qrcodeWidth,
							qrcodeHeight,hints);
					int[] pixels = new int[qrcodeWidth * qrcodeHeight];
					//下面这里按照二维码的算法，逐个生成二维码的图片，
					//两个for循环是图片横列扫描的结果
					for (int y = 0;y < qrcodeHeight;y++) {
						for (int x = 0;x < qrcodeWidth;x++) {
							if (bitMatrix.get(x,y)) {
								pixels[y * qrcodeWidth + x] = 0xff212121;
							} else {
								pixels[y * qrcodeWidth + x] = 0xffffffff;
							}
						}
					}
					//生成二维码图片的格式，使用ARGB_8888
					Bitmap bitmap = Bitmap.createBitmap(qrcodeWidth,qrcodeHeight,
							Bitmap.Config.RGB_565);
					bitmap.setPixels(pixels,0,qrcodeWidth,0,0,qrcodeWidth,
							qrcodeHeight);
					binding.qrcodeImgbtn1.setImageBitmap(bitmap);
					binding.qrcodeImgbtn1.setVisibility(View.VISIBLE);
				}
				catch (Exception e) {
					ShowToast.toast(this,String.format(getString(R.string.genqr_fail),url));
				}
			}
		} else {
			binding.qrcodeImgbtn1.setVisibility(View.GONE);
		}
	}

	private void copyUrl() {
		AppUtil.copyCip(this,mNowUrl);
		ShowToast.toast(this,getString(R.string.clipboard_value, mNowUrl));
	}

	//██ 创建菜单 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_qrcode,menu);
		ThemeUtil.setIconEnable(menu);
		return super.onCreateOptionsMenu(menu);
	}
	//██ 菜单按钮事件 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == android.R.id.home) {
			finish();
		} else if (item.getItemId() == R.id.action_help) {
			showHelpDialog();
		} else if (item.getItemId() == R.id.action_copy_url) {
			copyUrl();
		} else if (item.getItemId() == R.id.action_goto_url) {
			AppUtil.openUri(this,mNowUrl);
		} else if (item.getItemId() == R.id.action_ap) {
			EnvironmentUtil.goToApPageActivity(this);
		}

		return super.onOptionsItemSelected(item);
	}

	//██ 帮助 Dialog ██
	private void showHelpDialog() {
		new AlertDialog.Builder(this)
				.setTitle(getString(R.string.action_help))
				.setMessage(mStrHelpDialogMsg)
				.setPositiveButton(getResources().getString(R.string.dialog_button_confirm),(dialog,which) -> {})
				.show();
	}
}
