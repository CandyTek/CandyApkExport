package com.lrqibazc.apkexport.ui.settings;

import com.lrqibazc.apkexport.databinding.ActivityNormalListviewBinding;

import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.ui.base.BaseActivity;
//███████████████ 索引　索引　索引 ███████████████

// onCreate()
// onWindowFocusChanged()
// get_View()

// ListView列表_点击事件

// 菜单_初始化
// 菜单_方法相关

//███████████████ 索引　索引　索引 ███████████████

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import com.lrqibazc.apkexport.view.AppRowViews;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ListView;

import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.io.File;

/** 软件主界面的 ITEM 样式选择设置 */
public class ListItemStyleActivity extends BaseActivity {
	private ActivityNormalListviewBinding binding;
	private static final String TAG = "ListItemStyleActivity";

	private ListView listview;

	private boolean firstWindowFocusChanged = true;

	private MyAdapter mAppAdapter;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 更改主题
		setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this,0);
		binding = ActivityNormalListviewBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this,1);
		int saveThemeValue = SettingUtil.itemStyle();

		// 调整界面细节
		ThemeUtil.setMDTheme(this);
		ThemeUtil.setActionBarHomeIndicatorClose(this);	// 设置 ActionBar Home 向上导航

		listview = binding.listviewApp2333;
		if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) listview.setSelector(android.R.color.transparent);
		listview.setChoiceMode(AbsListView.CHOICE_MODE_SINGLE);
		mAppAdapter = new MyAdapter(this);
		listview.setAdapter(mAppAdapter);
		// 立刻滑到列表位置（设置项的值）
		int sizeTemp = mAppAdapter.styleItemId.length;
		int positionValueTemp = 0;
		for (int i = 0; i < sizeTemp; i++) {
			if (mAppAdapter.styleItemId[i] == saveThemeValue) {
				positionValueTemp = i * MyAdapter.MULTIPLE;
				break;
			}
		}
		if(positionValueTemp <= mAppAdapter.getCount()) listview.setSelection(positionValueTemp);
		//	// ListView列表_点击事件
	}

	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式
		if (firstWindowFocusChanged){
			firstWindowFocusChanged = false;
			if(SettingUtil.isTransTopBar) {
				// 设置高度 假标题栏
				ScreenUtil.setViewHeight(binding.topBarSpace,listview.getPaddingTop());
			}
		}
	}

	//██ 菜单_初始化 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_hide, menu);
		return true;
	}

	//██ 菜单_方法相关 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == R.id.confirm1) {
			if(listview.getCheckedItemPosition() == -1){
				ShowToast.toast(this, getString(R.string.select_style));
				return true;
			}
			SettingUtil.setItemStyle(mAppAdapter.styleItemId[listview.getCheckedItemPosition()/ MyAdapter.MULTIPLE]);
			ShowToast.toast(this,getString(R.string.changes_saved));
			setResult(RESULT_OK);
			this.finish();
			return true;
		} else if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	private static class MyAdapter extends BaseAdapter{
		private final LayoutInflater inflater;
		private final String pkg, nowDate, version, appSize;
		private final int[] styleItemId;
		private final String[] styleItemName;
		private final int size, totalSize;
		private final Bitmap icon;
		private static final int MULTIPLE = 9;

		public MyAdapter(Context context) {
			inflater = LayoutInflater.from(context);
			pkg = context.getPackageName();
			version = BuildConfig.VERSION_CODE +"("+BuildConfig.VERSION_NAME+")";
			appSize = SettingUtil.getFormatSize(new File(context.getApplicationInfo().sourceDir).length());
			styleItemId = ThemeUtil.StringToIntArray(context.getResources().getStringArray(R.array.ItemStylesId));
			styleItemName = context.getResources().getStringArray(R.array.ItemStyles);
			size = styleItemId.length;
			totalSize = styleItemId.length * MULTIPLE;
			Drawable drawable;
			try {drawable = context.getPackageManager().getApplicationIcon(context.getPackageName());}
			catch (Exception ignored) {drawable = context.getPackageManager().getDefaultActivityIcon();}
			icon = BitmapUtil.drawableToBitmap(drawable, 192);
			java.text.DateFormat date = new java.text.SimpleDateFormat("yyyy-M-d", java.util.Locale.ROOT);
			date.setTimeZone(java.util.TimeZone.getTimeZone("GMT+08:00"));
			nowDate = date.format(new java.util.Date());
		}

		@Override
		public int getCount() { return totalSize; }

		// 每个convert view都会调用此方法，获得当前所需要的view样式
		@Override
		public int getItemViewType(int position) { return position / MULTIPLE; }

		// 返回样式的数量
		@Override
		public int getViewTypeCount() { return size; }

		@Override
		public Object getItem(int position) { return position; }

		@Override
		public long getItemId(int position) {return position;}

		@Override
		public View getView(int position, View convertView, ViewGroup parent) {
			// get_View
			AppRowViews holder;
			int type = getItemViewType(position);
			if(convertView == null) {
				// 按当前所需的样式，确定布局
				int layout = ThemeUtil.getListItemStyle(styleItemId[type]);
				convertView = inflater.inflate(layout, parent, false);
				holder = new AppRowViews(convertView, layout);
				holder.tvPkgName.setText(pkg);
				holder.appIcon.setImageBitmap(icon);
				holder.tvAppVersion.setText(version);
				holder.tvAppSize.setText(appSize);
				holder.tvAppTime.setText(nowDate);
				convertView.setTag(holder);
			} else {
				holder = (AppRowViews) convertView.getTag();
			}
			//设置资源
			holder.tvAppLabel.setText(styleItemName[type]);
			return convertView;
		}

	}
}
