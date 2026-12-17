package com.lrqibazc.apkexport.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebView;

import androidx.annotation.NonNull;

public class MyWebView extends WebView {
	private float scrollbarTop;
	private float scrollbarBtm;
	private float scrollOffset;
	private boolean mode = false;
	private float dpi;

	public boolean fastScrollMode = true;

	public MyWebView(@NonNull Context context) {
		super(context);
		init();
	}
	public MyWebView(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		init();
	}

	public MyWebView(Context context, AttributeSet attrs) {
		super(context, attrs);
		init();
	}

	@SuppressLint("ClickableViewAccessibility")
	private void init() {
		dpi = getResources().getDisplayMetrics().density;
		float scrollWidthTouch = dpi *36;
		setOnTouchListener((View v, MotionEvent event) -> {
			if(!fastScrollMode) return false;
			switch (event.getAction() & MotionEvent.ACTION_MASK) {
				case MotionEvent.ACTION_DOWN:
					if(event.getX()>getWidth()-scrollWidthTouch && (canScrollVertically(0)||canScrollVertically(1))){
						scrollbarTop = (float)computeVerticalScrollExtent()/computeVerticalScrollRange()*computeVerticalScrollOffset();
						scrollbarBtm = (float)computeVerticalScrollExtent()/computeVerticalScrollRange()*(computeVerticalScrollExtent()+computeVerticalScrollOffset());
						if((scrollbarBtm-scrollbarTop)<80*dpi){
							scrollbarTop = scrollbarTop-32*dpi;
							scrollbarBtm = scrollbarBtm+32*dpi;
						}
						if(event.getY() > scrollbarTop && event.getY() < scrollbarBtm){
							scrollOffset = (scrollbarBtm-scrollbarTop)/4;
							mode = true;
						}
					}
					break;
				case MotionEvent.ACTION_UP:
					mode = false;
					break;
				case MotionEvent.ACTION_MOVE:

					if(mode){
						int scrollto = Math.round((float)computeVerticalScrollRange() / computeVerticalScrollExtent() * (event.getY() - scrollOffset));
						//-scrollOffset PaddingBottomTemp
						if(scrollto>-1 && (scrollto+computeVerticalScrollExtent())<computeVerticalScrollRange()+1 ){
							scrollTo(0,scrollto);
						}
						return true;
					}
					break;
			}
			return false;
		});
	}

}
