package com.lrqibazc.apkexport.util;

import com.lrqibazc.apkexport.model.AppInfo;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipFile;

import static org.junit.Assert.*;

public class ExportUtilTest {
	@Rule public TemporaryFolder temp = new TemporaryFolder();

	private AppInfo app(String id, int value, boolean split) throws IOException {
		File root = temp.newFolder(id);
		File base = new File(root, "base.apk");
		Files.write(base.toPath(), new byte[]{(byte) value});
		AppInfo info = new AppInfo();
		info.setLabel("Sample");
		info.setPkgName("org.example." + id);
		info.setSourceDir(base.getPath());
		if (split) {
			File feature = new File(root, "config.en.apk");
			Files.write(feature.toPath(), new byte[]{(byte) (value + 1)});
			info.setSplitSourceDirs(new String[]{feature.getPath()});
		}
		return info;
	}

	private void checkBundle(File file, int value) throws IOException {
		try (ZipFile zip = new ZipFile(file);
				InputStream base = zip.getInputStream(zip.getEntry("base.apk"));
				InputStream feature = zip.getInputStream(zip.getEntry("config.en.apk"))) {
			assertEquals(2, zip.size());
			assertEquals(value, base.read());
			assertEquals(value + 1, feature.read());
		}
	}

	@Test public void oneTimestampSuppliesAllTokensAcrossNewYear() throws Exception {
		AppInfo item = app("time", 1, false);
		item.setVersionName("");
		java.util.Calendar clock = new java.util.GregorianCalendar(2025, 11, 31, 23, 59, 59);
		String rule = "?Y?M?D-?H?I?S-?V";
		assertEquals("20251231-235959-Unknown", ExportUtil.formatName(item, 1, rule, clock));
		clock.add(java.util.Calendar.SECOND, 1);
		item.setVersionName("v/1:*");
		assertEquals("20260101-000000-v1", ExportUtil.formatName(item, 1, rule, clock));
	}

	@Test public void sameNamesAndMixedPackagesStayDistinct() throws Exception {
		File cache = temp.newFolder("cache");
		List<AppInfo> apps = Arrays.asList(app("a", 1, true), app("b", 3, true), app("c", 5, false));
		List<File> files = ExportUtil.prepareForSharing(apps, cache, "?N");
		assertEquals(3, files.size());
		assertEquals("Sample.apks", files.get(0).getName());
		assertEquals("Sample(1).apks", files.get(1).getName());
		assertEquals("Sample.apk", files.get(2).getName());
		checkBundle(files.get(0), 1);
		checkBundle(files.get(1), 3);
		assertArrayEquals(new byte[]{5}, Files.readAllBytes(files.get(2).toPath()));

		List<File> numbered = ExportUtil.prepareForSharing(apps, cache, "?A-?N");
		assertEquals("1-Sample.apks", numbered.get(0).getName());
		assertEquals("2-Sample.apks", numbered.get(1).getName());
		assertEquals("3-Sample.apk", numbered.get(2).getName());
		assertNotEquals(files.get(0).getParentFile(), numbered.get(0).getParentFile());
	}

	@Test public void failedBatchDoesNotAffectAnotherShare() throws Exception {
		File cache = temp.newFolder("cache");
		AppInfo valid = app("valid", 1, true);
		AppInfo missing = app("missing", 2, false);
		missing.setSourceDir(null);
		File first = ExportUtil.prepareForSharing(Arrays.asList(valid), cache, "?N").get(0);
		assertTrue(ExportUtil.prepareForSharing(Arrays.asList(valid, missing), cache, "?N").isEmpty());
		assertEquals(1, cache.list().length);
		checkBundle(first, 1);
	}

	@Test public void mixedNameTokensKeepSequenceVersionFallbackAndSafeLabel() throws Exception {
		AppInfo item = app("fixture", 7, false);
		item.setLabel("读/书:*?<>|");
		item.setVersionCode(42);
		item.setVersionName(null);
		assertEquals("12-读书-org.example.fixture-42-Unknown-12",
				ExportUtil.getRealFileName(item, 12, "?A-?N-?P-?C-?V-?A"));
	}

	@Test public void pruningRemovesOnlyExpiredBatchesAndDoesNotFollowSourcePaths() throws Exception {
		File cache = temp.newFolder("cache");
		AppInfo item = app("share", 9, true);
		List<AppInfo> apps = Arrays.asList(item);
		File stale = ExportUtil.prepareForSharing(apps, cache, "?N").get(0);
		File recent = ExportUtil.prepareForSharing(apps, cache, "?N").get(0);
		File other = new File(cache, "other");
		assertTrue(other.createNewFile());
		long old = System.currentTimeMillis() - java.util.concurrent.TimeUnit.DAYS.toMillis(2);
		assertTrue(other.setLastModified(old));
		assertTrue(stale.getParentFile().setLastModified(old));
		ExportUtil.pruneShareCache(cache);
		assertFalse(stale.getParentFile().exists());
		assertTrue(other.isFile());
		assertTrue(new File(item.getSourceDir()).isFile());
		checkBundle(recent, 9);
	}
}
