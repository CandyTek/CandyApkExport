package com.lrqibazc.apkexport.util;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Packs an app's base APK and split APKs into one {@code .apks} file: a zip with each APK at its top level.
 * An app installed from splits can't be reinstalled from its base APK alone.
 */
public final class ApkBundle {
	public static final String EXTENSION = ".apks";
	public static final String MIME_TYPE = "application/octet-stream";

	private static final int BUFFER_SIZE = 64 * 1024;

	private ApkBundle() {
	}

	/** Writes a bundle to a stream, leaving the stream open. */
	public static void write(String basePath, String[] splitPaths, OutputStream out) throws IOException {
		// Closing the ZIP releases the deflater. The caller still owns the enclosing stream.
		try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(out, BUFFER_SIZE) {
			@Override public void close() throws IOException { flush(); }
		})) {
			zip.setLevel(Deflater.BEST_SPEED);
			addEntry(zip, new File(basePath));
			if (splitPaths != null) for (String split : splitPaths) addEntry(zip, new File(split));
		}
	}

	/** Writes a bundle to a file. A failed write leaves no partial file behind. */
	public static boolean writeToFile(String basePath, String[] splitPaths, File dest) {
		try {
			if (!dest.createNewFile()) return false;
		} catch (IOException | SecurityException unavailable) {
			return false;
		}
		return writeReserved(basePath, splitPaths, dest);
	}

	/** The caller has atomically created dest and owns its cleanup on failure. */
	static boolean writeReserved(String basePath, String[] splitPaths, File dest) {
		try (OutputStream out = new FileOutputStream(dest)) {
			write(basePath, splitPaths, out);
			return true;
		} catch (IOException | SecurityException failure) {
			dest.delete();
			return false;
		}
	}

	private static void addEntry(ZipOutputStream zip, File apk) throws IOException {
		zip.putNextEntry(new ZipEntry(apk.getName()));
		try (InputStream in = new FileInputStream(apk)) {
			byte[] buffer = new byte[BUFFER_SIZE];
			int read;
			while ((read = in.read(buffer)) != -1) {
				if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
				zip.write(buffer, 0, read);
			}
		}
		zip.closeEntry();
	}
}
