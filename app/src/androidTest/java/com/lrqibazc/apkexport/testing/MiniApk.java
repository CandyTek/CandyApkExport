package com.lrqibazc.apkexport.testing;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Small offline archive fixtures for the APK contents and bundle preview screens. */
public final class MiniApk {
	private MiniApk() {}

	public static File create(File file, String... names) throws IOException {
		try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(file))) {
			for (int i = 0; i < names.length; i++) {
				zip.putNextEntry(new ZipEntry(names[i]));
				if (!names[i].endsWith("/")) zip.write(i);
				zip.closeEntry();
			}
		}
		return file;
	}
}
