package com.lrqibazc.apkexport.ui.viewer;

import android.app.Activity;
import android.os.Bundle;
import android.view.MenuItem;

import com.jaredrummler.apkparser.ApkParser;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ViewTextBinding;
import com.lrqibazc.apkexport.util.BackgroundWork;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Future;

/** Reopen the selected entry after rotation or process recreation without retaining its bytes. */
public final class TextViewerActivity extends Activity {
	static final String APK = "apk";
	static final String ENTRY = "entry";
	private ViewTextBinding binding;
	private Future<?> loading;

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		setTheme(getIntent().getIntExtra("mainTheme", R.style.WhiteTheme));
		binding = ViewTextBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
		String apk = getIntent().getStringExtra(APK);
		String entry = getIntent().getStringExtra(ENTRY);
		loading = BackgroundWork.submit(this, () -> read(apk, entry), TextViewerActivity::show);
	}

	private static String read(String apk, String entry) {
		if (apk == null || entry == null) return null;
		try (ApkParser parser = ApkParser.create(new File(apk))) {
			byte[] bytes = parser.getFileData(entry);
			return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
		} catch (IOException | RuntimeException unavailable) {
			return null;
		}
	}

	private void show(String text) {
		if (text == null) binding.txtEdit.setText(R.string.text_unavailable);
		else binding.txtEdit.setText(text);
	}

	@Override protected void onDestroy() {
		loading.cancel(true);
		super.onDestroy();
	}

	@Override public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() != android.R.id.home) return super.onOptionsItemSelected(item);
		finish();
		return true;
	}
}
