package com.lrqibazc.apkexport.util;

import android.content.res.Resources;

import com.lrqibazc.apkexport.R;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Confine the date formatter to one list load or file adapter. */
public final class ListTimeFormatter {
	private static final long MINUTE = 60_000L;
	private static final long HOUR = 60 * MINUTE;
	private static final long DAY = 24 * HOUR;
	private final Resources resources;
	private final SimpleDateFormat absolute;
	private final boolean file;
	private final boolean relative;

	private ListTimeFormatter(Resources resources, boolean file, boolean relative) {
		this.resources = resources;
		this.file = file;
		this.relative = relative;
		absolute = new SimpleDateFormat(file ? "yyyy-MM-dd HH-mm" : "yyyy-MM-dd",
				resources.getConfiguration().locale);
	}

	public static ListTimeFormatter forApps(Resources resources, boolean relative) {
		return new ListTimeFormatter(resources, false, relative);
	}

	public static ListTimeFormatter forFiles(Resources resources, boolean relative) {
		return new ListTimeFormatter(resources, true, relative);
	}

	public String format(long now, long timestamp) {
		long elapsed = now - timestamp;
		if (!relative || elapsed > (file ? DAY : 30 * DAY)) return absolute.format(new Date(timestamp));
		if (elapsed > 3 * DAY) {
			int days = (int) (elapsed / DAY);
			return resources.getQuantityString(R.plurals.time_days, days, days);
		}
		if (elapsed > 2 * DAY) return resources.getString(R.string.time_two_days);
		if (elapsed > DAY) return resources.getString(R.string.time_yesterday);
		if (elapsed > HOUR) {
			return file ? resources.getString(R.string.time_precise, elapsed / HOUR, elapsed % HOUR / MINUTE)
					: resources.getString(R.string.time_hour, elapsed / HOUR);
		}
		if (elapsed > 2 * MINUTE) return resources.getString(R.string.time_minute, elapsed / MINUTE);
		return resources.getString(R.string.time_recent);
	}
}
