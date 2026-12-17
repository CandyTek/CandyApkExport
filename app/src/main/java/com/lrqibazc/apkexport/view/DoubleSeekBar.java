package com.lrqibazc.apkexport.view;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.lrqibazc.apkexport.R;

/**
 * 双向滑动条
 */
public class DoubleSeekBar extends View {
	/**
	 * 背景线条（进度条）的宽度
	 */
	private int bgLineWidth;
	/**
	 * 线条（进度条）的宽度
	 */
	private int lineWidth;
	/**
	 * 线条（进度条）的长度
	 */
	private int lineLength = 400;
	/**
	 * 字所在的高度 100$
	 */
	private int textHeight;
	/**
	 * 游标 图片宽度
	 */
	private int imageWidth;
	/**
	 * 游标 图片高度
	 */
	private int imageHeight;
	/**
	 * 是否有刻度线
	 */
	private boolean hasRule;
	/**
	 * 左边的游标是否在动
	 */
	private boolean isLowerMoving;
	/**
	 * 右边的游标是否在动
	 */
	private boolean isUpperMoving;
	/**
	 * 字的大小 100$
	 */
	private int textSize;
	/**
	 * 是否显示文字
	 */
	private boolean isShowText;
	/**
	 * 字的颜色 100$
	 */
	private int textColor;
	/**
	 * 两个游标内部 线（进度条）的颜色
	 */
	private int inColor = Color.BLUE;
	/**
	 * 两个游标外部 线（进度条）的颜色
	 */
	private int outColor = Color.BLUE;
	/**
	 * 刻度的颜色
	 */
	private int ruleColor = Color.BLUE;
	/**
	 * 刻度上边的字 的颜色
	 */
	private int ruleTextColor = Color.BLUE;
	/**
	 * 左边图标的图片
	 */
	private Bitmap bitmapLow;
	/**
	 * 右边图标 的图片
	 */
	private Bitmap bitmapBig;
	/**
	 * 左边图标所在X轴的位置
	 */
	private int slideLowX;
	/**
	 * 右边图标所在X轴的位置
	 */
	private int slideBigX;
	/**
	 * 图标（游标） 高度
	 */
	private int bitmapHeight;
	/**
	 * 图标（游标） 宽度
	 */
	private int bitmapWidth;
	/**
	 * 加一些padding 大小酌情考虑 为了我们的自定义view可以显示完整
	 */
	private final int paddingLeft = 60;
	private final int paddingRight = 60;
	private int paddingTop = 150;
	private final int paddingBottom = 60;
	/**
	 * 线（进度条） 开始的位置
	 */
	private int lineStart = paddingLeft;
	/**
	 * 线的Y轴位置
	 */
	private int lineY;
	/**
	 * 线（进度条）的结束位置
	 */
	private int lineEnd = lineLength + paddingLeft;
	/**
	 * 选择器的最大值
	 */
	private int bigValue = 100;
	/**
	 * 选择器的最小值
	 */
	private int smallValue = 0;
	/**
	 * 选择器的当前最小值
	 */
	private float smallRange;
	/**
	 * 选择器的当前最大值
	 */
	private float bigRange;
	private static final Paint paint = new Paint();
	/**
	 * 单位 元
	 */
	private String unit = " ";
	/**
	 * 单位份数
	 */
	private int equal = 20;
	/**
	 * 刻度单位 $
	 */
	private String ruleUnit = " ";
	/**
	 * 刻度上边文字的size
	 */
	private int ruleTextSize = 20;
	/**
	 * 刻度线的高度
	 */
	private int ruleLineHeight = 20;
	private Paint linePaint;
	private Paint bitmapPaint;
	private Paint textPaint;
	private float bmpHalfOfHeight;
	private float bmpHalfOfWidth;

	public DoubleSeekBar(Context context) {
		this(context, null);
	}

	public DoubleSeekBar(Context context, @Nullable AttributeSet attrs) {
		this(context, attrs, 0);
	}

	public DoubleSeekBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		TypedArray typedArray = context.getTheme().obtainStyledAttributes(attrs, R.styleable.DoubleSlideSeekBar, defStyleAttr, 0);
		int size = typedArray.getIndexCount();
		// 这里是初始化控件的各种参数，获取用户xml设置的 参数
		for (int i = 0; i < size; i++) {
			int type = typedArray.getIndex(i);
			if (type == R.styleable.DoubleSlideSeekBar_inColor) {
				inColor = typedArray.getColor(type, Color.BLACK);
			} else if (type == R.styleable.DoubleSlideSeekBar_bgLineHeight) {
				bgLineWidth = (int) typedArray.getDimension(type, dip2px(getContext(), 10));
			} else if (type == R.styleable.DoubleSlideSeekBar_lineHeight) {
				lineWidth = (int) typedArray.getDimension(type, dip2px(getContext(), 10));
			} else if (type == R.styleable.DoubleSlideSeekBar_outColor) {
				outColor = typedArray.getColor(type, Color.YELLOW);
			} else if (type == R.styleable.DoubleSlideSeekBar_textColor) {
				textColor = typedArray.getColor(type, Color.BLUE);
			} else if (type == R.styleable.DoubleSlideSeekBar_textSize) {
				textSize = typedArray.getDimensionPixelSize(type, (int) TypedValue.applyDimension(
						TypedValue.COMPLEX_UNIT_SP, 16, getResources().getDisplayMetrics()));
			} else if (type == R.styleable.DoubleSlideSeekBar_isShowText) {
				isShowText = typedArray.getBoolean(type, false);
			} else if (type == R.styleable.DoubleSlideSeekBar_imageLow) {
				bitmapLow = BitmapFactory.decodeResource(getResources(), typedArray.getResourceId(type, 0));
			} else if (type == R.styleable.DoubleSlideSeekBar_imageBig) {
				bitmapBig = BitmapFactory.decodeResource(getResources(), typedArray.getResourceId(type, 0));
			} else if (type == R.styleable.DoubleSlideSeekBar_imageheight) {
				imageHeight = (int) typedArray.getDimension(type, dip2px(getContext(), 20));
			} else if (type == R.styleable.DoubleSlideSeekBar_imagewidth) {
				imageWidth = (int) typedArray.getDimension(type, dip2px(getContext(), 20));
			} else if (type == R.styleable.DoubleSlideSeekBar_hasRule) {
				hasRule = typedArray.getBoolean(type, false);
			} else if (type == R.styleable.DoubleSlideSeekBar_ruleColor) {
				ruleColor = typedArray.getColor(type, Color.BLUE);
			} else if (type == R.styleable.DoubleSlideSeekBar_ruleTextColor) {
				ruleTextColor = typedArray.getColor(type, Color.BLUE);
			} else if (type == R.styleable.DoubleSlideSeekBar_unit) {
				unit = typedArray.getString(type);
			} else if (type == R.styleable.DoubleSlideSeekBar_equal) {
				equal = typedArray.getInt(type, 10);
			} else if (type == R.styleable.DoubleSlideSeekBar_ruleUnit) {
				ruleUnit = typedArray.getString(type);
			} else if (type == R.styleable.DoubleSlideSeekBar_ruleTextSize) {
				ruleTextSize = typedArray.getDimensionPixelSize(type, (int) TypedValue.applyDimension(
						TypedValue.COMPLEX_UNIT_SP, 16, getResources().getDisplayMetrics()));
			} else if (type == R.styleable.DoubleSlideSeekBar_ruleLineHeight) {
				ruleLineHeight = (int) typedArray.getDimension(type, dip2px(getContext(), 10));
			} else if (type == R.styleable.DoubleSlideSeekBar_bigValue) {
				bigValue = typedArray.getInteger(type, 100);
			} else if (type == R.styleable.DoubleSlideSeekBar_smallValue) {
				smallValue = typedArray.getInteger(type, 100);
			}
		}
		typedArray.recycle();
		init();
	}

	private boolean editUpper;

	private void init() {
		setFocusable(true);
		setClickable(true);
		// 游标的默认图
		if (bitmapLow == null) {
			bitmapLow = BitmapFactory.decodeResource(getResources(), R.drawable.my_seekbar_thumb2);
		}
		if (bitmapBig == null) {
			bitmapBig = BitmapFactory.decodeResource(getResources(), R.drawable.my_seekbar_thumb2);
		}
		// 游标图片的真实高度 之后通过缩放比例可以把图片设置成想要的大小
		bitmapHeight = bitmapLow.getHeight();
		bitmapWidth = bitmapLow.getWidth();
		bmpHalfOfHeight = bitmapHeight / 2f;
		bmpHalfOfWidth = bitmapWidth / 2f;
		// 设置想要的大小
		int newWidth = imageWidth;
		int newHeight = imageHeight;
		// 计算缩放比例
		float scaleWidth = ((float) newWidth) / bitmapWidth;
		float scaleHeight = ((float) newHeight) / bitmapHeight;
		Matrix matrix = new Matrix();
		matrix.postScale(scaleWidth, scaleHeight);
		// 缩放图片
		bitmapLow = Bitmap.createBitmap(bitmapLow, 0, 0, bitmapWidth, bitmapHeight, matrix, true);
		bitmapBig = Bitmap.createBitmap(bitmapBig, 0, 0, bitmapWidth, bitmapHeight, matrix, true);
		// 重新获取游标图片的宽高
		bitmapHeight = bitmapLow.getHeight();
		bitmapWidth = bitmapLow.getWidth();
		bmpHalfOfHeight = bitmapHeight / 2f;
		bmpHalfOfWidth = bitmapWidth / 2f;
		// 初始化两个游标的位置
		slideLowX = lineStart;
		slideBigX = lineEnd;
		smallRange = smallValue;
		bigRange = bigValue;
		describeRange();
		if (hasRule) {
			//有刻度时 paddingTop 要加上（text高度）和（刻度线高度加刻度线上边文字的高度和） 之间的最大值
			paddingTop = paddingTop + Math.max(textSize, ruleLineHeight + ruleTextSize);
		} else {
			//没有刻度时 paddingTop 加上 text的高度
			paddingTop = paddingTop + textSize;
		}
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		int width = getMyMeasureWidth(widthMeasureSpec);
		int height = getMyMeasureHeight(heightMeasureSpec);
		setMeasuredDimension(width, height);
	}

	private int getMyMeasureHeight(int heightMeasureSpec) {
		int mode = MeasureSpec.getMode(heightMeasureSpec);
		int size = MeasureSpec.getSize(heightMeasureSpec);
		if (!isShowText){
			paddingTop = 0;
		}
		if (mode == MeasureSpec.EXACTLY) {
			// matchparent 或者 固定大小 view最小应为 paddingBottom + paddingTop + bitmapHeight + 10 否则显示不全
			size = Math.max(size, paddingBottom + paddingTop + bitmapHeight + 10);
		} else {
			//wrap content
			int height = paddingBottom + paddingTop + bitmapHeight + 10;
			size = Math.min(size, height);
		}
		return size;
	}

	private int getMyMeasureWidth(int widthMeasureSpec) {
		int mode = MeasureSpec.getMode(widthMeasureSpec);
		int size = MeasureSpec.getSize(widthMeasureSpec);
		if (mode == MeasureSpec.EXACTLY) {
			size = Math.max(size, paddingLeft + paddingRight + bitmapWidth * 2);
		} else {
			//wrap content
			int width = paddingLeft + paddingRight + bitmapWidth * 2;
			size = Math.min(size, width);
		}
		// match parent 或者 固定大小 此时可以获取线（进度条）的长度
		lineLength = size - paddingLeft - paddingRight - bitmapWidth;
		//线（进度条）的结束位置
		lineEnd = lineLength + paddingLeft + bitmapWidth / 2;
		//线（进度条）的开始位置
		lineStart = paddingLeft + bitmapWidth / 2;
		//初始化 游标位置
		slideBigX = lineEnd;
		slideLowX = lineStart;
		return size;
	}

	@Override
	protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);
		// Y轴 坐标
		lineY = getHeight()/2;

// //是否画刻度
		linePaint = paint;
		//画内部线
		linePaint.setAntiAlias(true);
		linePaint.setStrokeWidth(lineWidth);
		linePaint.setColor(inColor);
		linePaint.setStrokeCap(Paint.Cap.ROUND);
		canvas.drawLine(slideLowX, lineY, slideBigX, lineY, linePaint);
		linePaint.setColor(outColor);
		linePaint.setStrokeCap(Paint.Cap.ROUND);
		linePaint.setStrokeWidth(bgLineWidth);
		//画 外部线
		canvas.drawLine(lineStart, lineY, slideLowX, lineY, linePaint);
		canvas.drawLine(slideBigX, lineY, lineEnd, lineY, linePaint);
		//画游标
		if (bitmapPaint == null) bitmapPaint = paint;
		canvas.drawBitmap(bitmapLow, slideLowX - bmpHalfOfWidth, lineY - bmpHalfOfHeight, bitmapPaint);
		canvas.drawBitmap(bitmapBig, slideBigX - bmpHalfOfWidth, lineY - bmpHalfOfHeight, bitmapPaint);
		if(isShowText){
			// 字所在高度 100$
			textHeight = lineY - (int)bmpHalfOfHeight - 10;
			//画 游标上边的字
			if (textPaint == null) {
				textPaint = paint;
			}
			textPaint.setColor(textColor);
			textPaint.setTextSize(textSize);
			textPaint.setAntiAlias(true);
			canvas.drawText(String.format("%.0f" + unit, smallRange), slideLowX - bmpHalfOfWidth, textHeight, textPaint);
			canvas.drawText(String.format("%.0f" + unit, bigRange), slideBigX - bmpHalfOfWidth, textHeight, textPaint);
		}
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		//事件机制
		if (!isEnabled()) return false;
		float nowX = event.getX();
		switch (event.getAction()) {
			case MotionEvent.ACTION_DOWN:
				//按下 在线（进度条）范围上
				// 意思是，现在按下的X坐标 大于 （小slide点到大slide点线段的中点 X坐标）
				if(nowX > (slideBigX-slideLowX)/2f+slideLowX){
					isUpperMoving = true;
					slideBigX = (int) nowX;
					if (slideBigX > lineEnd) slideBigX = lineEnd;
				}else{
					isLowerMoving = true;
					slideLowX = (int) nowX;
					if (slideLowX < lineStart) slideLowX = lineStart;
				}
				updateRange();
				postInvalidate();
				break;
				////按下 在左边游标上
				////按下 在右边游标上
				//	//点击了游标外部 的线上
			case MotionEvent.ACTION_MOVE:
				//左边游标是运动状态
				if (isLowerMoving) {
					//当前 X坐标在线上 且在右边游标的左边//if (nowX <= slideBigX - bitmapWidth && nowX >= lineStart - bmpHalfOfWidth) {
					if (nowX < lineStart) {
						slideLowX = lineStart;
					}else if(nowX >= slideBigX){
						slideLowX = slideBigX;
					}else{
						slideLowX = (int) nowX;
					}
					//更新进度
					updateRange();
					postInvalidate();
					getParent().requestDisallowInterceptTouchEvent(true);// 解决于父布局 Scrollview 滑动冲突
				} else if (isUpperMoving) {
					//当前 X坐标在线上 且在左边游标的右边//if (nowX >= slideLowX + bitmapWidth && nowX <= lineEnd + bmpHalfOfWidth) {
					if (nowX > lineEnd) {
						slideBigX = lineEnd;
					}else if(nowX <= slideLowX){
						slideBigX = slideLowX;
					}else{
						slideBigX = (int) nowX;
					}
					//更新进度
					updateRange();
					postInvalidate();
					getParent().requestDisallowInterceptTouchEvent(true);// 解决于父布局 Scrollview 滑动冲突
				}
				break;
			//手指抬起
			case MotionEvent.ACTION_UP:
				stopTouch();
				editUpper = !isUpperMoving;
				performClick();
				isUpperMoving = false;
				isLowerMoving = false;
				break;
			case MotionEvent.ACTION_CANCEL:
				isUpperMoving = false;
				isLowerMoving = false;
				break;
			default:
				break;
		}
		return true;
	}

	@Override public boolean performClick() {
		super.performClick();
		editUpper = !editUpper;
		describeRange();
		return true;
	}

	private void describeRange() {
		setContentDescription(getContext().getString(editUpper ? R.string.range_upper : R.string.range_lower,
				Math.round(smallRange), Math.round(bigRange)));
	}

	@Override public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
		if (keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT) return adjust(-1);
		if (keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) return adjust(1);
		return super.onKeyDown(keyCode, event);
	}

	@Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info) {
		super.onInitializeAccessibilityNodeInfo(info);
		info.setClassName(android.widget.SeekBar.class.getName());
		info.setScrollable(true);
		info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
		info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
	}

	@Override public boolean performAccessibilityAction(int action, android.os.Bundle args) {
		if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return adjust(1);
		if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return adjust(-1);
		return super.performAccessibilityAction(action, args);
	}

	private boolean adjust(int direction) {
		if (!isEnabled() || lineLength <= 0 || bigValue <= smallValue) return false;
		float step = (float) lineLength / (bigValue - smallValue);
		int value = Math.round(editUpper ? bigRange : smallRange) + direction;
		int target = lineStart + Math.round((value - smallValue) * step);
		if (editUpper) slideBigX = Math.max(slideLowX, Math.min(lineEnd, target));
		else slideLowX = Math.min(slideBigX, Math.max(lineStart, target));
		updateRange();
		stopTouch();
		invalidate();
		return true;
	}

	private void updateRange() {
		//当前 左边游标数值
		smallRange = computRange(slideLowX);
		//当前 右边游标数值
		bigRange = computRange(slideBigX);
		describeRange();
		//接口 实现值的传递
		if (onDSeekBarChangeListener != null) {
			onDSeekBarChangeListener.onProgressChanged(smallRange, bigRange);
		}
	}

	// 手指松开后，发送事件接口
	private void stopTouch(){
		//当前 左边游标数值
		smallRange = computRange(slideLowX);
		//当前 右边游标数值
		bigRange = computRange(slideBigX);
		describeRange();
		//接口 实现值的传递
		if (onDSeekBarChangeListener != null) {
			onDSeekBarChangeListener.onStopTrackingTouch(smallRange, bigRange);
		}
	}

	/**
	 * 获取当前值
	 */
	private float computRange(float range) {
		return (range - lineStart) * (bigValue - smallValue) / lineLength + smallValue;
	}

	public int dip2px(Context context, float dpValue) {
		final float scale = context.getResources().getDisplayMetrics().density;
		return (int) (dpValue * scale + 0.5f);
	}

// /**
// * 画刻度
// */
// //遍历 equal份,画刻度

	/**
	 * 写个接口 用来传递最大最小值
	 */
	public interface onDSeekBarChangeListener {
		void onProgressChanged(float low, float big);
		void onStopTrackingTouch(float low, float big);
	}

	private onDSeekBarChangeListener onDSeekBarChangeListener;

	public void setOnDSeekBarChangeListener(DoubleSeekBar.onDSeekBarChangeListener onDSeekBarChangeListener) {
		this.onDSeekBarChangeListener = onDSeekBarChangeListener;
	}
}
