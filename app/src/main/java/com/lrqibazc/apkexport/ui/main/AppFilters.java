package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.util.SettingUtil;
import java.util.HashSet;

final class AppFilters {
	final boolean remember = SettingUtil.rememberFilter();
	int saved = SettingUtil.savedFilter();
	HashSet<String> directories=new HashSet<>();		// 包来源位置 字符串集
	int filterSystemInfo = 1;	// 当前筛选 系统用户
	int filterFrozenInfo = 1;	// 当前筛选 冻结未冻结
	int filterHasIcon1 = 1;		// 当前筛选 是否图标包适配
	int filterGoogleInfo = 1;	// 当前筛选 安装来源
	int filterTargetLow = 0;		// 当前筛选 TargetSdk
	int filterTargetBig = 35;	// 当前筛选 TargetSdk
	int filterMinLow = 0;		// 当前筛选 MinSdk
	int filterMinBig = 35;		// 当前筛选 MinSdk
	boolean filterAllTwoDir=true;// 当前筛选 安装包源头的文件夹位置

	// Zero includes unknown SDKs on older systems. The last slider tick covers future SDKs too.
	static boolean matchesSdk(int sdk, int min, int max) {
		if (sdk <= 0) return min == 0;
		return sdk >= min && (max >= 35 || sdk <= max);
	}

	AppFilters() {
		if (remember) {
			filterSystemInfo = saved / 100;
			filterFrozenInfo = (saved % 100) / 10;
		}
	}
}
