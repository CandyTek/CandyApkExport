package com.lrqibazc.apkexport.ui.main;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.os.Build;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.util.AppListLoader;
import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ExportUtil;
import com.lrqibazc.apkexport.data.DatabaseHelper;

import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.sqlite.SQLiteException;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Eager first scan and bounded, view-aware lookups on subsequent launches. */
final class AppIconExporter {
	private final MainActivity host;
	private final ExecutorService reads = Executors.newSingleThreadExecutor();
	private final WeakHashMap<ImageView, Future<?>> pending = new WeakHashMap<>();
	private final LruCache<String, Bitmap> icons = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
		@Override protected int sizeOf(String key, Bitmap value) {
			return value.getAllocationByteCount();
		}
	};
	private DatabaseHelper cache;
	private IconPkg theme;
	private IconPkg exportTheme;

	AppIconExporter(MainActivity host) {
		this.host = host;
	}

	AppListLoader.IconRequest preload(int count) {
		// Fit the entire first list into a bounded cache, including large device inventories.
		int budget = (int) Math.min(48L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 8);
		icons.resize(Math.max(1, budget));
		int fit = (int) Math.sqrt(budget / (4.0 * Math.max(1, count)));
		int preferred = host.isWatchDevice ? 48 : host.isIconCached ? host.cacheIconWHValue : 192;
		int size = Math.max(1, Math.min(preferred, fit));
		if (host.isIconCached && cache == null) cache = new DatabaseHelper(host.getApplicationContext());
		if (host.isUseIconThemePkg) theme = new IconPkg(host, size, host.iconThemePkgName);
		boolean transparent = !host.isIconCached || host.isWebpCache;
		// Many system overlays have no icon resource. Draw their common fallback only once.
		Bitmap fallback = BitmapUtil.drawableToBitmapCache(host.pm.getDefaultActivityIcon(), size, transparent);
		return (row, info) -> {
			String pkg = row.getPkgName();
			Bitmap bitmap = fallback;
			if (info.icon != 0 || theme != null) {
				try {
					// Reuse ApplicationInfo from the single installed-package query.
					Drawable icon = host.isSysSuptIcon && Build.VERSION.SDK_INT <= 26 && info.icon != 0
							? host.pm.getResourcesForApplication(info).getDrawable(info.icon, null)
							: host.pm.getApplicationIcon(info);
					if (theme == null) {
						bitmap = BitmapUtil.drawableToBitmapCache(icon, size, transparent);
					} else {
						String name = theme.drawableName(pkg);
						row.setIconPkgExist(name != null);
						bitmap = theme.bitmapForDrawable(name, icon);
					}
				} catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
					// A package can disappear or have a broken icon during the initial scan.
				}
			}
			icons.put(pkg, bitmap);
			if (cache != null) {
				Bitmap loaded = bitmap;
				reads.execute(() -> {
					if (!reads.isShutdown()) store(pkg, loaded);
				});
			}
		};
	}

	void prepare(List<AppInfo> apps) {
		if (host.isIconCached) cache = new DatabaseHelper(host.getApplicationContext());
		if (!host.isUseIconThemePkg) {
			host.mIsIconLoadDone = true;
			return;
		}
		theme = new IconPkg(host, host.cacheIconWHValue, host.iconThemePkgName);
		List<AppInfo> snapshot = new ArrayList<>(apps);
		reads.execute(() -> {
			List<AppInfo> supported = new ArrayList<>();
			for (AppInfo app : snapshot) {
				if (reads.isShutdown()) return;
				if (theme.drawableName(app.getPkgName()) != null) supported.add(app);
			}
			host.runOnUiThread(() -> {
				if (reads.isShutdown()) return;
				for (AppInfo app : supported) app.setIconPkgExist(true);
				host.mIsIconLoadDone = true;
			});
		});
	}

	Bitmap cached(String pkg) {
		return icons.get(pkg);
	}

	void bind(ImageView view, String pkg) {
		if (reads.isShutdown()) return;
		Future<?> last = pending.remove(view);
		if (last != null) last.cancel(false);
		view.setTag(pkg);
		Bitmap bitmap = cached(pkg);
		view.setImageBitmap(bitmap);
		if (bitmap != null) return;
		pending.put(view, reads.submit(() -> {
			if (reads.isShutdown()) return;
			Bitmap loaded = load(pkg);
			if (loaded == null || reads.isShutdown()) return;
			icons.put(pkg, loaded);
			host.runOnUiThread(() -> {
				if (!reads.isShutdown() && pkg.equals(view.getTag())) view.setImageBitmap(loaded);
			});
		}));
	}

	private Bitmap load(String pkg) {
		if (cache != null) {
			try (Cursor cursor = cache.getReadableDatabase().query("cachePNG", new String[]{"pic"},
					"name=?", new String[]{pkg}, null, null, null)) {
				if (cursor.moveToFirst() && !cursor.isNull(0)) {
					byte[] data = cursor.getBlob(0);
					Bitmap cached = BitmapFactory.decodeByteArray(data, 0, data.length);
					if (cached != null) return cached;
				}
			} catch (SQLiteException unavailable) {
				// The optional disk cache can be rebuilt from installed packages.
			}
		}
		Bitmap icon;
		try {
			Drawable drawable = host.isSysSuptIcon && Build.VERSION.SDK_INT <= 26
					? AppUtil.getApplicationIcon(host, pkg) : host.pm.getApplicationIcon(pkg);
			if (drawable == null) return null;
			if (theme != null) icon = theme.bitmapForDrawable(theme.drawableName(pkg), drawable);
			else if (cache != null) {
				icon = BitmapUtil.drawableToBitmapCache(drawable, host.cacheIconWHValue, host.isWebpCache);
			} else icon = BitmapUtil.drawableToBitmap(drawable, host.isWatchDevice ? 48 : 192);
		} catch (PackageManager.NameNotFoundException | Resources.NotFoundException | SecurityException missing) {
			return null;
		}
		if (cache != null && icon != null) store(pkg, icon);
		return icon;
	}

	private void store(String pkg, Bitmap icon) {
		ContentValues row = new ContentValues();
		row.put("name", pkg);
		row.put("pic", BitmapUtil.bitmapToBytes(icon, host.cacheIconCLevel));
		try {
			cache.getWritableDatabase().insertWithOnConflict("cachePNG", null, row, SQLiteDatabase.CONFLICT_REPLACE);
		} catch (SQLiteException unavailable) {
			// The decoded bitmap can still be displayed.
		}
	}

	void close() {
		for (Future<?> task : pending.values()) task.cancel(false);
		pending.clear();
		reads.execute(() -> {
			if (cache != null) cache.close();
			icons.evictAll();
		});
		reads.shutdown();
	}

	boolean saveIcon(AppInfo app, int index, int which, String folder, String rule) {
		try {
			Drawable icon = which == 1 || (which == 2 && Build.VERSION.SDK_INT <= 26)
					? AppUtil.getApplicationIcon(host, app.getPkgName())
					: host.pm.getApplicationIcon(app.getPkgName());
			if (which == 2) {
				if (exportTheme == null) exportTheme = new IconPkg(host, host.cacheIconWHValue, host.iconThemePkgName);
				icon = exportTheme.getDrawableIconForPackageJust(app.getPkgName(), icon);
			}
			return BitmapUtil.saveIcon(icon, folder, ExportUtil.getRealFileName(app, index, rule));
		} catch (android.content.pm.PackageManager.NameNotFoundException | SecurityException e) {
			return false;
		}
	}
}
