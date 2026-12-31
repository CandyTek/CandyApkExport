package com.lrqibazc.apkexport.server;

import java.util.concurrent.Executors;

import java.util.concurrent.ExecutorService;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.ui.share.ApkShareActivity;
import com.lrqibazc.apkexport.util.SPUtil;


public class FileServerService extends Service implements SharedPreferences.OnSharedPreferenceChangeListener {
	private final ExecutorService server = Executors.newSingleThreadExecutor();
	private static volatile Session.Store activeStore;
	private final Binder binder = new mBinder();
	private WebShare current;
	private Notification notification;

	public static void revokeAccess() {
		Session.Store active = activeStore;
		if (active != null) {
			active.clear();
		}
	}

	public String getError() {
		return current == null ? "" : current.error;
	}

	public String getCode() {
		return current != null && current.ready ? current.sessions.pairingCode() : "";
	}

	public void rotateCode() {
		if (current != null && current.ready) current.sessions.rotateCode();
	}

	public boolean isReady() {
		return current != null && current.ready;
	}

	public boolean isClosed() {
		return current == null || current.closed;
	}

	public boolean requiresPassword() {
		return current != null && current.sessions.requiresPassword();
	}

	public String getScope() {
		if (current == null) return "";
		if (current.root == null) return current.scope;
		return current.scope + "\n" + getString(SPUtil.allowWebUploads(this)
				? R.string.share_upload_enabled : R.string.share_upload_disabled);
	}

	public int getPort() {
		return current == null ? 0 : current.port;
	}

	public Intent getSelection() {
		return new Intent(current.selection);
	}

	@Override
	public void onCreate() {
		super.onCreate();
		SPUtil.getGlobalSharedPreferences(this).registerOnSharedPreferenceChangeListener(this);
		Notification.Builder builder;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
			nm.createNotificationChannel(new NotificationChannel("share1", getString(R.string.share_channel),
					NotificationManager.IMPORTANCE_LOW));
			builder = new Notification.Builder(this, "share1");
		} else {
			builder = new Notification.Builder(this);
		}
		Intent open = new Intent(this, ApkShareActivity.class);
		int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
		notification = builder.setContentTitle(getString(R.string.share_running))
				.setContentText(getString(R.string.share_channel))
				.setSmallIcon(R.drawable.ic_round_share_24)
				.setOngoing(true)
				.setContentIntent(PendingIntent.getActivity(this, 0, open, flags)).build();
	}

	@Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
		if (current == null || current.closed) return;
		// Android writes defaults on the first visit to settings. Only stop for effective changes.
		boolean codeChanged = "webCodeEnabled".equals(key) && SPUtil.useWebCode(this) != current.sessions.usesCode();
		boolean folderChanged = "webFolder".equals(key) && current.root != null && !current.root.equals(SPUtil.webFolder(this));
		boolean passwordChanged = !current.sessions.usesCode()
				&& (WebPassword.KEY.equals(key) || "password".equals(key) || "authType".equals(key));
		// Never leave a previous folder or weaker access policy live after a settings change.
		if (key == null || codeChanged || folderChanged || passwordChanged) {
			current.close();
			stopForeground(true);
			stopSelf();
		}
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		if (current != null) {
			current.close();
		}
		if (intent == null) {
			stopSelf();
			return START_NOT_STICKY;
		}
		startForeground(1, notification);
		current = new WebShare(getApplicationContext(), new Intent(intent));
		activeStore = current.sessions;
		WebShare started = current;
		server.execute(() -> {
			started.run();
			new android.os.Handler(getMainLooper()).post(() -> {
				if (current == started && !started.error.isEmpty()) {
					stopForeground(true);
					stopSelf(startId);
				}
			});
		});
		return START_NOT_STICKY;
	}

	@Override
	public IBinder onBind(Intent intent) {
		return binder;
	}

	@Override
	public void onDestroy() {
		SPUtil.getGlobalSharedPreferences(this).unregisterOnSharedPreferenceChangeListener(this);
		if (current != null) {
			current.close();
			activeStore = null;
		}
		server.shutdownNow();
		stopForeground(true);
		super.onDestroy();
	}

	public class mBinder extends Binder {
		public FileServerService getService() {
			return FileServerService.this;
		}
	}
}
