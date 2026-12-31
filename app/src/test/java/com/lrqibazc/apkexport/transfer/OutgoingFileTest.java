package com.lrqibazc.apkexport.transfer;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.channels.ServerSocketChannel;
import java.nio.file.Files;
import java.util.Random;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class OutgoingFileTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	@Test public void fileChannelTransfersExactLengthAndRefusesAReplacedApk() throws Exception {
		byte[] data = new byte[2 * 1024 * 1024 + 11];
		new Random(21).nextBytes(data);
		File file = folder.newFile();
		Files.write(file.toPath(), data);
		OutgoingFile sender = new OutgoingFile();
		try (ServerSocketChannel server = ServerSocketChannel.open()) {
			server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
			try (Socket client = new Socket(InetAddress.getLoopbackAddress(), server.socket().getLocalPort());
					Socket socket = server.accept().socket();
					FileInputStream source = new FileInputStream(file)) {
				client.setSoTimeout(5000);
				assertThrows(EOFException.class, () -> sender.send(socket, source, true, data.length - 1, n -> fail()));
				FutureTask<byte[]> read = new FutureTask<>(() -> {
					byte[] copy = new byte[data.length];
					DataInputStream in = new DataInputStream(client.getInputStream());
					in.readFully(copy);
					assertEquals(-1, in.read());
					return copy;
				});
				new Thread(read).start();
				AtomicInteger progress = new AtomicInteger();
				sender.send(socket, source, true, data.length, progress::addAndGet);
				socket.shutdownOutput();
				assertArrayEquals(data, read.get(8, TimeUnit.SECONDS));
				assertEquals(data.length, progress.get());
			}
		}
	}

	@Test public void streamsPipesWithoutLosingBytesOrLeakingExtraDataIntoTheNextFile() throws Exception {
		byte[] bytes = {1, 2, 3};
		ByteArrayOutputStream sent = new ByteArrayOutputStream();
		OutgoingFile sender = new OutgoingFile();
		try (Socket socket = new Socket() {
			@Override public OutputStream getOutputStream() { return sent; }
		}) {
			sender.send(socket, new ByteArrayInputStream(bytes), false, 3, n -> assertEquals(3, n));
			sender.send(socket, new ByteArrayInputStream(new byte[0]), false, 0, n -> fail());
			assertThrows(IOException.class, () -> sender.send(socket, new ByteArrayInputStream(bytes), false, 2, n -> fail()));
			assertArrayEquals(bytes, sent.toByteArray());
			assertThrows(EOFException.class, () -> sender.send(socket, new ByteArrayInputStream(bytes), false, 4, n -> {}));
			try {
				Thread.currentThread().interrupt();
				assertThrows(InterruptedIOException.class,
						() -> sender.send(socket, new ByteArrayInputStream(bytes), false, 3, n -> fail()));
			} finally {
				Thread.interrupted();
			}
		}
	}
}
