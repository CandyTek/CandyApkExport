package com.lrqibazc.apkexport.ui.share;

import org.junit.Test;
import static org.junit.Assert.*;

public class MarketTest {
	@Test public void extractsTheWholeVersionFromEachStore() {
		assertEquals("1.2", Market.COOLAPK.version("<span class=\"list_app_info\">1.2</span></p>"));
		assertEquals("9.0 beta", Market.QQ.version("版本号</p><p title=\"9.0 beta\">"));
		assertEquals("3", Market.WANDOUJIA.version(" data-app-vname=\"3\" test"));
	}

	@Test public void missingOrTruncatedFieldsCannotReuseOldResults() {
		for (Market store : Market.values()) {
			assertNull(store.version(null));
			assertNull(store.version(""));
			assertNull(store.version("<html>other content</html>"));
		}
		assertNull(Market.WANDOUJIA.version("data-app-vname=\"12"));
		assertNull(Market.QQ.version("版本号</p><p title=\"  \""));
		assertNull(Market.QQ.version("版本号</p><p title=\"broken><p title=\"later\""));
		assertNull(Market.COOLAPK.version("class=\"list_app_info\">not closed"));
	}
}
