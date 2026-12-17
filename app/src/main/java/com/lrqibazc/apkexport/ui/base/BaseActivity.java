package com.lrqibazc.apkexport.ui.base;

import android.app.Activity;
import android.os.Bundle;
import android.view.Window;

public abstract class BaseActivity extends Activity {
	private static final String TAG = "BaseActivity";

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		requestWindowFeature(Window.FEATURE_OPTIONS_PANEL);
		super.onCreate(savedInstanceState);
	}
}
