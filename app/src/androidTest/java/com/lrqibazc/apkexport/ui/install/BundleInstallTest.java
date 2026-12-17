package com.lrqibazc.apkexport.ui.install;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.view.View;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.MiniApk;
import com.lrqibazc.apkexport.testing.Ui;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.RandomAccessFile;

import static org.junit.Assert.*;

public class BundleInstallTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	@Rule public TemporaryFolder folder = new TemporaryFolder(app.getCacheDir());

	private void checkPreview(File file, int count) {
		PackageInstaller installer = app.getPackageManager().getPackageInstaller();
		int sessions = installer.getMySessions().size();
		Intent intent = new Intent().putExtra(BundleInstallActivity.EXTRA_LOCAL_FILE, file.getPath());
		BundleInstallActivity screen = Ui.launch(BundleInstallActivity.class, intent);
		try {
			Ui.await("bundle preview", () -> screen.findViewById(R.id.bundleInstallProgress).getVisibility()
					== View.GONE);
			String expected = count == 0 ? app.getString(R.string.bundle_install_invalid)
					: app.getString(R.string.bundle_install_confirm, count);
			assertEquals(expected, Ui.get(() ->
					((TextView) screen.findViewById(R.id.bundleInstallMessage)).getText().toString()));
			assertEquals(count > 0, Ui.get(() -> {
				View button = screen.findViewById(R.id.bundleInstallConfirm);
				return button.isShown() && button.isEnabled();
			}));
			assertTrue(Ui.get(() -> screen.findViewById(R.id.bundleInstallCancel).performClick()));
			Ui.await("cancel", screen::isFinishing);
		} finally {
			Ui.finish(screen);
		}
		assertEquals("Preview must not stage an installation", sessions, installer.getMySessions().size());
	}

	@Test public void countsOnlyApksAndCancelsWithoutStartingTheInstaller() throws Exception {
		checkPreview(MiniApk.create(folder.newFile(), "base.apk", "config/语言.APK", "meta.json", "icons/"), 2);
	}

	@Test public void missingEmptyAndAmbiguousBundlesDoNotOfferInstallation() throws Exception {
		checkPreview(new File(folder.getRoot(), "absent.apks"), 0);
		checkPreview(MiniApk.create(folder.newFile(), "readme.txt"), 0);
		checkPreview(MiniApk.create(folder.newFile(), "first/base.apk", "second/base.apk"), 0);
	}

	@Test public void damagedStreamCanBeReopenedAfterTheProviderReplacesIt() throws Exception {
		File bundle = MiniApk.create(folder.newFile(), "base.apk");
		try (RandomAccessFile raw = new RandomAccessFile(bundle, "rw")) {
			raw.setLength(40); // Local header and name, then only part of the deflated payload.
		}
		checkPreview(bundle, 0);
		checkPreview(MiniApk.create(bundle, "base.apk"), 1);
	}
}
