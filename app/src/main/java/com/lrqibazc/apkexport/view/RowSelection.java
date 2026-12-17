package com.lrqibazc.apkexport.view;

import android.util.SparseBooleanArray;
import android.view.ActionMode;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ListView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ListviewMultiActionbarBinding;
import com.lrqibazc.apkexport.util.DialogUtil;

import java.util.ArrayList;
import java.util.List;

/** Positions include headers in the view only. Workers receive an ordered snapshot of data rows. */
public final class RowSelection implements ListView.MultiChoiceModeListener {
	public interface Visibility {
		void changed(boolean selecting);
	}

	private final ListView list;
	private final Visibility visibility;
	private final List<Integer> anchors = new ArrayList<>();
	private ListviewMultiActionbarBinding bar;
	private ActionMode mode;
	private boolean changing;

	public RowSelection(ListView list, Visibility visibility) {
		this.list = list;
		this.visibility = visibility;
	}

	public boolean isActive() {
		return mode != null;
	}

	public void finish() {
		if (mode != null) mode.finish();
	}

	public <T> List<T> snapshot(List<T> rows) {
		List<T> selected = new ArrayList<>();
		SparseBooleanArray checked = list.getCheckedItemPositions();
		if (checked == null) return selected;
		for (int i = 0; i < checked.size(); i++) {
			int index = checked.keyAt(i) - list.getHeaderViewsCount();
			if (checked.valueAt(i) && index >= 0 && index < rows.size()) selected.add(rows.get(index));
		}
		return selected;
	}

	@Override public boolean onCreateActionMode(ActionMode action, Menu menu) {
		action.getMenuInflater().inflate(R.menu.main_menu_choice, menu);
		bar = ListviewMultiActionbarBinding.inflate(LayoutInflater.from(list.getContext()));
		action.setCustomView(bar.getRoot());
		mode = action;
		visibility.changed(true);
		return true;
	}

	@Override public boolean onPrepareActionMode(ActionMode action, Menu menu) {
		return false;
	}

	@Override public boolean onActionItemClicked(ActionMode action, MenuItem item) {
		int first = list.getHeaderViewsCount();
		int end = list.getCount() - list.getFooterViewsCount();
		int id = item.getItemId();
		if (id == R.id.main_choice3 && list.getCheckedItemCount() == end - first) {
			action.finish();
			return true;
		}
		if (id == R.id.main_choice5) {
			int size = anchors.size();
			if (size < 2) {
				DialogUtil.showContinueTipsDialog(list.getContext());
				return true;
			}
			int a = anchors.get(size - 1);
			int b = anchors.get(size - 2);
			first = Math.max(first, Math.min(a, b));
			end = Math.min(end, Math.max(a, b) + 1);
		} else if (id != R.id.main_choice3 && id != R.id.main_choice4) {
			return false;
		}
		changing = true;
		try {
			// Set new checks first. ListView finishes action mode when the count hits zero.
			if (id == R.id.main_choice4) {
				SparseBooleanArray old = list.getCheckedItemPositions().clone();
				for (int i = first; i < end; i++) if (!old.get(i)) list.setItemChecked(i, true);
				for (int i = first; i < end; i++) if (old.get(i)) list.setItemChecked(i, false);
				anchors.clear();
			} else {
				for (int i = first; i < end; i++) list.setItemChecked(i, true);
			}
		} finally {
			changing = false;
			refresh();
		}
		return true;
	}

	@Override public void onItemCheckedStateChanged(ActionMode action, int position, long id, boolean checked) {
		if (changing) return;
		anchors.remove((Integer) position);
		if (checked) anchors.add(position);
		refresh();
	}

	private void refresh() {
		if (bar == null) return;
		int count = list.getCheckedItemCount();
		bar.selectedConvCount.setText(String.valueOf(count));
		boolean all = count == list.getCount() - list.getHeaderViewsCount() - list.getFooterViewsCount();
		mode.getMenu().findItem(R.id.main_choice3).setTitle(all ? R.string.deselect_all : R.string.select_all_rows);
		list.invalidateViews();
	}

	@Override public void onDestroyActionMode(ActionMode action) {
		bar = null;
		mode = null;
		anchors.clear();
		list.clearChoices();
		visibility.changed(false);
		list.invalidateViews();
	}
}
