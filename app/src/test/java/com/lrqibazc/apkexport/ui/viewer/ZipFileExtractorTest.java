package com.lrqibazc.apkexport.ui.viewer;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class ZipFileExtractorTest {
	@Rule public TemporaryFolder temp = new TemporaryFolder();

	@Test public void flatteningPathsCannotReplaceExistingFiles() throws IOException {
		File source = temp.newFile("source.apk");
		File dir = temp.newFolder();
		Files.write(new File(dir, "a.xml").toPath(), new byte[]{1});
		try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(source))) {
			out.putNextEntry(new ZipEntry("res/layout/a.xml"));
			out.write(2);
			out.putNextEntry(new ZipEntry("res/xml/a.xml"));
			out.write(3);
		}
		try (ZipFile zip = new ZipFile(source)) {
			ZipFileExtractor.extract(zip, "res/layout/a.xml", dir);
			ZipFileExtractor.extract(zip, "res/xml/a.xml", dir);
			assertThrows(IOException.class, () -> ZipFileExtractor.extract(zip, "missing", dir));
		}
		assertArrayEquals(new byte[]{1}, Files.readAllBytes(new File(dir, "a.xml").toPath()));
		assertArrayEquals(new byte[]{2}, Files.readAllBytes(new File(dir, "a-1.xml").toPath()));
		assertArrayEquals(new byte[]{3}, Files.readAllBytes(new File(dir, "a-2.xml").toPath()));
	}

	@Test(timeout = 2000) public void failedReadStopsAndRemovesPartialFile() throws IOException {
		File folder = temp.newFolder();
		InputStream failing = new InputStream() {
			private int calls;

			@Override public int read() throws IOException {
				if (++calls == 1) return 1;
				throw new IOException("broken input");
			}
		};
		assertThrows(IOException.class, () -> ZipFileExtractor.save(failing, folder, "sample"));
		assertEquals(0, folder.list().length);
	}
}
