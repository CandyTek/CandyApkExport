package com.lrqibazc.apkexport.ui.detail;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Space;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.RequiresApi;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityOpenActivityListBinding;
import com.lrqibazc.apkexport.databinding.ListitemActiBinding;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ListFont;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.util.ThemeUtil;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 查看第三方APP的活动列表 {@link R.layout#activity_open_activity_list} */
public class AppActivitiesActivity extends BaseActivity {
	private final List<ActivityInfo> activities = new ArrayList<>();
	private boolean mIsTransTopBar;

	private String pkg;
	private String name;
	private Bitmap appIcon;
	private int bgItemColor;
	private int bgItemColor2;
	private boolean firstWindowFocusChanged = true;

	private ActivityOpenActivityListBinding binding;
	private int tapAction = MENUITEM_ID_COPY_NAME;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		//更改主题
		int theme = getIntent().getIntExtra("mainTheme",R.style.WhiteTheme);
		pkg = getIntent().getStringExtra("pkg");
		if (pkg == null || pkg.isEmpty()) {
			finish();
			return;
		}
		name = getIntent().getStringExtra("name");
		if (name == null) name = pkg;
		setTheme(theme);
		boolean whiteTheme = theme == R.style.WhiteTheme;
		boolean mIsDarkMode1 = (theme == R.style.DarkMode01 || theme == R.style.DarkMode02);
		bgItemColor2 = mIsDarkMode1 ? 0x991B5E36 : 0x3049da49;
		binding = ActivityOpenActivityListBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		// 设置初始资源
		PackageManager pm = getPackageManager();
		try {
			appIcon = BitmapUtil.drawableToBitmap(pm.getApplicationIcon(pkg), 192);
		} catch (PackageManager.NameNotFoundException | SecurityException missing) {
			finish();
			return;
		}
		bgItemColor = ThemeUtil.getAttrColor(this, R.attr.darkModeColor);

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

		// PackageManager resolves relative names, aliases, permissions and implicit exported flags.
		try {
			ActivityInfo[] declared = pm.getPackageInfo(pkg,
					PackageManager.GET_ACTIVITIES | PackageManager.GET_DISABLED_COMPONENTS).activities;
			if (declared != null) Collections.addAll(activities, declared);
		} catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
			Log.w("AppActivities", unavailable.getClass().getSimpleName());
		}
		if (activities.isEmpty()) ShowToast.toast(this, getString(R.string.activities_unavailable));
		Collator collator = Collator.getInstance(java.util.Locale.CHINA);
		Collections.sort(activities, (a, b) -> a.exported == b.exported
				? collator.compare(a.name, b.name) : Boolean.compare(b.exported, a.exported));
		binding.listviewApp2333.setAdapter(new AppAdapter());
		binding.listviewApp2333.setOnItemClickListener((parent, view, position, id) ->
				performAction(activities.get(position), tapAction));
		binding.listviewApp2333.setOnItemLongClickListener((parent, view, position, id) -> {
			ActivityInfo selected = activities.get(position);
			PopupMenu popup = new PopupMenu(this, view, android.view.Gravity.END);
			Menu actions = popup.getMenu();
			actions.add(0, MENUITEM_ID_COPY_NAME, 0, R.string.copy_class_name);
			actions.add(0, COPY_COMPONENT, 1, R.string.copy_component_name);
			boolean allowed = canLaunch(selected);
			actions.add(0, MENUITEM_ID_OPEN, 2, R.string.launch_activity).setEnabled(allowed);
			actions.add(0, MENUITEM_ID_CREATE_SHORTCUT, 3, R.string.create_shortcut).setEnabled(allowed);
			actions.add(0, APP_SETTINGS, 4, R.string.ui_app_settings);
			popup.setOnMenuItemClickListener(action -> {
				performAction(selected, action.getItemId());
				return true;
			});
			popup.show();
			return true;
		});
	}

	private boolean canLaunch(ActivityInfo info) {
		if (!info.exported || !info.applicationInfo.enabled || (info.permission != null
				&& checkCallingOrSelfPermission(info.permission) != PackageManager.PERMISSION_GRANTED)) return false;
		try {
			int state = getPackageManager().getComponentEnabledSetting(new ComponentName(pkg, info.name));
			return state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ? info.enabled
					: state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
		} catch (SecurityException | IllegalArgumentException unavailable) {
			return false;
		}
	}

	private void performAction(ActivityInfo info, int action) {
		ComponentName component = new ComponentName(pkg, info.name);
		if (action == MENUITEM_ID_COPY_NAME || action == COPY_COMPONENT) {
			String text = action == COPY_COMPONENT ? component.flattenToString() : component.getClassName();
			AppUtil.copyCip(this, text);
			ShowToast.toast(this, text);
			return;
		}
		try {
			if (action == APP_SETTINGS) {
				AppUtil.gotoAppSetting(this, pkg);
			} else if (!canLaunch(info)) {
				ShowToast.toast(this, getString(R.string.activity_restricted));
			} else if (action == MENUITEM_ID_OPEN) {
				startActivity(new Intent().setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
			} else if (action == MENUITEM_ID_CREATE_SHORTCUT) {
				Intent launch = new Intent(Intent.ACTION_MAIN).setComponent(component);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
					pinShortcut(info, launch);
				} else if (checkCallingOrSelfPermission("com.android.launcher.permission.INSTALL_SHORTCUT")
						== PackageManager.PERMISSION_GRANTED) {
					sendBroadcast(new Intent("com.android.launcher.action.INSTALL_SHORTCUT")
							.putExtra(Intent.EXTRA_SHORTCUT_NAME, label(info)).putExtra("duplicate", false)
							.putExtra(Intent.EXTRA_SHORTCUT_INTENT, launch).putExtra(Intent.EXTRA_SHORTCUT_ICON, icon(info)));
				} else {
					ShowToast.toast(this, getString(R.string.shortcut_permission));
				}
			}
		} catch (ActivityNotFoundException | SecurityException | IllegalArgumentException | IllegalStateException e) {
			ShowToast.toast(this, getString(action == MENUITEM_ID_CREATE_SHORTCUT
					? R.string.shortcut_unsupported : R.string.activity_open_failed));
		}
	}

	private String label(ActivityInfo info) {
		CharSequence title = info.loadLabel(getPackageManager());
		return title == null || title.length() == 0 ? name : title.toString();
	}

	private Bitmap icon(ActivityInfo info) {
		if (info.icon == 0) return appIcon;
		Drawable icon = info.loadIcon(getPackageManager());
		return icon == null ? appIcon : BitmapUtil.drawableToBitmap(icon, 192);
	}

	@RequiresApi(Build.VERSION_CODES.O)
	private void pinShortcut(ActivityInfo info, Intent launch) {
		ShortcutManager manager = getSystemService(ShortcutManager.class);
		if (manager == null || !manager.isRequestPinShortcutSupported()
				|| !manager.requestPinShortcut(new ShortcutInfo.Builder(this, launch.getComponent().flattenToString())
						.setShortLabel(label(info)).setIcon(Icon.createWithBitmap(icon(info))).setIntent(launch).build(), null)) {
			Toast.makeText(this, R.string.shortcut_unsupported, Toast.LENGTH_SHORT).show();
		}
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

	private static final int COPY_COMPONENT = 4;
	private static final int APP_SETTINGS = 5;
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
		tapAction = item.getItemId();
		item.setChecked(true);
	}

	private final class AppAdapter extends BaseAdapter {
		@Override public int getCount() { return activities.size(); }
		@Override public ActivityInfo getItem(int position) { return activities.get(position); }
		@Override public long getItemId(int position) { return position; }

		@Override public View getView(int position, View convertView, ViewGroup parent) {
			ListitemActiBinding row;
			if (convertView == null) {
				row = ListitemActiBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				ListFont.apply(row.tvAppLabel, row.tvPkgName);
				row.getRoot().setTag(row);
			} else {
				row = (ListitemActiBinding) convertView.getTag();
			}
			ActivityInfo info = getItem(position);
			row.tvAppLabel.setText(label(info));
			row.tvPkgName.setText(info.name);
			if (info.icon == 0) row.browseappitemImageView1.setImageBitmap(appIcon);
			else row.browseappitemImageView1.setImageDrawable(info.loadIcon(getPackageManager()));
			row.itemLinearLayoutShadows1.setBackgroundColor(info.exported ? bgItemColor2 : bgItemColor);
			return row.getRoot();
		}
	}
}
