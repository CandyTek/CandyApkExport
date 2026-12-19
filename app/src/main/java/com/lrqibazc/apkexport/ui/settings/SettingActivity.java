package com.lrqibazc.apkexport.ui.settings;

import com.lrqibazc.apkexport.databinding.DialogEditBinding;

import com.lrqibazc.apkexport.databinding.ActivitySettingsBinding;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.data.DatabaseHelper;
import com.lrqibazc.apkexport.ui.main.HideAppActivity;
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

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Space;

import com.lrqibazc.apkexport.AppUpdates;
import com.rc.updater.Updater;
import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.FileUriUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.common.Global;
import com.lrqibazc.apkexport.server.FileServerService;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.view.pref.MyEditPreference;
import com.lrqibazc.apkexport.view.pref.MySwitchPreference;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import me.piebridge.brevent.protocol.BreventDisabled;

public class SettingActivity extends Activity {
	private ActivitySettingsBinding binding;
	private static final int RESULT_SELECT_BG_PICTURE = 1002;
	private static final int RESULT_SELECT_DRAWER_PICTURE = 1001;
	private static final int RESULT_CODE_THEME_CHANGE_RESTART = 887;


	private int childPosition;    // 当前设置页面

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 更改主题
		childPosition = getIntent().getIntExtra("childPosition",0);
		setTheme(SettingUtil.mainTheme);

		ThemeUtil.setScrollHide(this,0);
		binding = ActivitySettingsBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this,1);
		// 界面细节
		ThemeUtil.setSettingActivityUIDetail(this,SettingUtil.mainTheme);
		ThemeUtil.setActionBarHomeIndicator(this);

		// 从FragmentManager管理其中得到并且开始传输创建一个新的 PerfencesFragment
		PreferenceFragment childFragment;
		String strTitle;
		switch (childPosition) {
			case 1:
				childFragment = new SettingChildBackup();
				strTitle = getString(R.string.pref_main);
				break;
			case 2:
				childFragment = new SettingChildAppearance();
				strTitle = getString(R.string.pref_appearance);
				break;
			case 3:
				childFragment = new SettingChildQrcode();
				strTitle = getString(R.string.pref_transfer);
				break;
			case 4:
				childFragment = new SettingChildMore();
				strTitle = getString(R.string.pref_other);
				break;
			case 5:
				childFragment = new SettingChildAbout();
				strTitle = getString(R.string.pref_about);
				break;
			case 6:
				childFragment = new SettingChildFaster();
				strTitle = getString(R.string.pref_shortcuts);
				break;
			case 7:
				childFragment = new SettingChildCardIcon();
				strTitle = getString(R.string.pref_cards);
				break;
			case 8:
				childFragment = new ListFontSettings();
				strTitle = getString(R.string.pref_custom);
				break;
			case 0:
			default:
				childFragment = new FragmentSettingHome();
				strTitle = getString(R.string.activity_settings_title);
				setResult(RESULT_OK);
				break;
		}
		setTitle(strTitle);
		if (getFragmentManager().findFragmentById(R.id.root_fragment_layout) == null) {
			getFragmentManager().beginTransaction().replace(R.id.root_fragment_layout,childFragment).commit();
		}
	}

	public static class FragmentSettingHome extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_home);//加载xml文件
			findPreference("HomePre_Backup").setOnPreferenceClickListener(preference -> {
				openSettingChild(1);
				return false;
			});
			findPreference("HomePre_Appearance").setOnPreferenceClickListener(preference -> {
				openSettingChild(2);
				return false;
			});
			findPreference("HomePre_Custom").setOnPreferenceClickListener(preference -> {
				openSettingChild(8);
				return true;
			});
			findPreference("HomePre_Qrcode").setOnPreferenceClickListener(preference -> {
				openSettingChild(3);
				return false;
			});
			findPreference("HomePre_Others").setOnPreferenceClickListener(preference -> {
				openSettingChild(4);
				return false;
			});
			findPreference("HomePre_About").setOnPreferenceClickListener(preference -> {
				openSettingChild(5);
				return false;
			});
			findPreference("HomePre_Faster").setOnPreferenceClickListener(preference -> {
				openSettingChild(6);
				return false;
			});
		}

		//██ 转到 子设置页面 ██
		private void openSettingChild(int i) {
			Intent intent = new Intent(getActivity(),SettingActivity.class);
			intent.putExtra("childPosition",i);
			if (i == 2) {
				getActivity().startActivityForResult(intent,RESULT_CODE_THEME_CHANGE_RESTART);
			} else {
				getActivity().startActivity(intent);
			}
		}
	}

	public static class SettingChildBackup extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_bk);//加载xml文件

			findPreference("CustomNameRule1").setOnPreferenceClickListener(preference -> {
				startActivity(new Intent(getActivity(),CustomNameActivity.class));
				return true;
			});
		}
	}

	public static class SettingChildFaster extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_fast);//加载xml文件
		}
	}

	public static class SettingChildQrcode extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_share);
			findPreference("cleanv").setOnPreferenceClickListener(preference -> {
				FileServerService.revokeAccess();
				ShowToast.toast(getActivity(), getString(R.string.share_revoked));
				return true;
			});
		}
	}

	public static class SettingChildAppearance extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_ui);//加载xml文件
			getActivity().setResult(RESULT_OK);

			findPreference("list_theme001").setOnPreferenceClickListener(preference -> {
				getActivity().startActivityForResult(new Intent(getActivity(),ThemeSelectActivity.class),RESULT_CODE_THEME_CHANGE_RESTART);
				return true;
			});
			findPreference("Main_BG").setOnPreferenceClickListener(preference -> {
				new AlertDialog.Builder(getActivity()).setItems(getResources().getTextArray(R.array.MainBgList),(dialog,which) -> {
					dialog.dismiss();
					switch (which) {
						case 0:// 默认
							SettingUtil.setBackgroundMode(0);
							break;
						case 1:// 主题色
							String strTemp2 = SettingUtil.backgroundLevelText();
							showEditDialog2(strTemp2);
							break;
						case 2:// 颜色
							String strTemp = SettingUtil.backgroundColor();
							showEditDialog1(strTemp);
							break;
						case 3:// 图片
							startActivityResultAllType(getActivity(),RESULT_SELECT_BG_PICTURE);
							break;
						case 4:
							break;// 只是提示
					}
				}).create().show();
				return true;
			});
			findPreference("pref_child_card").setOnPreferenceClickListener(preference -> {
				openSettingChild(7);
				return true;
			});

			findPreference("Drawer_TopPicture1").setOnPreferenceClickListener(preference -> {
				new AlertDialog.Builder(getActivity()).setItems(getResources().getTextArray(R.array.DrawerBgList),(dialog,which) -> {
					dialog.dismiss();
					switch (which) {
						case 0:
							SettingUtil.setDrawerImage("defIMG1");
							break;    // 默认
						case 1:
							SettingUtil.setDrawerImage("colorBG1");
							break;    // 主题色
						case 2:
							SettingUtil.setDrawerImage("colorIMG1");
							break;    // 主题色2
						case 3:
							startActivityResultAllType(getActivity(),RESULT_SELECT_DRAWER_PICTURE);
							break;    // 选择图片
						case 4:
							SettingUtil.setDrawerImage("drawerNull1");
							break;// 无
					}
				}).create().show();
				return true;
			});

			((MyEditPreference) findPreference("Main_BG_ThemeColor")).setOnDialogClosedListener(positiveResult -> {
				if (positiveResult) {
					SettingUtil.setBackgroundMode(1);
				}
			});
		}

		private void showEditDialog1(String content) {
			DialogEditBinding editor = DialogEditBinding.inflate(LayoutInflater.from(getActivity()));
			EditText edit = editor.dialogEdittext;
			edit.setText(content);
			edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(9)});
			new AlertDialog.Builder(getActivity())
					.setTitle(R.string.color_hex)
					.setView(editor.getRoot())
					.setPositiveButton(android.R.string.ok,(dialog,which) -> {
						if (TextUtils.isEmpty(edit.getText())) {
							return;
						}
						SettingUtil.setBackgroundColor(edit.getText().toString());
						SettingUtil.setBackgroundMode(2);
					})
					.show();
			showIME(edit);
		}

		private void showEditDialog2(String content) {
			DialogEditBinding editor = DialogEditBinding.inflate(LayoutInflater.from(getActivity()));
			EditText edit = editor.dialogEdittext;
			edit.setText(content);
			edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
			edit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
			new AlertDialog.Builder(getActivity())
					.setTitle(R.string.color_brightness)
					.setView(editor.getRoot())
					.setPositiveButton(android.R.string.ok,(dialog,which) -> {
						String v = TextUtils.isEmpty(edit.getText()) ? "0.95" : edit.getText().toString();
						SettingUtil.setBackgroundLevelText(v);
						SettingUtil.setBackgroundMode(1);
					})
					.show();
			showIME(edit);
		}

		@Override
		public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen,Preference preference) {
			switch (preference.getKey()) {
				case "MDStatusBarDark":
				case "TopBar_TransparentAll":
				case "NavBar_Transparent1":
				case "TopBar_Transparent1":
				case "ScrollHideActionbar":
					restartMyself(getActivity(),((SettingActivity) getActivity()).childPosition);
					break;
				//case "UseRandomThemeMode":
				default:
					break;
			}
			return super.onPreferenceTreeClick(preferenceScreen,preference);
		}
		//██ 转到 子设置页面 ██
		private void openSettingChild(int i) {
			Intent intent = new Intent(getActivity(),SettingActivity.class);
			intent.putExtra("childPosition",i);
			if (i == 2) {
				getActivity().startActivityForResult(intent,RESULT_CODE_THEME_CHANGE_RESTART);
			} else {
				getActivity().startActivity(intent);
			}
		}
	}

	public static class SettingChildCardIcon extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_card);//加载xml文件
			findPreference("selectIconPkg").setOnPreferenceClickListener(preference -> {
				// 获取 所有图标包软件
				List<AppIconPkg> mlistAppInfo = new ArrayList<>();
				PackageManager pm = getActivity().getPackageManager();
				List<ResolveInfo> resolveInfos = pm.queryIntentActivities(new Intent("org.adw.launcher.THEMES"),
						PackageManager.GET_META_DATA);// 获得ResolveInfo对象
				for (ResolveInfo reInfo : resolveInfos) {
					AppIconPkg appInfo = new AppIconPkg();
					appInfo.setAppLabel((String) reInfo.loadLabel(pm));        // Label
					appInfo.setPkgName(reInfo.activityInfo.packageName);    // 包名
					appInfo.setAppIcon2(BitmapUtil.drawableToBitmap(reInfo.activityInfo.loadIcon(pm),192));
					mlistAppInfo.add(appInfo);
				}
				resolveInfos.clear();
				AppIconPkg appInfo = new AppIconPkg();
				appInfo.setAppLabel(getString(R.string.system_default));
				appInfo.setPkgName("");
				appInfo.setAppIcon2(BitmapUtil.drawableToBitmap(pm.getDefaultActivityIcon(),192));
				mlistAppInfo.add(appInfo);
				List<Map<String,Object>> listItems = new ArrayList<>();
				// 遍历将 图片 标题 放到map中，并添加到List集合中，用做 SimpleAdapter 的数据
				for (AppIconPkg info : mlistAppInfo) {
					Map<String,Object> map = new HashMap<>();
					map.put("image",info.getAppIcon2());
					map.put("title",info.getAppLabel());
					listItems.add(map);
				}
				final SimpleAdapter adapter = new SimpleAdapter(getActivity(),listItems,R.layout.listitem_iconpkg_dialog,
						new String[]{"title","image"},new int[]{R.id.title,R.id.image});
				// SimpleAdapter 一般只能用本地的R 资源，不支持直接显示bitmap的资源，如果想用的话要加下面的bind方法
				adapter.setViewBinder((view,data,textRepresentation) -> {
					if ((view instanceof ImageView) & (data instanceof Bitmap)) {
						((ImageView) view).setImageBitmap((Bitmap) data);
						return true;
					}
					return false;
				});
				new AlertDialog.Builder(getActivity())
						.setTitle(R.string.choose_icons)
						.setAdapter(adapter,(dialog,which) -> {
							dialog.dismiss();
							ShowToast.toast(getActivity(),mlistAppInfo.get(which).getPkgName());
							SettingUtil.setIconPack(mlistAppInfo.get(which).getPkgName());
						})
						.setOnDismissListener(dialog -> {
							for (AppIconPkg info : mlistAppInfo) {
								if (info.getAppIcon2() != null && !info.getAppIcon2().isRecycled()) {
									info.getAppIcon2().recycle();
								}
							}
							mlistAppInfo.clear();
							Runtime.getRuntime().gc();
						}).create().show();
				return true;
			});
			findPreference("ListItem_Style").setOnPreferenceClickListener(preference -> {
				getActivity().startActivity(new Intent(getActivity(),ListItemStyleActivity.class));
				return true;
			});
		}
	}

	public static class SettingChildMore extends PreferenceFragment {
		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_more);//加载xml文件

			findPreference("delIconCached1").setOnPreferenceClickListener(preference -> {
				clearCache(getActivity());
				return true;
			});
			findPreference("AppIcon_Cached01").setOnPreferenceClickListener(preference -> {
				showIconCacheDialog();
				return true;
			});
			findPreference("hidden_app1").setOnPreferenceClickListener(preference -> {
				startActivity(new Intent(getActivity(),HideAppActivity.class));
				return true;
			});
			findPreference("RequestHeiYuPermission").setOnPreferenceClickListener(preference -> {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
					if (getActivity().checkSelfPermission(BreventDisabled.PERMISSION) != PackageManager.PERMISSION_GRANTED) {
						// 申请权限
						getActivity().requestPermissions(new String[]{BreventDisabled.PERMISSION},59526);// 黑阈api的什么 权限码
					} else {
						ShowToast.toast(getActivity(),getString(R.string.brevent_granted));
					}
				} else {
					ShowToast.toast(getActivity(),getString(R.string.requires_android_n));
				}
				return true;
			});
			//		}else ToastManager.showToast(getActivity(), "已获得\"冰箱\"权限");
			//	}else ToastManager.showToast(getActivity(), getString(R.string.requires_android_n));
			findPreference("RequestStoragePermission").setOnPreferenceClickListener(preference -> {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
					if (getActivity().checkSelfPermission(
							Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
						//申请权限，其中 0 是权限申请码，用来标志权限申请的
						getActivity().requestPermissions(
								new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE,Manifest.permission.READ_EXTERNAL_STORAGE},0);
					} else {
						ShowToast.toast(getActivity(),getString(R.string.storage_granted));//拥有权限
					}
				} else {
					ShowToast.toast(getActivity(),getString(R.string.open_settings_manually));
				}
				return true;
			});
			findPreference("FreshLabelCache").setOnPreferenceClickListener(preference -> {
				SettingUtil.setFirstLaunch(true);
				DatabaseHelper helper = new DatabaseHelper(getActivity());
				SQLiteDatabase db = helper.getWritableDatabase();
				db.execSQL("delete from appinfo");
				db.close();
				ShowToast.toast(getActivity(),getString(R.string.ui_done));
				return true;
			});
		}

		//弹出图标缓存 提示框
		private void showIconCacheDialog() {
			boolean iconCache = SettingUtil.cacheIcons();
			// 获取 SQL表大小
			DatabaseHelper helper = new DatabaseHelper(getActivity());
			SQLiteDatabase db = helper.getReadableDatabase();

			String sizeFolderTemp = FileUtil.numToSizeDb(new File(db.getPath()).length());
			db.close();

			new AlertDialog.Builder(getActivity())
					.setTitle(iconCache ? R.string.icon_cache_enabled : R.string.icon_cache_disabled)
					.setMessage(getString(R.string.cache_prompt, sizeFolderTemp))
					.setNegativeButton(R.string.disable_cache,(dialog,which) -> {
						SettingUtil.setCacheIcons(false);
						((MySwitchPreference) findPreference("AppIcon_Cached01")).changeBoolean(false);
					})
					.setPositiveButton(R.string.enable_cache,(dialogInterface,i) -> {
						SettingUtil.setCacheIcons(true);
						((MySwitchPreference) findPreference("AppIcon_Cached01")).changeBoolean(true);
					})
					.create().show();
		}
	}

	public static class SettingChildAbout extends PreferenceFragment {
		private ListPreference frequency;
		private int cisu = 0;
		private boolean diyicikdqi = true;
		private String[] eggs;

		@Override
		public void onCreate(Bundle savedInstanceState) {
			super.onCreate(savedInstanceState);
			addPreferencesFromResource(R.xml.pref_about);//加载xml文件
			eggs = getResources().getStringArray(R.array.StringEgg);

			findPreference("about_opensource_license").setOnPreferenceClickListener(preference -> {
				startActivity(new Intent(getActivity(),OpenSourceLicenseActivity.class));
				return true;
			});
			findPreference("display_version_name").setSummary("v" + BuildConfig.VERSION_NAME);
			frequency = (ListPreference) findPreference("app_update_frequency");
			frequency.setEntryValues(new String[]{Updater.Frequency.DAILY.name(), Updater.Frequency.WEEKLY.name(),
					Updater.Frequency.NEVER.name()});
			frequency.setOnPreferenceChangeListener((preference, value) -> {
				Updater.setFrequency(Updater.Frequency.valueOf((String) value));
				showFrequency();
				return true;
			});
			findPreference("check_updates").setOnPreferenceClickListener(preference -> {
				Updater.check(getActivity());
				return true;
			});
			findPreference("about_share_app").setOnPreferenceClickListener(preference -> {
				shareMainApk();
				return true;
			});
			findPreference("about_logo").setOnPreferenceClickListener(preference -> {
				AppUtil.openBrowser(getActivity(), AppUpdates.HOMEPAGE);
				return true;
			});
			findPreference("display_version_name").setOnPreferenceClickListener(preference -> {
				cisu++;
				if (cisu > 13) {
					if (diyicikdqi) {
						diyicikdqi = false;
						boolean tempB = !SettingUtil.extraColors();
						SettingUtil.setExtraColors(tempB);
					}
					Random r = new Random();
					int a = r.nextInt(25);
					ShowToast.toast(eggs[a]);
				}
				return true;
			});
		}

		@Override public void onResume() {
			super.onResume();
			// The update dialog can also disable automatic checks.
			showFrequency();
		}

		private void showFrequency() {
			frequency.setValue(Updater.frequency().name());
			frequency.setSummary(frequency.getEntry());
		}

		//分享APP安装包
		private void shareMainApk() {
			Global.shareThisApp(getActivity());
		}
	}

	private boolean mListStyled;
	private boolean mBoolGuiFirstDone = true;
	@Override
	public void onResume() {
		super.onResume();
		// 设置列表 隐藏滚动条，匹配fits空白，取消分隔线
		if (!mListStyled) {
			ListView list = findViewById(android.R.id.list);
			list.setNestedScrollingEnabled(true);
			list.setClipToPadding(false);
			list.setFitsSystemWindows(true);
			list.setVerticalScrollBarEnabled(false);
			list.setDivider(null);
			mListStyled = true;
		}
	}
	//██ 启动初始化加载完成 事件 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (mBoolGuiFirstDone) {
			mBoolGuiFirstDone = false;
			// 设置顶部空白占位
			if (SettingUtil.isTransNavBar || SettingUtil.isTransTopBar) {
				Space mainFloatBtnDiv1 = binding.topBarSpace;
				ViewGroup.LayoutParams params = mainFloatBtnDiv1.getLayoutParams();
				params.height = findViewById(android.R.id.list).getPaddingTop();
				mainFloatBtnDiv1.setLayoutParams(params);
			}
		}
	}

	//██ 点击菜单_功能事件 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	public static void showIME(EditText edit) {
		edit.postDelayed(() -> {
			if (!edit.isAttachedToWindow() || !edit.hasFocus()) return;
			InputMethodManager manager = (InputMethodManager) edit.getContext().getSystemService(Activity.INPUT_METHOD_SERVICE);
			if (manager != null) manager.showSoftInput(edit, 0);
		}, 200);
		edit.requestFocus();
	}

	public static void clearCache(Activity a) {
		String cachedIconFolder = a.getExternalCacheDir().toString() + "/AppIcon";
		File dir = new File(cachedIconFolder);
		FileUtil.deleteFolder(dir);
		DatabaseHelper helper = new DatabaseHelper(a);
		SQLiteDatabase db = helper.getWritableDatabase();
		db.execSQL("delete from cachePNG");
		db.close();
		ShowToast.toast(a,a.getString(R.string.cleanup_complete));
	}

	@Override
	public void onActivityResult(int req,int res,Intent intent) {
		super.onActivityResult(req,res,intent);
		if (res == Activity.RESULT_OK) {
			switch (req) {
				case RESULT_SELECT_DRAWER_PICTURE:
				case RESULT_SELECT_BG_PICTURE:
					if (intent == null || intent.getData() == null) return;
					String path;
					try {
						path = FileUriUtil.getRealPath(this, intent.getData());
					} catch (RuntimeException unavailable) {
						path = null;
					}
					if (path == null || !new File(path).isFile()) {
						ShowToast.toast(this, getString(R.string.picture_unavailable));
						return;
					}
					if (req == RESULT_SELECT_DRAWER_PICTURE) {
						SettingUtil.setDrawerImage(path);
					} else {
						SettingUtil.setBackgroundImage(path);
						SettingUtil.setBackgroundMode(3);
					}
					ShowToast.toast(this, path);
					break;
				case RESULT_CODE_THEME_CHANGE_RESTART: {
					// 主设置页面，用户可能更改了外观，不管改不改了，都初始化一下设置，重载一下
					// 外观设置页面，收到 选择主题页面 返回值，证明用户更改了主题，需要重载刷新界面
					SettingUtil.initDarkModeAndTheme();
					// 重载
					restartMyself(this,childPosition);
				}
				break;
			}
		}
	}
	private static void restartMyself(Activity a,int position) {
		Intent restartIntent = new Intent(a,SettingActivity.class);
		restartIntent.putExtra("childPosition",position);
		a.startActivity(restartIntent);
		a.overridePendingTransition(0,R.anim.alpha_out);
		a.finish();
	}

	private static void startActivityResultAllType(Activity c,int a) {
		Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
		intent.setType("*/*");//设置类型，我这里是任意类型，任意后缀的可以这样写。
		c.startActivityForResult(intent,a);
	}

	@Override
	public void finish() {
		SettingUtil.initAllPrefValue();
		super.finish();
	}

	private static class AppIconPkg {
		private String appLabel;        // 标签
		private Bitmap appIcon2;        // 图像
		private String pkgName;        // 包名
		private String openActivityName;// 启动类名

		public String getAppLabel() {
			return appLabel;
		}

		public void setAppLabel(String appName) {
			this.appLabel = appName;
		}

		public String getPkgName() {
			return pkgName;
		}

		public void setPkgName(String pkgName) {
			this.pkgName = pkgName;
		}

		public String getActName() {
			return openActivityName;
		}

		public void setActName(String actname) {
			this.openActivityName = actname;
		}

		public Bitmap getAppIcon2() {
			return appIcon2;
		}

		public void setAppIcon2(Bitmap appIcon2) {
			this.appIcon2 = appIcon2;
		}
	}
}
