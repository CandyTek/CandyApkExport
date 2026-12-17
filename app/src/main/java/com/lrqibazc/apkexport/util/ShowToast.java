package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.widget.Toast;

import com.lrqibazc.apkexport.MyApplication;
import com.lrqibazc.apkexport.databinding.ToastWhitePieBinding;

/** All toast and custom view work is confined to the main thread and application context. */
public final class ShowToast {
	private static final Handler MAIN = new Handler(Looper.getMainLooper());
	private static Toast current;

	private ShowToast() {}

	public static void toast(String text) { toast(text, Toast.LENGTH_SHORT); }
	public static void toast(Context context, String text) { toast(text); }

	public static void toast(String text, int duration) {
		MAIN.post(() -> {
			int length = duration == Toast.LENGTH_LONG || duration > 2000 ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT;
			show(Toast.makeText(MyApplication.getInstance(), text, length), duration);
		});
	}

	public static void showWhiteToast(String text) {
		MAIN.post(() -> {
			Context app = MyApplication.getInstance();
			ToastWhitePieBinding view = ToastWhitePieBinding.inflate(LayoutInflater.from(app));
			view.toastMessage.setText(text);
			Toast toast = new Toast(app);
			toast.setView(view.getRoot());
			toast.setDuration(Toast.LENGTH_SHORT);
			show(toast, Toast.LENGTH_SHORT);
		});
	}

	private static void show(Toast toast, int duration) {
		if (current != null) current.cancel();
		current = toast;
		toast.show();
		MAIN.postDelayed(() -> {
			if (current != toast) return;
			if (duration > Toast.LENGTH_LONG) toast.cancel();
			current = null;
		}, duration > Toast.LENGTH_LONG ? duration : 4000);
	}
}
