package com.lrqibazc.apkexport.ui.viewer;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ListView;
import com.lrqibazc.apkexport.util.SettingUtil;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.MiniApk;
import com.lrqibazc.apkexport.testing.Ui;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

import static org.junit.Assert.*;

public class ZipScreenTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	@Rule public TemporaryFolder folder = new TemporaryFolder(app.getCacheDir());

	private ZipViewerActivity open(File file) {
		PackageInfo info = new PackageInfo();
		info.packageName = app.getPackageName();
		info.applicationInfo = new ApplicationInfo(app.getApplicationInfo());
		info.applicationInfo.sourceDir = file.getPath();
		return Ui.launch(ZipViewerActivity.class, new Intent().putExtra("app", info).putExtra("appname", "Fixture"));
	}

	private void search(ZipViewerActivity screen, String query, int expected) {
		Ui.get(() -> {
			screen.fileAdapter.getFilter().filter(query);
			return null;
		});
		Ui.await("ZIP search " + query, () -> screen.listview.getCount() == expected);
	}

	@Test public void directoryLongPressOpensConfirmationWithoutEnteringOrChangingTheFolder() throws Exception {
		File child = folder.newFolder("subfolder");
		assertTrue(new File(child, "sample.txt").createNewFile());
		String original = Ui.get(() -> SettingUtil.bkAllPath);
		Ui.get(() -> { SettingUtil.bkAllPath = folder.getRoot().getPath(); return null; });
		FileExplorerActivity screen = null;
		try {
			screen = Ui.launch(FileExplorerActivity.class, new Intent());
			final FileExplorerActivity activity = screen;
			ListView list = Ui.get(() -> activity.findViewById(R.id.listiewApp2333));
			Ui.await("folder visible", () -> list.getChildCount() == 1 && activity.hasWindowFocus());
			Ui.get(() -> {
				assertEquals(child, list.getItemAtPosition(0));
				assertTrue(list.getOnItemLongClickListener().onItemLongClick(list, list.getChildAt(0), 0, 0));
				return null;
			});
			Ui.await("confirmation visible", () -> !activity.hasWindowFocus());
			InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
			Ui.await("confirmation dismissed", activity::hasWindowFocus);
			assertEquals(child, Ui.get(() -> list.getItemAtPosition(0)));
			assertEquals(folder.getRoot().getPath(), Ui.get(() -> SettingUtil.bkAllPath));
		} finally {
			Ui.get(() -> { SettingUtil.bkAllPath = original; return null; });
			if (screen != null) Ui.finish(screen);
		}
	}

	@Test public void largeArchiveCanFilterSearchAndClearStaleSelection() throws Exception {
		String[] names = new String[3003];
		names[0] = "res/layout/";
		names[1] = "res/layout/main.xml";
		names[2] = "AndroidManifest.xml";
		for (int i = 3; i < names.length; i++) names[i] = "assets/资源-" + i + ".txt";
		ZipViewerActivity screen = open(MiniApk.create(folder.newFile(), names));
		try {
			Ui.await("archive contents", () -> !screen.firstWindowFocusChanged && screen.listview.getCount() == 3002);
			Ui.get(() -> {
				android.app.Dialog drawer = screen.filterDrawer.show();
				CheckBox xml = drawer.findViewById(R.id.filter_CB_TypeXML);
				xml.performClick();
				assertTrue(xml.isChecked());
				screen.filterDrawer.dismiss();
				assertFalse(drawer.isShowing());
				return null;
			});
			Ui.await("XML filter", () -> screen.listview.getCount() == 2 && screen.hasWindowFocus());
			Ui.get(() -> {
				screen.listview.setItemChecked(0, true);
				assertTrue(screen.mCallback.isActive());
				assertEquals(1, screen.mCallback.snapshot(screen.displayInfos).size());
				return null;
			});
			search(screen, "xml  MANIFEST", 1);
			assertEquals("AndroidManifest.xml", Ui.get(() -> screen.displayInfos.get(0).getFilePath1()));
			assertFalse(Ui.get(screen.mCallback::isActive));
			assertEquals(Integer.valueOf(View.INVISIBLE),
					Ui.get(() -> screen.findViewById(R.id.browseapplistImageButton2).getVisibility()));
			search(screen, "资源", 0);
			search(screen, "", 2);
		} finally {
			Ui.finish(screen);
		}
	}

	@Test public void directoryOnlyArchiveHasNoExportableRows() throws Exception {
		ZipViewerActivity screen = open(MiniApk.create(folder.newFile(), "assets/", "res/"));
		try {
			Ui.await("viewer startup", () -> !screen.firstWindowFocusChanged);
			assertTrue(Ui.get(() -> screen.displayInfos.isEmpty() && screen.fileAdapter.getCount() == 0));
			assertFalse(Ui.get(screen::isFinishing));
		} finally {
			Ui.finish(screen);
		}
	}
}
