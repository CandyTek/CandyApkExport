package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.model.AppInfo;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class AppFiltersTest {
	@Test public void sdkLimitsUseTheSelectedEndpointsEvenForFutureVersions() {
		assertTrue(AppFilters.matchesSdk(0, 0, 24));
		assertFalse(AppFilters.matchesSdk(0, 1, 35));
		assertFalse(AppFilters.matchesSdk(36, 21, 35));
		assertTrue(AppFilters.matchesSdk(36, 21, 36));
		assertFalse(AppFilters.matchesSdk(10000, 21, 36));
		assertFalse(AppFilters.matchesSdk(36, 21, 34));
		assertTrue(AppFilters.matchesSdk(24, 24, 24));
	}

	@Test public void levelsIncludeDeviceAndInstalledApisWithoutEmptyOrDuplicateSteps() {
		AppInfo first = new AppInfo();
		first.setMinSdk(21);
		first.setTargetSdk(37);
		AppInfo second = new AppInfo();
		second.setTargetSdk(10000);
		assertArrayEquals(new int[]{33, 37, 10000}, AppFilters.sdkLevels(Arrays.asList(first, second, first), 33, true));
		assertArrayEquals(new int[]{0, 21, 33}, AppFilters.sdkLevels(Arrays.asList(first, second), 33, false));
		assertArrayEquals(new int[]{37}, AppFilters.sdkLevels(Arrays.asList(first), 37, true));
	}
}
