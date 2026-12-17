package com.lrqibazc.apkexport.ui.viewer;

import com.lrqibazc.apkexport.ui.viewer.ZipViewerActivity.FileInfo;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class ZipContentsTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	private File apk(String... paths) throws IOException {
		File file = folder.newFile();
		try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(file))) {
			for (String path : paths) {
				zip.putNextEntry(new ZipEntry(path));
				if (!path.endsWith("/")) zip.write(7);
				zip.closeEntry();
			}
		}
		return file;
	}

	@Test public void onlyFilesAreSelectableAndMatchingBaseNamesKeepTheirOwnPaths() throws IOException {
		File apk = apk("res/", "res/drawable/", "res/drawable/icon.PNG", "assets/icon.PNG", "AndroidManifest.xml");
		List<FileInfo> files = ZipViewerActivity.readFiles(apk.getPath());
		assertEquals(3, files.size());
		assertEquals("icon.PNG", files.get(0).getFileName());
		assertEquals("png", files.get(0).getFileExt());
		assertEquals("res/drawable/icon.PNG", files.get(0).getFilePath1());
		assertEquals("assets/icon.PNG", files.get(1).getFilePath1());
		assertEquals(ZipViewerActivity.File_TYPE_IMAGE, files.get(1).getFileType());
		assertEquals(ZipViewerActivity.File_TYPE_XML, files.get(2).getFileType());
		assertEquals(1L, files.get(2).getFileSize1().longValue());
	}

	@Test public void extensionIsTakenFromTheFinalNameOnly() throws IOException {
		File apk = apk("assets/v1.2/README", "assets/data.", "assets/中文.测试.JsOn", "classes2.dex");
		List<FileInfo> files = ZipViewerActivity.readFiles(apk.getPath());
		assertEquals("unk", files.get(0).getFileExt());
		assertEquals("unk", files.get(1).getFileExt());
		assertEquals("json", files.get(2).getFileExt());
		assertEquals(ZipViewerActivity.File_TYPE_DEX, files.get(3).getFileType());
	}

	@Test public void emptyAndUnreadableArchivesHaveDifferentResults() throws IOException {
		File file = apk();
		assertTrue(ZipViewerActivity.readFiles(file.getPath()).isEmpty());
		Files.write(file.toPath(), new byte[]{1, 2, 3});
		assertThrows(IOException.class, () -> ZipViewerActivity.readFiles(file.getPath()));
	}

	@Test public void sortingUsesTheRequestedFieldAndPreservesTiesAndLongSizes() {
		FileInfo large = new FileInfo("b", "unk", "x/b", 0, 1L << 33);
		FileInfo small = new FileInfo("a", "unk", "y/a", 0, 1);
		FileInfo other = new FileInfo("a", "unk", "z/a", 0, 2);
		List<FileInfo> files = new ArrayList<>(Arrays.asList(large, small, other));
		ZipViewerActivity.mainZipListInfoSort(files, 11);
		assertEquals(Arrays.asList(small, other, large), files);
		ZipViewerActivity.mainZipListInfoSort(files, 12);
		assertEquals(Arrays.asList(large, small, other), files);
		ZipViewerActivity.mainZipListInfoSort(files, 21);
		assertEquals(Arrays.asList(large, small, other), files);
		ZipViewerActivity.mainZipListInfoSort(files, 22);
		assertEquals(Arrays.asList(other, small, large), files);
		ZipViewerActivity.mainZipListInfoSort(files, 51);
		assertEquals(Arrays.asList(large, other, small), files);
		ZipViewerActivity.mainZipListInfoSort(files, 52);
		assertEquals(Arrays.asList(small, other, large), files);
	}
}
