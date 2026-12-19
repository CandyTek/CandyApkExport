package com.lrqibazc.apkexport.ui.main;

import android.app.Dialog;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.ScreenUtil;

/** Each drawer owns its window and inflates its contents once per activity instance. */
abstract class MainDrawer {
	final MainActivity host;
	private Dialog dialog;

	MainDrawer(MainActivity host) {
		this.host = host;
	}

	abstract void bind(Dialog drawer);

	private Dialog window() {
		if (dialog == null) {
			dialog = new Dialog(host, host.isDarkMode ? R.style.Menutheme3_1 : R.style.Menutheme3);
			bind(dialog);
			reserveNavigationBar();
		}
		return dialog;
	}

	final void prepare(boolean open, boolean preload) {
		// A user may already have opened the drawer before the initial scan callback arrives.
		if (dialog != null) return;
		Dialog drawer = window();
		if (open || preload) drawer.show();
		if (preload && !open) drawer.hide();
	}

	final Dialog show() {
		Dialog drawer = window();
		drawer.show();
		return drawer;
	}

	final void resize(int height) {
		if (dialog == null) return;
		reserveNavigationBar();
		Window window = dialog.getWindow();
		WindowManager.LayoutParams params = window.getAttributes();
		params.height = height;
		window.setAttributes(params);
	}

	/** Clip the entire scrolling area above the system controls, including while the user is dragging. */
	private void reserveNavigationBar() {
		View content = dialog.findViewById(android.R.id.content);
		content.setPadding(content.getPaddingLeft(), content.getPaddingTop(), content.getPaddingRight(),
				ScreenUtil.getNavigationBarHeight(host));
	}

	final void dismiss() {
		if (dialog != null) dialog.dismiss();
	}
}
