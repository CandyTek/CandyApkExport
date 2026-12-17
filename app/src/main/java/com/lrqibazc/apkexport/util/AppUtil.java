package com.lrqibazc.apkexport.util;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;
import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.provider.FileProvider;
import com.lrqibazc.apkexport.server.FileServerService;
import com.lrqibazc.apkexport.ui.main.MainActivity;
import com.lrqibazc.apkexport.ui.viewer.SourceViewerActivity;
import com.lrqibazc.apkexport.ui.viewer.ZipViewerActivity;
import java.io.File;
import java.util.List;

/** Opens other apps and system screens, and reads information about installed apps. */
public final class AppUtil {
	private AppUtil() {
	}

	//调用第三方浏览器打开
	public static void openBrowser(Context context,String url) {
		final Intent intent = new Intent();
		intent.setAction(Intent.ACTION_VIEW);
		intent.setData(Uri.parse(url));
		// 注意此处的判断intent.resolveActivity()可以返回显示该Intent的Activity对应的组件名
		// 官方解释 : Name of the component implementing an activity that can display the intent
		if (intent.resolveActivity(context.getPackageManager()) != null) {
			final ComponentName componentName = intent.resolveActivity(
					context.getPackageManager()); // 打印Log   ComponentName到底是什么 L.d("componentName = " + componentName.getClassName());
			context.startActivity(Intent.createChooser(intent,context.getString(R.string.choose_browser)));
		} else {
			Toast.makeText(context.getApplicationContext(),context.getString(R.string.browser_missing),Toast.LENGTH_SHORT).show();
		}
	}

	//
	//	case '"':
	//	case '*':
	//	case '/':
	//	case ':':
	//	case '<':
	//	case '>':
	//	case '?':
	//	case '\\':
	//	case 0x7F:
	//	default:

	// 获取安装包的图标
	public static Drawable getApkIcon(Context context,String apkPath) {
		PackageManager pm = context.getPackageManager();
		PackageInfo info = pm.getPackageArchiveInfo(apkPath,
				PackageManager.GET_ACTIVITIES);
		if (info != null) {
			ApplicationInfo appInfo = info.applicationInfo;
			appInfo.sourceDir = apkPath;
			appInfo.publicSourceDir = apkPath;
			try {
				return appInfo.loadIcon(pm);
			}
			catch (OutOfMemoryError e) {
				Log.e("ApkIconLoader", e.getClass().getSimpleName());
			}
		}
		return null;
	}

	//复制到剪贴板
	public static void copyCip(Context c,String content) {
		//获取剪贴板管理器
		ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
		// 创建普通字符型ClipData
		ClipData mClipData = ClipData.newPlainText("text",content);
		// 将ClipData内容放到系统剪贴板里。
		cm.setPrimaryClip(mClipData);
	}

	public static void openUri(Context c,String str) {
		Uri uri = Uri.parse(str);
		Intent intent = new Intent(Intent.ACTION_VIEW,uri);
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		c.startActivity(intent);
	}

	//██ 获取全部App市场列表 ██
	public static List<ResolveInfo> getAllAppMarketList(Context c) {
		PackageManager pm = c.getPackageManager();
		String str = "market://details?id=" + c.getPackageName();
		Intent localIntent = new Intent(Intent.ACTION_VIEW);
		localIntent.setData(Uri.parse(str));
		return pm.queryIntentActivities(localIntent, android.os.Build.VERSION.SDK_INT >= 23 ? PackageManager.MATCH_ALL : 0);
	}

	//██ 获取全部APK分享列表 ██
	public static List<ResolveInfo> getAllAppShareList(Context c, String type, int SendOrView) {
		PackageManager pm = c.getPackageManager();
		Intent intent = new Intent();
		Uri sample = shareUri(c, new File(ExportUtil.shareCache(c), "sample.apk"));
		if (SendOrView == 0) {
			intent.setAction(Intent.ACTION_SEND);
			intent.setType(type);
		} else {
			intent.setAction(Intent.ACTION_VIEW);
			intent.setDataAndType(sample,type);
		}
		intent.putExtra(Intent.EXTRA_STREAM, sample);
		intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		return pm.queryIntentActivities(intent, android.os.Build.VERSION.SDK_INT >= 23 ? PackageManager.MATCH_ALL : 0);
	}

	//██ 重启APP的最好方法 ██
	public static void restartMyAppBest(Activity a) {
		a.startActivity(new Intent(a,MainActivity.class));
		a.overridePendingTransition(R.anim.alpha_in,R.anim.alpha_out);
		a.finish();
	}

	public static Uri shareUri(Context context, File file) {
		return FileProvider.getUriForFile(context, BuildConfig.APPLICATION_ID + ".provider", file);
	}

	public static Intent getFileShareIntent(Context context, String title, File file, String shareType,
			String setPkg, int sendOrView) {
		Intent intent = new Intent();
		Uri fileUri = shareUri(context, file);

		if (sendOrView == 0) {
			intent.setAction(Intent.ACTION_SEND);
			intent.setType(shareType);
		} else {
			intent.setAction(Intent.ACTION_VIEW);
			intent.setDataAndType(fileUri,shareType);
		}

		intent.putExtra(Intent.EXTRA_STREAM,fileUri);
		intent.putExtra(Intent.EXTRA_SUBJECT,title);
		intent.putExtra(Intent.EXTRA_TEXT,title);
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		intent.setClipData(ClipData.newRawUri(title, fileUri));
		intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

		if (!TextUtils.isEmpty(setPkg)) {
			intent.setPackage(setPkg);
		}
		return Intent.createChooser(intent,title);
	}

	//██ 应用市场 Intent ██
	public static Intent getAppMarketIntent(String pkg,String setPkg) {
		Intent localIntent = new Intent(Intent.ACTION_VIEW);
		localIntent.setData(Uri.parse("market://details?id=" + pkg));
		if (!TextUtils.isEmpty(setPkg)) {
			localIntent.setPackage(setPkg);
		}
		localIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		return localIntent;
	}

	//██ 简单的打开一个APP ██
	public static void openAppNormal(Context c,String pkg) {
		Intent intent = c.getPackageManager().getLaunchIntentForPackage(pkg);
		if (intent == null) {
			ShowToast.toast(c,c.getString(R.string.no_launch_intent));
		} else {
			intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			try {
				c.startActivity(intent);
			}
			catch (Exception ignored) {
				ShowToast.toast(c,c.getString(R.string.app_start_failed));
			}
		}
	}

	//██ 强制退出程序 ██
	public static void exitApp(Context context) {
		context.stopService(new Intent(context,FileServerService.class));

		System.exit(0);
		android.os.Process.killProcess(android.os.Process.myPid());
	}

	/** Request the declared resource directly, including resources from installed splits. */
	public static Drawable getApplicationIcon(Context context, String packageName) {
		PackageManager pm = context.getPackageManager();
		try {
			ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
			if (info.icon != 0) return pm.getResourcesForApplication(info).getDrawable(info.icon, null);
		} catch (PackageManager.NameNotFoundException | Resources.NotFoundException | SecurityException unavailable) {
			// A package or its icon resource can disappear after enumeration.
		}
		return pm.getDefaultActivityIcon();
	}

	//██ 转到_某应用设置 ██
	public static void gotoAppSetting(Context c,String pkg) {
		Intent intent = new Intent();
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		intent.setAction("android.settings.APPLICATION_DETAILS_SETTINGS");
		intent.setData(Uri.fromParts("package",pkg,null));
		c.startActivity(intent);
	}

	//██ 转到_查看AM文件 ██
	public static boolean openXmlSourceViewer(Context c,String pkg,String file,int theme,int xmlViewerParserMode,String mBackupFolder) {
		PackageInfo app;
		try {
			app = c.getPackageManager().getPackageInfo(pkg,0);
		}
		catch (Exception ignored) {
			return true;
		}
		Intent intent = new Intent(c,SourceViewerActivity.class);
		intent.putExtra("app",app);
		intent.putExtra("xml",file);
		intent.putExtra("mainTheme",theme);
		intent.putExtra("xmlParser",xmlViewerParserMode);
		intent.putExtra("mailFolderDir",mBackupFolder);
		c.startActivity(intent);
		return false;
	}

	//██ 转到_提取资源 ██
	public static boolean openXmlSelActivity(Context c,String pkg,String appLabel,int theme) {
		PackageInfo app;
		try {
			app = c.getPackageManager().getPackageInfo(pkg,0);
		}
		catch (Exception e) {
			return true;
		}
		Intent intent = new Intent(c,ZipViewerActivity.class);
		intent.putExtra("app",app);
		intent.putExtra("appname",appLabel);
		intent.putExtra("mainTheme",theme);
		c.startActivity(intent);
		return false;
	}

	//██ 卸载应用 ██
	public static boolean gotoUninstallApp(Context c,String pkg) {
		Intent intent = new Intent();
		intent.setAction(Intent.ACTION_VIEW);
		intent.setAction(Intent.ACTION_DELETE);
		intent.addCategory(Intent.CATEGORY_DEFAULT);
		intent.setData(Uri.parse("package:".concat(pkg)));
		try {
			c.startActivity(intent);
		}
		catch (Exception ignore) {
			return true;
		}
		return false;
	}
}
