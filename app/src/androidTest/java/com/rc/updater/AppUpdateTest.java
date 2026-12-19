package com.rc.updater;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.preference.ListPreference;
import android.preference.PreferenceFragment;
import android.preference.SwitchPreference;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.ui.main.MainActivity;
import com.lrqibazc.apkexport.ui.settings.SettingActivity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Exercises the real updater against in-memory GitHub responses in the disposable package only. */
public class AppUpdateTest {
	private static final String REPO = "CandyTek/CandyApkExport";
	private static final String API = "https://api.github.com/repos/" + REPO + "/releases";
	private static final String PAGE = "https://github.com/" + REPO + "/releases";
	private static final String NAME = "CandyApkExport.apk";
	private static final String DOWNLOAD = PAGE + "/download/v999.0/" + NAME;
	private static final String[] OPTIONS = {"app_update_preview", "app_update_fallback"};
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	private final List<String> calls = Collections.synchronizedList(new ArrayList<>());
	private SharedPreferences prefs;
	private ReleaseSource original;
	private Activity host;
	private boolean consent;
	private byte[] payload;
	private String sha256;

	@Before public void setup() throws Exception {
		assumeTrue(app.getPackageName().endsWith(".p2test"));
		original = Ui.get(() -> Updater.source);
		prefs = Updater.prefs();
		consent = prefs.getBoolean("UserAcceptPrivacy12", false);
		reset();
		assertEquals(REPO, original.repo);
		assertEquals("CandyApkExport", original.prefix);
		assertArrayEquals(new String[]{"lite"}, original.editions);
		assertEquals("lite", Updater.edition);
		assertEquals(BuildConfig.VERSION_NAME, Updater.version);
		assertNotNull(ReleaseVersion.parse(Updater.version));
	}

	private void reset() {
		SharedPreferences.Editor editor = prefs.edit().putBoolean("UserAcceptPrivacy12", consent)
				.remove("app_update").remove("app_update_weekly")
				.remove(Updater.SKIP).remove("app_update_at").remove("app_update_at_preview").remove("app_update_reset");
		for (String key : OPTIONS) editor.remove(key);
		assertTrue(editor.commit());
	}

	@After public void cleanup() throws Exception {
		if (original == null) return;
		Updater.IO.submit(() -> {}).get();
		UpdateActivity window = Ui.get(() -> {
			Updater.source = original;
			UpdateActivity dialog = UpdateActivity.visible.get();
			if (dialog != null) dialog.finish();
			if (UpdateService.current != null) UpdateService.clear(app);
			return dialog;
		});
		if (window != null) Ui.await("update dialog destruction", window::isDestroyed);
		if (host != null) {
			InstrumentationRegistry.getInstrumentation().waitForIdleSync();
			if (Build.VERSION.SDK_INT == 21) {
				// Lollipop can defer destruction of the parent of a translucent activity
				// until another task draws. Ensure the host has actually left the foreground.
				Ui.get(() -> { host.finishAndRemoveTask(); return null; });
				Ui.await("update host closed", () -> host.isDestroyed()
						|| (host.isFinishing() && !host.hasWindowFocus()));
			} else {
				Ui.finish(host);
			}
		}
		reset();
		if (sha256 != null) {
			File cached = new File(app.getCacheDir(), "app-updates/" + sha256 + ".apk");
			assertTrue(!cached.exists() || cached.delete());
		}
	}

	private void respond(UpdateHttp.Source http) {
		Ui.get(() -> {
			Updater.source = new ReleaseSource(original.repo, original.prefix, original.abis, (url, offset) -> {
				calls.add(url);
				return http.open(url, offset);
			}, original.editions);
			return null;
		});
	}

	private static HttpURLConnection reply(int status, byte[] body) throws IOException {
		return new HttpURLConnection(new URL("https://example.invalid")) {
			@Override public void connect() {}
			@Override public void disconnect() {}
			@Override public boolean usingProxy() { return false; }
			@Override public int getResponseCode() { return status; }
			@Override public InputStream getInputStream() { return new ByteArrayInputStream(body); }
		};
	}

	private PreferenceFragment about() {
		return (PreferenceFragment) host.getFragmentManager()
				.findFragmentById(com.lrqibazc.apkexport.R.id.root_fragment_layout);
	}

	private void settings() {
		host = Ui.launch(SettingActivity.class, new Intent().putExtra("childPosition", 5));
		Ui.await("About window", () -> host.hasWindowFocus() && about() != null);
	}

	private void manual() {
		Ui.get(() -> {
			android.preference.Preference check = about().findPreference("check_updates");
			assertTrue(check.getOnPreferenceClickListener().onPreferenceClick(check));
			return null;
		});
	}

	private static TextView find(View v, CharSequence label) {
		if (v instanceof TextView && label.equals(((TextView) v).getText().toString())) return (TextView) v;
		if (v instanceof ViewGroup) {
			ViewGroup group = (ViewGroup) v;
			for (int i = 0; i < group.getChildCount(); i++) {
				TextView found = find(group.getChildAt(i), label);
				if (found != null) return found;
			}
		}
		return null;
	}

	private static TextView item(int label) {
		UpdateActivity a = UpdateActivity.visible.get();
		if (a == null || !a.hasWindowFocus() || a.isFinishing()) return null;
		return find(a.getWindow().getDecorView(), a.getString(label));
	}

	private void click(int label) {
		Ui.await(app.getString(label), () -> item(label) != null);
		assertTrue(Ui.get(() -> item(label).performClick()));
	}

	@Test public void settingsPersistAndFallbackIsOptIn() {
		respond((url, offset) -> reply(404, new byte[0]));
		settings();
		Ui.get(() -> {
			assertEquals(Updater.Frequency.NEVER, Updater.frequency());
			ListPreference frequency = (ListPreference) about().findPreference("app_update_frequency");
			assertEquals("NEVER", frequency.getValue());
			assertTrue(frequency.getOnPreferenceChangeListener().onPreferenceChange(frequency, "WEEKLY"));
			assertEquals(Updater.Frequency.WEEKLY, Updater.frequency());
			for (String key : OPTIONS) {
				SwitchPreference toggle = (SwitchPreference) about().findPreference(key);
				assertFalse(toggle.isChecked());
				toggle.setChecked(true);
				assertTrue(prefs.getBoolean(key, false));
			}
			return null;
		});
		host = Ui.recreate((SettingActivity) host, SettingActivity.class);
		Ui.get(() -> {
			ListPreference frequency = (ListPreference) about().findPreference("app_update_frequency");
			assertEquals("WEEKLY", frequency.getValue());
			for (String key : OPTIONS) assertTrue(((SwitchPreference) about().findPreference(key)).isChecked());
			return null;
		});
		assertTrue(calls.isEmpty());
		manual();
		click(R.string.up_no_release, android.R.string.cancel);
		assertEquals(java.util.Arrays.asList(API + "?per_page=20", PAGE + "/latest/download/updates.json"), calls);
	}

	@Test public void noAutomaticRequestsBeforeConsentOrWithDefaults() throws Exception {
		respond((url, offset) -> reply(503, new byte[0]));
		prefs.edit().putBoolean("UserAcceptPrivacy12", true).commit();
		host = Ui.launch(MainActivity.class, new Intent());
		Ui.await("focused launcher", host::hasWindowFocus);
		Updater.IO.submit(() -> {}).get();
		assertTrue(calls.isEmpty());
		Ui.finish(host);
		prefs.edit().putBoolean("UserAcceptPrivacy12", false).putBoolean("app_update", true).commit();
		host = Ui.launch(MainActivity.class, new Intent());
		Updater.IO.submit(() -> {}).get();
		assertTrue(calls.isEmpty());
	}

	private void click(int heading, int button) {
		Ui.await(app.getString(heading), () -> item(heading) != null);
		UpdateActivity dialog = Ui.get(() -> UpdateActivity.visible.get());
		click(button);
		Ui.await("return from update dialog", () -> dialog.isDestroyed() && host.hasWindowFocus());
	}

	private void release() throws Exception {
		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		try (InputStream in = InstrumentationRegistry.getInstrumentation().getContext().getAssets().open(NAME);
				ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
			byte[] buf = new byte[65536];
			for (int n; (n = in.read(buf)) != -1; ) bytes.write(buf, 0, n);
			payload = bytes.toByteArray();
		}
		StringBuilder hex = new StringBuilder();
		for (byte value : digest.digest(payload)) hex.append(String.format(Locale.ROOT, "%02x", value & 255));
		sha256 = hex.toString();
		JSONObject asset = new JSONObject().put("name", NAME).put("browser_download_url", DOWNLOAD)
				.put("digest", "sha256:" + sha256).put("size", payload.length);
		byte[] response = new JSONObject().put("tag_name", "v999.0").put("assets", new JSONArray().put(asset))
				.toString().getBytes(StandardCharsets.UTF_8);
		respond((url, offset) -> {
			if (url.equals(API + "/latest")) return reply(200, response);
			if (url.equals(DOWNLOAD) && offset == 0) return reply(200, payload);
			return reply(404, new byte[0]);
		});
	}

	@Test public void launchCheckSkipsOnlyAutomaticPrompts() throws Exception {
		release();
		prefs.edit().putBoolean("UserAcceptPrivacy12", true).putBoolean("app_update", true).commit();
		host = Ui.launch(MainActivity.class, new Intent());
		click(R.string.up_title, R.string.up_skip);
		assertEquals("v999.0", prefs.getString(Updater.SKIP, null));
		assertTrue(prefs.getLong("app_update_at", 0) > 0);
		Ui.get(() -> { Updater.auto(host); return null; });
		Updater.IO.submit(() -> {}).get();
		assertEquals(Collections.singletonList(API + "/latest"), calls);
		prefs.edit().remove("app_update_at").commit();
		Ui.get(() -> { Updater.auto(host); return null; });
		Updater.IO.submit(() -> {}).get();
		assertEquals(2, calls.size());
		assertTrue(Ui.get(() -> UpdateActivity.visible.get() == null));
		Ui.get(() -> { Updater.check(host); return null; });
		click(R.string.up_title, android.R.string.cancel);
		assertEquals(3, calls.size());
	}

	@Test public void weeklyChecksAndNeverRemindDoNotBlockManualUpdates() throws Exception {
		release();
		prefs.edit().putBoolean("app_update", true).commit();
		assertEquals(Updater.Frequency.DAILY, Updater.frequency());
		Updater.setFrequency(Updater.Frequency.WEEKLY);
		settings();
		long day = 86_400_000L;
		prefs.edit().putLong("app_update_at", System.currentTimeMillis() - 6 * day).commit();
		Ui.get(() -> { Updater.auto(host); return null; });
		Updater.IO.submit(() -> {}).get();
		assertTrue(calls.isEmpty());
		prefs.edit().putLong("app_update_at", System.currentTimeMillis() - 7 * day).commit();
		Ui.get(() -> { Updater.auto(host); return null; });
		click(R.string.up_title, R.string.up_never);
		assertEquals(Updater.Frequency.NEVER, Updater.frequency());
		assertEquals("NEVER", Ui.get(() -> ((ListPreference) about().findPreference("app_update_frequency")).getValue()));
		prefs.edit().remove("app_update_at").commit();
		Ui.get(() -> { Updater.auto(host); return null; });
		Updater.IO.submit(() -> {}).get();
		assertEquals(1, calls.size());
		manual();
		click(R.string.up_title, android.R.string.cancel);
		assertEquals(2, calls.size());
	}

	@Test public void installerRequiresMatchingEditionAndTagEvenForASignedApk() throws Exception {
		release();
		File file = File.createTempFile("candidate", ".apk", app.getCacheDir());
		try {
			try (FileOutputStream out = new FileOutputStream(file)) {
				out.write(payload);
			}
			PackageManager pm = app.getPackageManager();
			ApplicationInfo archive = pm.getPackageArchiveInfo(file.getPath(), 0).applicationInfo;
			archive.flags = 0; // Also exercise the Android 15 fallback on older versions.
			assertTrue(ApkInstaller.archiveDebuggable(pm, file, archive));
			ApkInstaller.validate(app, file, candidate("v999.0", "lite"));
			assertThrows(ApkInstaller.Rejected.class, () -> ApkInstaller.validate(app, file, candidate("v999.0", "all")));
			assertThrows(ApkInstaller.Rejected.class, () -> ApkInstaller.validate(app, file, candidate("v999.1", "lite")));
		} finally {
			assertTrue(file.delete());
		}
	}

	private Release.Apk candidate(String tag, String edition) {
		return new Release.Apk(tag, edition, "universal", NAME, DOWNLOAD, sha256, payload.length);
	}

	private UpdateService.Job download(int expectedFailure) {
		click(R.string.up_update);
		UpdateService.Job job = Ui.get(() -> UpdateService.current);
		assertNotNull("download job", job);
		Ui.await("download and APK verification", () -> !job.downloading);
		assertFalse("download paused", job.paused);
		assertEquals("download result", expectedFailure == 0 ? "ok" : app.getString(expectedFailure),
				job.failure == 0 ? "ok" : app.getString(job.failure));
		return job;
	}

	@Test public void signedUpgradeDownloadsOnlyAfterConfirmationAndStopsBeforeInstall() throws Exception {
		release();
		settings();
		manual();
		Ui.await("newer version", () -> item(R.string.up_update) != null);
		assertEquals(Collections.singletonList(API + "/latest"), calls);
		PackageManager manager = app.getPackageManager();
		int sessions = manager.getPackageInstaller().getMySessions().size();
		UpdateService.Job job = download(0);
		Ui.await("install action", () -> item(R.string.up_install) != null && item(R.string.up_install).isEnabled());
		assertEquals(java.util.Arrays.asList(API + "/latest", DOWNLOAD), calls);
		assertNotNull(job.ready);
		assertEquals(payload.length, job.ready.length());
		assertEquals("lite", job.apk.edition);
		assertEquals("universal", job.apk.arch);
		assertEquals("999.0", manager.getPackageArchiveInfo(job.ready.getPath(), 0).versionName);
		assertEquals(sessions, manager.getPackageInstaller().getMySessions().size());
		assertEquals(BuildConfig.VERSION_NAME, manager.getPackageInfo(app.getPackageName(), 0).versionName);
		click(R.string.up_ready, R.string.up_dismiss);
		assertNull(Ui.get(() -> UpdateService.current));
	}

	@Test public void corruptedCandidateCannotBeInstalled() throws Exception {
		release();
		payload[payload.length / 2] ^= 1;
		settings();
		manual();
		assertNull(download(R.string.up_corrupt).ready);
		Ui.await("checksum rejection", () -> item(R.string.up_corrupt) != null);
		assertNull(Ui.get(() -> item(R.string.up_install)));
		assertFalse(new File(app.getCacheDir(), "app-updates/" + sha256 + ".apk").exists());
		click(R.string.up_failed_title, R.string.up_dismiss);
	}
}
