package com.lrqibazc.apkexport.ui.main;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.os.Build;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.DialogClickMenuWearableBinding;
import com.lrqibazc.apkexport.databinding.BottomsheetClickMenuBinding;
import com.lrqibazc.apkexport.databinding.BottomsheetShareBinding;
import com.lrqibazc.apkexport.databinding.BottomsheetMoreBinding;

import com.lrqibazc.apkexport.server.FileServerService;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ShapeSelector;
import com.lrqibazc.apkexport.util.ThemeUtil;
import android.app.Dialog;
import java.util.ArrayList;
import java.util.List;

/** Shows the bottom sheets for acting on one app: its menu and its share options. */
final class AppMenuSheets {
	private final MainActivity host;

	AppMenuSheets(MainActivity host) {
		this.host = host;
	}

	private Dialog appMenu;
	private Dialog shareMenu;
	private Dialog batchMenu;
	private TextView title;
	private TextView subtitle;
	private LinearLayout firstRow;
	private LinearLayout secondRow;
	private LinearLayout extraRow;
	private LinearLayout lastRow;
	private final ArrayList<String> shareLabels = new ArrayList<>();
	private final ArrayList<String> sharePackages = new ArrayList<>();
	private String mimeType = "application/*";
	private int sendAction;
	private int clickMenuPage = 0;

	String mimeType() { return mimeType; }
	int sendAction() { return sendAction; }

	void dismissAppMenu() {
		if (appMenu != null) appMenu.dismiss();
	}

	void dismissShareMenu() {
		if (shareMenu != null) shareMenu.dismiss();
	}

	void dismissBatchMenu() {
		if (batchMenu != null) batchMenu.dismiss();
	}

	void dismissAll() {
		dismissAppMenu();
		dismissShareMenu();
		dismissBatchMenu();
	}

	private boolean mClickMenuExpAnimFirst = true;

	private int heightBottomSheetClickMenu = 924;

	//██ 点击功能栏 BottomSheet ██
	void showBottomSheetClick(boolean isShow) {
		if (appMenu == null || host.isWatchDevice) {
			// 点击_菜单
			float dpi = host.getDensity();
			// 匹配夜间模式, 设置dialog主题
			if (host.isDarkMode) {
				appMenu = new Dialog(host,R.style.Menutheme3_1);
			} else {
				appMenu = new Dialog(host,R.style.Menutheme2);
			}
			DialogClickMenuWearableBinding watch = host.isWatchDevice
					? DialogClickMenuWearableBinding.inflate(host.getLayoutInflater()) : null;
			BottomsheetClickMenuBinding phone = host.isWatchDevice
					? null : BottomsheetClickMenuBinding.inflate(host.getLayoutInflater());
			LinearLayout root = watch != null ? watch.getRoot() : phone.getRoot();
			mClickMenuExpAnimFirst = false;
			clickMenuPage = 1;
			title = (watch != null ? watch.mainClickMenuTitle1 : phone.mainClickMenuTitle1);
			subtitle = (watch != null ? watch.mainClickMenuSubTitle1 : phone.mainClickMenuSubTitle1);
			LinearLayout linClickMenuTitle = (watch != null ? watch.clickMenuTitleLin1 : phone.clickMenuTitleLin1);
			firstRow = (watch != null ? watch.dialogclickmenuLinearLayout11 : phone.dialogclickmenuLinearLayout11);
			// 初始化视图内控件
			secondRow = (watch != null ? watch.dialogclickmenuLinearLayout12 : phone.dialogclickmenuLinearLayout12);
			extraRow = (watch != null ? watch.dialogclickmenuLinearLayout14 : phone.dialogclickmenuLinearLayout14);
			lastRow = (watch != null ? watch.dialogclickmenuLinearLayout15 : phone.dialogclickmenuLinearLayout15);
			if (SettingUtil.removeHideAction()) {
				(watch != null ? watch.clickMenuHideBtn : phone.clickMenuHideBtn).setVisibility(View.INVISIBLE);
				(watch != null ? watch.clickMenuUninstallBtn : phone.clickMenuUninstallBtn).setVisibility(View.INVISIBLE);
			}
			View blankView1 = (watch != null ? watch.blankBottom1 : phone.blankBottom1);
			// 是否 隐藏标题栏
			if (!host.isWatchDevice && SettingUtil.hideMenuTitle()) {
				linClickMenuTitle.setVisibility(View.GONE);
				LinearLayout lin1 = phone.ClickMenuTopBar1;
				lin1.setPadding(0,(int) (14 * dpi),0,(int) (12 * dpi));
			} else {
				linClickMenuTitle.setOnClickListener(v -> {
					AppUtil.copyCip(host,host.selectedPackageName);
					host.showMessage(host.getString(R.string.package_copied));
				});
			}
			// 设置圆角大小
			if (!host.isWatchDevice && host.bottomSheetRadiusSize != 20) {
				LinearLayout lin1 = phone.ClickMenuTopBar1;
				lin1.setBackground(new ShapeSelector()
						.setDefaultBgColor(ThemeUtil.getAttrColor(host,R.attr.darkModeColor))
						.setEachCornerRadius(host.bottomSheetRadiusSize * dpi,host.bottomSheetRadiusSize * dpi,0,0)
						.create());
				if (host.bottomSheetRadiusSize > 20) {
					LinearLayout.LayoutParams lpTv = (LinearLayout.LayoutParams) lin1.getLayoutParams();
					lpTv.height = (int) (host.bottomSheetRadiusSize * dpi);
					lin1.setLayoutParams(lpTv);
					lin1.setPadding(0,(int) ((host.bottomSheetRadiusSize / 2) * dpi),0,0);
				}
			}
			// 添加下面按钮事件内的显隐动画
			AnimatorSet set = new AnimatorSet();
			set.play(ObjectAnimator.ofFloat(root,"translationY",20f,180f,100f,40f,0f));
			Button mMenuBtn01 = (watch != null ? watch.btnBottomshMore01 : phone.btnBottomshMore01);
			// 更多按钮 事件，显隐6行按钮
			mMenuBtn01.setOnClickListener(v -> {
				if (mClickMenuExpAnimFirst) {
					mClickMenuExpAnimFirst = false;
				} else {
					set.setDuration(130).start();
				}
				if (clickMenuPage == 0) {
					clickMenuPage = 1;
					firstRow.setVisibility(View.VISIBLE);
					secondRow.setVisibility(View.VISIBLE);
					extraRow.setVisibility(View.GONE);
					lastRow.setVisibility(View.GONE);
				} else {
					clickMenuPage = 0;
					firstRow.setVisibility(View.GONE);
					secondRow.setVisibility(View.GONE);
					extraRow.setVisibility(View.VISIBLE);
					lastRow.setVisibility(View.VISIBLE);
				}
			});
			// 转到市场 长按事件，快速转到某市场功能
			(watch != null ? watch.clickMenuBtnAppMarket : phone.clickMenuBtnAppMarket).setOnLongClickListener(v -> {
				appMenu.dismiss();
				selFastGoAppMarket();
				return true;
			});
			// 关闭二维码服务 长按事件
			(watch != null ? watch.clickMenuBtnQrCode : phone.clickMenuBtnQrCode).setOnLongClickListener(v -> {
				appMenu.dismiss();
				host.stopService(new Intent(host,FileServerService.class));
				host.showMessage(host.getString(R.string.qr_closed));
				return true;
			});
			// 备份 长按事件，快速转到自定义文件名功能
			(watch != null ? watch.clickMenuButtonBackup : phone.clickMenuButtonBackup).setOnLongClickListener(v -> {
				appMenu.dismiss();
				host.openCustomNameActivity(MainActivity.RESULT_CODE_CUSTOM_ACTIVITY_CLICKMENU);
				return true;
			});
			// 分享 长按事件，快速转到自定义文件名功能
			(watch != null ? watch.clickMenuButtonShare : phone.clickMenuButtonShare).setOnLongClickListener(v -> {
				heightBottomSheetClickMenu = appMenu.getWindow().getDecorView().findViewById(android.R.id.content).getHeight();
				appMenu.dismiss();
				showBottomSheetShare();
				return true;
			});
			(watch != null ? watch.clickMenuBtnAMFile : phone.clickMenuBtnAMFile).setOnLongClickListener(v -> {
				appMenu.dismiss();
				host.setXmlParserModeDialog();
				return true;
			});
			Button clickMenuBtnParserApk = (watch != null ? watch.clickMenuBtnParserApk : phone.clickMenuBtnParserApk);
			Button clickMenuBtnAMFile = (watch != null ? watch.clickMenuBtnAMFile : phone.clickMenuBtnAMFile);
			Button clickMenuBtnFrozenApp = (watch != null ? watch.clickMenuBtnFrozenApp : phone.clickMenuBtnFrozenApp);
			Button clickMenuBtnUnFrozenApp = (watch != null ? watch.clickMenuBtnUnFrozenApp : phone.clickMenuBtnUnFrozenApp);
			(watch != null ? watch.clickMenuBtnUnFrozenExpand : phone.clickMenuBtnUnFrozenExpand).setOnClickListener(v -> {
				if (clickMenuBtnParserApk.getVisibility() == View.VISIBLE) {
					clickMenuBtnParserApk.setVisibility(View.GONE);
					clickMenuBtnAMFile.setVisibility(View.GONE);
					clickMenuBtnFrozenApp.setVisibility(View.VISIBLE);
					clickMenuBtnUnFrozenApp.setVisibility(View.VISIBLE);
				} else {
					clickMenuBtnParserApk.setVisibility(View.VISIBLE);
					clickMenuBtnAMFile.setVisibility(View.VISIBLE);
					clickMenuBtnFrozenApp.setVisibility(View.GONE);
					clickMenuBtnUnFrozenApp.setVisibility(View.GONE);
				}
			});

			//█ 分隔 分隔 █
			appMenu.setContentView(root);
			Window dialogWindow = appMenu.getWindow();
			dialogWindow.setGravity(Gravity.BOTTOM);                            // 设置dialog为靠着屏幕边缘
			dialogWindow.setWindowAnimations(R.style.DialogAnimationBottom);    // 添加动画
			ThemeUtil.styleOverlayBars(dialogWindow, host.isWhiteTheme, host.isDarkMode);
			WindowManager.LayoutParams lp = dialogWindow.getAttributes();
			int bottom = ScreenUtil.getNavigationBarHeight(host);
			if (host.isTransNavBar || bottom > 0) {
				dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
				dialogWindow.setStatusBarColor(0x00000000);
				dialogWindow.setNavigationBarColor(0x00000000);
				// 透明导航栏时，需要填充为灰色背景的空View，以此来代替导航栏
				LinearLayout.LayoutParams lpTv = (LinearLayout.LayoutParams) blankView1.getLayoutParams();
				lpTv.height = bottom;
				blankView1.setLayoutParams(lpTv);
			} else {
				mMenuBtn01.setBackground(host.getDrawable(R.drawable.bg_rect_ripple_grey));
			}

			lp.width = host.getResources().getDisplayMetrics().widthPixels;            // 设置dialog宽度
			// 设置点击菜单，的标题和副标题文本的margin-left，对齐下面12个按钮的左边。计算出按钮左边空白的大小
			// 200dp是4个图标的大小，屏幕宽度减以上除8，即是左边空白的大小
			int btnMarginLeft = (int) ((lp.width - dpi * 200) / 8);
			linClickMenuTitle.setPadding(btnMarginLeft,0,btnMarginLeft,0);

			dialogWindow.setAttributes(lp);
		}
		if (isShow) {
			appMenu.show();
			title.setText(host.selectedLabel);
			subtitle.setText(host.selectedPackageName);

			if (SettingUtil.resetMenuPage() && clickMenuPage == 0) {
				clickMenuPage = 1;
				firstRow.setVisibility(View.VISIBLE);
				secondRow.setVisibility(View.VISIBLE);
				extraRow.setVisibility(View.GONE);
				lastRow.setVisibility(View.GONE);
			}
		}
	}

	//██ 分享栏 BottomSheet ██
	void showBottomSheetShare() {
		if (shareMenu == null || host.isWatchDevice) {
			// 分享_菜单
			float dip = host.getDensity();
			// 匹配夜间模式, 设置dialog主题
			if (host.isDarkMode) {
				shareMenu = new Dialog(host,R.style.Menutheme3_1);
			} else {
				shareMenu = new Dialog(host,R.style.Menutheme2);
			}
			BottomsheetShareBinding views = BottomsheetShareBinding.inflate(host.getLayoutInflater());
			LinearLayout root = views.getRoot();
			// 设置圆角大小
			if (host.bottomSheetRadiusSize != 20) {
				LinearLayout lin1 = views.ClickMenuTopBar1;
				lin1.setBackground(new ShapeSelector()
						.setDefaultBgColor(ThemeUtil.getAttrColor(host,R.attr.darkModeColor))
						.setEachCornerRadius(host.bottomSheetRadiusSize * dip,host.bottomSheetRadiusSize * dip,0,0)
						.create());
				if (host.bottomSheetRadiusSize > 20) {
					LinearLayout.LayoutParams lpTv = (LinearLayout.LayoutParams) lin1.getLayoutParams();
					lpTv.height = (int) (host.bottomSheetRadiusSize * dip);
					lin1.setLayoutParams(lpTv);
					lin1.setPadding(0,(int) ((host.bottomSheetRadiusSize / 2f) * dip),0,0);
				}
			}
			RadioGroup RGMimeType = views.RGMimeType;
			RadioGroup RGFastGo = views.RGFastGo;

			CheckBox cbShareDialogMimeType = views.cbShareDialogMimeType;
			cbShareDialogMimeType.setOnCheckedChangeListener(
					(buttonView,isChecked) -> RGMimeType.setVisibility(isChecked ? View.VISIBLE : View.GONE));
			CheckBox cbShareDialogDetectGotoShare = views.cbShareDialogDetectGotoShare;
			cbShareDialogDetectGotoShare.setOnCheckedChangeListener(
					(buttonView,isChecked) -> RGFastGo.setVisibility(isChecked ? View.VISIBLE : View.GONE));
			RGMimeType.setOnCheckedChangeListener((group,checkedId) -> {
				if (checkedId == R.id.mimeType_RB_Send1) {
					setShareApkMimeType(1);
				} else if (checkedId == R.id.mimeType_RB_Send2) {
					setShareApkMimeType(2);
				} else if (checkedId == R.id.mimeType_RB_Send3) {
					setShareApkMimeType(3);
				} else if (checkedId == R.id.mimeType_RB_Send4) {
					setShareApkMimeType(4);
				} else if (checkedId == R.id.mimeType_RB_Send5) {
					setShareApkMimeType(5);
				} else if (checkedId == R.id.mimeType_RB_View1) {
					setShareApkMimeType(6);
				} else if (checkedId == R.id.mimeType_RB_View2) {
					setShareApkMimeType(7);
				} else if (checkedId == R.id.mimeType_RB_View3) {
					setShareApkMimeType(8);
				} else if (checkedId == R.id.mimeType_RB_View4) {
					setShareApkMimeType(9);
				} else if (checkedId == R.id.mimeType_RB_View5) {
					setShareApkMimeType(10);
				}
				host.isFastGoApkShare = false;
				refreshShareFastGoList();
				addShareFastGoRadioButton(RGFastGo);
			});
			refreshShareFastGoList();
			addShareFastGoRadioButton(RGFastGo);

			CheckBox CBShareCustomName = views.CBShareCustomName;
			CBShareCustomName.setChecked(host.isUseShareCustomName);
			CBShareCustomName.setOnCheckedChangeListener((buttonView,isChecked) -> {
				SettingUtil.setCustomShareName(isChecked);
				host.isUseShareCustomName = isChecked;
			});

			//█ 分隔 分隔 █
			shareMenu.setContentView(root);
			Window dialogWindow = shareMenu.getWindow();
			dialogWindow.setGravity(Gravity.BOTTOM);                            // 设置dialog为靠着屏幕边缘
			dialogWindow.setWindowAnimations(R.style.DialogAnimationBottom);    // 添加动画
			WindowManager.LayoutParams lp = dialogWindow.getAttributes();        // 获取对话框当前的参数值
			lp.width = host.getResources().getDisplayMetrics().widthPixels;            // 设置dialog宽度
			lp.height = (heightBottomSheetClickMenu < 20) ? 924 : shareMenuHeight();

			if (host.isTransNavBar || ScreenUtil.getNavigationBarHeight(host) > 0) {
				dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			}
			dialogWindow.setAttributes(lp);
		}
		shareMenu.show();
	}

	public int shareMenuHeight() {
		DisplayMetrics dm = new DisplayMetrics();
		WindowManager windowMgr = (WindowManager) host.getSystemService(MainActivity.WINDOW_SERVICE);
		windowMgr.getDefaultDisplay().getRealMetrics(dm);
		int max = heightBottomSheetClickMenu + (int) (88 * dm.density);
		if (max > dm.heightPixels) {
			return dm.heightPixels;
		} else {
			return max;
		}
	}

	/** ██ 刷新列表数据 直接用...分享  ██ */
	void refreshShareFastGoList() {
		List<ResolveInfo> resolveInfos = AppUtil.getAllAppShareList(host, mimeType, sendAction);
		shareLabels.clear();
		sharePackages.clear();

		shareLabels.add(host.getString(R.string.chooser_default));
		sharePackages.add("");
		for (ResolveInfo item : resolveInfos) {
			shareLabels.add((String) item.loadLabel(host.pm));
			sharePackages.add(item.activityInfo.packageName);
		}
		resolveInfos.clear();
	}

	/** ██ 刷新列表 添加item 直接用...分享  ██ */
	void addShareFastGoRadioButton(RadioGroup RG) {
		// 移除所有子控件
		RG.removeAllViews();
		// 初始化样式
		int paddTopBottom = (int) (ScreenUtil.getDensity(host) * 10);
		int[][] states = new int[][]{new int[]{}}; // selector 是从上到下依次匹配的
		int[] colors = new int[]{host.getResources().getColor(R.color.sortGreenDark)};
		ColorStateList colorStateList = new ColorStateList(states,colors);
		// 正常选择直接使用xxx分享的选项事件
		CompoundButton.OnCheckedChangeListener listener = (buttonView,isChecked) -> {
			if (isChecked && !TextUtils.isEmpty(buttonView.getHint())) {
				host.mStrFastApkShare = buttonView.getHint().toString();
				host.isFastGoApkShare = true;
			}
		};
		// 默认弹出的选项事件
		CompoundButton.OnCheckedChangeListener listener2 = (buttonView,isChecked) -> {
			if (isChecked) {
				host.isFastGoApkShare = false;
			}
		};
		int firstRbId = View.generateViewId();
		RadioButton firstRb = addShareDetectGoCustomRadiobutton(RG,0,colorStateList,listener2,paddTopBottom);
		firstRb.setId(firstRbId);
		// 批量添加 RadioButton 按钮
		for (int i = 1;i < shareLabels.size();i++) {
			addShareDetectGoCustomRadiobutton(RG,i,colorStateList,listener,paddTopBottom);
		}
		RG.check(firstRbId);
	}

	RadioButton addShareDetectGoCustomRadiobutton(RadioGroup RG,int i,ColorStateList colorStateList,CompoundButton.OnCheckedChangeListener listener,int paddTopBottom) {
		RadioButton radioButton = new RadioButton(host);
		radioButton.setMinWidth(0);
		radioButton.setMinHeight(host.getResources().getDimensionPixelSize(R.dimen.touch_target));
		radioButton.setText(shareLabels.get(i));
		radioButton.setTextSize(TypedValue.COMPLEX_UNIT_SP,12);
		radioButton.setButtonTintList(colorStateList);
		radioButton.setSingleLine(true);
		radioButton.setHint(sharePackages.get(i));
		radioButton.setOnCheckedChangeListener(listener);
		radioButton.setPadding(0,paddTopBottom,0,paddTopBottom);
		RG.addView(radioButton,ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
		return radioButton;
	}

	private static final String[] SHARE_MIME_TYPES = new String[]{
			"","application/*","application/vnd.android.package-archive","*/*","application/x-zip-compressed","application/zip"
			,"application/*","application/vnd.android.package-archive","*/*","application/x-zip-compressed","application/zip"
	};

	void setShareApkMimeType(int index) {
		sendAction = index > 5 ? 1 : 0;
		mimeType = SHARE_MIME_TYPES[index];
	}

	Dialog showAppMenu() {
		showBottomSheetClick(true);
		return appMenu;
	}

	//██ 长按快速转到 某市场功能 ██
	void selFastGoAppMarket() {
		if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) {
			return;
		}
		List<ResolveInfo> resolveInfos = AppUtil.getAllAppMarketList(host);
		ArrayList<String> tempL = new ArrayList<>();
		for (ResolveInfo item : resolveInfos) {
			tempL.add((String) item.loadLabel(host.pm));
		}
		new AlertDialog.Builder(host)
				.setTitle(R.string.market_default)
				.setSingleChoiceItems(tempL.toArray(new String[0]),-1,(dialog,which) -> {
					host.strFastGoAppMarket = resolveInfos.get(which).activityInfo.packageName;
					host.isFastGoAppMarket = true;
					resolveInfos.clear();
					dialog.dismiss();
				})
				.setNegativeButton(R.string.pref_default,(dialog,which) -> {
					host.isFastGoAppMarket = false;
					resolveInfos.clear();
				})
				.show();
		tempL.clear();
	}

	// 打开批量更多选择菜单
	void showBatchMenu() {
		if (batchMenu == null) {
			float dpi = host.getDensity();
			// 多选_菜单
			if (host.isDarkMode) {
				batchMenu = new Dialog(host,R.style.Menutheme3_1);
			} else {
				batchMenu = new Dialog(host,R.style.Menutheme2);
			}
			BottomsheetMoreBinding views = BottomsheetMoreBinding.inflate(host.getLayoutInflater());
			LinearLayout root = views.getRoot();
			Button menuBtn1 = views.multiMenuBtn02;
			menuBtn1.setOnLongClickListener(v -> {
				host.openCustomNameActivity(MainActivity.RESULT_CODE_CUSTOM_ACTIVITY_MOREMENU);
				return true;
			});
			// 设置圆角大小
			if (host.bottomSheetRadiusSize != 20) {
				LinearLayout lin1 = views.ClickMenuTopBar1;
				lin1.setBackground(new ShapeSelector()
						.setDefaultBgColor(ThemeUtil.getAttrColor(host,R.attr.darkModeColor))
						.setEachCornerRadius(host.bottomSheetRadiusSize * dpi,host.bottomSheetRadiusSize * dpi,0,0)
						.create());
				if (host.bottomSheetRadiusSize > 20) {
					LinearLayout.LayoutParams lpTv = (LinearLayout.LayoutParams) lin1.getLayoutParams();
					lpTv.height = (int) (host.bottomSheetRadiusSize * dpi);
					lin1.setLayoutParams(lpTv);
					lin1.setPadding(0,(int) ((host.bottomSheetRadiusSize / 2f) * dpi),0,0);
				}
			}

			// 初始化视图
			batchMenu.setContentView(root);
			Window dialogWindow2 = batchMenu.getWindow();
			dialogWindow2.setGravity(Gravity.BOTTOM);
			dialogWindow2.setWindowAnimations(R.style.DialogAnimationBottom); // 添加动画
			WindowManager.LayoutParams lp = dialogWindow2.getAttributes(); // 获取对话框当前的参数值
			//lp.x = 0; // 新位置X坐标
			//lp.y = 0; // 新位置Y坐标
			lp.width = host.getResources().getDisplayMetrics().widthPixels; // 宽度

			//lp.alpha = 9f; // 透明度
			dialogWindow2.setAttributes(lp);
		}
		batchMenu.show();
	}
}
