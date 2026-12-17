package com.lrqibazc.apkexport.transfer;

final class TransferProgress {
	private long sampledAt = System.nanoTime();
	private long sampledBytes;
	long bytes;
	long speed;

	static int percent(long bytes, long total) {
		if (total < 0 || bytes < 0) return -1;
		if (total == 0) return 100;
		return (int) Math.min(100, bytes * 100.0 / total);
	}

	static long rate(long delta, long millis) {
		return millis <= 0 ? 0 : (long) (delta * 1000.0 / millis);
	}

	boolean advance(int count, long total) {
		bytes += count;
		long now = System.nanoTime();
		long elapsed = (now - sampledAt) / 1_000_000;
		if (elapsed < 200 && bytes != total) return false;
		speed = rate(bytes - sampledBytes, elapsed);
		sampledAt = now;
		sampledBytes = bytes;
		return true;
	}
}
