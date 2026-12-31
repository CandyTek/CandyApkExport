package com.lrqibazc.apkexport.transfer;

import java.util.Locale;

final class TransferProgress {
	private static final String[] UNITS = {"B", "KiB", "MiB", "GiB", "TiB", "PiB", "EiB"};
	// Four 250 ms intervals smooth short bursts and drop to zero during a stall.
	static final int INTERVAL_MS = 250;
	private final long[] times = new long[4];
	private final long[] counts = new long[4];
	private long started;
	private int next;
	volatile long bytes;

	void start(long now) {
		started = now;
		next = 0;
		bytes = 0;
		java.util.Arrays.fill(times, now);
		java.util.Arrays.fill(counts, 0);
	}

	/** Called by the UI timer. The worker only updates the cumulative byte count. */
	long sample(long now) {
		long current = bytes;
		long result = rate(current - counts[next], now - times[next]);
		counts[next] = current;
		times[next] = now;
		next = (next + 1) % times.length;
		return result;
	}

	long average(long now) {
		return rate(bytes, Math.max(1, now - started));
	}

	static int percent(long bytes, long total) {
		if (total < 0 || bytes < 0) return -1;
		if (total == 0) return 100;
		return (int) Math.min(100, bytes * 100.0 / total);
	}

	static long rate(long delta, long millis) {
		return millis <= 0 ? 0 : (long) (delta * 1000.0 / millis);
	}

	/** Use the same binary units on all Android versions and in the browser. */
	static String size(long bytes) {
		if (bytes < 1024) return bytes + " B";
		int unit = 0;
		double value = bytes;
		while (value >= 1024 && unit + 1 < UNITS.length) {
			value /= 1024;
			unit++;
		}
		return String.format(Locale.getDefault(), "%.2f %s", value, UNITS[unit]);
	}

	static long secondsRemaining(long bytes, long total, long speed) {
		if (bytes >= total || speed <= 0) return 0;
		return 1 + (total - bytes - 1) / speed;
	}
}
