package com.lrqibazc.apkexport.util;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class FileMgr {
	public static List<File> getSubFiles(File file) {
		File[] entries = file == null ? null : file.listFiles();
		if (entries != null) {
			List<File> result = Arrays.asList(entries);
			Collections.sort(result,new CustomFileComparator());
			return result;
		}
		return new ArrayList<>();
	}

	public static class CustomFileComparator implements Comparator<File> {
		@Override
		public int compare(File o1,File o2) {
			if (o1.isDirectory()) {
				if (o2.isFile()) {
					return -1;
				}
				return o1.getName().compareTo(o2.getName());
			}
			if (o2.isDirectory()) {
				return 1;
			}
			return o1.getName().compareTo(o2.getName());
		}
	}
}
