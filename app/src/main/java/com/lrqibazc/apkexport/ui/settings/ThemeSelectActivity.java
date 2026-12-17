package com.lrqibazc.apkexport.ui.settings;

import com.lrqibazc.apkexport.databinding.ListitemThemeBinding;

import com.lrqibazc.apkexport.databinding.ListitemThemeWhiteBinding;

import com.lrqibazc.apkexport.databinding.ActivitySelThemeBinding;

import com.lrqibazc.apkexport.util.ColorUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

//███████████████ 索引　索引　索引 ███████████████

// onCreate()
// onWindowFocusChanged()
// get_View()

// ListView列表_点击事件
// 悬浮按钮_点击事件

//███████████████ 索引　索引　索引 ███████████████

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

public class ThemeSelectActivity extends Activity {
	private ActivitySelThemeBinding binding;
	private boolean isExpandFloatBtn = false;
	private MyAdapter myAdapter;
	private ListView listview;
	private boolean firstWindowFocusChanged = true;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 只有夜间模式才更改主题
		if(SettingUtil.isDarkMode) setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this,0);
		binding = ActivitySelThemeBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		//调整界面细节
		ThemeUtil.setMDThemeNoActionBar(this);

		//获取设置项
		int saveThemeValue = SettingUtil.selectedTheme();
		boolean egg = SettingUtil.extraColors();//是否 启用彩蛋

		listview = binding.listviewApp2333;
		ImageButton imgBtn1= binding.themeImgBtn1;
		ImageButton imgBtn2= binding.themeImgBtn2;
		ImageButton imgBtn3= binding.themeImgBtn3;
		//listview.dispatchNestedScroll()

		// 创建表头
		final LayoutInflater inflater = LayoutInflater.from(this);
		ListitemThemeWhiteBinding header = ListitemThemeWhiteBinding.inflate(inflater);
		if (egg) header.tvColorName.setText(getResources().getStringArray(R.array.theme_nicknames)[0]);
		// 表头的点击
		header.themeListHeaderLin1.setOnClickListener(view -> {
			Intent returnIntent = new Intent();
			returnIntent.putExtra("darkMode", SettingUtil.isDarkMode);
			returnIntent.putExtra("mainTheme", SettingUtil.mainTheme);
			returnIntent.putExtra("realTheme", 0);
			setResult(RESULT_OK, returnIntent);
			SettingUtil.setSelectedTheme(0);
			finish();
		});
		listview.setOnItemClickListener((parent, view, position, id) -> {
			// ListView列表_点击事件
			Intent returnIntent = new Intent();
			returnIntent.putExtra("darkMode", SettingUtil.isDarkMode);
			returnIntent.putExtra("mainTheme", SettingUtil.mainTheme);
			returnIntent.putExtra("realTheme", position);
			setResult(RESULT_OK, returnIntent);
			SettingUtil.setSelectedTheme(position);
			finish();
		});
		listview.addHeaderView(header.getRoot(),null,false);
		myAdapter = new MyAdapter(this,egg);
		listview.setAdapter(myAdapter);
		// 立刻滑到列表位置（设置项的值）
		if(saveThemeValue <= myAdapter.getCount()) listview.setSelection(saveThemeValue);
		// 添加动画，右下角悬浮按钮
		AnimatorSet set=new AnimatorSet();
		set.playTogether(ObjectAnimator.ofFloat(imgBtn1,"rotation",0,135));//绕中心点逆时针旋转
		set.setDuration(200);
		AnimatorSet set2=new AnimatorSet();
		set2.playTogether(ObjectAnimator.ofFloat(imgBtn1,"rotation",-135,0));//绕中心点逆时针旋转
		set2.setDuration(200);
		LinearLayout headViewTop1 = header.colorTopbar1;
		LinearLayout headViewAppItem = header.themeAppItem;
		// 悬浮按钮_点击事件
		Runnable closeOptions = () -> {
			isExpandFloatBtn = false;
			imgBtn1.setContentDescription(getString(R.string.ui_more_actions));
			set2.start();
			imgBtn2.setVisibility(View.GONE);
			imgBtn3.setVisibility(View.GONE);
		};
		imgBtn1.setOnClickListener(view -> {
			if (isExpandFloatBtn) {
				closeOptions.run();
			} else {
				isExpandFloatBtn = true;
				imgBtn1.setContentDescription(getString(R.string.theme_less));
				set.start();
				imgBtn2.setVisibility(View.VISIBLE);
				imgBtn3.setVisibility(View.VISIBLE);
			}
		});
		imgBtn2.setOnClickListener(view -> {
			myAdapter.isDarkStatusBar = !myAdapter.isDarkStatusBar;
			myAdapter.notifyDataSetChanged();
			headViewTop1.setBackgroundColor(myAdapter.isDarkStatusBar ? ColorUtil.darken(0xffffffff, 10):0xffffffff);

			imgBtn2.setContentDescription(getString(myAdapter.isDarkStatusBar
					? R.string.theme_status_light : R.string.ui_dark_status_bar));
			closeOptions.run();
		});
		imgBtn3.setOnClickListener(view -> {
			myAdapter.isExpand = !myAdapter.isExpand;
			myAdapter.notifyDataSetChanged();
			headViewAppItem.setVisibility(myAdapter.isExpand ?View.VISIBLE:View.GONE);

			imgBtn3.setContentDescription(getString(myAdapter.isExpand
					? R.string.theme_collapse : R.string.ui_expand_list));
			closeOptions.run();
		});
	}

	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式 的空白占用
		if (firstWindowFocusChanged){
			firstWindowFocusChanged=false;
			//更改主界面 悬浮按钮的位置
			if(SettingUtil.isTransNavBar) {
				ScreenUtil.setViewHeight(binding.mainBlankSpace1,(int)(28* ScreenUtil.getDensity(this))+listview.getPaddingBottom());
			}
		}
	}

	//██ 列表数据 ██ 这个和保存的 主题值，是对应的上的
	private static HashMap<Integer,Integer> initAppList(Context context) {
		HashMap<Integer,Integer> mapMainColor = new HashMap<>();
		mapMainColor.put( 0,Color.rgb(254,254,254));
		mapMainColor.put( 1,context.getResources().getColor(R.color.blue_grey_primary));
		mapMainColor.put( 2,context.getResources().getColor(R.color.blue_primary));
		mapMainColor.put( 3,context.getResources().getColor(R.color.brown_primary));
		mapMainColor.put( 4,context.getResources().getColor(R.color.deep_purple_primary));
		mapMainColor.put( 5,context.getResources().getColor(R.color.green_primary));
		mapMainColor.put( 6,context.getResources().getColor(R.color.pink_primary));
		mapMainColor.put( 7,context.getResources().getColor(R.color.red_primary));
		mapMainColor.put( 8,context.getResources().getColor(R.color.yellow_primary));
		mapMainColor.put( 9,context.getResources().getColor(R.color.black_primary));
		mapMainColor.put( 10,context.getResources().getColor(R.color.pink2_primary));
		mapMainColor.put( 11,context.getResources().getColor(R.color.md_red_500));
		mapMainColor.put( 12,context.getResources().getColor(R.color.md_pink_500));
		mapMainColor.put( 13,context.getResources().getColor(R.color.md_purple_500));
		mapMainColor.put( 14,context.getResources().getColor(R.color.md_deep_purple_500));
		mapMainColor.put( 15,context.getResources().getColor(R.color.md_indigo_500));
		mapMainColor.put( 16,context.getResources().getColor(R.color.md_blue_500));
		mapMainColor.put( 17,context.getResources().getColor(R.color.md_light_blue_500));
		mapMainColor.put( 18,context.getResources().getColor(R.color.md_cyan_500));
		mapMainColor.put( 19,context.getResources().getColor(R.color.md_teal_500));
		mapMainColor.put( 20,context.getResources().getColor(R.color.md_green_500));
		mapMainColor.put( 21,context.getResources().getColor(R.color.md_light_green_500));
		mapMainColor.put( 22,context.getResources().getColor(R.color.md_lime_500));
		mapMainColor.put( 23,context.getResources().getColor(R.color.md_yellow_500));
		mapMainColor.put( 24,context.getResources().getColor(R.color.md_amber_500));
		mapMainColor.put( 25,context.getResources().getColor(R.color.md_orange_500));
		mapMainColor.put( 26,context.getResources().getColor(R.color.md_deep_orange_500));
		mapMainColor.put( 27,context.getResources().getColor(R.color.md_brown_500));
		mapMainColor.put( 28,context.getResources().getColor(R.color.md_grey_500));
		mapMainColor.put( 29,context.getResources().getColor(R.color.md_blue_grey_500));

		mapMainColor.put( 30,context.getResources().getColor(R.color.flat_turquoise));
		mapMainColor.put( 31,context.getResources().getColor(R.color.flat_greensea));
		mapMainColor.put( 32,context.getResources().getColor(R.color.flat_emerland));
		mapMainColor.put( 33,context.getResources().getColor(R.color.flat_nephritis));
		mapMainColor.put( 34,context.getResources().getColor(R.color.flat_peterriver));
		mapMainColor.put( 35,context.getResources().getColor(R.color.flat_belizehole));
		mapMainColor.put( 36,context.getResources().getColor(R.color.flat_amethyst));
		mapMainColor.put( 37,context.getResources().getColor(R.color.flat_wisteria));
		mapMainColor.put( 38,context.getResources().getColor(R.color.flat_wetasphalt));
		mapMainColor.put( 39,context.getResources().getColor(R.color.flat_midnightblue));
		mapMainColor.put( 40,context.getResources().getColor(R.color.flat_sunflower));
		mapMainColor.put( 41,context.getResources().getColor(R.color.flat_orange));
		mapMainColor.put( 42,context.getResources().getColor(R.color.flat_carrot));
		mapMainColor.put( 43,context.getResources().getColor(R.color.flat_pumpkin));
		mapMainColor.put( 44,context.getResources().getColor(R.color.flat_alizarin));
		mapMainColor.put( 45,context.getResources().getColor(R.color.flat_pomegranate));
		mapMainColor.put( 46,context.getResources().getColor(R.color.flat_clouds));
		mapMainColor.put( 47,context.getResources().getColor(R.color.flat_silver));
		mapMainColor.put( 48,context.getResources().getColor(R.color.flat_concrete));
		mapMainColor.put( 49,context.getResources().getColor(R.color.flat_asbestos));

		mapMainColor.put( 50,context.getResources().getColor(R.color.metro_lime));
		mapMainColor.put( 51,context.getResources().getColor(R.color.metro_green));
		mapMainColor.put( 52,context.getResources().getColor(R.color.metro_emerald));
		mapMainColor.put( 53,context.getResources().getColor(R.color.metro_teal));
		mapMainColor.put( 54,context.getResources().getColor(R.color.metro_cyan));
		mapMainColor.put( 55,context.getResources().getColor(R.color.metro_cobalt));
		mapMainColor.put( 56,context.getResources().getColor(R.color.metro_indigo));
		mapMainColor.put( 57,context.getResources().getColor(R.color.metro_violet));
		mapMainColor.put( 58,context.getResources().getColor(R.color.metro_pink));
		mapMainColor.put( 59,context.getResources().getColor(R.color.metro_magenta));
		mapMainColor.put( 60,context.getResources().getColor(R.color.metro_crimson));
		mapMainColor.put( 61,context.getResources().getColor(R.color.metro_red));
		mapMainColor.put( 62,context.getResources().getColor(R.color.metro_orange));
		mapMainColor.put( 63,context.getResources().getColor(R.color.metro_amber));
		mapMainColor.put( 64,context.getResources().getColor(R.color.metro_yellow));
		mapMainColor.put( 65,context.getResources().getColor(R.color.metro_brown));
		mapMainColor.put( 66,context.getResources().getColor(R.color.metro_olive));
		mapMainColor.put( 67,context.getResources().getColor(R.color.metro_steel));
		mapMainColor.put( 68,context.getResources().getColor(R.color.metro_mauve));
		mapMainColor.put( 69,context.getResources().getColor(R.color.metro_sienna));

		mapMainColor.put( 70,context.getResources().getColor(R.color.Social_Facebook));
		mapMainColor.put( 71,context.getResources().getColor(R.color.Social_Messenger));
		mapMainColor.put( 72,context.getResources().getColor(R.color.Social_Twitter));
		mapMainColor.put( 73,context.getResources().getColor(R.color.Social_LinkedIn));
		mapMainColor.put( 74,context.getResources().getColor(R.color.Social_Skype));
		mapMainColor.put( 75,context.getResources().getColor(R.color.Social_Dropbox));
		mapMainColor.put( 76,context.getResources().getColor(R.color.Social_Wordpress));
		mapMainColor.put( 77,context.getResources().getColor(R.color.Social_Vimeo));
		mapMainColor.put( 78,context.getResources().getColor(R.color.Social_SlideShare));
		mapMainColor.put( 79,context.getResources().getColor(R.color.Social_VK));
		mapMainColor.put( 80,context.getResources().getColor(R.color.Social_Tumblr));
		mapMainColor.put( 81,context.getResources().getColor(R.color.Social_Yahoo));
		mapMainColor.put( 82,context.getResources().getColor(R.color.Social_Pinterest));
		mapMainColor.put( 83,context.getResources().getColor(R.color.Social_Youtube));
		mapMainColor.put( 84,context.getResources().getColor(R.color.Social_Reddit));
		mapMainColor.put( 85,context.getResources().getColor(R.color.Social_Quora));
		mapMainColor.put( 86,context.getResources().getColor(R.color.Social_Yelp));
		mapMainColor.put( 87,context.getResources().getColor(R.color.Social_Weibo));
		mapMainColor.put( 88,context.getResources().getColor(R.color.Social_ProductHunt));
		mapMainColor.put( 89,context.getResources().getColor(R.color.Social_HackerNews));
		mapMainColor.put( 90,context.getResources().getColor(R.color.Social_Soundcloud));
		mapMainColor.put( 91,context.getResources().getColor(R.color.Social_Blogger));
		mapMainColor.put( 92,context.getResources().getColor(R.color.Social_SnapChat));
		mapMainColor.put( 93,context.getResources().getColor(R.color.Social_WhatsApp));
		mapMainColor.put( 94,context.getResources().getColor(R.color.Social_WeChat));
		mapMainColor.put( 95,context.getResources().getColor(R.color.Social_Line));
		mapMainColor.put( 96,context.getResources().getColor(R.color.Social_Medium));
		mapMainColor.put( 97,context.getResources().getColor(R.color.Social_Vine));
		mapMainColor.put( 98,context.getResources().getColor(R.color.Social_Slack));
		mapMainColor.put( 99,context.getResources().getColor(R.color.Social_Instagram));
		mapMainColor.put( 100,context.getResources().getColor(R.color.Social_Dribbble));
		mapMainColor.put( 101,context.getResources().getColor(R.color.Social_Flickr));
		mapMainColor.put( 102,context.getResources().getColor(R.color.Social_FourSquare));
		mapMainColor.put( 103,context.getResources().getColor(R.color.Social_TikTok));
		mapMainColor.put( 104,context.getResources().getColor(R.color.Social_Behance));

		mapMainColor.put( 105,context.getResources().getColor(R.color.pinterest_pink_11));
		mapMainColor.put( 106,context.getResources().getColor(R.color.pinterest_pink_13));
		mapMainColor.put( 107,context.getResources().getColor(R.color.pinterest_pink_15));
		mapMainColor.put( 108,context.getResources().getColor(R.color.pinterest_pink_17));
		mapMainColor.put( 109,context.getResources().getColor(R.color.pinterest_pink_21));
		mapMainColor.put( 110,context.getResources().getColor(R.color.pinterest_pink_23));
		mapMainColor.put( 111,context.getResources().getColor(R.color.pinterest_pink_25));
		mapMainColor.put( 112,context.getResources().getColor(R.color.pinterest_pink_27));
		mapMainColor.put( 113,context.getResources().getColor(R.color.pinterest_pink_31));
		mapMainColor.put( 114,context.getResources().getColor(R.color.pinterest_pink_33));
		mapMainColor.put( 115,context.getResources().getColor(R.color.pinterest_pink_35));
		mapMainColor.put( 116,context.getResources().getColor(R.color.pinterest_pink_37));
		mapMainColor.put( 117,context.getResources().getColor(R.color.pinterest_pink_41));
		mapMainColor.put( 118,context.getResources().getColor(R.color.pinterest_pink_43));//14
		mapMainColor.put( 119,context.getResources().getColor(R.color.pinterest_pink_45));
		mapMainColor.put( 120,context.getResources().getColor(R.color.pinterest_pink_47));
		mapMainColor.put( 121,context.getResources().getColor(R.color.pinterest_pink_51));//17
		mapMainColor.put( 122,context.getResources().getColor(R.color.pinterest_pink_53));
		mapMainColor.put( 123,context.getResources().getColor(R.color.pinterest_pink_55));
		mapMainColor.put( 124,context.getResources().getColor(R.color.pinterest_pink_57));
		mapMainColor.put( 125,context.getResources().getColor(R.color.pinterest_pink_61));
		mapMainColor.put( 126,context.getResources().getColor(R.color.pinterest_pink_63));
		mapMainColor.put( 127,context.getResources().getColor(R.color.pinterest_pink_65));
		mapMainColor.put( 128,context.getResources().getColor(R.color.pinterest_pink_67));//24
		mapMainColor.put( 129,context.getResources().getColor(R.color.pinterest_pink_71));
		mapMainColor.put( 130,context.getResources().getColor(R.color.pinterest_pink_73));
		mapMainColor.put( 131,context.getResources().getColor(R.color.pinterest_pink_75));
		mapMainColor.put( 132,context.getResources().getColor(R.color.pinterest_pink_77));
		return mapMainColor;
	}

	private static class MyAdapter extends BaseAdapter {
		private final ArrayList<String> themeNameList = new ArrayList<>();
		private final HashMap<Integer,Integer> mapMainColor;// 主题颜色;
		private final LayoutInflater inflater;
		private boolean isDarkStatusBar = false;
		private boolean isExpand = false;

		public MyAdapter(Context context, boolean egg){
			String[] themeName = context.getResources().getStringArray(
					egg ? R.array.theme_nicknames : R.array.theme_colors);
			this.themeNameList.addAll(Arrays.asList(themeName));
			this.themeNameList.addAll(Arrays.asList(MATERIAL_COLORS));
			//列表数据
			this.mapMainColor = ThemeSelectActivity.initAppList(context);
			this.inflater = LayoutInflater.from(context);
		}

		@Override
		public int getCount() { return mapMainColor.size()-1; }

		@Override
		public Object getItem(int position) {
			return position;
		}

		@Override
		public long getItemId(int position) { return position; }

		@Override
		public View getView(int position, View convertView, ViewGroup parent) {
			// get_View
			ListitemThemeBinding row;
			if (convertView == null) {
				row = ListitemThemeBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				convertView = row.getRoot();
				convertView.setTag(row);
			} else {
				row = (ListitemThemeBinding) convertView.getTag();
			}
			row.tvColorName.setText(themeNameList.get(position+1));

			row.colorTopbar1.setBackgroundColor(isDarkStatusBar ? ColorUtil.darken(mapMainColor.get(position+1), 10):mapMainColor.get(position+1));
			row.colorTopbar2.setBackgroundColor(mapMainColor.get(position+1));
			row.themeAppItem.setVisibility(isExpand ?View.VISIBLE:View.GONE);
			return convertView;
		}

	}
	//██ 颜色名称 ██
	private static final String[] MATERIAL_COLORS = new String[]{"Red MD", "Pink MD", "Purple MD","Deep Purple MD","Indigo MD","Blue MD","Light Blue MD","Cyan MD","Teal MD",
			"Green MD","Light Green MD","Lime MD","Yellow MD","Amber MD","Orange MD","Deep Orange MD","Brown MD","Grey MD","Blue Grey MD",
			"Turquoise Flat", "Greensea Flat", "Emerland Flat", "Nephritis Flat", "Peterriver Flat", "Belizehole Flat", "Amethyst Flat", "Wisteria Flat",
			"Wetasphalt Flat", "Midnightblue Flat", "Sunflower Flat", "Orange Flat", "Carrot Flat", "Pumpkin Flat", "Alizarin Flat", "Pomegranate Flat",
			"Clouds Flat", "Silver Flat", "Concrete Flat", "Asbestos Flat",
			"Lime Metro", "Green Metro", "Emerald Metro", "Teal Metro", "Cyan Metro", "Cobalt Metro", "Indigo Metro", "Violet Metro", "Pink Metro",
			"Magenta Metro", "Crimson Metro", "Red Metro", "Orange Metro", "Amber Metro", "Yellow Metro", "Brown Metro", "Olive Metro", "Steel Metro",
			"Mauve Metro", "Sienna Metro",
			"Facebook", "Messenger", "Twitter", "LinkedIn", "Skype", "Dropbox", "Wordpress", "Vimeo", "SlideShare", "VK", "Tumblr", "Yahoo", "Pinterest",
			"Youtube", "Reddit", "Quora", "Yelp", "Weibo", "ProductHunt", "HackerNews", "Soundcloud", "Blogger", "SnapChat", "WhatsApp", "WeChat", "Line",
			"Medium", "Vine", "Slack", "Instagram", "Dribbble", "Flickr", "FourSquare", "TikTok", "Behance", "Pink-1", "Pink-2", "Pink-3", "Pink-4",
			"Pink-5", "Pink-6", "Pink-7", "Pink-8", "Pink-9", "Pink-10", "Pink-11", "Pink-12", "Pink-13", "Pink-14", "Pink-15", "Pink-16", "Pink-17",
			"Pink-18", "Pink-19", "Pink-20", "Pink-21", "Pink-22", "Pink-23", "Pink-24", "Pink-25", "Pink-26", "Pink-27", "Pink-28", "Pink-29", "Pink-30",
			"Pink-31", "Pink-32",
	};
}
