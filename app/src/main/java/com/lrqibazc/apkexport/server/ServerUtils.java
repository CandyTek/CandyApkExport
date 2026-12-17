package com.lrqibazc.apkexport.server;

import android.app.*;
import android.content.*;

import java.net.*;
import java.util.*;

public class ServerUtils {
	private static final java.security.SecureRandom RANDOM = new java.security.SecureRandom();
	private static final String TOKEN_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

	private static final String[][] MIME_StrTable = {
			{".xml", "text/plain"},
			{".html", "text/html"},
			{".htm", "text/html"},
			{".css", "text/css"},
			{".jpg", "image/jpeg"},
			{".jpeg", "image/jpeg"},
			{".bmp", "image/bmp"},
			{".gif", "image/gif"},
			{".png", "image/png"},
			{".js", "application/x-javascript"},
	};
	private static HashMap<String, String> mimeMapKeyIsExpands = null;

	public static String getLocalIpAddress() {
		try {
			Enumeration<NetworkInterface> en = NetworkInterface
					.getNetworkInterfaces();
			while (en.hasMoreElements()) {
				NetworkInterface ni = en.nextElement();
				Enumeration<InetAddress> enIp = ni.getInetAddresses();
				while (enIp.hasMoreElements()) {
					InetAddress inet = enIp.nextElement();
					if (!inet.isLoopbackAddress()
							&& (inet instanceof Inet4Address)) {
						return inet.getHostAddress().toString();
					}
				}
			}
		} catch (SocketException e) {
			return "0";
		}

		return "0";
	}

	public static String getExtensionByCutStr(String fileName) {
		int lastIndexOfDot = fileName.lastIndexOf(".");
		if (lastIndexOfDot < 0) {
			return "";//没有拓展名
		}
		return fileName.substring(lastIndexOfDot + 1);
	}

	//创建以拓展名为key值的HashMap
	public static HashMap<String, String> CreateMIMEMapKeyIsExpands() {
		HashMap<String, String> mimeHashMap = new HashMap<String, String>();

		for (int i = 0; i < MIME_StrTable.length; i++) {
			if (MIME_StrTable[i][0].length() > 0 && (!mimeHashMap.containsKey(MIME_StrTable[i][0]))) {
				mimeHashMap.put(MIME_StrTable[i][0], MIME_StrTable[i][1]);
			}
		}
		return mimeHashMap;
	}

	//获取MIME列表的HashMap,设置拓展名为文件拓展名（含有"."）
	public static HashMap<String, String> getMIMEMapKeyIsExpands() {
		//为了防止重复创建消耗时间和消耗资源，将mimeMapKeyIsExpands设置全局变量并赋初值null
		if (mimeMapKeyIsExpands == null) {
			mimeMapKeyIsExpands = CreateMIMEMapKeyIsExpands();
		}
		return mimeMapKeyIsExpands;
	}

	public static String getContentTypeByExpansion(String expansionName) {
		String expansion = expansionName;
		if (!expansion.startsWith(".")) {
			expansion = "." + expansion;
		}
		HashMap<String, String> expandMap = getMIMEMapKeyIsExpands();
		String contentType = expandMap.get(expansion);
		return contentType == null ? "*/*" : contentType; //当找不到的时候就会返回空
	}

	public static boolean isMainServiceRunning(Context context) {
		ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
		for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
			if (FileServerService.class.getName().equals(service.service.getClassName())) {
				return true;
			}
		}
		return false;
	}

	//产生随机字符串
	public static String getRandomString(int length) {
		StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append(TOKEN_CHARS.charAt(RANDOM.nextInt(TOKEN_CHARS.length())));
		}
		return sb.toString();
	}
}
