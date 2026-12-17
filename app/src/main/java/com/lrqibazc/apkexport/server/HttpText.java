package com.lrqibazc.apkexport.server;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** Parses and formats the text parts of HTTP messages. */
final class HttpText {
	private HttpText() {
	}

	/** Returns the raw value of a URL's single query parameter, or null if there isn't one. */
	static String queryValue(String path) {
		int query = path.indexOf('?');
		if (query < 0) {
			return null;
		}
		int equals = path.indexOf('=', query);
		if (equals < 0 || equals == path.length() - 1) {
			return null;
		}
		return path.substring(equals + 1);
	}

	/**
	 * Parses a Range header value against a file's size.
	 *
	 * @return the first and last byte to send, or null if the range can't be satisfied
	 */
	static long[] parseRange(String header, long fileSize) {
		int bytes = header.indexOf("bytes");
		if (bytes < 0 || fileSize <= 0) {
			return null;
		}
		String spec = header.substring(bytes + "bytes".length()).replace('=', ' ').trim();
		int dash = spec.indexOf('-');
		if (dash <= 0) {
			return null;
		}
		long start;
		long end;
		try {
			start = Long.parseLong(spec.substring(0, dash).trim());
			String last = spec.substring(dash + 1).trim();
			end = last.isEmpty() ? fileSize - 1 : Long.parseLong(last);
		} catch (NumberFormatException e) {
			return null;
		}
		end = Math.min(end, fileSize - 1);
		return start < 0 || start > end ? null : new long[]{start, end};
	}

	/** Builds a Content-Disposition value that keeps non-ASCII names and can't break out of the header. */
	static String contentDisposition(String fileName) {
		StringBuilder ascii = new StringBuilder();
		for (int i = 0; i < fileName.length(); i++) {
			char c = fileName.charAt(i);
			ascii.append(c < 0x20 || c > 0x7e || c == '"' || c == '\\' ? '_' : c);
		}
		return "attachment; filename=\"" + ascii + "\"; filename*=UTF-8''" + percentEncode(fileName);
	}

	private static String percentEncode(String text) {
		try {
			return URLEncoder.encode(text, "UTF-8").replace("+", "%20");
		} catch (UnsupportedEncodingException e) {
			throw new IllegalStateException(e);
		}
	}
}
