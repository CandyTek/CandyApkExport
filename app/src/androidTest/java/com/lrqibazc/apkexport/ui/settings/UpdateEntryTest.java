package com.lrqibazc.apkexport.ui.settings;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.preference.Preference;
import android.preference.SwitchPreference;
import android.widget.ListView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.testing.Ui;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

/** Uses only framework APIs so the same runner also verifies the minified app. */
public class UpdateEntryTest {
	@Test public void updateEntryAndInstallerMetadataSurviveShrinking() throws Exception {
		Instrumentation runner = InstrumentationRegistry.getInstrumentation();
		Context app = runner.getTargetContext();
		PackageManager pm = app.getPackageManager();
		ApplicationInfo info = pm.getApplicationInfo(app.getPackageName(), PackageManager.GET_META_DATA);
		assertEquals("lite", info.metaData.getString("com.rc.updater.edition"));
		assertEquals("universal", info.metaData.getString("com.rc.updater.abi"));
		assertFalse(pm.getActivityInfo(new ComponentName(app, "com.rc.updater.UpdateActivity"), 0).exported);
		assertFalse(pm.getServiceInfo(new ComponentName(app, "com.rc.updater.UpdateService"), 0).exported);
		assertFalse(pm.getReceiverInfo(new ComponentName(app, "com.rc.updater.InstallResult"), 0).exported);
		Intent intent = new Intent().setClassName(app, "com.lrqibazc.apkexport.ui.settings.SettingActivity")
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK).putExtra("childPosition", 5);
		Activity screen = runner.startActivitySync(intent);
		try {
			runner.waitForIdleSync();
			Ui.get(() -> {
				ListView list = screen.findViewById(android.R.id.list);
				Map<String, Preference> rows = new HashMap<>();
				for (int i = 0; i < list.getCount(); i++) {
					Preference row = (Preference) list.getItemAtPosition(i);
					rows.put(row.getKey(), row);
				}
				assertNotNull(rows.get("check_updates").getOnPreferenceClickListener());
				android.preference.ListPreference frequency = (android.preference.ListPreference) rows.get("app_update_frequency");
				assertEquals(3, frequency.getEntries().length);
				assertNotNull(frequency.getSummary());
				assertNotNull(frequency.getOnPreferenceChangeListener());
				for (String key : new String[]{"app_update_preview", "app_update_fallback"}) {
					assertTrue(rows.get(key) instanceof SwitchPreference);
					assertNotNull(rows.get(key).getSummary());
				}
				return null;
			});
		} finally {
			Ui.finish(screen);
		}
	}
}
