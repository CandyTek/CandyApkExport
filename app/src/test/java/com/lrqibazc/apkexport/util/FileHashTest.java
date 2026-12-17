package com.lrqibazc.apkexport.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.assertArrayEquals;

public class FileHashTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	@Test public void preservesOrderingAndLeadingZeros() throws IOException {
		File file = folder.newFile();
		Files.write(file.toPath(), new byte[]{97, 98, 99});
		assertArrayEquals(new String[]{
				"900150983cd24fb0d6963f7d28e17f72",
				"a9993e364706816aba3e25717850c26c9cd0d89d",
				"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
		}, FileUtil.fileHashes(file));
	}

	@Test(expected = IOException.class) public void missingFile() throws IOException {
		FileUtil.fileHashes(new File(folder.getRoot(), "missing"));
	}
}
