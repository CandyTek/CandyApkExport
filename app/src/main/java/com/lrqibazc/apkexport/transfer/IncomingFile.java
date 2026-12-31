package com.lrqibazc.apkexport.transfer;

import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.util.FileUtil;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;

/** Each transfer owns a newly reserved destination, never an existing file with the same name. */
final class IncomingFile {
	static final int BUFFER_SIZE = 256 * 1024;

	interface Progress {
		void received(int bytes);
	}

	private IncomingFile() {}

	static FileItem reserve(String directory, String name) throws IOException {
		int dot = name.lastIndexOf('.');
		String stem = dot > 0 ? name.substring(0, dot) : name;
		String suffix = dot > 0 ? name.substring(dot) : "";
		return new FileItem(FileUtil.makeFilePath(directory, stem, suffix));
	}

	static void receive(InputStream input, FileItem target, long expected, Progress progress) throws IOException {
		receive(input, target, expected, progress, new byte[BUFFER_SIZE], true);
	}

	static void receive(InputStream input, FileItem target, long expected, Progress progress, byte[] buffer, boolean last)
			throws IOException {
		try {
			try (OutputStream output = target.getOutputStream()) {
				if (output == null) throw new IOException("Cannot open destination");
				long remaining = expected;
				int filled = 0;
				if (last && remaining == 0) requireEnd(input);
				while (remaining > 0) {
					if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
					int count = input.read(buffer, filled, (int) Math.min(remaining, buffer.length - filled));
					if (count == -1) throw new EOFException("Missing " + remaining + " bytes");
					// Coalesce short TCP reads before writing across FUSE or a document provider.
					filled += count;
					remaining -= count;
					if (last && remaining == 0) requireEnd(input);
					if (filled == buffer.length || remaining == 0) {
						output.write(buffer, 0, filled);
						filled = 0;
					}
					progress.received(count);
				}
			}
			if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
		} catch (IOException | RuntimeException failure) {
			if (!target.delete()) failure.addSuppressed(new IOException("Cannot remove incomplete file"));
			throw failure;
		}
	}

	private static void requireEnd(InputStream input) throws IOException {
		if (input.read() != -1) throw new IOException("Received more bytes than announced");
	}
}
