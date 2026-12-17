package com.lrqibazc.apkexport.server;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HttpTextTest {
	@Test
	public void queryValueKeepsEqualsSigns() {
		assertEquals("a=b.txt", HttpText.queryValue("/createDownloadLink?filename=a=b.txt"));
		assertEquals("x", HttpText.queryValue("/download?path=x"));
	}

	@Test
	public void queryValueIsNullWhenMissing() {
		assertNull(HttpText.queryValue("/download"));
		assertNull(HttpText.queryValue("/download?path"));
		assertNull(HttpText.queryValue("/download?path="));
	}

	@Test
	public void parsesRanges() {
		assertArrayEquals(new long[]{100, 199}, HttpText.parseRange("bytes=100-199", 1000));
		assertArrayEquals(new long[]{990, 999}, HttpText.parseRange("bytes=990-", 1000));
		assertArrayEquals(new long[]{0, 999}, HttpText.parseRange("bytes=0-5000", 1000));
	}

	@Test
	public void rejectsRangesThatCantBeMet() {
		assertNull(HttpText.parseRange("bytes=1000-", 1000));
		assertNull(HttpText.parseRange("bytes=5-2", 1000));
		assertNull(HttpText.parseRange("bytes=-5", 1000));
		assertNull(HttpText.parseRange("bytes=a-b", 1000));
		assertNull(HttpText.parseRange("items=0-1", 1000));
		assertNull(HttpText.parseRange("bytes=0-1", 0));
	}

	@Test
	public void contentDispositionCantBreakOutOfTheHeader() {
		String value = HttpText.contentDisposition("a\"\r\nSet-Cookie: x=1.apk");
		assertFalse(value.contains("\r"));
		assertFalse(value.contains("\n"));
		assertTrue(value.startsWith("attachment; filename=\"a___Set-Cookie: x=1.apk\""));
	}

	@Test
	public void contentDispositionKeepsUnicodeNames() {
		assertEquals("attachment; filename=\"__ a.apk\"; filename*=UTF-8''%E5%BE%AE%E4%BF%A1%20a.apk",
				HttpText.contentDisposition("微信 a.apk"));
	}
}
