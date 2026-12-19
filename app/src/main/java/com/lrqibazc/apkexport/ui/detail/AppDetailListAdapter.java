package com.lrqibazc.apkexport.ui.detail;

import com.lrqibazc.apkexport.databinding.ListitemAppDetailBinding;
import com.lrqibazc.apkexport.util.ListFont;
//███████████████ 索引　索引　索引 ███████████████

// getView_Goto

//███████████████ 索引　索引　索引 ███████████████

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import java.util.ArrayList;

public class AppDetailListAdapter extends BaseAdapter {
	private final LayoutInflater mInflater;
	private final ArrayList<String> mDataList;

	public AppDetailListAdapter(Context context,ArrayList<String> dataList) {
		this.mDataList = dataList;
		mInflater = LayoutInflater.from(context);
	}

	@Override
	public int getCount() {
		return mDataList.size();
	}

	@Override
	public Object getItem(int position) {
		return mDataList.get(position);
	}

	@Override
	public long getItemId(int position) {
		return position;
	}

	@SuppressLint("InflateParams")
	@Override
	public View getView(int i,View convertView,ViewGroup parent) {
		// getView_Goto
		ListitemAppDetailBinding row;
		if (convertView == null) {
			row = ListitemAppDetailBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
			ListFont.apply(row.tvLabel);
			convertView = row.getRoot();
			convertView.setTag(row);
		} else {
			row = (ListitemAppDetailBinding) convertView.getTag();
		}
		row.tvLabel.setText(mDataList.get(i));
		return convertView;
	}

}
