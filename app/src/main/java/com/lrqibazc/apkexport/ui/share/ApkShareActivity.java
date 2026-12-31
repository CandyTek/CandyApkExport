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
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.DisplayMetrics;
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

import java.util.Collections;

public class ApkShareActivity extends BaseActivity {
	private final Handler mHandler = new Handler(Looper.getMainLooper());

	private Intent selection;
	private boolean startRequested;
	private boolean bound;
	private FileServerService server;
	private String mStrHelpDialogMsg = "";
	private String mNowUrl;
	private String displayedIp;
	private String displayedCode;
	private String displayedScope;

	private final MyConnection conn = new MyConnection();
	private ActivityQrcodetestBinding binding;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		binding = ActivityQrcodetestBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		DisplayMetrics metrics = getResources().getDisplayMetrics();
		boolean landscape = metrics.widthPixels > metrics.heightPixels;
		int max = Math.round(metrics.density * (landscape ? 520 : 232));
		int available = metrics.heightPixels - Math.round(metrics.density * (landscape ? 226 : 462));
		int size = Math.min(max, Math.max(Math.round(144 * metrics.density), available));
		binding.shareCard.qrcodeImgbtn1.getLayoutParams().height = size;
		android.widget.Switch toggle = binding.shareControls.fragmentStatusSwitch;
		int[][] states = {{android.R.attr.state_checked}, {}};
		if (toggle.getThumbDrawable() != null) toggle.getThumbDrawable().mutate().setTintList(
				new ColorStateList(states, new int[]{0xffffffff, 0xffc3b4e3}));
		if (toggle.getTrackDrawable() != null) toggle.getTrackDrawable().mutate().setTintList(
				new ColorStateList(states, new int[]{0xff29a389, 0xff422178}));
		showStopped();

		selection = getIntent();
		startRequested = savedInstanceState == null && selection.getIntExtra("refresh1", 0) == 1;
		if (Build.VERSION.SDK_INT >= 23) {
			getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
		}
		getWindow().getDecorView().setBackgroundColor(0xff601FC5);
		getWindow().setNavigationBarColor(0xff601FC5);
		ThemeUtil.setActionBarHomeIndicator(this);

		// 长按按钮 复制链接
		binding.shareCard.qrcodeImgbtn1.setOnLongClickListener(v -> {
			copyUrl();
			return true;
		});
		// 点击按钮 刷新二维码
		binding.shareCard.qrcodeImgbtn1.setOnClickListener(v -> {
			if (server == null || !server.isReady()) return;
			if (server.getCode().isEmpty()) {
				copyUrl();
				return;
			}
			server.rotateCode();
			displayedCode = null;
			renderShare();
			ShowToast.toast(this, getString(R.string.share_refreshed));
		});
		binding.shareCard.shareAddress.setOnClickListener(v -> copyUrl());
		// 开关 switch 事件
		binding.shareControls.fragmentStatusSwitch.setOnClickListener(view -> {
			if (binding.shareControls.fragmentStatusSwitch.isChecked()) {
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
			binding.shareControls.progressBar.setVisibility(View.VISIBLE);
			binding.shareControls.fragmentStatusSwitch.setChecked(true);
			binding.shareControls.fragmentStatusSwitch.setEnabled(false);
		} else {
			showStopped();
		}
	}

	private void showStopped() {
		binding.shareControls.progressBar.setVisibility(View.INVISIBLE);
		binding.shareControls.fragmentStatusSwitch.setChecked(false);
		binding.shareControls.fragmentStatusSwitch.setEnabled(true);
		binding.shareCard.qrcodeImgbtn1.setImageBitmap(null);
		binding.shareCard.getRoot().setVisibility(View.GONE);
		binding.shareControls.fragmentMainIpTextview.setText(R.string.share_stopped);
		if (Build.VERSION.SDK_INT >= 23) binding.shareControls.shareIllustration.setVisibility(View.VISIBLE);
		binding.shareDetails.shareScope.setText(R.string.ui_connect_both_devices_to_the_same_wi_fi_network_or_hotspot);
		displayedCode = null;
		mNowUrl = null;
		displayedIp = null;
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
		if (server.isClosed()) {
			disconnect();
			return;
		}
		if (!server.isReady()) {
			mHandler.postDelayed(this::updateStatus, 100);
			return;
		}
		if (!binding.shareControls.fragmentStatusSwitch.isEnabled()) {
			selection = server.getSelection();
			binding.shareControls.progressBar.setVisibility(View.INVISIBLE);
			binding.shareControls.fragmentStatusSwitch.setEnabled(true);
			displayedCode = null;
		}
		renderShare();
		mHandler.postDelayed(this::updateStatus, 1000);
	}

	private void renderShare() {
		String code = server.getCode();
		String ip = selection.getBooleanExtra("loopbackOnly", false) ? "127.0.0.1" : ServerUtils.getLocalIpAddress();
		String scope = server.getScope();
		if (code.equals(displayedCode) && ip.equals(displayedIp) && scope.equals(displayedScope)) return;
		displayedScope = scope;
		displayedIp = ip;
		displayedCode = code;
		binding.shareControls.shareIllustration.setVisibility(View.GONE);
		int notice;
		if (!code.isEmpty()) {
			binding.shareControls.fragmentMainIpTextview.setText(getString(R.string.share_code, code));
			notice = R.string.share_code_notice;
		} else if (server.requiresPassword()) {
			binding.shareControls.fragmentMainIpTextview.setText(R.string.share_password);
			notice = R.string.share_password_notice;
		} else {
			binding.shareControls.fragmentMainIpTextview.setText(R.string.share_open);
			notice = R.string.share_open_notice;
		}
		binding.shareDetails.shareScope.setText(getString(R.string.share_scope_notice, scope, getString(notice)));
		refreshQR(code, ip);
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

	private void refreshQR(String code, String ip) {
		if ("0".equals(ip)) {
			binding.shareCard.getRoot().setVisibility(View.GONE);
			binding.shareDetails.shareScope.setText(R.string.no_internet);
			mNowUrl = null;
			mStrHelpDialogMsg = getString(R.string.no_internet);
			return;
		}
		String address = "http://" + ip + ":" + server.getPort() + "/";
		binding.shareCard.shareAddress.setText(address);
		binding.shareCard.qrcodeImgbtn1.setContentDescription(getString(
				code.isEmpty() ? R.string.ui_copy_link : R.string.qr_actions));
		mStrHelpDialogMsg = getString(R.string.server_started, address);
		mNowUrl = code.isEmpty() ? address : address + "?code=" + code;
		try {
			int size = Math.min(1024, binding.shareCard.qrcodeImgbtn1.getLayoutParams().height);
			BitMatrix matrix = new QRCodeWriter().encode(mNowUrl, BarcodeFormat.QR_CODE, size, size,
					Collections.singletonMap(EncodeHintType.MARGIN, 4));
			int[] pixels = new int[size * size];
			for (int y = 0; y < size; y++) {
				for (int x = 0; x < size; x++) pixels[y * size + x] = matrix.get(x, y) ? 0xff18151e : 0xffffffff;
			}
			binding.shareCard.qrcodeImgbtn1.setImageBitmap(Bitmap.createBitmap(pixels, size, size, Bitmap.Config.RGB_565));
			binding.shareCard.qrcodeImgbtn1.setVisibility(View.VISIBLE);
		} catch (com.google.zxing.WriterException | IllegalArgumentException failed) {
			binding.shareCard.qrcodeImgbtn1.setVisibility(View.GONE);
			ShowToast.toast(this, getString(R.string.genqr_fail, address));
		}
		binding.shareCard.getRoot().setVisibility(View.VISIBLE);
	}

	private void copyUrl() {
		// A scan on another device may have used the code since the last UI refresh.
		if (server == null || !server.isReady()) return;
		renderShare();
		if (mNowUrl == null) return;
		AppUtil.copyCip(this, mNowUrl);
		ShowToast.toast(this, getString(R.string.snack_bar_clipboard));
	}

	@Override public boolean onPrepareOptionsMenu(Menu menu) {
		menu.findItem(R.id.action_copy_url).setEnabled(mNowUrl != null);
		menu.findItem(R.id.action_goto_url).setEnabled(mNowUrl != null);
		return super.onPrepareOptionsMenu(menu);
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
			if (mNowUrl != null) AppUtil.openUri(this, mNowUrl);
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
