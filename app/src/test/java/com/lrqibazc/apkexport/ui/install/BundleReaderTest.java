package com.lrqibazc.apkexport.ui.install;

import com.lrqibazc.apkexport.util.ApkBundle;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class BundleReaderTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	private static byte[] archive(String... names) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			for (String name : names) {
				zip.putNextEntry(new ZipEntry(name));
				if (!name.endsWith("/") && !name.equals("empty.apk")) zip.write(42);
				zip.closeEntry();
			}
		}
		return bytes.toByteArray();
	}

	@Test public void previewsAndCopiesTheActualExportWithoutMixingSplitContents() throws IOException {
		File base = folder.newFile("base.apk");
		File split = folder.newFile("split_中文.apk");
		byte[] data = new byte[2 * 65536 + 17];
		new Random(7).nextBytes(data);
		Files.write(base.toPath(), data);
		Files.write(split.toPath(), new byte[]{7, 8});
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ApkBundle.write(base.getPath(), new String[]{split.getPath()}, bytes);
		byte[] bundle = bytes.toByteArray();
		Map<String, String> preview = BundleReader.preview(new ByteArrayInputStream(bundle));
		assertEquals(new HashSet<>(Arrays.asList(base.getName(), split.getName())), preview.keySet());
		Map<String, byte[]> copies = new HashMap<>();
		BundleReader.copy(new ByteArrayInputStream(bundle), preview, (name, entry) -> {
			ByteArrayOutputStream copy = new ByteArrayOutputStream();
			byte[] chunk = new byte[997];
			int n;
			while ((n = entry.read(chunk)) != -1) copy.write(chunk, 0, n);
			assertNull(copies.put(name, copy.toByteArray()));
		});
		assertArrayEquals(data, copies.get(base.getName()));
		assertArrayEquals(new byte[]{7, 8}, copies.get(split.getName()));
		assertThrows(IOException.class, () -> BundleReader.preview(
				new ByteArrayInputStream(bundle, 0, bundle.length / 2)));
	}

	@Test public void partialDeflateAndStalledProvidersFailAndClose() throws IOException {
		byte[] bytes = archive("base.apk");
		for (int end : new int[]{0, 30, 40, 48}) {
			boolean[] closed = {false};
			ByteArrayInputStream source = new ByteArrayInputStream(bytes, 0, end) {
				@Override public void close() { closed[0] = true; }
			};
			assertThrows(IOException.class, () -> BundleReader.preview(source));
			assertTrue(closed[0]);
		}
		assertThrows(IOException.class, () -> BundleReader.preview(new ByteArrayInputStream(bytes) {
			@Override public int read(byte[] buffer, int offset, int length) { return 0; }
		}));
		assertEquals(1, BundleReader.preview(new ByteArrayInputStream(bytes)).size());
	}

	@Test public void directoriesAndMetadataAreSkippedAndSessionNamesAreFlat() throws IOException {
		byte[] bytes = archive("META-INF/", "data.apk/", "info.json", "base.apk.txt", "dir/Base.APK", "a\\b.apk");
		assertEquals(new HashSet<>(Arrays.asList("Base.APK", "b.apk")),
				BundleReader.preview(new ByteArrayInputStream(bytes)).keySet());
	}

	@Test public void oneInvalidEntryRejectsTheEntirePreview() throws IOException {
		for (byte[] bytes : new byte[][]{
				archive("base.apk", "empty.apk"), archive("base.apk", "other/base.apk"),
				archive("a:b.apk", "ab.apk"), archive("info.json"), archive(), new byte[]{1, 2, 3}}) {
			assertThrows(IOException.class, () -> BundleReader.preview(new ByteArrayInputStream(bytes)).keySet());
		}
		assertThrows(IOException.class, () -> BundleReader.preview(null));
	}

	@Test public void sameCountWithDifferentSplitsCannotBeCommitted() throws IOException {
		Map<String, String> names = BundleReader.preview(new ByteArrayInputStream(archive("base.apk", "zh.apk")));
		for (byte[] bytes : new byte[][]{archive("base.apk"), archive("base.apk", "en.apk")}) {
			assertThrows(IOException.class, () ->
					BundleReader.copy(new ByteArrayInputStream(bytes), names, (name, entry) -> entry.read()));
		}
	}

	@Test public void writeErrorClosesTheProviderAndStopsBeforeTheNextSplit() throws IOException {
		byte[] bytes = archive("base.apk", "split.apk");
		boolean[] closed = {false};
		ByteArrayInputStream source = new ByteArrayInputStream(bytes) {
			@Override public void close() {
				closed[0] = true;
			}
		};
		Map<String, String> names = BundleReader.preview(new ByteArrayInputStream(bytes));
		IOException full = new IOException("out of space");
		assertSame(full, assertThrows(IOException.class, () -> BundleReader.copy(source, names, (name, entry) -> {
			assertEquals("base.apk", name);
			assertEquals(42, entry.read());
			throw full;
		})));
		assertTrue(closed[0]);
	}

	@Test public void bytesMustMatchEvenWhenTheNameAndLengthStayTheSame() throws IOException {
		Map<String, String> original = BundleReader.preview(new ByteArrayInputStream(archive("base.apk")));
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			zip.putNextEntry(new ZipEntry("base.apk"));
			zip.write(43);
		}
		assertThrows(IOException.class, () -> BundleReader.copy(new ByteArrayInputStream(bytes.toByteArray()),
				original, (name, in) -> { while (in.read() != -1) {} }));
	}

	@Test public void limitsIncludeMetadataAndActualInflatedBytes() throws IOException {
		byte[] data = archive("info", "base.apk", "unused");
		assertThrows(IOException.class, () -> BundleReader.read(new ByteArrayInputStream(data), null, null, 2, 3));
		assertThrows(IOException.class, () -> BundleReader.read(new ByteArrayInputStream(data), null, null, 3, 2));
		assertEquals(1, BundleReader.read(new ByteArrayInputStream(data), null, null, 3, 3).size());
		assertThrows(IOException.class, () -> BundleReader.preview(
				new ByteArrayInputStream(archive("Base.apk", "base.apk"))));
	}
}
