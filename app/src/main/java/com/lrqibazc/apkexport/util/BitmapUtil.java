package com.lrqibazc.apkexport.util;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import androidx.annotation.Nullable;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Bitmap and drawable conversion. */
public final class BitmapUtil {
	private BitmapUtil() {
	}

	/** Reserve the file before opening it. Existing icons must survive even when every suffix is taken. */
	public static boolean saveIcon(Drawable drawable, String folder, String name) {
		if (drawable == null) return false;
		File file = null;
		boolean complete = false;
		try {
			Bitmap bitmap = iconBitmap(drawable);
			if (bitmap == null || bitmap.isRecycled()) return false;
			file = FileUtil.makeFilePath(folder, FileNames.toSafeFileName(name), ".png");
			try (FileOutputStream out = new FileOutputStream(file)) {
				if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return false;
			}
			complete = true;
			return true;
		} catch (IOException | RuntimeException e) {
			return false;
		} finally {
			if (!complete && file != null) file.delete();
		}
	}

	private static Bitmap iconBitmap(Drawable drawable) {
		if (drawable instanceof BitmapDrawable) return ((BitmapDrawable) drawable).getBitmap();
		int width = drawable.getIntrinsicWidth();
		int height = drawable.getIntrinsicHeight();
		if (width <= 0 || height <= 0) width = height = 192;
		Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
		Rect bounds = drawable.copyBounds();
		try {
			drawable.setBounds(0, 0, width, height);
			drawable.draw(new Canvas(bitmap));
			return bitmap;
		} finally {
			drawable.setBounds(bounds);
		}
	}

	//██ 图片转为二进制数据 ██
	public static byte[] bitmapToBytes(Bitmap bitmap,int mCacheIconCLevel) {
		int size = bitmap.getWidth() * bitmap.getHeight() * 4;
		ByteArrayOutputStream baos = new ByteArrayOutputStream(size);//创建一个字节数组输出流,流的大小为size
		//设置位图的压缩格式，质量为100%，并放入字节数组输出流中
		bitmap.compress(Bitmap.CompressFormat.WEBP,mCacheIconCLevel,baos);
		return baos.toByteArray();//将字节数组输出流转化为字节数组byte[]
	}

	public static Bitmap drawableToBitmapCache(Drawable drawable, int size, boolean transparent) {
		Bitmap bitmap = Bitmap.createBitmap(size, size,
				transparent ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
		Canvas canvas = new Canvas(bitmap);
		if (!transparent) canvas.drawColor(Color.WHITE);
		Rect bounds = drawable.copyBounds();
		try {
			drawable.setBounds(0, 0, size, size);
			drawable.draw(canvas);
		} catch (RuntimeException invalid) {
			// Some pre-O system icons have already been recycled. Retain the empty row placeholder.
			if (android.os.Build.VERSION.SDK_INT >= 26) throw invalid;
			bitmap.eraseColor(transparent ? Color.TRANSPARENT : Color.WHITE);
		} finally {
			drawable.setBounds(bounds);
		}
		return bitmap;
	}

	public static Bitmap drawableToBitmap(Drawable drawable, int size) {
		return drawableToBitmapCache(drawable, size, true);
	}

	public static Bitmap resizeBitmap(Bitmap originalBitmap,int targetWidth,int targetHeight) {
		int width = originalBitmap.getWidth();
		int height = originalBitmap.getHeight();

		// 计算缩放比例
		float scaleWidth = ((float) targetWidth) / width;
		float scaleHeight = ((float) targetHeight) / height;

		// 创建一个矩阵对象，并设置缩放比例
		Matrix matrix = new Matrix();
		matrix.postScale(scaleWidth,scaleHeight);

		// 使用矩阵进行缩放

		return Bitmap.createBitmap(originalBitmap,0,0,width,height,matrix,true);
	}

	@Nullable
	public static Bitmap resizeBitmap(Bitmap originalBitmap,int targetWidth) {
		int width = originalBitmap.getWidth();
		int height = originalBitmap.getHeight();

		// 计算缩放比例
		float scaleWidth = ((float) targetWidth) / width;
		if(scaleWidth>=1){
			return null;
		}

		// 创建一个矩阵对象，并设置缩放比例
		Matrix matrix = new Matrix();
		matrix.postScale(scaleWidth,scaleWidth);

		// 使用矩阵进行缩放

		return Bitmap.createBitmap(originalBitmap,0,0,width,height,matrix,true);
	}
}
