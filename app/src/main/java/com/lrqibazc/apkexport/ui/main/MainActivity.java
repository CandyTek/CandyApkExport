package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.util.BackgroundWork;

import java.util.Collections;
import com.lrqibazc.apkexport.util.ApkBundle;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.DialogUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.common.Global;
import com.lrqibazc.apkexport.data.DatabaseHelper;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.model.DeviceItem;
import com.lrqibazc.apkexport.transfer.FileReceiveActivity;
import com.lrqibazc.apkexport.transfer.PreparedSendActivity;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.ui.detail.AppActivitiesActivity;
import com.lrqibazc.apkexport.ui.detail.AppDetailActivity;
import com.lrqibazc.apkexport.ui.detail.GoogleAppsActivity;
import com.lrqibazc.apkexport.ui.settings.CustomNameActivity;
import com.lrqibazc.apkexport.ui.settings.SettingActivity;
import com.lrqibazc.apkexport.ui.share.ApkShareActivity;
import com.lrqibazc.apkexport.ui.share.MarketQrCodeActivity;
import com.lrqibazc.apkexport.ui.viewer.FileExplorerActivity;
import com.lrqibazc.apkexport.ui.viewer.ImageViewerActivity;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.app.ActionBar;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.UiModeManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.SearchView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lrqibazc.apkexport.R;
import com.rc.updater.Updater;
import com.lrqibazc.apkexport.databinding.ViewHeaderBinding;
import com.lrqibazc.apkexport.view.RowSelection;
import com.lrqibazc.apkexport.databinding.ActivityAmainBinding;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ShowToast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


/**
 * <p>{@link R.layout#activity_amain}			主界面
 * <p>{@link R.layout#appitem_default}			列表条目样式
 * <p>{@link R.layout#drawer_more}				左边抽屉
 * <p>{@link R.layout#drawer_sort}				右边抽屉
 * <p>{@link R.layout#bottomsheet_click_menu}	点击菜单
 * <p>{@link R.layout#bottomsheet_more}		更多菜单
 */
public class MainActivity extends BaseActivity {
	final SortDrawerController sortDrawer = new SortDrawerController(this);
	final MoreDrawerController moreDrawer = new MoreDrawerController(this);
	final AppMenuSheets menuSheets = new AppMenuSheets(this);
	final AppIconExporter iconExporter = new AppIconExporter(this);
	private final AppFreezer freezer = new AppFreezer(this);
	final StorageInfoLoader storageInfo = new StorageInfoLoader(this);
	final AppSearchController search = new AppSearchController(this);
	RowSelection selection;


	private static final int SEND_TASK_DONE_COPY_PKG = 15;
	static final int SEND_OPEN_DRAWER_SORT = 3;
	private static final int SEND_SNACKBAR_DISSMISS_ANIM = 16;
	private static final int SEND_SNACKBAR_DISSMISS = 17;
	static final int SEND_BREVENT_NOT_AVAILABLE = 20;

	private static final int RESULT_CODE_SEL_LISTITEM_ACTIVITY = 1;
	private static final int RESULT_CODE_CUSTOM_ACTIVITY_SHARE = 101;
	static final int RESULT_CODE_CUSTOM_ACTIVITY_CLICKMENU = 102;
	static final int RESULT_CODE_CUSTOM_ACTIVITY_MOREMENU = 103;
	private static final int RESULT_CODE_NEED_RESTART = 888;
	private static final int RESULT_CODE_FASTSEND_GET_DEVICE = 1001;

	private boolean shouldExitApp = false;

	boolean isIconCached = false;        // 设置项 是否 开启图标缓存
	int defSortValue;                    // 设置项 软件开始时的排序，999为记住上次
	int saveSortValue;                    // 设置项 已记住的排序
	boolean isDispAppIcon;                // 设置项 是否 显示应用图标
	String strLeftDrawerTopPic;            // 设置项 左侧边栏顶部的 背景图片 文本
	boolean isSysSuptIcon;                // 设置项 是否 不使用系统报告的图标
	boolean isUseIconThemePkg;            // 设置项 是否 显示图标包
	private boolean isSaveLastGoDirectly;        // 设置项 是否 记住上次点击直达
	String apkFileNameRule;                // 设置项 导出文件名的组合规则
	private String apkShareNameRule;            // 设置项 分享文件名的组合规则
	private String multiAppTextInfosRule;        // 设置项 详细文本的组合规则
	boolean isOpenFirstApp;                // 设置项 是否 软件第一次打开
	boolean isDispBtmRtFloatingBtn;        // 设置项 是否 显示右下角悬浮按钮
	String iconThemePkgName;            // 设置项 用了哪个图标包
	private boolean isAutoOpenSortDrawer;        // 设置项 是否 自动打开排序侧栏
	private boolean isAutoOpenMoreDrawer;        // 设置项 是否 自动打开更多侧栏
	private boolean isFrozenAppApiHeiYu;        // 设置项 是否 冻结Api 为黑阈
	private boolean isFrozenAppIconGray;        // 设置项 是否 冻结的应用 图标为灰色
	boolean isUseShareCustomName;        // 设置项 是否 自定义分享文件名
	private boolean isFastOpenDrawer;            // 设置项 是否

	final boolean isWhiteTheme = SettingUtil.isWhiteTheme;
	String bkFolderPath = SettingUtil.bkFolderPath;    // 设置项 导出文件夹路径
	boolean isDarkMode = SettingUtil.isDarkMode;// 设置项 是否 夜间模式
	// 设置项 是否 导航栏全透明  如果当前为分屏模式，就取消透明导航栏。分屏模式时系统不会给导航栏染成透明色的
	boolean isTransNavBar = SettingUtil.isTransNavBar && !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode());
	private boolean isTransTopBar = SettingUtil.isTransTopBar;                    // 设置项 是否 标题栏半透明
	private boolean isDispMainActionBarShadow = SettingUtil.isDispTopBarShadows;// 设置项 是否 显示标题栏阴影

	float drawerWidth;                    // 设置项 抽屉的宽度百分比
	float drawerHorWidth;                // 设置项 横屏时抽屉的宽度百分比
	String mainBgColor;                    // 设置项 主界面 背景颜色值
	float mainBgColorMDThemeValue;        // 设置项 主界面 背景主题色 明暗值
	int mainBackgroundMode;                // 设置项 主界面 背景类型
	String strMainBgPic;                // 设置项 主界面背景图片
	private int xmlViewerParserMode;            // 设置项 Xml 解析模式
	int bottomSheetRadiusSize;            // 设置项 点击功能栏的 圆角值
	private boolean isOptimizeAccessibility = SettingUtil.isOptimizeAccessibility;    // 设置项 是否 视听无障碍 优化

	// 设置项_变量

	// 多选全选，连选，反选，优化，不要让软件每次选择都去执行那一个方法

	List<AppInfo> mListAppInfo;                    // 主要的应用数据都在这个列表里面，包括名称、图标等
	String selectedPackageName;                            // 点击选中的 包名
	String selectedLabel;                        // 点击选中的 应用名
	private boolean updateCheckStarted;
	private boolean isFirstWindowFocusChanged = true;    // 第一次 运行 Focus方法                        // 点击功能栏 当前页，菜单翻页功能        // 暂时没用 弹出菜单需 增多一行，                // 侧边栏排序 顺序 逆序
	boolean isWebpCache;                        // 是否 WEBP 缓存图标
	int cacheIconCLevel;                        // 缓存JPG的 压缩等级
	int cacheIconWHValue;                        // 缓存图标 尺寸大小，192或144
	boolean isWatchDevice = false;                // 当前是否为手表设备
	boolean isBeingBackUp = false;                // 是否正在备份
	private int myMainTheme = SettingUtil.mainTheme;    // 当前主题 R.style.xxx
	int mFastClickGo;                            // 点击直达
	private String packageToRecheck;
	int selectedPosition;                    // 在列表上点击的实际位置 (表头-1)
	boolean mIsIconLoadDone = false;            // 图标加载 是否完成
	boolean mIsMoreInfosLoadDone = false;        // 是否完成

	private StringBuffer multiCopyPkgStr;                // 多选 导出信息
	private StringBuilder copyPkgDoneText;                // 多选 批量复制包名

	boolean isAutoOpenSearchView = false;        // 打开软件时 显示搜索框
	boolean isFastGoAppMarket = false;            // 是否 直接转到...应用市场
	String strFastGoAppMarket;                    // 功能 直接转到...应用市场
	boolean isFastGoApkShare = false;            // 是否 直接转到...分享
	String mStrFastApkShare;                    // 功能 直接转到...分享
	/**
	 * 因为要实现点击提交按钮 后直接点击第一项的功能，他与另一个功能 点击列表项响应提交产生了一点冲突
	 * 导致每点击列表一次，就会提交搜索，一提交搜索就只点击第一项。结果是不管点击列表哪一个都会点击第一项
	 * 若要两全齐美，应该区分逻辑submit 与 输入法提交。所以下面这个bool变量是用来区分submit的
	 */
	boolean isClickItemSubmit = false;            //
	// 加一个判断，编辑完搜索内容后，如果输入法里未点提交按钮，则第一次点击列表就提交，压下输入法
	boolean isNowIsInputSearchText = true;
	volatile boolean isActivityFinished;
	float animatorScale = 1f;
	PackageManager pm;

	MainAppAdapter appAdapter;
	// 这里有一个坑，这里不能直接等于new...不然执行 ReCreate的时候就会崩溃
	DatabaseHelper helper;            // 锁线程相关的东西，只允许单独访问
	@NonNull
	final ExecutorService executor = Executors.newSingleThreadExecutor();
	ActivityAmainBinding binding;

	//████████████████████████████████████████████████
	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		float dpi = getDensity();
		pm = getPackageManager();
		helper = new DatabaseHelper(this);
		if (getIntent() != null) {
			isAutoOpenSearchView = getIntent().getBooleanExtra("OpenSearch",false);
		}
		// 是否
		// 获取 当前主题
		initPref();

		// 是否 MD风格 状态栏变暗
		boolean isStatusBarMDDark = SettingUtil.darkStatusBar();
		// 是否 搜索结果包括 包名
		boolean isSearchInclubePkg = SettingUtil.searchPackageNames();
		// 是否 夜间模式图标变暗
		boolean isIconGreyDark = SettingUtil.dimDarkIcons();
		// 是否 开启标题栏全透明
		boolean isTransTopBarAll = SettingUtil.fullyTransparentTopBar();
		if (isTransTopBarAll) {
			isTransTopBar = true;
		}
		// 是否 减少ListItem 的阴影
		boolean isItemDispShadow = SettingUtil.reduceRowShadow();
		// 是否 开启 图标缓存规则
		int iconCacheMode = SettingUtil.iconCacheMode();
		// 获取 自定义 Item样式
		int itemStyleMode = SettingUtil.itemStyle();
		// 获取 Item的圆角值大小
		// 无障碍优化，要改一些东西
		if (isOptimizeAccessibility) {
			itemStyleMode = 999999;
			strLeftDrawerTopPic = "drawerNull1";
			isDispAppIcon = false;
		}

		// 设置项 进行一些简单计算
		isWebpCache = (iconCacheMode / 1000) == 1;            // 图标缓存规则 格式
		cacheIconCLevel = iconCacheMode % 100;                // 图标缓存规则 压缩等级
		int tempIconSize = (iconCacheMode % 1000) / 100;    // 图标缓存规则 大小
		if (cacheIconCLevel == 0) {
			cacheIconCLevel = 100;        // 图标缓存规则 压缩等级
		}
		switch (tempIconSize) {
			case 9:
				cacheIconWHValue = 192;
				break;
			case 8:
				cacheIconWHValue = 144;
				break;
			case 7:
				cacheIconWHValue = 120;
				break;
			case 6:
				cacheIconWHValue = 96;
				break;
		}
		isUseIconThemePkg = !iconThemePkgName.isEmpty();    // 图标包 下面为判断 手表
		UiModeManager uiModeManager = (UiModeManager) getSystemService(UI_MODE_SERVICE);
		isWatchDevice = uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_WATCH;

		if (!isDarkMode) {
			isIconGreyDark = false;                // 图标变暗
		}
		// 设置项 条目的圆角
		boolean legacyRadius = Build.VERSION.SDK_INT < Build.VERSION_CODES.M;
		int itemRadiusSize = itemStyleMode > 110000 ? -1
				: SettingUtil.itemRadius(legacyRadius ? (int) (4 * dpi) : -1);
		if (legacyRadius) itemRadiusSize = Math.max(0, itemRadiusSize);
		setTheme(myMainTheme);                                // 以上只占用10ms
		// 处理滑动隐藏标题栏
		ThemeUtil.setScrollHide(this,0);
		binding = ActivityAmainBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		// 以上只占用70ms
		ThemeUtil.setScrollHide(this,1);

		ThemeUtil.setMDThemeUI(MainActivity.this,isWhiteTheme,isDarkMode,isTransTopBar,isTransTopBarAll,isTransNavBar,isDispMainActionBarShadow,
				isStatusBarMDDark);
		ActionBar actionBar = getActionBar();
		// 手表应用适配
		if (!isWatchDevice) {
			actionBar.setDisplayHomeAsUpEnabled(true);
			actionBar.setHomeAsUpIndicator(R.drawable.ic_baseline_menu_open_24);
			actionBar.setHomeActionContentDescription(R.string.open_drawer);
			actionBar.setTitle(R.string.apps_title);
		}
		if (isDispMainActionBarShadow) {
			actionBar.setElevation(0);
		}
		// 设置项 列表条目 风格
		int listItemStyleValue = ThemeUtil.getListItemStyle(isWatchDevice ? 900001 : itemStyleMode);
		if (isItemDispShadow && itemStyleMode > 200000) {
			isItemDispShadow = false;    // 列表Item样式就没要去阴影了
		}
		binding.btnBottomBarMore.setOnClickListener((v) -> menuSheets.showBatchMenu());
		binding.btnBottomBarQrcode.setOnClickListener((v) -> bottomBarQrCodeBtn());
		binding.btnBottomBarShare.setOnClickListener((v) -> multiBtnShare());
		binding.btnBottomBarFileSend.setOnClickListener((v) -> multiBtnSend());
		mListAppInfo = new ArrayList<>();
		selection = new RowSelection(binding.listviewApp, active -> {
			binding.btnFloatingBackUp.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
			binding.btnFloatingFastGo.setVisibility(!active && isDispBtmRtFloatingBtn ? View.VISIBLE : View.INVISIBLE);
			binding.linMultiFeatureBottomBar.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
		});
		appAdapter = new MainAppAdapter(this,mListAppInfo,isDispAppIcon,listItemStyleValue,
				isItemDispShadow,itemRadiusSize,isIconGreyDark,isSearchInclubePkg,isFrozenAppIconGray,iconExporter,
				binding.listviewApp,
				selection);
		// ListView header 和 footer 设置高度
		final LayoutInflater inflater = LayoutInflater.from(this);
		ViewHeaderBinding header = ViewHeaderBinding.inflate(inflater);
		int mTopInvisibleHeight = ScreenUtil.getStatusBarHeight(this) + getResources().getDimensionPixelOffset(
				R.dimen.actionbarSize);// 标题栏加上状态栏的高度
		if (isWatchDevice) {// 因为有些手表设备为圆形屏幕，懒的用recycleview 的话，只能用这种笨方法
			ScreenUtil.setViewHeight(header.mainHeaderSpace1,ScreenUtil.getScreenRealHeight(this) / 2);
		}
		if (isTransTopBar || isTransNavBar) {
			ScreenUtil.setViewHeight(binding.topBarSpace,mTopInvisibleHeight);
		}
		binding.listviewApp.addHeaderView(header.getRoot(), null, false);
		storageInfo.attach(binding.listviewApp, isWatchDevice);
		binding.listviewApp.setAdapter(appAdapter);
		binding.listviewApp.setTextFilterEnabled(true);
		//多选模式相关
		binding.listviewApp.setMultiChoiceModeListener(selection);

		if (isDarkMode) {
			binding.linMultiFeatureBottomBar.setBackground(getDrawable(R.drawable.bottom_bar_night));
		}
		if (isTransNavBar) {
			ScreenUtil.setViewHeight(binding.mainBlankSpace1,(int) (28 * dpi + ScreenUtil.getNavigationBarHeight(this)));
		}    // 更改 悬浮按钮位置的
		// 是否显示右下角按钮
		if (isDispBtmRtFloatingBtn && !isWatchDevice) {
			binding.btnFloatingFastGo.setVisibility(View.VISIBLE);
			binding.btnFloatingFastGo.setOnClickListener(view -> fastClickGo());
		}
		binding.listviewApp.setOnKeyListener((view, key, event) -> {
			if (key != android.view.KeyEvent.KEYCODE_SPACE) return false;
			int position = binding.listviewApp.getSelectedItemPosition();
			int row = position - binding.listviewApp.getHeaderViewsCount();
			if (row < 0 || row >= appAdapter.getCount()) return false;
			if (event.getAction() == android.view.KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
				binding.listviewApp.setItemChecked(position, !binding.listviewApp.isItemChecked(position));
			}
			return true;
		});
		binding.listviewApp.setOnItemClickListener((adapterView,view,position,arg3) -> {
			// ListView列表_点击事件
			int row = position - binding.listviewApp.getHeaderViewsCount();
			if (row < 0 || row >= appAdapter.getCount()) return;
			selectedPosition = row;
			//获取文本 包名，应用名，点击的位置
			selectedPackageName = appAdapter.mListAppInfo.get(selectedPosition).getPkgName();
			selectedLabel = appAdapter.mListAppInfo.get(selectedPosition).getLabel();
			// 点击item就当成是 搜索栏的提交，主要是把输入法按下去，不要再反复弹起
			if (!isWatchDevice && menuItem.isActionViewExpanded()) {
				if (TextUtils.isEmpty(searchView.getQuery())) {
					menuItem.collapseActionView();
					searchView.clearFocus();
				} else {
					if (isNowIsInputSearchText) {
						isClickItemSubmit = true;
						searchView.setQuery(searchView.getQuery(),true);
					}
				}
			}
			dispatchQuickAction();
		});
		if (isSaveLastGoDirectly) {
			ShowToast.showWhiteToast(getString(R.string.tap_label, getResources().getStringArray(R.array.fastClick)[mFastClickGo]));
		}
		new AppScan(this).start();
	}

	private void initPref() {
		// 获取 Xml 解析模式
		xmlViewerParserMode = SettingUtil.xmlParserMode();
		// 是否 显示应用图标
		isDispAppIcon = SettingUtil.showAppIcons();
		// 是否
		isFrozenAppApiHeiYu = SettingUtil.useBrevent();
		// 是否
		isUseShareCustomName = SettingUtil.customShareName();
		isFastOpenDrawer = SettingUtil.preloadDrawers();
		// 是否 使用系统报告的图标
		isSysSuptIcon = SettingUtil.useOriginalIcons();
		// 是否 自动打开右侧栏
		isAutoOpenSortDrawer = SettingUtil.openSortDrawer();
		// 是否 自动打开左侧栏
		isAutoOpenMoreDrawer = SettingUtil.openMoreDrawer();
		// 是否 开启图标缓存
		isIconCached = SettingUtil.cacheIcons();
		// 是否 保存 点击直达状态
		isSaveLastGoDirectly = SettingUtil.rememberQuickAction();
		mFastClickGo = isSaveLastGoDirectly ? SettingUtil.savedQuickAction() : 0;
		// 是否 显示右下角按钮
		isDispBtmRtFloatingBtn = SettingUtil.showFloatingButton();
		// 获取 点击功能栏 顶部圆角大小
		bottomSheetRadiusSize = SettingUtil.sheetRadius();
		// 获取 自动夜间模式的 规则
		// 获取 默认打开排序
		defSortValue = SettingUtil.openSort();
		// 获取 上次排序状态
		saveSortValue = SettingUtil.savedSort();
		// 是否 记住上次筛选
		// 获取 上次筛选状态
		// 是否 打开失败就 解冻打开
		// 是否 冻结的APP 图标变灰
		isFrozenAppIconGray = SettingUtil.grayFrozenIcons();
		// 获取 图标包
		iconThemePkgName = SettingUtil.iconPack();
		// 获取 主界面背景颜色
		mainBgColor = SettingUtil.backgroundColor();
		// 获取 主界面主题色
		mainBgColorMDThemeValue = SettingUtil.backgroundLevel();
		// 获取 主界面 背景模式
		mainBackgroundMode = SettingUtil.backgroundMode();
		// 获取 主界面背景图片
		strMainBgPic = SettingUtil.backgroundImage();
		// 获取 导出文件名规则
		apkFileNameRule = SettingUtil.apkFileName();
		// 获取 分享文件名规则
		apkShareNameRule = SettingUtil.shareFileName();
		// 获取 详细文本TXT规则
		multiAppTextInfosRule = SettingUtil.textFileName();
		// 获取 抽屉顶部的背景模式, 这是beta5版本
		strLeftDrawerTopPic = SettingUtil.drawerImage();
		// 获取 抽屉宽度 适配竖屏
		drawerWidth = SettingUtil.drawerWidth(false);
		// 获取 抽屉宽度 适配横屏
		drawerHorWidth = SettingUtil.drawerWidth(true);
		// 是否 第一次打开  这是beta5版本
		isOpenFirstApp = SettingUtil.isFirstLaunch();
	}

	//████████████████████████████████████████████████

	//██ 视图初始化完成后 ██ 建议在这里做，主线程快一些
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus && !updateCheckStarted && SettingUtil.privacyAccepted()) {
			updateCheckStarted = true;
			Updater.auto(this);
		}
		if (isFirstWindowFocusChanged) {
			isFirstWindowFocusChanged = false;

			float dpi = getDensity();
			animatorScale = ScreenUtil.getAnimatorDurationScale(MainActivity.this);

			// 调整顶部空白占位 大小
			if (isTransTopBar || isTransNavBar) {
				ScreenUtil.setViewHeight(binding.topBarSpace,binding.listviewApp.getPaddingTop());
			}
			// 调整底部空白占位 大小
			if (isTransNavBar) {
				ScreenUtil.setViewHeight(binding.linMultiFeatureBottomBar,(int) (62 * dpi + binding.listviewApp.getPaddingBottom()));
				binding.linMultiFeatureBottomBar.setPadding((int) (4 * dpi),(int) (6 * dpi),0,binding.listviewApp.getPaddingBottom());
				ScreenUtil.setViewHeight(binding.mainBlankSpace1,(int) (28 * dpi + binding.listviewApp.getPaddingBottom()));
			}

			if (isFrozenAppApiHeiYu) freezer.checkAvailability();
			if (SettingUtil.showExportPath()) {
				DialogUtil.showBackUpDirDialog(this,bkFolderPath);
			}
			// 一开始就初始化 drawer 的计算，应该能加快一点打开drawer的速度 抽屉修改_原来的
			// 这个bottomsheet 不要弄，这个弄优化速度的话，第一次打开会很突兀
			menuSheets.showBottomSheetClick(false);
			moreDrawer.prepare(isAutoOpenMoreDrawer, isFastOpenDrawer);
		}
	}

	//██ XML文件解析模式 ██
	void setXmlParserModeDialog() {
		String[] bTemp2 = new String[]{getString(R.string.system_xml_parser),getString(R.string.library_xml_parser)};
		new AlertDialog.Builder(this)
				.setTitle(R.string.xml_parser_choice)
				.setSingleChoiceItems(bTemp2,(xmlViewerParserMode == 10) ? 0 : 1,(dialog,which) -> {
					switch (which) {
						case 0:
							xmlViewerParserMode = 10;
							SettingUtil.setXmlParserMode(xmlViewerParserMode);
							break;
						case 1:
							xmlViewerParserMode = 20;
							SettingUtil.setXmlParserMode(xmlViewerParserMode);
							break;
					}
					dialog.dismiss();
				})
				.setNeutralButton(android.R.string.cancel,(dialog,which) -> {})
				.show();
	}
	//██ 获取当前屏幕 素质 ██
	float getDensity() {return ScreenUtil.getDensity(this);}

	@Override
	public void onConfigurationChanged(@NonNull Configuration newConfig) {
		super.onConfigurationChanged(newConfig);
		int height = ScreenUtil.getDrawerHeight(this);
		moreDrawer.resize(height);
		sortDrawer.resize(height);
	}
	//██ 抽屉按钮 自定义文件名按钮 ██
	public void openCustomNameActivity(int result) {
		if (isBeingBackupAndShowDialog(result)) {
			return;
		}
		gotoCustomNameActivity(result);
	}

	//██ 跳转 Intent 自定义文件名页面 ██
	private void gotoCustomNameActivity(int result) {
		Intent intent = new Intent(this,CustomNameActivity.class);
		intent.putExtra("mainTheme",myMainTheme);
		startActivityForResult(intent,result);
	}

	//██ 抽屉按钮 设置按钮 ██
	public void openSettings(View v) {
		moreDrawer.dismiss();
		if (isBeingBackupAndShowDialog(1)) {
			return;
		}
		goToSettingActivity();
	}
	//██ 跳转 Intent 设置页面 ██
	private void goToSettingActivity() {
		Intent intent = new Intent(MainActivity.this,SettingActivity.class);
		intent.putExtra("mainTheme",myMainTheme);
		startActivityForResult(intent,RESULT_CODE_NEED_RESTART);
	}
	//██ 通用Dialog 是否需要停止任务 ██
	private boolean isBeingBackupAndShowDialog(int doWhat) {
		if (isBeingBackUp) {
			new AlertDialog.Builder(MainActivity.this)
					.setTitle(R.string.stop_batch)
					.setPositiveButton(android.R.string.ok,(dialog,which) -> {
						switch (doWhat) {
							case 1:
								goToSettingActivity();
								break;
							case 2:
								changeDarkMode();
								break;
							case 4:
								AppUtil.exitApp(this);
								break;
							case 5:
								restartMyAppBest(this);
								break;
							case RESULT_CODE_CUSTOM_ACTIVITY_SHARE:
								gotoCustomNameActivity(RESULT_CODE_CUSTOM_ACTIVITY_SHARE);
								break;
							case RESULT_CODE_CUSTOM_ACTIVITY_CLICKMENU:
								gotoCustomNameActivity(RESULT_CODE_CUSTOM_ACTIVITY_CLICKMENU);
								break;
							case RESULT_CODE_CUSTOM_ACTIVITY_MOREMENU:
								gotoCustomNameActivity(RESULT_CODE_CUSTOM_ACTIVITY_MOREMENU);
								break;
						}
					}).create().show();
			return true;
		}
		return false;
	}
	// 测试
	//██ 功能栏按钮 导出 ██ 点击菜单_功能事件
	public void exportSelectedApp(View v) {
		AppInfo app = appAdapter.mListAppInfo.get(selectedPosition);
		if (TextUtils.isEmpty(app.getSourceDir())) {
			showMessage(getString(R.string.apk_path_missing),1400);
			return;
		}
		if (ExportUtil.isSplit(app)) {
			showMessage(ExportUtil.packageSummary(this, app.getSplitSourceDirs(), app.getSize()),1400);
		}
		String destDir = Environment.getExternalStorageDirectory().toString() + bkFolderPath;
		String fileName = ExportUtil.getRealFileName(app,1,apkFileNameRule);
		Context context = getApplicationContext();
		BackgroundWork.submit(this,
				() -> ExportUtil.exportApp(context, app, destDir, fileName),
				(screen, success) -> screen.showMessage(screen.getString(success ? R.string.export_success
						: R.string.export_failed), success ? 750 : 2200));
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 分享 ██
	public void shareSelectedApp(View v) {
		prepareApps(Collections.singletonList(appAdapter.mListAppInfo.get(selectedPosition)), 0);
		if (mFastClickGo == 0 || v != null) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 直接发送 ██
	public void sendSelectedApp(View v) {
		AppInfo app = appAdapter.mListAppInfo.get(selectedPosition);
		if (TextUtils.isEmpty(app.getSourceDir())) {
			showMessage(getString(R.string.apk_path_missing),1400);
			return;
		}
		prepareApps(Collections.singletonList(app),1);
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}

	/** A zero mode opens the Android chooser. Other modes hand the same batch to direct transfer. */
	private void prepareApps(List<AppInfo> apps, int mode) {
		if (apps.isEmpty()) {
			return;
		}
		AppInfo first = apps.get(0);
		showMessage(apps.size() == 1 ? ExportUtil.packageSummary(this, first.getSplitSourceDirs(), first.getSize())
				: getString(R.string.apk_formats), 2200);
		String rule = mode == 0 && isUseShareCustomName ? apkShareNameRule : apkFileNameRule;
		executor.execute(() -> {
			List<File> files = ExportUtil.prepareForSharing(apps, ExportUtil.shareCache(this), rule);
			runOnUiThread(() -> {
				if (isFinishing() || isDestroyed()) {
					return;
				}
				if (files.isEmpty()) {
					showMessage(getString(R.string.share_prepare_failed), 2200);
				} else if (mode == 0) {
					sharePreparedFiles(first, files);
				} else {
					ArrayList<String> paths = new ArrayList<>();
					for (File file : files) paths.add(file.getPath());
					Intent send = new Intent(this, PreparedSendActivity.class).putStringArrayListExtra("files", paths);
					if (deviceItem != null) send.putExtra("deviceIp", deviceItem.getIp());
					startActivityForResult(send, RESULT_CODE_FASTSEND_GET_DEVICE);
				}
			});
		});
	}

	private void sharePreparedFiles(AppInfo first, List<File> files) {
		try {
			if (files.size() == 1) {
				boolean split = ExportUtil.isSplit(first);
				startActivity(AppUtil.getFileShareIntent(this, first.getPkgName(), files.get(0),
						split ? ApkBundle.MIME_TYPE : menuSheets.mimeType(), isFastGoApkShare ? mStrFastApkShare : "",
						split ? 0 : menuSheets.sendAction()));
			} else {
				List<Uri> uris = new ArrayList<>();
				for (File file : files) {
					uris.add(AppUtil.shareUri(this, file));
				}
				Global.shareCertainFiles(this, uris, getString(R.string.share_title));
			}
		} catch (RuntimeException e) {
			showMessage(getString(R.string.share_prepare_failed), 3000);
		}
	}

	//██ 功能栏按钮 应用设置 ██
	public void openSystemAppInfo(View v) {
		AppUtil.gotoAppSetting(this,selectedPackageName);
		packageToRecheck = selectedPackageName;
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 应用商店 ██
	public void openAppMarket(View v) {
		try {
			startActivity(AppUtil.getAppMarketIntent(selectedPackageName,isFastGoAppMarket ? strFastGoAppMarket : ""));
		}
		catch (Exception e) {
			showMessage(getString(R.string.intent_error, e));
		}

		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 抽屉按钮 网页端文件分享 ██
	public void openFileSharing(View v) {
		moreDrawer.dismiss();
		Intent intent = new Intent(this,ApkShareActivity.class);
		intent.putExtra("fileType",0);
		intent.putExtra("refresh1",1);
		startActivity(intent);
	}
	//██ 抽屉按钮 文件浏览 ██
	public void openFileExplorer(View v) {
		Intent intent = new Intent(this,FileExplorerActivity.class);
		startActivity(intent);
	}
	public void openAppSharing(View v) {
		moreDrawer.dismiss();

		ArrayList<String> listTemp1 = new ArrayList<>();
		ArrayList<String> listTemp2 = new ArrayList<>();
		ArrayList<String> listTemp3 = new ArrayList<>();
		for (AppInfo info : mListAppInfo) {
			listTemp1.add(info.getPkgName());
			listTemp2.add(info.getLabel());
			listTemp3.add(info.getSourceDir());
		}

		Intent intent = new Intent(this,ApkShareActivity.class);
		intent.putExtra("fileType",1);
		intent.putExtra("list1",listTemp1);
		intent.putExtra("list2",listTemp2);
		intent.putExtra("list3",listTemp3);
		startActivity(intent);
	}
	public void showGoogleApps(View v) {
		moreDrawer.dismiss();
		Intent intent = new Intent(this,GoogleAppsActivity.class);
		intent.putExtra("mainTheme",myMainTheme);
		startActivity(intent);
	}
	//██ 功能栏按钮 二维码 ██
	public void shareAppByQrCode(View v) {
		ArrayList<String> listTemp1 = new ArrayList<>();
		ArrayList<String> listTemp2 = new ArrayList<>();
		ArrayList<String> listTemp3 = new ArrayList<>();
		listTemp1.add(appAdapter.mListAppInfo.get(selectedPosition).getPkgName());
		listTemp2.add(appAdapter.mListAppInfo.get(selectedPosition).getLabel());
		listTemp3.add(appAdapter.mListAppInfo.get(selectedPosition).getSourceDir());

		Intent intent = new Intent(this,ApkShareActivity.class);
		intent.putExtra("mainTheme",myMainTheme);
		intent.putExtra("fileType",1);
		intent.putExtra("refresh1",1);
		String strBase64;
		// 判断当前是否显示图标，不显示的话，就主动去获取
		Bitmap visibleIcon = iconExporter.cached(selectedPackageName);
		if (visibleIcon != null) {
			strBase64 = Base64.encodeToString(BitmapUtil.bitmapToBytes(visibleIcon, 95),
					Base64.DEFAULT);
		} else {
			Drawable drawable;
			try {
				drawable = pm.getApplicationIcon(selectedPackageName);
			}
			catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
				showMessage(getString(R.string.missing_app));
				return;
			}
			Bitmap bmTemp = BitmapUtil.drawableToBitmapCache(drawable,192,true);
			strBase64 = Base64.encodeToString(BitmapUtil.bitmapToBytes(bmTemp,95),Base64.DEFAULT);
		}
		intent.putExtra("base64",strBase64);
		intent.putExtra("list1",listTemp1);
		intent.putExtra("list2",listTemp2);
		intent.putExtra("list3",listTemp3);
		startActivity(intent);
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 提取资源 ██
	public void browseApk(View v) {
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
		if (AppUtil.openXmlSelActivity(this,selectedPackageName,selectedLabel,myMainTheme)) {
			showMessage(getString(R.string.open_content_error));
		}
	}

	public void viewAppIcon() {
		Intent intent = new Intent(this,ImageViewerActivity.class);
		intent.putExtra("app",selectedPackageName);
		intent.putExtra("path",appAdapter.mListAppInfo.get(selectedPosition).getSourceDir());
		intent.putExtra("zip",false);
		intent.putExtra("mainTheme",myMainTheme);
		startActivity(intent);
	}

	//██ 功能栏按钮 查看AM文件 ██
	public void viewManifest(View v) {
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
		if (AppUtil.openXmlSourceViewer(this,selectedPackageName,"AndroidManifest.xml",myMainTheme,xmlViewerParserMode,bkFolderPath)) {
			showMessage(getString(R.string.open_content_error));
		}
	}
	//██ 功能栏按钮 打开 ██
	public void launchSelectedApp(View v) {
		Intent intent = pm.getLaunchIntentForPackage(selectedPackageName);
		if (intent == null && isFrozenAppApiHeiYu) {
			freezer.change(selectedPackageName, true, true);
		} else {
			launch(intent);
		}
		if (mFastClickGo == 0) menuSheets.dismissAppMenu();
	}

	void launch(Intent intent) {
		if (intent != null) {
			try {
				startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
				return;
			} catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
				// The app might have disappeared since the package query.
			}
		}
		showMessage(getString(R.string.launch_failed));
	}

	//██ 功能栏按钮 详细信息 ██
	public void showAppDetails(View v) {
		Intent intent = new Intent(this,AppDetailActivity.class);
		intent.putExtra("pkg",selectedPackageName);
		intent.putExtra("label",selectedLabel);
		intent.putExtra("mainTheme",myMainTheme);
		intent.putExtra("pkgdir",appAdapter.mListAppInfo.get(selectedPosition).getSourceDir());
		startActivity(intent);
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 解冻应用 ██
	public void unfreezeApp(View v) {
		if (isFrozenAppApiHeiYu) {
			freezer.change(selectedPackageName, true, false);
		} else {
			showMessage(getString(R.string.enable_in_settings));
		}
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 冻结应用 ██
	public void freezeApp(View v) {
		if (isFrozenAppApiHeiYu) {
			freezer.change(selectedPackageName, false, false);
		} else {
			showMessage(getString(R.string.enable_in_settings));
		}
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}
	//██ 功能栏按钮 应用活动列表 ██
	public void showAppActivities(View v) {
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
		Intent intent = new Intent(this,AppActivitiesActivity.class);
		intent.putExtra("pkg",selectedPackageName);
		intent.putExtra("name",selectedLabel);
		intent.putExtra("mainTheme",myMainTheme);
		startActivity(intent);
	}
	//██ 功能栏按钮 隐藏app ██
	public void hideSelectedApp(View v) {
		// 读取数据库的 添加需隐藏的项目
		SQLiteDatabase db = helper.getWritableDatabase();
		AppInfo appInfo = appAdapter.mListAppInfo.get(selectedPosition);
		final long sizeTemp = appInfo.getSize();
		ContentValues values = new ContentValues();
		values.put("AppHide",appInfo.getLabel());
		values.put("PkgHide",appInfo.getPkgName());
		db.insertWithOnConflict("hideinfo",null,values,SQLiteDatabase.CONFLICT_REPLACE);
		db.close();
		// 删除List数据
		appAdapter.mListAppInfo.remove(selectedPosition);
		appAdapter.originalInfo.remove(appInfo);
		appAdapter.filterInfo.remove(appInfo);
		mListAppInfo.remove(appInfo);
		//刷新底部的文本
		storageInfo.refreshFooterText(false,sizeTemp);
		appAdapter.notifyDataSetChanged();
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}

	//██ 批量批量 隐藏app ██
	public void multiBtnHideApp(View v) {
		List<AppInfo> values = selection.snapshot(appAdapter.mListAppInfo);
		selection.finish();
		SQLiteDatabase db = helper.getWritableDatabase();    // 读取数据库的 获取包名
		// 遍历新清单，进行SQL增加操作，
		int sizeTemp2 = values.size();
		long fileSizeTemp = 0;
		for (int i = 0;i < sizeTemp2;i++) {
			AppInfo appInfo = values.get(i);
			ContentValues values2 = new ContentValues();
			values2.put("AppHide",appInfo.getLabel());
			values2.put("PkgHide",appInfo.getPkgName());
			db.insertWithOnConflict("hideinfo",null,values2,SQLiteDatabase.CONFLICT_REPLACE);
			values2.clear();
			fileSizeTemp = fileSizeTemp + appInfo.getSize();
			appAdapter.mListAppInfo.remove(appInfo);
			appAdapter.originalInfo.remove(appInfo);
			appAdapter.filterInfo.remove(appInfo);
			mListAppInfo.remove(appInfo);
		}
		db.close();
		//刷新底部的文本
		storageInfo.refreshFooterText(false,fileSizeTemp);
		values.clear();
		appAdapter.notifyDataSetChanged();
		menuSheets.dismissBatchMenu();
	}

	//██ 批量批量 导出图标 ██
	public void multiBtnExportAppIcon(View v) {
		menuSheets.dismissBatchMenu();
		if (isBeingBackUp) {
			showMessage(getString(R.string.previous_task_running));
			return;
		}
		// 判断能否创建文件夹
		File dest = new File(Environment.getExternalStorageDirectory().toString() + bkFolderPath + "/Icons");
		dest.mkdirs();
		String aTemp = isUseIconThemePkg ? getString(R.string.active_icon_pack, iconThemePkgName) : getString(R.string.no_icon_pack);
		String[] bTemp = new String[]{getString(R.string.icon_source_system),getString(R.string.icon_source_original),aTemp};
		new AlertDialog.Builder(this)
				.setTitle(R.string.icon_source_prompt)
				.setItems(bTemp,(dialog,which) -> {
					dialog.dismiss();
					if (which == 2 && !isUseIconThemePkg) {
						showMessage(getString(R.string.select_icon_pack));
						return;
					}
					showMessage(getString(R.string.task_started));
					String rule = apkFileNameRule;
					startExport(false, (app, n) -> iconExporter.saveIcon(app, n, which, dest + "/", rule));
				})
				.setNegativeButton(android.R.string.cancel,null)
				.show();
	}

	/** ██ 批量批量 二维码分享 ██ */
	public void bottomBarQrCodeBtn() {
		ArrayList<String> listTemp1 = new ArrayList<>();
		ArrayList<String> listTemp2 = new ArrayList<>();
		ArrayList<String> listTemp3 = new ArrayList<>();
		for (AppInfo row : selection.snapshot(appAdapter.mListAppInfo)) {
			listTemp1.add(row.getPkgName());
			listTemp2.add(row.getLabel());
			listTemp3.add(row.getSourceDir());
		}
		Intent intent = new Intent(this,ApkShareActivity.class);
		intent.putExtra("fileType",1);
		intent.putExtra("refresh1",1);
		intent.putExtra("list1",listTemp1);
		intent.putExtra("list2",listTemp2);
		intent.putExtra("list3",listTemp3);
		startActivity(intent);
	}

	//██ 批量批量 复制包名 ██
	public void multiBtnCopyPkgName(View v) {
		menuSheets.dismissBatchMenu();
		// 判断能否创建文件夹
		String[] bTemp = new String[]{getString(R.string.separator_lines),getString(R.string.separator_spaces),getString(R.string.separator_tabs),getString(R.string.separator_commas),getString(R.string.separator_csv),getString(R.string.separator_advanced)};
		new AlertDialog.Builder(this)
				.setTitle(R.string.choose_separator)
				.setItems(bTemp,(dialog,which) -> {
					dialog.dismiss();
					switch (which) {
						case 0:
							multiCopyPkgStr = new StringBuffer("\n");
							break;
						case 1:
							multiCopyPkgStr = new StringBuffer(" ");
							break;
						case 2:
							multiCopyPkgStr = new StringBuffer("\t");
							break;
						case 3:
							multiCopyPkgStr = new StringBuffer(",");
							break;
						case 4:
							multiCopyPkgStr = new StringBuffer("\", \"");
							break;
						default:
							break;
					}
					multiCopyPkg(appAdapter.mListAppInfo);
				})
				.setNegativeButton(android.R.string.cancel,null)
				.show();
	}
	//██ 功能栏按钮 卸载应用 ██
	public void uninstallSelectedApp(View v) {
		if (AppUtil.gotoUninstallApp(this,selectedPackageName)) {
			showMessage(getString(R.string.uninstall_failed));
			return;
		}
		packageToRecheck = selectedPackageName;
		if (mFastClickGo == 0) {
			menuSheets.dismissAppMenu();
		}
	}

	//██ 批量批量 直接发送 ██
	public void multiBtnSend() {
		prepareApps(new ArrayList<>(selection.snapshot(appAdapter.mListAppInfo)),2);
	}

	//██ 批量批量 分享 ██
	public void multiBtnShare() {
		prepareApps(new ArrayList<>(selection.snapshot(appAdapter.mListAppInfo)), 0);
	}

	//██ 左侧栏按钮 接收文件 ██
	public void receiverFileBtn(View v) {
		Intent intent = new Intent(this,FileReceiveActivity.class);
		intent.putExtra("mainTheme",myMainTheme);//压入数据
		intent.putExtra("mainCome",true);
		startActivity(intent);
		moreDrawer.dismiss();
	}
	//██ 左侧栏按钮 点击直达 ██
	public void mainBtnFastClickGo(View v) {
		fastClickGo();
		moreDrawer.dismiss();
	}
	public void refreshMediaFile(View v) {
		moreDrawer.dismiss();
		FileUtil.refreshMediaDir(this, new File(Environment.getExternalStorageDirectory().toString() + bkFolderPath));
	}

	public void showDisplayMetrics(View v) {
		int screenHeight = ScreenUtil.getScreenRealHeight(this);
		int screenWidth = ScreenUtil.getScreenRealWidth(this);
		float dpi = ScreenUtil.getDensity(this);
		new AlertDialog.Builder(this)
				.setTitle(R.string.display_metrics_title)
				.setMessage(getString(R.string.display_size_info, screenHeight, screenWidth,
						screenHeight / dpi, screenWidth / dpi, dpi))
				.setCancelable(true)
				.create()
				.show();
		moreDrawer.dismiss();
	}
	//██ 左侧栏按钮 夜间模式按钮 ██
	public void toggleDarkMode(View v) {
		moreDrawer.dismiss();
		if (isBeingBackupAndShowDialog(2)) {
			return;
		}
		changeDarkMode();
	}
	//██ 左侧栏按钮 刷新 重启应用 ██
	public void restartFromDrawer(View v) {
		moreDrawer.dismiss();
		if (isBeingBackupAndShowDialog(5)) {
			return;
		}
		ShowToast.toast(getString(R.string.refresh_completed),750);
		restartMyAppBest(this);
	}
	private void restartMyAppBest(Activity a) {
		AppUtil.restartMyAppBest(a);
	}
	//██ 左侧栏按钮 切换夜间模式 并 重启 ██
	private void changeDarkMode() {
		SettingUtil.setDarkMode(!isDarkMode);
		SettingUtil.initDarkModeAndTheme();
		mHandler.removeCallbacksAndMessages(null);
		AppUtil.restartMyAppBest(this);
	}
	//██ 左侧栏按钮 安装包文件夹位置 ██
	public void showExportFolder(View v) {
		DialogUtil.showBackUpDirDialog(this,bkFolderPath);
		moreDrawer.dismiss();
	}

	//██ 点击直达功能 选择点击类型 ██
	private void fastClickGo() {
		new AlertDialog.Builder(this)
				.setTitle(R.string.tap_action)
				.setSingleChoiceItems(getResources().getTextArray(R.array.fastClick),mFastClickGo,(dialog,which) -> {
					mFastClickGo = which;
					if (isSaveLastGoDirectly) {
						SettingUtil.setSavedQuickAction(which);
					}
					dialog.dismiss();
				})
				.setNegativeButton(R.string.pref_default,(dialog,which) -> {
					mFastClickGo = 0;
					if (isSaveLastGoDirectly) {
						SettingUtil.setSavedQuickAction(0);
					}
				})
				.show();
	}

	//██ 小吃街_按钮事件 ██
	public void openBrevent(View v) {
		AppUtil.openAppNormal(this,"me.piebridge.brevent");
	}

	//██ 分享细节按钮 前往自定义文件名界面 ██
	public void btnShareGotoCustomFileName(View v) {
		menuSheets.dismissShareMenu();
		openCustomNameActivity(RESULT_CODE_CUSTOM_ACTIVITY_SHARE);
	}

	//██ 分享细节按钮 清理缓存 ██
	public void btnShareClearCache(View v) {
		FileUtil.deleteOnlyFilesOfFolder(ExportUtil.shareCache(this).getPath());
		ShowToast.toast(this,getString(R.string.cache_cleared));
	}

	//██ 测试测试方法 打开隐藏App 界面 ██
	void dispatchQuickAction() {
		switch (mFastClickGo) {
			case 0:
				menuSheets.showAppMenu();
				break;
			case 1:
				exportSelectedApp(null);
				break;
			case 2:
				shareSelectedApp(null);
				break;
			case 3:
				sendSelectedApp(null);
				break;
			case 4:
				openSystemAppInfo(null);
				break;
			case 5:
				openAppMarket(null);
				break;
			case 6:
				shareAppByQrCode(null);
				break;
			//case 6:
			case 7:
				launchSelectedApp(null);
				break;
			case 8:
				copyPackageName(null);
				break;
			case 9:
				browseApk(null);
				break;
			case 10:
				viewManifest(null);
				break;
			case 11:
				freezeApp(null);
				break;
			case 12:
				showAppDetails(null);
				break;
			case 13:
				showAppActivities(null);
				break;
			case 14:
				hideSelectedApp(null);
				break;
			case 15:
				uninstallSelectedApp(null);
				break;
		}
	}

	public void copyPackageName(View v) {
		AppUtil.copyCip(this, selectedPackageName);
		showMessage(getString(R.string.package_copied));
	}

	public void queryMarkets(View v) {
		menuSheets.dismissAppMenu();
		Intent intent = new Intent(this,MarketQrCodeActivity.class);
		intent.putExtra("pkg",selectedPackageName);
		intent.putExtra("label",selectedLabel);
		intent.putExtra("mainTheme",myMainTheme);
		startActivity(intent);
	}

	private long exitTime11 = 0;
	//██ 重写返回按钮_双击退出 ██
	@Override
	public void onBackPressed() {
		if (selection != null && selection.isActive()) {
			selection.finish();
			return;
		}

		if (!isWatchDevice && menuItem.isActionViewExpanded()) { // 搜索栏展开状态
			super.onBackPressed();
		} else {
			if (isBeingBackupAndShowDialog(4)) {
				return;
			}
			if ((System.currentTimeMillis() - exitTime11) > 2000) {
				showMessage(getString(R.string.exit_on_back));
				exitTime11 = System.currentTimeMillis();
			} else {
				finishAffinity();
				shouldExitApp = true;
			}
		}
	}

	@Nullable
	SearchView searchView;
	@NonNull
	MenuItem menuItem;

	//██ 菜单_搜索相关 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		MenuInflater inflater = getMenuInflater();
		inflater.inflate(R.menu.menu_main_activity,menu);
		menuItem = menu.findItem(R.id.search);//获取搜索的菜单组件
		searchView = (SearchView) menuItem.getActionView();
		if (searchView == null) {
			return true;
		}
		search.initSearchView();
		return true;
	}

	//██ 菜单_方法相关 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == R.id.filter01) {
			if (mIsMoreInfosLoadDone) sortDrawer.show();
			return true;
		} else if (item.getItemId() == android.R.id.home) {
			moreDrawer.show();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}


	//███████████████████████████████████████████████████████ 监听线程_Handler
	/** 其他线程不能进行UI操作，否则会崩溃，需创建Handler来处理 */
	final Handler mHandler = new Handler(Looper.getMainLooper()) {
		@SuppressLint("DefaultLocale")
		@Override
		public void handleMessage(Message msg) {  //回调方法，复写handleMessage，处理要放在主线程的事情
			// A storage query can post after onDestroy has already drained the queue.
			if (isActivityFinished || isDestroyed()) return;
			switch (msg.what) {
				case 0:
					break;
				case SEND_BREVENT_NOT_AVAILABLE:
					AnimatorSet set = new AnimatorSet();
					set.play(ObjectAnimator.ofFloat(binding.linSnackBar1,"translationY",190 * getDensity(),0f));
					set.setDuration(300).start();
					binding.linSnackBar1.setVisibility(View.VISIBLE);
					mHandler.removeMessages(SEND_SNACKBAR_DISSMISS_ANIM);
					mHandler.sendEmptyMessageDelayed(SEND_SNACKBAR_DISSMISS_ANIM, 3000);
					break;
				case SEND_SNACKBAR_DISSMISS_ANIM:
					AnimatorSet set2 = new AnimatorSet();
					set2.play(ObjectAnimator.ofFloat(binding.linSnackBar1,"translationY",0f,190 * getDensity()));
					set2.setDuration(300).start();
					mHandler.removeMessages(SEND_SNACKBAR_DISSMISS);
					mHandler.sendEmptyMessageDelayed(SEND_SNACKBAR_DISSMISS, 3000);
					break;
				case SEND_SNACKBAR_DISSMISS:
					binding.linSnackBar1.setVisibility(View.GONE);
					break;
				case SEND_OPEN_DRAWER_SORT:
					appAdapter.notifyDataSetChanged();
					sortDrawer.prepare(isAutoOpenSortDrawer, isFastOpenDrawer);
					break;
				case SEND_TASK_DONE_COPY_PKG:
					AppUtil.copyCip(MainActivity.this,String.valueOf(copyPkgDoneText));
					showMessage(getString(R.string.copied_value));
					break;
			}
		}
	};

	//██ 空白按钮专用方法 ██
	public void showFavoritesUnavailable(View view) {showMessage(getString(R.string.favorites_unavailable));}

	void showMessage(String text) {
		showMessage(text, 1000);
	}

	private void showMessage(String text, int duration) {
		if (!isActivityFinished) ShowToast.toast(text, duration);
	}

	private void startExport(boolean apk, BatchExport.Operation operation) {
		if (isBeingBackUp) {
			showMessage(getString(R.string.export_busy));
			return;
		}
		List<AppInfo> items = selection.snapshot(appAdapter.mListAppInfo);
		if (items.isEmpty()) return;
		isBeingBackUp = true;
		long start = android.os.SystemClock.elapsedRealtime();
		binding.linTaskProgressPanel.setVisibility(View.VISIBLE);
		binding.tvTaskProgressBar2.setText(getResources().getQuantityString(R.plurals.export_count, items.size(), items.size()));
		showProgress(0, items.size());
		executor.execute(() -> {
			BatchExport batch = new BatchExport();
			try {
				batch.run(items, apk, operation, (percent, remaining) ->
						runOnUiThread(() -> showProgress(percent, remaining)));
			} finally {
				runOnUiThread(() -> {
					if (isDestroyed() || isFinishing()) return;
					isBeingBackUp = false;
					binding.linTaskProgressPanel.setVisibility(View.INVISIBLE);
					double seconds = (android.os.SystemClock.elapsedRealtime() - start) / 1000.0;
					new AlertDialog.Builder(this).setTitle(R.string.export_finished)
							.setMessage(getString(R.string.export_summary, batch.succeeded, batch.failed.size())
									+ "\n" + getString(R.string.export_elapsed, seconds)
									+ "\n" + TextUtils.join("\n", batch.failed))
							.setPositiveButton(android.R.string.ok, null).show();
				});
			}
		});
	}

	private void showProgress(int percent, int remaining) {
		if (isDestroyed() || isFinishing()) return;
		binding.tvTaskProgressBar1.setText(getString(R.string.export_progress, percent, remaining));
		binding.pbMultiTask.setProgress(percent);
	}

	public void multiBtnExportTxt(View v) {
		menuSheets.dismissBatchMenu();
		if (isBeingBackUp) {
			showMessage(getString(R.string.export_busy));
			return;
		}
		List<AppInfo> items = selection.snapshot(appAdapter.mListAppInfo);
		if (items.isEmpty()) return;
		String rule = multiAppTextInfosRule;
		String folder = Environment.getExternalStorageDirectory() + bkFolderPath + "/Text/";
		isBeingBackUp = true;
		executor.execute(() -> {
			File file = null;
			String failure = getString(R.string.export_failed);
			try {
				file = FileUtil.makeFilePath(folder, getString(R.string.export_text_file), ".txt");
				try (java.io.BufferedWriter out = new java.io.BufferedWriter(new java.io.OutputStreamWriter(
						new java.io.FileOutputStream(file), java.nio.charset.StandardCharsets.UTF_8))) {
					int number = 0;
					for (AppInfo app : items) {
						out.write(ExportUtil.getRealFileName(app, ++number, rule));
						out.write("\r\n");
					}
				}
				failure = null;
			} catch (IOException | SecurityException e) {
				failure = com.lrqibazc.apkexport.util.FailureMessage.describe(this, e);
				if (file != null) file.delete();
			} finally {
				String message = failure != null ? failure : getString(R.string.export_text_path, file.getAbsolutePath());
				runOnUiThread(() -> {
					isBeingBackUp = false;
					if (!isDestroyed() && !isFinishing()) {
						new AlertDialog.Builder(this).setMessage(message).setPositiveButton(android.R.string.ok, null).show();
					}
				});
			}
		});
	}

	public void multiCopyPkg(final List<AppInfo> mlistAppInfo4) {
		List<AppInfo> values = selection.snapshot(mlistAppInfo4);
		executor.submit(() -> {
			copyPkgDoneText = new StringBuilder();
			// 遍历新清单，导出
			int sizeTemp2 = values.size();
			for (int i = 0;i < sizeTemp2;i++) {
				copyPkgDoneText.append(values.get(i).getPkgName()).append(multiCopyPkgStr);
			}
			values.clear();
			// 完成通知
			if (isActivityFinished) {
				return;
			}
			mHandler.sendEmptyMessage(SEND_TASK_DONE_COPY_PKG);
		});
	}
	public void multiBtnUninstallAppShellCommand(View v) {
		menuSheets.dismissBatchMenu();
		List<AppInfo> values = selection.snapshot(appAdapter.mListAppInfo);
		executor.submit(() -> {
			copyPkgDoneText = new StringBuilder();
			// 遍历新清单，导出
			int sizeTemp2 = values.size();
			for (int i = 0;i < sizeTemp2;i++) {
				copyPkgDoneText.append("pm uninstall \"").append(values.get(i).getPkgName()).append("\"\n");
			}
			values.clear();
			// 完成通知
			if (isActivityFinished) {
				return;
			}
			mHandler.sendEmptyMessage(SEND_TASK_DONE_COPY_PKG);
		});
	}

	//██ 批量导出按钮事件 ██
	public void bottomBarExportBtn(View v) {
		String rule = apkFileNameRule;
		String folder = bkFolderPath;
		startExport(true, (app, number) -> ExportUtil.exportApk(this, rule, folder, app, number));
	}

	@Override
	public void finish() {
		// 释放东西
		isActivityFinished = true;
		super.finish();
		if (shouldExitApp) {
			deleteDatabase("webview.db");
			deleteDatabase("webviewCache.db");
		}
	}

	//██ Act销毁时，应释放dialog ██
	@Override
	protected void onDestroy() {
		// A configuration change destroys this instance without calling finish().
		isActivityFinished = true;
		if (shouldExitApp) {
			AppUtil.exitApp(this);
		}

		mHandler.removeCallbacksAndMessages(null);
		freezer.close();
		executor.shutdownNow();
		helper.close();
		dismissMenus();
		iconExporter.close();
		super.onDestroy();
	}

	private void dismissMenus() {
		moreDrawer.dismiss();
		sortDrawer.dismiss();
		menuSheets.dismissAll();
	}

	@Override
	protected void onResume() {
		super.onResume();
		dismissMenus();
		if (packageToRecheck != null) {
			String name = packageToRecheck;
			packageToRecheck = null;
			executor.execute(() -> {
				try {
					pm.getApplicationInfo(name, 0);
				} catch (PackageManager.NameNotFoundException removed) {
					mHandler.post(() -> removeUninstalledPackage(name));
				} catch (SecurityException unavailable) {
					// A denied query does not establish that the app was removed.
				}
			});
		}
		if (isCustomNameBackAndOpen) {
			isCustomNameBackAndOpen = false;
			switch (customNameResultCode) {
				case RESULT_CODE_CUSTOM_ACTIVITY_MOREMENU:
					menuSheets.showBatchMenu();
					break;
				case RESULT_CODE_CUSTOM_ACTIVITY_CLICKMENU:
					menuSheets.showAppMenu();
					break;
			}
		}
	}

	void removeUninstalledPackage(String name) {
		if (isActivityFinished || isDestroyed()) return;
		for (int i = 0; i < mListAppInfo.size(); i++) {
			AppInfo app = mListAppInfo.get(i);
			if (!name.equals(app.getPkgName())) continue;
			selection.finish();
			mListAppInfo.remove(i);
			appAdapter.removeRow(app, searchView == null ? "" : searchView.getQuery().toString());
			storageInfo.refreshFooterText(true, app.getSize());
			if (mListAppInfo.isEmpty()) binding.scanStatus.setVisibility(View.VISIBLE);
			return;
		}
	}

	private DeviceItem deviceItem;

	@Override
	protected void onActivityResult(int requestCode,int resultCode,Intent data) {
		super.onActivityResult(requestCode,resultCode,data);
		if (resultCode == Activity.RESULT_OK) {
			switch (requestCode) {
				case RESULT_CODE_FASTSEND_GET_DEVICE:
					if (data == null) {
						return;
					}
					deviceItem = new DeviceItem(data.getStringExtra("deviceName"),data.getStringExtra("deviceIp"));
					break;
				case RESULT_CODE_SEL_LISTITEM_ACTIVITY:
				case RESULT_CODE_NEED_RESTART:
					startActivity(new Intent(this,MainActivity.class));
					overridePendingTransition(0,R.anim.alpha_out);
					finish();
					break;
				case RESULT_CODE_CUSTOM_ACTIVITY_CLICKMENU:
				case RESULT_CODE_CUSTOM_ACTIVITY_MOREMENU:
				case RESULT_CODE_CUSTOM_ACTIVITY_SHARE:
					refreshCustomNameRule();
					isCustomNameBackAndOpen = true;
					customNameResultCode = requestCode;
					break;
			}
		}
	}
	private void refreshCustomNameRule() {
		// 判断用户是否去改 文件名了，然后用户返回了这里，那就重新获取一下文件名规则设置项
		apkFileNameRule = SettingUtil.apkFileName();
		multiAppTextInfosRule = SettingUtil.textFileName();
		apkShareNameRule = SettingUtil.shareFileName();
	}

	private boolean isCustomNameBackAndOpen = false;
	private int customNameResultCode;
}
// 记录 2022-11-22 3356行 2022-12-19 3633行
// TODO 优化 getRealFileName
