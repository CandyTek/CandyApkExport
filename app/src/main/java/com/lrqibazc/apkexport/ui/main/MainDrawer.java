package com.lrqibazc.apkexport.ui.main;

import android.app.Dialog;
import android.view.Window;
import android.view.WindowManager;

import com.lrqibazc.apkexport.R;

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
		Window window = dialog.getWindow();
		WindowManager.LayoutParams params = window.getAttributes();
		params.height = height;
		window.setAttributes(params);
	}

	final void dismiss() {
		if (dialog != null) dialog.dismiss();
	}
}
