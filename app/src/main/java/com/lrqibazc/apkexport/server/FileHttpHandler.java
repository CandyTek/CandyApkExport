package com.lrqibazc.apkexport.server;

import com.lrqibazc.apkexport.R;

import android.content.Context;
import com.lrqibazc.apkexport.util.SPUtil;

import androidx.documentfile.provider.DocumentFile;

import org.apache.commons.fileupload.MultipartStream;
import org.apache.commons.io.input.BoundedInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** All paths are relative to the WebShare folder captured when the service started. */
class FileHttpHandler extends BaseHttpHandler {
	private static final Pattern BOUNDARY = Pattern.compile(
			"multipart/form-data;\\s*boundary=\"?([a-zA-Z0-9'()+_,./:=?-]{1,70})\"?", Pattern.CASE_INSENSITIVE);
	private static final Pattern UPLOAD_NAME = Pattern.compile(
			"Content-Disposition: form-data; name=\"[^\"]+\"; filename=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
	private final File root;

	FileHttpHandler(Socket client, Context ctx, Session.Store store, File root) throws IOException {
		super(client, ctx, store);
		this.root = root.getCanonicalFile();
	}

	private File resolve(String path) throws IOException {
		File child = new File(root, path).getCanonicalFile();
		return child.equals(root) || child.getPath().startsWith(root.getPath() + File.separator) ? child : null;
	}

	@Override
	protected void handleDownload(String path) throws Exception {
		File file = resolve(path);
		if (file == null || !file.isFile()) {
			hr.sendNotFound();
		} else {
			sendDownload(DocumentFile.fromFile(file), file.getName());
		}
	}

	@Override
	protected void handleGetFiles(String requestedDir) throws Exception {
		session.enterDir(requestedDir);
		File folder = resolve(session.getPath());
		if (folder == null || !folder.isDirectory() || !folder.canRead()) {
			session.enterDir("/");
			hr.sendContent(new JSONObject().put("status", 1).put("message", ctx.getString(R.string.shared_directory_unreadable)).toString());
			return;
		}
		JSONArray files = new JSONArray();
		JSONArray dirs = new JSONArray();
		if (!folder.equals(root)) {
			dirs.put("..");
		}
		for (FastDocumentFile file : listSorted(DocumentFile.fromFile(folder))) {
			(file.getDocumentFile().isDirectory() ? dirs : files).put(file.getName());
		}
		hr.sendContent(new JSONObject().put("status", 0).put("dir", dirs).put("files", files)
				.put("NeedUploadBtn", uploadAllowed() ? 1 : 0).toString());
	}

	@Override
	protected void handleCreateDownloadLink(String name) throws Exception {
		String path = session.getPath() + name;
		File file = Session.isChildName(name) ? resolve(path) : null;
		String token = file != null && file.isFile() ? session.createDownloadToken(path) : null;
		hr.sendContent(new JSONObject().put("status", token == null ? 1 : 0).put("token", token).toString());
	}

	@Override
	protected void sendMainPage() throws IOException {
		hr.sendResFile("main.html");
	}

	private boolean uploadAllowed() {
		return SPUtil.allowWebUploads(ctx);
	}

	private void refuseUpload(String message) throws Exception {
		hr.sendContent(new JSONObject().put("status", 1).put("message", message).toString());
	}

	@Override
	protected void handleUpload() throws Exception {
		Matcher boundary = BOUNDARY.matcher(contentType == null ? "" : contentType);
		if (!uploadAllowed() || !boundary.matches()) {
			drainRequestBody();
			refuseUpload(ctx.getString(R.string.upload_unavailable));
			return;
		}
		long start = System.currentTimeMillis();
		BoundedInputStream body = new BoundedInputStream(sis, postLength);
		MultipartStream parts = new MultipartStream(body, boundary.group(1).getBytes(StandardCharsets.US_ASCII));
		parts.setHeaderEncoding("UTF-8");
		if (!parts.skipPreamble()) {
			refuseUpload(ctx.getString(R.string.upload_missing));
			return;
		}
		String name = null;
		for (String header : parts.readHeaders().split("\r\n")) {
			Matcher matcher = UPLOAD_NAME.matcher(header);
			if (matcher.matches()) {
				name = matcher.group(1);
			}
		}
		File target = Session.isChildName(name) ? resolve(session.getPath() + name) : null;
		if (target == null || !session.isActive() || !target.createNewFile()) {
			parts.discardBodyData();
			parts.readBoundary();
			refuseUpload(ctx.getString(R.string.upload_invalid));
			return;
		}
		// Reserve the name atomically and only keep a complete single-part upload.
		boolean complete = false;
		try {
			try (FileOutputStream out = new FileOutputStream(target)) {
				parts.readBodyData(out);
			}
			complete = !parts.readBoundary() && session.isActive() && uploadAllowed();
			if (!complete) {
				refuseUpload(ctx.getString(R.string.upload_one));
				return;
			}
		} finally {
			if (!complete) {
				target.delete();
			}
		}
		hr.sendContent(new JSONObject().put("status", 0).put("time", System.currentTimeMillis() - start).toString());
	}
}
