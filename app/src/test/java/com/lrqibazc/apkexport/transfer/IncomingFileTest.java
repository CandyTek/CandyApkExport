package com.lrqibazc.apkexport.transfer;

import com.lrqibazc.apkexport.model.FileItem;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class IncomingFileTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	private FileItem reserve() throws IOException {
		return IncomingFile.reserve(folder.getRoot().getPath(), "sample.apk");
	}

	@Test public void preservesZeroLengthFilesAndLargePayloadsAcrossBufferBoundaries() throws Exception {
		for (int length : new int[]{0, 65536, 65537, 2 * 1024 * 1024 + 1}) {
			byte[] data = new byte[length];
			new Random(23).nextBytes(data);
			FileItem target = reserve();
			AtomicInteger progress = new AtomicInteger();
			IncomingFile.receive(new ByteArrayInputStream(data), target, data.length, progress::addAndGet);
			assertEquals(length, progress.get());
			assertArrayEquals(data, Files.readAllBytes(target.getFile().toPath()));
		}
	}

	@Test public void tcpDisconnectRemovesOnlyIncompleteCopyAndAllowsRetry() throws Exception {
		File original = folder.newFile("sample.apk");
		Files.write(original.toPath(), new byte[]{42});
		FileItem partial = reserve();
		InetAddress local = InetAddress.getByName("127.0.0.1");
		try (ServerSocket server = new ServerSocket(0, 1, local);
				Socket receiver = new Socket(local, server.getLocalPort());
				Socket peer = server.accept()) {
			receiver.setSoTimeout(3000);
			peer.getOutputStream().write(1);
			peer.shutdownOutput();
			assertThrows(EOFException.class, () ->
					IncomingFile.receive(receiver.getInputStream(), partial, 2, n -> {}));
		}
		assertFalse(partial.exists());
		FileItem retry = reserve();
		assertEquals("sample(1).apk", retry.getName());
		IncomingFile.receive(new ByteArrayInputStream(new byte[]{1, 2}), retry, 2, n -> {});
		assertArrayEquals(new byte[]{1, 2}, Files.readAllBytes(retry.getFile().toPath()));
		assertArrayEquals(new byte[]{42}, Files.readAllBytes(original.toPath()));
	}

	@Test public void refusesMoreBytesThanAnnounced() throws Exception {
		FileItem target = reserve();
		assertThrows(IOException.class, () ->
				IncomingFile.receive(new ByteArrayInputStream(new byte[2]), target, 1, n -> fail()));
		assertFalse(target.exists());
	}

	@Test public void oneConnectionSeparatesEmptyAndNonemptyFilesAndCleansUpOnlyTheShortOne() throws Exception {
		ByteArrayInputStream input = new ByteArrayInputStream(new byte[]{1, 2, 3, 4, 5});
		byte[] buffer = new byte[2];
		FileItem first = reserve(), empty = reserve(), partial = reserve();
		AtomicInteger count = new AtomicInteger();
		IncomingFile.receive(input, first, 3, count::addAndGet, buffer, false);
		IncomingFile.receive(input, empty, 0, count::addAndGet, buffer, false);
		assertEquals(3, count.get());
		assertEquals(2, input.available());
		assertThrows(EOFException.class, () -> IncomingFile.receive(input, partial, 3, count::addAndGet, buffer, true));
		assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(first.getFile().toPath()));
		assertTrue(empty.exists());
		assertEquals(0, empty.length());
		assertFalse(partial.exists());
	}

	@Test public void cancellationDuringWriteClosesAndRemovesTheFile() throws Exception {
		FileItem target = reserve();
		try {
			assertThrows(InterruptedIOException.class, () -> IncomingFile.receive(
					new ByteArrayInputStream(new byte[65537]), target, 65537, n -> Thread.currentThread().interrupt()));
		} finally {
			Thread.interrupted();
		}
		assertFalse(target.exists());
	}

	@Test public void readTimeoutCleansUpDestination() throws Exception {
		FileItem target = reserve();
		assertThrows(SocketTimeoutException.class, () -> IncomingFile.receive(new java.io.InputStream() {
			@Override public int read() throws IOException {
				throw new SocketTimeoutException();
			}
		}, target, 100, n -> fail()));
		assertFalse(target.exists());
	}

	@Test public void unavailableOutputOrFailureAtCloseCannotLeaveAnApparentlyCompleteFile() throws Exception {
		for (boolean unavailable : new boolean[]{true, false}) {
			FileItem target = new FileItem(folder.newFile()) {
				@Override public OutputStream getOutputStream() {
					if (unavailable) return null;
					return new java.io.ByteArrayOutputStream() {
						@Override public void close() throws IOException {
							throw new IOException("storage full");
						}
					};
				}
			};
			assertThrows(IOException.class, () ->
					IncomingFile.receive(new ByteArrayInputStream(new byte[2]), target, 2, n -> {}));
			assertFalse(target.exists());
		}
	}

	@Test public void cannotReserveAFileUnderAnotherFile() throws Exception {
		File occupied = folder.newFile("occupied");
		assertThrows(IOException.class, () -> IncomingFile.reserve(occupied.getPath(), "sample.apk"));
		assertTrue(occupied.isFile());
	}
}
