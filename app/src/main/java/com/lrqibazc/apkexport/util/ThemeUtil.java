package com.lrqibazc.apkexport.util;

import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Menu;
import android.view.View;
import android.view.Window;
import com.lrqibazc.apkexport.R;
import java.lang.reflect.Method;
import java.util.Arrays;

/** Applies app themes and system bar styling to screens. */
public final class ThemeUtil {
	private ThemeUtil() {
	}

	/** Overflow icons are optional. Leave the standard menu titles and actions intact on restricted ROMs. */
	public static void setIconEnable(Menu menu) {
		if (menu != null && "MenuBuilder".equals(menu.getClass().getSimpleName())) {
			tryEnableIcons(menu);
		}
	}

	static boolean tryEnableIcons(Object menu) {
		try {
			Method method = menu.getClass().getDeclaredMethod("setOptionalIconsVisible", boolean.class);
			method.setAccessible(true);
			method.invoke(menu, true);
			return true;
		} catch (ReflectiveOperationException | SecurityException | LinkageError unsupported) {
			return false;
		}
	}

	// 获取主题颜色值
	public static int getAttrColor(Context c,int a) {
		TypedValue typedValue = new TypedValue();
		if (c.getTheme().resolveAttribute(a,typedValue,true)) {
			return typedValue.data;
		} else {
			return Color.TRANSPARENT;
		}
	}

	/**
	 * String[] 转int[]
	 */
	public static int[] StringToIntArray(String[] arr) {
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
			return Arrays.stream(arr).mapToInt(Integer::parseInt).toArray();
		} else {
			int sizeTemp = arr.length;
			int[] array = new int[sizeTemp];
			for (int i = 0;i < sizeTemp;i++) {
				array[i] = Integer.parseInt(arr[i]);
			}
			return array;
		}
	}

	public static void setMDThemeUI(Activity a,boolean whiteTheme,boolean mIsDarkMode1
			,boolean mIsTransTopBar,boolean mIsTransTopBarAll,boolean mIsTransNavBar
			,boolean mIsDispMainTitleShadow,boolean mIsUseMDStatusBar) {
		Window window = a.getWindow();
		ActionBar actionBar = a.getActionBar();

		if (mIsTransTopBar) { //█ 是 透明顶栏
			// 设置透明状态栏 及 透明标题栏
			int colorActionBar; //Actionbar是分为上下两栏显示的，上面的代码只能设置顶部actionbar的背景色，要把其中一栏设置为全透明
			if (mIsTransTopBarAll && (whiteTheme || mIsDarkMode1)) {
				colorActionBar = 0x00000000;
			} else {
				colorActionBar = Color.parseColor("#A9" + ColorUtil.color2HexRGB(getAttrColor(a,android.R.attr.colorPrimary),false));
			}
			if (actionBar!=null) {
				actionBar.setBackgroundDrawable(new ColorDrawable(colorActionBar));
				actionBar.setSplitBackgroundDrawable(new ColorDrawable(0x00000000));
				// ActionBar阴影处理
				actionBar.setElevation(0);
			}
			window.setStatusBarColor(colorActionBar);
			if (!mIsDispMainTitleShadow && colorActionBar != 0x00000000) {
				a.findViewById(R.id.actionBarShadows).setVisibility(View.VISIBLE);
			}
		} else if (mIsUseMDStatusBar) {
			window.setStatusBarColor(ColorUtil.darken(getAttrColor(a,android.R.attr.colorPrimary),10));
		}

		int flags = barIconFlags(whiteTheme, mIsDarkMode1);
		if (mIsTransNavBar) {
			flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
			window.setNavigationBarColor(0x00000000);
		} else if (mIsTransTopBar) {
			flags |= View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
		}
		window.getDecorView().setSystemUiVisibility(flags);
	}

	private static int barIconFlags(boolean whiteTheme, boolean darkMode) {
		if (darkMode) return 0;
		return lightNavigationFlag() | (whiteTheme ? lightStatusFlag() : 0);
	}

	public static void styleOverlayBars(Window window, boolean whiteTheme, boolean darkMode) {
		window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				| View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
				| barIconFlags(whiteTheme, darkMode));
	}

	public static int getListItemStyle(int i) {
		switch (i) {
			case 100001:
				return R.layout.appitem_default;
			case 100021:
				return R.layout.appitem_cl_orange;
			case 100051:
				return R.layout.appitem_pure1_ir;
			case 100221:
				return R.layout.appitem_pure2_ir;
			case 120061:
				return R.layout.appitem_color1_ir;
			case 120071:
				return R.layout.appitem_color2_ir;
			case 100081:
				return R.layout.appitem_card1_ir;
			case 120091:
				return R.layout.appitem_card2_ir;
			case 120101:
				return R.layout.appitem_card3_ir;
			case 100111:
				return R.layout.appitem_card4_ir;
			case 100121:
				return R.layout.appitem_card5_ir;
			case 100201:
				return R.layout.appitem_card6_ir;
			case 120241:
				return R.layout.appitem_card7_ir;
			case 100211:
				return R.layout.appitem_card8_ir;
			case 100131:
				return R.layout.appitem_more01;
			case 100191:
				return R.layout.appitem_more02;
			case 100231:
				return R.layout.appitem_card9;
			case 200141:
				return R.layout.appitem_list01_ir;
			case 200151:
				return R.layout.appitem_list02_ir;
			case 200161:
				return R.layout.appitem_list03_ir;
			case 200171:
				return R.layout.appitem_list04_ir;
			case 200181:
				return R.layout.appitem_list05_ir;
			case 200231:
				return R.layout.appitem_list06_ir;
			case 999999:
				return R.layout.appitem_accessibility;
			default:
				return R.layout.appitem_wear01_ir;
		}
	}

	public static void setSettingActivityUIDetail(Activity c,int theme) {
		//||theme ==R.style.WhiteTheme
		if (!(theme == R.style.DarkMode01 || theme == R.style.DarkMode02 || theme == R.style.WhiteTheme)) {
			c.getWindow().getDecorView().setBackgroundColor(ColorUtil.getLighten50(getAttrColor(c,android.R.attr.colorAccent)));
		}
		setUIDetail(c,theme);
	}

	public static boolean setUIDetail(Activity c,int theme) {
		boolean whiteTheme = theme == R.style.WhiteTheme;
		boolean mIsDarkMode1 = (theme == R.style.DarkMode01 || theme == R.style.DarkMode02);
		boolean mIsTransNavBar = SettingUtil.transparentNavigation();            // 是否 开启导航栏透明
		if (mIsTransNavBar) {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && c.isInMultiWindowMode()) {
				mIsTransNavBar = false;
			}
		}
		boolean mIsTransTopBar = SettingUtil.transparentTopBar(true);            // 是否 开启标题栏透明
		boolean mIsTransTopBarAll = SettingUtil.fullyTransparentTopBar();        // 是否 开启标题栏全透明
		if (mIsTransTopBarAll) {
			mIsTransTopBar = true;
		}
		boolean mIsDispMainTitleShadow = SettingUtil.showTitleShadow();// 是否 显示标题栏的阴影
		boolean mIsStatusDark = SettingUtil.darkStatusBar();// 是否
		//c.getActionBar().isHideOnContentScrollEnabled()

		setMDThemeUI(c,whiteTheme,mIsDarkMode1,mIsTransTopBar,mIsTransTopBarAll,mIsTransNavBar,mIsDispMainTitleShadow,mIsStatusDark);
		return mIsTransNavBar || mIsTransTopBar;
	}

	public static void setMDTheme(Activity activity) {
		boolean isTransNavBar = SettingUtil.isTransNavBar;            // 是否 开启导航栏透明，还要判断是否开启了分屏模式
		if (isTransNavBar && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInMultiWindowMode()) {
			isTransNavBar = false;
		}
		setMDThemeUI(activity,SettingUtil.isWhiteTheme,SettingUtil.isDarkMode,SettingUtil.isTransTopBar,SettingUtil.isTransTopBarAll
				,isTransNavBar,SettingUtil.isDispTopBarShadows,SettingUtil.isStatusBarDark);
	}

	/**
	 * 设置沉浸方法 没有标题栏
	 *
	 * @param c
	 */
	public static void setMDThemeNoActionBar(Activity c) {
		boolean darkMode1 = SettingUtil.isDarkMode;
		c.getActionBar().hide();
		Window window = c.getWindow();
		window.setStatusBarColor(0x00000000);
		window.setNavigationBarColor(0x00000000);
		if (SettingUtil.isTransNavBar) {//█ 是 透明导航栏
			if (darkMode1) {
				window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
			} else {
				window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
						| ThemeUtil.lightStatusFlag()
						| ThemeUtil.lightNavigationFlag());
			}
		} else {//█ 不 透明导航栏
			if (darkMode1) {
				window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
			} else {
				window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
						| ThemeUtil.lightStatusFlag()
						| ThemeUtil.lightNavigationFlag());
			}
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			window.setNavigationBarContrastEnforced(false);
		}
	}

	/**
	 * 设置 ActionBar Home 向上导航，并更改成 X 形状
	 */
	public static void setActionBarHomeIndicatorClose(Activity a) {
		ActionBar actionBar = a.getActionBar();
		actionBar.setDisplayHomeAsUpEnabled(true);
		actionBar.setHomeAsUpIndicator(R.drawable.ic_close_24);
	}

	/**
	 * 设置 ActionBar Home 向上导航
	 */
	public static void setActionBarHomeIndicator(Activity a) {
		if (a.getActionBar()!=null) {
			a.getActionBar().setDisplayHomeAsUpEnabled(true);
		}
	}

	/**
	 * 快捷设置滑动隐藏标题栏
	 * 注意一下 Activity 有没有ActionBar，没有就需要变通一下
	 *
	 * @param i 两个参数：0 的在setTheme 前面 1 在setTheme 后面
	 */
	public static void setScrollHide(Activity a,int i) {
		if (SettingUtil.isScrollHideActionbar) {
			if (i == 0) {
				a.getWindow().requestFeature(Window.FEATURE_ACTION_BAR_OVERLAY);
			} else {
				a.getActionBar().setHideOnContentScrollEnabled(true);
			}
		}
	}
	public static int lightNavigationFlag() {
		return Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0;
	}

	public static int lightStatusFlag() {
		return Build.VERSION.SDK_INT >= 23 ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0;
	}
}
