package com.lrqibazc.apkexport.util;

import com.lrqibazc.apkexport.common.Constants;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.provider.Settings;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.net.DhcpInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.format.Formatter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lrqibazc.apkexport.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class EnvironmentUtil {
	public static Bitmap drawableToBitmap(Drawable drawable) {
		Bitmap bitmap = Bitmap.createBitmap(drawable.getIntrinsicWidth(),
				drawable.getIntrinsicHeight(),
				drawable.getOpacity()!=PixelFormat.OPAQUE?Bitmap.Config.ARGB_8888:Bitmap.Config.RGB_565);
		Canvas canvas = new Canvas(bitmap);
		drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
		drawable.draw(canvas);
		return bitmap;
	}

	public static @NonNull String getAppNameByPackageName(@NonNull Context context,@NonNull String package_name){
		try{
			final PackageManager packageManager=context.getPackageManager();
			return String.valueOf(packageManager.getApplicationLabel(packageManager.getApplicationInfo(package_name,0)));
		}catch (PackageManager.NameNotFoundException ne){
			//Do nothing
		}catch (Exception e){
			android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());
		}
		return "";
	}

	/**
	 * 返回当前时间值
	 * @param field 参考{@link Calendar#YEAR} {@link Calendar#MONTH} {@link Calendar#MINUTE}
	 * {@link Calendar#HOUR_OF_DAY} {@link Calendar#MINUTE} {@link Calendar#SECOND}
	 */
	public static String getTimeValue(Calendar calendar, int field) {
		int value=calendar.get(field);
		if(field==Calendar.MONTH)value++;
		return getFormatNumberWithZero(value);
	}

	private static @NonNull String getFormatNumberWithZero(int value){
		if(value>=0&&value<=9){
			return "0"+value;
		}
		return String.valueOf(value);
	}

	public static String getEmptyVariableString(@NonNull String value){
		value=value.replace(Constants.FONT_APP_NAME, "");
		value=value.replace(Constants.FONT_APP_PACKAGE_NAME,"");
		value=value.replace(Constants.FONT_APP_VERSIONNAME,"");
		value=value.replace(Constants.FONT_APP_VERSIONCODE,"");
		value=value.replace(Constants.FONT_YEAR,"");
		value=value.replace(Constants.FONT_MONTH,"");
		value=value.replace(Constants.FONT_DAY_OF_MONTH,"");
		value=value.replace(Constants.FONT_HOUR_OF_DAY,"");
		value=value.replace(Constants.FONT_MINUTE,"");
		value=value.replace(Constants.FONT_SECOND,"");
		value=value.replace(Constants.FONT_AUTO_SEQUENCE_NUMBER,"");
		return value;
	}

	private static @NonNull String getHexString(byte[] paramArrayOfByte){
		if (paramArrayOfByte == null) {
			return "";
		}
		StringBuilder localStringBuilder = new StringBuilder(2 * paramArrayOfByte.length);
		for (int i = 0; ; i++) {
			if (i >= paramArrayOfByte.length) {
				return localStringBuilder.toString();
			}
			String str = Integer.toString(0xFF & paramArrayOfByte[i], 16);
			if (str.length() == 1) {
				str = "0" + str;
			}
			localStringBuilder.append(str);
		}
	}

	/**
	 * 当SharedPreference中设置了加载启动项的值，则会查询启动Receiver，否则会直接返回一个空Bundle（查询为耗时操作，此方法会阻塞）
	 */
	public static @NonNull Bundle getStaticRegisteredReceiversOfBundleTypeForPackageName(@NonNull Context context,@NonNull String package_name){
		Bundle bundle=new Bundle();
		if(!SettingUtil.loadStaticReceivers()){
			return bundle;
		}
		PackageManager packageManager=context.getPackageManager();
		String[] static_filters=context.getResources().getStringArray(R.array.static_receiver_filters);

		for(String s:static_filters){
			List<ResolveInfo>list=packageManager.queryBroadcastReceivers(new Intent(s),0);
			if(list==null)continue;
			for(ResolveInfo info:list){
				String pn=info.activityInfo.packageName;
				if(pn==null)continue;
				ArrayList<String> filters_class=bundle.getStringArrayList(info.activityInfo.name);
				if(filters_class==null){
					filters_class=new ArrayList<>();
					filters_class.add(s);
					if(pn.equals(package_name))bundle.putStringArrayList(info.activityInfo.name,filters_class);
				}
				else{
					if(!filters_class.contains(s)) filters_class.add(s);
				}
			}
		}
		return bundle;
	}

	/**
	 * 判断一个字符串是否为标准Linux/Windows的标准合法文件名（不包含非法字符）
	 * @param name 文件名称（仅文件名，不包含路径）
	 * @return true-合法文件名  false-包含非法字符
	 */
	public static boolean isALegalFileName(@NonNull String name){
		try{
			if(name.contains("?")||name.contains("\\")||name.contains("/")||name.contains(":")||name.contains("*")||name.contains("\"")
					||name.contains("<")||name.contains(">")||name.contains("|")) return false;
		}catch (Exception e){android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());}
		return true;
	}

	/**
	 * 将字符串中包含的非法文件系统符号去掉
	 * @param content 要处理的内容
	 * @return 去掉了文件系统非法符号的内容
	 */
	public static @NonNull String removeIllegalFileNameCharacters(@NonNull String content){
		content=content.replace("?","");
		content=content.replace("\\","");
		content=content.replace("/","");
		content=content.replace(":","");
		content=content.replace("*","");
		content=content.replace("\"","");
		content=content.replace("<","");
		content=content.replace(">","");
		content=content.replace("|","");
		return content;
	}

	/**
	 * 截取文件扩展名，例如Test.apk 则返回 apk
	 */
	public static @NonNull String getFileExtensionName(@NonNull String fileName){
		try{
			return fileName.substring(fileName.lastIndexOf(".")+1);
		}catch (Exception e){android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());}
		return "";
	}

	/**
	 * 返回文件主体的文件名，例如 Test.File.java 则返回Test.File
	 */
	public static @NonNull String getFileMainName(@NonNull String fileName){
		try{
			final int lastIndex=fileName.lastIndexOf(".");
			if(lastIndex==-1)return fileName;
			return fileName.substring(0,lastIndex);
		}catch (Exception e){android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());}
		return "";
	}

	/** Manual hotspot mode does not require private Wi-Fi APIs or a specific Settings app. */
	public static void goToApPageActivity(@NonNull Context context) {
		if (!openNetworkSettings(context)) ShowToast.toast(context, context.getString(R.string.network_settings_missing));
	}

	static boolean openNetworkSettings(Context context) {
		return launchSettings(context, new Intent(Intent.ACTION_VIEW)
				.setClassName("com.android.settings", "com.android.settings.TetherSettings"))
				|| launchSettings(context, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_DEFAULT)
						.setClassName("com.android.settings", "com.android.settings.Settings$TetherSettingsActivity"))
				|| launchSettings(context, new Intent(Settings.ACTION_WIRELESS_SETTINGS));
	}

	private static boolean launchSettings(Context context, Intent intent) {
		try {
			context.startActivity(intent);
			return true;
		} catch (ActivityNotFoundException | SecurityException unavailable) {
			return false;
		}
	}

	public static String getRouterIpAddress(@NonNull Context context){
		try{
			WifiManager wifiManager=(WifiManager)context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
			DhcpInfo dhcpInfo=wifiManager.getDhcpInfo();
			return Formatter.formatIpAddress(dhcpInfo.gateway);
		}catch (Exception e){
			android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());
		}
		return "192.168.1.1";
	}

	/**
	 * 获取本机连接WiFi网络的IP地址
	 */
	public static String getSelfIp(@NonNull Context context){
		try{
			WifiManager wifiManager=(WifiManager)context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
			return Formatter.formatIpAddress(wifiManager.getDhcpInfo().ipAddress);
		}catch (Exception e){android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());}
		return "0.0.0.0";
	}

	/**
	 * 获取本应用名称
	 */
	public static @NonNull String getAppName(@NonNull Context context){
		return getAppNameByPackageName(context,context.getPackageName());
	}

	/**
	 * 通过contentUri获取文件名
	 */
	public static @Nullable
	String getFileNameFromContentUri(@NonNull Context context, @NonNull Uri contentUri){
		return queryResultByContentResolver(context,contentUri,MediaStore.Files.FileColumns.DISPLAY_NAME);
	}

	/**
	 * 通过contentUri获取文件路径
	 */
	public static @Nullable String getFilePathFromContentUri(@NonNull Context context,@NonNull Uri contentUri){
		return queryResultByContentResolver(context,contentUri,MediaStore.Files.FileColumns.DATA);
	}

	/**
	 * 通过contentUri获取文件大小，返回字符串型长度，单位字节
	 */
	public static @Nullable String getFileLengthFromContentUri(@NonNull Context context,@NonNull Uri contentUri){
		return queryResultByContentResolver(context,contentUri,MediaStore.Files.FileColumns.SIZE);
	}

	private static @Nullable String queryResultByContentResolver(@NonNull Context context,
			@NonNull Uri contentUri, @NonNull String column) {
		try (Cursor cursor = context.getContentResolver().query(contentUri, new String[]{column}, null, null, null)) {
			if (cursor == null || !cursor.moveToFirst()) {
				return null;
			}
			int index = cursor.getColumnIndex(column);
			return index < 0 ? null : cursor.getString(index);
		} catch (RuntimeException e) {
			android.util.Log.w("EnvironmentUtil", "Provider metadata unavailable");
			return null;
		}
	}

	///**
	// * 传入的file须为主存储下的文件，且对file有完整的读写权限
	// */

	/**
	 * 请求更新媒体数据库
	 */
	public static void requestUpdatingMediaDatabase(@NonNull Context context){
		try{
			Bundle bundle=new Bundle();
			bundle.putString("volume","external");
			Intent intent=new Intent();
			intent.putExtras(bundle);
			intent.setComponent(new ComponentName("com.android.providers.media",
					"com.android.providers.media.MediaScannerService"));
			context.startService(intent);
		}catch (Exception e){
			android.util.Log.w("EnvironmentUtil", e.getClass().getSimpleName());
		}
	}
}
