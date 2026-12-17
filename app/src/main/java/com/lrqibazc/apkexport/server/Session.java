package com.lrqibazc.apkexport.server;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** One browser, with its own working directory and short-lived download links. */
final class Session {
	private static final int MAX_LINKS = 128;
	private static final long LINK_MS = TimeUnit.MINUTES.toMillis(5);
	private static final long SESSION_MS = TimeUnit.MINUTES.toMillis(30);

	interface Clock {
		long now();
	}

	/** A fresh store belongs to one server run and one selection of files. */
	static final class Store {
		private static final int MAX_SESSIONS = 16;
		private static final long CODE_MS = TimeUnit.MINUTES.toMillis(5);
		private final SecureRandom random = new SecureRandom();
		private final Map<String, Session> sessions = new LinkedHashMap<>();
		private final Clock clock;
		private String code;
		private long expires;
		private int failures;
		private long retryAt = Long.MIN_VALUE;

		Store(Clock clock) {
			this.clock = clock;
		}

		synchronized String pairingCode() {
			long now = clock.now();
			if (code == null || now >= expires) {
				String previous = code;
				do {
					code = String.format(Locale.ROOT, "%08d", random.nextInt(100_000_000));
				} while (code.equals(previous));
				expires = now + CODE_MS;
			}
			return code;
		}

		synchronized Session pair(String input) {
			long now = clock.now();
			if (now < retryAt) {
				return null;
			}
			if (!pairingCode().equals(input)) {
				if (++failures >= 5) {
					retryAt = now + 30_000;
					failures = 0;
					expires = now;
				}
				return null;
			}
			expires = now;
			failures = 0;
			if (sessions.size() >= MAX_SESSIONS) {
				sessions.remove(sessions.keySet().iterator().next());
			}
			Session session = new Session(this, now + SESSION_MS);
			sessions.put(session.token, session);
			return session;
		}

		synchronized Session find(String token) {
			Session session = sessions.get(token);
			if (session != null && clock.now() >= session.expires) {
				sessions.remove(token);
				return null;
			}
			return session;
		}

		synchronized void remove(Session session) {
			sessions.remove(session.token);
		}

		synchronized void clear() {
			sessions.clear();
			expires = clock.now();
			failures = 0;
			retryAt = Long.MIN_VALUE;
		}
	}

	private static final class Link {
		final String path;
		final long expires;

		Link(String path, long expires) {
			this.path = path;
			this.expires = expires;
		}
	}

	private final Store store;
	private final String token = ServerUtils.getRandomString(32);
	private final long expires;
	private final Map<String, Link> links = new LinkedHashMap<>();
	private String path = "/";

	private Session(Store store, long expires) {
		this.store = store;
		this.expires = expires;
	}

	String getToken() {
		return token;
	}

	synchronized String getPath() {
		return path;
	}

	synchronized void enterDir(String name) {
		if (name.equals("/")) {
			path = "/";
		} else if (name.equals("..")) {
			path = path.substring(0, Math.max(1, path.lastIndexOf('/', path.length() - 2) + 1));
		} else if (isChildName(name) && path.length() + name.length() < 4096) {
			path += name + "/";
		}
	}

	static boolean isChildName(String name) {
		return name != null && !name.isEmpty() && !name.equals(".") && !name.equals("..")
				&& !name.contains("/") && !name.contains("\\") && name.indexOf('\0') < 0;
	}

	boolean isActive() {
		return store.find(token) == this;
	}

	synchronized String createDownloadToken(String filePath) {
		if (!isActive()) {
			return null;
		}
		if (links.size() >= MAX_LINKS) {
			links.remove(links.keySet().iterator().next());
		}
		String key = ServerUtils.getRandomString(32);
		links.put(key, new Link(filePath, store.clock.now() + LINK_MS));
		return key;
	}

	synchronized String getRealPath(String key) {
		Link link = links.get(key);
		return isActive() && link != null && store.clock.now() < link.expires ? link.path : null;
	}
}
