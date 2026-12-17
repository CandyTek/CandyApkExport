package com.lrqibazc.apkexport.view.pref;

import com.lrqibazc.apkexport.databinding.PreferenceDialogEdittextBinding;

import com.lrqibazc.apkexport.util.ScreenUtil;

import com.lrqibazc.apkexport.ui.settings.SettingActivity;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.preference.EditTextPreference;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;

public class MyEditPreference extends EditTextPreference {
	private String mDefaulValue;
	private EditText et;

	// 自定义控件，添加一个textview widget，显示保存的值
	public MyEditPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
		setWidgetLayoutResource(R.layout.pref_widget_edittext);
	}
	public MyEditPreference(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		setWidgetLayoutResource(R.layout.pref_widget_edittext);
	}

	/**
	 * 更改 edittext 样式
	 * viewgound 不能动态设置margin，只有lin可以
	 * 不要直接设置backgound，直接设置的话 drawable的attr不使用主题属性
	 *
	 * @param view Dialog的View
	 */
	@Override
	protected void onBindDialogView(View view) {
		super.onBindDialogView(view);
		float dpi = ScreenUtil.getDensity(getContext());
		et = getEditText();
		if(et==null) return;
		et.setFocusable(true);
		et.setFocusableInTouchMode(true);
		et.setBackground(null);
		et.setGravity(Gravity.TOP);
		et.setPadding((int)(18*dpi),(int)(17*dpi),(int)(10*dpi),(int)(17*dpi));
		et.setTextSize(TypedValue.COMPLEX_UNIT_SP,16);
	}
	// 显示dialog后，要弹出输入法
	@Override
	protected void showDialog(Bundle state) {
		super.showDialog(state);
		if(et!=null) SettingActivity.showIME(et);
	}

	// 更换 Dialog 的layout文件，让他使用 material的风格
	@Override
	protected View onCreateDialogView() {
		LayoutInflater inflater = (LayoutInflater) getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
		return PreferenceDialogEdittextBinding.inflate(inflater).getRoot();
	}

	/**
	 * 只是重写，但是必要
	 * 原dialog界面layout文件里的id edittext_container是Android私有的，不能直接获取到
	 * 所以只能用别的id，用到此id的地方都重写一遍，还好只有一个地方有到
	 *
	 * @param dialogView 无
	 * @param editText 无
	 */
	@Override
	protected void onAddEditTextToDialogView(View dialogView, EditText editText) {
		ViewGroup container = PreferenceDialogEdittextBinding.bind(dialogView).edittextContainer;
		if (container != null) container.addView(editText, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
	}

	// 获取 key 的默认值
	@Override
	protected Object onGetDefaultValue(TypedArray a, int index) {
		mDefaulValue = (String) super.onGetDefaultValue(a, index);
		return mDefaulValue;
	}

	// 判断用户如果输入为空的话，就赋予默认值，以防程序出现小毛病
	@Override
	public void setText(String text) {
		super.setText(TextUtils.isEmpty(text) ? mDefaulValue : text);
	}

	// 给 textview widget 赋值
	@Override
	protected void onBindView(View view) {
		super.onBindView(view);

		final TextView textView = view.findViewById(R.id.pref_widget);
		if (textView != null) {
			textView.setText(TextUtils.isEmpty(getText()) ? getContext().getString(R.string.pref_default) : getText());
		}
	}

	// 重写 当dialog弹窗关闭时方法，把这方法做成监听事件，暴露给外边使用
	@Override
	protected void onDialogClosed(boolean positiveResult) {
		super.onDialogClosed(positiveResult);
		if(onDialogClosedListener!=null) onDialogClosedListener.onDialogClosed1(positiveResult);
	}

	// 监听 当dialog弹窗关闭时
	private onDialogClosedListener onDialogClosedListener;
	public interface onDialogClosedListener {void onDialogClosed1(boolean positiveResult);}
	public void setOnDialogClosedListener(onDialogClosedListener onDialogClosedListener) {this.onDialogClosedListener = onDialogClosedListener;}
}
