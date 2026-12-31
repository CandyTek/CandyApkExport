package com.lrqibazc.apkexport.ui.main;

import android.os.Build;
import android.util.Log;
import android.view.View;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Constants;
import com.lrqibazc.apkexport.data.DatabaseHelper;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.sort.AppSorter;
import com.lrqibazc.apkexport.util.AppListLoader;
import com.lrqibazc.apkexport.util.DialogUtil;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.util.List;

final class AppScan {
	private final MainActivity host;
	private int generation;

	AppScan(MainActivity host) {
		this.host = host;
	}

	void start() {
		if (SettingUtil.privacyAccepted() || Constants.IS_TEST_MODE_DONT_DISPLAY_FIRSTOPEN_TIPS) {
			load();
		} else {
			if (Build.VERSION.SDK_INT < 23 && host.isOpenFirstApp) SettingUtil.setDarkStatusBar(true);
			DialogUtil.showPrivacyDialog(host, host.isOpenFirstApp, host.isWatchDevice, this::load);
		}
	}

	private void load() {
		int id = ++generation;
		int sort = host.defSortValue == 999 ? host.saveSortValue : host.defSortValue;
		host.binding.scanStatus.setVisibility(View.VISIBLE);
		host.binding.scanStatus.setText(R.string.scan_loading);
		host.binding.scanStatus.setOnClickListener(null);
		if (host.isOpenFirstApp) {
			firstScan(id, sort);
			return;
		}
		host.executor.execute(() -> {
			long started = System.currentTimeMillis();
			try (DatabaseHelper db = new DatabaseHelper(host.getApplicationContext())) {
				List<AppInfo> rows = AppListLoader.load(host.getApplicationContext(), db,
						SettingUtil.lastLabelUpdate());
				AppSorter.mainListInfoSort(rows, sort);
				host.mHandler.post(() -> {
					if (current(id)) display(rows, started);
				});
			} catch (RuntimeException failed) {
				host.mHandler.post(() -> failed(id, failed));
			}
		});
	}

	/** After consent, finish every row (including offscreen icons) before publishing the list. */
	private void firstScan(int id, int sort) {
		long started = System.currentTimeMillis();
		List<AppInfo> rows;
		try {
			AppListLoader loader = new AppListLoader(host.getApplicationContext(), host.helper,
					SettingUtil.lastLabelUpdate());
			rows = loader.readAll(host.isDispAppIcon ? host.iconExporter.preload(loader.packageCount()) : null);
			AppSorter.mainListInfoSort(rows, sort);
		} catch (RuntimeException error) {
			failed(id, error);
			return;
		}
		host.mIsIconLoadDone = true;
		display(rows, started);
	}

	private void failed(int id, RuntimeException error) {
		if (!current(id)) return;
		Log.w("AppScan", error.getClass().getSimpleName());
		host.binding.scanStatus.setText(R.string.scan_failed);
		host.binding.scanStatus.setOnClickListener(v -> load());
	}

	private boolean current(int id) {
		return id == generation && !host.isActivityFinished && !host.isFinishing() && !host.isDestroyed();
	}

	private void display(List<AppInfo> rows, long started) {
		SettingUtil.setLastLabelUpdate(started);
		SettingUtil.setFirstLaunch(false);
		host.binding.scanStatus.setText(R.string.scan_empty);
		host.binding.scanStatus.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
		host.mListAppInfo = rows;
		long total = 0;
		for (AppInfo app : rows) {
			total += app.getSize();
		}
		if (host.isDispAppIcon && !host.isOpenFirstApp) host.iconExporter.prepare(rows);
		host.appAdapter.replaceRows(rows, host.searchView == null ? "" : host.searchView.getQuery().toString());
		host.mIsMoreInfosLoadDone = true;
		host.mHandler.sendEmptyMessage(MainActivity.SEND_OPEN_DRAWER_SORT);
		host.storageInfo.showApps(rows.size(), total);
	}
}
