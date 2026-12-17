package com.lrqibazc.apkexport.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ApkBundleTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	private String apk(String name, String content) throws IOException {
		File file = folder.newFile(name);
		Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
		return file.getPath();
	}

	private static Map<String, String> read(File bundle) throws IOException {
		Map<String, String> entries = new HashMap<>();
		try (ZipInputStream zip = new ZipInputStream(new FileInputStream(bundle))) {
			ZipEntry entry;
			byte[] buffer = new byte[4096];
			while ((entry = zip.getNextEntry()) != null) {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				int read;
				while ((read = zip.read(buffer)) != -1) {
					out.write(buffer, 0, read);
				}
				entries.put(entry.getName(), new String(out.toByteArray(), StandardCharsets.UTF_8));
			}
		}
		return entries;
	}

	@Test
	public void bundleHoldsBaseAndEverySplitAtTheTopLevel() throws IOException {
		String base = apk("base.apk", "base-content");
		String[] splits = {apk("split_config.xhdpi.apk", "density"), apk("split_config.arm64_v8a.apk", "abi")};
		File dest = new File(folder.getRoot(), "out.apks");

		assertTrue(ApkBundle.writeToFile(base, splits, dest));

		Map<String, String> entries = read(dest);
		assertEquals(3, entries.size());
		assertEquals("base-content", entries.get("base.apk"));
		assertEquals("density", entries.get("split_config.xhdpi.apk"));
		assertEquals("abi", entries.get("split_config.arm64_v8a.apk"));
	}

	@Test
	public void noSplitsMeansJustTheBase() throws IOException {
		File dest = new File(folder.getRoot(), "out.apks");
		assertTrue(ApkBundle.writeToFile(apk("base.apk", "x"), null, dest));
		assertArrayEquals(new Object[]{"base.apk"}, read(dest).keySet().toArray());
	}

	@Test
	public void duplicateEntryNamesDoNotReplaceAnExistingBundle() throws IOException {
		File dest = new File(folder.getRoot(), "out.apks");
		String base = apk("base.apk", "original");
		assertTrue(ApkBundle.writeToFile(base, null, dest));
		File duplicate = new File(folder.newFolder("split"), "base.apk");
		Files.write(duplicate.toPath(), new byte[]{1});
		assertFalse(ApkBundle.writeToFile(base, new String[]{duplicate.getPath()}, dest));
		assertEquals("original", read(dest).get("base.apk"));
		assertFalse(new File(dest.getPath() + ".tmp").exists());
	}

	@Test
	public void streamWriterLeavesTheHttpResponseOpenAndPropagatesDisconnects() throws IOException {
		String base = apk("base.apk", "fixture");
		try (java.io.FileOutputStream response = new java.io.FileOutputStream(folder.newFile())) {
			ApkBundle.write(base, null, response);
			response.write(42);
		}
		java.io.OutputStream disconnected = new java.io.OutputStream() {
			@Override public void write(int b) throws IOException {
				throw new IOException("client closed");
			}
		};
		org.junit.Assert.assertThrows(IOException.class, () -> ApkBundle.write(base, null, disconnected));
	}

	@Test
	public void failedWriteLeavesNothingBehind() throws IOException {
		File dest = new File(folder.getRoot(), "out.apks");
		String base = apk("base.apk", "x");

		assertFalse(ApkBundle.writeToFile(base, new String[]{new File(folder.getRoot(), "gone.apk").getPath()}, dest));

		assertFalse(dest.exists());
		assertFalse(new File(dest.getPath() + ".tmp").exists());
	}
}
