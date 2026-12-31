package com.lrqibazc.apkexport.transfer;

import android.app.AlertDialog;
import android.content.Context;
import android.text.format.DateUtils;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.DialogTransferProgressBinding;

final class FileTransferringDialog extends AlertDialog {
	private final DialogTransferProgressBinding binding;
	private long speed;

	FileTransferringDialog(Context context, String title) {
		super(context);
		setTitle(title);
		setCancelable(false);
		binding = DialogTransferProgressBinding.inflate(getLayoutInflater());
		setView(binding.getRoot());
	}

	void setProgressOfSending(long bytes, long total, long speed) {
		this.speed = speed;
		Context context = getContext();
		int percent = TransferProgress.percent(bytes, total);
		binding.transferBar.setProgress(percent);
		binding.percentage.setText(context.getString(R.string.transfer_percent, percent));
		binding.transferred.setText(context.getString(R.string.transfer_size,
				TransferProgress.size(bytes), TransferProgress.size(total)));
		binding.speed.setText(rate());
		long seconds = TransferProgress.secondsRemaining(bytes, total, speed);
		if (seconds > 0) {
			binding.remaining.setText(context.getString(R.string.transfer_remaining, DateUtils.formatElapsedTime(seconds)));
		} else {
			binding.remaining.setText(bytes == total ? R.string.transfer_finishing : R.string.transfer_measuring);
		}
	}

	private String rate() {
		return getContext().getString(R.string.transfer_speed, TransferProgress.size(speed));
	}

	String completion(String message) {
		return speed > 0 ? getContext().getString(R.string.transfer_complete, message, rate()) : message;
	}
}
