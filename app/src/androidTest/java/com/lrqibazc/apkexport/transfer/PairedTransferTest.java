package com.lrqibazc.apkexport.transfer;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.model.DeviceItem;
import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.testing.Ui;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SPUtil;

import org.junit.Assume;
import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class PairedTransferTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	private final LinkedBlockingQueue<String> results = new LinkedBlockingQueue<>();
	private final LinkedBlockingQueue<TransferJob> pending = new LinkedBlockingQueue<>();
	private TransferJob outgoing;

	private final NetReceiveTask.Callback receiver = new NetReceiveTask.Callback() {
		public void request(TransferJob job, String destination) { pending.add(job); }
		public void receiving(TransferJob job) {}
		public void progress(long bytes, long total, long speed) {}
		public void finished(String errors) { results.add(errors); }
		public void interrupted(int reason) { results.add(app.getString(reason)); }
	};
	private final NetSendTask.Callback sender = new NetSendTask.Callback() {
		public void devices(List<DeviceItem> devices) {}
		public void waiting(TransferJob job) { outgoing = job; }
		public void started(TransferJob job) {}
		public void progress(long bytes, long total, long speed) {}
		public void finished(String error) { results.add(error); }
	};

	@Test public void directTransferKeepsTheOriginalApkAndDisambiguatesNames() throws Exception {
		AppInfo installed = new AppInfo();
		installed.setPkgName(app.getPackageName());
		installed.setLabel("本机");
		installed.setSourceDir("/untrusted");
		Intent intent = PreparedSendActivity.forApps(app, Arrays.asList(installed, installed), "demo");
		List<FileItem> items = PreparedSendActivity.prepare(app, intent);
		assertEquals("demo.apk", items.get(0).getName());
		assertEquals("demo(1).apk", items.get(1).getName());
		for (FileItem item : items) assertEquals(new File(app.getApplicationInfo().sourceDir), item.getFile());
		assertThrows(java.io.IOException.class, () -> PreparedSendActivity.prepare(app,
				new Intent().putExtra("files", "/untrusted")));
	}

	/** Replay the original APK Export wire format, without letting both sides use the new codec. */
	@Test public void originalAndConfirmedPeersGetExactBytesIncludingEmptyFiles() throws Exception {
		Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(app);
		String saved = prefs.getString("port_number", null);
		int port;
		try (ServerSocket available = new ServerSocket(0)) { port = available.getLocalPort(); }
		File file = File.createTempFile("测试-", ".apk", app.getCacheDir());
		File empty = File.createTempFile("empty", ".txt", app.getCacheDir());
		try {
			prefs.edit().putString("port_number", String.valueOf(port)).commit();
			try (FileOutputStream out = new FileOutputStream(file)) { out.write(data()); }
			NetSendTask task = Ui.get(() -> new NetSendTask(app, sender));
			try {
				String host = "127.0.0.1";
				for (boolean legacy : new boolean[]{true, false, true}) {
					Ui.get(() -> {
						IpMessage answer = legacy ? new IpMessage("1:1671000000000:Phone:2:null")
								: new IpMessage("2:0123456789abcdef0123456789abcdef:Phone:2:null");
						task.received(host, port, answer);
						task.send(Arrays.asList(new FileItem(file), new FileItem(empty)), host);
						assertEquals(legacy, outgoing.request.isLegacy());
						return null;
					});
					for (int i = 0; i < 2; i++) {
						try (Socket socket = new Socket(host, port)) {
							socket.setSoTimeout(5000);
							DataInputStream in = new DataInputStream(socket.getInputStream());
							DataOutputStream out = new DataOutputStream(socket.getOutputStream());
							if (!legacy) {
								out.writeUTF(outgoing.request.getPackageNumber());
								out.writeInt(i);
								assertEquals(1, in.read());
							}
							if (i == 0) {
								byte[] bytes = new byte[data().length];
								in.readFully(bytes);
								assertArrayEquals(data(), bytes);
							}
							assertEquals(-1, in.read());
							if (!legacy) out.writeByte(1);
						}
					}
					assertEquals("", results.poll(5, TimeUnit.SECONDS));
				}
			} finally {
				Ui.get(() -> { task.close(); return null; });
			}
		} finally {
			prefs.edit().putString("port_number", saved).commit();
			file.delete();
			empty.delete();
		}
	}

	@Test public void legacyReceiveWaitsForConsentAndWritesNoHandshakeBytes() throws Exception {
		Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(app);
		String saved = prefs.getString("User_MainFolder", null);
		String oldPort = prefs.getString("port_number", null);
		File folder = new File(app.getExternalFilesDir(null), "legacy-" + System.nanoTime());
		assertTrue(folder.mkdirs());
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
			int port = server.getLocalPort();
			server.setSoTimeout(5000);
			prefs.edit().putString("User_MainFolder", folder.getPath().substring(
					Environment.getExternalStorageDirectory().getPath().length()))
					.putString("port_number", String.valueOf(port)).commit();
			NetReceiveTask task = Ui.get(() -> new NetReceiveTask(app, receiver));
			try {
				Ui.get(() -> {
					task.received("127.0.0.1", port, new IpMessage(
							"1:1671000000000:Phone:4:测试.apk\u0007262151:empty.txt\u00070"));
					return null;
				});
				TransferJob job = pending.poll(5, TimeUnit.SECONDS);
				assertNotNull(job);
				assertEquals(0, folder.list().length);
				Ui.get(() -> { task.accept(job); return null; });
				for (int i = 0; i < 2; i++) {
					try (Socket peer = server.accept()) {
						peer.setSoTimeout(5000);
						if (i == 0) peer.getOutputStream().write(data());
						peer.shutdownOutput();
						assertEquals(-1, peer.getInputStream().read());
					}
				}
				assertEquals("", results.poll(5, TimeUnit.SECONDS));
				assertTrue(new File(folder, "empty.txt").isFile());
				byte[] bytes = new byte[data().length];
				try (DataInputStream in = new DataInputStream(new FileInputStream(new File(folder, "测试.apk")))) {
					in.readFully(bytes);
					assertEquals(-1, in.read());
				}
				assertArrayEquals(data(), bytes);
			} finally {
				Ui.get(() -> { task.close(); return null; });
			}
		} finally {
			prefs.edit().putString("User_MainFolder", saved).putString("port_number", oldPort).commit();
			FileUtil.deleteFolder(folder);
		}
	}

	@Test public void portConflictReleasesBothSocketsForRetry() throws Exception {
		Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(app);
		String saved = prefs.getString("port_number", null);
		try {
			try (DatagramSocket occupied = new DatagramSocket(0)) {
				int port = occupied.getLocalPort();
				prefs.edit().putString("port_number", Integer.toString(port)).apply();
				try {
					new NetSendTask(app, sender).close();
					fail("Expected UDP conflict");
				} catch (java.net.BindException expected) {
					try (ServerSocket tcp = new ServerSocket(port)) { assertTrue(tcp.isBound()); }
				}
				try {
					new NetReceiveTask(app, receiver).close();
					fail("Expected UDP conflict");
				} catch (java.net.BindException expected) {
					assertTrue(occupied.isBound());
				}
			}
			for (int i = 0; i < 5; i++) {
				Ui.get(() -> {
					new NetReceiveTask(app, receiver).close();
					new NetSendTask(app, sender).close();
					return null;
				});
			}
		} finally {
			prefs.edit().putString("port_number", saved).apply();
		}
	}

	/** Opt in with tools/paired.py. Use only our own test bytes and a fresh external app directory. */
	@Test public void paired() throws Exception {
		Bundle args = InstrumentationRegistry.getArguments();
		String role = args.getString("role");
		Assume.assumeTrue(role != null && app.getPackageName().endsWith(".p2test"));
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(app);
		String saved = prefs.getString("User_MainFolder", null);
		String port = prefs.getString("port_number", null);
		File folder = new File(app.getExternalFilesDir(null), "pair-" + System.nanoTime());
		assertTrue(folder.mkdirs());
		try {
			prefs.edit().putString("User_MainFolder", folder.getPath().substring(
					Environment.getExternalStorageDirectory().getPath().length())).putString("port_number", "26565").commit();
			if ("receiver".equals(role)) receive(folder, args.getString("peer"));
			else send(folder, args.getString("peer"));
		} finally {
			prefs.edit().putString("User_MainFolder", saved).putString("port_number", port).commit();
			FileUtil.deleteFolder(folder);
		}
	}

	private static byte[] data() {
		byte[] sample = new byte[262151];
		new Random(123).nextBytes(sample);
		return sample;
	}

	private void receive(File folder, String peer) throws Exception {
		NetReceiveTask task = Ui.get(() -> new NetReceiveTask(app, receiver));
		try {
			// The first request is left unanswered until the receiver's 30-second timeout.
			for (int run = -1; run < 4; run++) {
				TransferJob job = pending.poll(40, TimeUnit.SECONDS);
				assertNotNull("waiting for request " + run, job);
				assertEquals(peer, job.ip);
				assertEquals(2, job.files.size());
				if (run >= 2) assertTrue("batch transfer negotiated", job.request.isBatch());
				assertEquals("测试.apk", job.files.get(0).getFileName());
				if (run < 2) assertEquals(0, folder.list().length);
				if (run == 0) Ui.get(() -> { task.decline(job, R.string.receive_denied); return null; });
				else if (run > 0) Ui.get(() -> { task.accept(job); return null; });
				String result = results.poll(40, TimeUnit.SECONDS);
				assertNotNull(result);
				if (run == -1) assertEquals(app.getString(R.string.failure_timeout), result);
				assertEquals("batch " + run, run >= 2, result.isEmpty());
				if (run < 2) assertEquals(0, folder.list().length);
			}
			assertEquals(4, folder.list().length);
			for (String suffix : new String[]{"", "(1)"}) {
				File empty = new File(folder, "empty" + suffix + ".txt");
				assertTrue(empty.isFile());
				assertEquals(0, empty.length());
				try (java.io.DataInputStream in = new java.io.DataInputStream(
						new FileInputStream(new File(folder, "测试" + suffix + ".apk")))) {
					byte[] copy = new byte[data().length];
					in.readFully(copy);
					assertEquals(-1, in.read());
					assertArrayEquals(data(), copy);
				}
			}
		} finally {
			Ui.get(() -> { task.close(); return null; });
		}
	}

	private void send(File folder, String peer) throws Exception {
		File file = new File(folder, "测试.apk");
		File empty = new File(folder, "empty.txt");
		assertTrue(empty.createNewFile());
		try (FileOutputStream out = new FileOutputStream(file)) { out.write(data()); }
		NetSendTask task = Ui.get(() -> new NetSendTask(app, sender));
		try {
			// The first request is left unanswered until the receiver's 30-second timeout.
			for (int run = -1; run < 4; run++) {
				FileItem input = run == 1 ? new FileItem(file) {
					@Override public long length() { return file.length() + 1; }
				} : new FileItem(file);
				Ui.get(() -> { task.send(Arrays.asList(input, new FileItem(empty)), peer); return null; });
				String result = results.poll(42, TimeUnit.SECONDS);
				assertNotNull(result);
				if (run == 0) assertEquals(app.getString(R.string.toast_receive_refuse), result);
				assertEquals("batch " + run, run >= 2, result.isEmpty());
				if (run < 2) Ui.get(() -> { task.discover(peer); return null; });
				SystemClock.sleep(400);
			}
		} finally {
			Ui.get(() -> { task.close(); return null; });
		}
	}
}
