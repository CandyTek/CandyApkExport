package com.lrqibazc.apkexport.ui.install;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;

import java.io.File;
import java.io.IOException;

/** The public viewer forwards only a bundle URI. Installer callbacks go to the private activity. */
public class OpenBundleActivity extends Activity {
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		Intent request = getIntent();
		Uri uri = request.getData();
		try {
			if (!Intent.ACTION_VIEW.equals(request.getAction()) || uri == null) {
				return;
			}
			Intent open = new Intent(this, BundleInstallActivity.class);
			if (com.lrqibazc.apkexport.util.ExternalInput.readable(this, request, uri)) {
				open.setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} else if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
				File file = new File(uri.getPath()).getCanonicalFile();
				String storage = Environment.getExternalStorageDirectory().getCanonicalPath();
				if (!file.getPath().startsWith(storage + File.separator) || !file.getName().endsWith(".apks")) {
					return;
				}
				open.putExtra(BundleInstallActivity.EXTRA_LOCAL_FILE, file.getPath());
			} else {
				return;
			}
			startActivity(open);
		} catch (IOException | RuntimeException ignored) {
			// The referring app may have withdrawn access.
		} finally {
			finish();
		}
	}
}
