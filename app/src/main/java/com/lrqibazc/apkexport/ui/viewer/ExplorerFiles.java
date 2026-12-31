package com.lrqibazc.apkexport.ui.viewer;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.MimeTypeMap;
import android.widget.Toast;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.ui.install.BundleInstallActivity;
import com.lrqibazc.apkexport.util.ApkBundle;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BackgroundWork;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileMgr;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.Future;

/** Keep the existing private, read-only FileProvider boundary for external viewers. */
final class ExplorerFiles {
	static final int INSTALL_PERMISSION = 201;
	private final FileExplorerActivity screen;
	private File pending;
	private Future<?> preparing;

	ExplorerFiles(FileExplorerActivity screen) {
		this.screen = screen;
	}

	void open(File file, boolean share) {
		if (preparing != null && !preparing.isDone()) return;
		String name = file.getName();
		String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
		boolean bundle = name.toLowerCase(Locale.ROOT).endsWith(ApkBundle.EXTENSION);
		if (!share && ZipViewerActivity.getFileType(name.toUpperCase(Locale.ROOT)) == ZipViewerActivity.File_TYPE_IMAGE) {
			screen.startActivity(new Intent(screen, ImageViewerActivity.class)
					.putExtra("app", name).putExtra("path", file.getPath()).putExtra("zip", false)
					.putExtra("mainTheme", SettingUtil.mainTheme));
			return;
		}
		if (!share && "apk".equals(ext) && Build.VERSION.SDK_INT >= 26
				&& !screen.getPackageManager().canRequestPackageInstalls()) {
			try {
				pending = file;
				screen.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
						Uri.parse("package:" + screen.getPackageName())), INSTALL_PERMISSION);
			} catch (SecurityException | ActivityNotFoundException unavailable) {
				pending = null;
				Toast.makeText(screen, R.string.explorer_access, Toast.LENGTH_LONG).show();
			}
			return;
		}
		Context app = screen.getApplicationContext();
		File root = screen.storageRoot();
		screen.preparing(true);
		preparing = BackgroundWork.submit(screen, () -> {
			try {
				File source = FileMgr.resolveWithin(root, file);
				if (source != null && source.isFile()) return ExportUtil.cacheForInstaller(app, source);
			} catch (IOException | SecurityException unavailable) {
				// Fail closed if a path was replaced while its directory was on screen.
			}
			return null;
		}, (host, cached) -> {
			host.preparing(false);
			if (cached == null) {
				Toast.makeText(host, R.string.share_prepare_failed, Toast.LENGTH_LONG).show();
				return;
			}
			String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
			if ("apk".equals(ext)) mime = "application/vnd.android.package-archive";
			if (mime == null || bundle) mime = ApkBundle.MIME_TYPE;
			try {
				if (share) {
					host.startActivity(AppUtil.getFileShareIntent(host, name, cached, mime, "", 0));
				} else {
					Uri uri = AppUtil.shareUri(host, cached);
					Intent intent = bundle ? new Intent(host, BundleInstallActivity.class).setData(uri)
							: new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime);
					host.startActivity(intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
				}
			} catch (SecurityException | ActivityNotFoundException | IllegalArgumentException unavailable) {
				Toast.makeText(host, R.string.explorer_no_viewer, Toast.LENGTH_LONG).show();
			}
		});
	}

	void permissionResult() {
		File file = pending;
		pending = null;
		if (file == null) return;
		if (Build.VERSION.SDK_INT < 26 || screen.getPackageManager().canRequestPackageInstalls()) open(file, false);
		else Toast.makeText(screen, R.string.explorer_access, Toast.LENGTH_LONG).show();
	}

	void close() {
		if (preparing != null) preparing.cancel(true);
	}
}
