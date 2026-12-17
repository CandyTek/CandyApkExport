package com.lrqibazc.apkexport.model;

import android.graphics.Bitmap;

/** 主界面，存储应用程序信息的javabean */
public class AppInfo {
	private String label;			// 应用名称
	private String pkgName;			// 包名
	private Bitmap icon2;			// 图标 Bitmap
	private String timeStr;			// 日期		显示专用
	private String sizeStr;			// Apk大小	显示专用
	private String versionStr;		// 版本号	显示专用

	private Long installTime;		// 安装日期
	private Long updateTime;		// 更新日期
	private Long size;				// Apk大小
	private int versionCode;		// 版本号
	private String versionName;		// 版本名

	private int targetSdk;			// targetSdk
	private int minSdk;				// minSdk
	private String labelPinyin;		// 名称转拼音 搜索专用

	private boolean systemApp;		// 系统应用
	private String twoFolderPath;	// 安装包所在路径的 前两个文件夹
	private boolean frozenApp;		// 冻结状态
	private String installer;		// 安装来源
	private String[] splitSourceDirs;
	private String sourceDir;		// 安装包所在路径
	private boolean iconPkgExist;	// 该应用 在图标包里存在图标

	public String getLabel() {
		return label;
	}
	public void setLabel(String label) {
		this.label = label;
	}
	public String getPkgName() {
		return pkgName;
	}
	public void setPkgName(String pkgName) {
		this.pkgName = pkgName;
	}
	public String getLabelPinyin() {
		return labelPinyin;
	}
	public void setLabelPinyin(String labelPinyin) {
		this.labelPinyin = labelPinyin;
	}
	public Bitmap getIcon2() {
		return icon2;
	}
	public void setIcon2(Bitmap icon2) {
		this.icon2 = icon2;
	}
	public Long getInstallTime() {
		return installTime;
	}
	public void setInstallTime(Long installTime) {
		this.installTime = installTime;
	}
	public Long getUpdateTime() {
		return updateTime;
	}
	public void setUpdateTime(Long updateTime) {
		this.updateTime = updateTime;
	}
	public String getTimeStr() {
		return timeStr;
	}
	public void setTimeStr(String timeStr) {
		this.timeStr = timeStr;
	}
	public String getSizeStr() {
		return sizeStr;
	}
	public void setSizeStr(String sizeStr) {
		this.sizeStr = sizeStr;
	}
	public Long getSize() {
		return size;
	}
	public void setSize(Long size) {
		this.size = size;
	}
	public int getVersionCode() {
		return versionCode;
	}
	public void setVersionCode(int versionCode) {
		this.versionCode = versionCode;
	}
	public int getTargetSdk() {
		return targetSdk;
	}
	public void setTargetSdk(int targetSdk) {
		this.targetSdk = targetSdk;
	}
	public int getMinSdk() {
		return minSdk;
	}
	public void setMinSdk(int minSdk) {
		this.minSdk = minSdk;
	}
	public String getVersionName() {
		return versionName;
	}
	public void setVersionName(String versionName) {
		this.versionName = versionName;
	}
	public String getVersionStr() {
		return versionStr;
	}
	public void setVersionStr(String versionStr) {
		this.versionStr = versionStr;
	}
	public boolean isSystemApp() {
		return systemApp;
	}
	public void setSystemApp(boolean systemApp) {
		this.systemApp = systemApp;
	}
	public String getTwoFolderPath() {
		return twoFolderPath;
	}
	public void setTwoFolderPath(String twoFolderPath) {
		this.twoFolderPath = twoFolderPath;
	}
	public boolean isFrozenApp() {
		return frozenApp;
	}
	public void setFrozenApp(boolean frozenApp) {
		this.frozenApp = frozenApp;
	}
	public String getInstaller() {
		return installer;
	}
	public void setInstaller(String installer) {
		this.installer = installer;
	}
	public String getSourceDir() {
		return sourceDir;
	}
	/** Returns the app's split APK paths, or null if it installed from one APK. */
	public String[] getSplitSourceDirs() {
		return splitSourceDirs;
	}

	public void setSplitSourceDirs(String[] splitSourceDirs) {
		this.splitSourceDirs = splitSourceDirs;
	}

	public void setSourceDir(String sourceDir) {
		this.sourceDir = sourceDir;
	}
	public boolean isIconPkgExist() {
		return iconPkgExist;
	}
	public void setIconPkgExist(boolean iconPkgExist) {
		this.iconPkgExist = iconPkgExist;
	}
}
