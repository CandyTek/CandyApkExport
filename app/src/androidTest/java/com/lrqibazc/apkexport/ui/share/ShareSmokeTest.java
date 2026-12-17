package com.lrqibazc.apkexport.ui.share;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

/** No references to app classes or generated R IDs. Can run against the isolated R8 build too. */
public class ShareSmokeTest {
	private final Instrumentation runner = InstrumentationRegistry.getInstrumentation();
	private final Context app = runner.getTargetContext();

	private int id(String name) {
		return app.getResources().getIdentifier(name, "id", app.getPackageName());
	}

	private static ArrayList<String> one(String value) {
		return new ArrayList<>(Collections.singletonList(value));
	}

	@Test public void qrAndLoopbackPage() throws Exception {
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		int port;
		try (ServerSocket reserved = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
			port = reserved.getLocalPort();
		}
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
		String old = prefs.getString("serverPort", null);
		prefs.edit().putString("serverPort", String.valueOf(port)).commit();
		Intent share = new Intent().setClassName(app, "com.lrqibazc.apkexport.ui.share.ApkShareActivity")
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
				.putExtra("fileType", 1).putExtra("refresh1", 1).putExtra("loopbackOnly", true)
				.putStringArrayListExtra("list1", one(app.getPackageName()))
				.putStringArrayListExtra("list2", one("Fixture"))
				.putStringArrayListExtra("list3", one(app.getApplicationInfo().sourceDir));
		try {
			Activity screen = runner.startActivitySync(share);
			try {
				AtomicBoolean ready = new AtomicBoolean();
				for (int i = 0; i < 150 && !ready.get(); i++) {
					runner.runOnMainSync(() -> {
						ImageButton image = screen.findViewById(id("qrcode_imgbtn1"));
						TextView label = screen.findViewById(id("fragment_main_ip_textview"));
						Drawable qr = image.getDrawable();
						if (!(qr instanceof BitmapDrawable) || !label.getText().toString().matches(".*[0-9]{8}")) return;
						Bitmap bitmap = ((BitmapDrawable) qr).getBitmap();
						int first = bitmap.getPixel(0, 0);
						for (int x = 1; x < bitmap.getWidth(); x++) {
							if (first != bitmap.getPixel(x, bitmap.getHeight() / 2)) ready.set(true);
						}
					});
					if (!ready.get()) SystemClock.sleep(100);
				}
				assertTrue("QR and pairing code", ready.get());
				// Act as an external browser without granting the app HTTP client access.
				try (Socket socket = new Socket()) {
					socket.connect(new InetSocketAddress("127.0.0.1", port), 5000);
					socket.setSoTimeout(5000);
					socket.getOutputStream().write(("GET / HTTP/1.1\r\nHost: 127.0.0.1:" + port
							+ "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
					String status = new BufferedReader(new InputStreamReader(socket.getInputStream(),
							StandardCharsets.US_ASCII)).readLine();
					assertNotNull(status);
					assertTrue(status, status.startsWith("HTTP/1.") && status.contains(" 200 "));
				}
				runner.runOnMainSync(() -> screen.findViewById(id("fragment_status_switch")).performClick());
			} finally {
				runner.runOnMainSync(screen::finish);
			}
		} finally {
			app.stopService(new Intent().setClassName(app, "com.lrqibazc.apkexport.server.FileServerService"));
			prefs.edit().putString("serverPort", old).commit();
		}
	}
}
