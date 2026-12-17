package com.lrqibazc.apkexport.util;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import androidx.annotation.NonNull;
import com.lrqibazc.apkexport.R;

/** Screen metrics, system bar sizes, and animation scales. */
public final class ScreenUtil {

	private ScreenUtil() {
	}

	//██ 获取当前屏幕 dpi ██
	public static float getDensity(Activity a) {
		DisplayMetrics dm = new DisplayMetrics();
		a.getWindowManager().getDefaultDisplay().getMetrics(dm);
		return dm.density;
	}

	//██ 获取当前屏幕 dpi ██
	public static float getDensity(Context c) {
		DisplayMetrics dm = c.getResources().getDisplayMetrics();
		return dm.density;
	}

	/** Insets are local to the current window. The keyboard and side navigation are not bottom bars. */
	public static int getNavigationBarHeight(Activity activity) {
		if (Build.VERSION.SDK_INT >= 30) {
			return activity.getWindowManager().getCurrentWindowMetrics().getWindowInsets()
					.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars() | WindowInsets.Type.displayCutout()).bottom;
		}
		if (Build.VERSION.SDK_INT >= 23) {
			WindowInsets insets = activity.getWindow().getDecorView().getRootWindowInsets();
			if (insets != null) return insets.getStableInsetBottom();
		}
		if (Build.VERSION.SDK_INT >= 24 && activity.isInMultiWindowMode()) return 0;
		Display display = activity.getWindowManager().getDefaultDisplay();
		Point real = new Point();
		Point usable = new Point();
		display.getRealSize(real);
		display.getSize(usable);
		return Math.max(0, real.y - usable.y);
	}

	public static void setViewHeight(View view,int height) {
		ViewGroup.LayoutParams params = view.getLayoutParams();
		params.height = height;
		view.setLayoutParams(params);
	}

	public static int floatToIntBigZero(float f) {
		return (int) (f + 0.5); //正数
	}

	public static int getStatusBarHeight(Activity activity) {
		if (Build.VERSION.SDK_INT >= 30) {
			return activity.getWindowManager().getCurrentWindowMetrics().getWindowInsets()
					.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars() | WindowInsets.Type.displayCutout()).top;
		}
		View decor = activity.getWindow().getDecorView();
		if (Build.VERSION.SDK_INT >= 23) {
			WindowInsets insets = decor.getRootWindowInsets();
			if (insets != null) return insets.getStableInsetTop();
		}
		Rect visible = new Rect();
		decor.getWindowVisibleDisplayFrame(visible);
		int[] location = new int[2];
		decor.getLocationOnScreen(location);
		return Math.max(0, visible.top - location[1]);
	}

	//██ 获取屏幕真实高度 ██
	public static int getScreenRealHeight(Activity a) {
		WindowManager windowManager = (WindowManager) (a.getApplicationContext().getSystemService(Context.WINDOW_SERVICE));
		Display defaultDisplay = windowManager.getDefaultDisplay();
		Point point = new Point();
		defaultDisplay.getRealSize(point);
		return point.y;
	}

	//██ 获取屏幕真实宽度 ██
	public static int getScreenRealWidth(Activity a) {
		WindowManager windowManager = (WindowManager) (a.getApplicationContext().getSystemService(Context.WINDOW_SERVICE));
		Display defaultDisplay = windowManager.getDefaultDisplay();
		Point point = new Point();
		defaultDisplay.getRealSize(point);
		return point.x;
	}

	//██ 获取屏幕高度 ██ 能获取到分屏时的 高度
	public static int getScreenHeight1(Context c) {
		DisplayMetrics dm = c.getResources().getDisplayMetrics();
		return dm.heightPixels;
	}

	public static float getAnimatorDurationScale(Context context) {
		return Settings.Global.getFloat(context.getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f);
	}

	public static final boolean SDK_IS_GREATER_24 = Build.VERSION.SDK_INT >= 24;

	public static int getDrawerHeight(@NonNull Activity activity) {
		if (Build.VERSION.SDK_INT >= 30) {
			return activity.getWindowManager().getCurrentWindowMetrics().getBounds().height();
		}
		return isInMultiWindowMode(activity)
				? getScreenHeight1(activity) + getStatusBarHeight(activity) : getScreenRealHeight(activity);
	}

	/** 是否是小屏/分屏模式 */
	public static boolean isInMultiWindowMode(@NonNull Context context) {
		if (ROMUtils.isOppo()) {
			return isInMultiWindowModeCheckOppo(context);
		} else {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
				if (context instanceof Activity) {
					return ((Activity) context).isInMultiWindowMode();
				}
			}
			return false;
		}
	}

	public static boolean isInMultiWindowModeCheckOppo(@NonNull Context context) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			///获取App界面宽高
			WindowManager localWindowManager =
					(WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
			WindowMetrics currentWindowMetrics = localWindowManager.getCurrentWindowMetrics();
			int height = currentWindowMetrics.getBounds().height();
			int width = currentWindowMetrics.getBounds().width();
			///获取屏幕宽高
			int physicalHeight = context.getDisplay().getMode().getPhysicalHeight();
			int physicalWidth = context.getDisplay().getMode().getPhysicalWidth();
			return width != physicalWidth || height != physicalHeight;
		}
		return false;
	}
	/** OEM SearchView implementations may omit framework child IDs or change their types. */
	public static void styleSearch(android.widget.SearchView search) {
		Resources res = search.getResources();
		View field = search.findViewById(res.getIdentifier("search_src_text", "id", "android"));
		if (field instanceof android.widget.TextView) {
			android.widget.TextView text = (android.widget.TextView) field;
			text.setTextColor(0xff212121);
			text.setHintTextColor(0xff888888);
		}
		View clear = search.findViewById(res.getIdentifier("search_close_btn", "id", "android"));
		if (clear instanceof android.widget.ImageView) {
			((android.widget.ImageView) clear).setColorFilter(0xff888888);
		}
	}
}
