package com.lrqibazc.apkexport.ui.main;

import org.junit.Test;
import static org.junit.Assert.*;

public class AppFiltersTest {
	@Test public void sdkLimitsIncludeUnknownAndFutureVersionsOnlyAtTheEnds() {
		assertTrue(AppFilters.matchesSdk(0, 0, 24));
		assertFalse(AppFilters.matchesSdk(0, 1, 35));
		assertTrue(AppFilters.matchesSdk(36, 21, 35));
		assertFalse(AppFilters.matchesSdk(36, 21, 34));
		assertTrue(AppFilters.matchesSdk(24, 24, 24));
	}
}
