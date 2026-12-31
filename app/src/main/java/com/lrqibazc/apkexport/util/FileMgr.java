package com.lrqibazc.apkexport.util;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** One directory snapshot. All filesystem calls and sorting happen before binding a row. */
public final class FileMgr {
	public enum Sort { NAME, MODIFIED, SIZE }

	public static final class Entry {
		public final File file;
		public final boolean folder;
		public final long modified, size;
		public final String name;
		private final String searchName;

		private Entry(File file, boolean folder) {
			this.file = file;
			this.folder = folder;
			name = file.getName();
			searchName = name.toLowerCase(Locale.ROOT);
			modified = file.lastModified();
			size = folder ? 0 : file.length();
		}
	}

	private final List<Entry> entries;
	public final boolean readable;
	public final boolean canCreate;

	private FileMgr(List<Entry> entries, boolean readable, boolean canCreate) {
		this.entries = Collections.unmodifiableList(entries);
		this.readable = readable;
		this.canCreate = canCreate;
	}

	public static boolean inside(File root, File file) {
		return file.equals(root) || file.getPath().startsWith(root.getPath() + File.separator);
	}

	/** Android can alias the storage root itself. Nothing below that root may change on resolution. */
	public static File resolveWithin(File root, File file) throws IOException {
		if (!file.isAbsolute() || !inside(root, file)) return null;
		String relative = file.getPath().substring(root.getPath().length());
		File resolved = file.getCanonicalFile();
		return resolved.getPath().equals(root.getCanonicalPath() + relative) ? resolved : null;
	}

	public static boolean readableDirectory(File root, File file) throws IOException {
		return resolveWithin(root, file) != null && file.isDirectory() && file.canRead();
	}

	public static FileMgr scan(File root, File directory, boolean foldersOnly, boolean hidden,
			Sort order, boolean descending) {
		try {
			File[] files = readableDirectory(root, directory) ? directory.listFiles() : null;
			if (files != null) {
				List<Entry> entries = new ArrayList<>(files.length);
				for (File file : files) {
					if (Thread.currentThread().isInterrupted()) break;
					if (!hidden && file.getName().startsWith(".")) continue;
					boolean folder = file.isDirectory();
					if (folder || !foldersOnly) entries.add(new Entry(file, folder));
				}
				Collections.sort(entries, order(order, descending));
				return new FileMgr(entries, true, directory.canWrite());
			}
		} catch (IOException | SecurityException unavailable) {
			// Keep an inaccessible directory distinguishable from an empty one.
		}
		return new FileMgr(Collections.emptyList(), false, false);
	}

	private static Comparator<Entry> order(Sort order, boolean descending) {
		return (a, b) -> {
			if (a.folder != b.folder) return a.folder ? -1 : 1;
			int result = 0;
			if (order == Sort.MODIFIED) result = Long.compare(a.modified, b.modified);
			else if (order == Sort.SIZE) result = Long.compare(a.size, b.size);
			if (result == 0) result = a.searchName.compareTo(b.searchName);
			if (result == 0) result = a.name.compareTo(b.name);
			return descending ? -result : result;
		};
	}

	public List<Entry> matching(String query) {
		String text = query.trim().toLowerCase(Locale.ROOT);
		if (text.isEmpty()) return entries;
		List<Entry> matches = new ArrayList<>();
		for (Entry entry : entries) if (entry.searchName.contains(text)) matches.add(entry);
		return matches;
	}

	public static boolean create(File root, File parent, String name) {
		if (name.isEmpty() || !FileNames.toSafeFileName(name).equals(name) || name.contains("/")) return false;
		try {
			return readableDirectory(root, parent) && new File(parent, name).mkdir();
		} catch (IOException | SecurityException unavailable) {
			return false;
		}
	}
}
