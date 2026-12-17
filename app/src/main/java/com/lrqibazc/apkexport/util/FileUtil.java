package com.lrqibazc.apkexport.util;

import android.app.Activity;
import android.content.Context;
import android.widget.Toast;

import com.lrqibazc.apkexport.R;
import android.media.MediaScannerConnection;
import android.os.Environment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.DecimalFormat;

/** File operations, sizes, and hashes. */
public final class FileUtil {
	private FileUtil() {
	}

	/** 通知媒体更新文件，广播 */
	public static void refreshMedia(Context context,File file) {
		MediaScannerConnection.scanFile(context, new String[]{file.getAbsolutePath()}, null, null);
	}

	/** Submit a scan without holding the window or walking a directory on the UI thread. */
	public static void refreshMediaDir(Activity owner, File folder) {
		Context app = owner.getApplicationContext();
		Toast.makeText(app, R.string.media_refresh_starting, Toast.LENGTH_SHORT).show();
		BackgroundWork.submit(owner, () -> {
			try {
				return MediaFiles.submit(folder, paths -> MediaScannerConnection.scanFile(app, paths, null, null));
			} catch (IOException | SecurityException | IllegalStateException unavailable) {
				return -1;
			}
		}, (activity, count) -> {
			String message = count < 0 ? activity.getString(R.string.media_refresh_failed)
					: activity.getString(R.string.media_refresh_queued, count);
			Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
		});
	}

	//删除文件夹和文件夹里面的文件
	public static void deleteFolder(File dir) {
		if (dir == null || !dir.exists() || !dir.isDirectory() || dir.listFiles() == null) {
			return;
		}
		for (File file : dir.listFiles()) {
			if (file.isFile()) {
				file.delete(); // 删除所有文件
			} else if (file.isDirectory()) {
				deleteFolder(file); // 递规的方式删除文件夹
			}
		}
		dir.delete();// 删除目录本身
	}

	public static void deleteFolder(String path) {
		File dir = new File(path);
		deleteFolder(dir);
	}

	// 只删除文件夹里面的文件
	public static void deleteOnlyFilesOfFolder(@Nullable String path) {
		if (path == null) {
			return;
		}
		File dir = new File(path);
		if (!dir.exists() || !dir.isDirectory() || dir.listFiles() == null) {
			return;
		}
		for (File file : dir.listFiles()) {
			if (file.isFile()) {
				file.delete(); // 删除所有文件
			} else if (file.isDirectory()) {
				deleteFolder(file); // 递规的方式删除文件夹
			}
		}
	}

	public static String[] myList3 = new String[]{"B","KB","MB","GB","TB"};

	public static DecimalFormat decimalFormat = new DecimalFormat("###0.#");

	public static DecimalFormat decimalFormat2 = new DecimalFormat("###0.###");

	public static String numToSizeDb(long paramLong) {
		if (paramLong <= 0L) {
			return "0";
		}
		int i = (int) (Math.log10(paramLong) / Math.log10(1024.0D));
		return decimalFormat2.format(paramLong / Math.pow(1024.0D,i)) + " " + myList3[i];
	}

	/**
	 * ██ 根据文件路径拷贝文件 ██
	 * 来源https://blog.csdn.net/mvpstevenlin/article/details/54090722
	 *
	 * @param src         源文件
	 * @param destPath    存放文件夹位置
	 * @param apkFileName 文件名
	 * @return 是否成功
	 */
	public static boolean copyFile(Context c,File src,String destPath,String apkFileName) {
		if (src == null || destPath == null || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState())) {
			return false;
		}
		try {
			File dest = makeFilePath(destPath, FileNames.toSafeFileName(apkFileName), ".apk");
			return copyContents(src, dest);
		} catch (IOException | SecurityException failed) {
			return false;
		}
	}

	static boolean copyContents(File src, File dest) {
		try (FileInputStream in = new FileInputStream(src);
				FileOutputStream out = new FileOutputStream(dest);
				FileChannel source = in.getChannel();
				FileChannel target = out.getChannel()) {
			// One transferTo call may copy only part of a large file.
			long size = source.size();
			long position = 0;
			while (position < size) {
				long copied = source.transferTo(position,size - position,target);
				if (copied <= 0) {
					throw new IOException("Copy stopped early: " + src);
				}
				position += copied;
			}
			return true;
		} catch (IOException | SecurityException failed) {
			dest.delete();
			return false;
		}
	}

	public static File makeFilePath(String filePath,String fileName,String fileExt) throws IOException {
		File dir = new File(filePath);
		if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) throw new IOException("Cannot create directory");
		for (int i = 0; i < 2000; i++) {
			File dest = new File(dir, fileName + (i == 0 ? "" : "(" + i + ")") + fileExt);
			if (dest.createNewFile()) return dest;
		}
		throw new IOException("No available file name");
	}

	/** Compute the three file hashes shown on the details page in one sequential read. */
	public static String[] fileHashes(File file) throws IOException {
		MessageDigest[] digests;
		try {
			digests = new MessageDigest[] {MessageDigest.getInstance("MD5"), MessageDigest.getInstance("SHA-1"),
					MessageDigest.getInstance("SHA-256")};
		} catch (NoSuchAlgorithmException e) {
			throw new IOException("Digest unavailable", e);
		}
		try (FileInputStream in = new FileInputStream(file)) {
			byte[] buffer = new byte[64 * 1024];
			int length;
			while ((length = in.read(buffer)) != -1) {
				for (MessageDigest digest : digests) digest.update(buffer, 0, length);
			}
		}
		String[] values = new String[digests.length];
		for (int i = 0; i < values.length; i++) values[i] = getHexString(digests[i].digest());
		return values;
	}

	/**
	 * 哈希值相关，把字节组计算成十六进制的文本
	 *
	 * @param paramArrayOfByte
	 */
	public static @NonNull String getHexString(byte[] paramArrayOfByte) {
		if (paramArrayOfByte == null) {
			return "";
		}
		StringBuilder localStringBuilder = new StringBuilder(2 * paramArrayOfByte.length);
		for (int i = 0;;i++) {
			if (i >= paramArrayOfByte.length) {
				return localStringBuilder.toString();
			}
			String str = Integer.toString(0xFF & paramArrayOfByte[i],16);
			if (str.length() == 1) {
				str = "0" + str;
			}
			localStringBuilder.append(str);
		}
	}
}
