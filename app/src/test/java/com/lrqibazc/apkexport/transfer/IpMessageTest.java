package com.lrqibazc.apkexport.transfer;

import com.lrqibazc.apkexport.model.FileItem;

import org.junit.Test;

import java.io.File;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class IpMessageTest {
	private static final String HEADER = "2:0123456789abcdef0123456789abcdef:";
	@Test public void badDatagramDoesNotStopDiscoveryOrTruncateNextRequest() throws Exception {
		InetAddress local = InetAddress.getByName("127.0.0.1");
		try (DatagramSocket receiver = new DatagramSocket(0, local);
				DatagramSocket peer = new DatagramSocket(0, local)) {
			receiver.setSoTimeout(3000);
			DatagramPacket packet = new DatagramPacket(new byte[1024], 1024);
			for (String wire : new String[]{"?", HEADER + "A:2", HEADER + "设备:4:long-name.apk\u00071234"}) {
				byte[] data = wire.getBytes(StandardCharsets.UTF_8);
				peer.send(new DatagramPacket(data, data.length, local, receiver.getLocalPort()));
			}
			assertEquals(IpMessageConstants.MSG_ONLINE_ANSWER, UdpThread.receiveMessage(receiver, packet).getCommand());
			IpMessage request = UdpThread.receiveMessage(receiver, packet);
			assertEquals("设备", request.getDeviceName());
			assertEquals("long-name.apk\u00071234", request.getAdditionalMessage());
			assertEquals(peer.getLocalPort(), packet.getPort());
		}
	}

	@Test public void fileRequestRoundTripsMultipleNamesAndLargeSizes() {
		IpMessage out = new IpMessage();
		out.setDeviceName("客厅 平板");
		out.setCommand(IpMessageConstants.MSG_SEND_FILE_REQUEST);
		out.setAdditionalMessage("empty.apk" + IpMessage.fileInfoSplit() + "0:中文.apks\u00074294967297");
		IpMessage in = new IpMessage(out.toProtocolString());
		assertEquals("2", in.getVersion());
		assertEquals(out.getPackageNumber(), in.getPackageNumber());
		assertEquals("客厅 平板", in.getDeviceName());
		assertEquals(4, in.getCommand());
		List<NetReceiveTask.ReceiveFileItem> files = NetReceiveTask.parseFiles(in.getAdditionalMessage());
		assertEquals(2, files.size());
		assertEquals("empty.apk", files.get(0).getFileName());
		assertEquals(0L, files.get(0).getLength());
		assertEquals("中文.apks", files.get(1).getFileName());
		assertEquals(4294967297L, files.get(1).getLength());
	}

	@Test public void onlyWellFormedCommandsFromTheCurrentPeerAffectTheTransfer() {
		IpMessage original = new IpMessage(HEADER + "phone:4:base.apk\u00071");
		IpMessage reply = original.reply(6, "other");
		assertTrue(reply.belongsTo(original, "phone", 6565, "phone", 6565));
		assertFalse(reply.belongsTo(original, "phone", 6566, "phone", 6565));
		assertFalse(reply.belongsTo(original, "other", 6565, "phone", 6565));
		assertFalse(new IpMessage().belongsTo(original, "phone", 6565, "phone", 6565));
		for (String packet : new String[]{HEADER + ":6", HEADER + "device:8", HEADER + "device:6:extra",
				HEADER + "phone:4:", HEADER + "phone:4:a\u00071:", HEADER + "phone:2:a",
				"2:1:device:6", "1:time:device:6", "3:42:device:6", HEADER + "\ndevice:1"}) {
			assertThrows(packet, IllegalArgumentException.class, () -> new IpMessage(packet));
		}
	}

	@Test public void legacyTimestampsAndFreshReplyIdsAreScopedToTheOriginalPeerAndVersion() {
		String wire = "1:1670000000123:旧手机:4:空.txt\u00070:测试.apk\u00073600000000";
		IpMessage request = new IpMessage(wire);
		assertTrue(request.isLegacy());
		assertEquals(wire, request.toProtocolString());
		assertEquals("1", request.reply(6, "tablet").getVersion());
		IpMessage stop = new IpMessage("1:1670000001234:MyDevice:7:null");
		assertTrue(stop.belongsTo(request, "phone", 6565, "phone", 6565));
		assertFalse(stop.belongsTo(request, "other", 6565, "phone", 6565));
		assertFalse(stop.belongsTo(request, "phone", 6566, "phone", 6565));
		assertFalse(stop.belongsTo(new IpMessage(), "phone", 6565, "phone", 6565));
		assertFalse(new IpMessage().belongsTo(request, "phone", 6565, "phone", 6565));
		assertThrows(IllegalArgumentException.class, () -> new IpMessage("1:9223372036854775808:A:1"));
		assertThrows(IllegalArgumentException.class, () -> new IpMessage("1:42:A:4:bad\u0007-1"));
	}

	@Test public void batchingRequiresAnExplicitV2AdvertisementAndMultipleFiles() {
		FileItem item = new FileItem(new File("fixture.apk"));
		List<FileItem> files = Arrays.asList(item, item);
		IpMessage capable = new IpMessage(HEADER + "A:18:null");
		assertTrue(IpMessage.request("B", files, capable).isBatch());
		assertFalse(IpMessage.request("B", Collections.singletonList(item), capable).isBatch());
		assertFalse(IpMessage.request("B", files, new IpMessage(HEADER + "A:2")).isBatch());
		assertFalse(IpMessage.request("B", files, null).isBatch());
		assertTrue(IpMessage.request("B", files, new IpMessage("1:1:A:2:null")).isLegacy());
		assertThrows(IllegalArgumentException.class, () -> new IpMessage("1:1:A:18:null"));
		assertThrows(IllegalArgumentException.class, () -> new IpMessage("1:1:A:19:f\u00071"));
		assertThrows(IllegalArgumentException.class, () -> new IpMessage(HEADER + "A:19:invalid"));
		assertThrows(IllegalArgumentException.class, () -> IpMessage.request("B", Collections.emptyList(), capable));
	}

	@Test public void speedExcludesConsentSmoothsBurstsAndDecaysWhenStalled() {
		TransferProgress stats = new TransferProgress();
		stats.start(30_000);
		stats.bytes = 1024;
		assertEquals(4096, stats.sample(30_250));
		assertEquals(2048, stats.sample(30_500));
		stats.bytes = 4096;
		assertEquals(5461, stats.sample(30_750));
		assertEquals(4096, stats.sample(31_000));
		assertEquals(3072, stats.sample(31_250));
		assertEquals(3072, stats.sample(31_500));
		assertEquals(0, stats.sample(31_750));
		assertEquals(2048, stats.average(32_000));
		assertEquals(2, TransferProgress.secondsRemaining(1, 12, 10));
		assertEquals(0, TransferProgress.secondsRemaining(1, 12, 0));
		assertEquals(0, TransferProgress.secondsRemaining(12, 12, 1));
		assertEquals("0 B", TransferProgress.size(0));
		assertEquals(String.format("%.2f MiB", 1.5), TransferProgress.size(1536 * 1024));
		assertTrue(TransferProgress.size(Long.MAX_VALUE).endsWith(" EiB"));
		stats.start(40_000);
		assertEquals(0, stats.sample(40_250));
	}

	@Test public void limitsFileCountsAndBytesWithoutParsingFormattedNumbers() {
		StringBuilder files = new StringBuilder("a\u00070");
		for (int i = 1; i < IpMessage.MAX_FILES; i++) files.append(":a\u00070");
		assertEquals(IpMessage.MAX_FILES, NetReceiveTask.parseFiles(files.toString()).size());
		assertThrows(IllegalArgumentException.class, () -> NetReceiveTask.parseFiles(files + ":extra\u00070"));
		for (java.util.Locale locale : new java.util.Locale[]{java.util.Locale.CHINA, java.util.Locale.GERMANY}) {
			assertEquals("50%", String.format(locale, "%d%%", TransferProgress.percent(1, 2)));
		}
		assertEquals(100, TransferProgress.percent(0, 0));
		assertEquals(-1, TransferProgress.percent(10, -1));
		assertEquals(0, TransferProgress.rate(40, 0));
		assertEquals(80, TransferProgress.rate(40, 500));
	}

	@Test public void incompleteOrNonnumericHeadersAreRejected() {
		for (String packet : new String[]{"", "1:1", "1::name:1", ":1:name:1", "1:1:name:?", "1:1:name:"}) {
			assertThrows(packet, IllegalArgumentException.class, () -> new IpMessage(packet));
		}
	}

	@Test public void incomingPathsAreReducedToSafeFileNames() {
		List<NetReceiveTask.ReceiveFileItem> files = NetReceiveTask.parseFiles(
				"../dir/file.apk\u000712:..\\other\\包.apks\u000734:..\u00070");
		assertEquals("file.apk", files.get(0).getFileName());
		assertEquals("包.apks", files.get(1).getFileName());
		assertEquals("unnamed", files.get(2).getFileName());
	}

	@Test public void rejectsEntireBatchOnIncompleteEntryNegativeSizeOrOverflow() {
		for (String entry : new String[]{"", "missing", "\u00071", "x\u0007", "x\u0007-1", "x\u00071\u00072",
				"x\u00079223372036854775807", "x\u00079223372036854775808"}) {
			assertThrows(entry, IllegalArgumentException.class, () -> NetReceiveTask.parseFiles("ok\u00071:" + entry));
		}
	}
}
