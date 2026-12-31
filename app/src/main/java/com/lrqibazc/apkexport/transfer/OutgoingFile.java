package com.lrqibazc.apkexport.transfer;

import java.io.EOFException;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.channels.FileChannel;

/** One sender per batch. Keep provider streams sequential, including pipes and sub-ranges. */
final class OutgoingFile {
	private static final int BLOCK = 1024 * 1024;
	private byte[] buffer;

	void send(Socket socket, InputStream source, boolean local, long length, IncomingFile.Progress progress)
			throws IOException {
		long sent = 0;
		if (local && source instanceof FileInputStream && socket.getChannel() != null) {
			FileChannel file = ((FileInputStream) source).getChannel();
			if (file.size() != length) throw new EOFException("Source size changed");
			while (sent < length) {
				checkCanceled();
				// Let Android use sendfile where supported. Never retry bytes already sent.
				int n = (int) file.transferTo(sent, Math.min(BLOCK, length - sent), socket.getChannel());
				if (n == 0) break;
				sent += n;
				progress.received(n);
			}
			if (sent == length) {
				if (file.size() != length) throw new EOFException("Source size changed");
				return;
			}
			file.position(sent);
		}
		if (buffer == null) buffer = new byte[IncomingFile.BUFFER_SIZE];
		OutputStream output = socket.getOutputStream();
		int count;
		while ((count = source.read(buffer)) != -1) {
			checkCanceled();
			if (count > length - sent) throw new IOException("Source grew");
			output.write(buffer, 0, count);
			sent += count;
			progress.received(count);
		}
		if (sent != length) throw new EOFException("Source truncated");
	}

	private static void checkCanceled() throws InterruptedIOException {
		if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
	}
}
