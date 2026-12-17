package com.lrqibazc.apkexport.ui.settings;

import android.app.Activity;
import android.content.Intent;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.view.View;
import android.widget.ListView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class SettingsScreensTest {
	@Test public void aboutKeepsTheVersionPrivacySharingAndCreditsEntries() {
		SettingActivity page = Ui.launch(SettingActivity.class, new Intent().putExtra("childPosition", 5));
		try {
			Ui.get(() -> {
				PreferenceFragment fragment = (PreferenceFragment) page.getFragmentManager()
						.findFragmentById(R.id.root_fragment_layout);
				PreferenceScreen screen = fragment.getPreferenceScreen();
				Set<String> keys = new HashSet<>();
				for (int i = 0; i < screen.getPreferenceCount(); i++) keys.add(screen.getPreference(i).getKey());
				assertEquals(new HashSet<>(Arrays.asList("about_logo", "display_version_name", "privacy_policy",
						"update_log_text", "about_share_app", "about_opensource_license", "check_updates",
						"update_options")), keys);
				assertNotNull(screen.findPreference("display_version_name").getSummary());
				return null;
			});
		} finally {
			Ui.finish(page);
		}
	}

	@Test public void themeActionsKeepTheirLabelsInSyncWithTheNextAction() {
		ThemeSelectActivity page = Ui.launch(ThemeSelectActivity.class, new Intent());
		try {
			Ui.get(() -> {
				View options = page.findViewById(R.id.themeImgBtn1);
				View status = page.findViewById(R.id.themeImgBtn2);
				View rows = page.findViewById(R.id.themeImgBtn3);
				int target = page.getResources().getDimensionPixelSize(R.dimen.touch_target);
				for (View button : new View[]{status, rows}) {
					assertTrue(button.getLayoutParams().width >= target);
					assertTrue(button.getLayoutParams().height >= target);
				}
				assertTrue(options.performClick());
				assertEquals(page.getString(R.string.theme_less), options.getContentDescription());
				assertTrue(status.performClick());
				assertEquals(page.getString(R.string.ui_more_actions), options.getContentDescription());
				assertEquals(page.getString(R.string.theme_status_light), status.getContentDescription());
				assertTrue(options.performClick());
				assertTrue(rows.performClick());
				assertEquals(page.getString(R.string.theme_collapse), rows.getContentDescription());
				return null;
			});
		} finally {
			Ui.finish(page);
		}
	}

	@Test public void fileNameWarningRespondsToVariablesAndIsAnnounced() {
		CustomNameActivity page = Ui.launch(CustomNameActivity.class, new Intent());
		try {
			Ui.get(() -> {
				android.widget.EditText field = page.findViewById(R.id.filename_apk);
				android.widget.TextView warning = page.findViewById(R.id.filename_apk_warn);
				field.setText("fixture");
				assertEquals(View.VISIBLE, warning.getVisibility());
				assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, warning.getAccessibilityLiveRegion());
				assertNotNull(warning.getCompoundDrawablesRelative()[0]);
				field.setText("?P");
				assertEquals(View.INVISIBLE, warning.getVisibility());
				return null;
			});
		} finally {
			Ui.finish(page);
		}
	}

	@Test public void settingsRowsBindAndRecycle() {
		for (Class<? extends Activity> type : Arrays.asList(ListItemStyleActivity.class,
				ThemeSelectActivity.class, OpenSourceLicenseActivity.class)) {
			Activity screen = Ui.launch(type, new Intent());
			try {
				Ui.get(() -> {
					ListView list = screen.findViewById(R.id.listviewApp2333);
					assertTrue(list.getCount() > 1);
					int start = list.getHeaderViewsCount();
					for (int index = start; index < list.getCount() - list.getFooterViewsCount(); index++) {
						View row = list.getAdapter().getView(index, null, list);
						assertSame(row, list.getAdapter().getView(index, row, list));
					}
					return null;
				});
			} finally {
				Ui.finish(screen);
			}
		}
	}
}
