package com.lrqibazc.apkexport.ui.main;

import android.text.InputType;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.SearchView;
import androidx.annotation.NonNull;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.SettingUtil;

/** Sets up the app list search view. */
final class AppSearchController {
	private final MainActivity host;

	AppSearchController(MainActivity host) {
		this.host = host;
	}

	private final Object mLock = new Object();

	void initSearchView() {
		if (host.searchView == null) {
			return;
		}
		if (!host.isDarkMode && !host.isWhiteTheme) {
			host.searchView.setBackground(host.getDrawable(R.drawable.bg_searchview2));
			host.searchView.setElevation(20);
			// 不建议使用 getResources（）.getIdentifier
			// 因为 Android 在编译时无法知道资源是否正在使用，因此在发布版本中混淆/最小化代码时可能会被删除。
			// 在这种情况下，您需要添加 proguard 规则来保留特定资源以避免将其删除。
			com.lrqibazc.apkexport.util.ScreenUtil.styleSearch(host.searchView);
		}

		host.searchView.setIconified(true);
		host.searchView.setIconifiedByDefault(true);
		host.searchView.setSubmitButtonEnabled(false);
		if (SettingUtil.englishKeyboard()) {
			host.searchView.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
		}

		host.searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
			@Override
			public boolean onQueryTextSubmit(String query) {
				host.searchView.clearFocus();  //可以收起键盘
				if (SettingUtil.openFirstSearchResult() && !host.isClickItemSubmit && host.appAdapter.mListAppInfo.size() > 0) {
					host.selectedPosition = 0;
					// ListView列表_点击事件
					host.selectedPackageName = host.appAdapter.mListAppInfo.get(host.selectedPosition).getPkgName();
					host.selectedLabel = host.appAdapter.mListAppInfo.get(host.selectedPosition).getLabel();
					// 点击item就当成是 搜索栏的提交，主要是把输入法按下去，不要再反复弹起
					host.dispatchQuickAction();
				}
				host.isNowIsInputSearchText = false;
				host.isClickItemSubmit = false;

				return false;
			}
			@Override
			public boolean onQueryTextChange(String newText) {
				host.isNowIsInputSearchText = true;
				host.appAdapter.getFilter().filter(TextUtils.isEmpty(newText) ? "" : newText);
				return false;
			}
		});

		host.menuItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
			@Override
			public boolean onMenuItemActionExpand(@NonNull MenuItem item) {
				host.getActionBar().setDisplayHomeAsUpEnabled(false);

				host.isNowIsInputSearchText = true;
				host.isClickItemSubmit = false;
				return true;
			}
			@Override
			public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
				host.getActionBar().setDisplayHomeAsUpEnabled(true);

				synchronized (mLock) {
					host.appAdapter.keyWord = "";
				}
				return true;
			}
		});
		// 这是监听 每次点击搜索框事件
		host.searchView.setOnQueryTextFocusChangeListener((view,b) -> {
			if (b) {
				host.isNowIsInputSearchText = true;
			}
		});
		if (host.isAutoOpenSearchView) {
			host.menuItem.expandActionView();
		}
	}
}
