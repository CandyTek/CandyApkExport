package com.lrqibazc.apkexport.view.pref;

import android.content.Context;
import android.preference.ListPreference;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;

public class MyListPreference extends ListPreference {
	// 自定义控件，添加一个textview widget，显示保存的值
	public MyListPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
		setWidgetLayoutResource(R.layout.pref_widget_edittext);
	}
	public MyListPreference(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		setWidgetLayoutResource(R.layout.pref_widget_edittext);
	}

	// 给 textview widget 赋值
	@Override
	protected void onBindView(View view) {
		super.onBindView(view);

		final TextView textView = view.findViewById(R.id.pref_widget);
		if (textView != null) {
			textView.setText(getEntries()[findIndexOfValue(getValue())]);
		}
	}
}
