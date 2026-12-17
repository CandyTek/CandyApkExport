package com.lrqibazc.apkexport.testing;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import java.util.concurrent.atomic.AtomicReference;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

import static org.junit.Assert.fail;

/** Adapted from CandyReader's testing/Ui for AndroidJUnitRunner. Call from the instrumentation thread. */
public final class Ui {
	private static final Instrumentation RUNNER = InstrumentationRegistry.getInstrumentation();

	private Ui() {}

	public static <T extends Activity> T launch(Class<T> type, Intent intent) {
		intent.setClass(RUNNER.getTargetContext(), type);
		// A singleTop activity must not receive onNewIntent while startActivitySync waits for onCreate.
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
		T activity = type.cast(RUNNER.startActivitySync(intent));
		RUNNER.waitForIdleSync();
		return activity;
	}

	public static <T> T get(Callable<T> operation) {
		// Forward assertion failures to JUnit instead of crashing the app's main thread.
		FutureTask<T> task = new FutureTask<>(operation);
		RUNNER.runOnMainSync(task);
		try {
			return task.get();
		} catch (ExecutionException error) {
			throw new AssertionError("On the main thread", error.getCause());
		} catch (InterruptedException error) {
			Thread.currentThread().interrupt();
			throw new AssertionError(error);
		}
	}

	public static void await(String description, Callable<Boolean> condition) {
		long deadline = SystemClock.uptimeMillis() + 15000;
		do {
			if (get(condition)) return;
			SystemClock.sleep(50);
		} while (SystemClock.uptimeMillis() < deadline);
		fail("Timed out waiting for " + description);
	}

	/** ActivityMonitor can hand back the old window before recreation has finished on API 21. */
	public static <T extends Activity> T recreate(T current, Class<T> type) {
		int taskId = get(current::getTaskId);
		AtomicReference<T> next = new AtomicReference<>();
		RUNNER.runOnMainSync(current::recreate);
		await("replacement activity resumed", () -> {
			if (!current.isDestroyed()) return false;
			for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
				if (type.isInstance(activity) && activity != current && activity.getTaskId() == taskId
						&& !activity.isFinishing()) {
					next.set(type.cast(activity));
					return true;
				}
			}
			return false;
		});
		return next.get();
	}

	public static void finish(Activity activity) {
		RUNNER.runOnMainSync(() -> {
			if (!activity.isFinishing() && !activity.isDestroyed()) activity.finishAndRemoveTask();
		});
		await("activity destruction", activity::isDestroyed);
	}
}
