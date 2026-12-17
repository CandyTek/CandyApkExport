package com.lrqibazc.apkexport;

import android.app.Activity;
import android.app.Application;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.rc.updater.Updater;

import java.util.Collections;

/** A single universal edition, published as CandyApkExport.apk on GitHub Releases. */
public final class AppUpdates {
	private static final String REPOSITORY = "CandyTek/CandyApkExport";
	public static final String HOMEPAGE = "https://github.com/" + REPOSITORY;
	private static final String EDITION = "lite";

	private AppUpdates() {}

	static void init(Application app) {
		Updater.init(app, REPOSITORY, "CandyApkExport", EDITION, BuildConfig.VERSION_NAME,
				AppUpdates::openPage, Collections.singletonMap(EDITION, R.string.update_edition));
	}

	private static void openPage(Context context, String url) {
		Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE);
		if (!(context instanceof Activity)) view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		try {
			context.startActivity(view);
		} catch (ActivityNotFoundException | SecurityException unavailable) {
			Toast.makeText(context, R.string.browser_missing, Toast.LENGTH_SHORT).show();
		}
	}
}
