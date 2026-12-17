package com.jaredrummler.apkparser;

import com.jaredrummler.apkparser.exception.ParserException;
import com.jaredrummler.apkparser.parser.ApkMetaTranslator;
import com.jaredrummler.apkparser.parser.BinaryXmlParser;
import com.jaredrummler.apkparser.parser.XmlTranslator;
import com.jaredrummler.apkparser.struct.ResValue;
import com.jaredrummler.apkparser.utils.ParseUtils;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class BinaryXmlTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	@Test public void opensApkWithoutResourceTableAndDistinguishesMissingEntries() throws Exception {
		File file = folder.newFile("base.apk");
		ByteBuffer bytes = manifest("example.fixture");
		try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(file))) {
			zip.putNextEntry(new ZipEntry("AndroidManifest.xml"));
			zip.write(bytes.array(), 0, bytes.limit());
			zip.closeEntry();
		}
		try (ApkParser apk = ApkParser.create(file)) {
			// The full resource table needs android.util.SparseArray. Exercise it on device.
			BinaryXmlParser parser = new BinaryXmlParser(ByteBuffer.wrap(apk.getFileData("AndroidManifest.xml")), null);
			ApkMetaTranslator meta = new ApkMetaTranslator();
			parser.setXmlStreamer(meta);
			parser.parse();
			assertEquals("example.fixture", meta.getApkMeta().packageName);
			assertNull(apk.transBinaryXml("res/xml/missing.xml"));
		}
	}

	@Test public void rejectsNonZipFile() throws Exception {
		File file = folder.newFile("empty.apk");
		assertThrows(ApkParser.InvalidApkException.class, () -> ApkParser.create(file));
	}

	private static ByteBuffer buffer(int size) {
		return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
	}

	// A complete binary <manifest package="..."/>. Offsets are relative to their own chunks.
	private static ByteBuffer manifest(String value) {
		ByteBuffer data = buffer(512);
		data.putInt(0x00080003).putInt(0);
		int pool = data.position();
		data.putInt(0x001c0001).putInt(0).putInt(3).putInt(0).putInt(0x100).putInt(40).putInt(0);
		data.position(pool + 40);
		String[] strings = {"manifest", "package", value};
		for (int i = 0; i < strings.length; i++) {
			byte[] utf8 = strings[i].getBytes(StandardCharsets.UTF_8);
			data.putInt(pool + 28 + i * 4, data.position() - pool - 40);
			data.put((byte) strings[i].length()).put((byte) utf8.length).put(utf8).put((byte) 0);
		}
		while (data.position() % 4 != 0) data.put((byte) 0);
		data.putInt(pool + 4, data.position() - pool);
		data.putInt(0x00100102).putInt(56).putInt(1).putInt(-1);
		data.putInt(-1).putInt(0).putInt(0x00140014).putInt(1).putInt(0);
		data.putInt(-1).putInt(1).putInt(-1).putInt(0x03000008).putInt(2);
		data.putInt(0x00100103).putInt(24).putInt(1).putInt(-1).putInt(-1).putInt(0);
		data.putInt(4, data.position());
		data.flip();
		return data;
	}

	@Test public void manifestDecodesUtf8EscapesXmlAndLeavesCallerBufferAlone() throws Exception {
		ByteBuffer bytes = manifest("示例 & \"test\"").order(ByteOrder.BIG_ENDIAN);
		BinaryXmlParser parser = new BinaryXmlParser(bytes, null);
		XmlTranslator xml = new XmlTranslator();
		parser.setXmlStreamer(xml);
		parser.parse();
		assertTrue(xml.getXml().contains("<manifest package=\"示例 &amp; &quot;test&quot;\" />"));
		assertEquals(0, bytes.position());
		assertEquals(ByteOrder.BIG_ENDIAN, bytes.order());
	}

	@Test public void rejectsMissingStringPoolAndTruncatedChunks() {
		ByteBuffer badType = manifest("example");
		badType.putShort(8, (short) 0x180);
		assertThrows(ParserException.class, () -> new BinaryXmlParser(badType, null).parse());
		ByteBuffer cut = manifest("example");
		cut.limit(cut.limit() - 1);
		assertThrows(ParserException.class, () -> new BinaryXmlParser(cut, null).parse());
		ByteBuffer shortPool = manifest("example");
		shortPool.putInt(16, 1000);
		assertThrows(ParserException.class, () -> new BinaryXmlParser(shortPool, null).parse());
	}

	@Test public void utf8LongByteCountDoesNotCutOffMultibyteCharacters() {
		String text = String.join("", Collections.nCopies(86, "汉"));
		ByteBuffer encoded = buffer(262).put((byte) 86).put((byte) 0x81).put((byte) 2)
				.put(text.getBytes(StandardCharsets.UTF_8)).put((byte) 0);
		encoded.flip();
		assertEquals(text, ParseUtils.readString(encoded, true));
		assertFalse(encoded.hasRemaining());
	}

	@Test public void utf16LongLengthUsesBothWords() {
		String text = String.join("", Collections.nCopies(65537, "x"));
		ByteBuffer encoded = buffer(6 + text.length() * 2).putShort((short) 0x8001).putShort((short) 1)
				.put(text.getBytes(StandardCharsets.UTF_16LE)).putShort((short) 0);
		encoded.flip();
		assertEquals(text.length(), ParseUtils.readString(encoded, false).length());
		assertFalse(encoded.hasRemaining());
	}

	@Test public void nullValueDoesNotMisalignFollowingBooleanAndInteger() {
		ByteBuffer values = buffer(24);
		values.putInt(8).putInt(0);
		values.putInt((ResValue.ResType.INT_BOOLEAN << 24) | 8).putInt(-1);
		values.putInt((ResValue.ResType.INT_DEC << 24) | 8).putInt(42);
		values.flip();
		assertEquals("", ParseUtils.readResValue(values, null).getValue());
		assertEquals("true", ParseUtils.readResValue(values, null).getValue());
		assertEquals("42", ParseUtils.readResValue(values, null).getValue());
		assertFalse(values.hasRemaining());
	}
}
