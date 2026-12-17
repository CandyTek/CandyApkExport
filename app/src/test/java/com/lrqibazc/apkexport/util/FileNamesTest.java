package com.lrqibazc.apkexport.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FileNamesTest {
	@Test
	public void keepsOrdinaryNames() {
		assertEquals("app-1.2.apk", FileNames.toSafeFileName("app-1.2.apk"));
		assertEquals("微信 (com.tencent.mm).apk", FileNames.toSafeFileName("微信 (com.tencent.mm).apk"));
		assertEquals(".hidden", FileNames.toSafeFileName(".hidden"));
	}

	@Test
	public void removesPathsFromRemoteNames() {
		assertEquals("evil.apk", FileNames.toSafeFileName("../../evil.apk"));
		assertEquals("evil.apk", FileNames.toSafeFileName("/data/data/x/evil.apk"));
		assertEquals("evil.apk", FileNames.toSafeFileName("..\\..\\evil.apk"));
	}

	@Test
	public void removesCharactersFilesystemsReject() {
		assertEquals("abc.apk", FileNames.toSafeFileName("a?b*c.apk"));
		assertEquals("ab.apk", FileNames.toSafeFileName("a\u0007b.apk"));
	}

	@Test
	public void replacesNamesThatMeanNothing() {
		assertEquals("unnamed", FileNames.toSafeFileName(null));
		assertEquals("unnamed", FileNames.toSafeFileName(""));
		assertEquals("unnamed", FileNames.toSafeFileName(".."));
		assertEquals("unnamed", FileNames.toSafeFileName("a/.."));
		assertEquals("unnamed", FileNames.toSafeFileName("a/"));
	}
}
