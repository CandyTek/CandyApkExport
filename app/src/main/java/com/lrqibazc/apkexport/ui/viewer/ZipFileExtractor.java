package com.lrqibazc.apkexport.ui.viewer;

import com.lrqibazc.apkexport.util.FileNames;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Extracts the selected files from an APK to the backup folder. */
final class ZipFileExtractor {
	interface Progress {
		void update(int done);
	}

	static List<String> export(String apk, File folder, List<String> paths, Progress progress) {
		List<String> failed = new ArrayList<>();
		int done = 0;
		try (ZipFile zip = new ZipFile(apk)) {
			if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("Cannot create export folder");
			for (String path : paths) {
				if (Thread.currentThread().isInterrupted()) break;
				try {
					extract(zip, path, folder);
				} catch (IOException | SecurityException e) {
					failed.add(path);
				}
				progress.update(++done);
			}
		} catch (IOException | SecurityException e) {
			// All remaining entries are reported below.
		}
		failed.addAll(paths.subList(done, paths.size()));
		return failed;
	}

	static void extract(ZipFile zip, String path, File folder) throws IOException {
		ZipEntry entry = zip.getEntry(path);
		if (entry == null || entry.isDirectory()) {
			throw new IOException("Missing file " + path);
		}
		try (InputStream in = zip.getInputStream(entry)) {
			save(in, folder, FileNames.toSafeFileName(path));
		}
	}

	static void save(InputStream in, File folder, String name) throws IOException {
		int dot = name.lastIndexOf('.');
		String stem = dot > 0 ? name.substring(0, dot) : name;
		String extension = dot > 0 ? name.substring(dot) : "";
		File dest = new File(folder, name);
		for (int i = 1; !dest.createNewFile(); i++) {
			dest = new File(folder, stem + "-" + i + extension);
		}
		try (FileOutputStream out = new FileOutputStream(dest)) {
			byte[] buffer = new byte[64 * 1024];
			int read;
			while ((read = in.read(buffer)) != -1) {
				out.write(buffer, 0, read);
			}
		} catch (IOException | SecurityException e) {
			dest.delete();
			throw e;
		}
	}
}
