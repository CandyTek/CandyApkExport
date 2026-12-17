package com.lrqibazc.apkexport.server;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/** Reads just the HTTP request line and headers, leaving the body for the upload or form reader. */
final class HttpRequest {
	final String method;
	final String path;
	String contentType;
	String token;
	String range = "";
	int length = -1;
	boolean ajax;

	private HttpRequest(String method, String path) {
		this.method = method;
		this.path = path;
	}

	static final class Invalid extends IOException {
		Invalid(String status) { super(status); }
	}

	private static String readLine(InputStream input) throws IOException {
		StringBuilder line = new StringBuilder();
		while (line.length() < 8192) {
			int c = input.read();
			if (c < 0) {
				throw new EOFException();
			}
			if (c == '\n') {
				return line.toString().trim();
			}
			line.append((char) c);
		}
		throw new IOException("HTTP line too long");
	}

	static HttpRequest read(InputStream input) throws IOException {
		String[] parts = readLine(input).split(" ", 3);
		if (parts.length != 3) {
			throw new Invalid("400 Bad Request");
		}
		HttpRequest request = new HttpRequest(parts[0], parts[1]);
		String cookies = null;
		int size = 0;
		while (true) {
			String line = readLine(input);
			if (line.isEmpty()) {
				break;
			}
			int colon = line.indexOf(':');
			size += line.length();
			if (colon <= 0 || size > 32768) {
				throw new Invalid("400 Bad Request");
			}
			String name = line.substring(0, colon).trim();
			String value = line.substring(colon + 1).trim();
			if (name.equalsIgnoreCase("Content-Length")) {
				if (request.length != -1 || !value.matches("[0-9]{1,10}") || Long.parseLong(value) > 1_073_741_824L) {
					throw new Invalid("413 Payload Too Large");
				}
				request.length = Integer.parseInt(value);
			} else if (name.equalsIgnoreCase("Transfer-Encoding")) {
				throw new Invalid("400 Bad Request");
			} else if (name.equalsIgnoreCase("Cookie")) {
				cookies = value;
			} else if (name.equalsIgnoreCase("Content-Type")) {
				request.contentType = value;
			} else if (name.equalsIgnoreCase("X-Requested-With")) {
				request.ajax = "XMLHttpRequest".equals(value);
			} else if (name.equalsIgnoreCase("Range")) {
				request.range = value;
			}
		}
		request.token = findToken(cookies);
		return request;
	}

	private static String findToken(String cookies) {
		if (cookies != null) {
			for (String cookie : cookies.split(";")) {
				String[] pair = cookie.split("=", 2);
				if (pair.length == 2 && pair[0].trim().equals("token")) {
					return pair[1].trim();
				}
			}
		}
		return null;
	}
}
