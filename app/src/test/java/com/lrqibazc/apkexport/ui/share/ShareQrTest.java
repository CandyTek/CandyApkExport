package com.lrqibazc.apkexport.ui.share;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ShareQrTest {
	@Test public void normalScannerFindsPlainAndOneTimeLinksAtSmallAndLargeSizes() throws Exception {
		// These loopback ports reproduce false finder patterns with different correction levels.
		for (String url : new String[]{
				"http://127.0.0.1:43459/", "http://127.0.0.1:53110/", "http://127.0.0.1:52098/",
				"http://10.0.0.7:8080/?code=00000001", "http://192.168.200.200:65535/?code=99999999"}) {
			for (int size : new int[]{144, 320, 585, 638}) {
				BitMatrix image = ShareQr.encode(url, size);
				int[] pixels = new int[size * size];
				for (int y = 0; y < size; y++) {
					for (int x = 0; x < size; x++) pixels[y * size + x] = image.get(x, y) ? 0xff18151e : 0xffffffff;
				}
				BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(size, size, pixels)));
				assertEquals(url, new QRCodeReader().decode(bitmap).getText());
			}
		}
	}
}
