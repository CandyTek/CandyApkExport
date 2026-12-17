package com.lrqibazc.apkexport.sort;

import com.lrqibazc.apkexport.model.AppInfo;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class AppSorterTest {
	private static AppInfo app(String label, String pkg, long installed, long updated, long size) {
		AppInfo app = new AppInfo();
		app.setLabel(label);
		app.setPkgName(pkg);
		app.setInstallTime(installed);
		app.setUpdateTime(updated);
		app.setSize(size);
		return app;
	}

	@Test public void savedCodesKeepTheirDirectionsAndTies() {
		AppInfo a = app("A", "b", 1, 3, 2);
		AppInfo b = app("B", "a", 3, 2, 1);
		AppInfo c = app("B", "c", 2, 1, 3);
		List<AppInfo> original = Arrays.asList(a, b, c);
		String[] expected = {"abc", "bca", "bac", "cab", "bca", "acb", "abc", "cba", "cab", "bac", "abc"};
		int[] codes = {11, 12, 21, 22, 31, 32, 41, 42, 51, 52, -1};
		for (int i = 0; i < codes.length; i++) {
			List<AppInfo> rows = Arrays.asList(a, b, c);
			AppSorter.mainListInfoSort(rows, codes[i]);
			StringBuilder order = new StringBuilder();
			for (AppInfo row : rows) order.append((char) ('a' + original.indexOf(row)));
			assertEquals("code " + codes[i], expected[i], order.toString());
		}
	}
}
