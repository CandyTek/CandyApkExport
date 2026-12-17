package com.lrqibazc.apkexport.server;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.ui.share.ApkShareActivity;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileUtil;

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
	private final Session.Store store = new Session.Store(SystemClock::elapsedRealtime);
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
		prefs.edit().clear().putString("authType", "none").putBoolean("allowUpload", true).apply();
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
		assertTrue(files.contains("\"NeedUploadBtn\":0"));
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

	@Test public void uploadRequiresExplicitPermissionAndCannotOverwrite() throws Exception {
		String cookie = login();
		String body = "--upload\r\nContent-Disposition: form-data; name=\"file\"; filename=\"hello.txt\"\r\n"
				+ "Content-Type: text/plain\r\n\r\nfirst\r\n--upload--\r\n";
		String type = "multipart/form-data; boundary=upload";
		assertTrue(post("/upload", cookie, body, type).contains("\"status\":1"));
		prefs.edit().putString("webUploadEnabled", "true").apply();
		assertTrue(post("/upload", cookie, body, type).contains("\"status\":1"));
		assertFalse(new File(root, "hello.txt").exists());
		prefs.edit().putBoolean("webUploadEnabled", true).apply();
		assertTrue(post("/upload", cookie, body, type).contains("\"status\":0"));
		assertTrue(post("/upload", cookie, body.replace("first", "second"), type).contains("\"status\":1"));
		assertTrue(get(download("hello.txt", cookie), cookie).endsWith("first"));
		store.clear();
		assertTrue(get("/getfiles?path=/", cookie).startsWith("HTTP/1.0 401"));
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
			FileServerService.revokeAccess();
			assertNotEquals(original, waitForCode(runner, activity, original));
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
					: new FileHttpHandler(client, context, store, root);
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
