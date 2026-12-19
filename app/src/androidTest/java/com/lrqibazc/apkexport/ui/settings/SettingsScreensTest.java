package com.lrqibazc.apkexport.ui.settings;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.util.ListFont;
import com.lrqibazc.apkexport.util.SettingUtil;

import org.junit.Test;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class SettingsScreensTest {
	@Test public void customListFontSurvivesRecreationAndRejectsInvalidFiles() {
		android.content.Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		File source = new File("/system/fonts/Roboto-Regular.ttf");
		File copy = new File(app.getFilesDir(), "list-font");
		org.junit.Assume.assumeTrue(source.canRead() && !copy.exists());
		String original = ListFont.selected(app);
		assertTrue(ListFont.choices(app).contains("monospace"));
		assertTrue(ListFont.select(app, "monospace"));
		SettingActivity page = Ui.launch(SettingActivity.class, new Intent().putExtra("childPosition", 8));
		try {
			SettingActivity replacement = Ui.recreate(page, SettingActivity.class);
			page = replacement;
			Ui.await("font preview", () -> replacement.findViewById(R.id.tvPkgName) != null);
			Ui.get(() -> {
				TextView preview = replacement.findViewById(R.id.tvPkgName);
				assertEquals(Typeface.MONOSPACE, preview.getTypeface());
				PreferenceFragment fragment = (PreferenceFragment) replacement.getFragmentManager()
						.findFragmentById(R.id.root_fragment_layout);
				android.preference.Preference reset = fragment.findPreference("list_font_reset");
				assertTrue(reset.getOnPreferenceClickListener().onPreferenceClick(reset));
				assertNull(ListFont.current(app));
				assertFalse(reset.isEnabled());
				return null;
			});
			assertEquals(R.string.font_import_done, ListFont.importDocument(app, Uri.fromFile(source)));
			assertEquals(source.length(), copy.length());
			Typeface imported = ListFont.current(app);
			assertNotNull(imported);
			assertEquals(R.string.font_import_failed, ListFont.importDocument(app,
					Uri.fromFile(new File(app.getApplicationInfo().sourceDir))));
			assertEquals(ListFont.IMPORTED, ListFont.selected(app));
			assertSame(imported, ListFont.current(app));
			assertEquals(source.length(), copy.length());
			assertTrue(ListFont.select(app, ListFont.DEFAULT));
			assertTrue(ListFont.select(app, ListFont.IMPORTED));
			// Use the device's own fonts. Older images may not include either of these optional faces.
			for (String filename : new String[]{"NotoSansAhom-Regular.otf", "NotoSansCJK-Regular.ttc"}) {
				File fontFile = new File(source.getParentFile(), filename);
				if (!fontFile.canRead()) continue;
				assertEquals(filename, R.string.font_import_done, ListFont.importDocument(app, Uri.fromFile(fontFile)));
				assertEquals(fontFile.length(), copy.length());
				assertNotNull(ListFont.current(app));
				assertTrue(ListFont.choices(app).contains(ListFont.IMPORTED));
			}
		} finally {
			Ui.finish(page);
			ListFont.select(app, original);
			SettingUtil.getDefaultSP().edit().remove("list_font_filename").commit();
			if (copy.exists()) assertTrue(copy.delete());
		}
	}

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
						"update_options", "app_update_frequency")), keys);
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
