package com.lrqibazc.apkexport.server;

import com.lrqibazc.apkexport.R;

import android.content.Context;
import android.content.pm.PackageManager;

import androidx.documentfile.provider.DocumentFile;

import com.lrqibazc.apkexport.util.ApkBundle;
import com.lrqibazc.apkexport.util.EnvironmentUtil;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;

/** Lets a browser download a chosen set of APKs. */
class ApkHttpHandler extends BaseHttpHandler {
	private final ArrayList<String> packageNames;
	private final ArrayList<String> labels;
	private final ArrayList<String> sourcePaths;
	private final String iconBase64;

	ApkHttpHandler(Socket client, Context ctx, Session.Store store,
			ArrayList<String> packageNames, ArrayList<String> labels,
			ArrayList<String> sourcePaths, String iconBase64) throws IOException {
		super(client, ctx, store);
		this.packageNames = packageNames;
		this.labels = labels;
		this.sourcePaths = sourcePaths;
		this.iconBase64 = iconBase64;
	}

	@Override
	protected void handleDownload(String filePath) throws Exception {
		int index = sourcePaths.indexOf(filePath);
		if (index < 0 || !new File(filePath).isFile()) {
			hr.sendNotFound();
			return;
		}
		String name = labels.get(index) + "(" + packageNames.get(index) + ")";
		if (!EnvironmentUtil.isALegalFileName(name)) {
			name = "base";
		}
		String[] splits = splitsOf(packageNames.get(index));
		if (splits != null && splits.length > 0) {
			sendBundle(filePath, splits, name + ApkBundle.EXTENSION);
		} else {
			sendDownload(DocumentFile.fromFile(new File(filePath)), name + ".apk");
		}
	}

	private String[] splitsOf(String packageName) {
		try {
			return ctx.getPackageManager().getApplicationInfo(packageName, 0).splitSourceDirs;
		} catch (PackageManager.NameNotFoundException e) {
			return null;
		}
	}

	@Override
	protected void handleGetFiles(String requestedDir) throws Exception {
		JSONArray files = new JSONArray();
		JSONArray dirs = new JSONArray();
		int count = packageNames.size();
		if (count != 1) {
			dirs.put("..");
		}
		for (int i = 0; i < count; i++) {
			String[] splits = splitsOf(packageNames.get(i));
			String format = splits == null || splits.length == 0 ? ".apk" : ApkBundle.EXTENSION;
			files.put(labels.get(i) + format + " (" + packageNames.get(i) + ")");
		}
		JSONObject result = new JSONObject();
		result.put("status", 0);
		result.put("dir", dirs);
		result.put("NeedUploadBtn", 0);
		result.put("files", files);
		if (count == 1) {
			result.put("icon", iconBase64 == null ? "" : iconBase64);
		}
		hr.sendContent(result.toString());
	}

	@Override
	protected void handleCreateDownloadLink(String requestedName) throws Exception {
		int open = requestedName.lastIndexOf("(");
		String packageName = open < 0 || !requestedName.endsWith(")") ? ""
				: requestedName.substring(open + 1, requestedName.length() - 1);
		int index = packageNames.indexOf(packageName);
		String token = index < 0 ? null : session.createDownloadToken(sourcePaths.get(index));
		hr.sendContent(new JSONObject().put("status", token == null ? 1 : 0).put("token", token).toString());
	}

	@Override
	protected void sendMainPage() throws IOException {
		hr.sendResFile(packageNames.size() == 1 ? "main2.html" : "main.html");
	}

	@Override
	protected void handleUpload() throws Exception {
		drainRequestBody();
		hr.sendContent(new JSONObject().put("status", 1).put("message", ctx.getString(R.string.sharing_apks_only)).toString());
	}
}
