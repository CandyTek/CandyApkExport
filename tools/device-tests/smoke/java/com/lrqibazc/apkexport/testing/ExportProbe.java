package com.lrqibazc.apkexport.testing;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import com.lrqibazc.apkexport.util.FileUtil;

import java.io.File;
import java.io.IOException;

/** Shell-only observation of one fixed fixture, included only in isolated smoke builds. */
public final class ExportProbe extends ContentProvider {
	@Override public boolean onCreate() { return true; }

	@Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
		if (!"/export".equals(uri.getPath())) throw new IllegalArgumentException("Unknown fixture");
		File root = getContext().getExternalFilesDir(null);
		if (root == null) throw new IllegalStateException("External files directory unavailable");
		File folder = new File(root, "smoke");
		if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory()) {
			throw new IllegalStateException("Cannot create smoke directory");
		}
		File target = new File(folder, "smoke.apk");
		MatrixCursor result = new MatrixCursor(new String[]{"sha256"});
		try {
			result.addRow(new Object[]{target.exists() ? FileUtil.fileHashes(target)[2] : "absent"});
		} catch (IOException e) {
			throw new IllegalStateException("Cannot hash smoke export", e);
		}
		return result;
	}

	@Override public String getType(Uri uri) { return null; }
	@Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
	@Override public int update(Uri uri, ContentValues values, String where, String[] args) {
		throw new UnsupportedOperationException();
	}
	@Override public int delete(Uri uri, String where, String[] args) { throw new UnsupportedOperationException(); }
}
