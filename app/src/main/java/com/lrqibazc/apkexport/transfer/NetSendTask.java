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
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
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
	private final ServerSocket server;
	private final String device;
	private final ExecutorService executor = Executors.newSingleThreadExecutor();
	private final LinkedHashMap<String, DeviceItem> devices = new LinkedHashMap<>();
	private TransferJob current;
	private boolean ap;

	NetSendTask(Context context, Callback callback) throws IOException {
		this.context = context.getApplicationContext();
		this.callback = callback;
		device = SPUtil.getDeviceName(context);
		port = SPUtil.getPortNumber(context);
		server = new ServerSocket(port);
		try {
			server.setSoTimeout(500);
			udp = new UdpThread(port, this::received);
		} catch (IOException | RuntimeException failed) {
			server.close();
			throw failed;
		}
		udp.start();
		discover();
	}

	void discover() {
		if (current != null) return;
		devices.clear();
		udp.send(IpMessage.command(MSG_REQUEST_ONLINE_DEVICES, device),
				ap ? "192.168.43.255" : "255.255.255.255", port);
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
			request = IpMessage.request(device, files);
		} catch (IllegalArgumentException | SecurityException invalid) {
			callback.finished(context.getString(R.string.info_udp_too_long));
			return;
		}
		TransferJob job = new TransferJob(request, target, port);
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

	private void received(String ip, int source, IpMessage message) {
		if (source != port) return;
		int command = message.getCommand();
		if (command == MSG_ONLINE_ANSWER || command == MSG_OFFLINE) {
			if (command == MSG_OFFLINE) devices.remove(ip);
			else devices.put(ip, new DeviceItem(message.getDeviceName(), ip));
			callback.devices(new ArrayList<>(devices.values()));
		} else if (current != null && current.matches(message, ip, source)) {
			if (command == MSG_RECEIVE_FILE_REFUSE || command == MSG_FILE_TRANSFERRING_INTERRUPT) {
				complete(current, context.getString(command == MSG_RECEIVE_FILE_REFUSE
						? R.string.toast_receive_refuse : R.string.toast_receive_interrupt));
			}
		}
	}

	void stop(TransferJob job, int reason) {
		if (current != job) return;
		udp.send(job.request.reply(MSG_FILE_TRANSFERRING_INTERRUPT, device), job.ip, port);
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
		try {
			server.close();
		} catch (IOException alreadyClosed) {
			// No further accepts will be scheduled.
		}
	}

	private void sendFiles(TransferJob job, List<FileItem> files) {
		byte[] buffer = new byte[64 * 1024];
		for (int index = 0; index < files.size(); index++) {
			NetReceiveTask.ReceiveFileItem item = job.files.get(index);
			try (Socket socket = awaitAcceptance(job, index);
					InputStream in = files.get(index).getInputStream()) {
				if (in == null) throw new IOException("Missing input");
				job.check();
				if (index == 0) job.post(() -> callback.started(job));
				OutputStream out = socket.getOutputStream();
				out.write(1);
				long remaining = item.getLength();
				int count;
				while ((count = in.read(buffer)) != -1) {
					job.check();
					if (count > remaining) throw new IOException("Source grew");
					out.write(buffer, 0, count);
					remaining -= count;
					job.lastActivity = SystemClock.elapsedRealtime();
					if (job.progress.advance(count, job.total)) {
						long bytes = job.progress.bytes, speed = job.progress.speed;
						job.post(() -> callback.progress(bytes, job.total, speed));
					}
				}
				if (remaining != 0) throw new java.io.EOFException();
				socket.shutdownOutput();
				if (socket.getInputStream().read() != 1) throw new IOException("Destination did not confirm");
			} catch (IOException | RuntimeException failure) {
				String reason = item.getFileName() + " — " + FailureMessage.describe(context, failure);
				job.post(() -> complete(job, reason));
				return;
			}
		}
		job.post(() -> complete(job, ""));
	}

	private Socket awaitAcceptance(TransferJob job, int index) throws IOException {
		job.lastActivity = SystemClock.elapsedRealtime();
		while (SystemClock.elapsedRealtime() - job.lastActivity < TransferJob.TIMEOUT + 1000) {
			job.check();
			Socket socket;
			try {
				socket = server.accept();
			} catch (SocketTimeoutException polling) {
				continue;
			}
			job.socket = socket;
			boolean accepted = false;
			try {
				job.check();
				if (!job.ip.equals(socket.getInetAddress().getHostAddress())) continue;
				socket.setSoTimeout(2000);
				DataInputStream in = new DataInputStream(socket.getInputStream());
				if (!job.request.getPackageNumber().equals(in.readUTF()) || in.readInt() != index) continue;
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
