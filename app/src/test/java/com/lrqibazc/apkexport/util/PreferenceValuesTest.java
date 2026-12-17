package com.lrqibazc.apkexport.util;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PreferenceValuesTest {
	@Test public void sortAndParserRetainOnlySupportedCodes() {
		for (int key = 1; key <= 5; key++) {
			for (int order = 1; order <= 2; order++) {
				int code = key * 10 + order;
				assertEquals(code, PreferenceValues.savedSort(code));
			}
		}
		for (int unknown : new int[]{-1, 0, 9, 10, 13, 20, 53, 61, 999, Integer.MAX_VALUE}) {
			assertEquals(11, PreferenceValues.savedSort(unknown));
		}
		assertEquals(10, PreferenceValues.xmlParser(10));
		assertEquals(20, PreferenceValues.xmlParser(20));
		assertEquals(10, PreferenceValues.xmlParser(999));
	}

	@Test public void exportFolderKeepsLegacySubdirectories() {
		for (String bad : new String[] {null, "", " ", "/", "///", "../app", "app/../dir"}) {
			assertEquals(PreferenceValues.DEFAULT_FOLDER, PreferenceValues.folder(bad));
		}
		assertEquals("/中文/old path", PreferenceValues.folder("中文/old path/"));
		assertEquals("/A/B", PreferenceValues.folder("/A//B"));
	}

	@Test public void onlyLoopbackMayRequestAnEphemeralPort() {
		for (String bad : new String[] {null, "", "abc", "-4", "0", "65536", "99999999999"}) {
			assertEquals(6565, PreferenceValues.port(bad, 6565, false));
		}
		assertEquals(0, PreferenceValues.port("0", 8080, true));
		assertEquals(1, PreferenceValues.port("1", 8080, false));
		assertEquals(65535, PreferenceValues.port("65535", 8080, false));
	}

	@Test public void unknownQuickActionsOpenTheMenu() {
		for (int i = 0; i <= 15; i++) assertEquals(i, PreferenceValues.quickAction(i));
		assertEquals(0, PreferenceValues.quickAction(-1));
		assertEquals(0, PreferenceValues.quickAction(16));
	}

	@Test public void numericSettingsHandleMalformedOldValues() {
		for (String invalid : new String[]{null, "", "  ", "NaN", "Infinity", "1e50", "1,5", "-4", "3.4"}) {
			org.junit.Assert.assertEquals(210, PreferenceValues.number(invalid, 210, 0, Integer.MAX_VALUE));
			org.junit.Assert.assertEquals(0.79f, PreferenceValues.decimal(invalid, 0.79f, 0.01f, 1f), 0.0f);
		}
		org.junit.Assert.assertEquals(0.01f, PreferenceValues.decimal(" 0.01 ", 0.79f, 0.01f, 1f), 0.0f);
		org.junit.Assert.assertEquals(0, PreferenceValues.number("0", 1, 0, 3));
		org.junit.Assert.assertEquals(1, PreferenceValues.number("4", 1, 0, 3));
		String[] options = {"11", "12", "999"};
		org.junit.Assert.assertEquals(12, PreferenceValues.choice("12", 999, options));
		org.junit.Assert.assertEquals(999, PreferenceValues.choice("13", 999, options));
	}
}
