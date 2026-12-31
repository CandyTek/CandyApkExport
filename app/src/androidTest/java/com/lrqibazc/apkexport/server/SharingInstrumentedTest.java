package com.lrqibazc.apkexport.server;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.ui.share.ApkShareActivity;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileMgr;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SPUtil;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/** Real HTTP requests over loopback with private fixtures and separate test preferences. */
public class SharingInstrumentedTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	private final SharedPreferences prefs = app.getSharedPreferences("web_share_test", Context.MODE_PRIVATE);
	private Session.Store store = new Session.Store(SystemClock::elapsedRealtime);
	private final Context context = new ContextWrapper(app) {
		@Override
		public SharedPreferences getSharedPreferences(String name, int mode) {
			return prefs;
		}
	};
	private File fixture;
	private File root;
	private boolean apkMode;

	@Before public void setUp() throws Exception {
		prefs.edit().clear().putString("authType", "none").apply();
		fixture = new File(ExportUtil.shareCache(app), UUID.randomUUID().toString());
		root = new File(fixture, "WebShare");
		assertTrue(root.mkdirs());
		write(new File(root, "sample.txt"), "abcdef");
		write(new File(fixture, "private.txt"), "private");
	}

	private void write(File file, String value) throws Exception {
		try (FileOutputStream out = new FileOutputStream(file)) {
			out.write(value.getBytes(StandardCharsets.UTF_8));
		}
	}

	@After public void tearDown() {
		FileUtil.deleteFolder(fixture);
		prefs.edit().clear().apply();
	}

	@Test public void launcherAndReadOnlyShareUseActualApplicationId() throws Exception {
		assertEquals(BuildConfig.APPLICATION_ID, app.getPackageName());
		ComponentName alias = new ComponentName(app, "com.lrqibazc.apkexport.activities.MainActivity");
		assertTrue(app.getPackageManager().getActivityInfo(alias, 0).exported);
		Intent chooser = AppUtil.getFileShareIntent(app, "sample", new File(root, "sample.txt"), "text/plain", "", 0);
		Intent send = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
		assertEquals(0, send.getFlags() & Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
		assertTrue((send.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
		assertEquals("content", send.getClipData().getItemAt(0).getUri().getScheme());
		try (InputStream in = app.getContentResolver().openInputStream(send.getClipData().getItemAt(0).getUri())) {
			assertEquals('a', in.read());
		}
		android.net.Uri uri = send.getClipData().getItemAt(0).getUri();
		assertEquals(BuildConfig.APPLICATION_ID + ".provider", uri.getAuthority());
		assertTrue(uri.getPath().startsWith("/shared/"));
		for (String mode : new String[]{"w", "rw", "wa", "rwt"}) {
			try (android.os.ParcelFileDescriptor ignored = app.getContentResolver().openFileDescriptor(uri, mode)) {
				fail("Writable descriptor for " + mode);
			} catch (java.io.FileNotFoundException expected) {
				// A same-UID caller also gets read-only access.
			}
		}
		try {
			app.getContentResolver().delete(uri, null, null);
			fail("The provider must not delete files");
		} catch (UnsupportedOperationException expected) {
			assertTrue(new File(root, "sample.txt").isFile());
		}
		try {
			AppUtil.shareUri(app, new File(app.getCacheDir(), "shared-other/secret"));
			fail("Sibling of the share cache must be inaccessible");
		} catch (IllegalArgumentException expected) {
			// Outside the only configured provider root.
		}
	}

	@Test public void pairingProtectsListingRangeAndDownloadUntilLogout() throws Exception {
		assertTrue(get("/", "").contains("一次性配对码"));
		assertTrue(get("/getfiles?path=/", "").startsWith("HTTP/1.0 401"));
		assertTrue(post("/dologin", "", "code=bad", "text/plain").contains("\"status\":1"));
		String cookie = login();
		String files = get("/getfiles?path=..", cookie);
		assertTrue(files.contains("sample.txt"));
		assertFalse(files.contains("private.txt"));
		assertTrue(files.contains("\"NeedUploadBtn\":1"));
		assertTrue(get("/root/", cookie).startsWith("HTTP/1.0 404"));
		assertTrue(get("/createDownloadLink?filename=..%2Fprivate.txt", cookie).contains("\"status\":1"));
		String download = download("sample.txt", cookie);
		assertTrue(get(download, "").startsWith("HTTP/1.0 401"));
		assertTrue(get(download, login()).startsWith("HTTP/1.0 404"));
		assertTrue(get(download, cookie).endsWith("abcdef"));
		prefs.edit().putBoolean("multiThread", true).apply();
		String range = request("GET " + download, cookie, "Range: bytes=1-3\r\n", "");
		assertTrue(range.startsWith("HTTP/1.1 206"));
		assertTrue(range.endsWith("bcd"));
		assertTrue(post("/logout", cookie, "", "text/plain").contains("Max-Age=0"));
		assertTrue(get(download, cookie).startsWith("HTTP/1.0 401"));
	}

	@Test public void uploadDefaultsOnHonorsOptOutAndCannotOverwrite() throws Exception {
		String cookie = login();
		String body = "--upload\r\nContent-Disposition: form-data; name=\"file\"; filename=\"hello.txt\"\r\n"
				+ "Content-Type: text/plain\r\n\r\nfirst\r\n--upload--\r\n";
		String type = "multipart/form-data; boundary=upload";
		assertTrue(SPUtil.allowWebUploads(context));
		prefs.edit().putBoolean("webUploadEnabled", false).apply();
		assertTrue(post("/upload", cookie, body, type).contains("\"status\":1"));
		prefs.edit().putString("webUploadEnabled", "true").apply();
		assertTrue(post("/upload", cookie, body, type).contains("\"status\":1"));
		assertFalse(new File(root, "hello.txt").exists());
		prefs.edit().remove("webUploadEnabled").apply();
		assertTrue(post("/upload", cookie, body, type).contains("\"status\":0"));
		assertTrue(post("/upload", cookie, body.replace("first", "second"), type).contains("\"status\":1"));
		String tooLong = new String(new char[300]).replace('\0', 'z');
		assertTrue(post("/upload", cookie, body.replace("hello.txt", tooLong), type).contains("\"status\":1"));
		assertTrue(get(download("hello.txt", cookie), cookie).endsWith("first"));
		store.clear();
		assertTrue(get("/getfiles?path=/", cookie).startsWith("HTTP/1.0 401"));
	}

	@Test public void qrRedeemsOnceAndStaleLinksFallBackToManualEntryInBothModes() throws Exception {
		for (boolean apps : new boolean[]{false, true}) {
			apkMode = apps;
			String code = store.pairingCode();
			String url = "/?code=" + code;
			String first = get(url, "");
			assertTrue(first.startsWith("HTTP/1.0 303"));
			assertTrue(first.contains("Location: /\r\n"));
			assertTrue(first.contains("Referrer-Policy: no-referrer"));
			String cookie = first.split("Set-Cookie: ")[1].split(";")[0];
			assertTrue(get("/getfiles?path=/", cookie).contains(apps ? "Fixture.apk" : "sample.txt"));
			assertNotEquals(code, store.pairingCode());
			assertTrue(get(url, "").contains("一次性配对码"));
			assertTrue(get("/?code=bad", "").contains("一次性配对码"));
			assertFalse(get(url, "").contains("Set-Cookie:"));
			assertNotNull(login());
			store.clear();
		}
	}

	@Test public void passwordAndOpenSharesDoNotShowACodeOrLeakAPassword() throws Exception {
		String password = "测试 + &=!";
		assertTrue(WebPassword.save(context, password));
		assertFalse(prefs.getAll().containsValue(password));
		store = new Session.Store(SystemClock::elapsedRealtime, false, WebPassword.read(context));
		assertEquals("", store.pairingCode());
		String page = get("/", "");
		assertTrue(page.contains("访问密码"));
		assertFalse(page.contains(password));
		assertFalse(get("/?code=00000000", "").contains("Set-Cookie:"));
		assertTrue(post("/dologin", "", "code=", "text/plain").contains("\"status\":1"));
		assertTrue(post("/dologin", "", "password=wrong", "text/plain").contains("\"status\":1"));
		String response = post("/dologin", "", "password=" + java.net.URLEncoder.encode(password, "UTF-8"),
				"application/x-www-form-urlencoded");
		String cookie = response.split("Set-Cookie: ")[1].split(";")[0];
		assertTrue(get("/getfiles?path=/", cookie).contains("sample.txt"));
		assertTrue(WebPassword.save(context, ""));
		assertFalse(WebPassword.configured(context));
		store = new Session.Store(SystemClock::elapsedRealtime, false, null);
		for (boolean apps : new boolean[]{false, true}) {
			apkMode = apps;
			page = get("/", "");
			assertFalse(page.contains("/dologin"));
			cookie = page.split("Set-Cookie: ")[1].split(";")[0];
			String files = get("/getfiles?path=/", cookie);
			assertTrue(files.contains(apps ? "Fixture.apk" : "sample.txt"));
			assertTrue(files.contains("\"NeedUploadBtn\":" + (apps ? 0 : 1)));
		}
	}

	@Test public void upgradedSharesHonorExplicitLegacySettingsButIgnoreAnUnusedDefaultPassword() {
		prefs.edit().putString("password", "fixture").putBoolean("allowUpload", false).apply();
		assertTrue(SPUtil.useWebCode(context));
		assertFalse(SPUtil.allowWebUploads(context));
		assertFalse(WebPassword.configured(context));
		prefs.edit().putBoolean("webCodeEnabled", false).putBoolean("webUploadEnabled", true).apply();
		assertTrue(SPUtil.allowWebUploads(context));
		assertTrue(new WebShare(context, new Intent()).sessions.isPublic());
		prefs.edit().putString("authType", "passwd").apply();
		Session.Store protectedShare = new WebShare(context, new Intent()).sessions;
		assertTrue(protectedShare.requiresPassword());
		assertNull(protectedShare.guest());
		assertNotNull(protectedShare.signIn("fixture"));
		assertTrue(WebPassword.save(context, ""));
		assertFalse(prefs.contains("password"));
		assertFalse(prefs.contains("authType"));
		assertTrue(new WebShare(context, new Intent()).sessions.isPublic());
	}

	@Test public void defaultStorageRootAndExplicitFolderAreIndependentFromExportSettings() throws Exception {
		File storage = android.os.Environment.getExternalStorageDirectory();
		prefs.edit().putString("User_MainFolder", "/not-the-web-root").putString("serverPort", "0").apply();
		Intent selection = new Intent().putExtra("fileType", 0).putExtra("loopbackOnly", true);
		assertEquals(storage, new WebShare(context, selection).root);
		File selected = new File(app.getExternalFilesDir(null), "share-" + System.nanoTime());
		assertTrue(selected.mkdirs());
		try {
			prefs.edit().putString("webFolder", selected.getPath()).apply();
			WebShare share = new WebShare(context, selection);
			assertEquals(selected, share.root);
			new Thread(share).start();
			try {
				for (int n = 0; n < 200 && !share.ready && share.error.isEmpty(); n++) SystemClock.sleep(25);
				assertTrue(share.error, share.ready);
			} finally {
				share.close();
			}
		} finally {
			selected.delete();
		}
		for (String bad : new String[]{selected.getPath(), "/", "", storage.getPath() + "/../"}) {
			prefs.edit().putString("webFolder", bad).apply();
			WebShare share = new WebShare(context, selection);
			new Thread(share).start();
			try {
				for (int n = 0; n < 200 && !share.ready && share.error.isEmpty(); n++) SystemClock.sleep(25);
				assertFalse(share.ready);
				assertEquals(context.getString(R.string.share_folder_failed), share.error);
			} finally {
				share.close();
			}
		}
	}

	@Test public void incompleteMultipartUploadIsRemovedAndSameNameCanBeRetried() throws Exception {
		prefs.edit().putBoolean("webUploadEnabled", true).apply();
		String cookie = login();
		String type = "multipart/form-data; boundary=fixture";
		String body = "--fixture\r\nContent-Disposition: form-data; name=\"file\"; filename=\"retry.apk\"\r\n"
				+ "Content-Type: application/octet-stream\r\n\r\n";
		String incomplete = body + new String(new char[32768]).replace('\0', 'x');
		assertFalse(post("/upload", cookie, incomplete, type).contains("\"status\":0"));
		assertFalse(new File(root, "retry.apk").exists());
		assertTrue(post("/upload", cookie, body + "complete\r\n--fixture--\r\n", type).contains("\"status\":0"));
		assertTrue(get(download("retry.apk", cookie), cookie).endsWith("complete"));
	}

	@Test public void simultaneousBrowsersKeepDistinctFoldersAndDownloadContents() throws Exception {
		File sub = new File(root, "sub");
		assertTrue(sub.mkdir());
		write(new File(sub, "sample.txt"), "nested");
		String a = login();
		String b = login();
		assertTrue(get("/getfiles?path=sub", a).contains("sample.txt"));
		String nested = download("sample.txt", a);
		String top = download("sample.txt", b);
		assertTrue(get(nested, a).endsWith("nested"));
		assertTrue(get(top, b).endsWith("abcdef"));
		assertTrue(get(nested, b).startsWith("HTTP/1.0 404"));
		assertTrue(get("/getfiles?path=..", a).contains("sub"));
		assertTrue(get(nested, a).endsWith("nested"));
	}

	@Test public void apkModeExposesOnlySelection() throws Exception {
		apkMode = true;
		String cookie = login();
		assertTrue(get("/getfiles?path=/", cookie).contains("Fixture.apk (test.fixture)"));
		assertTrue(get("/root/", cookie).startsWith("HTTP/1.0 404"));
		assertTrue(get("/createDownloadLink?filename=Other(nope)", cookie).contains("\"status\":1"));
		String result = get(download("Fixture%20(test.fixture)", cookie), cookie);
		assertTrue(result.contains("Content-Disposition:"));
		assertTrue(result.endsWith("abcdef"));
	}

	private WebShare start(String pkg, int port) {
		prefs.edit().putString("serverPort", String.valueOf(port)).apply();
		WebShare share = new WebShare(context, new Intent().putExtra("fileType", 1)
				.putExtra("loopbackOnly", true).putStringArrayListExtra("list1", list(pkg))
				.putStringArrayListExtra("list2", list("Fixture"))
				.putStringArrayListExtra("list3", list(app.getApplicationInfo().sourceDir)));
		new Thread(share).start();
		for (int n = 0; n < 200 && !share.ready && share.error.isEmpty(); n++) SystemClock.sleep(25);
		return share;
	}

	@Test public void occupiedPortCanRestartWithNewSelectionAndNoPreviousLinks() throws Exception {
		int port;
		try (ServerSocket occupied = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
			port = occupied.getLocalPort();
			WebShare failed = start("first", port);
			try {
				assertEquals(context.getString(R.string.port_busy), failed.error);
				assertFalse(failed.ready);
			} finally {
				failed.close();
			}
		}
		WebShare first = start("first", port);
		Session old;
		String link;
		try {
			assertTrue("First listener: " + first.error, first.ready);
			old = first.sessions.pair(first.sessions.pairingCode());
			link = old.createDownloadToken("first.apk");
			assertEquals("first.apk", old.getRealPath(link));
		} finally {
			first.close();
		}
		WebShare second = start("second", port);
		try {
			assertTrue("Replacement listener: " + second.error, second.ready);
			assertEquals(list("second"), second.packages);
			assertNull(second.sessions.find(old.getToken()));
			assertNull(old.getRealPath(link));
			assertNotNull(second.sessions.pair(second.sessions.pairingCode()));
		} finally {
			second.close();
		}
		for (int i = 0; i < 5; i++) {
			WebShare next = start("repeat", port);
			try {
				assertTrue("Restart " + i + ": " + next.error, next.ready);
				assertEquals(port, next.port);
			} finally {
				next.close();
			}
		}
	}

	@Test public void shareScreenStartsAndRevokesAnApkShareOnLoopback() throws Exception {
		Assume.assumeFalse(ServerUtils.isMainServiceRunning(app));
		Instrumentation runner = InstrumentationRegistry.getInstrumentation();
		SharedPreferences config = PreferenceManager.getDefaultSharedPreferences(app);
		String previousPort = config.getString("serverPort", null);
		// Let the OS allocate a port. The activity binds only to loopback for this test.
		config.edit().putString("serverPort", "0").apply();
		Intent share = new Intent(app, ApkShareActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
				.putExtra("fileType", 1).putExtra("refresh1", 1).putExtra("loopbackOnly", true)
				.putStringArrayListExtra("list1", list(app.getPackageName()))
				.putStringArrayListExtra("list2", list("Fixture"))
				.putStringArrayListExtra("list3", list(app.getApplicationInfo().sourceDir));
		Activity activity = null;
		try {
			activity = runner.startActivitySync(share);
			String original = waitForCode(runner, activity, "");
			URL url = decode(runner, activity);
			assertEquals("127.0.0.1", url.getHost());
			assertEquals("code=" + original.substring(original.length() - 8), url.getQuery());
			String login = browse(url, url.getFile(), "");
			assertTrue(login.startsWith("HTTP/1.0 303"));
			String cookie = login.split("Set-Cookie: ")[1].split(";")[0];
			assertTrue(browse(url, "/getfiles?path=/", cookie).contains("Fixture.apk"));
			assertTrue(browse(url, url.getFile(), "").contains("一次性配对码"));
			String next = waitForCode(runner, activity, original);
			assertEquals("code=" + next.substring(next.length() - 8), decode(runner, activity).getQuery());
			FileServerService.revokeAccess();
			assertNotEquals(next, waitForCode(runner, activity, next));
			assertTrue(browse(url, "/getfiles?path=/", cookie).startsWith("HTTP/1.0 401"));
			Activity screen = activity;
			runner.runOnMainSync(() -> screen.findViewById(R.id.fragment_status_switch).performClick());
			runner.waitForIdleSync();
			assertFalse(ServerUtils.isMainServiceRunning(app));
		} finally {
			if (activity != null) runner.runOnMainSync(activity::finish);
			app.stopService(new Intent(app, FileServerService.class));
			config.edit().putString("serverPort", previousPort).apply();
		}
	}

	@Test public void passwordAndPublicScreensOfferPlainLinksAndStopOnScopeChange() throws Exception {
		Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		Assume.assumeFalse(ServerUtils.isMainServiceRunning(app) || WebPassword.configured(app));
		SharedPreferences config = SPUtil.getGlobalSharedPreferences(app);
		String previousPort = config.getString("serverPort", null);
		String previousPath = config.getString("webFolder", null);
		boolean hadCode = config.contains("webCodeEnabled");
		boolean useCode = SPUtil.useWebCode(app);
		File selected = new File(app.getExternalFilesDir(null), "browser-" + System.nanoTime());
		assertTrue(selected.mkdirs());
		try {
			write(new File(selected, "only.txt"), "ok");
			for (boolean protectedShare : new boolean[]{true, false}) {
				assertTrue(WebPassword.save(app, protectedShare ? "private" : ""));
				config.edit().putBoolean("webCodeEnabled", false).putString("serverPort", "0")
						.putString("webFolder", selected.getPath()).commit();
				ApkShareActivity activity = Ui.launch(ApkShareActivity.class, new Intent()
						.putExtra("fileType", 0).putExtra("refresh1", 1).putExtra("loopbackOnly", true));
				try {
					String status = app.getString(protectedShare ? R.string.share_password : R.string.share_open);
					Ui.await("ready without a code", () -> {
						TextView label = activity.findViewById(R.id.fragment_main_ip_textview);
						return status.contentEquals(label.getText()) && activity.findViewById(R.id.qrcode_imgbtn1).isShown();
					});
					URL url = decode(InstrumentationRegistry.getInstrumentation(), activity);
					assertEquals("/", url.getFile());
					assertNull(url.getUserInfo());
					String response = browse(url, "/", "");
					if (protectedShare) {
						assertTrue(response.contains("访问密码"));
						assertFalse(response.contains("Set-Cookie:"));
					} else {
						String cookie = response.split("Set-Cookie: ")[1].split(";")[0];
						String listing = browse(url, "/getfiles?path=/", cookie);
						assertTrue(listing.contains("only.txt"));
						assertTrue(listing.contains("\"public\":true"));
					}
					if (protectedShare) config.edit().putBoolean("webCodeEnabled", true).commit();
					else config.edit().putString("webFolder", selected.getParent()).commit();
					Ui.await("scope change stops the service", () -> !ServerUtils.isMainServiceRunning(app));
				} finally {
					Ui.finish(activity);
					app.stopService(new Intent(app, FileServerService.class));
				}
			}
		} finally {
			WebPassword.save(app, "");
			SharedPreferences.Editor edit = config.edit().putString("serverPort", previousPort)
					.putString("webFolder", previousPath);
			if (hadCode) edit.putBoolean("webCodeEnabled", useCode);
			else edit.remove("webCodeEnabled");
			edit.commit();
			FileUtil.deleteFolder(selected);
		}
	}

	private URL decode(Instrumentation runner, Activity activity) throws Exception {
		AtomicReference<Bitmap> qr = new AtomicReference<>();
		runner.runOnMainSync(() -> {
			ImageButton button = activity.findViewById(R.id.qrcode_imgbtn1);
			qr.set(((BitmapDrawable) button.getDrawable()).getBitmap());
		});
		Bitmap bitmap = qr.get();
		int w = bitmap.getWidth(), h = bitmap.getHeight();
		int[] pixels = new int[w * h];
		bitmap.getPixels(pixels, 0, w, 0, 0, w, h);
		BinaryBitmap binary = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w, h, pixels)));
		return new URL(new QRCodeReader().decode(binary).getText());
	}

	private String browse(URL url, String path, String cookie) throws Exception {
		try (Socket browser = new Socket("127.0.0.1", url.getPort())) {
			browser.setSoTimeout(5000);
			String request = "GET " + path + " HTTP/1.0\r\nCookie: " + cookie + "\r\n\r\n";
			browser.getOutputStream().write(request.getBytes(StandardCharsets.UTF_8));
			ByteArrayOutputStream response = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			int n;
			while ((n = browser.getInputStream().read(buffer)) != -1) response.write(buffer, 0, n);
			return response.toString("UTF-8");
		}
	}

	private String waitForCode(Instrumentation runner, Activity screen, String previous) {
		AtomicReference<String> text = new AtomicReference<>("");
		for (int i = 0; i < 80; i++) {
			runner.runOnMainSync(() -> {
				TextView view = screen.findViewById(R.id.fragment_main_ip_textview);
				text.set(view.getText().toString());
			});
			if (text.get().matches(".*[0-9]{8}") && !previous.equals(text.get())) {
				return text.get();
			}
			SystemClock.sleep(100);
		}
		throw new AssertionError("Waiting for pairing code timed out");
	}

	private String login() throws Exception {
		String code = "code=" + store.pairingCode();
		String response = post("/dologin", "", code, "application/x-www-form-urlencoded");
		assertTrue(response.contains("HttpOnly; SameSite=Strict"));
		assertTrue(post("/dologin", "", code, "text/plain").contains("\"status\":1"));
		return response.split("Set-Cookie: ")[1].split(";")[0];
	}

	private String download(String name, String cookie) throws Exception {
		String data = get("/createDownloadLink?filename=" + name, cookie);
		return "/download?path=" + new JSONObject(data.split("\r\n\r\n")[1]).getString("token");
	}

	private String get(String path, String cookie) throws Exception {
		return request("GET " + path, cookie, "", "");
	}

	private String post(String path, String cookie, String body, String type) throws Exception {
		return request("POST " + path, cookie,
				"X-Requested-With: XMLHttpRequest\r\nContent-Type: " + type + "\r\n", body);
	}

	private String request(String line, String cookie, String headers, String body) throws Exception {
		InetAddress local = InetAddress.getByName("127.0.0.1");
		try (ServerSocket server = new ServerSocket(0, 1, local);
				Socket browser = new Socket(local, server.getLocalPort());
				Socket client = server.accept()) {
			browser.setSoTimeout(5000);
			String request = line + " HTTP/1.0\r\nCookie: " + cookie + "\r\n" + headers
					+ "Content-Length: " + body.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" + body;
			browser.getOutputStream().write(request.getBytes(StandardCharsets.UTF_8));
			browser.shutdownOutput();
			Runnable handler = apkMode
					? new ApkHttpHandler(client, context, store, list("test.fixture"), list("Fixture"),
							list(new File(root, "sample.txt").getPath()), "")
					: new FileHttpHandler(client, context, store, FileMgr.resolveWithin(fixture, root));
			new Thread(handler).start();
			ByteArrayOutputStream response = new ByteArrayOutputStream();
			byte[] bytes = new byte[4096];
			int n;
			while ((n = browser.getInputStream().read(bytes)) != -1) {
				response.write(bytes, 0, n);
			}
			return response.toString("UTF-8");
		}
	}

	private ArrayList<String> list(String value) {
		return new ArrayList<>(Collections.singletonList(value));
	}
}
