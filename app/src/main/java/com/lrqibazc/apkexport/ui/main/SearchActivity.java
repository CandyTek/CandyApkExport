package com.lrqibazc.apkexport.ui.main;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class SearchActivity extends Activity {
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		Intent intent = new Intent(this, MainActivity.class);
		intent.putExtra("OpenSearch", true);
		startActivity(intent);
		finish();
	}
}
