package com.lrqibazc.apkexport.ui.detail;

import java.util.concurrent.Executors;

import java.util.concurrent.ExecutorService;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.common.Constants;
import com.lrqibazc.apkexport.model.DetailedAppInfo;
import com.lrqibazc.apkexport.ui.base.ImmersiveBaseActivity;
import com.lrqibazc.apkexport.util.EnvironmentUtil;

import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityAppDetailRootBinding;
import com.lrqibazc.apkexport.util.AndroidVersionUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.view.AppRowViews;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.util.SignatureValidator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.io.File;
import java.util.Set;

/**
 * @see com.lrqibazc.apkexport.ui.detail.AppDetailListAdapter#AppDetailListAdapter
 * {@link R.layout#activity_app_detail}
 */
public class AppDetailActivity extends ImmersiveBaseActivity  {
	private static final String TAG = "AppDetailActivity";

	private DetailedAppInfo mainAppInfo;
	private PackageInfo currectPackageInfo;
	private String currectPkgName;
	private String selDir;
	private final ArrayList<String> actionBarTitleList = new ArrayList<>();
	/** 存放此文件的一些 hash字符串值 */
	private final ExecutorService hashes = Executors.newSingleThreadExecutor();
	/** ViewPager 的页数 */
	private int nowPage = 0;

	private final Handler mHandler = new Handler(Looper.getMainLooper());

	private ActivityAppDetailRootBinding binding;

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (getIntent() == null) {
			finish();
			return;
		}
		String currectAppLabel = getIntent().getStringExtra("label");
		currectPkgName = getIntent().getStringExtra("pkg");
		selDir = getIntent().getStringExtra("pkgdir");
		if (TextUtils.isEmpty(currectPkgName)) {
			finish();
			return;
		}

		// 更改主题，界面细节
		setTheme(SettingUtil.mainTheme);

		binding = ActivityAppDetailRootBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setActionBarHomeIndicator(this);
		setTitle(currectAppLabel);
		initView();

		// 获取 此App的信息
		try {currectPackageInfo = getPackageManager().getPackageInfo(currectPkgName,0);}
		catch (Exception e) {
			Log.w(TAG,"onCreate: 获取安装包信息出错" + e.getClass().getSimpleName());
			finish();
			return;
		}
		mainAppInfo = new DetailedAppInfo(this,currectPackageInfo,currectAppLabel);

		initDisplayAndData(currectAppLabel);

		// 注册卸载广播监听
		try {
			IntentFilter intentFilter = new IntentFilter();
			intentFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
			intentFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
			intentFilter.addDataScheme("package");
			registerReceiver(packageReceiver, intentFilter);
			receiverRegistered = true;
		}
		catch (Exception e) {
			Log.w(TAG,"onCreate: 注册卸载广播监听失败" + e.getClass().getSimpleName());
		}

		loadHashes();

		getSignaturesInfo();    // 尝试获取 文件哈希信息
		getPermissionList();    // 尝试获取 权限信息
		getActivitiesList();    // 尝试获取 活动信息
		getServicesList();        // 尝试获取 服务信息
		getReceiversList();        // 尝试获取 服务信息
		getProvidersList();        // 尝试获取 服务信息
		getOpenList();            // 尝试获取 服务信息
	}

	private void initView() {
		binding.scrollLayoutTest.setOnPageChangeListener(page -> {
			if (nowPage == page) {
				return;
			}
			nowPage = page;
			setTitle(actionBarTitleList.get(page));
			binding.detailAppRg1.check(binding.detailAppRg1.getChildAt(page).getId());
		});

		// 界面底部导航条
		binding.detailAppRb0.setOnClickListener(v -> navigationOnClick(0));
		binding.detailAppRb1.setOnClickListener(v -> navigationOnClick(1));
		binding.detailAppRb2.setOnClickListener(v -> navigationOnClick(2));
		binding.detailAppRb3.setOnClickListener(v -> navigationOnClick(3));
		binding.detailAppRb4.setOnClickListener(v -> navigationOnClick(4));
		binding.detailAppRb5.setOnClickListener(v -> navigationOnClick(5));
	}

	private String apiLabel(int api) {
		Object name = AndroidVersionUtil.mVersionCodesMap.get(api);
		return name == null ? getString(R.string.api_value, api) : getString(R.string.api_version, name, api);
	}

	private void initDisplayAndData(String s) {
		// 读取此软件的信息，并显示
		binding.details.appDetailPackageName.setText(mainAppInfo.getPackageName());
		binding.details.appDetailVersionName.setText(mainAppInfo.getVersionName());
		binding.details.appDetailVersionCode.setText(String.valueOf(mainAppInfo.getVersionCode()));
		AppRowViews.bindPackageSize(binding.details.appDetailSize,
				binding.details.appDetailPackageName, currectPackageInfo.applicationInfo.splitSourceDirs,
				SettingUtil.getFormatSize(mainAppInfo.getSize()));
		binding.details.appDetailSize2.setText(getString(R.string.apk_bytes, mainAppInfo.getSize()));
		binding.details.appDetailInstallTime.setText(SimpleDateFormat.getDateTimeInstance().format(
				new Date(currectPackageInfo.firstInstallTime)));
		binding.details.appDetailUpdateTime.setText(SimpleDateFormat.getDateTimeInstance().format(
				new Date(currectPackageInfo.lastUpdateTime)));
		// 最小兼容 api
		if (Build.VERSION.SDK_INT >= 24) {
			binding.details.appDetailMinimumApiArea.setVisibility(View.VISIBLE);
			binding.details.appDetailMinimumApi.setText(
					apiLabel(currectPackageInfo.applicationInfo.minSdkVersion));
		}
		// target api
		binding.details.appDetailTargetApi.setText(
				apiLabel(currectPackageInfo.applicationInfo.targetSdkVersion));
		// 完成打包 api
		if (Build.VERSION.SDK_INT >= 31) {
			binding.details.appDetailCompileApiArea.setVisibility(View.VISIBLE);
			binding.details.appDetailCompileApi.setText(
					apiLabel(currectPackageInfo.applicationInfo.compileSdkVersion));
		}
		binding.details.appDetailIsSystemApp.setText(getResources().getString(
				(mainAppInfo.getPackageInfo().applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) > 0
						? R.string.word_yes : R.string.word_no));
		binding.details.appDetailPathValue.setText(mainAppInfo.getPackageInfo().applicationInfo.sourceDir);
		binding.details.appDetailInstallerNameValue.setText(mainAppInfo.getInstallSource());
		binding.details.appDetailUid.setText(String.valueOf(mainAppInfo.getPackageInfo().applicationInfo.uid));
		binding.details.appDetailLauncherValue.setText(mainAppInfo.getLaunchingClass());
		binding.details.appDetailIsDebuggableValue.setText((mainAppInfo.getPackageInfo().applicationInfo.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0? R.string.word_yes : R.string.word_no );

		actionBarTitleList.add(s);
		actionBarTitleList.add(getString(R.string.activity_detail_permissions));
		actionBarTitleList.add(getString(R.string.activity_detail_activities));
		actionBarTitleList.add(getString(R.string.activity_detail_services));
		actionBarTitleList.add(getString(R.string.activity_detail_receivers));
		actionBarTitleList.add(getString(R.string.activity_detail_providers));
	}

	/**
	 * ██ 注册卸载软件广播 ██
	 * <p></p>
	 * 当收到广播时，判断包名是否等于 详细信息的这个包，若等于就结束
	 */
	private boolean receiverRegistered;
	private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
		@Override public void onReceive(Context context, Intent intent) {
			String action = intent.getAction();
			if ((Intent.ACTION_PACKAGE_REMOVED.equals(action) || Intent.ACTION_PACKAGE_REPLACED.equals(action))
					&& intent.getData() != null && currectPkgName.equals(intent.getData().getSchemeSpecificPart())) {
				finish();
			}
		}
	};

	/**
	 * ██ 界面底部导航条，切换页面 ██
	 */
	private void navigationOnClick(int page) {
		binding.scrollLayoutTest.setToScreen2(page);
		nowPage = page;
		setTitle(actionBarTitleList.get(page));
	}

	/**
	 * ██ 新线程获取文件的哈希值 ██
	 * <p></p>
	 * 同时获取单文件多个哈希值时，最好是多线程来计算这个文件的不同类型的哈希值，因为这样速度最快，但是cpu占用资源较高
	 * 如果是在单线程的循环内同时计算多种哈希值，这样子速度慢，但是cpu占用资源低
	 */
	private void loadHashes() {
		File apk = new File(selDir);
		hashes.execute(() -> {
			try {
				String[] results = FileUtil.fileHashes(apk);
				mHandler.post(() -> showHashes(results[0], results[1], results[2]));
			} catch (java.io.IOException | SecurityException unavailable) {
				String unknown = getString(R.string.word_unknown);
				mHandler.post(() -> showHashes(unknown, unknown, unknown));
			}
		});
	}

	private void showHashes(String md5, String sha1, String sha256) {
		if (isFinishing() || isDestroyed()) return;
		binding.details.detailFileHashmd5Value.setText(md5);
		binding.details.detailFileHashsha1Value.setText(sha1);
		binding.details.detailFileHashsha256Value.setText(sha256);
	}

	@Override protected void onDestroy() {
		if (receiverRegistered) unregisterReceiver(packageReceiver);
		hashes.shutdownNow();
		mHandler.removeCallbacksAndMessages(null);
		super.onDestroy();
	}

	/**
	 * ██ 获取 证书的哈希值 ██
	 */
	private void getSignaturesInfo() {
		SignatureValidator signatureValidator = new SignatureValidator(this,currectPkgName);
		if (!"success".equals(signatureValidator.status)) {
			TextView tv_md5 = binding.details.detailHashMd5Value;
			tv_md5.setText(R.string.certificate_missing);
			return;
		}

		String md5 = SignatureValidator.getHashString(signatureValidator.c,"MD5");
		String sha1 = SignatureValidator.getHashString(signatureValidator.c,"SHA-1");
		String sha256 = SignatureValidator.getHashString(signatureValidator.c,"SHA-256");

		String sha224 = SignatureValidator.getHashString(signatureValidator.c,"SHA-224");
		String sha384 = SignatureValidator.getHashString(signatureValidator.c,"SHA-384");
		String sha512 = SignatureValidator.getHashString(signatureValidator.c,"SHA-512");

		String certSigAlgName = signatureValidator.c.getSigAlgName();
		String certVersion = "v" + signatureValidator.c.getVersion();
		String IssuerDN = String.valueOf(signatureValidator.c.getIssuerDN());
		String SubjectDN = String.valueOf(signatureValidator.c.getSubjectDN());
		String certStart = Constants.SIMPLE_DATE_FORMAT.format(signatureValidator.c.getNotBefore());
		String certEnd = Constants.SIMPLE_DATE_FORMAT.format(signatureValidator.c.getNotAfter());
		String serial = signatureValidator.c.getSerialNumber().toString();        //证书序列号

		TextView tv_md5 = binding.details.detailHashMd5Value;
		tv_md5.setText(md5);
		TextView tv_sha1 = binding.details.detailHashSha1Value;
		tv_sha1.setText(sha1);
		TextView tv_sha256 = binding.details.detailHashSha256Value;
		tv_sha256.setText(sha256);

		TextView tv_sha224 = binding.details.detailHashSha224Value;
		tv_sha224.setText(sha224);
		TextView tv_sha384 = binding.details.detailHashSha384Value;
		tv_sha384.setText(sha384);
		TextView tv_sha512 = binding.details.detailHashSha512Value;
		tv_sha512.setText(sha512);

		TextView tv_sigalgname = binding.details.detailCertValueSigalgname;
		tv_sigalgname.setText(certSigAlgName);
		TextView tv_version = binding.details.detailCertValueVersion;
		tv_version.setText(certVersion);
		TextView tv_issuer = binding.details.detailCertValueIssuer;
		tv_issuer.setText(IssuerDN);
		TextView tv_subject = binding.details.detailCertValueSubject;
		tv_subject.setText(SubjectDN);

		TextView tv_serial = binding.details.detailCertValueSerial;
		tv_serial.setText(serial);
		TextView tv_start = binding.details.detailCertValueStart;
		tv_start.setText(certStart);
		TextView tv_end = binding.details.detailCertValueEnd;
		tv_end.setText(certEnd);
	}

	/**
	 * ██ 获取 权限信息 ██
	 */
	private void getPermissionList() {
		PackageInfo packageInfo;
		try {packageInfo = getPackageManager().getPackageInfo(currectPkgName,PackageManager.GET_PERMISSIONS);}    //获得包的所有内容信息类
		catch (PackageManager.NameNotFoundException e) {return;}

		final String[] permissions = packageInfo.requestedPermissions;
		if (permissions == null) {
			return;
		}
		ArrayList<String> date = new ArrayList<>(Arrays.asList(permissions));
		ListView list1 = binding.testListview1;
		AppDetailListAdapter tempAdapter = new AppDetailListAdapter(this,date);
		list1.setAdapter(tempAdapter);
		list1.setOnItemClickListener((parent,view,position,id) -> {
			String temp = (String) tempAdapter.getItem(position);
			AppUtil.copyCip(AppDetailActivity.this,temp);
			ShowToast.toast(AppDetailActivity.this,getString(R.string.clipboard_value, temp));
		});
	}

	/**
	 * ██ 获取 活动信息 ██
	 */
	private void getActivitiesList() {
		PackageInfo packageInfo;
		try {packageInfo = getPackageManager().getPackageInfo(currectPkgName,PackageManager.GET_ACTIVITIES);}    //获得包的所有内容信息类
		catch (PackageManager.NameNotFoundException e) {return;}

		ActivityInfo[] permissions = packageInfo.activities;
		if (permissions == null) {
			permissions = getPackageManager().getPackageArchiveInfo(selDir,PackageManager.GET_ACTIVITIES).activities;
		}
		if (permissions == null) {
			return;
		}

		ArrayList<String> date = new ArrayList<>();
		for (final ActivityInfo info : permissions) {
			date.add(info.name);
		}
		ListView list1 = binding.testListview2;
		AppDetailListAdapter tempAdapter = new AppDetailListAdapter(this,date);
		list1.setAdapter(tempAdapter);
		list1.setOnItemClickListener((parent,view,position,id) -> {
			String temp = (String) tempAdapter.getItem(position);
			AppUtil.copyCip(AppDetailActivity.this,temp);
			ShowToast.toast(AppDetailActivity.this,getString(R.string.clipboard_value, temp));
		});
	}

	/**
	 * ██ 获取 服务信息 ██
	 */
	private void getServicesList() {
		PackageInfo packageInfo;
		try {packageInfo = getPackageManager().getPackageInfo(currectPkgName,PackageManager.GET_SERVICES);}    //获得包的所有内容信息类
		catch (PackageManager.NameNotFoundException e) {return;}

		ServiceInfo[] permissions = packageInfo.services;
		if (permissions == null) {
			permissions = getPackageManager().getPackageArchiveInfo(selDir,PackageManager.GET_SERVICES).services;
		}
		if (permissions == null) {
			return;
		}

		ArrayList<String> date = new ArrayList<>();
		for (final ServiceInfo info : permissions) {
			date.add(info.name);
		}
		ListView list1 = binding.testListview3;
		AppDetailListAdapter tempAdapter = new AppDetailListAdapter(this,date);
		list1.setAdapter(tempAdapter);
		list1.setOnItemClickListener((parent,view,position,id) -> {
			String temp = (String) tempAdapter.getItem(position);
			AppUtil.copyCip(AppDetailActivity.this,temp);
			ShowToast.toast(AppDetailActivity.this,getString(R.string.clipboard_value, temp));
		});
	}

	/**
	 * ██ 获取 接收器信息 ██
	 */
	private void getReceiversList() {
		PackageInfo packageInfo;
		try {packageInfo = getPackageManager().getPackageInfo(currectPkgName,PackageManager.GET_RECEIVERS);}    //获得包的所有内容信息类
		catch (PackageManager.NameNotFoundException e) {return;}

		ActivityInfo[] permissions = packageInfo.receivers;
		if (permissions == null) {
			permissions = getPackageManager().getPackageArchiveInfo(selDir,PackageManager.GET_RECEIVERS).receivers;
		}
		if (permissions == null) {
			return;
		}

		ArrayList<String> date = new ArrayList<>();
		for (final ActivityInfo info : permissions) {
			date.add(info.name);
		}
		ListView list1 = binding.testListview4;
		AppDetailListAdapter tempAdapter = new AppDetailListAdapter(this,date);
		list1.setAdapter(tempAdapter);
		list1.setOnItemClickListener((parent,view,position,id) -> {
			String temp = (String) tempAdapter.getItem(position);
			AppUtil.copyCip(AppDetailActivity.this,temp);
			ShowToast.toast(AppDetailActivity.this,getString(R.string.clipboard_value, temp));
		});
	}

	/**
	 * ██ 获取 提供者信息 ██
	 */
	private void getProvidersList() {
		PackageInfo packageInfo;
		try {packageInfo = getPackageManager().getPackageInfo(currectPkgName,PackageManager.GET_PROVIDERS);}    //获得包的所有内容信息类
		catch (PackageManager.NameNotFoundException e) {return;}

		ProviderInfo[] permissions = packageInfo.providers;
		if (permissions == null) {
			permissions = getPackageManager().getPackageArchiveInfo(selDir,PackageManager.GET_PROVIDERS).providers;
		}
		if (permissions == null) {
			return;
		}

		ArrayList<String> date = new ArrayList<>();
		for (final ProviderInfo info : permissions) {
			date.add(info.name);
		}
		ListView list1 = binding.testListview5;
		AppDetailListAdapter tempAdapter = new AppDetailListAdapter(this,date);
		list1.setAdapter(tempAdapter);
		list1.setOnItemClickListener((parent,view,position,id) -> {
			String temp = (String) tempAdapter.getItem(position);
			AppUtil.copyCip(AppDetailActivity.this,temp);
			ShowToast.toast(AppDetailActivity.this,getString(R.string.clipboard_value, temp));
		});
	}

	/**
	 * ██ 获取 自启信息 ██
	 */
	private void getOpenList() {
		Bundle static_receiver_bundle = EnvironmentUtil.getStaticRegisteredReceiversOfBundleTypeForPackageName(this,currectPkgName);
		final Set<String> keys = static_receiver_bundle.keySet();

		StringBuilder str = new StringBuilder();
		for (String info : keys) {
			str.append(info).append("\n");
		}

		TextView tv_md5 = binding.details.detailOpenValue;
		tv_md5.setText(str.toString());
	}

	@Override
	public void onWindowFirstFocusChanged() {
		// 调整顶部空白占位 大小
	}

	public void onLinCopyClick(View v) {
		String value = ((TextView) ((LinearLayout) v).getChildAt(1)).getText().toString();
		if (!TextUtils.isEmpty(value)) {
			clip2ClipboardAndShowSnackbar(value);
		}
	}

	/**
	 * ██ 复制到剪贴板 并弹出小吃街 ██
	 */
	private void clip2ClipboardAndShowSnackbar(String s) {
		try {
			ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
			manager.setPrimaryClip(ClipData.newPlainText("message",s));
			ShowToast.toast(this,getString(R.string.snack_bar_clipboard));
		}
		catch (Exception e) {
			Log.w(TAG,"clip2ClipboardAndShowSnackbar: 复制到剪贴版出错" + e.getClass().getSimpleName());
		}
	}

	/** ██ 菜单相关 ██ */
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		switch (item.getItemId()) {
			case android.R.id.home: {
				onBackPressed();
				break;
			}
			default:
				break;
		}
		return super.onOptionsItemSelected(item);
	}
}

// TODO: 2023/2/22 getDataObbSizeAndFillView()
