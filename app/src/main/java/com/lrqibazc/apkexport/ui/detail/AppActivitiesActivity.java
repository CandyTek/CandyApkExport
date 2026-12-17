package com.lrqibazc.apkexport.ui.detail;

import com.lrqibazc.apkexport.databinding.ListitemActiBinding;

import com.jaredrummler.apkparser.parser.AppXml;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.DialogUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.ui.base.BaseActivity;

// onCreate()
// onWindowFocusChanged()

// 获取_活动列表 （getAppActivityInfo）
// get_View
// ListView列表_点击事件

// View_Holder
// Model类__数据信息
// 点击菜单_功能事件
// 左侧栏_功能事件
// 排序_方法
// 多选模式_MultiChoiceModeListener

//███████████████ 索引　索引　索引 ███████████████

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import java.io.IOException;
import org.xmlpull.v1.XmlPullParserException;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Space;
import android.widget.Toast;

import androidx.annotation.RequiresApi;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityOpenActivityListBinding;
import com.lrqibazc.apkexport.util.ShowToast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 查看第三方APP的活动列表 {@link R.layout#activity_open_activity_list} */
public class AppActivitiesActivity extends BaseActivity {
	private final List<AppActivitys> myAppInfos = new ArrayList<>();
	private boolean mIsTransTopBar;

	private String pkg;
	private String name;
	private Bitmap appIcon;
	private int bgItemColor;
	private int bgItemColor2;
	private boolean firstWindowFocusChanged = true;

	private ActivityOpenActivityListBinding binding;
	private int currectMenuAction = MENUITEM_ID_COPY_NAME;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		//更改主题
		int theme = getIntent().getIntExtra("mainTheme",R.style.WhiteTheme);
		pkg = getIntent().getStringExtra("pkg");
		name = getIntent().getStringExtra("name");
		setTheme(theme);
		boolean whiteTheme = theme == R.style.WhiteTheme;
		boolean mIsDarkMode1 = (theme == R.style.DarkMode01 || theme == R.style.DarkMode02);
		bgItemColor2 = mIsDarkMode1 ? 0x991B5E36 : 0x3049da49;
		binding = ActivityOpenActivityListBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		// 设置初始资源
		PackageManager pm = getPackageManager();
		Drawable drawable;
		try {
			drawable = pm.getApplicationIcon(pkg);
		}
		catch (Exception ignored) {
			this.finish();
			return;
		}
		appIcon = BitmapUtil.drawableToBitmap(drawable,192);
		bgItemColor = ThemeUtil.getAttrColor(this,R.attr.darkModeColor);
		//bgWhite = new ShapeSelector()
		//		.setDefaultBgColor(myTools.getAttrColor(R.attr.darkModeColor,this))
		//		.setEachCornerRadius(dpi,dpi,0,0)
		//bgGreen = new ShapeSelector()
		//		.setDefaultBgColor(0x4559A869)
		//		.setEachCornerRadius(dpi,dpi,0,0)

		//获取设置项
		boolean mIsTransNavBar = SettingUtil.transparentNavigation();            // 是否 开启导航栏透明
		if (mIsTransNavBar) {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode()) {
				mIsTransNavBar = false;
			}
		}
		mIsTransTopBar = SettingUtil.transparentTopBar(true);                    // 是否 开启标题栏透明
		boolean mIsTransTopBarAll = SettingUtil.fullyTransparentTopBar();        // 是否 开启标题栏全透明
		if (mIsTransTopBarAll) {
			mIsTransTopBar = true;
		}
		boolean mIsDispMainTitleShadow = SettingUtil.showTitleShadow();// 是否 显示标题栏的阴影
		boolean mIsStatusDark = SettingUtil.darkStatusBar();    // 是否

		//调整界面细节
		ThemeUtil.setMDThemeUI(this,whiteTheme,mIsDarkMode1,mIsTransTopBar,mIsTransTopBarAll,mIsTransNavBar,mIsDispMainTitleShadow,
				mIsStatusDark);
		setTitle(name);
		ThemeUtil.setActionBarHomeIndicator(this);

		if (!getAppActivityInfo(pkg))// 获取列表
		{
			ShowToast.toast(this,getString(R.string.activities_unavailable));
		}
		Collections.sort(myAppInfos,new AzSortList2());
		Collections.sort(myAppInfos,new TureSortList());

		AppAdapter mAppAdapter = new AppAdapter(this,myAppInfos);
		binding.listviewApp2333.setAdapter(mAppAdapter);

		binding.listviewApp2333.setOnItemClickListener((parent,view,position,id) -> {
			// ListView列表_点击事件
			if (currectMenuAction == MENUITEM_ID_OPEN) {
				Intent intent = new Intent();
				if (myAppInfos.get(position).getPkgName().charAt(0) == '.') {
					intent.setClassName(pkg,pkg + myAppInfos.get(position).getPkgName());
				} else {
					intent.setClassName(pkg,myAppInfos.get(position).getPkgName());
				}
				intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				try {
					startActivity(intent);
				}
				catch (Exception e) {
					ShowToast.toast(this, getString(R.string.activity_open_failed));
				}
			} else if (currectMenuAction == MENUITEM_ID_COPY_NAME) {
				String tempStr;
				if (myAppInfos.get(position).getPkgName().charAt(0) == '.') {
					tempStr = pkg + myAppInfos.get(position).getPkgName();
				} else {
					tempStr = myAppInfos.get(position).getPkgName();
				}
				AppUtil.copyCip(this,tempStr);
				ShowToast.toast(this,tempStr);
			} else if (currectMenuAction == MENUITEM_ID_CREATE_SHORTCUT) {
				if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
					if (checkInstallShortcutPermission()) {
						createLauncherIcon(myAppInfos.get(position));
					} else {
						DialogUtil.toast(getString(R.string.shortcut_permission));
					}
				} else {
					createLauncherIconNewApi(myAppInfos.get(position));
				}
			}
		});
	}

	@RequiresApi(api = Build.VERSION_CODES.O)  // 确保只在 Android 8.0 或更高版本中使用
	private void createLauncherIconNewApi(AppActivitys appActivitys) {
		// 获取当前上下文
		Context context = this;

		// 使用 ShortcutManager 来创建桌面快捷方式
		ShortcutManager shortcutManager = (ShortcutManager) context.getSystemService(Context.SHORTCUT_SERVICE);

		// 如果设备支持固定快捷方式
		if (shortcutManager != null && shortcutManager.isRequestPinShortcutSupported()) {
			// 构建快捷方式的 Intent
			Intent intent = new Intent(Intent.ACTION_MAIN);
			ComponentName comp = new ComponentName(pkg,appActivitys.getPkgName());
			intent.setComponent(comp);

			// 将 Bitmap 类型的图标转换为 Icon 对象
			Icon icon = appActivitys.icon != null ? Icon.createWithBitmap(appActivitys.icon) : Icon.createWithBitmap(appIcon); // 备用默认图标

			// 创建快捷方式信息
			ShortcutInfo shortcut = new ShortcutInfo.Builder(context,appActivitys.getPkgName())
					.setShortLabel(appActivitys.actName)  // 设置快捷方式名称
					.setIcon(icon)  // 设置图标
					.setIntent(intent)  // 设置启动的 Intent
					.build();

			// 请求将快捷方式固定到桌面
			shortcutManager.requestPinShortcut(shortcut,null);
		} else {
			// 设备不支持固定快捷方式，或者用户没有授权
			Toast.makeText(context,R.string.shortcut_unsupported,Toast.LENGTH_SHORT).show();
		}
	}

	public boolean checkInstallShortcutPermission() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			// 检查是否具有 INSTALL_SHORTCUT 权限 (Android 8.0 以下)
			int permissionStatus = checkCallingOrSelfPermission("com.android.launcher.permission.INSTALL_SHORTCUT");
			return permissionStatus == PackageManager.PERMISSION_GRANTED;
		} else {
			// 在 Android 8.0 及以上版本中，通过 ShortcutManager 创建快捷方式，无需此权限
			return true;
		}
	}

	/** 创建桌面图标 */
	private void createLauncherIcon(AppActivitys appActivitys) {
		Intent shortcut = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
		//快捷方式的名称
		shortcut.putExtra(Intent.EXTRA_SHORTCUT_NAME,appActivitys.actName);
		shortcut.putExtra("duplicate",false); //不允许重复创建
		//指定当前的Activity为快捷方式启动的对象: 如 com.everest.video.VideoPlayer
		ComponentName comp = new ComponentName(pkg,appActivitys.getPkgName());
		shortcut.putExtra(Intent.EXTRA_SHORTCUT_INTENT,new Intent(Intent.ACTION_MAIN).setComponent(comp));
		// 快捷方式的图标 - 使用Bitmap
		shortcut.putExtra(Intent.EXTRA_SHORTCUT_ICON,appActivitys.icon == null ? appIcon : appActivitys.icon);
		sendBroadcast(shortcut);
	}

	@Deprecated
	public void CreateShotCut(final Context context,final Class<?> clazz,
							  final String name) {
		Intent shortcutIntent = new Intent(Intent.ACTION_MAIN);
		// 加入action,和category之后，程序卸载的时候才会主动将该快捷方式也卸载
		shortcutIntent.addCategory(Intent.CATEGORY_LAUNCHER);
		shortcutIntent.setClass(context,clazz);
		/**
		 * 创建一个Bundle对象让其保存将要传递的值
		 */
		/**
		 * 设置这条属性，可以使点击快捷方式后关闭其他的任务栈的其他activity，然后创建指定的acticity
		 */
		shortcutIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

		// 创建快捷方式的Intent
		Intent shortcut = new Intent(Intent.ACTION_CREATE_SHORTCUT);
		// 不允许重复创建
		shortcut.putExtra("duplicate",false);
		// 点击快捷图片，运行的程序主入口
		shortcut.putExtra(Intent.EXTRA_SHORTCUT_INTENT,shortcutIntent);
		// 需要现实的名称
		shortcut.putExtra(Intent.EXTRA_SHORTCUT_NAME,name);

		// 快捷图片
		Parcelable icon = Intent.ShortcutIconResource.fromContext(
				getApplicationContext(),R.drawable.ic_launcher);
		shortcut.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,icon);
		shortcut.setAction("com.android.launcher.action.INSTALL_SHORTCUT");
		context.sendBroadcast(shortcut);
	}

	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式 的空白占用
		if (firstWindowFocusChanged) {
			firstWindowFocusChanged = false;
			if (mIsTransTopBar) {
				Space mainFloatBtnDiv1 = binding.topBarSpace;
				ViewGroup.LayoutParams params = mainFloatBtnDiv1.getLayoutParams();
				params.height = binding.listviewApp2333.getPaddingTop();
				mainFloatBtnDiv1.setLayoutParams(params);
			}
		}
	}

	//██ 获取数据 ██
	public boolean getAppActivityInfo(String pkg) {
		try {
			Resources resources = getPackageManager().getResourcesForApplication(pkg);
			try (XmlResourceParser xml = AppXml.open(resources.getAssets(), pkg, "AndroidManifest.xml")) {
				readActivities(resources, xml);
				return true;
			}
		} catch (PackageManager.NameNotFoundException | IOException | XmlPullParserException | RuntimeException e) {
			myAppInfos.clear();
			Log.w("AppActivities", e.getClass().getSimpleName());
			return false;
		}
	}

	private void readActivities(Resources resource, XmlResourceParser resourceParser)
			throws IOException, XmlPullParserException {
		String lastStartTag1;
		String lastStartTag2 = "";
		boolean boolLastStartActSetExported1 = false;
		for (int eventType1 = resourceParser.getEventType(); eventType1 != XmlResourceParser.END_DOCUMENT;
				eventType1 = resourceParser.next()) {
			// START_TAG为 “activity”，“intent-fitler”，“provider”，“application”...
			if (eventType1 == XmlResourceParser.START_TAG) {
				// 用来判断之前那个 START_TAG 是不是叫 “activity”，如果是，那么这个“intent-fitler”就是这act的
				lastStartTag1 = lastStartTag2;
				// Act包含“intent-fitler”，那么该act的exported默认值为true，前提不设置exported
				lastStartTag2 = resourceParser.getName().toLowerCase(java.util.Locale.ROOT);

				if (resourceParser.getName().equalsIgnoreCase("activity")) {
					// 获取_活动列表
					AppActivitys actis = new AppActivitys();
					// 用来判断当前Act有没有设置exported 值，有则为true
					boolLastStartActSetExported1 = false;

					for (int i = 0;i < resourceParser.getAttributeCount();i++) {
						switch (resourceParser.getAttributeName(i).toLowerCase(java.util.Locale.ROOT)) {
							case "name":
								actis.setPkgName(resourceParser.getAttributeValue(i));
								break;
							case "label":
								String temp1 = resourceParser.getAttributeValue(i);

								if (temp1.length() > 0 && temp1.charAt(0) == '@') {
									String temp2;
									try {
										temp2 = resource.getString(Integer.parseInt(temp1.substring(1)));
									}
									catch (Exception e) {
										temp2 = temp1;
									}
									actis.setActName(temp2);
								} else {
									actis.setActName(temp1);
								}

								break;
							//case "icon":
							//break; case "roundIcon":
							case "exported":
								actis.setActiExported("true".equals(resourceParser.getAttributeValue(i)));
								boolLastStartActSetExported1 = true;
								break;
							case "icon":
								Drawable drawable;
								try {
									drawable = resource.getDrawable(Integer.parseInt(resourceParser.getAttributeValue(i).substring(1)));
								}
								catch (Exception e) {
									break;
								}

								actis.setIcon(BitmapUtil.drawableToBitmap(drawable,192));
								break;
						}
					}
					if (actis.getActName() == null) {
						actis.setActName(name);
					}

					myAppInfos.add(actis);
				} else if (!boolLastStartActSetExported1
						&& resourceParser.getName().equalsIgnoreCase("intent-filter")
						&& lastStartTag1.equals("activity")) { // 前三个临时变量都是为了这，就是补充设置Act的 exported 值，因为intent-filter存在则默认值true
					myAppInfos.get(myAppInfos.size() - 1).setActiExported(true);
				}
			}
		}
	}

	public static final int MENUITEM_ID_OPEN = 1;
	public static final int MENUITEM_ID_COPY_NAME = 2;
	public static final int MENUITEM_ID_CREATE_SHORTCUT = 3;

	//██ 菜单 初始化 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_open_appact,menu);

		menu.add(0,MENUITEM_ID_COPY_NAME,0,R.string.copy_class_name);
		menu.add(0,MENUITEM_ID_OPEN,0,R.string.launch_activity);
		menu.add(0,MENUITEM_ID_CREATE_SHORTCUT,0,R.string.create_shortcut);
		menu.setGroupCheckable(0,true,true);
		MenuItem item = menu.findItem(MENUITEM_ID_COPY_NAME);
		item.setChecked(true);
		return true;
	}

	//██ 点击菜单_功能事件 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		// } else

		if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		} else if (item.getItemId() == MENUITEM_ID_OPEN) {
			radioGroupMenuItemNormal(item);
			return true;
		} else if (item.getItemId() == MENUITEM_ID_COPY_NAME) {
			radioGroupMenuItemNormal(item);
			return true;
		} else if (item.getItemId() == MENUITEM_ID_CREATE_SHORTCUT) {
			radioGroupMenuItemNormal(item);
			return true;
		}

		return super.onOptionsItemSelected(item);
	}

	private void radioGroupMenuItemNormal(MenuItem item) {
		currectMenuAction = item.getItemId();
		item.setChecked(true);
	}

	private class AppAdapter extends BaseAdapter {
		private final Context context;
		private final List<AppActivitys> myAppInfos;
		public AppAdapter(Context context,List<AppActivitys> myAppInfos) {
			this.context = context;
			this.myAppInfos = myAppInfos;
		}

		@Override
		public int getCount() {
			return myAppInfos.size();
		}

		@Override
		public Object getItem(int position) {
			return null;
		}

		@Override
		public long getItemId(int position) {
			return 0;
		}

		@SuppressLint("InflateParams")
		@Override
		public View getView(int position,View convertView,ViewGroup parent) {
			// get_View
			ListitemActiBinding row;
			if (convertView == null) {
				row = ListitemActiBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				convertView = row.getRoot();
				convertView.setTag(row);
			} else {
				row = (ListitemActiBinding) convertView.getTag();
			}

			row.tvAppLabel.setText(myAppInfos.get(position).getActName());
			row.tvPkgName.setText(myAppInfos.get(position).getPkgName());
			row.browseappitemImageView1.setImageBitmap(myAppInfos.get(position).getIcon() == null ? appIcon : myAppInfos.get(position).getIcon());

			row.itemLinearLayoutShadows1.setBackgroundColor(myAppInfos.get(position).isActiExported() ? bgItemColor2 : bgItemColor);

			//row.tvAppLabel.setPaintFlags(row.tvAppLabel.getPaintFlags()

			return convertView;
		}

		// View_Holder

	}

	//██ Model类__数据信息 ██
	private static class AppActivitys {
		private String actName;
		private String pkgName;
		private Bitmap icon;
		private boolean actiExported;

		public String getActName() {
			return actName;
		}

		public void setActName(String actName) {
			this.actName = actName;
		}

		public String getPkgName() {
			return pkgName;
		}

		public void setPkgName(String pkName) {
			this.pkgName = pkName;
		}

		public Bitmap getIcon() {
			return icon;
		}

		public void setIcon(Bitmap icon) {
			this.icon = icon;
		}

		public boolean isActiExported() {
			return actiExported;
		}

		public void setActiExported(boolean actiExported) {
			this.actiExported = actiExported;
		}
	}

	//██ 排序_方法 字母 ██
	private static class AzSortList2 implements Comparator<AppActivitys> {
		@Override         //两个参数是泛型的对象
		public int compare(AppActivitys o1,AppActivitys o2) {
			return Collator.getInstance(java.util.Locale.CHINA).compare(o1.getPkgName(),o2.getPkgName());
		}
	}
	//██ 排序 Exported ██
	private static class TureSortList implements Comparator<AppActivitys> {
		@Override         //两个参数是泛型的对象
		public int compare(AppActivitys o1,AppActivitys o2) {
			return Boolean.compare(o2.isActiExported(),o1.isActiExported());
		}
	}

	@Override
	public void onDestroy() {
		// 释放东西 不会释放图像资源，所以要手动清理
		binding.listviewApp2333.setAdapter(null);
		for (AppActivitys a : myAppInfos) {
			if (a.icon != null && !a.icon.isRecycled()) {
				a.icon.recycle();
			}
		}
		if (appIcon != null && !appIcon.isRecycled()) {
			appIcon.recycle();
		}
		Runtime.getRuntime().gc();
		super.onDestroy();
	}
}
