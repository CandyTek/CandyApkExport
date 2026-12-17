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
		try {
			try (OutputStream output = target.getOutputStream()) {
				if (output == null) throw new IOException("Cannot open destination");
				byte[] buffer = new byte[64 * 1024];
				long remaining = expected;
				while (true) {
					if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
					int count = input.read(buffer);
					if (count == -1) break;
					if (count > remaining) throw new IOException("Received more bytes than announced");
					output.write(buffer, 0, count);
					remaining -= count;
					progress.received(count);
				}
				if (remaining != 0) throw new EOFException("Missing " + remaining + " bytes");
			}
			if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
		} catch (IOException | RuntimeException failure) {
			if (!target.delete()) failure.addSuppressed(new IOException("Cannot remove incomplete file"));
			throw failure;
		}
	}
}
