package com.lrqibazc.apkexport.model;

import com.lrqibazc.apkexport.util.EnvironmentUtil;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.lrqibazc.apkexport.R;

import java.io.File;

/** App的信息 bean 类 */
public class DetailedAppInfo {
	private final PackageInfo info;
	/** File,DocumentFile的封装 */
	private FileItem fileItem;
	/** 程序名 */
	private final String appLabel;
	/** 应用大小 */
	private final long size;
	/** 安装来源 */
	private final String installSource;
	/** 启动类 */
	private final String launchingClass;
	/** 广播接收器 */
	private Bundle static_receivers_bundle;
	/** 仅当构造ExportTask时用 */
	public transient boolean exportData=false;
	/** 仅当构造ExportTask时用 */
	public transient boolean exportObb=false;

	/**
	 * 初始化一个全新的AppItem
	 * @param context context实例，用来获取应用图标、名称等参数
	 * @param info PackageInfo实例，对应的本AppItem的信息
	 */
	public DetailedAppInfo(@NonNull Context context, @NonNull PackageInfo info, String appLabel){
		PackageManager packageManager=context.getApplicationContext().getPackageManager();
		this.info=info;
		this.fileItem=new FileItem(new File(info.applicationInfo.sourceDir));
		this.size= com.lrqibazc.apkexport.util.ExportUtil.totalApkSize(
				info.applicationInfo.sourceDir, info.applicationInfo.splitSourceDirs);
		this.appLabel =appLabel;
		String install_source=context.getResources().getString(R.string.word_unknown);
		try{
			final String installer_package_name=packageManager.getInstallerPackageName(info.packageName);
			final String installer_name= EnvironmentUtil.getAppNameByPackageName(context,installer_package_name);
			if(!TextUtils.isEmpty(installer_name)){
				install_source=installer_name;
			}else{
				if(!TextUtils.isEmpty(installer_package_name)){
					install_source=installer_package_name;
				}else{
					install_source=context.getResources().getString(R.string.word_unknown);
				}
			}
		}catch (Exception e){android.util.Log.w("DetailedAppInfo", e.getClass().getSimpleName());}
		this.installSource=install_source;

		String launchingClass=context.getResources().getString(R.string.word_unknown);
		try{
			Intent intent=packageManager.getLaunchIntentForPackage(info.packageName);
			if(intent==null)launchingClass=context.getResources().getString(R.string.word_none);
			else{
				launchingClass=intent.getComponent().getClassName();
			}
		}catch (Exception e){
			android.util.Log.w("DetailedAppInfo", e.getClass().getSimpleName());
		}
		this.launchingClass=launchingClass;
		this.static_receivers_bundle= EnvironmentUtil.getStaticRegisteredReceiversOfBundleTypeForPackageName(context,info.packageName);
	}

	/**
	 * 构造一个本Item的副本，用于ExportTask导出应用。
	 * @param wrapper 用于创造副本的目标
	 * @param flag_data 指定是否导出data
	 * @param flag_obb 指定是否导出obb
	 */
	public DetailedAppInfo(DetailedAppInfo wrapper, boolean flag_data, boolean flag_obb){
		this.appLabel =wrapper.appLabel;
		this.size=wrapper.size;
		this.info=wrapper.info;
		this.installSource=wrapper.installSource;
		this.launchingClass=wrapper.launchingClass;
		this.exportData=flag_data;
		this.exportObb=flag_obb;
	}


	public String getAppLabel() {
		return appLabel +"("+getVersionName()+")";
	}

	public String getDescription() {
		return info.packageName;
	}

	public boolean isRedMarked() {
		return (info.applicationInfo.flags& ApplicationInfo.FLAG_SYSTEM)>0;
	}

	/**
	 * 获取应用名称
	 */
	public String getAppName(){
		return appLabel;
	}

	/**
	 * 获取包名
	 */
	public String getPackageName(){
		return info.packageName;
	}

	/**
	 * 获取应用源路径
	 */
	public String getSourcePath(){
		return String.valueOf(info.applicationInfo.sourceDir);
	}

	/**
	 * 获取应用大小（源文件），单位字节
	 */

	public long getSize(){
		return size;
	}

	/**
	 * 获取应用版本名称
	 */
	public String getVersionName(){
		return info.versionName;
	}

	/**
	 * 获取应用版本号
	 */
	public int getVersionCode(){
		return info.versionCode;
	}

	/**
	 * 获取本应用Item对应的PackageInfo实例
	 */
	public PackageInfo getPackageInfo(){
		return info;
	}

	public String getInstallSource() {
		return installSource;
	}

	public String getLaunchingClass() {
		return launchingClass;
	}

	public FileItem getFileItem() {
		return fileItem;
	}

	public @NonNull
	Bundle getStaticReceiversBundle(){
		return static_receivers_bundle;
	}
}
