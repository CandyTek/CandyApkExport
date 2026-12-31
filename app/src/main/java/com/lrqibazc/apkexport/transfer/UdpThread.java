package com.lrqibazc.apkexport.transfer;

import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** One listener per screen. Only the main thread changes transfer state. */
final class UdpThread extends Thread {
	interface Callback {
		void received(String ip, int port, IpMessage message);
	}

	private final Handler handler = new Handler(Looper.getMainLooper());
	private final ExecutorService writer = Executors.newSingleThreadExecutor();
	private final DatagramSocket socket;
	private final Callback callback;
	private WifiManager.MulticastLock wifiLock;

	UdpThread(Context context, int port, Callback callback) throws SocketException {
		socket = new DatagramSocket(port);
		this.callback = callback;
		try {
			socket.setBroadcast(true);
			WifiManager wifi = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
			if (wifi != null) {
				wifiLock = wifi.createMulticastLock("ApkExport:discovery");
				wifiLock.setReferenceCounted(false);
				wifiLock.acquire();
			}
		} catch (SecurityException | SocketException unavailable) {
			// Direct IP replies still work on devices without Wi-Fi broadcast support.
		}
	}

	@Override public void run() {
		DatagramPacket packet = new DatagramPacket(new byte[IpMessage.MAX_BYTES + 1], IpMessage.MAX_BYTES + 1);
		while (!socket.isClosed()) {
			try {
				IpMessage message = receiveMessage(socket, packet);
				String ip = packet.getAddress().getHostAddress();
				int port = packet.getPort();
				handler.post(() -> {
					if (!socket.isClosed()) callback.received(ip, port, message);
				});
			} catch (IOException stopped) {
				if (socket.isClosed()) return;
			}
		}
	}

	static IpMessage receiveMessage(DatagramSocket socket, DatagramPacket packet) throws IOException {
		while (true) {
			packet.setLength(packet.getData().length - packet.getOffset());
			socket.receive(packet);
			try {
				return new IpMessage(new String(packet.getData(), packet.getOffset(), packet.getLength(),
						StandardCharsets.UTF_8));
			} catch (IllegalArgumentException invalidMessage) {
				// Keep listening after a malformed or unrelated datagram.
			}
		}
	}

	void send(IpMessage message, String target, int port) {
		if (socket.isClosed() || target == null) return;
		writer.execute(() -> {
			byte[] data = message.toProtocolString().getBytes(StandardCharsets.UTF_8);
			Set<String> addresses = new HashSet<>();
			addresses.add(target);
			if ("255.255.255.255".equals(target)) addLocalBroadcasts(addresses);
			for (String address : addresses) {
				try {
					socket.send(new DatagramPacket(data, data.length, InetAddress.getByName(address), port));
				} catch (IOException unavailable) {
					// Discovery retries periodically. A missing transfer reply expires on both peers.
				}
			}
		});
	}

	private static void addLocalBroadcasts(Set<String> addresses) {
		try {
			Enumeration<NetworkInterface> networks = NetworkInterface.getNetworkInterfaces();
			while (networks != null && networks.hasMoreElements()) {
				NetworkInterface network = networks.nextElement();
				if (!network.isUp() || network.isLoopback() || network.isPointToPoint()) continue;
				for (InterfaceAddress a : network.getInterfaceAddresses()) {
					if (a.getBroadcast() != null && a.getAddress().isSiteLocalAddress()) {
						addresses.add(a.getBroadcast().getHostAddress());
					}
				}
			}
		} catch (SocketException | SecurityException unavailable) {
			// Retain the limited broadcast address.
		}
	}

	void close() {
		if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
		socket.close();
		writer.shutdownNow();
		// Android may keep the port bound while a native receive or send is unwinding.
		// Bound the entire wait because the screen also calls close() from onDestroy.
		long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(100);
		try {
			if (Thread.currentThread() != this) join(100);
			writer.awaitTermination(Math.max(0L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
		} catch (InterruptedException stopped) {
			Thread.currentThread().interrupt();
		} finally {
			handler.removeCallbacksAndMessages(null);
		}
	}
}
