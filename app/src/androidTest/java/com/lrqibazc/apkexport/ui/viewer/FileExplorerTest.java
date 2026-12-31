package com.lrqibazc.apkexport.ui.viewer;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.preference.Preference;
import android.preference.SwitchPreference;
import android.widget.ListView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.ui.settings.SettingActivity;
import com.lrqibazc.apkexport.ui.settings.WebShareSettings;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SPUtil;
import com.lrqibazc.apkexport.util.SettingUtil;

import org.junit.Assume;
import org.junit.Test;

import java.io.File;

import static org.junit.Assert.*;

public class FileExplorerTest {
	private final Instrumentation runner = InstrumentationRegistry.getInstrumentation();
	private final Context app = runner.getTargetContext();

	@Test public void browsingHidesDotFilesAndPreservesFolderWhenReturningOrRecreating() throws Exception {
		Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		File parent = new File(app.getExternalFilesDir(null), "browse-" + System.nanoTime());
		File child = new File(parent, "icons");
		File picture = new File(child, "图片.png");
		assertTrue(child.mkdirs());
		assertTrue(picture.createNewFile());
		assertTrue(new File(parent, ".private").createNewFile());
		assertTrue(new File(parent, "fixture.apk").createNewFile());
		String old = Ui.get(() -> SettingUtil.bkAllPath);
		Ui.get(() -> { SettingUtil.bkAllPath = parent.getPath(); return null; });
		FileExplorerActivity activity = null;
		try {
			activity = Ui.launch(FileExplorerActivity.class, new Intent());
			FileExplorerActivity browser = activity;
			ListView list = Ui.get(() -> browser.findViewById(R.id.listiewApp2333));
			Ui.await("visible entries", () -> list.getCount() == 2 && list.getChildCount() == 2);
			assertTrue(runner.invokeMenuActionSync(browser, R.id.explorer_hidden, 0));
			Ui.await("revealed hidden file", () -> list.getCount() == 3 && list.getChildCount() == 3);
			Ui.get(() -> {
				assertEquals(child, list.getItemAtPosition(0));
				list.performItemClick(list.getChildAt(0), 0, 0);
				return null;
			});
			Ui.await("opened child", () -> list.getCount() == 1 && picture.equals(list.getItemAtPosition(0)));
			activity = Ui.recreate(activity, FileExplorerActivity.class);
			FileExplorerActivity restored = activity;
			ListView replacement = Ui.get(() -> restored.findViewById(R.id.listiewApp2333));
			Ui.await("restored child", () -> replacement.getCount() == 1 && picture.equals(replacement.getItemAtPosition(0)));
			Ui.get(() -> { restored.onBackPressed(); return null; });
			Ui.await("parent with hidden files", () -> replacement.getCount() == 3);
		} finally {
			if (activity != null) Ui.finish(activity);
			Ui.get(() -> { SettingUtil.bkAllPath = old; return null; });
			FileUtil.deleteFolder(parent);
		}
	}

	@Test public void sharingSettingsOnlySaveAnExplicitlyChosenDirectory() throws Exception {
		Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(app);
		String previous = prefs.getString("webFolder", null);
		String export = prefs.getString("User_MainFolder", null);
		File parent = new File(app.getExternalFilesDir(null), "picker-" + System.nanoTime());
		File sub = new File(parent, "分享");
		assertTrue(sub.mkdirs());
		assertTrue(new File(parent, "not-a-folder.txt").createNewFile());
		assertTrue(new File(parent, ".hidden").mkdir());
		prefs.edit().putString("webFolder", parent.getPath()).commit();
		SettingActivity settings = Ui.launch(SettingActivity.class, new Intent().putExtra("childPosition", 3));
		Instrumentation.ActivityMonitor monitor = runner.addMonitor(FileExplorerActivity.class.getName(), null, false);
		FileExplorerActivity page = null;
		try {
			WebShareSettings fragment = Ui.get(() -> (WebShareSettings) settings.getFragmentManager()
					.findFragmentById(R.id.root_fragment_layout));
			Ui.get(() -> {
				assertEquals(SPUtil.useWebCode(app), ((SwitchPreference) fragment.findPreference("webCodeEnabled")).isChecked());
				assertEquals(SPUtil.allowWebUploads(app), ((SwitchPreference) fragment.findPreference("webUploadEnabled")).isChecked());
				Preference folder = fragment.findPreference("webFolder");
				assertEquals(parent.getPath(), folder.getSummary());
				assertTrue(folder.getOnPreferenceClickListener().onPreferenceClick(folder));
				return null;
			});
			page = (FileExplorerActivity) monitor.waitForActivityWithTimeout(8000);
			assertNotNull(page);
			FileExplorerActivity picker = page;
			Ui.await("directory rows", () -> {
				ListView list = picker.findViewById(R.id.listiewApp2333);
				return list != null && list.getCount() == 1 && list.getChildCount() == 1;
			});
			ListView list = Ui.get(() -> picker.findViewById(R.id.listiewApp2333));
			Ui.get(() -> {
				assertEquals(sub, list.getItemAtPosition(0));
				list.performItemClick(list.getChildAt(0), 0, 0);
				return null;
			});
			Ui.await("no subfolders", () -> list.getCount() == 0 && picker.findViewById(R.id.use_folder).isEnabled());
			assertEquals(parent, SPUtil.webFolder(app));
			page = Ui.recreate(page, FileExplorerActivity.class);
			FileExplorerActivity restored = page;
			Ui.await("restored leaf", () -> restored.findViewById(R.id.use_folder).isEnabled()
					&& ((ListView) restored.findViewById(R.id.listiewApp2333)).getCount() == 0);
			assertEquals(parent, SPUtil.webFolder(app));
			Ui.get(() -> restored.findViewById(R.id.use_folder).performClick());
			Ui.await("folder result", () -> settings.hasWindowFocus() && sub.equals(SPUtil.webFolder(app)));
			assertEquals(sub.getPath(), Ui.get(() -> fragment.findPreference("webFolder").getSummary()));
			assertEquals(export, prefs.getString("User_MainFolder", null));
		} finally {
			runner.removeMonitor(monitor);
			if (page != null && !page.isDestroyed()) Ui.finish(page);
			Ui.finish(settings);
			prefs.edit().putString("webFolder", previous).commit();
			FileUtil.deleteFolder(parent);
		}
	}
}
