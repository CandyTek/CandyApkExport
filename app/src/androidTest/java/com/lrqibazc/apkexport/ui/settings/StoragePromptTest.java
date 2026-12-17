package com.lrqibazc.apkexport.ui.settings;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.UiAutomation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/** Only the disposable CI emulator. The host verifies ro.kernel.qemu and owns the installation. */
public final class StoragePromptTest {
	@Test public void denyThenGrantFromSettings() {
		org.junit.Assume.assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("emulatorStoragePrompt")));
		assertTrue(Build.VERSION.SDK_INT >= 29);
		Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
		assertEquals("com.lrqibazc.apkexport.p2test", app.getPackageName());
		String label = app.getApplicationInfo().loadLabel(app.getPackageManager()).toString();
		assertFalse(label.isEmpty());
		checkStorage(app, PackageManager.PERMISSION_DENIED);
		SettingActivity page = Ui.launch(SettingActivity.class, new Intent().putExtra("childPosition", 4));
		try {
			request(page);
			answer(label, "permission_deny_button");
			Ui.await("settings after denial", page::hasWindowFocus);
			checkStorage(app, PackageManager.PERMISSION_DENIED);
			request(page);
			answer(label, "permission_allow_button", "permission_allow_all_button");
			Ui.await("settings after approval", page::hasWindowFocus);
			checkStorage(app, PackageManager.PERMISSION_GRANTED);
		} finally {
			Ui.finish(page);
		}
	}

	private static void checkStorage(Context app, int state) {
		assertEquals("storage read", state, app.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE));
		assertEquals("storage write", state, app.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE));
	}

	private static void request(SettingActivity page) {
		Ui.get(() -> {
			PreferenceFragment fragment = (PreferenceFragment) page.getFragmentManager()
					.findFragmentById(R.id.root_fragment_layout);
			Preference storage = fragment.findPreference("RequestStoragePermission");
			assertTrue(storage.getOnPreferenceClickListener().onPreferenceClick(storage));
			return null;
		});
	}

	private static void answer(String appLabel, String... ids) {
		UiAutomation automation = InstrumentationRegistry.getInstrumentation().getUiAutomation();
		AccessibilityServiceInfo service = automation.getServiceInfo();
		service.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
		automation.setServiceInfo(service);
		long deadline = SystemClock.uptimeMillis() + 15_000;
		while (SystemClock.uptimeMillis() < deadline) {
			SystemClock.sleep(150);
			AccessibilityNodeInfo root = automation.getRootInActiveWindow();
			if (root == null) continue;
			String controller = String.valueOf(root.getPackageName());
			if (!"com.android.permissioncontroller".equals(controller)
					&& !"com.google.android.permissioncontroller".equals(controller)) continue;
			if (root.getWindowId() < 0
					|| root.findAccessibilityNodeInfosByText(appLabel).isEmpty()) continue;
			for (String id : ids) {
				List<AccessibilityNodeInfo> buttons = root.findAccessibilityNodeInfosByViewId(
						"com.android.permissioncontroller:id/" + id);
				if (buttons.isEmpty() && !"com.android.permissioncontroller".equals(controller)) {
					buttons = root.findAccessibilityNodeInfosByViewId(controller + ":id/" + id);
				}
				if (buttons.size() != 1) continue;
				AccessibilityNodeInfo button = buttons.get(0);
				if (button.isVisibleToUser() && button.isEnabled() && button.isClickable()
						&& button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return;
			}
		}
		fail("Expected the isolated app storage prompt with " + ids[0]);
	}
}
