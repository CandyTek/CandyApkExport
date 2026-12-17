package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import com.lrqibazc.apkexport.R;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public final class IconExportTest {
	private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
	@Rule public TemporaryFolder temp = new TemporaryFolder(app.getCacheDir());
	@Test public void launcherVariantsLoadOnEverySupportedApi() {
		for (int id : new int[]{R.drawable.ic_launcher, R.drawable.ic_launcher_round}) {
			Drawable icon = app.getDrawable(id);
			assertNotNull(icon);
			if (android.os.Build.VERSION.SDK_INT >= 33) {
				assertNotNull(((android.graphics.drawable.AdaptiveIconDrawable) icon).getMonochrome());
			}
		}
	}

	private void checkNames(int count) throws Exception {
		File dir = temp.getRoot();
		File last = null;
		for (int n = 0; n < count; n++) {
			last = temp.newFile("fixture" + (n == 0 ? "" : "(" + n + ")") + ".png");
		}
		Bitmap previous = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888);
		previous.eraseColor(0xff335577);
		try (FileOutputStream out = new FileOutputStream(last)) {
			assertTrue(previous.compress(Bitmap.CompressFormat.PNG, 100, out));
		}
		String original = FileUtil.fileHashes(last)[2];
		Bitmap incoming = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
		incoming.eraseColor(0xff773355);
		boolean success = BitmapUtil.saveIcon(new BitmapDrawable(app.getResources(), incoming),
				dir.getAbsolutePath(), "fixture");
		assertEquals("existing PNG modified. count=" + count + ", success=" + success + ", files=" + dir.list().length,
				original, FileUtil.fileHashes(last)[2]);
		if (count == 1) {
			assertTrue(success);
			assertTrue(new File(dir, "fixture(1).png").isFile());
		} else {
			assertFalse(success);
			assertEquals(count, dir.list().length);
		}
	}

	@Test public void rendersNonBitmapAndPreservesBounds() {
		ColorDrawable icon = new ColorDrawable(0xff335577);
		icon.setBounds(1, 2, 3, 4);
		File dir = temp.getRoot();
		assertTrue(BitmapUtil.saveIcon(icon, dir.getPath(), "../fixture"));
		assertEquals(new Rect(1, 2, 3, 4), icon.getBounds());
		Bitmap result = BitmapFactory.decodeFile(new File(dir, "fixture.png").getPath());
		assertEquals(0xff335577, result.getPixel(0, 0));
	}

	@Test public void oneNameTaken() throws Exception { checkNames(1); }
	@Test public void allNamesTaken() throws Exception { checkNames(2000); }
}
