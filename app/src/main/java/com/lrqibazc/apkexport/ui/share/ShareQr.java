package com.lrqibazc.apkexport.ui.share;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.ReaderException;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.Decoder;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.detector.Detector;

import java.util.EnumMap;

/** Some URL patterns look like extra finder marks to a camera scanner. Keep the exact URL. */
final class ShareQr {
	private ShareQr() {}

	static BitMatrix encode(String url, int size) throws WriterException {
		QRCodeWriter writer = new QRCodeWriter();
		EnumMap<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
		hints.put(EncodeHintType.MARGIN, 4);
		// Changing error correction changes the symbol layout without consuming another code.
		for (ErrorCorrectionLevel level : new ErrorCorrectionLevel[] {
				ErrorCorrectionLevel.M, ErrorCorrectionLevel.Q, ErrorCorrectionLevel.H }) {
			hints.put(EncodeHintType.ERROR_CORRECTION, level);
			BitMatrix image = writer.encode(url, BarcodeFormat.QR_CODE, size, size, hints);
			try {
				BitMatrix sampled = new Detector(image).detect().getBits();
				if (url.equals(new Decoder().decode(sampled).getText())) return image;
			} catch (ReaderException missed) {
				// Retry with a different layout, preserving the quiet zone and the link.
			}
		}
		hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
		hints.put(EncodeHintType.QR_VERSION, 5);
		return writer.encode(url, BarcodeFormat.QR_CODE, size, size, hints);
	}
}
