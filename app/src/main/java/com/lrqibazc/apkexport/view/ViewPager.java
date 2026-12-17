package com.lrqibazc.apkexport.view;

import com.lrqibazc.apkexport.util.ScreenUtil;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Scroller;

/**
 * 仿Launcher中的WorkSapce，可以左右滑动切换屏幕的类
 *
 * @author Yao.GUET
 * blog: http://blog.csdn.NET/Yao_GUET
 * date: 2011-05-04
 * https://www.cnblogs.com/miai7/archive/2012/05/26/2519254.html
 */
public class ViewPager extends ViewGroup {

	/** 非触摸事件的移动 都靠这个完成，使用插值器，调整速度在delta的 duration 那里 */
	private final Scroller mScroller;
	private VelocityTracker mVelocityTracker;
	private int scrollViewWidth;
	private int childCount;

	private int mCurScreen;
	private final int mDefaultScreen = 0;

	private static final int TOUCH_STATE_REST = 0;
	private static final int TOUCH_STATE_SCROLLING = 1;

	private static final int SNAP_VELOCITY = 800;

	private int mTouchState = TOUCH_STATE_REST;
	private final int mTouchSlop;
	private float mLastMotionX;
	private float mFirstMotionX;
	private float mLastMotionY;
	public ViewPager(Context context,AttributeSet attrs) {
		this(context,attrs,0);
	}
	public ViewPager(Context context,AttributeSet attrs,int defStyle) {
		super(context,attrs,defStyle);
		mScroller = new Scroller(context,new DecelerateInterpolator(1.3f));

		mCurScreen = mDefaultScreen;
		mTouchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
	}
	@Override
	protected void onLayout(boolean changed,int l,int t,int r,int b) {
		if (changed) {
			int childLeft = 0;
			childCount = getChildCount();

			for (int i = 0;i < childCount;i++) {
				final View childView = getChildAt(i);
				if (childView.getVisibility() != View.GONE) {
					final int childWidth = childView.getMeasuredWidth();
					childView.layout(childLeft,0,childLeft + childWidth,childView.getMeasuredHeight());
					childLeft += childWidth;
				}
			}
		}
	}

	@Override
	public void requestLayout() {
		super.requestLayout();
		//
	}

	@Override
	protected void onMeasure(int widthMeasureSpec,int heightMeasureSpec) {
		super.onMeasure(widthMeasureSpec,heightMeasureSpec);
		//调用ViewGroup的方法，测量子view

		final int width = MeasureSpec.getSize(widthMeasureSpec);
		scrollViewWidth = width;
		final int widthMode = MeasureSpec.getMode(widthMeasureSpec);
		if (widthMode != MeasureSpec.EXACTLY) {
			throw new IllegalStateException("ScrollLayout only canmCurScreen run at EXACTLY mode!");
		}

		final int heightMode = MeasureSpec.getMode(heightMeasureSpec);
		if (heightMode != MeasureSpec.EXACTLY) {
			throw new IllegalStateException("ScrollLayout only can run at EXACTLY mode!");
		}

		// The children are given the same width and height as the scrollLayout
		final int count = getChildCount();
		for (int i = 0;i < count;i++) {
			getChildAt(i).measure(widthMeasureSpec,heightMeasureSpec);
		}
		scrollTo(mCurScreen * width,0);
	}

	/**
	 * ██ 恢复到当前页面 ██
	 */
	public void snapToDestination() {
		final int screenWidth = getWidth();
		final int destScreen = (getScrollX() + screenWidth / 2) / screenWidth;
		snapToScreen(destScreen,10000);
	}

	/**
	 * ██ 滚动到目标页面 ██
	 * 这里能调动画的速度，delta乘于多少，越小越快
	 *
	 * @param whichScreen 目标页面
	 */
	public void snapToScreen(int whichScreen,int x) {
		// get the valid layout page
		whichScreen = Math.max(0,Math.min(whichScreen,getChildCount() - 1));
		if (getScrollX() != (whichScreen * getWidth())) {
			final int delta = whichScreen * getWidth() - getScrollX();
			mScroller.startScroll(getScrollX(),0,
					delta,0,ScreenUtil.floatToIntBigZero(Math.abs(delta) * 0.4f * ((4000 / Math.abs(x / 2f)) < 1 ? 0.55f : 1)));
			mCurScreen = whichScreen;
			if (onPageChangedListener != null) {
				onPageChangedListener.onPageChanged(whichScreen);
			}
			invalidate();       // Redraw the layout
		}
	}
	//0.4f *

	public void setToScreen(int whichScreen) {
		whichScreen = Math.max(0,Math.min(whichScreen,getChildCount() - 1));
		mCurScreen = whichScreen;
		scrollTo(whichScreen * getWidth(),0);
	}
	public void setToScreen2(int whichScreen) {
		whichScreen = Math.max(0,Math.min(whichScreen,getChildCount() - 1));
		mCurScreen = whichScreen;
		final int delta = whichScreen * getWidth() - getScrollX();
		mScroller.startScroll(getScrollX(),0,
				delta,0,220);
		//ScreenUtil.floatToIntBigZero(Math.abs(delta) * 0.08f )
		invalidate();       // Redraw the layout
	}

	public int getCurScreen() {
		return mCurScreen;
	}

	@Override
	public void computeScroll() {
		if (mScroller.computeScrollOffset()) {
			scrollTo(mScroller.getCurrX(),mScroller.getCurrY());
			postInvalidate();
		}
	}
	@SuppressLint("ClickableViewAccessibility")
	@Override
	public boolean onTouchEvent(MotionEvent event) {
		if (mVelocityTracker == null) {
			mVelocityTracker = VelocityTracker.obtain();
		}
		mVelocityTracker.addMovement(event);

		final int action = event.getAction();
		final float x = event.getX();
		final float y = event.getY();

		switch (action) {
			case MotionEvent.ACTION_DOWN:
				if (!mScroller.isFinished()) {
					mScroller.abortAnimation();
				}
				mLastMotionX = x;
				break;

			case MotionEvent.ACTION_MOVE:
				int deltaX = (int) (mLastMotionX - x);
				mLastMotionX = x;

				if ((mCurScreen == 0 && deltaX < 0 && getScrollX() <= 0) || (mCurScreen == (childCount - 1) && deltaX > 0 && getScrollX() >= ((childCount - 1) * scrollViewWidth))) {
					scrollBy(ScreenUtil.floatToIntBigZero(deltaX / 3f),0);
				} else {
					scrollBy(deltaX,0);
				}
				break;

			case MotionEvent.ACTION_UP:
				final VelocityTracker velocityTracker = mVelocityTracker;
				velocityTracker.computeCurrentVelocity(1000);
				int velocityX = (int) velocityTracker.getXVelocity();

				if (velocityX > SNAP_VELOCITY && mCurScreen > 0) {
					// Fling enough to move left
					snapToScreen(mCurScreen - 1,velocityX);
				} else if (velocityX < -SNAP_VELOCITY
						&& mCurScreen < getChildCount() - 1) {
					// Fling enough to move right
					snapToScreen(mCurScreen + 1,velocityX);
				} else {
					snapToDestination();
				}
				if (mVelocityTracker != null) {
					mVelocityTracker.recycle();
					mVelocityTracker = null;
				}
				mTouchState = TOUCH_STATE_REST;
				break;
			case MotionEvent.ACTION_CANCEL:
				mTouchState = TOUCH_STATE_REST;
				break;
		}

		return true;
	}
	@Override
	public boolean onInterceptTouchEvent(MotionEvent ev) {
		// TODO Auto-generated method stub

		final int action = ev.getAction();
		if ((action == MotionEvent.ACTION_MOVE) &&
				(mTouchState != TOUCH_STATE_REST)) {
			return true;
		}

		final float x = ev.getX();
		final float y = ev.getY();

		switch (action) {
			case MotionEvent.ACTION_MOVE:
				// 通过计算触摸点的横向偏移量 (xDiff)，来判断是否满足滑动的阈值，后面是一个调整的阈值倍数
				final int xDiff = ScreenUtil.floatToIntBigZero(Math.abs(mLastMotionX - x) * 0.32f);
				if (xDiff > mTouchSlop) {
					mTouchState = TOUCH_STATE_SCROLLING;
				}
				break;

			case MotionEvent.ACTION_DOWN:
				mLastMotionX = x;
				mLastMotionY = y;
				mFirstMotionX = x;
				mTouchState = mScroller.isFinished() ? TOUCH_STATE_REST : TOUCH_STATE_SCROLLING;
				break;

			case MotionEvent.ACTION_CANCEL:
			case MotionEvent.ACTION_UP:
				mTouchState = TOUCH_STATE_REST;
				break;
		}

		return mTouchState != TOUCH_STATE_REST;
	}

	public interface onPageChangedListener {
		void onPageChanged(int page);
	}

	private onPageChangedListener onPageChangedListener;

	public void setOnPageChangeListener(ViewPager.onPageChangedListener onPageChangedListener) {
		this.onPageChangedListener = onPageChangedListener;
	}
}
