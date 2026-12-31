package com.lrqibazc.apkexport.server;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class SessionTest {
	private long now;
	private final Session.Store store = new Session.Store(() -> now);

	private Session pair() {
		return store.pair(store.pairingCode());
	}

	@Test public void optionalPasswordCannotBeBypassedWithAnEmptyCodeAndGuestSessionsStaySeparate() throws Exception {
		WebPassword password = WebPassword.encode("中文 + &%", true);
		Session.Store protectedStore = new Session.Store(() -> now, false, password);
		assertEquals("", protectedStore.pairingCode());
		assertNull(protectedStore.pair(""));
		assertNull(protectedStore.guest());
		assertNull(protectedStore.signIn(""));
		assertNull(protectedStore.signIn("invalid"));
		assertNotNull(protectedStore.signIn("中文 + &%"));
		Session.Store oneTime = new Session.Store(() -> now, true, password);
		assertNull(oneTime.guest());
		assertNull(oneTime.signIn("中文 + &%"));
		String first = oneTime.pairingCode();
		oneTime.rotateCode();
		assertNull(oneTime.pair(first));
		assertNotNull(oneTime.pair(oneTime.pairingCode()));
		Session.Store open = new Session.Store(() -> now, false, null);
		assertEquals("", open.pairingCode());
		assertNull(open.pair(""));
		Session a = open.guest();
		Session b = open.guest();
		assertNotEquals(a.getToken(), b.getToken());
		a.enterDir("test");
		assertEquals("/", b.getPath());
		assertNull(b.getRealPath(a.createDownloadToken("a.txt")));
		open.clear();
		assertFalse(a.isActive());
		assertFalse(b.isActive());
	}

	@Test public void passwordAttemptsAreThrottledOnOlderDevicesToo() throws Exception {
		Session.Store guarded = new Session.Store(() -> now, false, WebPassword.encode("test", false));
		for (int i = 0; i < 5; i++) assertNull(guarded.signIn(""));
		assertNull(guarded.signIn("test"));
		now = 30_000;
		assertNotNull(guarded.signIn("test"));
	}

	@Test public void onlyOneBrowserCanRedeemTheSameCodeConcurrently() throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		String code = store.pairingCode();
		java.util.concurrent.Callable<Session> redeem = () -> {
			ready.countDown();
			assertTrue(ready.await(5, TimeUnit.SECONDS));
			return store.pair(code);
		};
		try {
			Future<Session> first = pool.submit(redeem);
			Future<Session> second = pool.submit(redeem);
			Session a = first.get(10, TimeUnit.SECONDS);
			Session b = second.get(10, TimeUnit.SECONDS);
			assertNotEquals(a == null, b == null);
			assertTrue((a == null ? b : a).isActive());
		} finally {
			pool.shutdownNow();
		}
	}

	@Test public void seventeenthBrowserRevokesOldestSessionAndOutstandingLinks() {
		Session oldest = pair();
		String link = oldest.createDownloadToken("base.apk");
		Session next = pair();
		for (int i = 0; i < 14; i++) assertNotNull(pair());
		assertEquals("base.apk", oldest.getRealPath(link));
		assertNotNull(pair());
		assertFalse(oldest.isActive());
		assertNull(oldest.getRealPath(link));
		assertNull(oldest.createDownloadToken("new"));
		assertTrue(next.isActive());
	}

	@Test public void linkLimitIsPerBrowserAndReuseDoesNotExtendTheLifetime() {
		Session a = pair();
		Session b = pair();
		String first = a.createDownloadToken("first");
		String other = b.createDownloadToken("other");
		for (int i = 1; i < 128; i++) assertNotNull(a.createDownloadToken("item" + i));
		assertEquals("first", a.getRealPath(first));
		now = 299_999;
		String last = a.createDownloadToken("last");
		assertNull(a.getRealPath(first));
		assertEquals("other", b.getRealPath(other));
		now++;
		assertNull(b.getRealPath(other));
		assertEquals("last", a.getRealPath(last));
	}

	@Test public void pairingIsSingleUseAndThrottled() {
		String code = store.pairingCode();
		assertTrue(code.matches("[0-9]{8}"));
		assertNotNull(store.pair(code));
		assertNull(store.pair(code));
		for (int i = 0; i < 4; i++) {
			assertNull(store.pair("wrong"));
		}
		assertNull(pair());
		now += 30_000;
		assertNotNull(pair());
	}

	@Test public void clockExpiresCodeLinkAndSessionIndependently() {
		String expired = store.pairingCode();
		now = 300_000;
		assertNull(store.pair(expired));
		Session session = pair();
		String link = session.createDownloadToken("file");
		now += 300_000;
		assertNull(session.getRealPath(link));
		assertSame(session, store.find(session.getToken()));
		now += 1_500_000;
		assertNull(store.find(session.getToken()));
		assertNull(session.createDownloadToken("new"));
	}

	@Test public void logoutOnlyRevokesOwnerAndResetRevokesEveryone() {
		Session a = pair();
		Session b = pair();
		String first = a.createDownloadToken("a.apk");
		String second = b.createDownloadToken("b.apk");
		assertFalse(first.contains(a.getToken()));
		assertNull(b.getRealPath(first));
		assertEquals("a.apk", a.getRealPath(first));
		store.remove(a);
		assertNull(store.find(a.getToken()));
		assertNull(a.getRealPath(first));
		assertEquals("b.apk", b.getRealPath(second));
		String code = store.pairingCode();
		store.clear();
		assertNull(b.getRealPath(second));
		assertNull(store.pair(code));
		assertNull(store.find(b.getToken()));
	}

	@Test public void browserCannotNavigateAboveRoot() {
		Session s = pair();
		s.enterDir("..");
		s.enterDir("../elsewhere");
		s.enterDir("a\\b");
		s.enterDir("");
		assertEquals("/", s.getPath());
		s.enterDir("中文");
		s.enterDir("test");
		s.enterDir("..");
		assertEquals("/中文/", s.getPath());
		s.enterDir("/");
		assertEquals("/", s.getPath());
	}
}
