package com.lrqibazc.apkexport.transfer;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.util.FileUtil;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/** CandyReader's interrupted/slow server scenarios adapted to the direct APK receiver. */
public class TransferRecoveryTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	@Rule public TemporaryFolder folder = new TemporaryFolder(app.getCacheDir());

	private FileItem reserve() throws IOException {
		return IncomingFile.reserve(folder.getRoot().getPath(), "测试.apk");
	}

	@Test public void stalledPeerLeavesNoFileAndReleasesTheName() throws Exception {
		InetAddress local = InetAddress.getByName("127.0.0.1");
		try (ServerSocket server = new ServerSocket(0, 1, local);
				Socket receiver = new Socket(local, server.getLocalPort());
				Socket peer = server.accept()) {
			receiver.setSoTimeout(300);
			FileItem partial = reserve();
			try {
				IncomingFile.receive(receiver.getInputStream(), partial, 64, n -> fail("No data sent"));
				fail("Expected timeout");
			} catch (SocketTimeoutException expected) {
				assertFalse(partial.exists());
				assertEquals("测试.apk", reserve().getName());
			}
		}
	}

	@Test public void interruptedTransferRetriesWithTheSameNameAndTheFullApkDigest() throws Exception {
		File apk = new File(app.getApplicationInfo().sourceDir);
		File original = folder.newFile("测试.apk");
		FileItem partial = reserve();
		InetAddress local = InetAddress.getByName("127.0.0.1");
		try (ServerSocket server = new ServerSocket(0, 1, local)) {
			try (Socket receiver = new Socket(local, server.getLocalPort()); Socket peer = server.accept()) {
				receiver.setSoTimeout(5000);
				peer.getOutputStream().write(new byte[512]);
				peer.shutdownOutput();
				AtomicLong progress = new AtomicLong();
				try {
					IncomingFile.receive(receiver.getInputStream(), partial, apk.length(), progress::addAndGet);
					fail("Expected a short read");
				} catch (EOFException expected) {
					assertEquals(512, progress.get());
					assertFalse(partial.exists());
				}
			}

			FileItem retry = reserve();
			assertEquals(partial.getName(), retry.getName());
			assertEquals("测试(1).apk", retry.getName());
			ExecutorService sender = Executors.newSingleThreadExecutor();
			try (Socket receiver = new Socket(local, server.getLocalPort()); Socket peer = server.accept()) {
				receiver.setSoTimeout(5000);
				Future<?> sent = sender.submit(() -> {
					try (FileInputStream input = new FileInputStream(apk);
							OutputStream output = peer.getOutputStream()) {
						byte[] chunk = new byte[4093];
						int count;
						while ((count = input.read(chunk)) != -1) output.write(chunk, 0, count);
					}
					return null;
				});
				AtomicLong progress = new AtomicLong();
				IncomingFile.receive(receiver.getInputStream(), retry, apk.length(), progress::addAndGet);
				sent.get(5, TimeUnit.SECONDS);
				assertEquals(apk.length(), progress.get());
				assertArrayEquals(FileUtil.fileHashes(apk), FileUtil.fileHashes(retry.getFile()));
				assertTrue(original.isFile());
				assertEquals(0, original.length());
			} finally {
				sender.shutdownNow();
			}
		}
	}
}
