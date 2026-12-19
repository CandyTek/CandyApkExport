package com.lrqibazc.apkexport.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;

import com.lrqibazc.apkexport.R;

/** A range of installed SDK levels. Values, rather than pixel positions, survive remeasurement. */
public final class DoubleSeekBar extends View {
	public interface Listener {
		void changed(int low, int high, boolean committed);
	}

	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Drawable thumb;
	private final float density;
	private final int slop;
	private final int activeColor, inactiveColor;
	private int[] levels = {0};
	private int low, high, originalLow, originalHigh;
	private boolean upper, dragging, touching;
	private float downX;
	private Listener listener;

	public DoubleSeekBar(Context context, AttributeSet attrs) {
		super(context, attrs);
		density = getResources().getDisplayMetrics().density;
		slop = ViewConfiguration.get(context).getScaledTouchSlop();
		activeColor = getResources().getColor(R.color.sortGreenDark);
		inactiveColor = getResources().getColor(R.color.sortGreen);
		thumb = context.getDrawable(R.drawable.my_seekbar_thumb2).mutate();
		paint.setStrokeCap(Paint.Cap.ROUND);
		setFocusable(true);
		setClickable(true);
		describeRange();
	}

	public void setLevels(int[] values, Listener listener) {
		if (values.length == 0) throw new IllegalArgumentException("Empty SDK range");
		levels = values.clone();
		this.listener = listener;
		setEnabled(levels.length > 1);
		reset();
	}

	public void reset() {
		low = 0;
		high = levels.length - 1;
		upper = dragging = touching = false;
		notifyRange(true);
	}

	private float inset() {
		return Math.min(getWidth() / 2f, 20 * density);
	}

	private float x(int index) {
		if (levels.length == 1) return getWidth() / 2f;
		return inset() + (getWidth() - 2 * inset()) * index / (levels.length - 1);
	}

	@Override protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);
		float y = getHeight() / 2f;
		paint.setStrokeWidth(4 * density);
		paint.setColor(inactiveColor);
		canvas.drawLine(inset(), y, getWidth() - inset(), y, paint);
		paint.setColor(activeColor);
		canvas.drawLine(x(low), y, x(high), y, paint);
		if (hasFocus() || dragging) {
			paint.setColor(inactiveColor);
			canvas.drawCircle(x(upper ? high : low), y, 19 * density, paint);
		}
		drawThumb(canvas, x(low), y);
		if (high != low) drawThumb(canvas, x(high), y);
	}

	private void drawThumb(Canvas canvas, float x, float y) {
		int radius = Math.round(11 * density);
		thumb.setBounds(Math.round(x) - radius, Math.round(y) - radius,
				Math.round(x) + radius, Math.round(y) + radius);
		thumb.draw(canvas);
	}

	@Override public boolean onTouchEvent(MotionEvent event) {
		if (!isEnabled()) return false;
		float pos = event.getX();
		switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				touching = true;
				originalLow = low;
				originalHigh = high;
				downX = pos;
				dragging = false;
				upper = pos > (x(low) + x(high)) / 2f;
				break;
			case MotionEvent.ACTION_MOVE:
				if (!dragging && Math.abs(pos - downX) <= slop) break;
				if (!dragging && originalLow == originalHigh) upper = pos > downX;
				dragging = true;
				if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
				moveTo(pos, false);
				break;
			case MotionEvent.ACTION_UP:
				moveTo(pos, true);
				if (!dragging) performClick();
				dragging = touching = false;
				break;
			case MotionEvent.ACTION_CANCEL:
				low = originalLow;
				high = originalHigh;
				dragging = touching = false;
				notifyRange(false);
				break;
			default:
				break;
		}
		return true;
	}

	private void moveTo(float pos, boolean committed) {
		float fraction = (pos - inset()) / Math.max(1f, getWidth() - 2 * inset());
		select(Math.round(fraction * (levels.length - 1)), committed);
	}

	private void select(int index, boolean committed) {
		if (upper) high = Math.max(low, Math.min(index, levels.length - 1));
		else low = Math.max(0, Math.min(index, high));
		notifyRange(committed);
	}

	private void notifyRange(boolean committed) {
		describeRange();
		invalidate();
		if (listener != null) listener.changed(levels[low], levels[high], committed);
	}

	private void describeRange() {
		setContentDescription(getContext().getString(upper ? R.string.range_upper : R.string.range_lower,
				levels[low], levels[high]));
	}

	@Override public boolean performClick() {
		super.performClick();
		// A touch already chose its nearest thumb. Keyboard and accessibility activation toggle it.
		if (!touching) upper = !upper;
		describeRange();
		invalidate();
		return true;
	}

	private boolean adjust(int amount) {
		if (!isEnabled()) return false;
		select((upper ? high : low) + amount, true);
		return true;
	}

	@Override public boolean onKeyDown(int keyCode, KeyEvent event) {
		if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) return adjust(-1);
		if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) return adjust(1);
		return super.onKeyDown(keyCode, event);
	}

	@Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
		super.onInitializeAccessibilityNodeInfo(info);
		info.setClassName(SeekBar.class.getName());
		info.setScrollable(isEnabled());
		if (isEnabled()) {
			info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,
					levels[0], levels[levels.length - 1], levels[upper ? high : low]));
			info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
			info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
		}
	}

	@Override public boolean performAccessibilityAction(int action, Bundle args) {
		if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return adjust(1);
		if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return adjust(-1);
		return super.performAccessibilityAction(action, args);
	}
}
