package com.lrqibazc.apkexport.transfer;

import android.content.Context;
import android.os.SystemClock;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.model.DeviceItem;
import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.util.FailureMessage;
import com.lrqibazc.apkexport.util.SPUtil;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.channels.ServerSocketChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.lrqibazc.apkexport.transfer.IpMessageConstants.*;

final class NetSendTask {
	interface Callback {
		void devices(List<DeviceItem> devices);
		void waiting(TransferJob job);
		void started(TransferJob job);
		void progress(long bytes, long total, long speed);
		void finished(String error);
	}

	private final Context context;
	private final Callback callback;
	private final int port;
	private final UdpThread udp;
	private final String device;
	private final ExecutorService executor = Executors.newSingleThreadExecutor();
	private final LinkedHashMap<String, IpMessage> devices = new LinkedHashMap<>();
	private TransferJob current;
	private boolean ap;

	NetSendTask(Context context, Callback callback) throws IOException {
		this.context = context.getApplicationContext();
		this.callback = callback;
		device = SPUtil.getDeviceName(context);
		port = SPUtil.getPortNumber(context);
		udp = new UdpThread(this.context, port, this::received);
		udp.start();
		discover();
	}

	void discover() {
		if (current != null) return;
		devices.clear();
		discover(ap ? "192.168.43.255" : "255.255.255.255");
	}

	void discover(String ip) {
		// The original app accepts discovery from either version and replies with its own version.
		udp.send(IpMessage.command(MSG_REQUEST_ONLINE_DEVICES, device), ip, port);
	}

	void setApMode(boolean enabled) {
		ap = enabled;
		discover();
	}

	void send(List<FileItem> input, String target) {
		if (current != null) return;
		List<FileItem> files = new ArrayList<>(input);
		IpMessage request;
		try {
			request = IpMessage.request(device, files, devices.get(target));
		} catch (IllegalArgumentException | SecurityException invalid) {
			callback.finished(context.getString(R.string.info_udp_too_long));
			return;
		}
		TransferJob job = new TransferJob(request, target, port);
		try {
			// A v1 client sends no token. Never accept connections queued before the user chose a peer.
			job.server = ServerSocketChannel.open().socket();
			job.server.setReuseAddress(true);
			job.server.bind(new InetSocketAddress(port));
			job.server.setSoTimeout(500);
		} catch (IOException | SecurityException busy) {
			job.cancel();
			callback.finished(context.getString(R.string.port_busy));
			return;
		}
		current = job;
		callback.waiting(job);
		udp.send(request, target, port);
		job.worker = executor.submit(() -> sendFiles(job, files));
		// A socket read timeout does not bound a blocked write.
		job.main.postDelayed(new Runnable() {
			@Override public void run() {
				if (job != current) return;
				if (SystemClock.elapsedRealtime() - job.lastActivity > TransferJob.TIMEOUT + 2000) {
					stop(job, R.string.failure_timeout);
				} else job.main.postDelayed(this, 1000);
			}
		}, 1000);
	}

	void received(String ip, int source, IpMessage message) {
		if (source != port) return;
		int command = message.getCommand();
		if (command == MSG_ONLINE_ANSWER || command == MSG_BATCH_AVAILABLE || command == MSG_OFFLINE) {
			IpMessage previous = devices.get(ip);
			if (command == MSG_OFFLINE) {
				if (devices.remove(ip) == null) return;
			} else {
				// Keep the richer of the two replies even if UDP delivers them in reverse order.
				if (previous != null && previous.getCommand() == MSG_BATCH_AVAILABLE
						&& previous.getPackageNumber().equals(message.getPackageNumber())) return;
				devices.put(ip, message);
				if (previous != null && previous.getDeviceName().equals(message.getDeviceName())) return;
			}
			List<DeviceItem> online = new ArrayList<>(devices.size());
			for (String address : devices.keySet()) {
				online.add(new DeviceItem(devices.get(address).getDeviceName(), address));
			}
			callback.devices(online);
		} else if (current != null && current.matches(message, ip, source)) {
			if (command == MSG_RECEIVE_FILE_REFUSE || command == MSG_FILE_TRANSFERRING_INTERRUPT
					|| command == MSG_FILE_TRANSFERRING_ERROR) {
				complete(current, context.getString(command == MSG_RECEIVE_FILE_REFUSE
						? R.string.toast_receive_refuse : R.string.toast_receive_interrupt));
			}
		}
	}

	void stop(TransferJob job, int reason) {
		if (current != job) return;
		int command = job.progressStarted() ? MSG_FILE_TRANSFERRING_INTERRUPT : MSG_SEND_FILE_CANCELED;
		udp.send(job.request.reply(command, device), job.ip, port);
		complete(job, context.getString(reason));
	}

	private void complete(TransferJob job, String error) {
		if (current != job) return;
		current = null;
		job.cancel();
		callback.finished(error);
	}

	void close() {
		if (current != null) current.cancel();
		current = null;
		udp.close();
		executor.shutdownNow();
	}

	private void sendFiles(TransferJob job, List<FileItem> files) {
		OutgoingFile sender = new OutgoingFile();
		boolean legacy = job.request.isLegacy();
		for (int index = 0; index < files.size(); index++) {
			try (Socket socket = awaitAcceptance(job, index)) {
				job.check();
				if (!legacy) socket.getOutputStream().write(1);
				if (index == 0) {
					job.post(() -> callback.started(job));
					job.startProgress(callback::progress);
				}
				// Only a receiver that advertised batching can consume consecutive lengths on one socket.
				while (true) {
					FileItem source = files.get(index);
					job.check();
					try (InputStream in = source.getInputStream()) {
						if (in == null) throw new IOException("Missing input");
						sender.send(socket, in, source.isFileInstance(), job.files.get(index).getLength(), job::advance);
					}
					if (!job.request.isBatch() || index + 1 == files.size()) break;
					index++;
				}
				socket.shutdownOutput();
				if (!legacy && socket.getInputStream().read() != 1) throw new IOException("Destination did not confirm");
			} catch (IOException | RuntimeException failure) {
				String reason = job.files.get(index).getFileName() + " — " + FailureMessage.describe(context, failure);
				job.post(() -> {
					if (legacy) udp.send(job.request.reply(MSG_FILE_TRANSFERRING_ERROR, device), job.ip, port);
					complete(job, reason);
				});
				return;
			}
		}
		job.postResult(true, () -> complete(job, ""));
	}

	private Socket awaitAcceptance(TransferJob job, int index) throws IOException {
		job.lastActivity = SystemClock.elapsedRealtime();
		while (SystemClock.elapsedRealtime() - job.lastActivity < TransferJob.TIMEOUT + 1000) {
			job.check();
			Socket socket;
			try {
				socket = job.server.accept();
			} catch (SocketTimeoutException polling) {
				continue;
			}
			job.socket = socket;
			boolean accepted = false;
			try {
				job.check();
				if (!job.ip.equals(socket.getInetAddress().getHostAddress())) continue;
				socket.setTcpNoDelay(true);
				if (!job.request.isLegacy()) {
					socket.setSoTimeout(2000);
					DataInputStream in = new DataInputStream(socket.getInputStream());
					if (!job.request.getPackageNumber().equals(in.readUTF()) || in.readInt() != index) continue;
				}
				socket.setSoTimeout(TransferJob.TIMEOUT);
				job.lastActivity = SystemClock.elapsedRealtime();
				accepted = true;
				return socket;
			} catch (IOException incomplete) {
				job.check();
			} finally {
				if (!accepted) socket.close();
			}
		}
		throw new SocketTimeoutException();
	}
}
