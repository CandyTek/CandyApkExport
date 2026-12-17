package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.model.AppInfo;
import java.util.ArrayList;
import java.util.List;

final class BatchExport {
	interface Operation {
		boolean save(AppInfo item, int number);
	}

	interface Progress {
		void update(int percent, int remaining);
	}

	final List<String> failed = new ArrayList<>();
	int succeeded;
	long bytes;

	void run(List<AppInfo> apps, boolean bySize, Operation operation, Progress progress) {
		if (bySize) for (AppInfo app : apps) bytes += app.getSize();
		long completed = 0;
		int count = 0;
		for (AppInfo app : apps) {
			if (Thread.currentThread().isInterrupted()) return;
			if (operation.save(app, ++count)) succeeded++;
			else failed.add(app.getPkgName());
			if (bySize) completed += app.getSize();
			int percent = bytes > 0 ? (int) (completed * 100.0 / bytes) : count * 100 / apps.size();
			progress.update(percent, apps.size() - count);
		}
	}
}
