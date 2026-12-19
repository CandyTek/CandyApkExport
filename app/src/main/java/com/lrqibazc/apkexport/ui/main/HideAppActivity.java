package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.databinding.ListitemAppHiddenBinding;

import com.lrqibazc.apkexport.databinding.ActivityNormalListviewBinding;

import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ListFont;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.data.DatabaseHelper;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
//███████████████ 索引　索引　索引 ███████████████

// onCreate()
// onWindowFocusChanged()

// 获取所有隐藏的APP （getAppListData）
// javabean类_数据信息
// 排序主方法
// ListView列表_点击事件
// get_View()

// 菜单_初始化
// 菜单_方法相关

//███████████████ 索引　索引　索引 ███████████████

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class HideAppActivity extends BaseActivity {
	private ActivityNormalListviewBinding binding;
	private static final String TAG = "HideAppActivity";

	private ListView listview;

	private DatabaseHelper helper;
	private boolean firstWindowFocusChanged = true;
	private AppAdapter mAppAdapter;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 更改主题
		setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this,0);
		binding = ActivityNormalListviewBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this,1);

		// 调整界面细节
		ThemeUtil.setMDTheme(this);
		ThemeUtil.setActionBarHomeIndicatorClose(this);

		// 初始化，初始化控件
		helper = new DatabaseHelper(this);
		listview = binding.listviewApp2333;
		mAppAdapter = new AppAdapter(this, getAppListData(helper));
		listview.setAdapter(mAppAdapter);
		listview.setOnItemClickListener((parent, view, position, id) -> {
			// ListView列表_点击事件
			mAppAdapter.myAppInfos.remove(position);	// 移除 item
			mAppAdapter.notifyDataSetChanged();
		});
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

	//██ 获取所有隐藏的APP ██
	private static List<MyAppInfo> getAppListData(SQLiteOpenHelper helper) {
		// 读取数据库_获取应用
		List<MyAppInfo> myAppInfos = new ArrayList<>();
		try (Cursor cursor = helper.getReadableDatabase().query("hideinfo", null, null, null, null, null, null)) {
			while (cursor.moveToNext()) {
				myAppInfos.add(new MyAppInfo(cursor.getString(0),cursor.getString(1)));
			}
		}
		Collections.sort(myAppInfos, new AzSort());	// 排序
		return myAppInfos;
	}

	@Override
	protected void onDestroy() {
		if (helper != null) helper.close();
		super.onDestroy();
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
			SQLiteDatabase db = helper.getWritableDatabase();
			// 先删除整个表
			db.execSQL("delete from hideinfo");
			int sizeTemp = mAppAdapter.myAppInfos.size();
			if (sizeTemp != 0) {
				// 添加至数据库
				for (int i = 0; i < sizeTemp; i++) {
					ContentValues values = new ContentValues();
					values.put("AppHide", mAppAdapter.myAppInfos.get(i).getAppName());
					values.put("PkgHide", mAppAdapter.myAppInfos.get(i).getPkgName());
					db.insertWithOnConflict("hideinfo", null, values,SQLiteDatabase.CONFLICT_REPLACE);
				}
			}
			ShowToast.toast(this,getString(R.string.changes_saved));
			this.finish();
			return true;
		} else if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	private static class AppAdapter extends BaseAdapter {
		private final LayoutInflater inflater;
		private final List<MyAppInfo> myAppInfos;

		public AppAdapter(Context context, List<MyAppInfo> myAppInfos){
			this.inflater = LayoutInflater.from(context);
			this.myAppInfos = myAppInfos;
		}

		@Override
		public int getCount() { return myAppInfos.size(); }

		@Override
		public Object getItem(int position) { return myAppInfos.get(position); }

		@Override
		public long getItemId(int position) { return position; }

		@Override
		public View getView(int position, View convertView, ViewGroup parent) {
			// get_View
			ListitemAppHiddenBinding row;
			MyAppInfo myAppInfo = myAppInfos.get(position);
			if (convertView == null) {
				row = ListitemAppHiddenBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				ListFont.apply(row.tvAppName, row.tvPkgName);
				convertView = row.getRoot();
				convertView.setTag(row);
			} else {
				row = (ListitemAppHiddenBinding) convertView.getTag();
			}
			row.tvAppName.setText(myAppInfo.getAppName());
			row.tvPkgName.setText(myAppInfo.getPkgName());
			return convertView;
		}

	}

	//██ javabean类_数据信息 ██
	private static class MyAppInfo {
		private final String appName;
		private final String pkgName;

		public MyAppInfo(String appName,String pkg) {
			this.pkgName = pkg;
			this.appName = appName;
		}
		public String getAppName() {
			return appName;
		}
		public String getPkgName() {
			return pkgName;
		}
	}

	//██ 排序主方法 ██
	private static class AzSort implements Comparator<MyAppInfo> {
		@Override
		public int compare(MyAppInfo o1, MyAppInfo o2) {//两个参数是泛型的对象
			return Collator.getInstance(java.util.Locale.CHINA).compare(o1.getAppName(), o2.getAppName());
		}
	}
}
