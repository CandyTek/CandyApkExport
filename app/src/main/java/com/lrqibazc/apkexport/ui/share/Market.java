package com.lrqibazc.apkexport.ui.share;

import com.lrqibazc.apkexport.R;

/** Markers are specific to the store. Never take a version from a later HTML tag. */
public enum Market {
	COOLAPK(R.string.market_coolapk, "https://coolapk.com/apk/", "class=\"list_app_info\">", "</span></p>"),
	QQ(R.string.market_qq, "https://sj.qq.com/appdetail/", "版本号</p><p title=\"", "\""),
	WANDOUJIA(R.string.market_wandoujia, "https://www.wandoujia.com/apps/", "data-app-vname=\"", "\"");

	final int label;
	final String url;
	private final String start;
	private final String end;

	Market(int label, String url, String start, String end) {
		this.label = label;
		this.url = url;
		this.start = start;
		this.end = end;
	}

	public String version(String page) {
		if (page == null) return null;
		int marker = page.indexOf(start);
		if (marker < 0) return null;
		int from = marker + start.length();
		int to = page.indexOf(end, from);
		if (to <= from || to - from > 128) return null;
		String version = page.substring(from, to).trim();
		return version.isEmpty() || version.contains("<") || version.contains(">") ? null : version;
	}
}
