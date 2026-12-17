package com.lrqibazc.apkexport.util;

import android.content.Context;
import com.lrqibazc.apkexport.R;
import java.io.EOFException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;

/** Do not display provider exceptions, paths or network identifiers. */
public final class FailureMessage {
	private FailureMessage() {}

	public static String describe(Context context, Throwable cause) {
		int message = R.string.failure_io;
		for (Throwable ex = cause; ex != null; ex = ex.getCause()) {
			if (ex instanceof SecurityException || String.valueOf(ex.getMessage()).contains("EACCES")) {
				message = R.string.failure_grant;
			} else if (ex instanceof SocketTimeoutException) {
				message = R.string.failure_timeout;
			} else if (ex instanceof InterruptedIOException) {
				message = R.string.operation_canceled;
			} else if (String.valueOf(ex.getMessage()).contains("ENOSPC")) {
				message = R.string.failure_space;
			} else if (ex instanceof EOFException) {
				message = R.string.failure_short;
			}
		}
		return context.getString(message);
	}
}
