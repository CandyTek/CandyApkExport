package com.lrqibazc.apkexport.util;

/** Decode historical values without rewriting user preferences. */
public final class PreferenceValues {
	public static final String DEFAULT_FOLDER = "/备份ApkExport";

	private PreferenceValues() {}

	static String folder(String raw) {
		if (raw == null || raw.trim().isEmpty()) return DEFAULT_FOLDER;
		StringBuilder path = new StringBuilder();
		for (String part : raw.split("/")) {
			if (part.isEmpty() || part.equals(".")) continue;
			if (part.equals("..") || part.indexOf(0) >= 0) return DEFAULT_FOLDER;
			path.append('/').append(part);
		}
		return path.length() == 0 ? DEFAULT_FOLDER : path.toString();
	}

	static int port(String raw, int fallback, boolean loopback) {
		return number(raw, fallback, loopback ? 0 : 1, 65535);
	}

	static int number(String raw, int fallback, int min, int max) {
		if (raw == null) return fallback;
		try {
			int value = Integer.parseInt(raw.trim());
			return value >= min && value <= max ? value : fallback;
		} catch (NumberFormatException invalid) {
			return fallback;
		}
	}

	static float decimal(String raw, float fallback, float min, float max) {
		if (raw == null) return fallback;
		try {
			float value = Float.parseFloat(raw.trim());
			return value >= min && value <= max ? value : fallback;
		} catch (NumberFormatException invalid) {
			return fallback;
		}
	}

	static int choice(String raw, int fallback, String[] choices) {
		if (raw != null) {
			for (String choice : choices) {
				if (choice.equals(raw.trim())) return number(choice, fallback, 0, Integer.MAX_VALUE);
			}
		}
		return fallback;
	}

	/** Saved codes use the tens digit for a sort key and the units digit for direction. */
	static int savedSort(int value) {
		int key = value / 10;
		int direction = value % 10;
		return key >= 1 && key <= 5 && (direction == 1 || direction == 2) ? value : 11;
	}

	static int xmlParser(int value) {
		return value == 20 ? 20 : 10;
	}

	public static int quickAction(int saved) {
		return saved >= 0 && saved <= 15 ? saved : 0;
	}
}
