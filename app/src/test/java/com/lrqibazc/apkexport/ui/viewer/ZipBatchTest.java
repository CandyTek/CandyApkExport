package com.lrqibazc.apkexport.ui.viewer;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class ZipBatchTest {
	@Rule public TemporaryFolder dir = new TemporaryFolder();

	@Test public void countsFailuresWithoutLosingLaterFiles() throws Exception {
		File archive = dir.newFile("sample.zip");
		try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(archive))) {
			zip.putNextEntry(new ZipEntry("present.txt"));
			zip.write(42);
		}
		List<Integer> done = new ArrayList<>();
		List<String> names = Arrays.asList("missing", "present.txt");
		File out = dir.newFolder();
		assertEquals(Arrays.asList("missing"), ZipFileExtractor.export(archive.getPath(), out, names, done::add));
		assertEquals(Arrays.asList(1, 2), done);
		assertEquals(1, new File(out, "present.txt").length());
		assertEquals(names, ZipFileExtractor.export("missing.zip", out, names, n -> fail()));
	}
}
