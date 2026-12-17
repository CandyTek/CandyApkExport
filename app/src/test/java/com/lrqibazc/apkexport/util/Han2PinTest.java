package com.lrqibazc.apkexport.util;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class Han2PinTest {
	@Test public void fullAndDoublePinyinPreserveLatinLettersAndDigits() {
		String[] original = Han2Pin.mainPY;
		try {
			Han2Pin.initMainPinyi("0");
			assertEquals("APKzhongguo 123", Han2Pin.getSelling("APK中国 123"));
			Han2Pin.initMainPinyi("7");
			assertEquals("APKvsgo 123", Han2Pin.getSelling("APK中国 123"));
		} finally {
			Han2Pin.mainPY = original;
		}
	}
}
