package com.lrqibazc.apkexport.transfer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;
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
import java.net.DatagramSocket;
import java.net.ServerSocket;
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

	private final NetReceiveTask.Callback receiver = new NetReceiveTask.Callback() {
		public void request(TransferJob job, String destination) { pending.add(job); }
		public void receiving(TransferJob job) {}
		public void progress(long bytes, long total, long speed) {}
		public void finished(String errors) { results.add(errors); }
		public void interrupted(int reason) { results.add(app.getString(reason)); }
	};
	private final NetSendTask.Callback sender = new NetSendTask.Callback() {
		public void devices(List<DeviceItem> devices) {}
		public void waiting(TransferJob job) {}
		public void started(TransferJob job) {}
		public void progress(long bytes, long total, long speed) {}
		public void finished(String error) { results.add(error); }
	};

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
				SystemClock.sleep(400);
			}
		} finally {
			Ui.get(() -> { task.close(); return null; });
		}
	}
}
