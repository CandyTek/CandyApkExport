package com.lrqibazc.apkexport.util;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import static org.junit.Assert.*;

public class ReservationTest {
	@Rule public TemporaryFolder temp = new TemporaryFolder();

	@Test public void parallelWritersNeverReuseAnExistingName() throws Exception {
		String folder = temp.getRoot().getPath();
		File old = temp.newFile("sample.xml");
		Files.write(old.toPath(), new byte[]{42});
		ExecutorService pool = Executors.newFixedThreadPool(6);
		try {
			Set<Future<File>> tasks = new HashSet<>();
			for (int i = 0; i < 24; i++) tasks.add(pool.submit(() -> FileUtil.makeFilePath(folder, "sample", ".xml")));
			Set<File> paths = new HashSet<>();
			for (Future<File> task : tasks) {
				File file = task.get();
				assertTrue(paths.add(file));
				assertNotEquals(old, file);
				assertTrue(file.isFile());
			}
			assertThrows(IOException.class, () -> FileUtil.makeFilePath(old.getPath(), "sample", ".txt"));
			assertArrayEquals(new byte[]{42}, Files.readAllBytes(old.toPath()));
		} finally {
			pool.shutdownNow();
		}
	}
}
