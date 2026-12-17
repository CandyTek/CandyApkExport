package com.lrqibazc.apkexport.transfer;

import android.app.ProgressDialog;
import android.content.Context;
import android.text.format.Formatter;

import androidx.annotation.NonNull;

import com.lrqibazc.apkexport.R;



public class FileTransferringDialog extends ProgressDialog {


	public FileTransferringDialog(@NonNull Context context, @NonNull String title) {
		super(context);
		setTitle(title);
		setCancelable(false);
		setProgressDrawable(context.getDrawable(R.drawable.progress_circle_custom3));
	}

	void setProgressOfSending(long progress, long total, long speed) {
		int percent = TransferProgress.percent(progress, total);
		String text = Formatter.formatFileSize(getContext(), Math.max(0, progress));
		if (percent >= 0) text += " / " + Formatter.formatFileSize(getContext(), total) + " (" + percent + "%)";
		if (speed > 0) text += "  " + Formatter.formatFileSize(getContext(), speed) + "/s";
		setMessage(text);
	}
}
