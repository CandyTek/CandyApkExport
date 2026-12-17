package com.lrqibazc.apkexport.ui.viewer;

import java.util.concurrent.Future;

import com.lrqibazc.apkexport.util.BackgroundWork;

import com.lrqibazc.apkexport.databinding.ListitemExplorerBinding;

import com.lrqibazc.apkexport.ui.install.BundleInstallActivity;
import com.lrqibazc.apkexport.util.ApkBundle;

import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.ui.base.ImmersiveBaseActivity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Toast;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityNormalListviewNoanimBinding;
import com.lrqibazc.apkexport.util.FileMgr;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ListTimeFormatter;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** 简单的文件浏览器 */
public class FileExplorerActivity extends ImmersiveBaseActivity {
	private FileAdapter fileAdapter;
	private ActivityNormalListviewNoanimBinding binding;
	private int checkPermissionCount = 0;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 更改主题
		setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this,0);

		binding = ActivityNormalListviewNoanimBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this,1);

		// 调整界面细节
		ThemeUtil.setMDTheme(this);
		ThemeUtil.setActionBarHomeIndicator(this);

		binding.listiewApp2333.setOnItemLongClickListener((parent, view, position, id) -> {
			File folder = (File) parent.getItemAtPosition(position);
			if (folder == null || !folder.isDirectory()) return false;
			new AlertDialog.Builder(this)
					.setTitle(R.string.media_refresh_confirm)
					.setMessage(folder.getAbsolutePath())
					.setNegativeButton(android.R.string.cancel, null)
					.setPositiveButton(android.R.string.ok, (dialog, which) -> FileUtil.refreshMediaDir(this, folder))
					.show();
			return true;
		});
		binding.listiewApp2333.setSelector(new ColorDrawable(Color.TRANSPARENT));
		binding.listiewApp2333.setFastScrollEnabled(false);

		//获取当前目录的子文件列表

		fileAdapter = new FileAdapter(this);
		fileAdapter.updateFiles(new File(SettingUtil.bkAllPath));

		binding.listiewApp2333.setAdapter(fileAdapter);

		binding.listiewApp2333.setOnItemClickListener((parent,view,position,id) -> {
			// ListView列表_点击事件

			int extType = ZipViewerActivity.getFileType(fileAdapter.mDatas.get(position).getName().toUpperCase(java.util.Locale.ROOT));

			if (fileAdapter.fileTypeList.get(position) == 101) {
				// 文件夹
				fileAdapter.updateFiles(fileAdapter.mDatas.get(position));
				fileAdapter.notifyDataSetChanged();
			} else if (extType == ZipViewerActivity.File_TYPE_IMAGE) {
				Intent intent = new Intent(this,ImageViewerActivity.class);
				intent.putExtra("app",fileAdapter.mDatas.get(position).getName());
				intent.putExtra("path",fileAdapter.mDatas.get(position).getAbsolutePath());
				intent.putExtra("zip",false);
				intent.putExtra("mainTheme",SettingUtil.mainTheme);
				startActivity(intent);
			} else if (fileAdapter.mDatas.get(position).getName().toLowerCase(java.util.Locale.ROOT).endsWith(ApkBundle.EXTENSION)) {
				installPackage(fileAdapter.mDatas.get(position), true);
			} else if (fileAdapter.mDatas.get(position).getName().toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) {
				if (checkInstallApkPermission(this) || checkPermissionCount > 3) {
					installPackage(fileAdapter.mDatas.get(position), false);
				} else {
					checkPermissionCount++;
				}
			}
		});
	}

	/** 检查是否拥有安装应用包的权限，如果没有就前往获取该权限的界面 */
	public static boolean checkInstallApkPermission(Activity activity) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			if (!activity.getPackageManager().canRequestPackageInstalls()) {
				// 弹出权限请求对话框
				Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:" + activity.getPackageName()));
				activity.startActivityForResult(intent,1);
			} else {
				return true;
				// 已经拥有权限，执行相应操作
				// ...
			}
		} else {
			return true;
		}
		return false;
	}

	private Future<?> preparing;

	private void installPackage(File file, boolean bundle) {
		if (preparing != null && !preparing.isDone()) return;
		Context app = getApplicationContext();
		preparing = BackgroundWork.submit(this,
				() -> ExportUtil.cacheForInstaller(app, file),
				(screen, cached) -> screen.startInstaller(cached, bundle));
	}

	private void startInstaller(File cached, boolean bundle) {
		if (cached == null) {
			Toast.makeText(this, R.string.share_prepare_failed, Toast.LENGTH_LONG).show();
			return;
		}
		Uri uri = AppUtil.shareUri(this, cached);
		Intent intent = bundle ? new Intent(this, BundleInstallActivity.class).setData(uri)
				: new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive");
		intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		try {
			startActivity(intent);
		} catch (SecurityException | android.content.ActivityNotFoundException e) {
			Toast.makeText(this, R.string.share_prepare_failed, Toast.LENGTH_LONG).show();
		}
	}

	@Override
	public void onBackPressed() {
		if (fileAdapter.currentFolder.toString().equals(Environment.getExternalStorageDirectory().toString())) {
			super.onBackPressed();
		} else {
			fileAdapter.updateFiles(fileAdapter.currentFolder.getParentFile());
			fileAdapter.notifyDataSetChanged();
		}
	}

	@Override
	public void onWindowFirstFocusChanged() {
		if (SettingUtil.isTransTopBar) {
			// 设置高度 假标题栏
			ScreenUtil.setViewHeight(binding.topBarSpace,binding.listiewApp2333.getPaddingTop());
		}
	}

	//██ 菜单_方法相关 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	private static class FileAdapter extends BaseAdapter {
		private final Context context;
		private final ListTimeFormatter dates;
		private List<File> mDatas;
		private File currentFolder;
		private final ArrayList<Integer> fileTypeList;
		private final HashMap<Integer,Drawable> itemFileIcon = new HashMap<>();// 列表文件图标

		public FileAdapter(Context context) {
			this.context = context;
			dates = ListTimeFormatter.forFiles(context.getResources(), SettingUtil.isUseSmartTime);
			mDatas = new ArrayList<>();
			fileTypeList = new ArrayList<>();
			initFileIconMap();
		}

		public void updateFiles(File folder) {
			currentFolder = folder;
			mDatas = FileMgr.getSubFiles(folder);
			fileTypeList.clear();
			for (int i = 0;i < mDatas.size();i++) {
				if (mDatas.get(i).isDirectory()) {
					fileTypeList.add(101);
				} else {
					fileTypeList.add(ZipViewerActivity.getFileType(mDatas.get(i).getName().toUpperCase(java.util.Locale.ROOT)));
				}
			}
		}

		@Override
		public int getCount() {
			return mDatas.size();
		}

		@Override
		public Object getItem(int position) {
			if (mDatas != null && !mDatas.isEmpty()) {
				return mDatas.get(position);
			}
			return null;
		}

		@Override
		public long getItemId(int position) {
			return 0;
		}

		@Override
		public View getView(int i,View convertView,ViewGroup parent) {
			ListitemExplorerBinding row;
			if (convertView == null) {
				row = ListitemExplorerBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				convertView = row.getRoot();
				convertView.setTag(row);
			} else {
				row = (ListitemExplorerBinding) convertView.getTag();
			}

			row.tvLabel.setText(mDatas.get(i).getName());
			row.tvSize.setText(SettingUtil.getFormatSize(mDatas.get(i).length()));
			row.tvMore.setText(dates.format(System.currentTimeMillis(),mDatas.get(i).lastModified()));
			row.itemImageView1.setImageDrawable(itemFileIcon.get(fileTypeList.get(i)));

			return convertView;
		}


		private void initFileIconMap() {
			itemFileIcon.put(0,context.getDrawable(R.drawable.ic_fileext_normal));
			itemFileIcon.put(1,context.getDrawable(R.drawable.ic_fileext_code));
			itemFileIcon.put(2,context.getDrawable(R.drawable.ic_fileext_code));
			itemFileIcon.put(3,context.getDrawable(R.drawable.ic_fileext_code));
			itemFileIcon.put(4,context.getDrawable(R.drawable.ic_fileext_image));
			itemFileIcon.put(5,context.getDrawable(R.drawable.ic_fileext_font));
			itemFileIcon.put(6,context.getDrawable(R.drawable.ic_fileext_html));
			itemFileIcon.put(7,context.getDrawable(R.drawable.ic_fileext_text));
			itemFileIcon.put(8,context.getDrawable(R.drawable.ic_fileext_video));
			itemFileIcon.put(9,context.getDrawable(R.drawable.ic_fileext_audio));
			itemFileIcon.put(101,context.getDrawable(R.drawable.ic_fileext_folder));
		}
	}

	@Override
	protected void onDestroy() {
		if (preparing != null) preparing.cancel(true);
		super.onDestroy();
	}
}
