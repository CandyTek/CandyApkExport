package com.lrqibazc.apkexport.transfer;

import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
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

	UdpThread(int port, Callback callback) throws SocketException {
		socket = new DatagramSocket(port);
		this.callback = callback;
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
			try {
				byte[] data = message.toProtocolString().getBytes(StandardCharsets.UTF_8);
				socket.send(new DatagramPacket(data, data.length, InetAddress.getByName(target), port));
			} catch (IOException unavailable) {
				// Discovery retries periodically. A missing transfer reply expires on both peers.
			}
		});
	}

	void close() {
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
