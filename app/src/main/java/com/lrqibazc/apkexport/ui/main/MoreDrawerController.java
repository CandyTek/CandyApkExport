package com.lrqibazc.apkexport.ui.main;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.DrawerMoreBinding;

import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;
import android.app.Dialog;

/** Builds the navigation drawer of the main screen. */
final class MoreDrawerController extends MainDrawer {

	MoreDrawerController(MainActivity host) {
		super(host);
	}

	// 更多侧边栏 左边 Drawer
	@Override void bind(Dialog drawer) {
		DisplayMetrics dm = new DisplayMetrics();
		WindowManager windowMgr = (WindowManager) host.getSystemService(MainActivity.WINDOW_SERVICE);
		windowMgr.getDefaultDisplay().getRealMetrics(dm);
		int statusBarHeight = ScreenUtil.getStatusBarHeight(host);
		// 主题
		Window dialogWindow = drawer.getWindow();
		dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);//全屏显示
		dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);//全屏显示
		ThemeUtil.styleOverlayBars(dialogWindow, host.isWhiteTheme, host.isDarkMode);
		// 初始化视图
		DrawerMoreBinding views = DrawerMoreBinding.inflate(host.getLayoutInflater());
		RelativeLayout root = views.getRoot();
		views.drawerVersion.setText(host.getString(R.string.ui_drawer_version,
				com.lrqibazc.apkexport.BuildConfig.VERSION_NAME, com.lrqibazc.apkexport.BuildConfig.VERSION_CODE));
		// 仿状态栏view, 不同机型的状态栏高度不一样，要获取高度，再设置
		View mTvBlankStats = views.drawerStatusBar;
		ViewGroup.LayoutParams lpLikeStatusBar = mTvBlankStats.getLayoutParams();
		lpLikeStatusBar.height = statusBarHeight;
		mTvBlankStats.setLayoutParams(lpLikeStatusBar);
		if (Build.VERSION.SDK_INT >= 23 && host.isWhiteTheme && !host.isDarkMode) {
			mTvBlankStats.setBackgroundResource(R.color.drawer_status_light);
		}
		// 快速点击按钮，是否显示
		if (!host.isDispBtmRtFloatingBtn || host.isWatchDevice) {
			views.drawerBtnFastGo.setVisibility(View.VISIBLE);
		}
		views.displayMetrics.setVisibility(com.lrqibazc.apkexport.BuildConfig.DEBUG ? View.VISIBLE : View.GONE);
		// 把imageview 控件 去硬件加速
		int dialogWidth = (int) (dm.widthPixels * host.drawerHorWidth);
		ImageView mTopBgImgView = views.drawerBgImageV01;
		// 如果是黑夜模式 那么把图片 亮度降低
		if (host.isDarkMode) {
			ColorMatrix lumMatrix = new ColorMatrix();
			lumMatrix.setScale(0.7f,0.7f,0.7f,1);
			ColorMatrixColorFilter grayColorFilter;
			grayColorFilter = new ColorMatrixColorFilter(lumMatrix);
			mTopBgImgView.setColorFilter(grayColorFilter);
		}

		ViewGroup.LayoutParams lpTv;
		switch (host.strLeftDrawerTopPic) {
			case "colorBG1":
				lpTv = mTopBgImgView.getLayoutParams();
				if (dm.widthPixels > dm.heightPixels) {
					lpTv.height = (int) (dm.widthPixels * host.drawerHorWidth * 0.66618f); // 宽度
				} else {
					lpTv.height = (int) (dm.widthPixels * host.drawerWidth * 0.66618f);
				}
				mTopBgImgView.setLayoutParams(lpTv);
				mTopBgImgView.setBackgroundColor(ThemeUtil.getAttrColor(host,android.R.attr.colorPrimary));
				break;
			case "colorIMG1":
				mTopBgImgView.setBackgroundColor(ThemeUtil.getAttrColor(host,android.R.attr.colorPrimary));
				break;
			case "drawerNull1":
				mTopBgImgView.setVisibility(View.INVISIBLE);
				lpTv = mTopBgImgView.getLayoutParams();
				lpTv.height = statusBarHeight;
				mTopBgImgView.setLayoutParams(lpTv);
				break;
		}

		LinearLayout linOthers = views.linOthers;
		// 其他按钮显隐 更多操作
		Button leftDrawerBtnMore1 = views.leftDrawerBtnMore1;
		leftDrawerBtnMore1.setOnClickListener(
				v -> linOthers.setVisibility(linOthers.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));

		// 不同机型的状态栏高度不一样，要获取高度，然后更改这个view的高度
		// 夜间模式的话，要更改这个view仿状态栏条的 背景颜色

		// 因为是dialog仿drawer，所以dialog的动画受到速度乘数的影响
		// 所以这里要分别对这些速度乘数（获取系统设置里的窗口动画速度）做判断
		// 尽可能的把dialog动画速度还原成 1.0 倍时的速度 分别判断 0.75(1) 0.5 0.25
		if (host.animatorScale > 0.6f) {
			dialogWindow.setWindowAnimations(R.style.DrawerAnimationLeft);    // 添加进出动画
		} else if (host.animatorScale > 0.3f) {
			dialogWindow.setWindowAnimations(R.style.DrawerAnimationLeft_05);    // 添加进出动画
		} else {
			dialogWindow.setWindowAnimations(R.style.DrawerAnimationLeft_025);    // 添加进出动画
		}

		drawer.setContentView(root);
		dialogWindow.setGravity(51);
		WindowManager.LayoutParams lp = dialogWindow.getAttributes(); // 获取对话框当前的参数值

		if (dm.widthPixels > dm.heightPixels) {
			lp.width = dialogWidth; // 宽度，横屏下
		} else {
			lp.width = (int) (dm.widthPixels * host.drawerWidth);
		}

		// 设置项 抽屉背景图
		switch (host.strLeftDrawerTopPic) {
			case "colorBG1":
				break;
			case "drawerNull1":
				break;
			case "defIMG1":
			case "defIMG2":
				// Leave room for Settings and the other primary actions on short displays.
				int available = ScreenUtil.getDrawerHeight(host) - ScreenUtil.getNavigationBarHeight(host);
				mTopBgImgView.setMaxHeight(Math.max(statusBarHeight, available / 4));
				mTopBgImgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
				mTopBgImgView.setImageResource(R.drawable.bg_drawer3);
				break;
			case "colorIMG1":
			default:
				String picture = host.strLeftDrawerTopPic;
				int width = lp.width;
				host.executor.execute(() -> {
					Bitmap source = "colorIMG1".equals(picture)
							? BitmapFactory.decodeResource(host.getResources(), R.drawable.bg_drawer2)
							: BitmapFactory.decodeFile(picture);
					if (source == null || host.isActivityFinished) return;
					Bitmap scaled = BitmapUtil.resizeBitmap(source, Math.max(1, width));
					host.mHandler.post(() -> {
						if (!host.isActivityFinished && !host.isDestroyed()) {
							mTopBgImgView.setImageBitmap(scaled == null ? source : scaled);
						}
					});
				});
				break;
		}

		lp.height = ScreenUtil.getDrawerHeight(host);

		//lp.alpha = 9f; // 透明度
		dialogWindow.setAttributes(lp);
	}
}
