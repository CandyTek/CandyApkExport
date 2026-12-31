package com.lrqibazc.apkexport.transfer;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.util.ApkBundle;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileNames;
import com.lrqibazc.apkexport.util.FileUtil;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Private entry for selected installed apps. External SEND intents cannot select a target or a path. */
public final class PreparedSendActivity extends FileSendActivity {
	public static Intent forApps(Context context, List<AppInfo> apps, String rule) {
		if (apps.isEmpty() || apps.size() > IpMessage.MAX_FILES) return null;
		ArrayList<String> packages = new ArrayList<>();
		ArrayList<String> names = new ArrayList<>();
		for (AppInfo app : apps) {
			packages.add(app.getPkgName());
			names.add(FileNames.toSafeFileName(ExportUtil.getRealFileName(app, packages.size(), rule)));
		}
		return new Intent(context, PreparedSendActivity.class)
				.putStringArrayListExtra("packages", packages).putStringArrayListExtra("names", names);
	}

	@Override List<FileItem> readInput(Intent intent) throws IOException {
		return prepare(getApplicationContext(), intent);
	}

	/** Read regular APKs in place. Only split packages require an intermediate archive. */
	static List<FileItem> prepare(Context context, Intent intent) throws IOException {
		List<String> packages = intent.getStringArrayListExtra("packages");
		List<String> names = intent.getStringArrayListExtra("names");
		if (packages == null || packages.isEmpty() || packages.size() > IpMessage.MAX_FILES
				|| names == null || packages.size() != names.size()) throw new IOException();
		File batch = new File(ExportUtil.shareCache(context), UUID.randomUUID().toString());
		List<FileItem> result = new ArrayList<>();
		Set<String> used = new HashSet<>();
		try {
			for (int i = 0; i < packages.size(); i++) {
				if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
				ApplicationInfo app = context.getPackageManager().getApplicationInfo(packages.get(i), 0);
				if (app.sourceDir == null) throw new IOException();
				File source = new File(app.sourceDir);
				if (!source.isFile() || !source.canRead()) throw new IOException();
				boolean split = app.splitSourceDirs != null && app.splitSourceDirs.length != 0;
				String base = FileNames.toSafeFileName(names.get(i));
				String ext = split ? ApkBundle.EXTENSION : ".apk";
				String candidate = base + ext;
				for (int n = 1; !used.add(candidate); n++) candidate = base + "(" + n + ")" + ext;
				String name = candidate;
				if (!IpMessage.validText(name)) throw new IOException();
				if (split) {
					if (!batch.isDirectory() && !batch.mkdirs()) throw new IOException();
					File archive = new File(batch, name);
					if (!ApkBundle.writeToFile(app.sourceDir, app.splitSourceDirs, archive)) throw new IOException();
					result.add(new FileItem(archive));
				} else {
					result.add(new FileItem(source) {
						@Override public String getName() { return name; }
					});
				}
			}
			return result;
		} catch (PackageManager.NameNotFoundException missing) {
			throw new IOException(missing);
		} finally {
			if (result.size() != packages.size() && batch.isDirectory()) FileUtil.deleteFolder(batch);
		}
	}
}
