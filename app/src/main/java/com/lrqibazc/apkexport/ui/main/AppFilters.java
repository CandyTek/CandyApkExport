package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.model.AppInfo;

import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;

final class AppFilters {
	final boolean remember = SettingUtil.rememberFilter();
	int saved = SettingUtil.savedFilter();
	HashSet<String> directories=new HashSet<>();		// 包来源位置 字符串集
	int filterSystemInfo = 1;	// 当前筛选 系统用户
	int filterFrozenInfo = 1;	// 当前筛选 冻结未冻结
	int filterHasIcon1 = 1;		// 当前筛选 是否图标包适配
	int filterGoogleInfo = 1;	// 当前筛选 安装来源
	int filterTargetLow, filterMinLow;
	int filterTargetBig = Integer.MAX_VALUE;
	int filterMinBig = Integer.MAX_VALUE;
	boolean filterAllTwoDir=true;// 当前筛选 安装包源头的文件夹位置

	// Use actual levels so a preview SDK (10000) cannot crowd the normal levels into one pixel.
	static int[] sdkLevels(List<AppInfo> apps, int deviceApi, boolean target) {
		TreeSet<Integer> levels = new TreeSet<>();
		levels.add(deviceApi);
		for (AppInfo app : apps) {
			levels.add(Math.max(0, target ? app.getTargetSdk() : app.getMinSdk()));
		}
		int[] result = new int[levels.size()];
		int i = 0;
		for (int api : levels) result[i++] = api;
		return result;
	}

	static boolean matchesSdk(int sdk, int min, int max) {
		return sdk <= 0 ? min == 0 : sdk >= min && sdk <= max;
	}

	AppFilters() {
		if (remember) {
			filterSystemInfo = saved / 100;
			filterFrozenInfo = (saved % 100) / 10;
		}
	}
}
