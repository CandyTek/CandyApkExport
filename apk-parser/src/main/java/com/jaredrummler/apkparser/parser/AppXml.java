package com.jaredrummler.apkparser.parser;

import android.content.res.AssetManager;
import android.content.res.XmlResourceParser;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/**
 * Opens binary XML files belonging to a specific app.
 *
 * <p>An app's AssetManager can hold other APKs too. Once WebView has loaded, for example, its APK is added to this
 * app's assets, and a plain {@code openXmlResourceParser("AndroidManifest.xml")} returns WebView's manifest.
 */
public final class AppXml {
	private static final int MAX_COOKIE = 64;

	private AppXml() {
	}

	/** Opens a file from the app's own base APK, or from any loaded APK if the base APK can't be identified. */
	public static XmlResourceParser open(AssetManager assets, String packageName, String file) throws IOException {
		int cookie = findBaseApkCookie(assets, packageName);
		if (cookie != 0) {
			try {
				return assets.openXmlResourceParser(cookie, file);
			} catch (IOException e) {
				// The file may be in a split APK, which the general lookup below can still find.
			}
		}
		return assets.openXmlResourceParser(file);
	}

	private static int findBaseApkCookie(AssetManager assets, String packageName) {
		for (int cookie = 1; cookie < MAX_COOKIE; cookie++) {
			try (XmlResourceParser manifest = assets.openXmlResourceParser(cookie, "AndroidManifest.xml")) {
				if (isBaseManifestOf(manifest, packageName)) {
					return cookie;
				}
			} catch (IOException | XmlPullParserException e) {
				// This cookie isn't in use or has no readable manifest, so try the next one.
			}
		}
		return 0;
	}

	private static boolean isBaseManifestOf(XmlResourceParser manifest, String packageName)
			throws IOException, XmlPullParserException {
		int event = manifest.getEventType();
		while (event != XmlPullParser.START_TAG && event != XmlPullParser.END_DOCUMENT) {
			event = manifest.next();
		}
		return event == XmlPullParser.START_TAG
				&& packageName.equals(manifest.getAttributeValue(null, "package"))
				&& manifest.getAttributeValue(null, "split") == null;
	}
}
