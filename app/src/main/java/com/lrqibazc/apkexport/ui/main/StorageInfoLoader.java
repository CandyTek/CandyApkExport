package com.lrqibazc.apkexport.ui.main;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.widget.ListView;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ViewFooterBinding;
import com.lrqibazc.apkexport.util.BackgroundWork;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ColorUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import java.text.DecimalFormat;

/** Owns the main list footer. Apply measurements and window changes only on the UI thread. */
final class StorageInfoLoader {
	private final MainActivity host;
	private ViewFooterBinding footer;
	private long apkBytes;
	private int generation;

	StorageInfoLoader(MainActivity host) {
		this.host = host;
	}

	void attach(ListView list, boolean watch) {
		footer = ViewFooterBinding.inflate(host.getLayoutInflater(), list, false);
		if (watch) {
			for (TextView view : new TextView[]{footer.viewfooterTextView1, footer.viewfooterTextView2,
					footer.viewfooterTextView3, footer.viewfooterTextView4, footer.viewfooterTextView5,
					footer.footerTextTag1, footer.footerTextTag2, footer.footerTextTag3, footer.footerTextTag4,
					footer.footerTextTag5}) view.setTextSize(10);
			footer.footerLin1.setPadding(0, 0, 0, ScreenUtil.getScreenRealHeight(host) / 2);
		}
		list.addFooterView(footer.getRoot(), null, false);
		measureStorage(true);
		applyAppearance();
	}

	void showApps(int count, long bytes) {
		apkBytes = bytes;
		footer.viewfooterTextView1.setText(String.valueOf(count));
		footer.viewfooterTextView2.setText(SettingUtil.getFormatSize(bytes));
	}

	void refreshFooterText(boolean uninstall, long removedBytes) {
		showApps(host.mListAppInfo.size(), Math.max(0, apkBytes - removedBytes));
		if (uninstall) measureStorage(false);
	}

	private void measureStorage(boolean prune) {
		int id = ++generation;
		Context app = host.getApplicationContext();
		BackgroundWork.submit(host, () -> {
			if (prune) ExportUtil.pruneShareCache(ExportUtil.shareCache(app));
			return new StatFs(Environment.getDataDirectory().getPath());
		}, (screen, stat) -> screen.storageInfo.showStorage(id, stat));
	}

	private void showStorage(int id, StatFs stat) {
		if (generation != id) return;
		long total = stat.getTotalBytes();
		long available = stat.getAvailableBytes();
		footer.viewfooterTextView3.setText(SettingUtil.getFormatSize(total));
		footer.viewfooterTextView4.setText(new DecimalFormat("0.##%").format(1 - available / (double) Math.max(1, total)));
		footer.viewfooterTextView5.setText(SettingUtil.getFormatSize(available));
	}

	private void applyAppearance() {
		if (!host.isWhiteTheme) {
			String name = host.getString(R.string.app_name);
			int color = ThemeUtil.getAttrColor(host, android.R.attr.colorPrimary);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				host.setTaskDescription(new ActivityManager.TaskDescription(name, R.drawable.ic_launcher, color));
			} else {
				Context app = host.getApplicationContext();
				BackgroundWork.submit(host, () -> BitmapUtil.drawableToBitmap(
						app.getApplicationInfo().loadIcon(app.getPackageManager()), 192), (screen, icon) -> {
					try {
						screen.setTaskDescription(new ActivityManager.TaskDescription(name, icon, color));
					} catch (IllegalArgumentException invalidIcon) {
						// Some Android 7 launchers reject a custom task icon. Keep the default.
					}
				});
			}
		}
		if (host.isDarkMode) return;
		if (host.mainBackgroundMode == 3) {
			String path = host.strMainBgPic;
			BackgroundWork.submit(host, () -> BitmapFactory.decodeFile(path), (screen, bitmap) -> {
				if (bitmap != null) screen.getWindow().setBackgroundDrawable(new BitmapDrawable(screen.getResources(), bitmap));
			});
		} else if (host.mainBackgroundMode == 2 && !host.mainBgColor.isEmpty()) {
			String color = host.mainBgColor;
			try {
				host.getWindow().getDecorView().setBackgroundColor(Color.parseColor(color.startsWith("#") ? color : "#" + color));
			} catch (IllegalArgumentException invalidColor) {
				// Retain the theme background if a legacy preference is malformed.
			}
		} else if (host.mainBackgroundMode == 1) {
			int accent = ThemeUtil.getAttrColor(host, android.R.attr.colorAccent);
			host.getWindow().getDecorView().setBackgroundColor(ColorUtil.getMaterialColorLevel(accent, host.mainBgColorMDThemeValue));
		}
	}
}
