package com.lrqibazc.apkexport.view;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ScrollView;

/**
 * 给 ScrollView 增加滚动条
 */
public class FastScrollView extends ScrollView {
	private final Rect mBarRect = new Rect();
	private int mScrollExWidth;
	private int mScrollExHeight;
	private boolean mScrollStart;
	private int dx, dy;
	private int mRightPadding;

	public FastScrollView(Context context) {
		super(context);
		init();
	}

	public FastScrollView(Context context,AttributeSet attrs) {
		super(context,attrs);
		init();
	}

	public FastScrollView(Context context,AttributeSet attrs,int defStyleAttr) {
		super(context,attrs,defStyleAttr);
		init();
	}

	private void init() {
		mScrollExWidth = dip2px(16); //扩展拖动区域宽度，可自行修改
		mScrollExHeight = dip2px(50); //扩展拖动区域高度，可自行修改
	}

	@Override
	public boolean dispatchTouchEvent(MotionEvent ev) {
		switch (ev.getAction() & ev.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				mScrollStart = false;
				if (canScroll()) {
					dx = (int) ev.getX();
					dy = (int) ev.getY();
					float scrollPos = (float) getHeight() / getChildView().getHeight();
					int barHeight = (int) (scrollPos * getHeight());
					mBarRect.left = getWidth() - mRightPadding - getVerticalScrollbarWidth();
					mBarRect.right = getWidth() - mRightPadding;
					mBarRect.top = (int) (getScrollY() * scrollPos);
					mBarRect.bottom = mBarRect.top + barHeight;
					if (dx >= mBarRect.left - mScrollExWidth
							&& dx < mBarRect.right
							&& dy >= mBarRect.top - mScrollExHeight
							&& dy < mBarRect.bottom + mScrollExHeight) {
						mScrollStart = true;
						return true;  // 返回true，阻止触摸事件传递给子控件
					}
				}
				break;
			case MotionEvent.ACTION_MOVE:
				if (mScrollStart) {
					int offsetY = (int) ev.getY() - dy;
					int top = mBarRect.top + offsetY;
					float scrollPos = (float) top / getHeight();
					int scrollY = (int) (scrollPos * getChildView().getHeight());
					if (scrollY < 0) {
						scrollY = 0;
					}
					if (scrollY > getChildView().getHeight() - getHeight()) {
						scrollY = getChildView().getHeight() - getHeight();
					}
					setScrollY(scrollY);
					return true;
				}
				break;
		}
		return super.dispatchTouchEvent(ev);
	}

	private boolean canScroll() {
		View child = getChildView();
		return child != null && child.getHeight() > getHeight();
	}

	private View getChildView() {
		return getChildAt(0);
	}

	private int dip2px(float dpValue) {
		final float scale = getContext().getResources().getDisplayMetrics().density;
		return (int) (dpValue * scale + 0.5f);
	}

	/**
	 * 这里不用view的paddding，用于预留特殊空隙
	 *
	 * @param mRightPadding ww
	 */
	public void setRightPadding(int mRightPadding) {
		this.mRightPadding = mRightPadding;
	}
}
