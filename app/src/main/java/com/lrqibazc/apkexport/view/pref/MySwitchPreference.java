package com.lrqibazc.apkexport.view.pref;

import android.content.Context;
import android.content.res.TypedArray;
import android.preference.Preference;
import android.util.AttributeSet;
import android.view.View;
import android.widget.Switch;

import com.lrqibazc.apkexport.R;

public class MySwitchPreference extends Preference {
	private boolean defaultBoolean;
	private Switch switch1 = null;

	// 自定义控件，添加一个 switch widget，显示保存的值
	public MySwitchPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
		setWidgetLayoutResource(R.layout.pref_widget_swtich);
	}
	public MySwitchPreference(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		setWidgetLayoutResource(R.layout.pref_widget_swtich);
	}

	// 获取 key 的默认值
	@Override
	protected Object onGetDefaultValue(TypedArray a, int index) {
		defaultBoolean = a.getBoolean(index, false);
		return defaultBoolean;
	}

	// 给 switch widget 赋值
	@Override
	protected void onBindView(View view) {
		super.onBindView(view);

		switch1 = view.findViewById(R.id.pref_widget);
		if (switch1 != null) {
			switch1.setChecked(getPersistedBoolean(defaultBoolean));
		}
	}

	/**
	 * 暴露给外面的接口，当他们更改完值的时候，记得用此方法更新 switch 的状态
	 * 暂时找不到更好的方法，可以搞一个：当保存值改变时的监听事件，但是不知道怎么实现
	 * @param checked 状态
	 */
	public void changeBoolean(boolean checked) {
		if (switch1 != null) switch1.setChecked(checked);
	}
}
