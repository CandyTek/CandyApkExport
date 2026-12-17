package com.lrqibazc.apkexport.ui.main;

import android.content.Intent;
import android.content.pm.PackageManager;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.model.AppInfo;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import me.piebridge.brevent.protocol.Brevent;
import me.piebridge.brevent.protocol.BreventDisabled;

/** Serialize Brevent requests. A later selection or sort must never change the target package. */
final class AppFreezer {
	private final MainActivity host;
	private final ExecutorService worker = Executors.newSingleThreadExecutor();

	AppFreezer(MainActivity host) { this.host = host; }

	void checkAvailability() {
		Brevent.with(host, new BreventDisabled());
		worker.execute(() -> {
			try {
				if (BreventDisabled.getInstance().isAvailable()
						&& BreventDisabled.getInstance().setPackageEnabled(host.getPackageName(), 0, true)) return;
			} catch (IOException | SecurityException unavailable) {
				// Show the existing unavailable-service prompt.
			}
			host.mHandler.sendEmptyMessage(MainActivity.SEND_BREVENT_NOT_AVAILABLE);
		});
	}

	void change(String name, boolean enabled, boolean open) {
		worker.execute(() -> {
			try {
				if (BreventDisabled.getInstance().setPackageEnabled(name, 0, enabled)) {
					host.mHandler.postDelayed(() -> refresh(name, open, 10), 60);
					return;
				}
			} catch (IOException | SecurityException unavailable) {
				// Report a failed request without exposing a protocol exception to the user.
			}
			host.mHandler.post(() -> host.showMessage(host.getString(R.string.freeze_failed)));
		});
	}

	private void refresh(String name, boolean open, int retries) {
		if (host.isActivityFinished || host.isDestroyed() || (open && !name.equals(host.selectedPackageName))) return;
		if (open) {
			Intent intent = host.pm.getLaunchIntentForPackage(name);
			if (intent == null && retries > 0) {
				host.mHandler.postDelayed(() -> refresh(name, true, retries - 1), 60);
				return;
			}
			host.launch(intent);
		}
		try {
			boolean frozen = host.pm.getApplicationEnabledSetting(name) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER;
			for (AppInfo row : host.mListAppInfo) {
				if (!name.equals(row.getPkgName())) continue;
				row.setFrozenApp(frozen);
				host.binding.listviewApp.invalidateViews();
				return;
			}
		} catch (IllegalArgumentException | SecurityException unavailable) {
			// The package can disappear while the remote request is in flight.
		}
	}

	void close() { worker.shutdownNow(); }
}
