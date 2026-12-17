package com.lrqibazc.apkexport.view;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.RelativeLayout;

import androidx.annotation.Nullable;

import com.lrqibazc.apkexport.R;

/** 通用正方形视图 */
public class SquareRelativeLayout extends RelativeLayout {
	private static final int BASE_WIDTH = 0;  // 使用宽度
	private static final int BASE_HEIGHT = 1; // 使用高度

	private int sizeBasedOn = BASE_WIDTH; // 默认以宽度为基础

	public SquareRelativeLayout(Context context) {
		super(context);
		init(null);
	}

	public SquareRelativeLayout(Context context,AttributeSet attrs) {
		super(context,attrs);
		init(attrs);
	}

	public SquareRelativeLayout(Context context,AttributeSet attrs,int defStyle) {
		super(context,attrs,defStyle);
		init(attrs);
	}

	private void init(@Nullable AttributeSet attrs) {
		if (attrs == null) {
			return;
		}
		TypedArray attributes = getContext().obtainStyledAttributes(attrs, R.styleable.SquareRelativeLayout);
		try {
			String base = attributes.getString(R.styleable.SquareRelativeLayout_square_rel_size_based_on);
			sizeBasedOn = "height".equals(base) ? BASE_HEIGHT : BASE_WIDTH;
		} finally {
			attributes.recycle();
		}
	}

	@Override
	protected void onMeasure(int widthMeasureSpec,int heightMeasureSpec) {
		int size = sizeBasedOn == BASE_WIDTH ? widthMeasureSpec : heightMeasureSpec;
		super.onMeasure(size, size);
	}
}
