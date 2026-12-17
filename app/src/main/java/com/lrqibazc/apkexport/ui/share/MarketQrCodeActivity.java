package com.lrqibazc.apkexport.ui.share;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.TextView;

import com.android.volley.RequestQueue;
import com.android.volley.TimeoutError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityMarketQrcodeBinding;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.ui.viewer.SourceViewerActivity;

public class MarketQrCodeActivity extends BaseActivity {
	private static final int OPEN_PAGE = 1;
	private ActivityMarketQrcodeBinding binding;
	private RequestQueue queue;
	private String pkg;

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		int theme = getIntent().getIntExtra("mainTheme", R.style.WhiteTheme);
		setTheme(theme);
		pkg = getIntent().getStringExtra("pkg");
		if (pkg == null || pkg.isEmpty()) {
			finish();
			return;
		}
		binding = ActivityMarketQrcodeBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
		setTitle(pkg);
		queue = Volley.newRequestQueue(getApplicationContext());
		binding.query.setOnClickListener(v -> {
			queue.cancelAll(this);
			query(Market.COOLAPK, binding.coolapk);
			query(Market.QQ, binding.qq);
			query(Market.WANDOUJIA, binding.wandoujia);
		});
		binding.openPage.setOnClickListener(v -> {
			queue.cancelAll(request -> request.getTag() == this
					&& request.getUrl().equals(Market.WANDOUJIA.url + pkg));
			binding.wandoujia.setText(null);
			startActivityForResult(new Intent(this, SourceViewerActivity.class)
					.putExtra("link", Market.WANDOUJIA.url + pkg)
					.putExtra("mainTheme", theme).putExtra("WebBrowser", true), OPEN_PAGE);
		});
	}

	private void query(Market market, TextView view) {
		show(view, market, getString(R.string.market_loading));
		StringRequest request = new StringRequest(market.url + pkg, page -> {
			String result = page == null || page.trim().isEmpty()
					? getString(R.string.market_empty) : formatVersion(market.version(page));
			show(view, market, result);
		}, error -> show(view, market, getString(error instanceof TimeoutError
				? R.string.market_timeout : R.string.market_error)));
		request.setTag(this);
		request.setShouldCache(false);
		queue.add(request);
	}

	private String formatVersion(String version) {
		return version == null || version.isEmpty() ? getString(R.string.market_missing)
				: getString(R.string.market_version, version);
	}

	private void show(TextView view, Market market, String result) {
		if (!isFinishing() && !isDestroyed()) {
			view.setText(getString(R.string.market_result, getString(market.label), result));
		}
	}

	@Override protected void onActivityResult(int request, int result, Intent data) {
		super.onActivityResult(request, result, data);
		if (request == OPEN_PAGE && binding != null) {
			show(binding.wandoujia, Market.WANDOUJIA, result == RESULT_OK && data != null
					? formatVersion(data.getStringExtra("done")) : getString(R.string.market_cancelled));
		}
	}

	@Override public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() != android.R.id.home) return super.onOptionsItemSelected(item);
		finish();
		return true;
	}

	@Override protected void onDestroy() {
		if (queue != null) {
			queue.cancelAll(this);
			queue.stop();
		}
		binding = null;
		super.onDestroy();
	}
}
