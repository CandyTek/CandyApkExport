package com.lrqibazc.apkexport.ui.viewer;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.jaredrummler.apkparser.ApkParser;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileUtil;

import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.zip.ZipFile;

import static org.junit.Assert.*;

public class ExportRoundTripTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();

	@Test public void exportedApkIsByteIdenticalAndStillParses() throws Exception {
		File folder = new File(app.getCacheDir(), UUID.randomUUID().toString());
		assertTrue(folder.mkdir());
		try {
			AppInfo item = new AppInfo();
			item.setSourceDir(app.getApplicationInfo().sourceDir);
			assertTrue(ExportUtil.exportApp(app, item, folder.getPath(), "sample"));
			File apk = new File(folder, "sample.apk");
			assertArrayEquals(hash(new FileInputStream(item.getSourceDir())), hash(new FileInputStream(apk)));
			try (ApkParser parser = ApkParser.create(apk)) {
				assertEquals(app.getPackageName(), parser.getApkMeta().packageName);
				assertTrue(parser.getManifestXml().contains("com.lrqibazc.apkexport.activities.MainActivity"));
			}
		} finally {
			FileUtil.deleteFolder(folder);
		}
	}

	@Test public void splitExportKeepsEveryByteAcrossBufferBoundariesAndNameCollisions() throws Exception {
		File folder = new File(app.getCacheDir(), UUID.randomUUID().toString());
		assertTrue(folder.mkdir());
		try {
			File split = new File(folder, "config.zh.apk");
			byte[] data = new byte[64 * 1024 + 1];
			new java.util.Random(23).nextBytes(data);
			try (FileOutputStream out = new FileOutputStream(split)) {
				out.write(data);
			}
			AppInfo item = new AppInfo();
			File base = new File(app.getApplicationInfo().sourceDir);
			item.setSourceDir(base.getPath());
			item.setSplitSourceDirs(new String[]{split.getPath()});
			File existing = new File(folder, "sample.apks");
			assertTrue(existing.createNewFile());
			assertTrue(ExportUtil.exportApp(app, item, folder.getPath(), "sample"));
			assertEquals(0, existing.length());
			try (ZipFile zip = new ZipFile(new File(folder, "sample(1).apks"))) {
				assertEquals(2, zip.size());
				for (File file : new File[]{base, split}) {
					assertArrayEquals(hash(new FileInputStream(file)), hash(zip.getInputStream(zip.getEntry(file.getName()))));
				}
			}
		} finally {
			FileUtil.deleteFolder(folder);
		}
	}

	private static byte[] hash(InputStream stream) throws Exception {
		try (InputStream input = stream) {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buffer = new byte[8192];
			int n;
			while ((n = input.read(buffer)) != -1) digest.update(buffer, 0, n);
			return digest.digest();
		}
	}
}
