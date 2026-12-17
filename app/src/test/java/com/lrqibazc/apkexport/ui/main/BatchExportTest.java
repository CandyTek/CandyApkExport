package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.model.AppInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class BatchExportTest {
	private static AppInfo app(String pkg, long bytes) {
		AppInfo item = new AppInfo();
		item.setPkgName(pkg);
		item.setSize(bytes);
		return item;
	}

	@Test public void sizeWeightedProgressIncludesFailedItemsAndUsesLongByteCounts() {
		long gib = 1L << 30;
		BatchExport task = new BatchExport();
		List<Integer> progress = new ArrayList<>();
		List<Integer> remaining = new ArrayList<>();
		task.run(Arrays.asList(app("large", 3 * gib), app("bad", gib), app("empty", 0)), true,
				(item, index) -> index != 2, (percent, left) -> {
					progress.add(percent);
					remaining.add(left);
				});
		assertEquals(4 * gib, task.bytes);
		assertEquals(Arrays.asList(75, 100, 100), progress);
		assertEquals(Arrays.asList(2, 1, 0), remaining);
		assertEquals(Arrays.asList("bad"), task.failed);
		assertEquals(2, task.succeeded);
	}

	@Test public void interruptBetweenItemsStopsWritesAndDoesNotReportCompletion() {
		BatchExport task = new BatchExport();
		List<String> saved = new ArrayList<>();
		List<Integer> progress = new ArrayList<>();
		try {
			task.run(Arrays.asList(app("first", 3), app("second", 1)), false, (item, index) -> {
				saved.add(item.getPkgName());
				return true;
			}, (percent, left) -> {
				progress.add(percent);
				Thread.currentThread().interrupt();
			});
		} finally {
			Thread.interrupted();
		}
		assertEquals(Arrays.asList("first"), saved);
		assertEquals(Arrays.asList(50), progress);
		assertEquals(1, task.succeeded);
	}

	@Test public void zeroByteItemsStillFinishAndKeepOneBasedNames() {
		AppInfo first = new AppInfo();
		first.setSize(0L);
		first.setPkgName("first");
		AppInfo last = new AppInfo();
		last.setSize(0L);
		BatchExport task = new BatchExport();
		List<Integer> progress = new ArrayList<>();
		task.run(Arrays.asList(first, last), true, (app, n) -> n == 2, (p, left) -> progress.add(p));
		assertEquals(Arrays.asList(50, 100), progress);
		assertEquals(Arrays.asList("first"), task.failed);
		assertEquals(1, task.succeeded);
	}
}
