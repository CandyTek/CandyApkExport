package com.lrqibazc.apkexport.transfer;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.lrqibazc.apkexport.transfer.NetReceiveTask.ReceiveFileItem;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.Future;

/** The UI owns a job until completion or cancellation. Old worker posts cannot target a new batch. */
final class TransferJob {
	interface Listener {
		void progress(long bytes, long total, long speed);
	}

	static final int TIMEOUT = 30_000;
	final IpMessage request;
	final String ip;
	final int port;
	final List<ReceiveFileItem> files;
	final long total;
	final Handler main = new Handler(Looper.getMainLooper());
	private final TransferProgress progress = new TransferProgress();
	private volatile Listener listener;
	ServerSocket server;
	volatile Socket socket;
	volatile boolean canceled;
	volatile long lastActivity = SystemClock.elapsedRealtime();
	Future<?> worker;

	TransferJob(IpMessage request, String ip, int port) {
		this.request = request;
		this.ip = ip;
		this.port = port;
		files = NetReceiveTask.parseFiles(request.getAdditionalMessage());
		long bytes = 0;
		for (ReceiveFileItem file : files) bytes += file.getLength();
		total = bytes;
	}

	boolean matches(IpMessage message, String source, int sourcePort) {
		return message.belongsTo(request, source, sourcePort, ip, port);
	}

	void check() throws InterruptedIOException {
		if (canceled || Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
	}

	/** Start on the worker at the first payload, excluding discovery and user confirmation. */
	void startProgress(Listener listener) {
		this.listener = listener;
		progress.start(SystemClock.elapsedRealtime());
		main.postDelayed(new Runnable() {
			@Override public void run() {
				if (canceled) return;
				listener.progress(progress.bytes, total, progress.sample(SystemClock.elapsedRealtime()));
				main.postDelayed(this, TransferProgress.INTERVAL_MS);
			}
		}, TransferProgress.INTERVAL_MS);
	}

	void advance(int count) {
		progress.bytes += count;
		lastActivity = SystemClock.elapsedRealtime();
	}

	boolean progressStarted() {
		return listener != null;
	}

	/** Publish the final average and close the UI together so the periodic sample cannot replace it. */
	void postResult(boolean success, Runnable completion) {
		long average = progress.average(SystemClock.elapsedRealtime());
		post(() -> {
			if (success) listener.progress(total, total, average);
			completion.run();
		});
	}

	void post(Runnable update) {
		main.post(() -> {
			if (!canceled) update.run();
		});
	}

	void cancel() {
		canceled = true;
		main.removeCallbacksAndMessages(null);
		if (worker != null) worker.cancel(true);
		if (server != null) {
			try {
				server.close();
			} catch (IOException closed) {
				// A closing listener cannot accept another transfer.
			}
		}
		Socket active = socket;
		if (active != null) {
			try {
				active.close();
			} catch (IOException closed) {
				// The worker also owns the socket in a try-with-resources block.
			}
		}
	}
}
