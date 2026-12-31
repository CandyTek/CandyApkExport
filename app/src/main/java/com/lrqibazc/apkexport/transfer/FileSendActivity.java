package com.lrqibazc.apkexport.transfer;

import com.lrqibazc.apkexport.databinding.ListitemDeviceBinding;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.Animatable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Global;
import com.lrqibazc.apkexport.databinding.ActivityFileSendBinding;
import com.lrqibazc.apkexport.model.DeviceItem;
import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.util.EnvironmentUtil;
import com.lrqibazc.apkexport.util.ExternalInput;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.util.ThemeUtil;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileSendActivity extends BaseActivity implements NetSendTask.Callback {
	private final Handler handler = new Handler(Looper.getMainLooper());
	private final ExecutorService reader = Executors.newSingleThreadExecutor();
	private final ArrayList<FileItem> files = new ArrayList<>();
	private ActivityFileSendBinding binding;
	private AlertDialog prompt;
	private FileTransferringDialog progress;
	private NetSendTask sender;
	private String direct;
	private boolean findingDirect;
	private ListAdapter adapter;
	private final Runnable refresh = new Runnable() {
		@Override public void run() {
			if (sender == null) return;
			sender.discover();
			handler.postDelayed(this, 1800);
		}
	};

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		setTheme(SettingUtil.mainTheme);
		binding = ActivityFileSendBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setActionBarHomeIndicator(this);
		setTitle(R.string.activity_send_title);
		binding.activityFileSendHelp.setOnClickListener(v -> showHelpDialog());
		binding.activityDevicesRefresh.setOnClickListener(v -> {
			if (sender != null) {
				devices(new ArrayList<>());
				sender.discover();
			}
		});
		binding.activityFileSendRecyclerview.setOnItemClickListener((parent, view, index, id) -> {
			findingDirect = false;
			direct = null;
			sender.send(files, adapter.list.get(index).getIp());
		});
		if (this instanceof PreparedSendActivity) {
			if (state == null) direct = getIntent().getStringExtra("deviceIp");
			binding.activityFileSendRecyclerview.setOnItemLongClickListener((parent, view, index, id) -> {
				DeviceItem target = adapter.list.get(index);
				prompt = new AlertDialog.Builder(this).setTitle(R.string.quick_target)
						.setNegativeButton(android.R.string.cancel, null)
						.setPositiveButton(android.R.string.ok, (d, w) -> {
							setResult(RESULT_OK, new Intent().putExtra("deviceName", target.getDeviceName())
									.putExtra("deviceIp", target.getIp()));
							finish();
						}).show();
				return true;
			});
			if (direct == null) ShowToast.toast(this, getString(R.string.quick_hint));
		}
		reader.execute(() -> {
			try {
				List<FileItem> input = readInput(getIntent());
				runOnUiThread(() -> {
					if (isDestroyed() || isFinishing()) return;
					files.addAll(input);
					listen();
				});
			} catch (IOException | RuntimeException invalid) {
				runOnUiThread(() -> {
					if (isDestroyed() || isFinishing()) return;
					ShowToast.toast(this, getString(R.string.info_no_files_to_send));
					finish();
				});
			}
		});
	}

	List<FileItem> readInput(Intent intent) throws IOException {
		List<FileItem> input = new ArrayList<>();
		List<Uri> uris;
		if (Intent.ACTION_SEND.equals(intent.getAction())) {
			uris = new ArrayList<>();
			uris.add(intent.getParcelableExtra(Intent.EXTRA_STREAM));
		} else if (Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction())) {
			uris = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
		} else throw new IOException();
		if (uris == null || uris.size() > IpMessage.MAX_FILES) throw new IOException();
		for (Uri uri : uris) {
			if (!ExternalInput.readable(this, intent, uri)) throw new SecurityException();
			String name = EnvironmentUtil.getFileNameFromContentUri(this, uri);
			String size = EnvironmentUtil.getFileLengthFromContentUri(this, uri);
			if (!IpMessage.validText(name) || size == null) throw new IOException();
			long length = Long.parseLong(size);
			try (InputStream stream = getContentResolver().openInputStream(uri)) {
				if (stream == null || length < 0) throw new IOException();
			}
			input.add(new FileItem(getApplicationContext(), uri) {
				@Override public String getName() { return name; }
				@Override public long length() { return length; }
			});
		}
		if (input.isEmpty()) throw new IOException();
		return input;
	}

	private void listen() {
		try {
			sender = new NetSendTask(this, this);
			devices(new ArrayList<>());
			if (direct != null) {
				// A remembered IP may belong to an older phone. Discover before choosing the TCP framing.
				findingDirect = true;
				sender.discover(direct);
				handler.postDelayed(() -> {
					if (!findingDirect) return;
					findingDirect = false;
					direct = null;
					ShowToast.toast(this, getString(R.string.failure_timeout));
				}, 5000);
			}
		} catch (IOException | SecurityException busy) {
			binding.activityFileSendNoDeviceAtt.setVisibility(View.GONE);
			prompt = new AlertDialog.Builder(this).setMessage(R.string.port_busy)
					.setPositiveButton(R.string.action_retry, (d, w) -> listen())
					.setNegativeButton(android.R.string.cancel, (d, w) -> finish()).setCancelable(false).show();
		}
	}

	@Override public void devices(List<DeviceItem> devices) {
		if (findingDirect) {
			for (DeviceItem device : devices) {
				if (direct.equals(device.getIp())) {
					findingDirect = false;
					sender.send(files, direct);
					break;
				}
			}
		}
		adapter = new ListAdapter(devices);
		binding.activityFileSendRecyclerview.setAdapter(adapter);
		binding.activityFileSendNoDeviceAtt.setVisibility(devices.isEmpty() ? View.VISIBLE : View.GONE);
		handler.removeCallbacks(refresh);
		if (devices.isEmpty()) {
			if (binding.fileSendLoading1.getDrawable() instanceof Animatable) {
				((Animatable) binding.fileSendLoading1.getDrawable()).start();
			}
			handler.postDelayed(refresh, 1800);
		}
	}

	@Override public void waiting(TransferJob job) {
		NetSendTask owner = sender;
		prompt = new AlertDialog.Builder(this).setMessage(R.string.transfer_wait)
				.setNegativeButton(android.R.string.cancel, (d, w) -> owner.stop(job, R.string.operation_canceled))
				.setOnCancelListener(d -> owner.stop(job, R.string.operation_canceled)).show();
	}

	@Override public void started(TransferJob job) {
		NetSendTask owner = sender;
		if (prompt != null) prompt.dismiss();
		progress = new FileTransferringDialog(this, getString(R.string.dialog_send_title));
		progress.setButton(AlertDialog.BUTTON_NEGATIVE, getString(R.string.word_stop),
				(d, w) -> owner.stop(job, R.string.operation_canceled));
		progress.show();
		progress(0, job.total, 0);
	}

	@Override public void progress(long bytes, long total, long speed) {
		if (progress != null) progress.setProgressOfSending(bytes, total, speed);
	}

	@Override public void finished(String error) {
		String success = getString(R.string.toast_sending_complete);
		if (progress != null) success = progress.completion(success);
		clearDialogs();
		if (error.isEmpty()) ShowToast.toast(this, success);
		else prompt = new AlertDialog.Builder(this).setMessage(error).setPositiveButton(android.R.string.ok, null).show();
		if (direct != null && error.isEmpty()) finish();
	}

	private void clearDialogs() {
		if (prompt != null) prompt.dismiss();
		if (progress != null) progress.dismiss();
		prompt = null;
		progress = null;
	}

	private void release() {
		findingDirect = false;
		reader.shutdownNow();
		handler.removeCallbacksAndMessages(null);
		if (sender != null) sender.close();
		sender = null;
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

	private String getFilesInfoMessage() {
		StringBuilder info = new StringBuilder();
		for (FileItem file : files) {
			info.append(file.getName()).append("  ").append(SettingUtil.getFormatSize(file.length())).append('\n');
		}
		return info.toString();
	}

	//██ 创建菜单 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_send,menu);
		ThemeUtil.setIconEnable(menu);
		return super.onCreateOptionsMenu(menu);
	}
	//██ 菜单按钮事件 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId()==android.R.id.home){
			finish();
		} else if (item.getItemId()==R.id.action_help){
			showHelpDialog();
		} else if (item.getItemId()==R.id.action_ap){
			EnvironmentUtil.goToApPageActivity(this);
		} else if (item.getItemId()==R.id.action_files_info){
			new AlertDialog.Builder(this)
					.setTitle(getResources().getString(R.string.activity_send_file_info_head))
					.setMessage(getFilesInfoMessage())
					.setPositiveButton(getResources().getString(R.string.dialog_button_confirm), (dialog, which) -> {})
					.show();
		}else if (item.getItemId()==R.id.action_tethering_mode){
			item.setChecked(!item.isChecked());
			if(sender!=null)sender.setApMode(item.isChecked());
		}

		return super.onOptionsItemSelected(item);
	}
	//██ 帮助 dialog ██
	private void showHelpDialog(){
		new AlertDialog.Builder(this)
				.setTitle(getResources().getString(R.string.action_help))
				.setMessage(getResources().getString(R.string.help_send))
				.setPositiveButton(getResources().getString(R.string.dialog_button_confirm), (dialog, which) -> {})
				.setNeutralButton(getResources().getString(R.string.dialog_button_share_this_app), (dialog, which) -> Global.shareThisApp(FileSendActivity.this))
				.show();
	}
	//██ Adapter ██
	private class ListAdapter extends BaseAdapter {
		public List<DeviceItem>list;

		private ListAdapter(List<DeviceItem>list){
			this.list=list;
		}

		@Override
		public int getCount() {
			return list.size();
		}

		@Override
		public Object getItem(int position) {
			return null;
		}

		@Override
		public long getItemId(int position) {
			return 0;
		}

		@SuppressLint("InflateParams")
		@Override
		public View getView(int position, View convertView, ViewGroup parent) {
			ListitemDeviceBinding row;
			final DeviceItem deviceItem=list.get(position);
			if (convertView == null) {
				row = ListitemDeviceBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				convertView = row.getRoot();
				convertView.setTag(row);
			} else {
				row = (ListitemDeviceBinding) convertView.getTag();
			}
			row.itemDeviceName.setText(deviceItem.getDeviceName());
			row.itemDeviceIp.setText(deviceItem.getIp());
			return convertView;
		}
	}


}
