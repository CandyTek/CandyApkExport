package com.lrqibazc.apkexport.server;

import com.lrqibazc.apkexport.R;

import android.content.Context;
import com.lrqibazc.apkexport.util.SPUtil;

import androidx.documentfile.provider.DocumentFile;

import com.lrqibazc.apkexport.util.ApkBundle;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Handles one HTTP connection: parses the request, applies authentication, and routes it.
 * Subclasses provide what differs between sharing files and sharing APKs.
 */
abstract class BaseHttpHandler implements Runnable {
	private static final int BUFSIZE = 128 * 1024;
	private static final int SOCKET_TIMEOUT_MS = 60_000;

	protected final Context ctx;
	protected final HttpRespond hr;
	protected DataInputStream sis;
	protected DataOutputStream sos;
	protected String contentType;
	protected Session session;

	private final Socket client;
	private String range = "";
	protected int postLength = -1;
	private final Session.Store store;

	BaseHttpHandler(Socket client, Context ctx, Session.Store store) throws IOException {
		this.client = client;
		this.store = store;
		this.ctx = ctx;
		hr = new HttpRespond(ctx.getApplicationContext(), client.getOutputStream());
	}

	/** Sends the file behind a known download path. */
	protected abstract void handleDownload(String filePath) throws Exception;

	protected abstract void handleGetFiles(String requestedDir) throws Exception;

	protected abstract void handleCreateDownloadLink(String requestedName) throws Exception;

	protected abstract void handleUpload() throws Exception;

	@Override
	public void run() {
		try (Socket connection = client) {
			connection.setSoTimeout(SOCKET_TIMEOUT_MS);
			try (DataInputStream input = new DataInputStream(new BufferedInputStream(connection.getInputStream()));
					DataOutputStream output = new DataOutputStream(connection.getOutputStream())) {
				sis = input;
				sos = output;
				try {
					handleRequest(HttpRequest.read(input));
				} catch (HttpRequest.Invalid invalid) {
					hr.sendStatus(invalid.getMessage(), "");
				}
			}
		} catch (Exception disconnected) {
			// Never write request data or exceptions containing paths to device logs.
		}
	}

	private void handleRequest(HttpRequest request) throws Exception {
		postLength = request.length;
		contentType = request.contentType;
		if (!request.range.isEmpty() && SPUtil.allowRangeDownloads(ctx)) range = request.range;
		session = store.find(request.token);
		if (request.method.equals("GET")) {
			routeGet(request.path);
		} else if (request.method.equals("POST") && request.ajax && postLength >= 0) {
			routePost(request.path);
		} else {
			hr.sendStatus("403 Forbidden", "");
		}
	}

	private void routeGet(String path) throws Exception {
		if (path.startsWith("/res/")) {
			hr.sendResFile(path);
		} else if (path.equals("/") || path.startsWith("/?code=")) {
			if (!path.equals("/")) {
				// Redeem once and remove the credential before loading the file list or any resources.
				if (session == null && path.matches("/\\?code=[0-9]{8}")) session = store.pair(path.substring(7));
				if (session != null) {
					hr.redirectToRoot(session.getToken());
					return;
				}
			}
			if (session == null) session = store.guest();
			if (session != null) hr.sendResFile("main.html", session.getToken());
			else hr.sendResFile(store.requiresPassword() ? "password.html" : "login.html");
		} else if (session == null) {
			hr.sendStatus("401 Unauthorized", "");
		} else {
			String value = HttpText.queryValue(path);
			if (value == null) {
				hr.sendNotFound();
			} else if (path.startsWith("/download?")) {
				String filePath = session.getRealPath(value);
				if (filePath == null) {
					hr.sendNotFound();
				} else {
					handleDownload(filePath);
				}
			} else if (path.startsWith("/getfiles?")) {
				handleGetFiles(URLDecoder.decode(value, "UTF-8"));
			} else if (path.startsWith("/createDownloadLink?")) {
				handleCreateDownloadLink(URLDecoder.decode(value, "UTF-8"));
			} else {
				hr.sendNotFound();
			}
		}
	}

	private void routePost(String path) throws Exception {
		if (path.equals("/dologin")) {
			if (postLength > (store.requiresPassword() ? 2048 : 64)) {
				hr.sendStatus("413 Payload Too Large", "");
				return;
			}
			byte[] data = new byte[postLength];
			sis.readFully(data);
			String body = new String(data, StandardCharsets.UTF_8);
			Session paired = null;
			if (body.startsWith("code=")) paired = store.pair(body.substring(5));
			else if (body.startsWith("password=") && store.requiresPassword()) {
				try {
					paired = store.signIn(URLDecoder.decode(body.substring(9), "UTF-8"));
				} catch (IllegalArgumentException malformed) {
					hr.sendStatus("400 Bad Request", "");
					return;
				}
			}
			if (paired == null) {
				hr.sendContent(new JSONObject().put("status", 1)
						.put("message", ctx.getString(store.requiresPassword()
								? R.string.password_rejected : R.string.pairing_rejected)).toString());
			} else {
				hr.sendContent("{\"status\":0}", paired.getToken());
			}
		} else if (session == null) {
			hr.sendStatus("401 Unauthorized", "");
		} else if (path.equals("/logout")) {
			store.remove(session);
			hr.sendContent("{\"status\":0}", "");
		} else if (path.equals("/upload")) {
			handleUpload();
		} else {
			hr.sendNotFound();
		}
	}

	/** Reads and discards a request body, so a client still sending it can receive the reply. */
	protected void drainRequestBody() throws IOException {
		byte[] buffer = new byte[BUFSIZE];
		long remaining = postLength;
		while (remaining > 0) {
			int read = sis.read(buffer, 0, (int) Math.min(remaining, BUFSIZE));
			if (read < 0) {
				return;
			}
			remaining -= read;
		}
	}

	/** Sends a file as a download, honoring a Range request if there was one. */
	protected void sendDownload(DocumentFile file, String fileName) throws Exception {
		long fileSize = file.length();
		long[] bytes = range.isEmpty() ? null : HttpText.parseRange(range, fileSize);
		if (!range.isEmpty() && bytes == null) {
			hr.sendRangeNotSatisfiable(fileSize);
			return;
		}
		try (InputStream in = ctx.getContentResolver().openInputStream(file.getUri())) {
			String common = "Cache-Control: no-store\r\nContent-Type: application/octet-stream; charset=UTF-8\r\n"
					+ "Content-Disposition: " + HttpText.contentDisposition(fileName) + "\r\n";
			if (bytes == null) {
				String head = "HTTP/1.0 200 OK \r\n" + common + "Content-Length: " + fileSize + "\r\n\r\n";
				sos.write(head.getBytes(StandardCharsets.UTF_8));
				copy(in, Long.MAX_VALUE);
			} else {
				long length = bytes[1] - bytes[0] + 1;
				String head = "HTTP/1.1 206 Partial Content \r\n" + common
						+ "Content-Length: " + length + "\r\n"
						+ "Content-Range: bytes " + bytes[0] + "-" + bytes[1] + "/" + fileSize + "\r\n\r\n";
				sos.write(head.getBytes(StandardCharsets.UTF_8));
				skipFully(in, bytes[0]);
				copy(in, length);
			}
		}
	}

	private static void skipFully(InputStream in, long count) throws IOException {
		long remaining = count;
		while (remaining > 0) {
			long skipped = in.skip(remaining);
			if (skipped <= 0) {
				if (in.read() < 0) {
					return;
				}
				skipped = 1;
			}
			remaining -= skipped;
		}
	}

	private void copy(InputStream in, long limit) throws IOException {
		byte[] buffer = new byte[BUFSIZE];
		long remaining = limit;
		while (remaining > 0 && session.isActive()) {
			int read = in.read(buffer, 0, (int) Math.min(remaining, BUFSIZE));
			if (read < 0) {
				break;
			}
			sos.write(buffer, 0, read);
			remaining -= read;
		}
		sos.flush();
	}

	/** Sends an app's base and split APKs as one bundle. Its size isn't known up front, so this ignores Range. */
	protected void sendBundle(String basePath, String[] splitPaths, String fileName) throws IOException {
		String head = "HTTP/1.0 200 OK \r\n"
				+ "Cache-Control: no-store\r\nContent-Type: application/octet-stream; charset=UTF-8\r\n"
				+ "Content-Disposition: " + HttpText.contentDisposition(fileName) + "\r\n\r\n";
		sos.write(head.getBytes(StandardCharsets.UTF_8));
		ApkBundle.write(basePath, splitPaths, sos);
		sos.flush();
	}

	/** Returns a folder's children sorted by name. */
	protected List<FastDocumentFile> listSorted(DocumentFile folder) {
		List<FastDocumentFile> files = new ArrayList<>();
		for (DocumentFile child : folder.listFiles()) {
			files.add(new FastDocumentFile(child));
		}
		Collections.sort(files, new Comparator<FastDocumentFile>() {
			@Override
			public int compare(FastDocumentFile a, FastDocumentFile b) {
				return a.getName().compareTo(b.getName());
			}
		});
		return files;
	}
}
