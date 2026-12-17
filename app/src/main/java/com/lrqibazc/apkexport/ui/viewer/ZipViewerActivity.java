package com.lrqibazc.apkexport.ui.viewer;

import java.util.concurrent.Executors;

import java.util.concurrent.ExecutorService;

import com.lrqibazc.apkexport.util.ShowToast;

import com.lrqibazc.apkexport.databinding.ListitemXmlSelBinding;

import com.lrqibazc.apkexport.databinding.ListitemXmlSelCheckedTipsBinding;

import com.lrqibazc.apkexport.databinding.ActivityXmlSelBinding;

import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.ui.base.BaseActivity;
//███████████████ 索引　索引　索引 ███████████████

// onCreate()
// onWindowFocusChanged()

// get_View()

// 扫描得到列表 （readFiles）
// Model类_数据信息
// ListView列表_点击事件

// 右边_抽屉

// 菜单_搜索相关
// 菜单_方法相关

// 获取_文件类型
// 筛选_功能
// 排序主方法
// 多选模式_MultiChoiceModeListener
// 批量导出应用_新线程			批量导出图片_新线程

//███████████████ 索引　索引　索引 ███████████████

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SearchView;
import android.widget.Space;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.view.RowSelection;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.io.File;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import android.widget.Filterable;

public class ZipViewerActivity extends BaseActivity {
	ZipFilterDrawer filterDrawer;

	private ActivityXmlSelBinding binding;
	boolean isDarkModeTheme;						// 是否 夜间
	private boolean isStartUpOpenDrawer;					// 是否 立刻打开抽屉

	ListView listview;
	AppAdapter fileAdapter;
	PackageInfo app;						// 主界面传来的，应用参数PkgInfo
	List<FileInfo> filterInfos;						// 原数据排序后为这个，这个再筛选一下变成下面显示的
	List<FileInfo> displayInfos;					// 负责后显示
	private boolean isTransTopBar;							// 是否透明顶栏
	private HashMap<Integer, Drawable> itemFileIcon = new HashMap<>();// 列表文件图标

	private int xmlViewerParserMode;
	private MenuItem menuItem;
	private SearchView searchView;
	private boolean whiteTheme;
	private boolean mBoolNowIsInputSearchText = false;
	private boolean mIsClickItemSubmit;
	String keyWord = "";
	private final Object mLock = new Object();			// 锁线程相关的东西，只允许单独访问
	private final ArrayList<String> listMoveNull = new ArrayList<>();
	private static Comparator<Object> comparator1 = Collator.getInstance(java.util.Locale.CHINA);

	static int File_TYPE_NORMAL=0;
	static int File_TYPE_XML=1;
	static int File_TYPE_SO=2;
	static int File_TYPE_DEX=3;

	protected static int File_TYPE_IMAGE=4;
	static int File_TYPE_FONT=5;
	static int File_TYPE_HTML=6;
	static int File_TYPE_TEXT=7;
	static int File_TYPE_VIDEO=8;
	static int File_TYPE_AUDIO=9;
	RowSelection mCallback;
	private boolean mIsTransNavBar;
	private ImageButton mFloatBtnBackup;
	boolean isBeingBackup = false;
	private LinearLayout mTaskProgressLin1;


	private TextView tvTaskProgress2;
	private TextView tvTaskProgress1;
	private ProgressBar mTaskProgress;
	String mBackupFolder;
	private boolean isOptimizeAccessibility;	// 设置项 是否

	static class ZipAzSort implements Comparator<FileInfo> {
		@Override public int compare(FileInfo o1, FileInfo o2) { return comparator1.compare(o1.getFileName(), o2.getFileName()); }
	}
	static class ZipAzSort2 implements Comparator<FileInfo> {
		@Override public int compare(FileInfo o1, FileInfo o2) { return -comparator1.compare(o1.getFileName(), o2.getFileName()); }
	}
	static class ZipPathSort implements Comparator<FileInfo> {
		@Override public int compare(FileInfo o1, FileInfo o2) { return comparator1.compare(o1.getFilePath1(), o2.getFilePath1()); }
	}
	static class ZipPathSort2 implements Comparator<FileInfo> {
		@Override public int compare(FileInfo o1, FileInfo o2) { return -comparator1.compare(o1.getFilePath1(), o2.getFilePath1()); }
	}
	static class ZipSizeSort implements Comparator<FileInfo> {
		@Override public int compare(FileInfo o1, FileInfo o2) { return - o1.getFileSize1().compareTo(o2.getFileSize1()); }
	}
	static class ZipSizeSort2 implements Comparator<FileInfo> {
		@Override public int compare(FileInfo o1, FileInfo o2) { return o1.getFileSize1().compareTo(o2.getFileSize1()); }
	}

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		//更改主题
		int theme = getIntent().getIntExtra("mainTheme", R.style.WhiteTheme);
		app = getIntent().getParcelableExtra("app");
		if (app == null || app.applicationInfo == null || TextUtils.isEmpty(app.applicationInfo.sourceDir)) {
			finish();
			return;
		}
		String appName = getIntent().getStringExtra("appname");
		setTheme(theme);
		whiteTheme=theme == R.style.WhiteTheme;
		isDarkModeTheme =(theme == R.style.DarkMode01 || theme == R.style.DarkMode02);
		binding = ActivityXmlSelBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		listMoveNull.add(null);
		listMoveNull.add("");

		initFileIconMap();
		//获取设置项
		mIsTransNavBar = SettingUtil.transparentNavigation();            // 是否 开启导航栏透明
		if(mIsTransNavBar) if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode()) mIsTransNavBar =false;
		boolean mIsTransTopBarAll = SettingUtil.fullyTransparentTopBar();        // 是否 开启标题栏全透明
		isTransTopBar = SettingUtil.transparentTopBar(true);			// 是否 开启标题栏透明
		if(mIsTransTopBarAll) isTransTopBar =true;
		boolean mIsDispMainTitleShadow = SettingUtil.showTitleShadow();// 是否 显示标题栏的阴影
		isStartUpOpenDrawer = SettingUtil.openZipFilters();		// 是否 自动打开侧栏
		boolean mIsStatusDark = SettingUtil.darkStatusBar();// 是否
		xmlViewerParserMode = SettingUtil.xmlParserMode();// 是否
		isOptimizeAccessibility = SettingUtil.accessibleLayout();// 是否
		if(!isOptimizeAccessibility && SettingUtil.autoAccessibility()){
			isOptimizeAccessibility = ((AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE)).isTouchExplorationEnabled();
		}
		//设置 标题栏
		ThemeUtil.setActionBarHomeIndicator(this);
		setTitle(appName);

		//调整界面细节
		ThemeUtil.setMDThemeUI(this,whiteTheme, isDarkModeTheme, isTransTopBar, mIsTransTopBarAll, mIsTransNavBar, mIsDispMainTitleShadow,mIsStatusDark);

		listview = binding.listviewApp2333;
		tvTaskProgress2 = binding.progressText2;
		tvTaskProgress1 = binding.progressText;		//列表尾部 显示tv
		mTaskProgress = binding.progressTaskBar;

		List<FileInfo> originInfos;
		try {
			originInfos = readFiles(app.applicationInfo.sourceDir);
		} catch (IOException | SecurityException unavailable) {
			finish();
			return;
		}
		filterInfos = originInfos;
		displayInfos = new ArrayList<>(originInfos);
		fileAdapter = new AppAdapter();
		filterDrawer = new ZipFilterDrawer(this, isDarkModeTheme, fileAdapter, originInfos, filtered -> {
			filterInfos = filtered;
			fileAdapter.getFilter().filter(keyWord);
		});
		listview.setAdapter(fileAdapter);
		listview.setOnItemClickListener((parent, view, position, id) -> {
			// ListView列表_点击事件
			String ext = displayInfos.get(position).getFileExt();
			if(ext.equals("xml")){
				Intent intent = new Intent(this, SourceViewerActivity.class);
				intent.putExtra("app", app);
				intent.putExtra("xml", displayInfos.get(position).getFilePath1());
				intent.putExtra("xmlParser", xmlViewerParserMode);
				intent.putExtra("mainTheme", theme);
				intent.putExtra("mailFolderDir", mBackupFolder);
				startActivity(intent);
			}else if(ext.equals("md")){
				Intent intent = new Intent(this, SourceViewerActivity.class);
				intent.putExtra("app", app);
				intent.putExtra("xml", displayInfos.get(position).getFilePath1());
				intent.putExtra("markdown", true);
				intent.putExtra("mainTheme", theme);
				intent.putExtra("mailFolderDir", mBackupFolder);
				startActivity(intent);
			}else if(displayInfos.get(position).getFileType()==File_TYPE_IMAGE){
				Intent intent = new Intent(this, ImageViewerActivity.class);
				intent.putExtra("app", app);
				intent.putExtra("path", displayInfos.get(position).getFilePath1());
				intent.putExtra("zip", true);
				intent.putExtra("mainTheme", theme);
				startActivity(intent);
			}else if(displayInfos.get(position).getFileType()==File_TYPE_TEXT
					||displayInfos.get(position).getFileType()==File_TYPE_HTML
					||displayInfos.get(position).getFileType()==File_TYPE_NORMAL ){
				Intent intent = new Intent(this, TextViewerActivity.class);
				intent.putExtra(TextViewerActivity.APK, app.applicationInfo.sourceDir);
				intent.putExtra(TextViewerActivity.ENTRY, displayInfos.get(position).getFilePath1());
				intent.putExtra("mainTheme", theme);
				startActivity(intent);
			}
		});
		mFloatBtnBackup = binding.browseapplistImageButton2;
		mTaskProgressLin1 = binding.mainTaskProgreeLin1;
		mCallback = new RowSelection(listview, active ->
				mFloatBtnBackup.setVisibility(active ? View.VISIBLE : View.INVISIBLE));
		listview.setMultiChoiceModeListener(mCallback);
	}
	private void initFileIconMap() {
		itemFileIcon.put(0,getDrawable(R.drawable.ic_fileext_normal));
		itemFileIcon.put(1,getDrawable(R.drawable.ic_fileext_code));
		itemFileIcon.put(2,getDrawable(R.drawable.ic_fileext_code));
		itemFileIcon.put(3,getDrawable(R.drawable.ic_fileext_code));
		itemFileIcon.put(4,getDrawable(R.drawable.ic_fileext_image));
		itemFileIcon.put(5,getDrawable(R.drawable.ic_fileext_font));
		itemFileIcon.put(6,getDrawable(R.drawable.ic_fileext_html));
		itemFileIcon.put(7,getDrawable(R.drawable.ic_fileext_text));
		itemFileIcon.put(8,getDrawable(R.drawable.ic_fileext_video));
		itemFileIcon.put(9,getDrawable(R.drawable.ic_fileext_audio));
	}
	boolean firstWindowFocusChanged = true;
	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式 的空白占用
		if (firstWindowFocusChanged){
			float dpi = ScreenUtil.getDensity(this);
			firstWindowFocusChanged = false;
			if(isTransTopBar || mIsTransNavBar) {
				Space mainFloatBtnDiv1 = binding.topBarSpace;
				ViewGroup.LayoutParams params = mainFloatBtnDiv1.getLayoutParams();
				params.height = listview.getPaddingTop();
				mainFloatBtnDiv1.setLayoutParams(params);
			}
			// 是否 立刻打开抽屉
			if (mIsTransNavBar) ScreenUtil.setViewHeight(binding.mainBlankSpace1,(int)(28*dpi+ ScreenUtil.getNavigationBarHeight(this))); // 更改 悬浮按钮位置的
			// 判断能否创建文件夹
			mBackupFolder = com.lrqibazc.apkexport.util.SPUtil.exportFolder(this);
			if(isStartUpOpenDrawer) filterDrawer.show();
		}
	}

	//██ 排序主方法 ██
	public static void mainZipListInfoSort(List<FileInfo> sortInfo , int abc){
		switch(abc) {
			case 11:
				Collections.sort(sortInfo, new ZipAzSort());
				return;
			case 12:
				Collections.sort(sortInfo, new ZipAzSort2());
				return;
			case 21:
				Collections.sort(sortInfo, new ZipPathSort());
				return;
			case 22:
				Collections.sort(sortInfo, new ZipPathSort2());
				return;
			case 51:
				Collections.sort(sortInfo, new ZipSizeSort());
				return;
			case 52:
				Collections.sort(sortInfo, new ZipSizeSort2());
		}
	}
	//

	//██ 扫描得到列表 ██
	static List<FileInfo> readFiles(String path) throws IOException {
		List<FileInfo> files = new ArrayList<>();
		try (ZipFile zip = new ZipFile(path)) {
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				if (entry.isDirectory()) continue;
				String fullPath = entry.getName();
				String name = fullPath.substring(fullPath.lastIndexOf('/') + 1);
				int dot = name.lastIndexOf('.');
				String ext = dot < 0 || dot == name.length() - 1 ? "unk"
						: name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
				int type = getFileType(name.toUpperCase(java.util.Locale.ROOT));
				files.add(new FileInfo(name, ext, fullPath, type, entry.getSize()));
			}
		}
		return files;
	}

	//██ 获取_文件类型 ██ 比较粗略
	public static int getFileType(String name2) {
		int type;
		if (name2.endsWith(".XML")) {
			type=File_TYPE_XML;
		}else if(name2.endsWith(".SO")){
			type=File_TYPE_SO;
		}else if(name2.endsWith(".DEX")){
			type=File_TYPE_DEX;
		}else if(name2.endsWith(".PNG")
				|| name2.endsWith(".JPG")
				|| name2.endsWith(".JPEG")
				|| name2.endsWith(".WEBP")
				|| name2.endsWith(".GIF")
				|| name2.endsWith(".SVG")
				|| name2.endsWith(".BMP")
				|| name2.endsWith(".AVIF")
				|| name2.endsWith(".ICO")
				|| name2.endsWith(".PSD")
		){
			type=File_TYPE_IMAGE;
		}else if(name2.endsWith(".TTF")
				|| name2.endsWith(".TOF")
				|| name2.endsWith(".WOFF")
				|| name2.endsWith(".WOFF2")
				|| name2.endsWith(".TTC")
				|| name2.endsWith(".FON")
		){
			type=File_TYPE_FONT;
		}else if(name2.endsWith("HTML")
				|| name2.endsWith(".HTM")
				|| name2.endsWith(".MHT")
				|| name2.endsWith("JS")
				|| name2.endsWith(".JSON")
				|| name2.endsWith(".CSS")
				|| name2.endsWith(".SWF")
		){
			type=File_TYPE_HTML;
		}else if(name2.endsWith(".TXT")
				|| name2.endsWith(".MD")
				|| name2.endsWith(".PDF")
				|| name2.endsWith(".EPUB")
				|| name2.endsWith(".MOBI")
				|| name2.endsWith(".AZW3")
				|| name2.endsWith(".CHM")
				|| name2.endsWith(".CAJ")
				|| name2.endsWith(".UMD")
		){
			type=File_TYPE_TEXT;
		}else if(name2.endsWith(".MP4")
				|| name2.endsWith(".AVI")
				|| name2.endsWith(".MPG")
				|| name2.endsWith(".RMVB")
				|| name2.endsWith(".MOV")
				|| name2.endsWith(".FLV")
				|| name2.endsWith(".3GP")
				|| name2.endsWith(".WMV")
				|| name2.endsWith(".TS")
				|| name2.endsWith(".MPEG")
				|| name2.endsWith(".MKV")
				|| name2.endsWith(".ASF")
		){
			type=File_TYPE_VIDEO;
		}else if(name2.endsWith(".MP3")
				|| name2.endsWith(".MID")
				|| name2.endsWith(".WAV")
				|| name2.endsWith(".AAC")
				|| name2.endsWith(".MMF")
				|| name2.endsWith(".AMR")
				|| name2.endsWith(".FLAC")
				|| name2.endsWith("XMF")
				|| name2.endsWith(".OTA")
				|| name2.endsWith(".OGG")
				|| name2.endsWith(".M4A")
				|| name2.endsWith(".APE")
				|| name2.endsWith(".WEBM")
		){
			type=File_TYPE_AUDIO;
		}else{
			type=File_TYPE_NORMAL;
		}
		return type;
	}

	//██ 菜单_搜索相关 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		MenuInflater inflater=getMenuInflater();
		inflater.inflate(R.menu.menu_main_activity, menu);
		menuItem = menu.findItem(R.id.search);//获取搜索的菜单组件
		searchView = (SearchView) menuItem.getActionView();
		if (!isDarkModeTheme && !whiteTheme) {
			searchView.setBackground(getDrawable(R.drawable.bg_searchview2));
			searchView.setElevation(20);

			com.lrqibazc.apkexport.util.ScreenUtil.styleSearch(searchView);
		}

		searchView.setIconified(true);
		searchView.setIconifiedByDefault(true);
		searchView.setSubmitButtonEnabled(false);

		searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
			@Override
			public boolean onQueryTextSubmit(String query) {
				searchView.clearFocus();  //可以收起键盘
				if(!mIsClickItemSubmit && displayInfos.size()>0){
					// ListView列表_点击事件
				}
				mBoolNowIsInputSearchText = false;
				mIsClickItemSubmit = false;
				return false;
			}
			@Override
			public boolean onQueryTextChange(String newText) {
				mBoolNowIsInputSearchText = true;
				fileAdapter.getFilter().filter(TextUtils.isEmpty(newText)?"":newText);
				return false;
			}
		});
		menuItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
			@Override
			public boolean onMenuItemActionExpand(MenuItem item) {
				getActionBar().setDisplayHomeAsUpEnabled(false);
				searchView.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
				mBoolNowIsInputSearchText = true;
				mIsClickItemSubmit = false;
				return true;
			}
			@Override
			public boolean onMenuItemActionCollapse(MenuItem item) {
				getActionBar().setDisplayHomeAsUpEnabled(true);

				synchronized (mLock) {
					keyWord = "";
				}
				return true;
			}
		});
		// 这是监听 每次点击搜索框事件
		searchView.setOnQueryTextFocusChangeListener((view, b) -> {
			if(b) mBoolNowIsInputSearchText = true;
		});
		return true;
	}
	//██ 菜单_方法相关 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == R.id.filter01) {
			filterDrawer.show();
			return true;
		} else if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	class AppAdapter extends BaseAdapter implements Filterable {
		private SearchFilter filter;
		//██ 仅更新单条数据 是否选中 ██
		public void updateListItemChecked(final int position) {
			//第一个可见的位置 //最后一个可见的位置
			int firstVisiblePosition = listview.getFirstVisiblePosition();
			//在看见范围内才更新，不可见的滑动后自动会调用getView方法更新
			if (position >= firstVisiblePosition && position <= listview.getLastVisiblePosition()) {
				//获取指定位置view对象
				View convertView = listview.getChildAt(position - firstVisiblePosition);
				if (convertView == null) return;
				((ViewHolder) convertView.getTag()).tx_Checked_Tips.setText(listview.isItemChecked(position)? listview.getContext().getString(R.string.choice_selected) : listview.getContext().getString(R.string.choice_unselected));
			}
		}

		//████████████████████████████████████████████████
		private class SearchFilter extends Filter{
			//██ 发布结果 ██
			@SuppressWarnings("unchecked")
			@Override
			protected void publishResults(CharSequence constraint, FilterResults results) {
				mCallback.finish();
				displayInfos = (List<FileInfo>) results.values;
				if (results.count > 0) notifyDataSetChanged();
				else notifyDataSetInvalidated();
			}
			//██ 主要方法 ██
			@Override
			protected FilterResults performFiltering(CharSequence prefix) {
				// TODO 自动生成的方法存根
				FilterResults filterResults = new FilterResults();

				List<FileInfo> values;
				synchronized (mLock) {
					values = new ArrayList<>(filterInfos);
					keyWord = String.valueOf(prefix);
				}

				if (prefix == null || prefix.length() == 0) {
					filterResults.values = values;
					filterResults.count = values.size();
					keyWord = "";
				} else {
					String prefixString = prefix.toString().toLowerCase(java.util.Locale.ROOT);

					final int count = values.size();
					final List<FileInfo> newValues = new ArrayList<>();
					//██████████ 这里是搜索匹配 对应的结果
					if(prefixString.contains(" ")){ // 判断关键字里是否有空格，有的话就进行 多关键字匹配模式
						String [] str = prefixString.split(" ");
						ArrayList<String> arr = new ArrayList<>(Arrays.asList(str).subList(0, str.length));
						arr.removeAll(listMoveNull); // 这里去移除掉 所有的 空字符串，和null
						int arrSizeTemp = arr.size();// 有人测试过这种遍历效率最高
						// 多关键字匹配模式 方法
						for (int i = 0; i < count; i++) {
							// 第一匹配
							final FileInfo value = values.get(i);
							boolean addDoneTemp = true;
							for(int ii=0;ii<arrSizeTemp; ii++){
								if (!(value.getFileName().toLowerCase(java.util.Locale.ROOT).contains(arr.get(ii)))) {
									addDoneTemp = false;
									break;
								}
							}
							if(addDoneTemp) newValues.add(value);
						}
					}else{
						for (int i = 0; i < count; i++) {
							final FileInfo value = values.get(i);
							if (value.getFileName().toLowerCase(java.util.Locale.ROOT).contains(prefixString))
								newValues.add(value);
						}
					}
					filterResults.values = newValues;
					filterResults.count = newValues.size();
				}

				return filterResults;
			}
		}

		//██ 搜索功能 ██
		@Override
		public Filter getFilter() {
			if (filter==null) filter = new SearchFilter();
			return filter;
		}

		@Override
		public int getCount() {
			return displayInfos.size();
		}

		@Override
		public Object getItem(int position) {
			return null;
		}

		@Override
		public long getItemId(int position) {
			return 0;
		}

		@Override
		public View getView(int position, View convertView, ViewGroup parent) {
			// get_View
			ViewHolder mViewHolder;
			FileInfo myFileInfo = displayInfos.get(position);
			if (convertView == null) {
				mViewHolder = new ViewHolder();
				if (isOptimizeAccessibility) {
					ListitemXmlSelCheckedTipsBinding row = ListitemXmlSelCheckedTipsBinding.inflate(getLayoutInflater(), parent, false);
					convertView = row.getRoot();
					mViewHolder.tx_app_name = row.tvAppName;
					mViewHolder.tx_pkg_name = row.tvPkgName;
					mViewHolder.tx_file_size = row.tvMyfileSize;
					mViewHolder.iv_app_icon = row.viewerIcon;
					mViewHolder.tx_Checked_Tips = row.checkBox11;
				} else {
					ListitemXmlSelBinding row = ListitemXmlSelBinding.inflate(getLayoutInflater(), parent, false);
					convertView = row.getRoot();
					mViewHolder.tx_app_name = row.tvAppName;
					mViewHolder.tx_pkg_name = row.tvPkgName;
					mViewHolder.tx_file_size = row.tvMyfileSize;
					mViewHolder.iv_app_icon = row.viewerIcon;
				}
				convertView.setTag(mViewHolder);
			} else {
				mViewHolder = (ViewHolder) convertView.getTag();
			}

			mViewHolder.tx_app_name.setText(myFileInfo.getFileName());

			mViewHolder.tx_pkg_name.setText(myFileInfo.getFilePath1().substring(0,myFileInfo.getFilePath1().length()-myFileInfo.getFileName().length()));
			mViewHolder.tx_file_size.setText(SettingUtil.getFormatSize(myFileInfo.getFileSize1()));
			mViewHolder.iv_app_icon.setImageDrawable(itemFileIcon.get(myFileInfo.getFileType()));
			if(isOptimizeAccessibility) mViewHolder.tx_Checked_Tips.setText(mCallback.isActive() ?(listview.isItemChecked(position)? listview.getContext().getString(R.string.choice_selected) : listview.getContext().getString(R.string.choice_unselected)):"");
			return convertView;
		}

		private class ViewHolder {
			ImageView iv_app_icon;
			TextView tx_app_name;
			TextView tx_pkg_name;
			TextView tx_file_size;
			TextView tx_Checked_Tips;
		}
	}

	//██ Model类_数据信息 ██
	public static class FileInfo {
		final String fileName;
		final String fileExt;
		final String filePath1;
		final Long fileSize1;
		final int fileType;

		public FileInfo(String name,String ext,String path,int a,long b) {
			this.fileName = name;
			this.fileExt = ext;
			this.filePath1 = path;
			this.fileType = a;
			this.fileSize1 = b;
		}

		public String getFileName() {
			return fileName;
		}

		public String getFileExt() {
			return fileExt;
		}

		public String getFilePath1() {
			return filePath1;
		}

		public int getFileType() {
			return fileType;
		}

		public Long getFileSize1() { return fileSize1; }
	}

	//▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲ 多选模式_MultiChoiceModeListener
	private final ExecutorService worker = Executors.newSingleThreadExecutor();

	public void bottomBarExportBtn(View view) {
		if (isBeingBackup) {
			ShowToast.toast(getString(R.string.export_busy), 1000);
			return;
		}
		List<String> paths = new ArrayList<>();
		for (FileInfo item : mCallback.snapshot(displayInfos)) paths.add(item.getFilePath1());
		if (paths.isEmpty()) return;
		File folder = new File(Environment.getExternalStorageDirectory() + mBackupFolder, app.packageName);
		String apk = app.applicationInfo.sourceDir;
		isBeingBackup = true;
		mTaskProgressLin1.setVisibility(View.VISIBLE);
		tvTaskProgress2.setText(getResources().getQuantityString(R.plurals.export_count, paths.size(), paths.size()));
		showProgress(0, paths.size());
		worker.execute(() -> {
			List<String> failed = ZipFileExtractor.export(apk, folder, paths, done ->
					runOnUiThread(() -> showProgress(done, paths.size())));
			runOnUiThread(() -> {
				if (isFinishing() || isDestroyed()) return;
				isBeingBackup = false;
				mTaskProgressLin1.setVisibility(View.INVISIBLE);
				new AlertDialog.Builder(this)
						.setTitle(R.string.export_finished)
						.setMessage(getString(R.string.export_summary, paths.size() - failed.size(), failed.size())
								+ "\n" + android.text.TextUtils.join("\n", failed))
						.setPositiveButton(android.R.string.ok, null)
						.show();
			});
		});
	}

	private void showProgress(int done, int total) {
		if (isFinishing() || isDestroyed()) return;
		int percent = (int) (done * 100L / total);
		tvTaskProgress1.setText(getString(R.string.export_progress, percent, total - done));
		mTaskProgress.setProgress(percent);
	}

	@Override
	protected void onResume() {
		super.onResume();

		if (filterDrawer != null) filterDrawer.dismiss();
	}
	//██ Act销毁时，应释放dialog ██
	@Override
	protected void onDestroy() {
		worker.shutdownNow();
		if (filterDrawer != null) filterDrawer.dismiss();
		super.onDestroy();
	}
}
