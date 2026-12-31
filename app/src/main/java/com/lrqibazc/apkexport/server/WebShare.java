package com.lrqibazc.apkexport.server;

import android.content.Intent;
import android.os.Environment;
import android.os.SystemClock;
import android.content.Context;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.FileMgr;
import com.lrqibazc.apkexport.util.SPUtil;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Never reuse a listener or a browser login when switching the shared apps or folder. */
final class WebShare implements Runnable {
	private static final ExecutorService CLIENTS = new ThreadPoolExecutor(
			0, 32, 60, TimeUnit.SECONDS, new SynchronousQueue<>());
	private final Context context;
	final Session.Store sessions;
	final Set<Socket> clients = Collections.synchronizedSet(new HashSet<>());
	final Intent selection;
	final ArrayList<String> packages;
	final ArrayList<String> labels;
	final ArrayList<String> paths;
	final String icon;
	final File root;
	private File servedFolder;
	private final CountDownLatch stopped = new CountDownLatch(1);
	private volatile ServerSocket listener;
	volatile boolean closed;
	volatile boolean ready;
	volatile String error = "";
	int port;
	String scope = "";

	WebShare(Context context, Intent intent) {
		this.context = context;
		sessions = new Session.Store(SystemClock::elapsedRealtime, SPUtil.useWebCode(context), WebPassword.read(context));
		selection = intent;
		packages = intent.getStringArrayListExtra("list1");
		labels = intent.getStringArrayListExtra("list2");
		paths = intent.getStringArrayListExtra("list3");
		icon = intent.getStringExtra("base64");
		root = intent.getIntExtra("fileType", 0) == 0 ? SPUtil.webFolder(context) : null;
	}

	@Override
	public void run() {
		try {
			if (root != null) {
				// Keep the same canonical boundary for the entire run, including later HTTP requests.
				servedFolder = FileMgr.resolveWithin(Environment.getExternalStorageDirectory(), root);
				if (servedFolder == null || !servedFolder.isDirectory() || !servedFolder.canRead()) {
					throw new IOException(context.getString(R.string.share_folder_failed));
				}
				scope = context.getString(R.string.share_folder, root.getPath());
			} else {
				if (packages == null || packages.isEmpty() || labels == null || paths == null
						|| packages.size() != labels.size() || packages.size() != paths.size()) {
					throw new IOException(context.getString(R.string.share_selection_failed));
				}
				scope = context.getResources().getQuantityString(R.plurals.share_apks, packages.size(), packages.size()) + "\n" + context.getString(R.string.apk_formats);
			}
			port = SPUtil.webPort(context, selection.getBooleanExtra("loopbackOnly", false));
			InetAddress address = selection.getBooleanExtra("loopbackOnly", false)
					? InetAddress.getByName("127.0.0.1") : null;
			if (closed) {
				return;
			}
			try (ServerSocket server = new ServerSocket()) {
				server.setReuseAddress(true);
				synchronized (this) {
					if (closed) return;
					listener = server;
				}
				server.bind(new InetSocketAddress(address, port), 32);
				synchronized (this) {
					if (closed) return;
					port = server.getLocalPort();
					ready = true;
				}
				while (!closed) {
					accept(server.accept());
				}
			}
		} catch (IOException | RuntimeException e) {
			if (!closed) {
				error = e instanceof java.net.BindException ? context.getString(R.string.port_busy)
						: context.getString(root == null ? R.string.share_selection_failed : R.string.share_folder_failed);
			}
		} finally {
			try {
				shutdown();
			} finally {
				stopped.countDown();
			}
		}
	}

	void accept(Socket socket) {
		clients.add(socket);
		try {
			if (!closed) {
				Runnable handler = root != null
						? new FileHttpHandler(socket, context, sessions, servedFolder)
						: new ApkHttpHandler(socket, context, sessions, packages, labels, paths, icon);
				CLIENTS.execute(() -> {
					try {
						handler.run();
					} finally {
						clients.remove(socket);
					}
				});
				return;
			}
		} catch (IOException | RejectedExecutionException ignored) {
			// Refuse excess clients without terminating the listener.
		}
		clients.remove(socket);
		closeQuietly(socket);
	}

	void close() {
		shutdown();
		// Native accept() may retain the port briefly after close. Do not join the pooled worker.
		if (listener == null) return;
		try {
			stopped.await(100, TimeUnit.MILLISECONDS);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
		}
	}

	private synchronized void shutdown() {
		if (closed) return;
		closed = true;
		ready = false;
		sessions.clear();
		if (listener != null) {
			closeQuietly(listener);
		}
		synchronized (clients) {
			for (Socket socket : clients) {
				closeQuietly(socket);
			}
		}
	}

	private static void closeQuietly(Closeable closeable) {
		try {
			closeable.close();
		} catch (IOException ignored) {
			// Keep closing the other sockets even if the peer has already disconnected.
		}
	}
}
