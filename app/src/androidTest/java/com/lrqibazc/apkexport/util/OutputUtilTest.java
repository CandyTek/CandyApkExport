package com.lrqibazc.apkexport.util;

import android.content.Context;
import androidx.documentfile.provider.DocumentFile;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.File;
import java.io.IOException;
import static org.junit.Assert.*;

public class OutputUtilTest {
	@Test public void revokedMissingFolderFailedCreationAndMissingStreamAreRecoverable() throws Exception {
		Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
		File root = new File(app.getCacheDir(), "output-" + System.nanoTime());
		DocumentFile destination = DocumentFile.fromFile(root);
		try {
			try {
				OutputUtil.create(app, destination, "test.bin");
				fail("Missing tree should require a new grant");
			} catch (SecurityException expected) {
				assertFalse(root.exists());
			}
			assertTrue(root.createNewFile());
			try {
				OutputUtil.create(app, destination, "test.bin");
				fail("A regular file cannot be used as a folder");
			} catch (IOException expected) {
				assertTrue(root.isFile());
			}
			try {
				OutputUtil.requireStream(null);
				fail("A provider may return a null stream");
			} catch (IOException expected) {
				assertTrue(root.delete());
			}
			assertTrue(root.mkdir());
			assertTrue(OutputUtil.create(app, destination, "test.bin").delete());
		} finally {
			FileUtil.deleteFolder(root);
		}
	}
}
