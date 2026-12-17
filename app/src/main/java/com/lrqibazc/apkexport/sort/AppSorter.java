package com.lrqibazc.apkexport.sort;

import com.lrqibazc.apkexport.model.AppInfo;

import java.text.Collator;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Sorts the app list. */
public final class AppSorter {
	private AppSorter() {
	}

	/**
	 * Sorts a list in place. These sort codes are saved in user preferences, so their values must not change.
	 *
	 * @param sortCode the first digit is the field (1 label, 2 package, 3 install date, 4 update date, 5 size);
	 *                 the second is the direction, as listed in {@link #comparatorFor(int)}
	 */
	public static void mainListInfoSort(List<AppInfo> apps, int sortCode) {
		Comparator<AppInfo> comparator = comparatorFor(sortCode);
		if (comparator != null) {
			Collections.sort(apps, comparator);
		}
	}

	private static Comparator<AppInfo> comparatorFor(int sortCode) {
		switch (sortCode) {
			case 11:
				return byLabel();
			case 12:
				return reversed(byLabel());
			case 21:
				return byPackageName();
			case 22:
				return reversed(byPackageName());
			case 31:
				return reversed(byInstallTime());
			case 32:
				return byInstallTime();
			case 41:
				return reversed(byUpdateTime());
			case 42:
				return byUpdateTime();
			case 51:
				return reversed(bySize());
			case 52:
				return bySize();
			default:
				return null;
		}
	}

	private static Comparator<AppInfo> byLabel() {
		Comparator<Object> collator = Collator.getInstance(Locale.CHINA);
		return (a, b) -> collator.compare(a.getLabel(), b.getLabel());
	}

	private static Comparator<AppInfo> byPackageName() {
		Comparator<Object> collator = Collator.getInstance(Locale.CHINA);
		return (a, b) -> collator.compare(a.getPkgName(), b.getPkgName());
	}

	private static Comparator<AppInfo> byInstallTime() {
		return (a, b) -> a.getInstallTime().compareTo(b.getInstallTime());
	}

	private static Comparator<AppInfo> byUpdateTime() {
		return (a, b) -> a.getUpdateTime().compareTo(b.getUpdateTime());
	}

	private static Comparator<AppInfo> bySize() {
		return (a, b) -> a.getSize().compareTo(b.getSize());
	}

	// Comparator.reversed() needs API 24, and minSdk is 21.
	private static Comparator<AppInfo> reversed(Comparator<AppInfo> comparator) {
		return (a, b) -> comparator.compare(b, a);
	}
}
