package com.lrqibazc.apkexport.util;

/** Makes file names from untrusted sources safe to use. */
public final class FileNames {
	private static final String FALLBACK = "unnamed";

	private FileNames() {
	}

	/**
	 * Reduces a name received from another device to a plain file name, so it can't write outside the target folder.
	 */
	public static String toSafeFileName(String name) {
		if (name == null) {
			return FALLBACK;
		}
		String normalized = name.replace('\\', '/');
		String base = normalized.substring(normalized.lastIndexOf('/') + 1);
		StringBuilder safe = new StringBuilder(base.length());
		for (int i = 0; i < base.length(); i++) {
			char c = base.charAt(i);
			if (c >= ' ' && "?:*\"<>|".indexOf(c) < 0) {
				safe.append(c);
			}
		}
		String result = safe.toString().trim();
		// Names made only of dots mean "this folder" or "parent folder".
		return result.replace(".", "").isEmpty() ? FALLBACK : result;
	}
}
