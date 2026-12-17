package com.lrqibazc.apkexport.ui.install;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityBundleInstallBinding;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.lrqibazc.apkexport.util.FailureMessage;

/** Installs a {@code .apks} bundle: a zip holding an app's base APK and split APKs. */
public class BundleInstallActivity extends Activity {
	static final String EXTRA_LOCAL_FILE = "localFile";
	private static final String EXTRA_EXPECTED_SESSION = "expectedSession";
	private static final String ACTION_INSTALL_STATUS = "com.lrqibazc.apkexport.action.BUNDLE_INSTALL_STATUS";
	private static final int BUFFER_SIZE = 64 * 1024;

	private ActivityBundleInstallBinding binding;
	private final ExecutorService worker = Executors.newSingleThreadExecutor();
	private final Object commitLock = new Object();
	private volatile boolean canceled;
	private boolean submitted;
	private boolean committed;
	private Uri bundle;
	private Map<String, String> preview;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		binding = ActivityBundleInstallBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		setFinishOnTouchOutside(false);
		binding.bundleInstallCancel.setOnClickListener(v -> finish());
		binding.bundleInstallConfirm.setOnClickListener(v -> startInstall());

		binding.bundleInstallConfirm.setEnabled(false);
		submitted = savedInstanceState != null && savedInstanceState.getBoolean("submitted");
		committed = submitted;
		if (submitted && (!ACTION_INSTALL_STATUS.equals(getIntent().getAction())
				|| getIntent().getIntExtra(PackageInstaller.EXTRA_STATUS, -1) == PackageInstaller.STATUS_PENDING_USER_ACTION)) {
			showBusy(getString(R.string.bundle_install_writing));
			return;
		}
		if (ACTION_INSTALL_STATUS.equals(getIntent().getAction())) {
			handleStatus(getIntent());
			return;
		}
		String local = getIntent().getStringExtra(EXTRA_LOCAL_FILE);
		bundle = local == null ? getIntent().getData() : Uri.fromFile(new File(local));
		if (bundle == null) {
			finish();
			return;
		}
		showBusy(getString(R.string.bundle_install_reading));
		worker.execute(this::readBundle);
	}

	private void readBundle() {
		Map<String, String> apks;
		try {
			apks = BundleReader.preview(getContentResolver().openInputStream(bundle));
		} catch (IOException | RuntimeException e) {
			publish(() -> showResult(getString(R.string.bundle_install_invalid)));
			return;
		}
		publish(() -> {
			preview = apks;
			showIdle(getString(R.string.bundle_install_confirm, apks.size()));
			binding.bundleInstallConfirm.setEnabled(true);
		});
	}

	private void startInstall() {
		binding.bundleInstallConfirm.setEnabled(false);
		if (submitted || preview == null) return;
		submitted = true;
		showBusy(getString(R.string.bundle_install_writing));
		worker.execute(this::writeSession);
	}

	private void writeSession() {
		PackageInstaller installer = getPackageManager().getPackageInstaller();
		int sessionId = -1;
		try {
			sessionId = installer.createSession(
					new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
			try (PackageInstaller.Session session = installer.openSession(sessionId)) {
				copyApks(session);
				Intent callback = new Intent(this, BundleInstallActivity.class).setAction(ACTION_INSTALL_STATUS)
						.putExtra(EXTRA_EXPECTED_SESSION, sessionId);
				// The installer adds its result to this intent, so it has to stay mutable.
				int flags = PendingIntent.FLAG_UPDATE_CURRENT;
				if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
				PendingIntent pending = PendingIntent.getActivity(this, sessionId, callback, flags);
				synchronized (commitLock) {
					if (canceled || Thread.currentThread().isInterrupted()) return;
					session.commit(pending.getIntentSender());
					committed = true;
					sessionId = -1;
				}
			}
		} catch (IOException | RuntimeException e) {
			String message = getString(R.string.bundle_install_failed, FailureMessage.describe(this, e));
			publish(() -> showResult(message));
		} finally {
			if (sessionId != -1) {
				try {
					installer.abandonSession(sessionId);
				} catch (SecurityException | IllegalStateException alreadyClosed) {
					// The platform can remove failed sessions itself.
				}
			}
		}
	}

	private void publish(Runnable update) {
		runOnUiThread(() -> {
			if (!canceled && !isDestroyed() && !isFinishing()) update.run();
		});
	}

	@Override protected void onSaveInstanceState(Bundle state) {
		synchronized (commitLock) {
			state.putBoolean("submitted", committed);
			if (!committed && submitted) canceled = true;
		}
		super.onSaveInstanceState(state);
	}

	@Override public void finish() {
		synchronized (commitLock) { canceled = true; }
		worker.shutdownNow();
		super.finish();
	}

	@Override protected void onDestroy() {
		synchronized (commitLock) { canceled = true; }
		worker.shutdownNow();
		super.onDestroy();
	}

	private void copyApks(PackageInstaller.Session session) throws IOException {
		byte[] buffer = new byte[BUFFER_SIZE];
		BundleReader.copy(getContentResolver().openInputStream(bundle), preview, (name, entry) -> {
			try (OutputStream out = session.openWrite(name, 0, -1)) {
				int read;
				while ((read = entry.read(buffer)) != -1) {
					out.write(buffer, 0, read);
				}
				session.fsync(out);
			}
		});
	}

	@Override
	protected void onNewIntent(Intent intent) {
		super.onNewIntent(intent);
		if (!ACTION_INSTALL_STATUS.equals(intent.getAction())) {
			return;
		}
		setIntent(intent);
		handleStatus(intent);
	}

	private void handleStatus(Intent intent) {
		int expected = intent.getIntExtra(EXTRA_EXPECTED_SESSION, -1);
		if (expected < 0 || expected != intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)) {
			showResult(getString(R.string.bundle_install_status_invalid));
			return;
		}
		submitted = committed = true;
		int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
		if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
			Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
			ActivityInfo target = confirm == null ? null : confirm.resolveActivityInfo(getPackageManager(), 0);
			if (target == null || (target.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0
					|| confirm.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, expected) != expected) {
				showResult(getString(R.string.bundle_install_status_invalid));
				return;
			}
			binding.bundleInstallConfirm.setEnabled(false);
			showBusy(getString(R.string.bundle_install_writing));
			confirm.setClassName(target.packageName, target.name);
			try {
				startActivity(confirm);
			} catch (SecurityException | android.content.ActivityNotFoundException e) {
				showResult(getString(R.string.bundle_install_status_invalid));
			}
		} else if (status == PackageInstaller.STATUS_SUCCESS) {
			showResult(getString(R.string.bundle_install_done));
		} else {
			showResult(getString(R.string.bundle_install_failed,
					getString(status == PackageInstaller.STATUS_FAILURE_ABORTED ? R.string.operation_canceled
							: status == PackageInstaller.STATUS_FAILURE_STORAGE ? R.string.failure_space
							: R.string.bundle_install_invalid)));
		}
	}

	private void showBusy(String message) {
		binding.bundleInstallMessage.setText(message);
		binding.bundleInstallProgress.setVisibility(View.VISIBLE);
	}

	private void showIdle(String message) {
		binding.bundleInstallMessage.setText(message);
		binding.bundleInstallProgress.setVisibility(View.GONE);
	}

	private void showResult(String message) {
		showIdle(message);
		binding.bundleInstallConfirm.setVisibility(View.GONE);
		binding.bundleInstallCancel.setEnabled(true);
		binding.bundleInstallCancel.setText(android.R.string.ok);
	}
}
