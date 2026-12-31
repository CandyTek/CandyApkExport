package com.lrqibazc.apkexport.ui.main;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Debug;
import android.os.Environment;
import android.os.SystemClock;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ListView;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleCallback;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitor;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.util.BackgroundWork;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import com.lrqibazc.apkexport.databinding.BottomsheetClickMenuBinding;
import com.lrqibazc.apkexport.databinding.DialogClickMenuWearableBinding;
import com.lrqibazc.apkexport.databinding.DirectoryFilterBinding;
import com.lrqibazc.apkexport.databinding.DrawerMoreBinding;
import com.lrqibazc.apkexport.databinding.DrawerSortBinding;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.sort.AppSorter;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.view.DoubleSeekBar;
import com.lrqibazc.apkexport.view.RowSelection;

import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class ListDeviceTest {
	private final Instrumentation runner = InstrumentationRegistry.getInstrumentation();
	private final Context app = runner.getTargetContext();

	private static AppInfo row(int number) {
		AppInfo item = new AppInfo();
		item.setLabel("Fixture " + number);
		item.setLabelPinyin("fixture" + number);
		item.setPkgName("fixture.app" + number);
		item.setSize(4096L);
		item.setVersionStr("1.0");
		item.setTimeStr("2026-12-16");
		return item;
	}

	private static MainAppAdapter adapter(Context context, ListView list, List<AppInfo> rows, int layout) {
		return new MainAppAdapter(context, rows, false, layout, false, -1, false, true, false, null,
				list, new RowSelection(list, active -> {}));
	}

	@Test public void drawersAndRecycledRowsIncludeWatchAndAccessibilityVariants() {
		runner.runOnMainSync(() -> {
			Context context = new ContextThemeWrapper(app, R.style.WhiteTheme);
			LayoutInflater inflater = LayoutInflater.from(context);
			DrawerMoreBinding.inflate(inflater);
			DrawerSortBinding drawer = DrawerSortBinding.inflate(inflater);
			BottomsheetClickMenuBinding.inflate(inflater);
			DialogClickMenuWearableBinding.inflate(inflater);
			assertTrue(drawer.seekbar2.isFocusable());
			ListView list = new ListView(context);
			AppInfo split = row(1);
			split.setSplitSourceDirs(new String[]{"split.apk"});
			for (int layout : new int[] {
				R.layout.appitem_accessibility, R.layout.appitem_card1_ir, R.layout.appitem_card2_ir,
				R.layout.appitem_card3_ir, R.layout.appitem_card4_ir, R.layout.appitem_card5_ir,
				R.layout.appitem_card6_ir, R.layout.appitem_card7_ir, R.layout.appitem_card8_ir,
				R.layout.appitem_card9, R.layout.appitem_cl_orange, R.layout.appitem_color1_ir,
				R.layout.appitem_color2_ir, R.layout.appitem_default, R.layout.appitem_list01_ir,
				R.layout.appitem_list02_ir, R.layout.appitem_list03_ir, R.layout.appitem_list04_ir,
				R.layout.appitem_list05_ir, R.layout.appitem_list06_ir, R.layout.appitem_more01,
				R.layout.appitem_more02, R.layout.appitem_pure1_ir, R.layout.appitem_pure2_ir,
				R.layout.appitem_wear01_ir,
			}) {
				MainAppAdapter rows = adapter(context, list, Arrays.asList(split, row(2)), layout);
				View first = rows.getView(0, null, list);
				TextView size = first.findViewById(R.id.tvAppsize);
				TextView badge = size.getVisibility() == View.VISIBLE ? size : first.findViewById(R.id.tvAppLabel);
				assertEquals(SettingUtil.getFormatSize(split.getSize()), size.getText().toString());
				assertNotNull(badge.getCompoundDrawablesRelative()[0]);
				assertTrue(badge.getContentDescription().toString().contains(".apks"));
				assertSame(first, rows.getView(1, first, list));
				assertFalse(size.getText().toString().contains(".apk"));
				assertNull(badge.getCompoundDrawablesRelative()[0]);
				assertNull(badge.getContentDescription());
				assertEquals(0, badge.getCompoundDrawablePadding());
				rows.getView(0, first, list);
				assertNotNull(badge.getCompoundDrawablesRelative()[0]);
			}
		});
	}

	@Test public void sdkSliderUsesRealStepsAndResetsBothEndsAfterResizing() {
		Ui.get(() -> {
			Context context = new ContextThemeWrapper(app, R.style.WhiteTheme);
			DoubleSeekBar slider = DrawerSortBinding.inflate(LayoutInflater.from(context)).seekbar2;
			int[] selected = new int[2];
			slider.setLevels(new int[]{21, 33, 37, 10000}, (low, high, committed) -> {
				if (committed) {
					selected[0] = low;
					selected[1] = high;
				}
			});
			assertArrayEquals(new int[]{21, 10000}, selected);
			assertTrue(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
			assertTrue(slider.performClick());
			assertTrue(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
			slider.layout(0, 0, 510, 160);
			slider.layout(0, 0, 810, 160);
			assertArrayEquals(new int[]{33, 37}, selected);
			assertTrue(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
			assertTrue(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
			assertArrayEquals(new int[]{33, 33}, selected);
			slider.reset();
			assertArrayEquals(new int[]{21, 10000}, selected);
			slider.setLevels(new int[]{36}, null);
			assertFalse(slider.isEnabled());
			return null;
		});
	}

	@Test public void nightDrawersAndWatchMenuFitSmallViewport() {
		runner.runOnMainSync(() -> {
			Configuration cfg = new Configuration(app.getResources().getConfiguration());
			cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
			cfg.screenWidthDp = 260;
			cfg.screenHeightDp = 460;
			cfg.fontScale = 1.5f;
			Context night = new ContextThemeWrapper(app.createConfigurationContext(cfg), R.style.DarkMode01);
			assertTrue(SettingUtil.isDarkMode(night, "2100001"));
			LayoutInflater inflater = LayoutInflater.from(night);
			DrawerSortBinding sort = DrawerSortBinding.inflate(inflater);
			TextView folder = DirectoryFilterBinding.inflate(inflater, sort.filterRGApkTwoDir, false).getRoot();
			folder.setText("/system_ext/very_long_test_folder_name_with_multiple_parts");
			sort.filterRGApkTwoDir.addView(folder);
			float density = night.getResources().getDisplayMetrics().density;
			int w = Math.round(cfg.screenWidthDp * density);
			int h = Math.round(cfg.screenHeightDp * density);
			DialogClickMenuWearableBinding watch = DialogClickMenuWearableBinding.inflate(inflater);
			for (View panel : new View[]{DrawerMoreBinding.inflate(inflater).getRoot(),
					sort.getRoot(), watch.getRoot()}) {
				panel.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
						View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
				panel.layout(0, 0, w, panel.getMeasuredHeight());
				assertTrue(panel.getHeight() > 0 && panel.getHeight() <= h);
			}
			assertTrue(sort.seekbar2.getWidth() > 0);
			int target = Math.round(48 * density);
			assertEquals(sort.filterRbAllSU.getHeight(), sort.filterCBAllTwoDir.getHeight());
			assertTrue(folder.getLineCount() > 1);
			assertTrue(folder.getHeight() >= target);
			assertTrue(folder.getRight() <= sort.filterRGApkTwoDir.getWidth());
			assertTrue(folder.getBottom() <= sort.filterRGApkTwoDir.getHeight());
			assertTrue(folder.getTop() >= sort.filterCBAllTwoDir.getBottom());
			assertTrue(sort.sortCheck.getMeasuredHeight() >= target);
			assertTrue(watch.btnBottomshMore01.getMeasuredHeight() >= target);
			assertEquals(night.getString(R.string.ui_next_page), watch.btnBottomshMore01.getContentDescription());
			assertTrue(sort.seekbar2.getLayoutParams().height >= target);
			CharSequence lower = sort.seekbar2.getContentDescription();
			assertNotNull(lower);
			assertTrue(sort.seekbar2.performClick());
			assertFalse(lower.equals(sort.seekbar2.getContentDescription()));
		});
	}

	@Test public void shareSwitchHasAnAccessibleNameAndTouchTargetInBothOrientations() {
		Ui.get(() -> {
			for (int orientation : new int[]{Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE}) {
				Configuration cfg = new Configuration(app.getResources().getConfiguration());
				cfg.orientation = orientation;
				Context context = new ContextThemeWrapper(app.createConfigurationContext(cfg), R.style.WhiteTheme);
				View root = LayoutInflater.from(context).inflate(R.layout.activity_qrcodetest, null);
				android.widget.Switch toggle = root.findViewById(R.id.fragment_status_switch);
				assertEquals(context.getString(R.string.start_server), toggle.getText());
				assertTrue(toggle.isClickable());
				assertTrue(toggle.getLayoutParams().height >= Math.round(48 * context.getResources().getDisplayMetrics().density));
				assertEquals(context.getString(R.string.qr_actions),
						root.findViewById(R.id.qrcode_imgbtn1).getContentDescription());
			}
			return null;
		});
	}

	@Test public void snapshotsExcludeHeadersAndFooters() {
		runner.runOnMainSync(() -> {
			for (boolean header : new boolean[]{true, false}) {
				ListView list = new ListView(app);
				if (header) {
					list.addHeaderView(new View(app));
					list.addFooterView(new View(app));
				}
				List<String> rows = new ArrayList<>(Arrays.asList("a", "b", "c"));
				list.setAdapter(new android.widget.ArrayAdapter<>(app, android.R.layout.simple_list_item_1, rows));
				list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
				list.setItemChecked(0, true);
				list.setItemChecked(list.getHeaderViewsCount() + 1, true);
				if (header) list.setItemChecked(4, true);
				List<String> snapshot = new RowSelection(list, on -> {}).snapshot(rows);
				rows.clear();
				assertEquals(header ? Arrays.asList("b") : Arrays.asList("a", "b"), snapshot);
			}
		});
	}

	@Test public void lateStorageResultCannotUpdateADestroyedFooter() throws Exception {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		SettingUtil.getDefaultSP().edit().putBoolean("UserAcceptPrivacy12", true).commit();
		MainActivity screen = Ui.launch(MainActivity.class, new Intent());
		CountDownLatch release = new CountDownLatch(1);
		AtomicBoolean delivered = new AtomicBoolean();
		Future<?> loading = BackgroundWork.submit(screen, () -> {
			try {
				return release.await(30, TimeUnit.SECONDS);
			} catch (InterruptedException e) {
				throw new AssertionError(e);
			}
		}, (owner, result) -> {
			delivered.set(true);
			owner.storageInfo.showApps(1, 1024L);
		});
		try {
			Ui.finish(screen);
		} finally {
			release.countDown();
		}
		loading.get(10, TimeUnit.SECONDS);
		runner.waitForIdleSync();
		assertFalse(delivered.get());
	}

	@Test public void firstLaunchLoadsEvenOffscreenIconsBeforeTheListIsPublished() {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		android.content.SharedPreferences prefs = SettingUtil.getDefaultSP();
		String first = prefs.getString("FirstOpenMainApp", null);
		boolean icons = SettingUtil.showAppIcons();
		prefs.edit().putBoolean("UserAcceptPrivacy12", true).putString("FirstOpenMainApp", "0")
				.putBoolean("Main_DispAppIcon", true).commit();
		MainActivity page = Ui.launch(MainActivity.class, new Intent());
		try {
			Ui.await("full first scan", () -> page.mIsMoreInfosLoadDone);
			Ui.get(() -> {
				assertTrue(page.isOpenFirstApp);
				assertFalse(SettingUtil.isFirstLaunch());
				assertTrue(page.mIsIconLoadDone);
				assertFalse(page.mListAppInfo.isEmpty());
				for (AppInfo row : page.mListAppInfo) {
					assertNotNull(row.getPkgName(), page.iconExporter.cached(row.getPkgName()));
				}
				return null;
			});
		} finally {
			Ui.finish(page);
			prefs.edit().putString("FirstOpenMainApp", first).putBoolean("Main_DispAppIcon", icons).commit();
		}
	}

	@Test public void removedRowStaysGoneAfterSearchAndSettingsFallbacksDoNotRewriteOldValues() {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		android.content.SharedPreferences prefs = SettingUtil.getDefaultSP();
		String[] keys = {"IconCacheMode1", "ListItem_Radius", "Drawer_PortraitWidth", "OpenSort", "XmlViewerZoom1"};
		java.util.Map<String, ?> saved = prefs.getAll();
		prefs.edit().putBoolean("UserAcceptPrivacy12", true).putInt(keys[0], 1)
				.putString(keys[1], "4.5").putString(keys[2], "NaN").putString(keys[3], "broken")
				.putString(keys[4], "").commit();
		MainActivity screen = null;
		try {
			assertEquals(1895, SettingUtil.iconCacheMode());
			assertEquals(5, SettingUtil.itemRadius(0));
			assertEquals(0.79f, SettingUtil.drawerWidth(false), 0.0f);
			assertEquals(999, SettingUtil.openSort());
			assertEquals(210, SettingUtil.xmlZoom());
			assertEquals("broken", prefs.getString(keys[3], null));
			screen = Ui.launch(MainActivity.class, new Intent());
			MainActivity owner = screen;
			Ui.await("loaded", () -> owner.mIsMoreInfosLoadDone);
			Ui.get(() -> {
				owner.mListAppInfo = new java.util.ArrayList<>(Arrays.asList(row(1), row(2)));
				owner.appAdapter.replaceRows(owner.mListAppInfo, "");
				owner.appAdapter.getFilter().filter("fixture");
				owner.removeUninstalledPackage("fixture.app1");
				owner.removeUninstalledPackage("fixture.app1");
				return null;
			});
			Ui.await("remaining row", () -> owner.appAdapter.getCount() == 1
					&& owner.appAdapter.originalInfo.size() == 1 && owner.appAdapter.filterInfo.size() == 1
					&& owner.appAdapter.mListAppInfo.get(0).getPkgName().equals("fixture.app2"));
		} finally {
			if (screen != null) Ui.finish(screen);
			android.content.SharedPreferences.Editor edit = prefs.edit();
			for (String key : keys) {
				Object value = saved.get(key);
				if (value instanceof String) edit.putString(key, (String) value);
				else if (value instanceof Integer) edit.putInt(key, (Integer) value);
				else edit.remove(key);
			}
			edit.commit();
		}
	}

	@Test public void searchShortcutsAndRangeUseOnlyFilteredApplications() {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		android.content.SharedPreferences prefs = SettingUtil.getDefaultSP();
		boolean old = prefs.getBoolean("SearchSubmitClickFirstItem", false);
		prefs.edit().putBoolean("UserAcceptPrivacy12", true)
				.putBoolean("SearchSubmitClickFirstItem", true).commit();
		MainActivity screen = (MainActivity) runner.startActivitySync(
				new Intent(app, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
		try {
			com.lrqibazc.apkexport.testing.Ui.await("loaded", () -> screen.mIsMoreInfosLoadDone && screen.hasWindowFocus());
			List<AppInfo> rows = Arrays.asList(row(10), row(11), row(12), row(13), row(20));
			runner.runOnMainSync(() -> {
				screen.mFastClickGo = 8;
				screen.appAdapter.replaceRows(rows, "");
				screen.menuItem.expandActionView();
				screen.searchView.setQuery("fixture.app1", false);
			});
			com.lrqibazc.apkexport.testing.Ui.await("four matches", () -> screen.appAdapter.getCount() == 4);
			runner.runOnMainSync(() -> {
				ListView list = screen.binding.listviewApp;
				int start = list.getHeaderViewsCount();
				android.content.ClipboardManager clipboard =
						(android.content.ClipboardManager) app.getSystemService(Context.CLIPBOARD_SERVICE);
				list.performItemClick(null, start + 1, 0);
				assertEquals("fixture.app11", clipboard.getPrimaryClip().getItemAt(0).getText().toString());
				screen.searchView.setQuery("fixture.app1", true);
				assertEquals("fixture.app10", clipboard.getPrimaryClip().getItemAt(0).getText().toString());
				android.widget.PopupMenu popup = new android.widget.PopupMenu(screen, list);
				popup.inflate(R.menu.main_menu_choice);
				List<AppInfo> matches = screen.appAdapter.mListAppInfo;
				list.setItemChecked(start, true);
				list.setItemChecked(start + 2, true);
				screen.selection.onActionItemClicked(null, popup.getMenu().findItem(R.id.main_choice5));
				assertEquals(rows.subList(0, 3), screen.selection.snapshot(matches));
				screen.selection.onActionItemClicked(null, popup.getMenu().findItem(R.id.main_choice4));
				assertEquals(rows.subList(3, 4), screen.selection.snapshot(matches));
				screen.selection.onActionItemClicked(null, popup.getMenu().findItem(R.id.main_choice3));
				assertEquals(rows.subList(0, 4), screen.selection.snapshot(matches));
				assertFalse(list.isItemChecked(0));
				assertFalse(list.isItemChecked(start + matches.size()));
				screen.selection.finish();
				assertTrue(screen.selection.snapshot(matches).isEmpty());
			});
		} finally {
			runner.runOnMainSync(screen::finish);
			prefs.edit().putBoolean("SearchSubmitClickFirstItem", old).commit();
		}
	}

	@Test public void textExportCanRetryAndKeepsTheOriginalSelection() throws Exception {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		android.content.SharedPreferences prefs = SettingUtil.getDefaultSP();
		String saved = prefs.getString("font_zip", null);
		prefs.edit().putBoolean("UserAcceptPrivacy12", true).putString("font_zip", "?A-?P").commit();
		File out = new File(app.getExternalFilesDir(null), "retry-" + System.nanoTime());
		assertTrue(out.mkdir());
		File text = new File(out, "Text");
		assertTrue(text.createNewFile()); // Block directory creation without changing any permissions.
		MainActivity screen = (MainActivity) runner.startActivitySync(
				new Intent(app, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
		try {
			com.lrqibazc.apkexport.testing.Ui.await("loaded", () -> screen.mIsMoreInfosLoadDone && screen.hasWindowFocus());
			assertEquals(app.getString(R.string.failure_space),
					com.lrqibazc.apkexport.util.FailureMessage.describe(app, new java.io.IOException("ENOSPC")));
			for (int attempt = 0; attempt < 2; attempt++) {
				runner.runOnMainSync(() -> {
					screen.bkFolderPath = out.getPath().substring(Environment.getExternalStorageDirectory().getPath().length());
					screen.appAdapter.replaceRows(Arrays.asList(row(1), row(2), row(3)), "");
					ListView list = screen.binding.listviewApp;
					list.setItemChecked(list.getHeaderViewsCount() + 1, true);
					screen.menuSheets.showBatchMenu();
					screen.multiBtnExportTxt(null);
					assertTrue(screen.isBeingBackUp);
					screen.selection.finish();
					screen.appAdapter.replaceRows(Arrays.asList(row(3), row(1)), "fixture.app3");
				});
				awaitWindowFocus(screen, false);
				runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
				awaitWindowFocus(screen, true);
				if (attempt == 0) {
					assertTrue(text.isFile());
					assertTrue(text.delete());
				}
			}
			assertEquals(1, text.listFiles().length);
			try (java.io.BufferedReader reader = new java.io.BufferedReader(
					new java.io.FileReader(text.listFiles()[0]))) {
				assertEquals("1-fixture.app2", reader.readLine());
				assertNull(reader.readLine());
			}
		} finally {
			runner.runOnMainSync(screen::finish);
			prefs.edit().putString("font_zip", saved).commit();
			FileUtil.deleteFolder(out);
		}
	}

	@Test public void keyboardExportAndDrawerLifecycle() throws Exception {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		SettingUtil.getDefaultSP().edit().putBoolean("UserAcceptPrivacy12", true).commit();
		for (int i = 0; i < 100 && !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState()); i++) {
			SystemClock.sleep(100);
		}
		assertEquals("Writable emulator storage", Environment.MEDIA_MOUNTED, Environment.getExternalStorageState());
		File base = app.getExternalFilesDir(null);
		assertNotNull("External files directory", base);
		File out = new File(base, "selection-" + System.nanoTime());
		assertTrue("Create export fixture directory", out.mkdirs());
		MainActivity screen = (MainActivity) runner.startActivitySync(
				new Intent(app, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
		try {
			Ui.await("loaded main window", () -> screen.mIsMoreInfosLoadDone && screen.hasWindowFocus());
			verifyDrawerWindows(screen);
			runner.runOnMainSync(() -> {
				AppInfo fixture = row(1);
				fixture.setSourceDir(app.getApplicationInfo().sourceDir);
				fixture.setPkgName(app.getPackageName());
				screen.bkFolderPath = out.getAbsolutePath().substring(
						Environment.getExternalStorageDirectory().getAbsolutePath().length());
				screen.apkFileNameRule = "test-?A";
				screen.appAdapter.mListAppInfo = new ArrayList<>(Arrays.asList(fixture));
				screen.appAdapter.notifyDataSetChanged();
			});
			runner.waitForIdleSync();
			runner.runOnMainSync(() -> {
				ListView list = screen.binding.listviewApp;
				assertTrue(list.requestFocusFromTouch());
				list.setSelection(list.getHeaderViewsCount());
			});
			runner.waitForIdleSync();
			awaitWindowFocus(screen, true);
			com.lrqibazc.apkexport.testing.Ui.await("selected application row", () -> {
				ListView list = screen.binding.listviewApp;
				if (!list.hasFocus() || list.getSelectedItemPosition() != list.getHeaderViewsCount()) {
					list.requestFocusFromTouch();
					list.setSelection(list.getHeaderViewsCount());
					return false;
				}
				return true;
			});
			// Dispatch at the activity boundary. Some TV input methods intercept SPACE.
			runner.runOnMainSync(() -> {
				for (int action : new int[]{android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP}) {
					assertTrue(screen.dispatchKeyEvent(new android.view.KeyEvent(action, android.view.KeyEvent.KEYCODE_SPACE)));
				}
			});
			com.lrqibazc.apkexport.testing.Ui.await("space selected the row",
					() -> screen.selection.snapshot(screen.appAdapter.mListAppInfo).size() == 1);
			runner.runOnMainSync(() -> {
				assertEquals(1, screen.selection.snapshot(screen.appAdapter.mListAppInfo).size());
				assertTrue(screen.binding.btnFloatingBackUp.requestFocusFromTouch());
			});
			runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_DPAD_CENTER);
			File exported = new File(out, "test-1.apk");
			long expected = new File(app.getApplicationInfo().sourceDir).length();
			for (int i = 0; i < 150 && exported.length() != expected; i++) SystemClock.sleep(100);
			assertEquals(expected, exported.length());
			awaitWindowFocus(screen, false);
			runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_DPAD_DOWN);
			runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_DPAD_CENTER);
			awaitWindowFocus(screen, true);
			runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
			runner.waitForIdleSync();
			runner.runOnMainSync(() -> assertFalse(screen.selection.isActive()));
		} finally {
			runner.runOnMainSync(screen::finish);
			for (File file : out.listFiles()) file.delete();
			out.delete();
		}
	}

	private void verifyDrawerWindows(MainActivity screen) {
		android.app.Dialog more = Ui.get(screen.moreDrawer::show);
		awaitDialog(more);
		Ui.get(() -> {
			screen.moreDrawer.dismiss();
			return null;
		});
		awaitWindowFocus(screen, true);

		android.app.Dialog drawer = Ui.get(screen.sortDrawer::show);
		awaitDialog(drawer);
		Ui.get(() -> {
			// Android 5 needs real window attachment to initialize an accessibility node.
			View slider = drawer.findViewById(R.id.seekbar2);
			assertTrue(slider.isAttachedToWindow());
			AccessibilityNodeInfo info = slider.createAccessibilityNodeInfo();
			try {
				assertEquals(android.widget.SeekBar.class.getName(), info.getClassName());
				assertTrue(info.isScrollable());
				assertTrue((info.getActions() & AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) != 0);
				assertTrue((info.getActions() & AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) != 0);
			} finally {
				info.recycle();
			}
			View window = drawer.getWindow().getDecorView();
			drawer.onBackPressed();
			assertFalse(window.isAttachedToWindow());
			return null;
		});
		awaitWindowFocus(screen, true);
		assertSame(drawer, Ui.get(screen.sortDrawer::show));
		awaitDialog(drawer);
		Ui.get(() -> {
			screen.sortDrawer.dismiss();
			return null;
		});
		awaitWindowFocus(screen, true);

		android.app.Dialog menu = Ui.get(() -> {
			screen.selectedPackageName = app.getPackageName();
			screen.selectedLabel = "Fixture";
			return screen.menuSheets.showAppMenu();
		});
		awaitDialog(menu);
		Ui.get(() -> {
			screen.menuSheets.dismissAppMenu();
			assertFalse(menu.isShowing());
			return null;
		});
		awaitWindowFocus(screen, true);
	}

	private static void awaitDialog(android.app.Dialog dialog) {
		Ui.await("attached and focused dialog", () -> dialog.isShowing()
				&& dialog.getWindow().getDecorView().hasWindowFocus());
	}

	private void awaitWindowFocus(MainActivity screen, boolean focused) {
		Ui.await("main window focus " + focused, () -> !screen.isBeingBackUp && screen.hasWindowFocus() == focused);
	}

	private final Bundle metrics = new Bundle();

	private void elapsed(String name, long start) {
		metrics.putLong(name, (System.nanoTime() - start) / 1000);
	}

	/** A warm process, after the installed-package benchmark. Excludes process startup. */
	private void measureMainWindow() throws Exception {
		ActivityLifecycleMonitor monitor = ActivityLifecycleMonitorRegistry.getInstance();
		CountDownLatch ready = new CountDownLatch(1);
		ActivityLifecycleCallback observer = new ActivityLifecycleCallback() {
			private long start;

			@Override public void onActivityLifecycleChanged(android.app.Activity activity, Stage stage) {
				if (!(activity instanceof MainActivity)) return;
				if (stage == Stage.PRE_ON_CREATE) start = System.nanoTime();
				if (stage != Stage.CREATED) return;
				elapsed("mainCreate", start);
				MainActivity page = (MainActivity) activity;
				ListView list = page.binding.listviewApp;
				list.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
					@Override public boolean onPreDraw() {
						if (!metrics.containsKey("firstPreDraw")) elapsed("firstPreDraw", start);
						if (page.mIsMoreInfosLoadDone && page.appAdapter.getCount() > 0
								&& list.getChildCount() > list.getHeaderViewsCount()) {
							elapsed("listPreDraw", start);
							list.getViewTreeObserver().removeOnPreDrawListener(this);
							ready.countDown();
						}
						return true;
					}
				});
			}
		};
		monitor.addLifecycleCallback(observer);
		MainActivity page = null;
		try {
			page = Ui.launch(MainActivity.class, new Intent());
			assertTrue("first list draw", ready.await(30, TimeUnit.SECONDS));
		} finally {
			monitor.removeLifecycleCallback(observer);
			if (page != null) Ui.finish(page);
		}
	}

	/** Called explicitly by tools/performance.py on an isolated test installation. */
	@Test public void measure() throws Exception {
		Bundle args = InstrumentationRegistry.getArguments();
		org.junit.Assume.assumeTrue("true".equals(args.getString("benchmark")));
		assertTrue(app.getPackageName().endsWith(".p2test"));
		SettingUtil.getDefaultSP().edit().putBoolean("UserAcceptPrivacy12", true).commit();
		File apk = new File(app.getApplicationInfo().sourceDir);
		long start = System.nanoTime();
		try (com.lrqibazc.apkexport.data.DatabaseHelper db = new com.lrqibazc.apkexport.data.DatabaseHelper(app)) {
			List<AppInfo> installed = com.lrqibazc.apkexport.util.AppListLoader.load(app, db, 0);
			AppSorter.mainListInfoSort(installed, 11);
			elapsed("installedScan", start);
			metrics.putLong("installedCount", installed.size());
			assertFalse(installed.isEmpty());
		}
		start = System.nanoTime();
		String[] reference = new String[3];
		int i = 0;
		for (String algorithm : new String[]{"MD5", "SHA-1", "SHA-256"}) {
			MessageDigest digest = MessageDigest.getInstance(algorithm);
			try (InputStream in = new FileInputStream(apk)) {
				byte[] buffer = new byte[1024];
				int n;
				while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
			}
			reference[i++] = FileUtil.getHexString(digest.digest());
		}
		elapsed("threeReads", start);
		start = System.nanoTime();
		assertArrayEquals(reference, FileUtil.fileHashes(apk));
		elapsed("oneRead", start);
		Bitmap icon = BitmapUtil.drawableToBitmap(app.getApplicationInfo().loadIcon(app.getPackageManager()), 96);
		byte[] bytes = BitmapUtil.bitmapToBytes(icon, 95);
		for (int count : new int[]{16, 320}) {
			start = System.nanoTime();
			List<Bitmap> bitmaps = new ArrayList<>();
			for (int n = 0; n < count; n++) bitmaps.add(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
			elapsed("decode" + count, start);
			metrics.putLong("bitmapBytes" + count, (long) bitmaps.get(0).getAllocationByteCount() * count);
			for (Bitmap b : bitmaps) b.recycle();
		}
		start = System.nanoTime();
		List<AppInfo> rows = new ArrayList<>();
		for (int n = 319; n >= 0; n--) rows.add(row(n));
		AppSorter.mainListInfoSort(rows, 11);
		elapsed("buildAndSort320", start);
		MainAppAdapter[] adapter = new MainAppAdapter[1];
		runner.runOnMainSync(() -> {
			Context context = new ContextThemeWrapper(app, R.style.WhiteTheme);
			ListView list = new ListView(context);
			long begin = System.nanoTime();
			adapter[0] = adapter(context, list, rows, R.layout.appitem_default);
			View recycled = null;
			for (int n = 0; n < 320; n++) recycled = adapter[0].getView(n, recycled, list);
			elapsed("bind320", begin);
			begin = System.nanoTime();
			View detail = LayoutInflater.from(context).inflate(R.layout.activity_app_detail, list, false);
			detail.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
					View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY));
			elapsed("detail", begin);
		});
		CountDownLatch finished = new CountDownLatch(1);
		start = System.nanoTime();
		runner.runOnMainSync(() -> adapter[0].getFilter().filter("fixture 31", count -> finished.countDown()));
		assertTrue(finished.await(10, TimeUnit.SECONDS));
		elapsed("search", start);
		assertEquals(13, adapter[0].getCount());

		File dir = new File(app.getCacheDir(), "bench-" + System.nanoTime());
		assertTrue(dir.mkdir());
		try {
			start = System.nanoTime();
			for (int n = 0; n < 5; n++) {
				AppInfo item = rows.get(n);
				item.setSourceDir(apk.getPath());
				assertTrue(ExportUtil.exportApp(app, item, dir.getPath(), "sample" + n));
			}
			elapsed("export5", start);
			metrics.putLong("apkBytes", apk.length());
		} finally {
			for (File file : dir.listFiles()) file.delete();
			dir.delete();
		}
		metrics.putLong("pssKiB", Debug.getPss());
		if (args.containsKey("host")) {
			try (Socket socket = new Socket()) {
				socket.connect(new InetSocketAddress(args.getString("host"), Integer.parseInt(args.getString("port"))), 5000);
				socket.setSoTimeout(8000);
				InputStream in = socket.getInputStream();
				byte[] buffer = new byte[65536];
				start = System.nanoTime();
				int n, total = 0;
				while ((n = in.read(buffer)) != -1) total += n;
				elapsed("lan", start);
				assertEquals(8 * 1024 * 1024, total);
			}
		}
		measureMainWindow();
		runner.sendStatus(0, metrics);
	}
}
