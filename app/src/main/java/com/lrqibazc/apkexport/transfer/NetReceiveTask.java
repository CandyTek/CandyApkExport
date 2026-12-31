package com.lrqibazc.apkexport.transfer;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.common.Constants;
import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.util.EnvironmentUtil;
import com.lrqibazc.apkexport.util.FailureMessage;
import com.lrqibazc.apkexport.util.FileNames;
import com.lrqibazc.apkexport.util.OutputUtil;
import com.lrqibazc.apkexport.util.SPUtil;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.lrqibazc.apkexport.transfer.IpMessageConstants.*;

final class NetReceiveTask {
	interface Callback {
		void request(TransferJob job, String destination);
		void receiving(TransferJob job);
		void progress(long bytes, long total, long speed);
		void finished(String errors);
		void interrupted(int reason);
	}

	private final Context context;
	private final UdpThread udp;
	private final Callback callback;
	private final String device;
	private final int port;
	private final ExecutorService executor = Executors.newSingleThreadExecutor();
	private final LinkedHashMap<String, Long> seen = new LinkedHashMap<>();
	private String broadcast = "255.255.255.255";
	private TransferJob current;
	private Destination destination;

	/** Write only into the exact folder shown and authorized for this request. */
	private static final class Destination {
		final String display;
		final String tree;
		final String segment;

		Destination(Context context) {
			display = SPUtil.getDisplayingExportPath(context);
			tree = SPUtil.getIsSaved2ExternalStorage(context) ? SPUtil.getExternalStorageUri(context) : null;
			segment = SPUtil.getSaveSegment(context);
		}

		boolean unchanged(Context context) {
			Destination now = new Destination(context);
			return display.equals(now.display) && java.util.Objects.equals(tree, now.tree)
					&& java.util.Objects.equals(segment, now.segment);
		}

		FileItem reserve(Context context, String name) throws IOException {
			if (!unchanged(context)) throw new SecurityException();
			return tree == null ? IncomingFile.reserve(display, name) : OutputUtil.create(context, tree, segment, name);
		}
	}

	NetReceiveTask(Context context, Callback callback) throws IOException {
		this.context = context.getApplicationContext();
		this.callback = callback;
		device = SPUtil.getDeviceName(context);
		port = SPUtil.getPortNumber(context);
		udp = new UdpThread(this.context, port, this::received);
		udp.start();
		announce();
	}

	void announce() {
		if (current == null) answer(IpMessage.command(MSG_ONLINE_ANSWER, device), broadcast);
	}

	private void answer(IpMessage online, String address) {
		if (!online.isLegacy()) udp.send(online.reply(MSG_BATCH_AVAILABLE, device), address, port);
		udp.send(online, address, port);
	}

	void switchApMode(boolean ap) {
		broadcast = ap ? EnvironmentUtil.getRouterIpAddress(context) : "255.255.255.255";
		announce();
	}

	void close() {
		if (current != null) current.cancel();
		current = null;
		udp.close();
		executor.shutdownNow();
	}

	void received(String ip, int source, IpMessage message) {
		if (source != port) return;
		int command = message.getCommand();
		if (current != null) {
			if (current.matches(message, ip, source) && (command == MSG_SEND_FILE_CANCELED
					|| command == MSG_FILE_TRANSFERRING_INTERRUPT || command == MSG_FILE_TRANSFERRING_ERROR)) {
				interrupt(current, R.string.toast_send_canceled);
			}
			return;
		}
		if (command == MSG_REQUEST_ONLINE_DEVICES) {
			answer(message.reply(MSG_ONLINE_ANSWER, device), ip);
		} else if (command == MSG_SEND_FILE_REQUEST || message.isBatch()) {
			String id = ip + ":" + message.getPackageNumber();
			long now = SystemClock.elapsedRealtime();
			if (seen.containsKey(id) && now - seen.get(id) < 120_000) return;
			if (seen.size() == 128) seen.remove(seen.keySet().iterator().next());
			seen.put(id, now);
			TransferJob job = new TransferJob(message, ip, port);
			current = job;
			destination = new Destination(context);
			job.main.postDelayed(() -> {
				if (current == job && job.worker == null) decline(job, R.string.failure_timeout);
			}, TransferJob.TIMEOUT);
			callback.request(job, destination.display);
		}
	}

	void decline(TransferJob job, int reason) {
		if (job != current || job.canceled) return;
		int command = job.worker == null ? MSG_RECEIVE_FILE_REFUSE : MSG_FILE_TRANSFERRING_INTERRUPT;
		udp.send(job.request.reply(command, device), job.ip, port);
		interrupt(job, reason);
	}

	private void interrupt(TransferJob job, int reason) {
		if (job.canceled) return;
		job.cancel();
		Runnable finished = () -> {
			if (current != job) return;
			current = null;
			callback.interrupted(reason);
		};
		// Wait for cleanup on the single worker before the UI allows a retry of the same name.
		if (job.worker == null) finished.run();
		else executor.execute(() -> job.main.post(finished));
	}

	void accept(TransferJob job) {
		if (job != current || job.worker != null) return;
		if (!destination.unchanged(context)) {
			decline(job, R.string.failure_grant);
			return;
		}
		callback.receiving(job);
		Destination folder = destination;
		job.worker = executor.submit(() -> receive(job, folder));
	}

	private void receive(TransferJob job, Destination folder) {
		StringBuilder errors = new StringBuilder();
		byte[] buffer = new byte[IncomingFile.BUFFER_SIZE];
		boolean legacy = job.request.isLegacy();
		for (int index = 0; index < job.files.size(); index++) {
			try (Socket socket = new Socket()) {
				job.socket = socket;
				job.check();
				socket.setTcpNoDelay(true);
				socket.connect(new InetSocketAddress(job.ip, job.port), TransferJob.TIMEOUT);
				socket.setSoTimeout(TransferJob.TIMEOUT);
				InputStream in = socket.getInputStream();
				if (!legacy) {
					DataOutputStream response = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), 64));
					response.writeUTF(job.request.getPackageNumber());
					response.writeInt(index);
					response.flush();
					if (in.read() != 1) throw new IOException("Missing transfer header");
				}
				job.check();
				if (index == 0) job.startProgress(callback::progress);
				while (true) {
					job.check();
					ReceiveFileItem item = job.files.get(index);
					boolean last = !job.request.isBatch() || index + 1 == job.files.size();
					FileItem target = folder.reserve(context, item.name);
					IncomingFile.receive(in, target, item.length, job::advance, buffer, last);
					if (last) break;
					index++;
				}
				if (!legacy) socket.getOutputStream().write(1);
			} catch (IOException | RuntimeException failure) {
				if (job.canceled) return;
				errors.append(job.files.get(index).name).append(" — ").append(FailureMessage.describe(context, failure));
				for (int i = index + 1; i < job.files.size(); i++) errors.append('\n').append(job.files.get(i).name);
				break;
			}
		}
		job.postResult(errors.length() == 0, () -> {
			if (current != job) return;
			if (errors.length() != 0) udp.send(job.request.reply(MSG_FILE_TRANSFERRING_INTERRUPT, device), job.ip, port);
			current = null;
			job.main.removeCallbacksAndMessages(null);
			context.sendBroadcast(new Intent(Constants.ACTION_REFRESH_AVAILIBLE_STORAGE).setPackage(context.getPackageName()));
			callback.finished(errors.toString());
		});
	}

	static List<ReceiveFileItem> parseFiles(String payload) {
		List<ReceiveFileItem> files = new ArrayList<>();
		long total = 0;
		for (String entry : payload.split(":", IpMessage.MAX_FILES + 1)) {
			int separator = entry.indexOf('\u0007');
			if (separator <= 0 || files.size() >= IpMessage.MAX_FILES) throw new IllegalArgumentException("Invalid list");
			String name = entry.substring(0, separator);
			String digits = entry.substring(separator + 1);
			if (!IpMessage.validText(name) || name.getBytes(StandardCharsets.UTF_8).length > 255
					|| !digits.matches("[0-9]{1,19}")) throw new IllegalArgumentException("Invalid entry");
			long length = Long.parseLong(digits);
			if (length > Long.MAX_VALUE - total) throw new IllegalArgumentException("Invalid file size");
			total += length;
			files.add(new ReceiveFileItem(FileNames.toSafeFileName(name), length));
		}
		return Collections.unmodifiableList(files);
	}

	static final class ReceiveFileItem {
		private final String name;
		private final long length;
		ReceiveFileItem(String name, long length) {
			this.name = name;
			this.length = length;
		}
		String getFileName() { return name; }
		long getLength() { return length; }
	}
}
