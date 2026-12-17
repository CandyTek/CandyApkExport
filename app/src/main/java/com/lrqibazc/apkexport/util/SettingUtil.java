package com.lrqibazc.apkexport.util;

import static android.content.Context.ACCESSIBILITY_SERVICE;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Environment;
import android.os.PowerManager;
import android.view.accessibility.AccessibilityManager;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Constants;

import java.text.DecimalFormat;
import java.util.Calendar;

/**
 * 应用设置工具类
 * 也存放一些主题夜间设置、界面沉浸细节设置等
 * @author Lemon
 * @must application中在DataKeeper.init();后SettingUtil.init(...);
 * @warn 修改服务器地址（URL_SERVER_ADDRESS_NORMAL_HTTP等）
 */
public final class SettingUtil {
	public static String[] myList3 =new String[]{"B","KB","MB","GB","TB"};

	public static final String KEY_MAIN_THEME = "MainTheme1";
	public static final String KEY_IS_TRANS_TOPBAR = "TopBar_Transparent1";
	public static final String KEY_IS_TRANS_TOPBAR_ALL = "TopBar_TransparentAll";
	public static final String KEY_IS_TRANS_NAVBAR = "NavBar_Transparent1";
	public static final String KEY_IS_DISP_TOPBAR_SHADOWS = "ActionBar_DispShadow1";
	public static final String KEY_IS_STATUSBAR_DARK = "MDStatusBarDark";
	public static final String KEY_IS_SCROLL_HIDE_ACTIONBAR = "ScrollHideActionbar";					//开启缓存
	public static final String KEY_IS_AMOLED_THEME = "DarkModeStyle01";
	public static final String KEY_IS_USE_SMART_TIME = "use_smart_time";					//开启缓存
	public static final String KEY_FILE_SIZE_DECIMAL_PLACES = "file_size_decimal_places";					//开启缓存
	public static final String KEY_IS_OPTIMIZE_VISUAL_ACCESSIBILITY = "is_optimize_visual_accessibility";					//开启缓存
	public static final String KEY_AUTO_OPTIMIZE_VISUAL = "auto_optimize_visual";					//开启缓存
	public static final String KEY_PINYIN_MODE = "Search_Pinyin1";					//开启缓存

	public static int mainTheme = R.style.WhiteTheme;	// 主题
	public static boolean isTransTopBar = true;			// 是否 透明顶栏
	public static boolean isTransTopBarAll = false;		// 是否 全透明顶栏
	public static boolean isTransNavBar = false;		// 是否 透明导航栏，不能直接用，要判断用户是否开启了分屏
	public static boolean isWhiteTheme = true;			// 是否 白色主题
	public static boolean isDispTopBarShadows = false;	// 是否 显示标题栏的阴影
	public static boolean isStatusBarDark = false;		// 是否 MD状态栏变暗
	public static boolean isScrollHideActionbar = false;// 是否 滑动隐藏标题栏
	public static boolean isDarkMode = false;			// 是否 夜间模式
	public static boolean isDarkModeAMOLEDTheme = false;// 是否 使用AMOLED夜间
	public static boolean isUseSmartTime = false;		// 是否 使用智能时间
	public static String bkFolderPath = PreferenceValues.DEFAULT_FOLDER;//
	public static String bkAllPath = "";				//
	private static DecimalFormat fileSizeDecimalFormat;
	public static int fileSizeDecimalPlaces = 1;				//
	public static boolean isOptimizeAccessibility = false;				//					// 设置项 搜索使用全拼或双拼


	public static boolean isAlreadyGetRandomTheme = false;	// 是否 已经获得了随机的主题，防止重复使用随机造成换个界面就不同色
	public static int randomTheme = R.style.WhiteTheme;		// 当前应用随机主题
	@SuppressLint("StaticFieldLeak")
	private static Context context;

	/** 不能实例化*/
	private SettingUtil() {}

	/** 初始化*/
	public static void init(Context context1) {
		context = context1.getApplicationContext();
		initAllPrefValue();
	}
	/** 初始化所有 全局通用设置项 */
	public static void initAllPrefValue(){
		initDarkModeAndTheme();
		initPrefNormal();
		initPrefPath();
	}
	/** 初始化普通设置项 */
	public static void initPrefNormal() {
		isTransTopBarAll = getBoolean(KEY_IS_TRANS_TOPBAR_ALL,isTransTopBarAll);
		isTransTopBar = isTransTopBarAll || getBoolean(KEY_IS_TRANS_TOPBAR,isTransTopBar);
		isTransNavBar = getBoolean(KEY_IS_TRANS_NAVBAR,isTransNavBar);
		isWhiteTheme = (mainTheme == R.style.WhiteTheme);
		isDispTopBarShadows = getBoolean(KEY_IS_DISP_TOPBAR_SHADOWS,isDispTopBarShadows);
		isStatusBarDark = getBoolean(KEY_IS_STATUSBAR_DARK,isStatusBarDark);
		isScrollHideActionbar = !isTransTopBar && getBoolean(KEY_IS_SCROLL_HIDE_ACTIONBAR, isScrollHideActionbar);
		isUseSmartTime = getBoolean(KEY_IS_USE_SMART_TIME,false);
		fileSizeDecimalPlaces = PreferenceValues.number(getString(KEY_FILE_SIZE_DECIMAL_PLACES, null), 1, 0, 3);
		fileSizeDecimalFormat = getDecimalFormat(fileSizeDecimalPlaces);
		isOptimizeAccessibility = accessibleLayout()
				|| (autoAccessibility()
				&& ((AccessibilityManager) context.getSystemService(ACCESSIBILITY_SERVICE)).isTouchExplorationEnabled());
		Han2Pin.initMainPinyi(getString(KEY_PINYIN_MODE,"0"));
	}
	/** 初始化夜间模式和主题 */
	public static void initDarkModeAndTheme() {
		isDarkModeAMOLEDTheme = getBoolean(KEY_IS_AMOLED_THEME,isDarkModeAMOLEDTheme);
		isDarkMode = isDarkMode(context,getString("DarkMode001", "2100001"));
		if(isDarkMode){
			mainTheme = isDarkModeAMOLEDTheme ? R.style.DarkMode02 : R.style.DarkMode01;
		}else{
			mainTheme = getBoolean("UseRandomThemeMode",false)
					? (isAlreadyGetRandomTheme?randomTheme: getMainAppTheme2(getRandomTheme(PreferenceValues.number(getString("RangeOfRandomTheme", null), 3, 1, 3))))
					: getMainAppTheme2(selectedTheme());
		}
		// 记住此次打开应用的 随机主题
		if(!isAlreadyGetRandomTheme){
			isAlreadyGetRandomTheme = true;
			randomTheme = mainTheme;
		}
	}
	/** 初始化导出路径 */
	public static void initPrefPath() {
		bkFolderPath = getBkFolderPath();
		bkAllPath = Environment.getExternalStorageDirectory().toString() + bkFolderPath;
	}

	/**
	 * 获取主题
	 * @param b 传入设置项主题的 int 值
	 * @return 返回确定的主题 R.style.XXX
	 */
	public static int getMainAppTheme2(int b) {
		switch (b) {
			case 0:return R.style.WhiteTheme;
			case 1:return R.style.MyBlueGreyTheme;
			case 2:return R.style.MyBlueTheme;
			case 3:return R.style.MyBrownTheme;
			case 4:return R.style.MyPurpleTheme;
			case 5:return R.style.MyGreenTheme;
			case 6:return R.style.MyPinkTheme;
			case 7:return R.style.MyRedTheme;
			case 8:return R.style.MyYellowTheme;
			case 9:return R.style.MyBlackTheme;
			case 10:return R.style.MyPink2Theme;
			case 200:return R.style.DarkMode01;
			case 201:return R.style.DarkMode02;
			case 11:return R.style.MDRedTheme;
			case 12:return R.style.MDPinkTheme;
			case 13:return R.style.MDPurpleTheme;
			case 14:return R.style.MDDeepPurpleTheme;
			case 15:return R.style.MDIndigoTheme;
			case 16:return R.style.MDBlueTheme;
			case 17:return R.style.MDLightBlueTheme;
			case 18:return R.style.MDCyanTheme;
			case 19:return R.style.MDTealTheme;
			case 20:return R.style.MDGreenTheme;
			case 21:return R.style.MDLightGreenTheme;
			case 22:return R.style.MDLimeTheme;
			case 23:return R.style.MDYellowTheme;
			case 24:return R.style.MDAmberTheme;
			case 25:return R.style.MDOrangeTheme;
			case 26:return R.style.MDDeepOrangeTheme;
			case 27:return R.style.MDBrownTheme;
			case 28:return R.style.MDGreyTheme;
			case 29:return R.style.MDBlueGreyTheme;
			case 30:return R.style.FlatTurquoiseTheme;
			case 31:return R.style.FlatGreenseaTheme;
			case 32:return R.style.FlatEmerlandTheme;
			case 33:return R.style.FlatNephritisTheme;
			case 34:return R.style.FlatPeterriverTheme;
			case 35:return R.style.FlatBelizeholeTheme;
			case 36:return R.style.FlatAmethystTheme;
			case 37:return R.style.FlatWisteriaTheme;
			case 38:return R.style.FlatWetasphaltTheme;
			case 39:return R.style.FlatMidnightblueTheme;
			case 40:return R.style.FlatSunflowerTheme;
			case 41:return R.style.FlatOrangeTheme;
			case 42:return R.style.FlatCarrotTheme;
			case 43:return R.style.FlatPumpkinTheme;
			case 44:return R.style.FlatAlizarinTheme;
			case 45:return R.style.FlatPomegranateTheme;
			case 46:return R.style.FlatCloudsTheme;
			case 47:return R.style.FlatSilverTheme;
			case 48:return R.style.FlatConcreteTheme;
			case 49:return R.style.FlatAsbestosTheme;

			case 50:return R.style.MetroLimeTheme;
			case 51:return R.style.MetroGreenTheme;
			case 52:return R.style.MetroEmeraldTheme;
			case 53:return R.style.MetroTealTheme;
			case 54:return R.style.MetroCyanTheme;
			case 55:return R.style.MetroCobaltTheme;
			case 56:return R.style.MetroIndigoTheme;
			case 57:return R.style.MetroVioletTheme;
			case 58:return R.style.MetroPinkTheme;
			case 59:return R.style.MetroMagentaTheme;
			case 60:return R.style.MetroCrimsonTheme;
			case 61:return R.style.MetroRedTheme;
			case 62:return R.style.MetroOrangeTheme;
			case 63:return R.style.MetroAmberTheme;
			case 64:return R.style.MetroYellowTheme;
			case 65:return R.style.MetroBrownTheme;
			case 66:return R.style.MetroOliveTheme;
			case 67:return R.style.MetroSteelTheme;
			case 68:return R.style.MetroMauveTheme;
			case 69:return R.style.MetroSiennaTheme;

			case 70:return R.style.SocialFacebookTheme;
			case 71:return R.style.SocialMessengerTheme;
			case 72:return R.style.SocialTwitterTheme;
			case 73:return R.style.SocialLinkedInTheme;
			case 74:return R.style.SocialSkypeTheme;
			case 75:return R.style.SocialDropboxTheme;
			case 76:return R.style.SocialWordpressTheme;
			case 77:return R.style.SocialVimeoTheme;
			case 78:return R.style.SocialSlideShareTheme;
			case 79:return R.style.SocialVKTheme;
			case 80:return R.style.SocialTumblrTheme;
			case 81:return R.style.SocialYahooTheme;
			case 82:return R.style.SocialPinterestTheme;
			case 83:return R.style.SocialYoutubeTheme;
			case 84:return R.style.SocialRedditTheme;
			case 85:return R.style.SocialQuoraTheme;
			case 86:return R.style.SocialYelpTheme;
			case 87:return R.style.SocialWeiboTheme;
			case 88:return R.style.SocialProductHuntTheme;
			case 89:return R.style.SocialHackerNewsTheme;
			case 90:return R.style.SocialSoundcloudTheme;
			case 91:return R.style.SocialBloggerTheme;
			case 92:return R.style.SocialSnapChatTheme;
			case 93:return R.style.SocialWhatsAppTheme;
			case 94:return R.style.SocialWeChatTheme;
			case 95:return R.style.SocialLineTheme;
			case 96:return R.style.SocialMediumTheme;
			case 97:return R.style.SocialVineTheme;
			case 98:return R.style.SocialSlackTheme;
			case 99:return R.style.SocialInstagramTheme;
			case 100:return R.style.SocialDribbbleTheme;
			case 101:return R.style.SocialFlickrTheme;
			case 102:return R.style.SocialFourSquareTheme;
			case 103:return R.style.SocialTikTokTheme;
			case 104:return R.style.SocialBehanceTheme;
			case 105:return R.style.Pink11Theme;
			case 106:return R.style.Pink13Theme;
			case 107:return R.style.Pink15Theme;
			case 108:return R.style.Pink17Theme;
			case 109:return R.style.Pink21Theme;
			case 110:return R.style.Pink23Theme;
			case 111:return R.style.Pink25Theme;
			case 112:return R.style.Pink27Theme;
			case 113:return R.style.Pink31Theme;
			case 114:return R.style.Pink33Theme;
			case 115:return R.style.Pink35Theme;
			case 116:return R.style.Pink37Theme;
			case 117:return R.style.Pink41Theme;
			case 118:return R.style.Pink43Theme;
			case 119:return R.style.Pink45Theme;
			case 120:return R.style.Pink47Theme;
			case 121:return R.style.Pink51Theme;
			case 122:return R.style.Pink53Theme;
			case 123:return R.style.Pink55Theme;
			case 124:return R.style.Pink57Theme;
			case 125:return R.style.Pink61Theme;
			case 126:return R.style.Pink63Theme;
			case 127:return R.style.Pink65Theme;
			case 128:return R.style.Pink67Theme;
			case 129:return R.style.Pink71Theme;
			case 130:return R.style.Pink73Theme;
			case 131:return R.style.Pink75Theme;
			default:return R.style.Pink77Theme;
		}
	}
	/**
	 * 获取随机主题
	 * @param mode 随机模式（是否剔除淡色、粉色）
	 * @return 返回 主题设置项 数值 0-132
	 */
	public static int getRandomTheme(int mode){
		switch (mode){
			case 3:{
				int r;
				while (true){
					r = ((int) (Math.random() * (104)));
					switch (r){
						case 23:
						case 46:
						case 92:
							continue;
						default:
							return r;
					}
				}
			}
			case 2:{
				int r;
				while (true){
					r = ((int) (Math.random() * (132)));
					switch (r){
						case 23:
						case 46:
						case 92:
						case 106:
						case 118:
						case 121:
						case 128:
							continue;
						default:
							return r;
					}
				}
			}
			default:
				return ((int) (Math.random() * (132)));
		}
	}
	/** 获取备份文件夹位置 */
	public static String getBkFolderPath() {
		return SPUtil.exportFolder(context);
	}

	public static int savedQuickAction() {
		return PreferenceValues.quickAction(getInt("SaveLastGoWhich", 0));
	}
	/**
	 * 是否要开启夜间，根据设置的值判断得出结果
	 * @param darkMode 夜间跟随系统、省电、定时...
	 */
	public static boolean isDarkMode(Context c,String darkMode){
		switch (darkMode){
			case "2100001": return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
			case "2100002": return ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).isPowerSaveMode();
			case "2100003":{
				int i = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
				return i > 18 || i < 7;
			}
			case "2100004": return true;
			default: return false;
		}
	}
	private static DecimalFormat getDecimalFormat(int pref){
		switch (pref){
			case 1: return new DecimalFormat("###0.#");
			case 2: return new DecimalFormat("###0.##");
			case 3: return new DecimalFormat("###0.###");
			default: return new DecimalFormat("###0");
		}
	}

	/** 快速获取 SharedPreferences*/
	public static SharedPreferences getDefaultSP(){
		// Match the settings screen for both the original application ID and isolated test builds.
		return SPUtil.getGlobalSharedPreferences(context);
	}
	private static void putString(String key, String value){
		getDefaultSP().edit().putString(key,value).apply();
	}
	private static String getString(String key,String defValue){
		try {
			return getDefaultSP().getString(key, defValue);
		} catch (ClassCastException invalidType) {
			return defValue;
		}
	}
	private static void putLong(String key, long value){
		getDefaultSP().edit().putLong(key,value).apply();
	}
	private static long getLong(String key,long defValue){
		try {
			return getDefaultSP().getLong(key, defValue);
		} catch (ClassCastException invalidType) {
			return defValue;
		}
	}
	private static void putInt(String key, int value){
		getDefaultSP().edit().putInt(key,value).apply();
	}
	private static int getInt(String key,int defValue){
		try {
			return getDefaultSP().getInt(key, defValue);
		} catch (ClassCastException invalidType) {
			return defValue;
		}
	}
	private static void putBoolean(String key, boolean value){
		getDefaultSP().edit().putBoolean(key,value).apply();
	}
	private static boolean getBoolean(String key, boolean defValue){
		try {
			return getDefaultSP().getBoolean(key, defValue);
		} catch (ClassCastException invalidType) {
			return defValue;
		}
	}
	// Keep legacy names, types and screen-specific defaults in one place.
	public static boolean isFirstLaunch() { return !"2".equals(getString("FirstOpenMainApp", "0")); }
	public static void setFirstLaunch(boolean first) { putString("FirstOpenMainApp", first ? "0" : "2"); }
	public static void setDarkMode(boolean dark) { putString("DarkMode001", dark ? "2100004" : "2100005"); }
	public static void setItemStyle(int value) { putString("ListItem_Style", String.valueOf(value)); }

	// The source viewer historically defaults to an opaque top bar.
	public static boolean transparentTopBar(boolean fallback) { return getBoolean(KEY_IS_TRANS_TOPBAR, fallback); }

	public static String apkFileName() {
		return getString(Constants.PREF_FILENAME_FONT_APK, Constants.PREF_FILENAME_FONT_DEFAULT);
	}
	public static String textFileName() {
		return getString(Constants.PREF_FILENAME_FONT_ZIP, Constants.PREF_FILENAME_FONT_DEFAULT);
	}
	public static String shareFileName() {
		return getString(Constants.PREF_FILENAME_FONT_SHARE_APK, Constants.PREF_FILENAME_FONT_DEFAULT);
	}
	public static int compressionLevel() {
		return getInt(Constants.PREF_ZIP_COMPRESS_LEVEL, Constants.PREF_ZIP_COMPRESS_LEVEL_DEFAULT);
	}
	public static boolean loadStaticReceivers() {
		return getBoolean(Constants.PREF_LOAD_STATIC_LOADERS, Constants.PREF_LOAD_STATIC_LOADERS_DEFAULT);
	}

	public static boolean privacyAccepted() { return getBoolean("UserAcceptPrivacy12", false); }
	public static void setPrivacyAccepted(boolean value) { putBoolean("UserAcceptPrivacy12", value); }
	public static long lastLabelUpdate() { return getLong("LastUpdateAppLabel", 0); }
	public static void setLastLabelUpdate(long value) { putLong("LastUpdateAppLabel", value); }
	public static boolean showInstallTime() { return getBoolean("MainLItemUseInstallTime", true); }
	public static boolean rememberFilter() { return getBoolean("SaveLastFilter", false); }
	public static int savedFilter() { return getInt("LastSelFilter", 111); }
	public static void setSavedFilter(int value) { putInt("LastSelFilter", value); }
	public static int savedSort() { return PreferenceValues.savedSort(getInt("DefLastSort", 11)); }
	public static void setSavedSort(int value) { putInt("DefLastSort", value); }
	public static boolean expandExtraFilters() { return getBoolean("MainFilterExtraExpand", false); }
	public static boolean englishKeyboard() { return getBoolean("SearchUseEnglish", true); }
	public static boolean openFirstSearchResult() { return getBoolean("SearchSubmitClickFirstItem", false); }
	public static boolean searchPackageNames() { return getBoolean("SearchPkgName", true); }
	public static boolean rememberQuickAction() { return getBoolean("SaveLastGoDirectly", false); }
	public static void setSavedQuickAction(int value) { putInt("SaveLastGoWhich", value); }

	public static boolean removeHideAction() { return getBoolean("ClickMenuRemoveHide1", false); }
	public static boolean hideMenuTitle() { return getBoolean("Hide_ClickMenuTitle", false); }
	public static boolean resetMenuPage() { return getBoolean("ClickMenuAlwaysOpenFirst", false); }
	public static boolean customShareName() { return getBoolean("use_share_custom_name", false); }
	public static void setCustomShareName(boolean value) { putBoolean("use_share_custom_name", value); }
	public static boolean preloadDrawers() { return getBoolean("fast_open_drawer", false); }
	public static boolean openSortDrawer() { return getBoolean("MainOpenSortDrawer", false); }
	public static boolean openMoreDrawer() { return getBoolean("MainOpenMoreDrawer", false); }
	public static boolean showFloatingButton() { return getBoolean("Main_FloatButton1", true); }
	public static boolean showExportPath() { return getBoolean("StartUpShowDirDialog", false); }

	public static boolean showAppIcons() { return getBoolean("Main_DispAppIcon", true); }
	public static boolean useOriginalIcons() { return getBoolean("AppIcon_NoUseSys", true); }
	public static String iconPack() { return getString("IconThemePkg", ""); }
	public static void setIconPack(String value) { putString("IconThemePkg", value); }
	public static boolean dimDarkIcons() { return getBoolean("MainIconDarkDark", true); }
	public static boolean cacheIcons() { return getBoolean("AppIcon_Cached01", false); }
	public static void setCacheIcons(boolean value) { putBoolean("AppIcon_Cached01", value); }
	public static boolean useBrevent() { return getBoolean("FrozenAppApiIsHeiYu", false); }
	public static boolean grayFrozenIcons() { return getBoolean("FrozenAppIconGray", false); }

	public static int backgroundMode() { return getInt("Main_BG_TYPE", 0); }
	public static void setBackgroundMode(int value) { putInt("Main_BG_TYPE", value); }
	public static String backgroundImage() { return getString("Main_BgPicture", ""); }
	public static void setBackgroundImage(String value) { putString("Main_BgPicture", value); }
	public static String backgroundColor() { return getString("Main_BgColor", ""); }
	public static void setBackgroundColor(String value) { putString("Main_BgColor", value); }
	public static String backgroundLevelText() { return getString("Main_BG_ThemeColor", "0.95"); }
	public static void setBackgroundLevelText(String value) { putString("Main_BG_ThemeColor", value); }
	public static String drawerImage() { return getString("Drawer_TopPicture1", "defIMG1"); }
	public static void setDrawerImage(String value) { putString("Drawer_TopPicture1", value); }
	public static boolean reduceRowShadow() { return getBoolean("UI_Shadow1", false); }
	public static boolean extraColors() { return getBoolean("ColorEgg", false); }
	public static void setExtraColors(boolean value) { putBoolean("ColorEgg", value); }
	public static int selectedTheme() { return getInt(KEY_MAIN_THEME, 0); }
	public static void setSelectedTheme(int value) { putInt(KEY_MAIN_THEME, value); }

	public static boolean fullyTransparentTopBar() { return getBoolean(KEY_IS_TRANS_TOPBAR_ALL, false); }
	public static boolean transparentNavigation() { return getBoolean(KEY_IS_TRANS_NAVBAR, false); }
	public static boolean showTitleShadow() { return getBoolean(KEY_IS_DISP_TOPBAR_SHADOWS, false); }
	public static boolean darkStatusBar() { return getBoolean(KEY_IS_STATUSBAR_DARK, false); }
	public static void setDarkStatusBar(boolean value) { putBoolean(KEY_IS_STATUSBAR_DARK, value); }
	public static boolean accessibleLayout() { return getBoolean(KEY_IS_OPTIMIZE_VISUAL_ACCESSIBILITY, false); }
	public static boolean autoAccessibility() { return getBoolean(KEY_AUTO_OPTIMIZE_VISUAL, true); }

	public static int xmlParserMode() { return PreferenceValues.xmlParser(getInt("xmlViewerParserMode", 10)); }
	public static void setXmlParserMode(int value) { putInt("xmlViewerParserMode", value); }
	public static boolean highlightXml() { return getBoolean("XmlViewerMode1", true); }
	public static boolean openZipFilters() { return getBoolean("ZipFileSelOpenDrawer", true); }

	public static void saveFileNames(String apk, String text, String share) {
		getDefaultSP().edit()
				.putString(Constants.PREF_FILENAME_FONT_APK, apk)
				.putString(Constants.PREF_FILENAME_FONT_ZIP, text)
				.putString(Constants.PREF_FILENAME_FONT_SHARE_APK, share)
				.apply();
	}

	private static int choice(String key, int fallback, int options) {
		return PreferenceValues.choice(getString(key, null), fallback, context.getResources().getStringArray(options));
	}

	public static int itemStyle() { return choice("ListItem_Style", 100001, R.array.ItemStylesId); }
	public static int iconCacheMode() { return choice("IconCacheMode1", 1895, R.array.iconCache1ID); }
	public static int openSort() { return choice("OpenSort", 999, R.array.sortID); }
	public static int sheetRadius() { return choice("BottomSheetRadiusSize", 20, R.array.ClickMenuRadiusSizeID); }

	public static int itemRadius(int empty) {
		String value = getString("ListItem_Radius", "-1");
		return Math.round(PreferenceValues.decimal(value, empty, -1, 999999));
	}

	public static int xmlZoom() {
		return PreferenceValues.number(getString("XmlViewerZoom1", null), 210, 0, Integer.MAX_VALUE);
	}

	public static float backgroundLevel() {
		return PreferenceValues.decimal(getString("Main_BG_ThemeColor", null), 0.95f, 0f, 1f);
	}

	public static float drawerWidth(boolean landscape) {
		String key = landscape ? "Drawer_LandscapeWidth" : "Drawer_PortraitWidth";
		return PreferenceValues.decimal(getString(key, null), landscape ? 0.45f : 0.79f, 0.01f, 1f);
	}

	public static synchronized String getFormatSize(long paramLong) {
		if (paramLong <= 0L) return "0";
		int i = Math.min(myList3.length - 1, (int)(Math.log10(paramLong) / Math.log10(1024.0D)));
		return fileSizeDecimalFormat.format(paramLong / Math.pow(1024.0D, i)) + " " + myList3[i];
	}
}
