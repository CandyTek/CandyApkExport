package com.lrqibazc.apkexport.server;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

public class HttpRequestTest {
	private static ByteArrayInputStream input(String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.US_ASCII));
	}

	@Test public void readsOnlyTheHeadersAndKeepsBodyBytes() throws IOException {
		ByteArrayInputStream stream = input("POST /upload HTTP/1.1\r\ncontent-length: 3\r\n"
				+ "Content-Type: text/plain\r\nX-Requested-With: XMLHttpRequest\r\n"
				+ "Cookie: locale=en; token=fixture\r\n\r\nabc");
		HttpRequest request = HttpRequest.read(stream);
		assertEquals("POST", request.method);
		assertEquals("/upload", request.path);
		assertEquals("text/plain", request.contentType);
		assertEquals(3, request.length);
		assertTrue(request.ajax);
		assertEquals("fixture", request.token);
		assertEquals(3, stream.available());
		assertEquals('a', stream.read());
	}

	@Test public void optionalFieldsAreIndependentBetweenRequests() throws IOException {
		HttpRequest download = HttpRequest.read(input("GET /file HTTP/1.1\nRange: bytes=100-\n\n"));
		assertEquals("bytes=100-", download.range);
		HttpRequest index = HttpRequest.read(input("GET / HTTP/1.0\r\n\r\n"));
		assertEquals("", index.range);
		assertNull(index.token);
		assertEquals(-1, index.length);
		assertFalse(index.ajax);
	}

	@Test public void incompleteRequestDoesNotEnterTheRouter() {
		assertThrows(EOFException.class, () -> HttpRequest.read(input("GET / HTTP/1.0\r\n")));
		assertEquals("400 Bad Request", assertThrows(HttpRequest.Invalid.class,
				() -> HttpRequest.read(input("incomplete\n"))).getMessage());
		assertEquals("413 Payload Too Large", assertThrows(HttpRequest.Invalid.class, () ->
				HttpRequest.read(input("POST / HTTP/1.1\nContent-Length: 1073741825\n\n"))).getMessage());
	}
}
