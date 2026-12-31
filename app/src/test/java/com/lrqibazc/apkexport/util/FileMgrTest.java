package com.lrqibazc.apkexport.util;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.Assert.*;

public class FileMgrTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	@Test public void normalizesOnlyTheSystemSuppliedRootAndRejectsAliasesBelowIt() throws Exception {
		File storage = folder.newFolder("storage");
		File trusted = new File(storage, ".");
		File child = new File(trusted, "share");
		assertTrue(child.mkdir());
		assertTrue(FileMgr.readableDirectory(trusted, trusted));
		assertTrue(FileMgr.readableDirectory(trusted, child));
		assertEquals(child.getCanonicalFile(), FileMgr.resolveWithin(trusted, child));
		assertNull(FileMgr.resolveWithin(trusted, new File(child, "..")));
		assertNull(FileMgr.resolveWithin(trusted, new File(trusted, "./share")));
		assertNull(FileMgr.resolveWithin(trusted, new File(trusted, "../other")));
	}

	@Test public void ordersFoldersFirstAndSearchesTheSnapshotWithoutReadingAgain() throws Exception {
		File root = folder.getRoot().getCanonicalFile();
		File child = folder.newFolder("Icons").getCanonicalFile();
		folder.newFile(".hidden");
		File large = folder.newFile("应用-A.apk").getCanonicalFile();
		File small = folder.newFile("a.txt").getCanonicalFile();
		try (FileOutputStream stream = new FileOutputStream(large)) { stream.write(new byte[42]); }
		assertTrue(small.setLastModified(100_000));
		assertTrue(large.setLastModified(50_000));
		FileMgr mgr = FileMgr.scan(root, root, false, false, FileMgr.Sort.SIZE, true);
		assertTrue(mgr.readable && mgr.canCreate);
		List<FileMgr.Entry> rows = mgr.matching("");
		assertEquals(3, rows.size());
		assertEquals(child, rows.get(0).file);
		assertEquals(large, rows.get(1).file);
		assertEquals(42, rows.get(1).size);
		assertEquals(small, FileMgr.scan(root, root, false, false, FileMgr.Sort.MODIFIED, true).matching("").get(1).file);
		assertEquals(4, FileMgr.scan(root, root, false, true, FileMgr.Sort.NAME, false).matching("").size());
		assertEquals(1, FileMgr.scan(root, root, true, true, FileMgr.Sort.NAME, false).matching("").size());
		assertTrue(large.delete());
		assertEquals(large, mgr.matching(" 应用-a.APK ").get(0).file);
		assertTrue(mgr.matching("absent").isEmpty());
	}

	@Test public void distinguishesUnreadableAndEmptyAndOnlyCreatesOneChildAtATime() throws Exception {
		File root = folder.newFolder("storage").getCanonicalFile();
		File sibling = folder.newFolder("storage-other").getCanonicalFile();
		assertFalse(FileMgr.inside(root, sibling));
		assertFalse(FileMgr.readableDirectory(root, new File(root, "../storage-other")));
		assertFalse(FileMgr.scan(root, sibling, false, false, FileMgr.Sort.SIZE, false).readable);
		assertFalse(FileMgr.scan(root, new File(root, "gone"), false, false, FileMgr.Sort.SIZE, false).readable);
		FileMgr empty = FileMgr.scan(root, root, false, false, FileMgr.Sort.SIZE, false);
		assertTrue(empty.readable);
		assertTrue(empty.matching("").isEmpty());
		assertTrue(FileMgr.create(root, root, "新文件夹"));
		assertTrue(FileMgr.create(root, new File(root, "新文件夹"), "new"));
		for (String name : new String[]{"", "新文件夹", ".", "..", "../escaped", "a/b", "a\\b", "bad:name"}) {
			assertFalse(name, FileMgr.create(root, root, name));
		}
		assertFalse(FileMgr.create(root, sibling, "no"));
	}
}
