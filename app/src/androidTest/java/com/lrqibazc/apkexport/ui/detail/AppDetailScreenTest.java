package com.lrqibazc.apkexport.ui.detail;

import android.content.Context;
import android.content.Intent;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.util.FileUtil;

import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AppDetailScreenTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();

	@Test public void activityLongPressOpensAndDismissesAnIndependentMenu() {
		AppActivitiesActivity page = Ui.launch(AppActivitiesActivity.class, new Intent()
				.putExtra("pkg", app.getPackageName()).putExtra("name", app.getString(R.string.app_name)));
		try {
			android.widget.ListView list = Ui.get(() -> page.findViewById(R.id.listviewApp2333));
			Ui.await("activity list", () -> page.hasWindowFocus() && list.getChildCount() > 0);
			Ui.get(() -> {
				assertTrue(list.getOnItemLongClickListener().onItemLongClick(
						list, list.getChildAt(0), 0, list.getItemIdAtPosition(0)));
				return null;
			});
			Ui.await("activity menu", () -> !page.hasWindowFocus());
			InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
			Ui.await("activity menu dismissed", () -> page.hasWindowFocus() && !page.isFinishing());
		} finally {
			Ui.finish(page);
		}
	}

	@Test public void googleSuiteContainsExactlyTheFourExpectedPackages() {
		GoogleAppsActivity screen = Ui.launch(GoogleAppsActivity.class, new Intent());
		try {
			android.widget.ListView list = Ui.get(() -> screen.findViewById(R.id.listviewApp2333));
			Ui.await("four Google packages", () -> list.getCount() == 4);
			Ui.get(() -> {
				java.util.Set<String> packages = new java.util.HashSet<>();
				android.view.View recycled = null;
				for (int i = 0; i < 4; i++) {
					recycled = list.getAdapter().getView(i, recycled, list);
					packages.add(((android.widget.TextView) recycled.findViewById(R.id.tvPkgName)).getText().toString());
				}
				org.junit.Assert.assertEquals(new java.util.HashSet<>(java.util.Arrays.asList(
						"com.google.android.gms", "com.android.vending", "com.google.android.gsf",
						"com.google.android.gsf.login")), packages);
				return null;
			});
		} finally {
			Ui.finish(screen);
		}
	}

	private AppDetailActivity open(String path) {
		Intent intent = new Intent().putExtra("pkg", app.getPackageName())
				.putExtra("label", "Test APK").putExtra("pkgdir", path);
		return Ui.launch(AppDetailActivity.class, intent);
	}

	private static String text(AppDetailActivity screen, int id) {
		return ((TextView) screen.findViewById(id)).getText().toString();
	}

	@Test public void showsPackageAndApkDigestAfterReopening() throws Exception {
		String path = app.getApplicationInfo().sourceDir;
		Ui.finish(open(path));
		AppDetailActivity screen = open(path);
		try {
			assertEquals(app.getPackageName(), Ui.get(() -> text(screen, R.id.app_detail_package_name)));
			assertEquals(path, Ui.get(() -> text(screen, R.id.app_detail_path_value)));
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			try (FileInputStream input = new FileInputStream(path)) {
				byte[] chunk = new byte[8192];
				int length;
				while ((length = input.read(chunk)) != -1) digest.update(chunk, 0, length);
			}
			String sha256 = FileUtil.getHexString(digest.digest());
			Ui.await("APK SHA-256", () -> sha256.equals(text(screen, R.id.detail_file_hashsha256_value)));
		} finally {
			Ui.finish(screen);
		}
	}

	@Test public void staleApkPathReportsUnavailableHashes() {
		AppDetailActivity screen = open(new File(app.getCacheDir(), "removed.apk").getPath());
		try {
			String unknown = app.getString(R.string.word_unknown);
			Ui.await("unavailable APK", () -> unknown.equals(text(screen, R.id.detail_file_hashsha256_value)));
			assertEquals(unknown, Ui.get(() -> text(screen, R.id.detail_file_hashmd5_value)));
			assertEquals(unknown, Ui.get(() -> text(screen, R.id.detail_file_hashsha1_value)));
		} finally {
			Ui.finish(screen);
		}
	}
}
