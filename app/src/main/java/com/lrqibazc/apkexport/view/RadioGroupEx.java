package com.lrqibazc.apkexport.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.RadioGroup;

/**
 * Created by mjc on 2016/1/20.
 * 重新对RadioGroup进行布局，可以折行
 * 默认水平开始排布
 */

public class RadioGroupEx extends RadioGroup {

	public RadioGroupEx(Context context) {
		super(context);
	}

	public RadioGroupEx(Context context, AttributeSet attrs) {
		super(context, attrs);
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		int padding = getPaddingLeft() + getPaddingRight();
		int available = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
				? Integer.MAX_VALUE : Math.max(0, MeasureSpec.getSize(widthMeasureSpec) - padding);
		int maxWidth = 0, totalHeight = getPaddingTop() + getPaddingBottom();
		int lineWidth = 0, lineHeight = 0;
		for (int i = 0; i < getChildCount(); i++) {
			View child = getChildAt(i);
			if (child.getVisibility() == GONE) continue;
			// Include chip margins when wrapping a long folder name, even on a narrow drawer.
			measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
			MarginLayoutParams params = (MarginLayoutParams) child.getLayoutParams();
			int width = child.getMeasuredWidth() + params.leftMargin + params.rightMargin;
			if (lineWidth + width > available) {
				totalHeight += lineHeight;
				lineWidth = lineHeight = 0;
			}
			lineWidth += width;
			maxWidth = Math.max(maxWidth, lineWidth);
			lineHeight = Math.max(lineHeight, child.getMeasuredHeight() + params.topMargin + params.bottomMargin);
		}
		setMeasuredDimension(resolveSize(maxWidth + padding, widthMeasureSpec),
				resolveSize(totalHeight + lineHeight, heightMeasureSpec));
	}

	@Override
	protected void onLayout(boolean changed, int l, int t, int r, int b) {
		int count = getChildCount();
		//pre为前面所有的child的相加后的位置
		int preLeft = getPaddingLeft();
		int preTop = getPaddingTop();
		//记录每一行的最高值
		int maxHeight = 0;
		for (int i = 0; i < count; i++) {
			View child = getChildAt(i);
			if (child.getVisibility() == GONE) continue;
			MarginLayoutParams params = (MarginLayoutParams) child.getLayoutParams();
			//r-l为当前容器的宽度。如果子view的累积宽度大于容器宽度，就换行。
			if (preLeft + params.leftMargin + child.getMeasuredWidth() + params.rightMargin + getPaddingRight() > (r - l)) {
				//重置
				preLeft = getPaddingLeft();
				//要选择child的height最大的作为设置
				preTop = preTop + maxHeight;
				maxHeight = getChildAt(i).getMeasuredHeight() + params.topMargin + params.bottomMargin;
			} else { //不换行,计算最大高度
				maxHeight = Math.max(maxHeight, child.getMeasuredHeight() + params.topMargin + params.bottomMargin);
			}
			//left坐标
			int left = preLeft + params.leftMargin;
			//top坐标
			int top = preTop + params.topMargin;
			int right = left + child.getMeasuredWidth();
			int bottom = top + child.getMeasuredHeight();
			//为子view布局
			child.layout(left, top, right, bottom);
			//计算布局结束后，preLeft的值
			preLeft += params.leftMargin + child.getMeasuredWidth() + params.rightMargin;
		}
	}
}
