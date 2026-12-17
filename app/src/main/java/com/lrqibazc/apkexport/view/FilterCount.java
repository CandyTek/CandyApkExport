package com.lrqibazc.apkexport.view;

import android.app.Dialog;
import android.database.DataSetObserver;
import android.widget.Adapter;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;

/** Display the live result count only while the filter drawer is open. */
public final class FilterCount extends DataSetObserver {
	private final Adapter adapter;
	private final TextView label;

	private FilterCount(Adapter adapter, TextView label) {
		this.adapter = adapter;
		this.label = label;
	}

	public static void bind(Dialog drawer, Adapter adapter, TextView label) {
		FilterCount count = new FilterCount(adapter, label);
		drawer.setOnShowListener(dialog -> {
			adapter.registerDataSetObserver(count);
			count.onChanged();
		});
		drawer.setOnDismissListener(dialog -> adapter.unregisterDataSetObserver(count));
		count.onChanged();
	}

	@Override public void onChanged() {
		label.setText(label.getResources().getString(R.string.filter_label_number, adapter.getCount()));
	}

	@Override public void onInvalidated() {
		onChanged();
	}
}
