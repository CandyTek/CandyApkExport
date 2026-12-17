package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.view.AppRowViews;

import com.lrqibazc.apkexport.view.RowSelection;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.util.ShapeSelector;
//███████████████ 索引　索引　索引 ███████████████

// new_开始进程
// get_View
// View_Holder

// 主要搜索方法
// 发布搜索_结果
// 筛选_功能

// 更新侧栏TV应用数量Callback
// 仅更新单条数据

//███████████████ 索引　索引　索引 ███████████████

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ListView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public class MainAppAdapter extends BaseAdapter implements Filterable {
	private final ListView listView;
	private final LayoutInflater inflater;

	public List<AppInfo> mListAppInfo;	// 用来实际用户点击、操作，显示出来的
	public List<AppInfo> originalInfo;	// 保留一份原始的数据，给筛选用
	public List<AppInfo> filterInfo;	// 筛选后的，筛选后就给搜索过滤用

	public HashSet<String> normalInstaller=new HashSet<>();	// 判断未知来源 专用
	private final ArrayList<String> listMoveNull = new ArrayList<>();	// RemoveAll 移除空白 专用

	public boolean dontFilter = false;	// 筛选重置专用，以免 RG setChecked 重复执行代码 造成资源浪费

	final AppFilters filters = new AppFilters();
	public String keyWord = "";			// 当前搜索的 字符串

	private final AppIconExporter icons;
	private final boolean isDispIcon;		// 是否显示应用图标
	private final int itemRadiusSize;		// 条目 圆角大小
	private final int mItemStyle01;			// 条目的风格
	private final boolean isDispShadow;		// 是否 显示阴影
	private boolean isChangeItemBg = true;	// 是否 更改条目背景
	private final boolean isIconDarkModeDark;// 是否 夜间模式 图标变暗
	private final boolean isSearchPkgName;	// 是否 也搜索包名
	private final boolean isGrayIcon;		// 是否 图标冻结变灰
	private final ColorMatrixColorFilter grayColorFilterUnFrozen;		// 图标变暗 相关
	private final ColorMatrixColorFilter grayColorFilterFrozen;			// 图标变暗 相关
	private final Context context;

	private final Object mLock = new Object();// 互锁相关
	private final RowSelection multiCallback;
	private SearchFilter filter;			// 筛选相关

	public MainAppAdapter(Context context, List<AppInfo> apps, boolean dispIcon, int dispStyleRes
			, boolean dispShadow, int radius, boolean isIconDark, boolean isSearchPkg, boolean isGrayIcon
			, AppIconExporter icons, ListView listView, RowSelection multiCallback)
	{
		// new_开始进程
		this.context = context;
		this.listView = listView;
		this.multiCallback = multiCallback;
		normalInstaller.add("com.android.vending");
		normalInstaller.add("com.android.packageinstaller");
		normalInstaller.add("com.google.android.packageinstaller");
		normalInstaller.add("com.android.chrome");
		normalInstaller.add(null);

		inflater = LayoutInflater.from(context);
		mListAppInfo = apps;
		filterInfo = new ArrayList<>(apps);
		originalInfo = new ArrayList<>(apps);
		isDispIcon =dispIcon;
		isDispShadow =dispShadow;
		itemRadiusSize =radius;
		this.isGrayIcon=isGrayIcon;
		this.icons = icons;
		isSearchPkgName=isSearchPkg;
		if(radius<0) isChangeItemBg =false;
		isIconDarkModeDark = isIconDark;

		mItemStyle01=dispStyleRes;
		listMoveNull.add(null);
		listMoveNull.add("");
		if(isIconDark) {
			ColorMatrix lumMatrix = new ColorMatrix();
			lumMatrix.setScale(0.8f, 0.8f, 0.8f, 1);
			grayColorFilterUnFrozen = new ColorMatrixColorFilter(lumMatrix);

			ColorMatrix cm2 = new ColorMatrix(setSaturation(new ColorMatrix().getArray(),0));
			grayColorFilterFrozen = new ColorMatrixColorFilter(cm2);
		}else{
			grayColorFilterUnFrozen=null;
			ColorMatrix cm = new ColorMatrix();
			cm.setSaturation(0); // 设置饱和度
			grayColorFilterFrozen = new ColorMatrixColorFilter(cm);
		}

	}

	/**因为这里有个问题，两种 ColorMatrix 饱和度、亮度值 是不能结合在一起的
	 * 所以就自己创一个能融合在一起的方法，乘于 0.8 是重点
	 */
	public static float[] setSaturation(final float[] mArray,float sat) {
		final float R = 0.213f * 0.8f;
		final float G = 0.715f * 0.8f;
		final float B = 0.072f * 0.8f;
		mArray[0] = R + sat; mArray[1] = G;       mArray[2] = B;
		mArray[5] = R;       mArray[6] = G + sat; mArray[7] = B;
		mArray[10] = R;      mArray[11] = G;      mArray[12] = B + sat;
		return mArray;
	}

	@Override
	public int getCount() { return mListAppInfo.size(); }
	@Override
	public Object getItem(int position) { return mListAppInfo.get(position); }
	@Override
	public long getItemId(int position) { return position; }

	//████████████████████████████████████████████████
	void replaceRows(List<AppInfo> rows, String query) {
		filter = null;
		originalInfo = new ArrayList<>(rows);
		filterInfo = new ArrayList<>(rows);
		keyWord = query;
		if (filters.remember || !query.isEmpty()) {
			drawerFilterAppInfo();
		} else {
			mListAppInfo = new ArrayList<>(rows);
			notifyDataSetChanged();
		}
	}

	void removeRow(AppInfo app, String query) {
		// Invalidate results already in flight so a search cannot bring the row back.
		synchronized (mLock) {
			filter = null;
			originalInfo.remove(app);
			filterInfo.remove(app);
		}
		mListAppInfo.remove(app);
		notifyDataSetChanged();
		getFilter().filter(query);
	}

	class SearchFilter extends Filter {
		//██ 发布搜索_结果 ██
		@SuppressWarnings("unchecked")
		@Override
		protected void publishResults(CharSequence constraint, FilterResults results) {
			if (this != filter) return;
			multiCallback.finish();
			mListAppInfo = (List<AppInfo>) results.values;
			if (results.count > 0) notifyDataSetChanged();
			else notifyDataSetInvalidated();
		}
		//██ 主要搜索方法 ██
		@Override
		protected FilterResults performFiltering(CharSequence prefix) {
			FilterResults filterResults = new FilterResults();

			List<AppInfo> values;
			synchronized (mLock) {
				values = new ArrayList<>(filterInfo);
				if (this == filter) keyWord = String.valueOf(prefix);
			}

			if (prefix == null || prefix.length() == 0) {
				filterResults.values = values;
				filterResults.count = values.size();
			} else {
				String prefixString = prefix.toString().toLowerCase(java.util.Locale.ROOT);

				final int count = values.size();
				final List<AppInfo> newValues = new ArrayList<>();
				//██████████ 这里是搜索匹配 对应的结果
				if(prefixString.contains(" ")){ // 判断关键字里是否有空格，有的话就进行 多关键字匹配模式
					String [] str = prefixString.split(" ");
					ArrayList<String> arr = new ArrayList<>(Arrays.asList(str).subList(0, str.length));
					arr.removeAll(listMoveNull); // 这里去移除掉 所有的 空字符串，和null
					int arrSizeTemp = arr.size();// 有人测试过这种遍历效率最高
					// 多关键字匹配模式 方法
					for (int i = 0; i < count; i++) {
						// 第一匹配
						final AppInfo value = values.get(i);
						boolean addDoneTemp = true;
						for(int ii=0;ii<arrSizeTemp; ii++){
							if (!(value.getLabel().toLowerCase(java.util.Locale.ROOT).contains(arr.get(ii)))) {
								addDoneTemp = false;
								break;
							}
						}
						if(addDoneTemp){newValues.add(value);continue;}
						// 第二匹配
						addDoneTemp = true;
						for(int ii=0;ii<arrSizeTemp; ii++){
							if (!(value.getLabelPinyin().toLowerCase(java.util.Locale.ROOT).contains(arr.get(ii)))) {
								addDoneTemp = false;
								break;
							}
						}
						if(addDoneTemp){newValues.add(value);continue;}
						// 第三匹配
						if(!isSearchPkgName) continue;
						addDoneTemp = true;
						for(int ii=0;ii<arrSizeTemp; ii++){
							if (!(value.getPkgName().toLowerCase(java.util.Locale.ROOT).contains(arr.get(ii)))) {
								addDoneTemp = false;
								break;
							}
						}
						if(addDoneTemp)newValues.add(value);
					}
				}else{
					if(isSearchPkgName) {
						for (int i = 0; i < count; i++) {
							final AppInfo value = values.get(i);
							if (value.getLabel().toLowerCase(java.util.Locale.ROOT).contains(prefixString)
									|| value.getLabelPinyin().toLowerCase(java.util.Locale.ROOT).contains(prefixString)
									|| value.getPkgName().toLowerCase(java.util.Locale.ROOT).contains(prefixString))
								newValues.add(value);
						}
					}else {
						for (int i = 0; i < count; i++) {
							final AppInfo value = values.get(i);
							if (value.getLabel().toLowerCase(java.util.Locale.ROOT).contains(prefixString)
									|| value.getLabelPinyin().toLowerCase(java.util.Locale.ROOT).contains(prefixString))
								newValues.add(value);
						}
					}
				}
				filterResults.values = newValues;
				filterResults.count = newValues.size();
			}

			return filterResults;
		}
	}

	//██ 搜索filter初始化 ██
	@Override
	public Filter getFilter() {
		if (filter==null){
			filter = new SearchFilter();
		}
		return filter;
	}

	//██ 筛选_功能 ██
	public void drawerFilterAppInfo(){
		if(dontFilter) return;
		if(!filters.filterAllTwoDir&&filters.directories.size()==0){
			filterInfo=new ArrayList<>();
			getFilter().filter("");
			return;
		}
		List<AppInfo> newValuesFilter1;			// 筛选 全部、系统、用户
		// 直接等于为跳过此筛选
		if(filters.filterSystemInfo==1) newValuesFilter1 =originalInfo;
		else{
			newValuesFilter1 = new ArrayList<>();
			int sizeTemp=originalInfo.size();
			for (int i = 0; i < sizeTemp; i++) {
				AppInfo value = originalInfo.get(i);
				if (filters.filterSystemInfo == 2) {
					if (value.isSystemApp())
						newValuesFilter1.add(value);
				} else{
					if (!value.isSystemApp())
						newValuesFilter1.add(value);
				}
			}
		}
		List<AppInfo> newValuesFilter2;			// 筛选 全部、停用、正常
		if(filters.filterFrozenInfo==1) newValuesFilter2=newValuesFilter1;
		else{
			newValuesFilter2 = new ArrayList<>();
			int sizeTemp = newValuesFilter1.size();
			for (int i = 0; i < sizeTemp; i++) {
				AppInfo value = newValuesFilter1.get(i);
				if (filters.filterFrozenInfo == 2) {
					if (value.isFrozenApp())
						newValuesFilter2.add(value);
				} else {
					if (!value.isFrozenApp())
						newValuesFilter2.add(value);
				}
			}
		}
		List<AppInfo> newValuesFilter3;			// 筛选 全部、Google、包程序、未知
		if(filters.filterGoogleInfo==1) newValuesFilter3=newValuesFilter2;
		else{
			newValuesFilter3 = new ArrayList<>();
			int sizeTemp = newValuesFilter2.size();
			for (int i = 0; i < sizeTemp; i++) {
				AppInfo value = newValuesFilter2.get(i);
				switch (filters.filterGoogleInfo){
					case 2:
						if ("com.android.vending".equals(value.getInstaller())) newValuesFilter3.add(value);
						break;
					case 3:
						if ("com.android.packageinstaller".equals(value.getInstaller())
								|| "com.google.android.packageinstaller".equals(value.getInstaller())) newValuesFilter3.add(value);
						break;
					case 4:
						if ("com.android.chrome".equals(value.getInstaller())) newValuesFilter3.add(value);
						break;
					case 6:
						if (value.getInstaller()==null) newValuesFilter3.add(value);
						break;
					default:
						if (!normalInstaller.contains(value.getInstaller())) newValuesFilter3.add(value);
						break;
				}
			}
		}
		List<AppInfo> newValuesFilter4;			// 筛选 全部、包位置
		if(filters.filterAllTwoDir) newValuesFilter4 = newValuesFilter3;
		else{
			newValuesFilter4 = new ArrayList<>();
			int sizeTemp = newValuesFilter3.size();
			for(int i = 0; i < sizeTemp; i++) {
				if (filters.directories.contains(newValuesFilter3.get(i).getTwoFolderPath()))
					newValuesFilter4.add(newValuesFilter3.get(i));
			}
		}
		List<AppInfo> newValuesFilter5;			// 筛选 图标包 适配状态
		if(filters.filterHasIcon1 == 1) newValuesFilter5 = newValuesFilter4;
		else if(filters.filterHasIcon1 == 2){
			newValuesFilter5 = new ArrayList<>();
			int sizeTemp = newValuesFilter4.size();
			for(int i = 0; i < sizeTemp; i++) {
				if (newValuesFilter4.get(i).isIconPkgExist())
					newValuesFilter5.add(newValuesFilter4.get(i));
			}
		}else{
			newValuesFilter5 = new ArrayList<>();
			int sizeTemp = newValuesFilter4.size();
			for(int i = 0; i < sizeTemp; i++) {
				if (!newValuesFilter4.get(i).isIconPkgExist())
					newValuesFilter5.add(newValuesFilter4.get(i));
			}
		}

		List<AppInfo> newValuesFilter7 = new ArrayList<>();
		for (AppInfo app : newValuesFilter5) {
			if (AppFilters.matchesSdk(app.getTargetSdk(), filters.filterTargetLow, filters.filterTargetBig)
					&& AppFilters.matchesSdk(app.getMinSdk(), filters.filterMinLow, filters.filterMinBig)) {
				newValuesFilter7.add(app);
			}
		}
		filterInfo = newValuesFilter7;
		if(newValuesFilter7.size()==0) {
			mListAppInfo=new ArrayList<>();
			notifyDataSetInvalidated();
		}
		else getFilter().filter(keyWord);
	}

	//████████████████████████████████████████████████
	@Override
	public View getView(final int position, View convertView, ViewGroup arg2) {
		// get_View
		AppRowViews holder;
		if (convertView == null) {
			convertView = inflater.inflate(mItemStyle01, arg2,false);
			holder = new AppRowViews(convertView, mItemStyle01);
			if(!isDispIcon) holder.appIcon.setVisibility(View.GONE);
			if(isDispShadow) holder.lin01.setElevation(0);
			if (isChangeItemBg) {
				if(Build.VERSION.SDK_INT < 23) holder.lin01.setBackground(new ShapeSelector()
						.setDefaultBgColor(ThemeUtil.getAttrColor(context,R.attr.darkModeColor))
						.setPressedBgColor(context.getResources().getColor(R.color.transGColor3a))
						.setActivatedBgColor(ThemeUtil.getAttrColor(context,R.attr.selectedColor))
						.setCornerRadius(itemRadiusSize)
						.create());
				else holder.lin01.setBackground(new ShapeSelector()
						.setDefaultBgColor(ThemeUtil.getAttrColor(context,R.attr.darkModeColor))
						.setActivatedBgColor(ThemeUtil.getAttrColor(context,R.attr.selectedColor))
						.setCornerRadius(itemRadiusSize)
						.create());
			}
			if(isIconDarkModeDark) holder.appIcon.setColorFilter(grayColorFilterUnFrozen);
			convertView.setTag(holder);
			//判断该项 图标 是否有资源，有则调用，没有就设置成默认的
		} else {
			holder = (AppRowViews) convertView.getTag() ;
		}

		//设置图标，名字，包名
		AppInfo appInfo = mListAppInfo.get(position);
		if (isDispIcon) icons.bind(holder.appIcon, appInfo.getPkgName());
		holder.tvAppLabel.setText(appInfo.getLabel());
		holder.tvPkgName.setText(appInfo.getPkgName());
		holder.tvAppVersion.setText(appInfo.getVersionStr());
		holder.tvAppSize.setText(com.lrqibazc.apkexport.util.ExportUtil.packageSummary(
				context, appInfo.getSplitSourceDirs(), appInfo.getSize()));
		holder.tvAppTime.setText(appInfo.getTimeStr());
		if (holder.tvCheckedTips != null) holder.tvCheckedTips.setText(multiCallback.isActive() ?(listView.isItemChecked(position + listView.getHeaderViewsCount())? context.getString(R.string.choice_selected) : context.getString(R.string.choice_unselected)):"");

		if(isGrayIcon) holder.appIcon.setColorFilter(appInfo.isFrozenApp() ? grayColorFilterFrozen : grayColorFilterUnFrozen);

		return convertView;
	}
}
