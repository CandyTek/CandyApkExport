package com.lrqibazc.apkexport.server;

import android.content.Context;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class HttpRespond {
	Context ctx;
	OutputStream os;

	public HttpRespond(Context ctx, OutputStream os) {
		this.ctx = ctx;
		this.os = os;
	}

	public void sendResFile(String fileName) throws IOException {
		sendResFile(fileName, null);
	}

	void sendResFile(String fileName, String token) throws IOException {
		if (!fileName.startsWith("/")) {
			fileName = "/" + fileName;
		}
		int query = fileName.indexOf('?');
		String resource = query < 0 ? fileName : fileName.substring(0, query);
		try (InputStream is = resource.contains("..") ? null : ctx.getClassLoader().getResourceAsStream("assets" + resource)) {
			if (is == null) {
				sendNotFound();
				return;
			}
			String retHead = "HTTP/1.0 200 OK \r\n" +
					"Cache-Control: no-store\r\nX-Frame-Options: DENY\r\nReferrer-Policy: no-referrer\r\n" + cookie(token) +
					"Content-Length: " + is.available() + "\r\n" +
					"Content-Type: " + ServerUtils.getContentTypeByExpansion(ServerUtils.getExtensionByCutStr(resource)) + "; charset=UTF-8\r\n" +
					"\r\n";
			os.write(retHead.getBytes(StandardCharsets.UTF_8));
			byte[] buffer = new byte[1024];
			int ch = is.read(buffer);
			while (ch != -1) {
				os.write(buffer, 0, ch);
				ch = is.read(buffer, 0, 1024);
			}
			os.flush();
		}
	}

	public void sendNotFound() throws IOException {
		sendStatus("404 Not Found", "");
	}

	public void sendRangeNotSatisfiable(long fileSize) throws IOException {
		sendStatus("416 Range Not Satisfiable", "Content-Range: bytes */" + fileSize + "\r\n");
	}

	void sendStatus(String status, String extraHeaders) throws IOException {
		String head = "HTTP/1.0 " + status + " \r\n" + extraHeaders + "Content-Length: 0\r\n\r\n";
		os.write(head.getBytes(StandardCharsets.UTF_8));
		os.flush();
	}

	void sendContent(String content) throws IOException {
		sendContent(content, null);
	}

	private static String cookie(String token) {
		return token == null ? "" : "Set-Cookie: token=" + token + "; Path=/; HttpOnly; SameSite=Strict"
				+ (token.isEmpty() ? "; Max-Age=0" : "") + "\r\n";
	}

	void redirectToRoot(String token) throws IOException {
		sendStatus("303 See Other", "Location: /\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\n"
				+ cookie(token));
	}

	void sendContent(String content, String token) throws IOException {
		byte[] body = content.getBytes(StandardCharsets.UTF_8);
		String head = "HTTP/1.0 200 OK\r\nContent-Type: application/json; charset=UTF-8\r\n"
				+ "Cache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\n" + cookie(token)
				+ "Content-Length: " + body.length + "\r\n\r\n";
		os.write(head.getBytes(StandardCharsets.UTF_8));
		os.write(body);
		os.flush();
	}
}
