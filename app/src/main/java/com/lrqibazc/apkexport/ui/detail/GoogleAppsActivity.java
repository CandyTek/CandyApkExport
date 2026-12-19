package com.lrqibazc.apkexport.ui.detail;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Html;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityNormalListviewBinding;
import com.lrqibazc.apkexport.databinding.ListitemGoogleBinding;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.DialogUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ListFont;
import com.lrqibazc.apkexport.util.ThemeUtil;
import com.lrqibazc.apkexport.view.AppRowViews;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;
import com.lrqibazc.apkexport.util.BackgroundWork;

public class GoogleAppsActivity extends Activity {
	private Future<?> loading;
	private ActivityNormalListviewBinding binding;

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this, 0);
		binding = ActivityNormalListviewBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this, 1);
		ThemeUtil.setActionBarHomeIndicator(this);

		Context app = getApplicationContext();
		loading = BackgroundWork.submit(this, () -> googleApps(app), GoogleAppsActivity::show);
	}

	private void show(List<AppInfo> rows) {
		binding.listviewApp2333.setAdapter(new AppAdapter(rows));
		binding.listviewApp2333.setOnItemClickListener((parent, view, position, id) -> {
			try {
				startActivity(AppUtil.getAppMarketIntent(rows.get(position).getPkgName(), ""));
			} catch (ActivityNotFoundException | SecurityException unavailable) {
				DialogUtil.toast(getString(R.string.google_market_missing));
			}
		});
	}

	@Override protected void onDestroy() {
		loading.cancel(true);
		super.onDestroy();
	}

	private static List<AppInfo> googleApps(Context app) {
		List<AppInfo> installed = new ArrayList<>();
		List<AppInfo> missing = new ArrayList<>();
		PackageManager pm = app.getPackageManager();
		SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
		String[] packages = {"com.google.android.gms", "com.android.vending",
				"com.google.android.gsf.login", "com.google.android.gsf"};
		int[] labels = {R.string.google_play_services, R.string.google_play_store,
				R.string.google_accounts, R.string.google_framework};
		for (int i = 0; i < packages.length && !Thread.currentThread().isInterrupted(); i++) {
			AppInfo row = new AppInfo();
			row.setPkgName(packages[i]);
			Drawable icon;
			try {
				PackageInfo info = pm.getPackageInfo(packages[i], 0);
				ApplicationInfo application = info.applicationInfo;
				row.setVersionStr(info.versionName + " (" + info.versionCode + ")");
				row.setTimeStr(app.getString(R.string.google_updated, format.format(info.lastUpdateTime)));
				row.setSplitSourceDirs(application.splitSourceDirs);
				row.setSize(ExportUtil.totalApkSize(application.sourceDir, application.splitSourceDirs));
				boolean system = (application.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
				row.setLabel(TextUtils.htmlEncode(application.loadLabel(pm).toString())
						+ (application.enabled ? "<br><font color='green'>" : "<br><font color='blue'>")
						+ app.getString(application.enabled ? R.string.google_enabled : R.string.google_disabled)
						+ "</font> " + app.getString(system ? R.string.activity_detail_is_system_app : R.string.google_user));
				icon = application.loadIcon(pm);
				installed.add(row);
			} catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
				row.setSizeStr("");
				row.setLabel(app.getString(labels[i]) + "<br>" + app.getString(unavailable instanceof SecurityException
						? R.string.google_unknown : R.string.google_missing));
				icon = pm.getDefaultActivityIcon();
				missing.add(row);
			}
			if (icon != null) row.setIcon2(BitmapUtil.drawableToBitmap(icon, 192));
		}
		installed.addAll(missing);
		return installed;
	}

	@Override public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() != android.R.id.home) return super.onOptionsItemSelected(item);
		finish();
		return true;
	}

	private final class AppAdapter extends BaseAdapter {
		private final List<AppInfo> rows;

		AppAdapter(List<AppInfo> rows) { this.rows = rows; }
		@Override public int getCount() { return rows.size(); }
		@Override public AppInfo getItem(int position) { return rows.get(position); }
		@Override public long getItemId(int position) { return position; }

		@Override public View getView(int position, View convertView, ViewGroup parent) {
			ListitemGoogleBinding item;
			if (convertView == null) {
				item = ListitemGoogleBinding.inflate(getLayoutInflater(), parent, false);
				ListFont.apply(item.tvAppLabel, item.tvPkgName, item.tvVersion, item.tvApptime, item.tvAppsize);
				item.getRoot().setTag(item);
			} else {
				item = (ListitemGoogleBinding) convertView.getTag();
			}
			AppInfo row = getItem(position);
			item.browseappitemImageView1.setImageBitmap(row.getIcon2());
			item.tvAppLabel.setText(Html.fromHtml(row.getLabel()));
			item.tvPkgName.setText(row.getPkgName());
			item.tvVersion.setText(row.getVersionStr());
			AppRowViews.bindPackageSize(item.tvAppsize, item.tvAppLabel, row);
			item.tvApptime.setText(row.getTimeStr());
			return item.getRoot();
		}
	}
}
