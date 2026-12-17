package com.lrqibazc.apkexport.ui.main;

import com.lrqibazc.apkexport.util.BitmapUtil;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import android.content.res.XmlResourceParser;
import org.xmlpull.v1.XmlPullParserException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class IconPkg {
	//██ 图标包_相关 ██
	private final String iconPkgName;
	private final int mCacheIconSize;
	private final PackageManager pm;

	private boolean mLoaded = false;
	private final HashMap<String, String> mPackagesDrawables = new HashMap<>();
	private final List<Bitmap> mBackImages = new ArrayList<>();
	private Bitmap mMaskImage = null;
	private Bitmap mFrontImage = null;
	private float mFactor = 1.0f;
	private Resources iconPackRes = null;

	public IconPkg(Context c,int size,String pkg){
		pm = c.getPackageManager();
		mCacheIconSize = size;
		iconPkgName = pkg;
	}

	/** The XML resource or asset belongs to the selected external icon pack. */
	private void load() {
		try {
			iconPackRes = pm.getResourcesForApplication(iconPkgName);
			int id = iconPackRes.getIdentifier("appfilter", "xml", iconPkgName);
			if (id != 0) {
				try (XmlResourceParser xml = iconPackRes.getXml(id)) {
					readFilter(xml);
				}
			} else {
				try (InputStream input = iconPackRes.getAssets().open("appfilter.xml")) {
					XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
					factory.setNamespaceAware(true);
					XmlPullParser xml = factory.newPullParser();
					xml.setInput(input, "utf-8");
					readFilter(xml);
				}
			}
		} catch (PackageManager.NameNotFoundException | IOException | XmlPullParserException | RuntimeException e) {
			// Missing or malformed filters can still use the conventional drawable names.
			mPackagesDrawables.clear();
			mBackImages.clear();
			mFrontImage = mMaskImage = null;
			mFactor = 1.0f;
		} finally {
			mLoaded = true;
		}
	}

	private void readFilter(XmlPullParser xpp) throws IOException, XmlPullParserException {
		int eventType = xpp.getEventType();
		while (eventType != XmlPullParser.END_DOCUMENT){
			if (eventType == XmlPullParser.START_TAG){
				switch (xpp.getName()) {
					case "iconback":
						for (int i = 0; i < xpp.getAttributeCount(); i++) {
							if (xpp.getAttributeName(i).startsWith("img")) {
								String drawableName = xpp.getAttributeValue(i);
								Bitmap iconback = loadBitmap(drawableName);
								if (iconback != null) mBackImages.add(iconback);
							}
						}
						break;
					case "iconmask":
						if (xpp.getAttributeCount() > 0 && xpp.getAttributeName(0).equals("img1")) {
							String drawableName = xpp.getAttributeValue(0);
							mMaskImage = loadBitmap(drawableName);
						}
						break;
					case "iconupon":
						if (xpp.getAttributeCount() > 0 && xpp.getAttributeName(0).equals("img1")) {
							String drawableName = xpp.getAttributeValue(0);
							mFrontImage = loadBitmap(drawableName);
						}
						break;
					case "scale":
						// mFactor
						if (xpp.getAttributeCount() > 0 && xpp.getAttributeName(0).equals("factor")) {
							mFactor = Float.parseFloat(xpp.getAttributeValue(0));
						}
						break;
					case "item":
						String componentName = null;
						String drawableName = null;

						for (int i = 0; i < xpp.getAttributeCount(); i++) {
							if (xpp.getAttributeName(i).equals("component"))
								componentName = xpp.getAttributeValue(i);
							else if (xpp.getAttributeName(i).equals("drawable"))
								drawableName = xpp.getAttributeValue(i);
						}
						if (!mPackagesDrawables.containsKey(componentName))
							mPackagesDrawables.put(componentName, drawableName);
						break;
				}
			}
			eventType = xpp.next();
		}
	}

	private Bitmap loadBitmap(String name) {
		int id = drawableId(name);
		if (id == 0) return null;
		Drawable image = iconPackRes.getDrawable(id);
		return image instanceof BitmapDrawable ? ((BitmapDrawable) image).getBitmap() : null;
	}

	/** Index icon pack support without allocating bitmaps for offscreen rows. */
	String drawableName(String pkg) {
		if (!mLoaded) load();
		if (iconPackRes == null) return null;
		Intent launch = pm.getLaunchIntentForPackage(pkg);
		if (launch == null || launch.getComponent() == null) return null;
		String component = launch.getComponent().toString();
		String mapped = mPackagesDrawables.get(component);
		if (mapped != null) return mapped;
		String fallback = launch.getComponent().flattenToString().toLowerCase(Locale.ROOT)
				.replace('.', '_').replace('/', '_');
		return drawableId(fallback) == 0 ? null : fallback;
	}

	// Names come from the selected third-party icon pack, never from this APK.
	private int drawableId(String name) {
		return iconPackRes.getIdentifier(name, "drawable", iconPkgName);
	}

	Drawable getDrawableIconForPackageJust(String pkg, Drawable fallback) {
		String name = drawableName(pkg);
		int id = name == null ? 0 : drawableId(name);
		return id == 0 ? fallback : iconPackRes.getDrawable(id);
	}

	Bitmap bitmap(String pkg, Drawable fallback) {
		Drawable icon = getDrawableIconForPackageJust(pkg, fallback);
		if (icon != fallback) return BitmapUtil.drawableToBitmap(icon, mCacheIconSize);
		return generateBitmap(pkg, BitmapUtil.drawableToBitmap(fallback, mCacheIconSize));
	}

	private Bitmap generateBitmap(String appPackageName, Bitmap defaultBitmap){
		// the key for the cache is the icon pack package name and the app package name
		// if no support images in the icon pack return the bitmap itself
		// create a bitmap for the result
		// draw the background first
		// create a mutable mask bitmap with the same mask
		// draw the scaled bitmap without mask
		if (mBackImages.size() == 0)return defaultBitmap;
		Random r = new Random();
		int backImageInd = r.nextInt(mBackImages.size());
		Bitmap backImage = mBackImages.get(backImageInd);
		int w = backImage.getWidth();
		int h = backImage.getHeight();
		// 为结果创建一个位图
		Bitmap result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
		Canvas mCanvas = new Canvas(result);
		// 先画背景
		mCanvas.drawBitmap(backImage, 0, 0, null);
		// 创建一个具有相同掩码的可变掩码位图
		if (defaultBitmap != null && (defaultBitmap.getWidth() > w || defaultBitmap.getHeight()> h))
			Bitmap.createScaledBitmap(defaultBitmap, (int)(w * mFactor), (int)(h * mFactor), false);

		if (mMaskImage != null){
			// draw the scaled bitmap with mask
			Bitmap mutableMask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
			Canvas maskCanvas = new Canvas(mutableMask);
			maskCanvas.drawBitmap(mMaskImage,0, 0, new Paint());
			// paint the bitmap with mask into the result
			Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
			paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
			mCanvas.drawBitmap(defaultBitmap, (w - defaultBitmap.getWidth())/2f, (h - defaultBitmap.getHeight())/2f, null);
			mCanvas.drawBitmap(mutableMask, 0, 0, paint);
			paint.setXfermode(null);
			mutableMask.recycle();
		}
		// 绘制无遮挡的缩放位图
		else mCanvas.drawBitmap(defaultBitmap, (w - defaultBitmap.getWidth())/2f, (h - defaultBitmap.getHeight())/2f, null);
		// paint the front
		if (mFrontImage != null)mCanvas.drawBitmap(mFrontImage, 0, 0, null);
		// store the bitmap in cache
		// return it
		defaultBitmap.recycle();

		return result;
	}
}
