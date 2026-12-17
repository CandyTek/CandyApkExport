package com.lrqibazc.apkexport.util;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

public class MediaFilesTest {
	@Rule public final TemporaryFolder temporary = new TemporaryFolder();

	@Test public void scansNestedFilesOnceInBatchesAndKeepsSiblingsOut() throws Exception {
		File selected = temporary.newFolder("selected");
		File nested = temporary.newFolder("selected", "nested");
		temporary.newFile("outside");
		Set<String> paths = new HashSet<>();
		for (int i = 0; i < 130; i++) {
			File item = new File(i % 2 == 0 ? selected : nested, "测试 " + i);
			assertTrue(item.createNewFile());
			paths.add(item.getCanonicalPath());
		}
		List<String> actual = new ArrayList<>();
		List<Integer> sizes = new ArrayList<>();
		int count = MediaFiles.submit(selected, batch -> {
			sizes.add(batch.length);
			actual.addAll(Arrays.asList(batch));
		});
		assertEquals(130, count);
		assertEquals(count, actual.size());
		assertEquals(paths, new HashSet<>(actual));
		assertEquals(Arrays.asList(128, 2), sizes);
	}

	@Test public void emptyDirectoryAndMissingFolderDoNotStartScans() throws Exception {
		File empty = temporary.newFolder("empty");
		assertEquals(0, MediaFiles.submit(empty, paths -> fail()));
		try {
			MediaFiles.submit(new File(empty, "missing"), paths -> fail());
			fail("Missing directory must report a failure");
		} catch (IOException expected) {
			assertTrue(empty.isDirectory());
		}
	}
}
