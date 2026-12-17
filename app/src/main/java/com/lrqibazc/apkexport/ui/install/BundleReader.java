package com.lrqibazc.apkexport.ui.install;

import com.lrqibazc.apkexport.util.FileNames;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class BundleReader {
	private static final int MAX_ENTRIES = 1024;
	private static final long MAX_BYTES = 4L << 30;

	interface Writer {
		void write(String name, InputStream entry) throws IOException;
	}

	private BundleReader() {}

	static Map<String, String> preview(InputStream source) throws IOException {
		return read(source, null, null, MAX_ENTRIES, MAX_BYTES);
	}

	static void copy(InputStream source, Map<String, String> preview, Writer writer) throws IOException {
		read(source, preview, writer, MAX_ENTRIES, MAX_BYTES);
	}

	/** Owns the source. Even ignored entries must pass through the same expansion budget. */
	static Map<String, String> read(InputStream source, Map<String, String> preview, Writer writer,
			int maxEntries, long maxBytes) throws IOException {
		if (source == null) throw new IOException("Cannot open bundle");
		Map<String, String> files = new LinkedHashMap<>();
		Set<String> names = new HashSet<>();
		byte[] buffer = new byte[64 * 1024];
		try (BufferedInputStream input = new BufferedInputStream(source);
				ZipInputStream zip = openArchive(input)) {
			Budget budget = new Budget(zip, maxBytes);
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			ZipEntry entry;
			while ((entry = zip.getNextEntry()) != null) {
				if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
				if (--maxEntries < 0) throw new IOException("Too many entries");
				if (entry.isDirectory() || !entry.getName().toLowerCase(Locale.ROOT).endsWith(".apk")) {
					while (budget.read(buffer) != -1) { /* count metadata too */ }
					continue;
				}
				String name = FileNames.toSafeFileName(entry.getName());
				if (!names.add(name.toLowerCase(Locale.ROOT)) || (preview != null && !preview.containsKey(name))) {
					throw new IOException("Unexpected APK name");
				}
				long before = budget.remaining;
				DigestInputStream in = new DigestInputStream(budget, digest);
				if (writer == null) {
					while (in.read(buffer) != -1) { /* preview the complete payload */ }
				} else {
					writer.write(name, in);
					if (in.read() != -1) throw new IOException("Incomplete write");
				}
				if (budget.remaining == before) throw new IOException("Empty APK");
				String fingerprint = Arrays.toString(digest.digest());
				if (preview != null && !fingerprint.equals(preview.get(name))) throw new IOException("APK changed");
				files.put(name, fingerprint);
			}
		} catch (NoSuchAlgorithmException unavailable) {
			throw new IOException(unavailable);
		}
		if (files.isEmpty() || (preview != null && !files.equals(preview))) throw new IOException("Incomplete bundle");
		return Collections.unmodifiableMap(files);
	}

	private static ZipInputStream openArchive(BufferedInputStream input) throws IOException {
		// A single ZIP member requires at least a local header, a central header and an end
		// record, even before including names or payload. Reject shorter streams before
		// older Android inflaters can get stuck trying to finish a partial deflate block.
		int minimum = 30 + 46 + 22;
		input.mark(minimum);
		new DataInputStream(input).readFully(new byte[minimum]);
		input.reset();
		return new ZipInputStream(input);
	}

	private static final class Budget extends FilterInputStream {
		long remaining;

		Budget(InputStream zip, long remaining) {
			super(zip);
			this.remaining = remaining;
		}

		private void check(long count) throws IOException {
			if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
			if ((remaining -= count) < 0) throw new IOException("Bundle too large");
		}

		@Override public int read() throws IOException {
			int value = in.read();
			check(value < 0 ? 0 : 1);
			return value;
		}

		@Override public int read(byte[] b, int offset, int length) throws IOException {
			int count = in.read(b, offset, length);
			if (length > 0 && count == 0) throw new IOException("Stalled ZIP entry");
			check(Math.max(0, count));
			return count;
		}
	}
}
