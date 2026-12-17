package com.lrqibazc.apkexport.util;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;

import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Short file jobs. Capture only input data and application context in the work and callbacks. */
public final class BackgroundWork {
	private static final ExecutorService FILES = Executors.newFixedThreadPool(3);
	private static final Handler MAIN = new Handler(Looper.getMainLooper());

	private BackgroundWork() {}

	public interface Read<T> { T run(); }
	public interface Result<A extends Activity, T> { void accept(A activity, T value); }

	public static <A extends Activity, T> Future<?> submit(A owner, Read<T> work, Result<A, T> result) {
		WeakReference<A> target = new WeakReference<>(owner);
		return FILES.submit(() -> {
			T value = work.run();
			if (Thread.currentThread().isInterrupted()) return;
			MAIN.post(() -> {
				A activity = target.get();
				if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
					result.accept(activity, value);
				}
			});
		});
	}
}
