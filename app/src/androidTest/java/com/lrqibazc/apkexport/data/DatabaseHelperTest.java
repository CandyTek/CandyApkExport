package com.lrqibazc.apkexport.data;

import android.content.Context;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;

public class DatabaseHelperTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	private final String name = "migration-" + UUID.randomUUID() + ".db";

	@After public void cleanup() {
		app.deleteDatabase(name);
	}

	@Test public void freshDatabaseSupportsAllThreeTablesAfterReopening() {
		try (DatabaseHelper helper = new DatabaseHelper(app, name)) {
			SQLiteDatabase db = helper.getWritableDatabase();
			assertEquals(3, db.getVersion());
			db.execSQL("INSERT INTO appinfo VALUES('Reader','example.reader','visible')");
			db.execSQL("INSERT INTO hideinfo VALUES('Hidden','example.hidden','private')");
			db.execSQL("INSERT INTO cachePNG VALUES('example.reader',X'010203')");
		}
		checkReopened("visible", "private");
	}

	@Test public void upgradesVersionTwoWithoutLosingNamesOrHiddenApps() {
		upgrade(false);
	}

	@Test public void upgradesVersionTwoWithoutReplacingExistingTagsOrCache() {
		upgrade(true);
	}

	private void upgrade(boolean tagged) {
		try (SQLiteDatabase old = app.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)) {
			old.execSQL("CREATE TABLE appinfo(AppName varchar,PkgName varchar primary key"
					+ (tagged ? ",taga varchar" : "") + ")");
			old.execSQL("CREATE TABLE hideinfo(AppHide varchar,PkgHide varchar primary key"
					+ (tagged ? ",tagaa varchar" : "") + ")");
			old.execSQL("INSERT INTO appinfo(AppName,PkgName) VALUES('Reader','example.reader')");
			old.execSQL("INSERT INTO hideinfo(AppHide,PkgHide) VALUES('Hidden','example.hidden')");
			if (tagged) {
				old.execSQL("UPDATE appinfo SET taga='visible'");
				old.execSQL("UPDATE hideinfo SET tagaa='private'");
				old.execSQL("CREATE TABLE cachePNG(name varchar primary key,pic BLOB)");
				old.execSQL("INSERT INTO cachePNG VALUES('example.reader',X'010203')");
			}
			old.setVersion(2);
		}
		try (DatabaseHelper helper = new DatabaseHelper(app, name)) {
			SQLiteDatabase db = helper.getWritableDatabase();
			assertEquals(3, db.getVersion());
			if (!tagged) db.execSQL("INSERT INTO cachePNG VALUES('example.reader',X'010203')");
		}
		checkReopened(tagged ? "visible" : "", tagged ? "private" : "");
	}

	private void checkReopened(String appTag, String hideTag) {
		try (DatabaseHelper helper = new DatabaseHelper(app, name)) {
			SQLiteDatabase db = helper.getReadableDatabase();
			assertEquals(3, db.getVersion());
			assertEquals("Reader" + appTag, DatabaseUtils.stringForQuery(db,
					"SELECT AppName || coalesce(taga,'') FROM appinfo WHERE PkgName='example.reader'", null));
			assertEquals("Hidden" + hideTag, DatabaseUtils.stringForQuery(db,
					"SELECT AppHide || coalesce(tagaa,'') FROM hideinfo WHERE PkgHide='example.hidden'", null));
			assertEquals("010203", DatabaseUtils.stringForQuery(db,
					"SELECT hex(pic) FROM cachePNG WHERE name='example.reader'", null));
		}
	}
}
