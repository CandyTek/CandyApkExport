package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Process;

public final class ExternalInput {
	private ExternalInput() {}

	public static boolean readable(Context context, Intent intent, Uri uri) {
		if (uri == null || !"content".equals(uri.getScheme()) || uri.getAuthority() == null
				|| uri.getAuthority().isEmpty() || uri.getAuthority().contains("@")
				|| (context.getPackageName() + ".provider").equalsIgnoreCase(uri.getAuthority())) return false;
		int read = Intent.FLAG_GRANT_READ_URI_PERMISSION;
		return (intent.getFlags() & read) != 0
				&& context.checkUriPermission(uri, Process.myPid(), Process.myUid(), read)
				== PackageManager.PERMISSION_GRANTED;
	}
}
