package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.test.platform.app.InstrumentationRegistry;

import com.lrqibazc.apkexport.R;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;

public class ListTimeFormatterTest {
	private static Resources language(Locale locale) {
		Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
		Configuration config = new Configuration(app.getResources().getConfiguration());
		config.setLocale(locale);
		return app.createConfigurationContext(config).getResources();
	}

	@Test public void appAndFileTimestampsKeepTheirDifferentCutoffs() {
		Resources en = language(Locale.ENGLISH);
		Resources zh = language(Locale.SIMPLIFIED_CHINESE);
		ListTimeFormatter apps = ListTimeFormatter.forApps(en, true);
		ListTimeFormatter files = ListTimeFormatter.forFiles(zh, true);
		assertEquals("Just now", apps.format(120_000, 0));
		assertEquals("2 min ago", apps.format(120_001, 0));
		assertEquals("1 hr ago", apps.format(3_660_000, 0));
		assertEquals("1小时1分钟前", files.format(3_660_000, 0));
		assertEquals("Yesterday", apps.format(86_400_001, 0));
		assertEquals("前天", ListTimeFormatter.forApps(zh, true).format(172_800_001, 0));
		assertEquals("30 days ago", apps.format(2_592_000_000L, 0));
		assertEquals(ListTimeFormatter.forApps(en, false).format(0, 0), apps.format(2_592_000_001L, 0));
		assertEquals(ListTimeFormatter.forFiles(zh, false).format(0, 0), files.format(86_400_001, 0));
		assertEquals("App menu", en.getStringArray(R.array.fastClick)[0]);
		assertEquals("Copied test", en.getString(R.string.clipboard_value, "test"));
		assertEquals("已复制：test", zh.getString(R.string.clipboard_value, "test"));
	}
}
