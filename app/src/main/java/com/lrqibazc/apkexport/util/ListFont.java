package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.util.Log;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/** The list font is local to this app. No document URI or storage permission is retained. */
public final class ListFont {
	public static final String DEFAULT = "default";
	public static final String IMPORTED = "imported";
	private static final String KEY = "list_font";
	private static final String IMPORT_NAME = "list_font_filename";
	private static final String SYSTEM = "system:";
	private static final int MAX_BYTES = 64 * 1024 * 1024;
	private static final String[] FAMILIES = {DEFAULT, "sans-serif", "sans-serif-light", "sans-serif-medium",
			"sans-serif-condensed", "serif", "monospace", "cursive"};
	private static String cachedKey;
	private static Typeface cached;

	private ListFont() {}

	public static String selected(Context context) {
		return SPUtil.getGlobalSharedPreferences(context).getString(KEY, DEFAULT);
	}

	private static File imported(Context context) {
		return new File(context.getFilesDir(), "list-font");
	}

	public static boolean isFamily(String key) {
		return !IMPORTED.equals(key) && !key.startsWith(SYSTEM);
	}

	public static String name(Context context, String key) {
		if (IMPORTED.equals(key)) {
			return SPUtil.getGlobalSharedPreferences(context).getString(IMPORT_NAME,
					context.getString(R.string.font_imported));
		}
		if (key.startsWith(SYSTEM)) return new File(key.substring(SYSTEM.length())).getName();
		for (int i = 0; i < FAMILIES.length; i++) {
			if (FAMILIES[i].equals(key)) return context.getResources().getStringArray(R.array.list_font_families)[i];
		}
		return context.getString(R.string.system_default);
	}

	public static List<String> choices(Context context) {
		List<String> choices = new ArrayList<>();
		if (imported(context).isFile()) choices.add(IMPORTED);
		java.util.Collections.addAll(choices, FAMILIES);
		TreeMap<String, String> files = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		// Android 10+ exposes installed fonts, including vendor additions.
		if (Build.VERSION.SDK_INT >= 29) {
			try {
				for (android.graphics.fonts.Font font : android.graphics.fonts.SystemFonts.getAvailableFonts()) {
					addSystemFont(files, font.getFile());
				}
			} catch (RuntimeException unavailable) {
				Log.w("ListFont", unavailable.getClass().getSimpleName());
			}
		}
		if (files.isEmpty()) {
			try {
				File[] fonts = new File(Environment.getRootDirectory(), "fonts").listFiles();
				if (fonts != null) for (File file : fonts) addSystemFont(files, file);
			} catch (SecurityException unavailable) {
				// Named system families are still available on restricted devices.
			}
		}
		choices.addAll(files.values());
		return choices;
	}

	private static void addSystemFont(TreeMap<String, String> files, File file) {
		if (file == null || !file.isFile() || !file.canRead()) return;
		String name = file.getName().toLowerCase(Locale.ROOT);
		if (name.endsWith(".ttf") || name.endsWith(".otf") || name.endsWith(".ttc")) {
			files.put(file.getName(), SYSTEM + file.getAbsolutePath());
		}
	}

	private static Typeface fromFile(File file) {
		try {
			if (!file.isFile()) return null;
			if (Build.VERSION.SDK_INT >= 26) return new Typeface.Builder(file).build();
			return Typeface.createFromFile(file);
		} catch (RuntimeException invalid) {
			return null;
		}
	}

	public static Typeface resolve(Context context, String key) {
		if (IMPORTED.equals(key)) return fromFile(imported(context));
		if (key.startsWith(SYSTEM)) return fromFile(new File(key.substring(SYSTEM.length())));
		for (String family : FAMILIES) {
			if (family.equals(key)) return DEFAULT.equals(key) ? Typeface.DEFAULT : Typeface.create(key, Typeface.NORMAL);
		}
		return null;
	}

	public static synchronized boolean select(Context context, String key) {
		Typeface face = resolve(context, key);
		if (face == null) return false;
		SPUtil.getGlobalSharedPreferences(context).edit().putString(KEY, key).apply();
		cachedKey = key;
		cached = face;
		return true;
	}

	public static synchronized Typeface current(Context context) {
		String key = selected(context);
		if (DEFAULT.equals(key)) return null;
		if (!key.equals(cachedKey)) {
			cached = resolve(context, key);
			cachedKey = key;
			if (cached == null) select(context, DEFAULT);
		}
		return DEFAULT.equals(cachedKey) ? null : cached;
	}

	/** Call once per inflated row. Preserve each style's title emphasis and leave default layouts untouched. */
	public static void apply(TextView... views) {
		Typeface font = current(views[0].getContext());
		if (font == null) return;
		for (TextView view : views) {
			if (view == null) continue;
			Typeface original = view.getTypeface();
			int style = original == null ? Typeface.NORMAL : original.getStyle();
			if (style == Typeface.NORMAL) view.setTypeface(font);
			else view.setTypeface(font, style);
		}
	}

	private static String displayName(Context context, Uri uri) {
		try (Cursor cursor = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME},
				null, null, null)) {
			if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
				String name = cursor.getString(0).trim();
				if (!name.isEmpty()) return name;
			}
		} catch (RuntimeException unavailable) {
			Log.w("ListFont", unavailable.getClass().getSimpleName());
		}
		return context.getString(R.string.font_imported);
	}

	/** Copy and validate off the UI thread. Only replace the previous file when the new face opens. */
	public static int importDocument(Context context, Uri uri) {
		File temp = null;
		try {
			temp = File.createTempFile("font-", ".tmp", context.getFilesDir());
			try (InputStream input = context.getContentResolver().openInputStream(uri);
					FileOutputStream output = new FileOutputStream(temp)) {
				if (input == null) return R.string.font_import_failed;
				byte[] buffer = new byte[32768];
				int total = 0;
				for (int n; (n = input.read(buffer)) != -1; ) {
					if (Thread.currentThread().isInterrupted()) return R.string.font_import_failed;
					total += n;
					if (total > MAX_BYTES) return R.string.font_too_large;
					output.write(buffer, 0, n);
				}
			}
			try (DataInputStream data = new DataInputStream(new FileInputStream(temp))) {
				int magic = data.readInt();
				// TrueType, OpenType and TrueType collections. Check the data even when the provider omits a suffix.
				if (magic != 0x00010000 && magic != 0x4f54544f && magic != 0x74746366 && magic != 0x74727565) {
					return R.string.font_import_failed;
				}
			}
			Typeface font = fromFile(temp);
			if (font == null) return R.string.font_import_failed;
			String name = displayName(context, uri);
			synchronized (ListFont.class) {
				if (Thread.currentThread().isInterrupted() || !temp.renameTo(imported(context))) {
					return R.string.font_import_failed;
				}
				temp = null;
				SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(context);
				prefs.edit().putString(IMPORT_NAME, name).putString(KEY, IMPORTED).apply();
				cachedKey = IMPORTED;
				cached = font;
			}
			return R.string.font_import_done;
		} catch (IOException | RuntimeException unavailable) {
			Log.w("ListFont", unavailable.getClass().getSimpleName());
			return R.string.font_import_failed;
		} finally {
			if (temp != null && !temp.delete()) Log.w("ListFont", "Could not remove temporary font");
		}
	}
}
