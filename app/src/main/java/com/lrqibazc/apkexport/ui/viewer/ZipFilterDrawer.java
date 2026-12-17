package com.lrqibazc.apkexport.ui.viewer;

import com.lrqibazc.apkexport.databinding.ViewerDrawerSortBinding;

import com.lrqibazc.apkexport.ui.viewer.ZipViewerActivity.FileInfo;

import android.animation.AnimatorInflater;
import android.content.res.ColorStateList;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import com.lrqibazc.apkexport.R;
import android.app.Activity;
import android.widget.Adapter;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.view.FilterCount;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;
import android.app.Dialog;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Builds the sort and filter drawer of the APK contents screen. */
final class ZipFilterDrawer {
	private final Activity host;
	private final Adapter adapter;
	private final boolean darkMode;
	private Dialog drawer;

	interface Result {
		void show(List<FileInfo> filtered);
	}

	private final List<FileInfo> source;
	private final Result result;

	ZipFilterDrawer(Activity host, boolean darkMode, Adapter adapter, List<FileInfo> rows, Result result) {
		this.darkMode = darkMode;
		this.adapter = adapter;
		this.source = new ArrayList<>(rows);
		this.result = result;
		this.host = host;
	}

	private HashSet<String> setFilterExt = new HashSet<>();

	private HashSet<Integer> setFilterType =new HashSet<>();

	private boolean filterAllExtChecked = true;

	private boolean filterAllTypeChecked= true;

	private long filterSizeLess = -1;

	private long filterSizeGreater = -1;

	private long filterSpecFolder = 0;

	private long mFilterFileType = -1;

	private boolean mBoolSortAzZa =true;

	private CheckBox checkAllFileType;

	private boolean dontFilter = false;

	//██ 打开排序侧边栏 右边 dialog ██
	Dialog show() {
		if (drawer == null) {
			DisplayMetrics dm = new DisplayMetrics();
			WindowManager windowMgr = (WindowManager)host.getSystemService(Activity.WINDOW_SERVICE);
			windowMgr.getDefaultDisplay().getRealMetrics(dm);
			float dpi = dm.density;
			// 匹配夜间模式, 设置dialog主题
			drawer = new Dialog(host, darkMode ? R.style.Menutheme3_1 : R.style.Menutheme3);
			ViewerDrawerSortBinding views = ViewerDrawerSortBinding.inflate(LayoutInflater.from(host));
			LinearLayout root = views.getRoot();

			checkAllFileType = views.filterCBAllType;
			// █上面的排序一栏，RadioGroup监听事件
			RadioGroup sortRG =views.sortRadioGroup;
			sortRG.setOnCheckedChangeListener((group, checkedId) -> {
				int selSort1 = 1;
				if (checkedId == R.id.sort_name) {
					if(mBoolSortAzZa) selSort1 = 11;
					else selSort1 = 12;
				}else if(checkedId == R.id.sort_pkg){
					if(mBoolSortAzZa) selSort1 = 21;
					else selSort1 = 22;
				}else if(checkedId == R.id.sort_install_date){
					if(mBoolSortAzZa) selSort1 = 31;
					else selSort1 = 32;
				}else if(checkedId == R.id.sort_update_date){
					if(mBoolSortAzZa) selSort1 = 41;
					else selSort1 = 42;
				}else if(checkedId == R.id.sort_apk_size) {
					if(mBoolSortAzZa) selSort1 = 51;
					else selSort1 = 52;
				}

				if(selSort1 != 1) {// 如果点击是以上id就继续干活
					ZipViewerActivity.mainZipListInfoSort(source,selSort1);
					drawerFilterAppInfo();
				}
			});
			Button sortCB = views.sortCheck;
			sortCB.setText(mBoolSortAzZa? R.string.ui_ascending:R.string.sort_descending);
			sortCB.setOnClickListener(v -> {
				mBoolSortAzZa=!mBoolSortAzZa;
				sortCB.setText(mBoolSortAzZa? R.string.ui_ascending:R.string.sort_descending);
				// 下面的为复制上面的内容，一样的逻辑
				int checkedId = sortRG.getCheckedRadioButtonId();
				int selSort1 = 1;
				if (checkedId == R.id.sort_name) {
					if(mBoolSortAzZa) selSort1 = 11;
					else selSort1 = 12;
				}else if(checkedId == R.id.sort_pkg){
					if(mBoolSortAzZa) selSort1 = 21;
					else selSort1 = 22;
				}else if(checkedId == R.id.sort_install_date){
					if(mBoolSortAzZa) selSort1 = 31;
					else selSort1 = 32;
				}else if(checkedId == R.id.sort_update_date){
					if(mBoolSortAzZa) selSort1 = 41;
					else selSort1 = 42;
				}else if(checkedId == R.id.sort_apk_size) {
					if(mBoolSortAzZa) selSort1 = 51;
					else selSort1 = 52;
				}
				if(selSort1 != 1) {// 如果点击是以上id就继续干活
					ZipViewerActivity.mainZipListInfoSort(source,selSort1);
					drawerFilterAppInfo();
				}
			});

			// █all
			CheckBox filterCBAllExt = views.filterCBAllExt;
			filterCBAllExt.setOnCheckedChangeListener((buttonView, isChecked) -> {
				filterAllExtChecked =isChecked;
				drawerFilterAppInfo();
			});
			// █停用或未停用 筛选
			RadioGroup filterRGSize = views.filterRGFileSize;
			RadioGroup filterRGFolder = views.filterRGFolder1;
			RadioGroup filterRGExt = views.filterRGFileExt;
			int minTarget = host.getResources().getDimensionPixelSize(R.dimen.touch_target);
			int cbPLeft = (int)(20*dpi);
			int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
			int[] colors = new int[]{host.getResources().getColor(R.color.sortGreenDark), ThemeUtil.getAttrColor(host,R.attr.darkModeColor03)};
			ColorStateList colorStateList = new ColorStateList(states,colors);
			CompoundButton.OnCheckedChangeListener abc = (buttonView, isChecked) -> {
				if (isChecked) setFilterExt.add((String) buttonView.getText());
				else setFilterExt.remove((String) buttonView.getText());
				if (filterAllExtChecked) {
					filterCBAllExt.setChecked(false);
					filterAllExtChecked = false;
				}
				drawerFilterAppInfo();
			};
			HashSet<String> extensions = new HashSet<>();
			for (FileInfo file : source) extensions.add(file.getFileExt());
			for (String s : extensions) {
				CheckBox tempCheckBox = new CheckBox(host);
				tempCheckBox.setMinWidth(minTarget);
				tempCheckBox.setMinHeight(minTarget);
				tempCheckBox.setButtonDrawable(null);
				tempCheckBox.setTextColor(host.getResources().getColor(R.color.filter_radio_btn_green));
				tempCheckBox.setTextColor(colorStateList);
				tempCheckBox.setBackgroundResource(R.drawable.filter_checkbox);
				tempCheckBox.setSingleLine(true);
				tempCheckBox.setGravity(Gravity.CENTER);
				tempCheckBox.setText(s);
				tempCheckBox.setOnCheckedChangeListener(abc);

				tempCheckBox.setTextSize(TypedValue.COMPLEX_UNIT_SP,14);
				tempCheckBox.setPadding(cbPLeft,0,cbPLeft,0);
				tempCheckBox.setStateListAnimator(AnimatorInflater.loadStateListAnimator(host, R.animator.chip_filter));
				filterRGExt.addView(tempCheckBox, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			}

			filterRGSize.setOnCheckedChangeListener((group, checkedId) -> {
				int selSort1 = -1;
				if (checkedId == R.id.filter_RB_AllSize) {
					selSort1 = 0;
					filterSizeLess = -1;
					filterSizeGreater = -1;
				}else if(checkedId == R.id.filter_RB_Less1k){
					selSort1 = 1;
					filterSizeLess = 1024;
					filterSizeGreater = -1;
				}else if(checkedId == R.id.filter_RB_Less5k){
					selSort1 = 1;
					filterSizeLess = 5120;
					filterSizeGreater = -1;
				}else if(checkedId == R.id.filter_RB_Less15k){
					selSort1 = 2;
					filterSizeLess = 15360;
					filterSizeGreater = -1;
				}else if(checkedId == R.id.filter_RB_Greater1k){
					selSort1 = 3;
					filterSizeLess = -1;
					filterSizeGreater = 1024;
				}else if(checkedId == R.id.filter_RB_Greater5k){
					selSort1 = 3;
					filterSizeLess = -1;
					filterSizeGreater = 5120;
				}else if(checkedId == R.id.filter_RB_Greater15k){
					selSort1 = 4;
					filterSizeLess = -1;
					filterSizeGreater = 15360;
				}else if(checkedId == R.id.filter_RB_Greater100k){
					selSort1 = 4;
					filterSizeLess = -1;
					filterSizeGreater = 102400;
				}else if(checkedId == R.id.filter_RB_Greater1m){
					selSort1 = 5;
					filterSizeLess = -1;
					filterSizeGreater = 1048576;
				}else if(checkedId == R.id.filter_RB_Greater50m) {
					selSort1 = 6;
					filterSizeLess = -1;
					filterSizeGreater = 52428800;
				}
				if(selSort1 != -1) {// 如果点击是以上id就继续干活
					drawerFilterAppInfo();
				}
			});
			filterRGFolder.setOnCheckedChangeListener((group, checkedId) -> {
				int selSort1 = -1;
				if (checkedId == R.id.filter_Rb_AllFolder1) {
					selSort1 = 0;
					filterSpecFolder = 0;
				}else if(checkedId == R.id.filter_RB_Assets){
					selSort1 = 1;
					filterSpecFolder = 1;
				}else if(checkedId == R.id.filter_RB_Drawable){
					selSort1 = 1;
					filterSpecFolder = 2;
				}else if(checkedId == R.id.filter_RB_Nodpi){
					selSort1 = 2;
					filterSpecFolder = 3;
				}else if(checkedId == R.id.filter_RB_Color){
					selSort1 = 3;
					filterSpecFolder = 4;
				}
				if(selSort1 != -1) drawerFilterAppInfo();
			});
			// █筛选
			// █Button点击事件，重置
			Button resetBtn = views.leftDrawerBtnResetFilter;
			resetBtn.setOnClickListener(v -> {
				dontFilter=true;
				filterSizeLess = -1;
				filterSizeGreater = -1;
				filterSpecFolder = 0;
				mFilterFileType=-1;
				filterAllExtChecked = true;
				filterRGSize.check(R.id.filter_RB_AllSize);
				filterRGFolder.check(R.id.filter_Rb_AllFolder1);
				checkAllFileType.setChecked(true);
				filterCBAllExt.setChecked(true);
				dontFilter=false;
				drawerFilterAppInfo();	// 筛选
			});
			View mTvBlankStats=views.drawerStatusBar;
			// 不同机型的状态栏高度不一样，要获取高度，然后更改这个仿状态栏view的高度
			LinearLayout.LayoutParams lpTv = (LinearLayout.LayoutParams) mTvBlankStats.getLayoutParams();
			lpTv.height= ScreenUtil.getStatusBarHeight(host);
			mTvBlankStats.setLayoutParams(lpTv);

			checkAllFileType.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterAllTypeChecked = isChecked;drawerFilterAppInfo(); });
			views.filterCBTypeXML.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_XML); });
			views.filterCBTypeSO.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_SO); });
			views.filterCBTypeDex.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_DEX); });
			views.filterCBTypeImage.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_IMAGE); });
			views.filterCBTypeFont.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_FONT); });
			views.filterCBTypeHtml.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_HTML); });
			views.filterCBTypeText.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_TEXT); });
			views.filterCBTypeVideo.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_VIDEO); });
			views.filterCBTypeAudio.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_AUDIO); });
			views.filterCBOther1.setOnCheckedChangeListener( (buttonView, isChecked) -> { filterFileTypeCheckChange(buttonView,isChecked,ZipViewerActivity.File_TYPE_NORMAL); });
			FilterCount.bind(drawer, adapter, views.tvListSize);
			drawer.setContentView(root);
			Window dialogWindow = drawer.getWindow();
			dialogWindow.setGravity(53);									// 设置dialog为靠着屏幕边缘
			dialogWindow.setWindowAnimations(R.style.DialogAnimationRight_1);	// 添加进出动画
			WindowManager.LayoutParams lp = dialogWindow.getAttributes();	// 获取dialog当前的参数值
			// 透明导航栏的处理
			ThemeUtil.styleOverlayBars(dialogWindow, false, darkMode);
			dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			dialogWindow.setStatusBarColor(0x00000000);
			dialogWindow.setNavigationBarColor(0x00000000);
			// 更改dialog的宽度, 需判断当前是否横屏, 以此确定应是屏幕宽度的几成（设置项）
			lp.width = (int) (dm.widthPixels * SettingUtil.drawerWidth(dm.widthPixels > dm.heightPixels));
			lp.height = dm.heightPixels;
			dialogWindow.setAttributes(lp);
		}
		drawer.show();
		return drawer;
	}

	void dismiss() {
		if (drawer != null) drawer.dismiss();
	}

	//██ 打开排序侧边栏 右边 dialog ██
	void filterFileTypeCheckChange(CompoundButton buttonView,boolean isChecked,int type){
		if (isChecked) setFilterType.add(type);
		else setFilterType.remove(type);
		if (filterAllTypeChecked) {
			checkAllFileType.setChecked(false);
			filterAllTypeChecked = false;
		}
		drawerFilterAppInfo();
	}

	//██ 筛选_功能 ██
	public void drawerFilterAppInfo(){
		if(dontFilter) return;
		int tempSize1 = source.size();
		if((!filterAllExtChecked && setFilterExt.size()==0) || tempSize1==0 || (!filterAllTypeChecked && setFilterType.size()==0)){
			result.show(new ArrayList<>());
			return;
		}
		List<FileInfo> newValuesFilter1;			// 筛选 文件大小
		// 直接等于为跳过此筛选
		if(filterSizeLess ==-1 && filterSizeGreater ==-1) newValuesFilter1= source;
		else if(filterSizeLess ==-1){
			newValuesFilter1 = new ArrayList<>();
			for(int i = 0; i < tempSize1; i++) {
				if (source.get(i).getFileSize1() >= filterSizeGreater)
					newValuesFilter1.add(source.get(i));
			}
		}else{
			newValuesFilter1 = new ArrayList<>();
			for(int i = 0; i < tempSize1; i++) {
				if (source.get(i).getFileSize1() <= filterSizeLess)
					newValuesFilter1.add(source.get(i));
			}
		}

		List<FileInfo> newValuesFilter2;			// 筛选 文件扩展名
		if(filterAllExtChecked) newValuesFilter2 = newValuesFilter1;
		else{
			int tempSize2 = newValuesFilter1.size();
			newValuesFilter2 = new ArrayList<>();
			for(int i = 0; i < tempSize2; i++) {
				if (setFilterExt.contains(newValuesFilter1.get(i).getFileExt()))
					newValuesFilter2.add(newValuesFilter1.get(i));
			}
		}
		List<FileInfo> newValuesFilter3;			// 筛选 文件夹
		if(filterSpecFolder ==0) newValuesFilter3 = newValuesFilter2;
		else if(filterSpecFolder ==1){
			int tempSize = newValuesFilter2.size();
			newValuesFilter3 = new ArrayList<>();
			for(int i = 0; i < tempSize; i++) {
				if (newValuesFilter2.get(i).filePath1.startsWith("assets/"))
					newValuesFilter3.add(newValuesFilter2.get(i));
			}
		}else if(filterSpecFolder ==2){
			int tempSize = newValuesFilter2.size();
			newValuesFilter3 = new ArrayList<>();
			for(int i = 0; i < tempSize; i++) {
				if (newValuesFilter2.get(i).filePath1.startsWith("res/drawable"))
					newValuesFilter3.add(newValuesFilter2.get(i));
			}
		}else if(filterSpecFolder ==3){
			int tempSize = newValuesFilter2.size();
			newValuesFilter3 = new ArrayList<>();
			for(int i = 0; i < tempSize; i++) {
				if (newValuesFilter2.get(i).filePath1.contains("-nodpi"))
					newValuesFilter3.add(newValuesFilter2.get(i));
			}
		}else{
			int tempSize = newValuesFilter2.size();
			newValuesFilter3 = new ArrayList<>();
			for(int i = 0; i < tempSize; i++) {
				if (newValuesFilter2.get(i).filePath1.contains("res/color"))
					newValuesFilter3.add(newValuesFilter2.get(i));
			}
		}

		List<FileInfo> newValuesFilter4;			// 筛选
		if (filterAllTypeChecked) newValuesFilter4 = newValuesFilter3;
		else{
			int tempSize2 = newValuesFilter3.size();
			newValuesFilter4 = new ArrayList<>();
			for(int i = 0; i < tempSize2; i++) {
				if (setFilterType.contains(newValuesFilter3.get(i).getFileType()))
					newValuesFilter4.add(newValuesFilter3.get(i));
			}
		}

		result.show(new ArrayList<>(newValuesFilter4));
	}
}
