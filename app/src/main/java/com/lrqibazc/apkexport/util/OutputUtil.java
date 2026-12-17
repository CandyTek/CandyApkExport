package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.net.Uri;
import androidx.documentfile.provider.DocumentFile;
import com.lrqibazc.apkexport.model.FileItem;
import java.io.IOException;
import java.io.OutputStream;

public final class OutputUtil {
	private OutputUtil() {}

	public static FileItem create(Context context, String treeUri, String segment, String name) throws IOException {
		Uri uri = Uri.parse(treeUri);
		if (!"content".equals(uri.getScheme())) throw new SecurityException();
		DocumentFile tree = DocumentFile.fromTreeUri(context, uri);
		if (tree == null || !tree.canWrite()) throw new SecurityException();
		DocumentFile folder = DocumentFileUtil.getDocumentFileBySegments(tree, segment);
		return create(context, folder, name);
	}

	static FileItem create(Context context, DocumentFile folder, String name) throws IOException {
		if (!folder.canWrite()) throw new SecurityException();
		DocumentFile file = folder.createFile("application/octet-stream", name);
		if (file == null) throw new IOException("Cannot create destination");
		return new FileItem(context, file);
	}

	public static OutputStream requireStream(OutputStream out) throws IOException {
		if (out == null) throw new IOException("Cannot open destination");
		return out;
	}
}
