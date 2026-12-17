package com.lrqibazc.apkexport.util;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayDeque;
import java.util.ArrayList;

/** Traverse the selected directory without following nested links or recursing on the Java stack. */
final class MediaFiles {
	private static final int BATCH_SIZE = 128;

	private MediaFiles() {}

	interface Scanner { void submit(String[] paths); }

	static int submit(File folder, Scanner scanner) throws IOException {
		ArrayDeque<File> pending = new ArrayDeque<>();
		pending.add(folder.getCanonicalFile());
		ArrayList<String> files = new ArrayList<>(BATCH_SIZE);
		int submitted = 0;
		boolean unreadable = false;
		while (!pending.isEmpty()) {
			if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
			File[] entries = pending.removeLast().listFiles();
			if (entries == null) {
				unreadable = true;
				continue;
			}
			for (File entry : entries) {
				if (!entry.equals(entry.getCanonicalFile())) continue;
				if (entry.isDirectory()) {
					pending.add(entry);
				} else if (entry.isFile()) {
					files.add(entry.getPath());
					if (files.size() == BATCH_SIZE) {
						scanner.submit(files.toArray(new String[0]));
						submitted += files.size();
						files.clear();
					}
				}
			}
		}
		if (!files.isEmpty()) scanner.submit(files.toArray(new String[0]));
		if (unreadable) throw new IOException("Unable to list all media directories");
		return submitted + files.size();
	}
}
