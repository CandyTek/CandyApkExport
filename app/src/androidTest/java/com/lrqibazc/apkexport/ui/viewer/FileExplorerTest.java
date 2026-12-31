package com.lrqibazc.apkexport.ui.viewer;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.widget.ListView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.util.FileUtil;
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
}
