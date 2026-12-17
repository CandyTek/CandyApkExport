package com.lrqibazc.apkexport.util;

import android.content.ActivityNotFoundException;
import android.content.ContextWrapper;
import android.content.Intent;
import android.provider.Settings;

import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;

import static org.junit.Assert.*;

public final class PlatformFallbackTest {
	private static final class OptionalMenu {
		boolean enabled;

		public void setOptionalIconsVisible(boolean visible) {
			enabled = visible;
		}
	}

	private static final class RestrictedMenu {
		public void setOptionalIconsVisible(boolean visible) {
			throw new SecurityException();
		}
	}

	@Test public void optionalMenuIconsCanBePresentMissingOrDenied() {
		OptionalMenu menu = new OptionalMenu();
		assertTrue(ThemeUtil.tryEnableIcons(menu));
		assertTrue(menu.enabled);
		assertFalse(ThemeUtil.tryEnableIcons(new Object()));
		assertFalse(ThemeUtil.tryEnableIcons(new RestrictedMenu()));
		ThemeUtil.setIconEnable(null);
	}

	private static final class SettingsContext extends ContextWrapper {
		int attempts;
		int allowed;

		SettingsContext(int allowed) {
			super(InstrumentationRegistry.getInstrumentation().getTargetContext());
			this.allowed = allowed;
		}

		@Override public void startActivity(Intent intent) {
			attempts++;
			if (attempts == 3) assertEquals(Settings.ACTION_WIRELESS_SETTINGS, intent.getAction());
			else assertNotNull(intent.getComponent());
			if (attempts == allowed) return;
			if (attempts == 2) throw new SecurityException();
			throw new ActivityNotFoundException();
		}
	}

	@Test public void unavailableHotspotScreensFallBackToWirelessSettings() {
		for (int allowed = 1; allowed <= 4; allowed++) {
			SettingsContext context = new SettingsContext(allowed);
			assertEquals(allowed <= 3, EnvironmentUtil.openNetworkSettings(context));
			assertEquals(Math.min(3, allowed), context.attempts);
		}
	}
}
