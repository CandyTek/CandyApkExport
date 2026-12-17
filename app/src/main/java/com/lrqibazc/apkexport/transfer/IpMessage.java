package com.lrqibazc.apkexport.transfer;

import com.lrqibazc.apkexport.model.FileItem;
import com.lrqibazc.apkexport.util.FileNames;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static com.lrqibazc.apkexport.transfer.IpMessageConstants.*;

public final class IpMessage {
	static final int MAX_FILES = 256;
	static final int MAX_BYTES = 65500;
	private String packageNumber;
	private String deviceName = "MyDevice";
	private int command;
	private String additionalMessage = "null";

	public IpMessage() {
		packageNumber = UUID.randomUUID().toString().replace("-", "");
	}

	public IpMessage(String wire) {
		String[] fields = wire.split(":", 5);
		if (fields.length < 4 || !getVersion().equals(fields[0]) || !fields[1].matches("[0-9a-f]{32}")
				|| !fields[3].matches("[1-7]|17") || wire.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			throw new IllegalArgumentException("Invalid transfer header");
		}
		packageNumber = fields[1];
		setDeviceName(fields[2]);
		command = Integer.parseInt(fields[3]);
		if (fields.length == 5) additionalMessage = fields[4];
		if (command == MSG_SEND_FILE_REQUEST) NetReceiveTask.parseFiles(additionalMessage);
		else if (!"null".equals(additionalMessage)) throw new IllegalArgumentException("Unexpected payload");
	}

	static boolean validText(String text) {
		if (text == null || text.trim().isEmpty() || text.length() > 255) return false;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (Character.isISOControl(c) || Character.getType(c) == Character.FORMAT
					|| c == ':' || c == '\ufffd' || c == '\u2028' || c == '\u2029') return false;
		}
		return true;
	}

	static IpMessage command(int command, String name) {
		IpMessage message = new IpMessage();
		message.setCommand(command);
		if (validText(name)) message.setDeviceName(name);
		return message;
	}

	IpMessage reply(int command, String name) {
		IpMessage message = command(command, name);
		message.packageNumber = packageNumber;
		return message;
	}

	boolean belongsTo(IpMessage request, String ip, int port, String expectedIp, int expectedPort) {
		return port == expectedPort && ip.equals(expectedIp) && packageNumber.equals(request.packageNumber);
	}

	public String getVersion() { return String.valueOf(VERSION); }
	public String getDeviceName() { return deviceName; }
	public void setDeviceName(String name) {
		if (!validText(name)) throw new IllegalArgumentException("Invalid device name");
		deviceName = name;
	}
	public int getCommand() { return command; }
	public void setCommand(int value) { command = value; }
	public String getAdditionalMessage() { return additionalMessage; }
	public void setAdditionalMessage(String value) { additionalMessage = value; }
	public String getPackageNumber() { return packageNumber; }

	public String toProtocolString() {
		return VERSION + ":" + packageNumber + ":" + deviceName + ":" + command + ":" + additionalMessage;
	}

	public static String fileInfoSplit() { return "\u0007"; }

	static IpMessage request(String device, List<FileItem> files) {
		if (files.isEmpty() || files.size() > MAX_FILES) throw new IllegalArgumentException("Invalid file count");
		StringBuilder data = new StringBuilder();
		for (FileItem file : files) {
			String name = file.getName();
			if (!validText(name)) throw new IllegalArgumentException("Invalid file name");
			if (data.length() != 0) data.append(':');
			data.append(FileNames.toSafeFileName(name)).append(fileInfoSplit()).append(file.length());
		}
		IpMessage message = command(MSG_SEND_FILE_REQUEST, device);
		message.setAdditionalMessage(data.toString());
		return new IpMessage(message.toProtocolString());
	}
}
