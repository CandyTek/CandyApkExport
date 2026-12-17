package com.lrqibazc.apkexport.ui.viewer;

import com.lrqibazc.apkexport.databinding.ActivityImgBinding;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import com.bm.library.PhotoView;
import com.jaredrummler.apkparser.ApkParser;
import com.lrqibazc.apkexport.R;

/**
 * Created by liuheng on 2015/6/21.
 */
public class ImageViewerActivity extends Activity {
	private ActivityImgBinding binding;
	private static final String TAG = ImageViewerActivity.class.getSimpleName();
	private PhotoView mPhotoView;
	private PackageInfo app;
	private boolean zipFile;
	private String path;
	private Bitmap bitmap;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		zipFile = getIntent().getBooleanExtra("zip",false);

		if (zipFile) {
			app = getIntent().getParcelableExtra("app");
			path = getIntent().getStringExtra("path");
		} else {
			path = getIntent().getStringExtra("path");
		}
		int theme = getIntent().getIntExtra("mainTheme",R.style.WhiteTheme);
		boolean isDarkMode = (theme == R.style.DarkMode01 || theme == R.style.DarkMode02);
		setTheme(theme);
		binding = ActivityImgBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		mPhotoView = binding.img1;
		if (isDarkMode) {
			mPhotoView.setBackgroundColor(0xff666666);
		}
		mPhotoView.enable();
		mPhotoView.enableRotate();

		if (path != null) {
			try {
				if (zipFile && app != null && app.applicationInfo != null) {
					try (ApkParser apk = ApkParser.create(app.applicationInfo)) {
						byte[] data = apk.getFileData(path);
						if (data != null) bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
					}
				} else if (!zipFile) {
					bitmap = BitmapFactory.decodeFile(path);
				}
			} catch (java.io.IOException | RuntimeException invalid) {
				Log.w(TAG, invalid.getClass().getSimpleName());
			}
		}
		if (bitmap == null) {
			Toast.makeText(this, R.string.picture_unavailable, Toast.LENGTH_SHORT).show();
			finish();
			return;
		}
		mPhotoView.setImageBitmap(bitmap);
	}

	//██ Act销毁时，应释放bitmap ██
	@Override
	protected void onDestroy() {
		if (bitmap != null && !bitmap.isRecycled()) {
			bitmap.recycle();
		}
		super.onDestroy();
	}
}
