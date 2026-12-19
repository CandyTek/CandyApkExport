package com.lrqibazc.apkexport.ui.main;

import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.DirectoryFilterBinding;
import com.lrqibazc.apkexport.databinding.DrawerSortBinding;

import com.lrqibazc.apkexport.sort.AppSorter;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.view.FilterCount;
import com.lrqibazc.apkexport.model.AppInfo;
import java.util.TreeSet;
import com.lrqibazc.apkexport.util.AndroidVersionUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;
import com.lrqibazc.apkexport.view.DoubleSeekBar;
import android.app.Dialog;

/** Builds the sort and filter drawer of the main app list. */
final class SortDrawerController extends MainDrawer {

	SortDrawerController(MainActivity host) {
		super(host);
	}

	private boolean isSortAzOrZa = true;

	//██ 排序侧边栏 右边 Drawer ██
	@Override void bind(Dialog drawer) {
		DisplayMetrics dm = new DisplayMetrics();
		WindowManager windowMgr = (WindowManager) host.getSystemService(MainActivity.WINDOW_SERVICE);
		windowMgr.getDefaultDisplay().getRealMetrics(dm);
		// 匹配夜间模式
		DrawerSortBinding views = DrawerSortBinding.inflate(host.getLayoutInflater());
		LinearLayout root = views.getRoot();
		MainAppAdapter adapter = host.appAdapter;
		// █包来源位置，筛选，动态添加 CheckBox 控件
		RadioGroup filterRGTwoDir = views.filterRGApkTwoDir;
		CheckBox cb_Label_ApkTwoDir = views.filterLabelCBApkTwoDir; // Lebel 折叠展开
		cb_Label_ApkTwoDir.setOnCheckedChangeListener(
				(buttonView,isChecked) -> filterRGTwoDir.setVisibility(isChecked ? View.VISIBLE : View.GONE));
		CheckBox filter_CB_AllTwoDir = views.filterCBAllTwoDir;
		// Inflate the same style for every path so long names and large fonts can wrap.
		TreeSet<String> directories = new TreeSet<>();
		for (AppInfo app : host.mListAppInfo) directories.add(app.getTwoFolderPath());
		for (String path : directories) {
			CheckBox item = DirectoryFilterBinding.inflate(host.getLayoutInflater(), filterRGTwoDir, false).getRoot();
			item.setText(path);
			filterRGTwoDir.addView(item);
			item.setOnCheckedChangeListener((button, checked) -> {
				if (adapter.dontFilter) return;
				if (checked) adapter.filters.directories.add(path);
				else adapter.filters.directories.remove(path);
				boolean all = adapter.filters.directories.isEmpty();
				adapter.filters.filterAllTwoDir = all;
				filter_CB_AllTwoDir.setChecked(all);
				adapter.drawerFilterAppInfo();
			});
		}
		filter_CB_AllTwoDir.setOnClickListener(v -> {
			adapter.dontFilter = true;
			resetDirectories(filterRGTwoDir, adapter.filters);
			adapter.dontFilter = false;
			adapter.drawerFilterAppInfo();
		});
		// █排序一栏，RadioGroup监听事件
		RadioGroup sortRG = views.sortRadioGroup;
		int selSort = (host.defSortValue == 999 ? host.saveSortValue : host.defSortValue) / 10;// 如果为记住，则设置默认选中// 取第一个数字
		switch (selSort) {
			case 1:
				sortRG.check(R.id.sort_name);
				break;
			case 2:
				sortRG.check(R.id.sort_pkg);
				break;
			case 3:
				sortRG.check(R.id.sort_install_date);
				break;
			case 4:
				sortRG.check(R.id.sort_update_date);
				break;
			case 5:
				sortRG.check(R.id.sort_apk_size);
				break;
		}
		sortRG.setOnCheckedChangeListener((group,checkedId) -> {
			int selSort1 = 1;
			if (checkedId == R.id.sort_name) {
				if (isSortAzOrZa) {
					selSort1 = 11;
				} else {
					selSort1 = 12;
				}
			} else if (checkedId == R.id.sort_pkg) {
				if (isSortAzOrZa) {
					selSort1 = 21;
				} else {
					selSort1 = 22;
				}
			} else if (checkedId == R.id.sort_install_date) {
				if (isSortAzOrZa) {
					selSort1 = 31;
				} else {
					selSort1 = 32;
				}
			} else if (checkedId == R.id.sort_update_date) {
				if (isSortAzOrZa) {
					selSort1 = 41;
				} else {
					selSort1 = 42;
				}
			} else if (checkedId == R.id.sort_apk_size) {
				if (isSortAzOrZa) {
					selSort1 = 51;
				} else {
					selSort1 = 52;
				}
			}
			if (selSort1 != 1) {// 如果点击是以上id就继续干活
				AppSorter.mainListInfoSort(adapter.filterInfo,selSort1);
				AppSorter.mainListInfoSort(adapter.originalInfo,selSort1);
				adapter.getFilter().filter(adapter.keyWord);
				// 如果排序为记住上次状态，那么这里就保存一下
				if (host.defSortValue == 999) {
					SettingUtil.setSavedSort(selSort1);
				}
			}
		});
		// █顺序逆序，Button点击事件
		Button sortCB = views.sortCheck;
		isSortAzOrZa = (((host.defSortValue == 999 ? host.saveSortValue : host.defSortValue) % 10) == 1);// 如果为记住，则设置默认状态// 取第二个数字
		sortCB.setText(isSortAzOrZa ? R.string.ui_ascending : R.string.sort_descending);
		sortCB.setOnClickListener(v -> {
			isSortAzOrZa = !isSortAzOrZa;
			sortCB.setText(isSortAzOrZa ? R.string.ui_ascending : R.string.sort_descending);
			// 下面的为复制上面的内容，一样的逻辑
			int checkedId = sortRG.getCheckedRadioButtonId();
			int selSort1 = 1;
			if (checkedId == R.id.sort_name) {
				if (isSortAzOrZa) {
					selSort1 = 11;
				} else {
					selSort1 = 12;
				}
			} else if (checkedId == R.id.sort_pkg) {
				if (isSortAzOrZa) {
					selSort1 = 21;
				} else {
					selSort1 = 22;
				}
			} else if (checkedId == R.id.sort_install_date) {
				if (isSortAzOrZa) {
					selSort1 = 31;
				} else {
					selSort1 = 32;
				}
			} else if (checkedId == R.id.sort_update_date) {
				if (isSortAzOrZa) {
					selSort1 = 41;
				} else {
					selSort1 = 42;
				}
			} else if (checkedId == R.id.sort_apk_size) {
				if (isSortAzOrZa) {
					selSort1 = 51;
				} else {
					selSort1 = 52;
				}
			}
			if (selSort1 != 1) {// 如果点击是以上id就继续干活
				AppSorter.mainListInfoSort(adapter.filterInfo,selSort1);
				AppSorter.mainListInfoSort(adapter.originalInfo,selSort1);
				adapter.getFilter().filter(adapter.keyWord);
				// 如果排序为记住上次状态，那么这里就保存一下
				if (host.defSortValue == 999) {
					SettingUtil.setSavedSort(selSort1);
				}
			}
		});
		// █系统、用户 筛选
		RadioGroup filterRG1 = views.filterRGSystem;
		if (adapter.filters.remember) {
			int selFilter = adapter.filters.saved / 100;
			if (selFilter == 1) {
				filterRG1.check(R.id.filter_Rb_AllSU);
			} else if (selFilter == 2) {
				filterRG1.check(R.id.filter_RB_System);
			} else {
				filterRG1.check(R.id.filter_RB_User);
			}
		}// 如果为记住，则设置默认选中
		filterRG1.setOnCheckedChangeListener((group,checkedId) -> {
			int selFilter;
			if (checkedId == R.id.filter_Rb_AllSU) {
				selFilter = 1;
			} else if (checkedId == R.id.filter_RB_System) {
				selFilter = 2;
			} else if (checkedId == R.id.filter_RB_User) {
				selFilter = 3;
			} else {
				selFilter = 4;
			}
			adapter.filters.filterSystemInfo = selFilter;
			adapter.drawerFilterAppInfo();    // 筛选
			// 判断是否需要保存筛选状态
			if (adapter.filters.remember) {
				adapter.filters.saved = selFilter * 100 + adapter.filters.saved % 100;// 百 + 十个
				SettingUtil.setSavedFilter(adapter.filters.saved);
			}
		});
		// █停用、未停用 筛选
		RadioGroup filterRG2 = views.filterRGFileExt;
		if (adapter.filters.remember) {
			int selFilter = (adapter.filters.saved % 100) / 10;
			if (selFilter == 1) {
				filterRG2.check(R.id.filter_Rb_AllFrozen);
			} else if (selFilter == 2) {
				filterRG2.check(R.id.filter_RB_Frozen);
			} else if (selFilter == 3) {
				filterRG2.check(R.id.filter_RB_NotFrozen);
			}
		}// 如果为记住，则设置默认选中
		filterRG2.setOnCheckedChangeListener((group,checkedId) -> {
			int selFilter;
			if (checkedId == R.id.filter_Rb_AllFrozen) {
				selFilter = 1;
			} else if (checkedId == R.id.filter_RB_Frozen) {
				selFilter = 2;
			} else {
				selFilter = 3;
			}
			adapter.filters.filterFrozenInfo = selFilter;
			adapter.drawerFilterAppInfo();    // 筛选
			// 判断是否需要保存筛选状态
			if (adapter.filters.remember) {
				adapter.filters.saved = (adapter.filters.saved / 100) * 100 + selFilter * 10 + adapter.filters.saved % 10;// 百 + 十 + 个
				SettingUtil.setSavedFilter(adapter.filters.saved);
			}
		});
		// █是否适配图标包 筛选
		RadioGroup filterRGIcon1 = views.filterRGPkgIcon;
		CheckBox cb_Label_HasIconroot = views.filterLabelCBHasIcon;
		cb_Label_HasIconroot.setOnCheckedChangeListener(
				(buttonView,isChecked) -> filterRGIcon1.setVisibility(isChecked ? View.VISIBLE : View.GONE));
		filterRGIcon1.setOnCheckedChangeListener((group,checkedId) -> {
			if (!host.isUseIconThemePkg) {
				host.showMessage(host.getString(R.string.icon_pack_unset));
				return;
			}
			if (!host.mIsIconLoadDone) {
				host.showMessage(host.getString(R.string.icons_loading));
				return;
			}
			int selFilter;
			if (checkedId == R.id.filter_Rb_AllPkgHasIcon) {
				selFilter = 1;
			} else if (checkedId == R.id.filter_RB_PkgHas1) {
				selFilter = 2;
			} else {
				selFilter = 3;
			}
			adapter.filters.filterHasIcon1 = selFilter;
			adapter.drawerFilterAppInfo();    // 筛选
		});
		// █包安装来源 筛选
		RadioGroup filterRG3 = views.filterRGGoogle;
		CheckBox cb_Label_SourceInstaller = views.filterLabelCBSource;
		cb_Label_SourceInstaller.setOnCheckedChangeListener(
				(buttonView,isChecked) -> filterRG3.setVisibility(isChecked ? View.VISIBLE : View.GONE));
		filterRG3.setOnCheckedChangeListener((group,checkedId) -> {
			int selFilter;
			if (checkedId == R.id.filter_Rb_AllSource) {
				selFilter = 1;
			} else if (checkedId == R.id.filter_RB_GooglePlay) {
				selFilter = 2;
			} else if (checkedId == R.id.filter_RB_PkgInstaller) {
				selFilter = 3;
			} else if (checkedId == R.id.filter_RB_Chrome) {
				selFilter = 4;
			} else if (checkedId == R.id.filter_RB_OthersSource) {
				selFilter = 5;
			} else {
				selFilter = 6;
			}
			adapter.filters.filterGoogleInfo = selFilter;
			adapter.drawerFilterAppInfo();    // 筛选
			// 因为google是新线程查询的，所以开始筛选里去掉这一项，避免打开软件列表闪烁
		});
		CheckBox cb_Label_TargetSdk = views.filterLabelCBTargetSdk;
		CheckBox cb_Label_MinSdk = views.filterLabelCBMinSdk;
		adapter.dontFilter = true;
		bindSdk(true, cb_Label_TargetSdk, views.targetsdkRange, views.sortTargetsdk1, views.sortTargetsdk2,
				views.seekbar2);
		if (Build.VERSION.SDK_INT >= 24) {
			bindSdk(false, cb_Label_MinSdk, views.minsdkRange, views.sortMinsdk1, views.sortMinsdk2, views.seekbar3);
		} else {
			cb_Label_MinSdk.setVisibility(View.GONE);
			views.minsdkRange.setVisibility(View.GONE);
			views.seekbar3.setVisibility(View.GONE);
		}
		adapter.dontFilter = false;
		// █重置筛选，Button点击事件
		Button resetBtn = views.leftDrawerBtnResetFilter;
		resetBtn.setOnClickListener(v -> {
			adapter.dontFilter = true;
			adapter.filters.filterSystemInfo = 1;
			adapter.filters.filterFrozenInfo = 1;
			adapter.filters.filterHasIcon1 = 1;
			adapter.filters.filterGoogleInfo = 1;
			resetDirectories(filterRGTwoDir, adapter.filters);
			views.seekbar2.reset();
			views.seekbar3.reset();
			filterRGIcon1.check(R.id.filter_Rb_AllPkgHasIcon);
			filterRG1.check(R.id.filter_Rb_AllSU);
			filterRG2.check(R.id.filter_Rb_AllFrozen);
			filterRG3.check(R.id.filter_Rb_AllSource);
			adapter.dontFilter = false;
			adapter.drawerFilterAppInfo();    // 筛选
		});
		// █全部展开、折叠
		CheckBox cb_Label_AllExpand = views.filterLabelCBAllExpand;
		cb_Label_AllExpand.setOnCheckedChangeListener((buttonView,isChecked) -> {
			cb_Label_AllExpand.setText(isChecked ? R.string.collapse_filters : R.string.ui_expand_all);
			cb_Label_MinSdk.setChecked(isChecked);
			cb_Label_TargetSdk.setChecked(isChecked);
			cb_Label_HasIconroot.setChecked(isChecked);
			cb_Label_ApkTwoDir.setChecked(isChecked);
			cb_Label_SourceInstaller.setChecked(isChecked);
		});
		cb_Label_AllExpand.setChecked(SettingUtil.expandExtraFilters());
		// 仿状态栏view, 不同机型的状态栏高度不一样，要获取高度，再设置
		View mTvBlankStats = views.drawerStatusBar;
		ViewGroup.LayoutParams lpTv = mTvBlankStats.getLayoutParams();
		lpTv.height = ScreenUtil.getStatusBarHeight(host);
		mTvBlankStats.setLayoutParams(lpTv);

		drawer.setContentView(root);
		Window dialogWindow = drawer.getWindow();
		dialogWindow.setGravity(53);                                    // 设置dialog为靠着屏幕边缘

		// 因为是dialog仿drawer，所以dialog的动画受到速度乘数的影响
		// 所以这里要分别对这些速度乘数（获取系统设置里的窗口动画速度）做判断
		// 尽可能的把dialog动画速度还原成 1.0 倍时的速度 分别判断 0.75(1) 0.5 0.25
		if (host.animatorScale > 0.6f) {
			dialogWindow.setWindowAnimations(R.style.DialogAnimationRight_1);    // 添加进出动画
		} else if (host.animatorScale > 0.3f) {
			dialogWindow.setWindowAnimations(R.style.DialogAnimationRight_05);    // 添加进出动画
		} else {
			dialogWindow.setWindowAnimations(R.style.DialogAnimationRight_025);    // 添加进出动画
		}

		WindowManager.LayoutParams lp = dialogWindow.getAttributes();    // 获取dialog当前的参数值
		// 透明导航栏的处理
		dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
		ThemeUtil.styleOverlayBars(dialogWindow, host.isWhiteTheme, host.isDarkMode);
		// 更改dialog的宽度, 需判断当前是否横屏, 以此确定应是屏幕宽度的几成（设置项）
		if (dm.widthPixels > dm.heightPixels) {
			lp.width = (int) (dm.widthPixels * host.drawerHorWidth);
		} else {
			lp.width = (int) (dm.widthPixels * host.drawerWidth);
		}
		lp.height = ScreenUtil.getDrawerHeight(host);
		dialogWindow.setAttributes(lp);
		FilterCount.bind(drawer, adapter, views.tvListSize);
	}

	private static void resetDirectories(RadioGroup group, AppFilters filters) {
		filters.filterAllTwoDir = true;
		filters.directories.clear();
		for (int i = 0; i < group.getChildCount(); i++) ((CheckBox) group.getChildAt(i)).setChecked(i == 0);
	}

	private void bindSdk(boolean target, CheckBox label, View range, TextView first, TextView last, DoubleSeekBar bar) {
		label.setOnCheckedChangeListener((button, expanded) -> {
			range.setVisibility(expanded ? View.VISIBLE : View.GONE);
			bar.setVisibility(expanded ? View.VISIBLE : View.GONE);
		});
		MainAppAdapter adapter = host.appAdapter;
		int[] levels = AppFilters.sdkLevels(adapter.originalInfo, Build.VERSION.SDK_INT, target);
		bar.setLevels(levels, (low, high, committed) -> {
			first.setText(sdkLabel(low));
			last.setText(sdkLabel(high));
			if (!committed) return;
			// A reset must also include unknown or newly discovered SDKs after the drawer was created.
			if (low == levels[0] && high == levels[levels.length - 1]) {
				low = 0;
				high = Integer.MAX_VALUE;
			}
			if (target) {
				adapter.filters.filterTargetLow = low;
				adapter.filters.filterTargetBig = high;
			} else {
				adapter.filters.filterMinLow = low;
				adapter.filters.filterMinBig = high;
			}
			adapter.drawerFilterAppInfo();
		});
	}

	private String sdkLabel(int api) {
		if (api == 0) return host.getString(R.string.sdk_unknown);
		String version = AndroidVersionUtil.mVersionCodesMap.get(api);
		if (version == null && api == Build.VERSION.SDK_INT) version = "Android " + Build.VERSION.RELEASE;
		return version == null ? host.getString(R.string.api_value, api)
				: host.getString(R.string.sdk_endpoint, api, version);
	}
}
