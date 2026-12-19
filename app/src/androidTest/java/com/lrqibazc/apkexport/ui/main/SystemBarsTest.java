package com.lrqibazc.apkexport.ui.main;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.SettingUtil;

import org.junit.Test;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class SystemBarsTest {
	@Test public void lightAndDarkWindowsReserveSystemBarsAndKeepDrawerIconsVisible() {
		assumeTrue(InstrumentationRegistry.getInstrumentation().getTargetContext()
				.getPackageName().endsWith(".p2test"));
		SharedPreferences prefs = SettingUtil.getDefaultSP();
		boolean accepted = prefs.getBoolean("UserAcceptPrivacy12", false);
		int theme = SettingUtil.mainTheme;
		boolean dark = SettingUtil.isDarkMode;
		boolean white = SettingUtil.isWhiteTheme;
		boolean nav = SettingUtil.isTransNavBar;
		boolean top = SettingUtil.isTransTopBar;
		try {
			prefs.edit().putBoolean("UserAcceptPrivacy12", true).commit();
			check(false, true);
			check(true, true);
			check(true, false);
		} finally {
			SettingUtil.mainTheme = theme;
			SettingUtil.isDarkMode = dark;
			SettingUtil.isWhiteTheme = white;
			SettingUtil.isTransNavBar = nav;
			SettingUtil.isTransTopBar = top;
			prefs.edit().putBoolean("UserAcceptPrivacy12", accepted).commit();
		}
	}

	private static void check(boolean dark, boolean transparent) {
		SettingUtil.mainTheme = dark ? R.style.DarkMode01 : R.style.WhiteTheme;
		SettingUtil.isWhiteTheme = !dark;
		SettingUtil.isDarkMode = dark;
		SettingUtil.isTransNavBar = transparent;
		SettingUtil.isTransTopBar = transparent;
		MainActivity page = Ui.launch(MainActivity.class, new Intent());
		try {
			Ui.await("main list and window", () -> page.hasWindowFocus() && page.appAdapter.getCount() > 0);
			Ui.get(() -> {
				checkFlags(page.getWindow(), dark, page.isTransNavBar);
				int top = ScreenUtil.getStatusBarHeight(page);
				int bottom = ScreenUtil.getNavigationBarHeight(page);
				assertTrue(top >= 0 && bottom >= 0 && top + bottom < ScreenUtil.getDrawerHeight(page));
				if (Build.VERSION.SDK_INT >= 30) {
					WindowInsets insets = page.getWindow().getDecorView().getRootWindowInsets();
					assertNotNull(insets);
					assertEquals(insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()
							| WindowInsets.Type.displayCutout()).top, top);
					assertEquals(insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()
							| WindowInsets.Type.displayCutout()).bottom, bottom);
				}
				if (page.isTransNavBar) {
					assertTrue(page.binding.mainBlankSpace1.getLayoutParams().height >= bottom);
					assertTrue(page.binding.topBarSpace.getLayoutParams().height >= top);
				}
				Dialog drawer = page.moreDrawer.show();
				checkFlags(drawer.getWindow(), dark, true);
				assertEquals(bottom, drawer.findViewById(android.R.id.content).getPaddingBottom());
				page.moreDrawer.dismiss();
				drawer = page.sortDrawer.show();
				checkFlags(drawer.getWindow(), dark, true);
				assertEquals(bottom, drawer.findViewById(android.R.id.content).getPaddingBottom());
				page.sortDrawer.dismiss();
				return null;
			});
		} finally {
			Ui.finish(page);
		}
	}

	private static void checkFlags(Window window, boolean dark, boolean overlay) {
		int flags = window.getDecorView().getSystemUiVisibility();
		assertEquals(overlay, (flags & View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION) != 0);
		if (Build.VERSION.SDK_INT >= 23) {
			assertEquals(!dark, (flags & View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) != 0);
		}
		if (Build.VERSION.SDK_INT >= 26) {
			assertEquals(!dark, (flags & View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) != 0);
		}
	}
}
