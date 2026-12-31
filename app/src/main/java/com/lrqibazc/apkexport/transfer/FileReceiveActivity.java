package com.lrqibazc.apkexport.transfer;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Global;
import com.lrqibazc.apkexport.databinding.ActivityFileReceiveBinding;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.util.EnvironmentUtil;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SPUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import java.io.File;
import java.io.IOException;

public class FileReceiveActivity extends BaseActivity implements NetReceiveTask.Callback {
	private ActivityFileReceiveBinding binding;
	private ArrayAdapter<String> log;
	private NetReceiveTask receiver;
	private AlertDialog prompt;
	private FileTransferringDialog progress;
	private boolean repeat = true;
	private final Handler handler = new Handler(Looper.getMainLooper());
	private final Runnable announce = new Runnable() {
		@Override public void run() {
			if (receiver == null || !repeat) return;
			receiver.announce();
			handler.postDelayed(this, 1800);
		}
	};

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this, 0);
		binding = ActivityFileReceiveBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this, 1);
		ThemeUtil.setMDTheme(this);
		ThemeUtil.setActionBarHomeIndicatorClose(this);
		log = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
		binding.activityFileReceiveRecyclerview.setAdapter(log);
		binding.activityFileReceiveRefresh.setOnClickListener(v -> {
			if (receiver == null) listen();
			else receiver.announce();
		});
		listen();
	}

	private void listen() {
		try {
			receiver = new NetReceiveTask(this, this);
			log.add(getString(R.string.receive_ready, SPUtil.getDeviceName(this), SPUtil.getDisplayingExportPath(this)));
			handler.postDelayed(announce, 1800);
		} catch (IOException | SecurityException busy) {
			prompt = new AlertDialog.Builder(this).setMessage(R.string.port_busy)
					.setPositiveButton(R.string.action_retry, (dialog, which) -> listen())
					.setNegativeButton(android.R.string.cancel, (dialog, which) -> finish()).show();
		}
	}

	@Override public void request(TransferJob job, String destination) {
		if (isFinishing() || isDestroyed()) return;
		NetReceiveTask owner = receiver;
		StringBuilder names = new StringBuilder();
		for (NetReceiveTask.ReceiveFileItem item : job.files) {
			names.append('\n').append(item.getFileName()).append("  ")
					.append(Formatter.formatFileSize(this, item.getLength()));
		}
		prompt = new AlertDialog.Builder(this).setTitle(R.string.activity_receive_title)
				.setMessage(getString(R.string.receive_request, job.request.getDeviceName(), job.ip,
						job.files.size(), Formatter.formatFileSize(this, job.total), destination, names))
				.setPositiveButton(R.string.dialog_button_accept, (dialog, which) -> owner.accept(job))
				.setNegativeButton(R.string.receive_deny, (dialog, which) -> owner.decline(job, R.string.receive_denied))
				.setOnCancelListener(dialog -> owner.decline(job, R.string.receive_denied)).show();
	}

	@Override public void receiving(TransferJob job) {
		NetReceiveTask owner = receiver;
		progress = new FileTransferringDialog(this, getString(R.string.dialog_file_receiving_title));
		progress.setButton(AlertDialog.BUTTON_NEGATIVE, getString(R.string.word_stop),
				(dialog, which) -> owner.decline(job, R.string.operation_canceled));
		progress.show();
		progress(0, job.total, 0);
	}

	@Override public void progress(long bytes, long total, long speed) {
		if (progress != null) progress.setProgressOfSending(bytes, total, speed);
	}

	private void clearDialogs() {
		if (prompt != null) prompt.dismiss();
		if (progress != null) progress.dismiss();
		prompt = null;
		progress = null;
	}

	@Override public void interrupted(int reason) {
		clearDialogs();
		log.add(getString(reason));
	}

	@Override public void finished(String errors) {
		String success = getString(R.string.toast_receiving_complete);
		if (progress != null) success = progress.completion(success);
		clearDialogs();
		if (errors.isEmpty()) {
			setResult(RESULT_OK);
			log.add(success);
		} else {
			log.add(getString(R.string.dialog_receive_error_message) + errors);
			prompt = new AlertDialog.Builder(this).setTitle(R.string.dialog_receive_error_title)
					.setMessage(errors).setPositiveButton(android.R.string.ok, null).show();
		}
	}

	@Override public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_receive, menu);
		ThemeUtil.setIconEnable(menu);
		return true;
	}

	@Override public boolean onOptionsItemSelected(MenuItem item) {
		int id = item.getItemId();
		if (id == android.R.id.home) finish();
		else if (id == R.id.action_help) {
			new AlertDialog.Builder(this).setTitle(R.string.action_help).setMessage(R.string.help_receive)
					.setPositiveButton(android.R.string.ok, null)
					.setNeutralButton(R.string.dialog_button_share_this_app, (d, w) -> Global.shareThisApp(this)).show();
		} else if (id == R.id.action_tethering) EnvironmentUtil.goToApPageActivity(this);
		else if (id == R.id.action_keep_sending) {
			repeat = !item.isChecked();
			item.setChecked(repeat);
			handler.removeCallbacks(announce);
			if (repeat) announce.run();
		} else if (id == R.id.action_tethering_mode && receiver != null) {
			item.setChecked(!item.isChecked());
			receiver.switchApMode(item.isChecked());
		} else if (id == R.id.action_refresh_media_file) {
			FileUtil.refreshMediaDir(this, new File(SettingUtil.bkAllPath));
		} else return super.onOptionsItemSelected(item);
		return true;
	}

	private void release() {
		handler.removeCallbacksAndMessages(null);
		if (receiver != null) receiver.close();
		receiver = null;
		clearDialogs();
	}

	@Override public void finish() {
		release();
		super.finish();
	}

	@Override protected void onDestroy() {
		release();
		super.onDestroy();
	}

	private boolean firstWindowFocusChanged = true;
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式 的空白占用
		if (firstWindowFocusChanged){
			firstWindowFocusChanged = false;
			if(SettingUtil.isTransTopBar) {
				ScreenUtil.setViewHeight(binding.topBarSpace,binding.activityFileReceiveRecyclerview.getPaddingTop());
			}
			if(SettingUtil.isTransNavBar){
				ScreenUtil.setViewHeight(binding.mainBlankSpace1,
						(int)(28* ScreenUtil.getDensity(this))+binding.activityFileReceiveRecyclerview.getPaddingBottom());
			}
		}
	}
}
