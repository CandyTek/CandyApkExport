package com.lrqibazc.apkexport.ui.base;

import android.app.Activity;

public abstract class ImmersiveBaseActivity extends Activity {
	private static final String TAG = "BaseActivity";
	protected boolean firstWindowFocusChanged = true;

	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式
		if (firstWindowFocusChanged){
			firstWindowFocusChanged = false;
			onWindowFirstFocusChanged();
		}
	}

	public void onWindowFirstFocusChanged(){}
}
