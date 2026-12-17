package com.lrqibazc.apkexport.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
	public DatabaseHelper(Context context) {
		this(context, "appinfo.db");
	}

	DatabaseHelper(Context context, String name) {
		super(context, name, null, 3);
	}

	@Override
	public void onCreate(SQLiteDatabase db) {
		db.execSQL("CREATE TABLE IF NOT EXISTS appinfo(AppName varchar,PkgName varchar primary key,taga varchar)");
		db.execSQL("CREATE TABLE IF NOT EXISTS hideinfo(AppHide varchar,PkgHide varchar primary key,tagaa varchar)");
		db.execSQL("CREATE TABLE IF NOT EXISTS cachePNG(name varchar primary key,pic BLOB)");
	}

	@Override
	public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
		if (oldVersion < 3) {
			// Keep the user's hidden apps. Older databases may already contain the optional tag columns.
			onCreate(db);
			addTagIfMissing(db, "appinfo", "taga");
			addTagIfMissing(db, "hideinfo", "tagaa");
		}
	}

	private static void addTagIfMissing(SQLiteDatabase db, String table, String tag) {
		try (Cursor columns = db.rawQuery("SELECT * FROM " + table + " LIMIT 0", null)) {
			if (columns.getColumnIndex(tag) >= 0) return;
		}
		db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + tag + " varchar");
	}
}
