package com.lrqibazc.apkexport.ui.viewer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ListitemExplorerBinding;
import com.lrqibazc.apkexport.util.ApkBundle;
import com.lrqibazc.apkexport.util.FileMgr.Entry;
import com.lrqibazc.apkexport.util.ListTimeFormatter;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class FileEntryAdapter extends BaseAdapter {
	private final FileExplorerActivity screen;
	private final ListTimeFormatter dates;
	private List<Entry> entries = Collections.emptyList();

	FileEntryAdapter(FileExplorerActivity screen) {
		this.screen = screen;
		dates = ListTimeFormatter.forFiles(screen.getResources(), SettingUtil.isUseSmartTime);
	}

	void display(List<Entry> entries) {
		this.entries = entries;
		notifyDataSetChanged();
	}

	Entry entry(int position) { return entries.get(position); }
	@Override public int getCount() { return entries.size(); }
	@Override public File getItem(int position) { return entry(position).file; }
	@Override public long getItemId(int position) { return position; }

	@Override public View getView(int position, View recycled, ViewGroup parent) {
		ListitemExplorerBinding row;
		if (recycled == null) {
			row = ListitemExplorerBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
			row.getRoot().setTag(row);
		} else {
			row = (ListitemExplorerBinding) recycled.getTag();
		}
		Entry entry = entry(position);
		row.itemName.setText(entry.name);
		String date = dates.format(System.currentTimeMillis(), entry.modified);
		row.itemInfo.setText(entry.folder ? date : screen.getString(R.string.explorer_file_info,
				SettingUtil.getFormatSize(entry.size), date));
		row.itemIcon.setImageResource(icon(entry));
		row.itemAction.setImageResource(entry.folder ? R.drawable.ic_explorer_next : R.drawable.ic_explorer_more);
		row.itemAction.setContentDescription(entry.folder ? null : screen.getString(R.string.explorer_details, entry.name));
		// The whole folder row is a target. File overflow opens details without opening the file.
		row.itemAction.setOnClickListener(entry.folder ? null : v -> screen.details(entry));
		row.itemAction.setClickable(!entry.folder);
		return row.getRoot();
	}

	private static int icon(Entry entry) {
		if (entry.folder) return R.drawable.ic_fileext_folder;
		String name = entry.name.toLowerCase(Locale.ROOT);
		if (name.endsWith(".apk") || name.endsWith(ApkBundle.EXTENSION)) return R.drawable.ic_explorer_apk;
		if (name.endsWith(".zip") || name.endsWith(".rar") || name.endsWith(".7z")
				|| name.endsWith(".gz") || name.endsWith(".tar")) return R.drawable.ic_explorer_archive;
		int type = ZipViewerActivity.getFileType(name.toUpperCase(Locale.ROOT));
		if (type == ZipViewerActivity.File_TYPE_IMAGE) return R.drawable.ic_explorer_image;
		if (type == ZipViewerActivity.File_TYPE_AUDIO || type == ZipViewerActivity.File_TYPE_VIDEO)
			return R.drawable.ic_explorer_media;
		return R.drawable.ic_explorer_file;
	}
}
