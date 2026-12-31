package com.lrqibazc.apkexport.ui.viewer;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.util.Pair;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SearchView;
import android.widget.Toast;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.ActivityFileExplorerBinding;
import com.lrqibazc.apkexport.databinding.DialogEditBinding;
import com.lrqibazc.apkexport.ui.base.ImmersiveBaseActivity;
import com.lrqibazc.apkexport.util.BackgroundWork;
import com.lrqibazc.apkexport.util.DialogUtil;
import com.lrqibazc.apkexport.util.FileMgr;
import com.lrqibazc.apkexport.util.FileMgr.Entry;
import com.lrqibazc.apkexport.util.FileMgr.Sort;
import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SPUtil;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.Future;

/** Native file browser. Folder selection does not change either path until explicitly confirmed. */
public class FileExplorerActivity extends ImmersiveBaseActivity {
	public static final String PICK_FOLDER = "pickFolder";
	public static final String SELECTED_FOLDER = "selectedFolder";
	private static final int[] SORT_NAMES = {R.string.ui_name, R.string.explorer_modified, R.string.ui_file_size};
	private final HashMap<File, Integer> positions = new HashMap<>();
	private final ExplorerFiles files = new ExplorerFiles(this);
	private ActivityFileExplorerBinding views;
	private FileEntryAdapter adapter;
	private MenuItem searchItem;
	private AlertDialog dialog;
	private File root, folder, export;
	private FileMgr listing;
	private String space;
	private Future<?> reading;
	private int generation;
	private boolean picker, showHidden, descending;
	private Sort sort = Sort.NAME;
	private String query = "";

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		setTheme(SettingUtil.mainTheme);
		getWindow().setBackgroundDrawable(new ColorDrawable(ThemeUtil.getAttrColor(this, R.attr.darkModeColor)));
		views = ActivityFileExplorerBinding.inflate(getLayoutInflater());
		setContentView(views.getRoot());
		ThemeUtil.setMDTheme(this);
		ThemeUtil.setActionBarHomeIndicator(this);
		picker = getIntent().getBooleanExtra(PICK_FOLDER, false);
		root = Environment.getExternalStorageDirectory();
		export = new File(SettingUtil.bkAllPath);
		// A separate export volume is its own navigation root. The web picker stays on primary storage.
		if (!picker && export.isAbsolute() && !FileMgr.inside(root, export)) root = export;
		File initial = picker ? SPUtil.webFolder(this) : export;
		if (state != null) {
			initial = new File(state.getString("folder", initial.getPath()));
			positions.put(initial, state.getInt("position"));
			sort = Sort.values()[state.getInt("sort")];
			descending = state.getBoolean("descending");
			showHidden = state.getBoolean("hidden");
			query = state.getString("query", "");
		}
		folder = FileMgr.inside(root, initial) ? initial : root;
		if (picker) {
			setTitle(R.string.explorer_pick);
			views.useFolder.setVisibility(View.VISIBLE);
			views.useFolder.setOnClickListener(v -> {
				if (listing == null || !listing.readable) return;
				setResult(RESULT_OK, new Intent().putExtra(SELECTED_FOLDER, folder.getPath()));
				finish();
			});
		}
		views.explorerHome.setOnClickListener(v -> navigate(root));
		views.directorySort.setOnClickListener(v -> chooseOrder());
		adapter = new FileEntryAdapter(this);
		views.listiewApp2333.setAdapter(adapter);
		views.listiewApp2333.setOnItemClickListener((parent, view, position, id) -> {
			Entry item = adapter.entry(position);
			if (item.folder) navigate(item.file);
			else files.open(item.file, false);
		});
		views.listiewApp2333.setOnItemLongClickListener((parent, view, position, id) -> {
			Entry item = adapter.entry(position);
			if (!item.folder) details(item);
			else if (picker) copy(item.file);
			else dialog = new AlertDialog.Builder(this).setTitle(R.string.media_refresh_confirm)
					.setMessage(item.file.getPath()).setNegativeButton(android.R.string.cancel, null)
					.setNeutralButton(R.string.explorer_copy, (d, n) -> copy(item.file))
					.setPositiveButton(android.R.string.ok, (d, n) -> FileUtil.refreshMediaDir(this, item.file)).show();
			return true;
		});
		load();
	}

	private void navigate(File target) {
		if (!FileMgr.inside(root, target)) {
			Toast.makeText(this, R.string.explorer_link_error, Toast.LENGTH_SHORT).show();
			return;
		}
		if (listing != null && query.isEmpty()) positions.put(folder, views.listiewApp2333.getFirstVisiblePosition());
		closeSearch();
		folder = target;
		load();
	}

	private void load() {
		if (reading != null) reading.cancel(true);
		int id = ++generation;
		File base = root, directory = folder;
		boolean onlyFolders = picker, hidden = showHidden, reverse = descending;
		Sort order = sort;
		listing = null;
		adapter.display(Collections.emptyList());
		breadcrumbs();
		views.directorySort.setText(getString(R.string.explorer_sort_label, getString(SORT_NAMES[sort.ordinal()]),
				descending ? "↓" : "↑"));
		views.directoryCount.setText(R.string.explorer_loading);
		views.directorySpace.setText("");
		views.loading.setVisibility(View.VISIBLE);
		views.empty.setVisibility(View.GONE);
		enableSelection(false);
		reading = BackgroundWork.submit(this,
				() -> Pair.create(FileMgr.scan(base, directory, onlyFolders, hidden, order, reverse), spaceFree(directory)),
				(screen, snapshot) -> {
					if (id != screen.generation) return;
					FileMgr result = snapshot.first;
					if (id == 1 && !result.readable && !onlyFolders && directory.equals(screen.export)
							&& !directory.equals(base)) {
						// No exports yet. Browsing storage must neither create nor change an export directory.
						screen.navigate(base);
						return;
					}
					screen.listing = result;
					screen.space = snapshot.second;
					screen.views.loading.setVisibility(View.GONE);
					screen.enableSelection(result.readable);
					screen.invalidateOptionsMenu();
					screen.preparing(false);
					screen.filter();
					Integer position = screen.positions.get(directory);
					if (position != null && position < screen.adapter.getCount())
						screen.views.listiewApp2333.setSelection(position);
				});
	}

	private static String spaceFree(File directory) {
		try {
			return SettingUtil.getFormatSize(new StatFs(directory.getPath()).getAvailableBytes());
		} catch (IllegalArgumentException | SecurityException unavailable) {
			return null;
		}
	}

	private void enableSelection(boolean enabled) {
		views.useFolder.setEnabled(enabled);
		views.useFolder.setAlpha(enabled ? 1 : 0.45f);
	}

	File storageRoot() { return root; }

	void preparing(boolean active) {
		if (active) views.directorySpace.setText(R.string.explorer_preparing);
		else if (listing != null && listing.readable && space != null)
			views.directorySpace.setText(getString(R.string.explorer_space, space));
		else views.directorySpace.setText("");
	}

	private void filter() {
		if (listing == null) return;
		List<Entry> items = listing.matching(query);
		int folders = 0;
		for (Entry entry : items) if (entry.folder) folders++;
		int documents = items.size() - folders;
		String directories = getResources().getQuantityString(R.plurals.explorer_folders, folders, folders);
		views.directoryCount.setText(picker ? directories : getString(R.string.explorer_file_info, directories,
				getResources().getQuantityString(R.plurals.explorer_files, documents, documents)));
		adapter.display(items);
		views.listiewApp2333.setSelection(0);
		views.empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
		if (!items.isEmpty()) return;
		views.emptyAction.setVisibility(View.VISIBLE);
		if (!listing.readable) {
			views.emptyText.setText(R.string.explorer_unreadable);
			if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
					!= PackageManager.PERMISSION_GRANTED) {
				views.emptyAction.setText(R.string.storage_access);
				views.emptyAction.setOnClickListener(v -> DialogUtil.showGetPermissionMenu(this, false));
			} else if (!folder.equals(root)) {
				views.emptyAction.setText(R.string.explorer_home);
				views.emptyAction.setOnClickListener(v -> navigate(root));
			} else {
				views.emptyAction.setText(R.string.action_retry);
				views.emptyAction.setOnClickListener(v -> load());
			}
		} else if (!query.trim().isEmpty()) {
			views.emptyText.setText(R.string.explorer_no_match);
			views.emptyAction.setText(R.string.explorer_empty_reset);
			views.emptyAction.setOnClickListener(v -> closeSearch());
		} else {
			views.emptyText.setText(picker ? R.string.explorer_leaf : R.string.explorer_empty);
			views.emptyAction.setText(R.string.explorer_new);
			views.emptyAction.setOnClickListener(v -> createFolder());
			if (!listing.canCreate) views.emptyAction.setVisibility(View.GONE);
		}
	}

	private void breadcrumbs() {
		ArrayDeque<File> chain = new ArrayDeque<>();
		for (File part = folder; part != null && FileMgr.inside(root, part); part = part.getParentFile()) chain.push(part);
		views.breadcrumbs.removeAllViews();
		float density = getResources().getDisplayMetrics().density;
		int padding = Math.round(8 * density);
		for (File path : chain) {
			if (views.breadcrumbs.getChildCount() > 0) {
				ImageView arrow = new ImageView(this);
				arrow.setImageResource(R.drawable.ic_explorer_next);
				views.breadcrumbs.addView(arrow);
			}
			Button crumb = new Button(this, null, android.R.attr.borderlessButtonStyle);
			crumb.setAllCaps(false);
			crumb.setText(path.equals(root) ? getString(R.string.explorer_root) : path.getName());
			crumb.setTextSize(14);
			crumb.setGravity(Gravity.CENTER);
			crumb.setSingleLine();
			crumb.setEllipsize(TextUtils.TruncateAt.MIDDLE);
			crumb.setMinWidth(Math.round(48 * density));
			crumb.setMaxWidth(Math.round(200 * density));
			crumb.setMinHeight(Math.round(48 * density));
			crumb.setPadding(padding, 0, padding, 0);
			if (folder.equals(path)) crumb.setTypeface(Typeface.DEFAULT_BOLD);
			crumb.setOnClickListener(v -> navigate(path));
			views.breadcrumbs.addView(crumb);
		}
		views.pathScroll.post(() -> views.pathScroll.fullScroll(View.FOCUS_RIGHT));
	}

	@Override public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.explorer, menu);
		searchItem = menu.findItem(R.id.explorer_search);
		SearchView search = (SearchView) searchItem.getActionView();
		search.setQueryHint(getString(R.string.explorer_search));
		search.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
			@Override public boolean onQueryTextSubmit(String text) {
				search.clearFocus();
				return true;
			}
			@Override public boolean onQueryTextChange(String text) {
				if (!query.equals(text)) {
					query = text;
					filter();
				}
				return true;
			}
		});
		if (!query.isEmpty()) {
			String saved = query;
			searchItem.expandActionView();
			search.setQuery(saved, false);
			search.clearFocus();
		}
		return true;
	}

	@Override public boolean onPrepareOptionsMenu(Menu menu) {
		menu.findItem(R.id.explorer_hidden).setChecked(showHidden);
		menu.findItem(R.id.explorer_new).setEnabled(listing != null && listing.canCreate);
		return super.onPrepareOptionsMenu(menu);
	}

	@Override public boolean onOptionsItemSelected(MenuItem item) {
		int id = item.getItemId();
		if (id == android.R.id.home) finish();
		else if (id == R.id.explorer_export) navigate(export);
		else if (id == R.id.explorer_download)
			navigate(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
		else if (id == R.id.explorer_new) createFolder();
		else if (id == R.id.explorer_copy) copy(folder);
		else if (id == R.id.explorer_refresh) navigate(folder);
		else if (id == R.id.explorer_hidden) {
			showHidden = !showHidden;
			item.setChecked(showHidden);
			load();
		} else return super.onOptionsItemSelected(item);
		return true;
	}

	private void chooseOrder() {
		String[] options = new String[picker ? 2 : 3];
		for (int n = 0; n < options.length; n++) options[n] = getString(SORT_NAMES[n]);
		dialog = new AlertDialog.Builder(this).setTitle(R.string.explorer_sort)
				.setSingleChoiceItems(options, sort.ordinal(), (d, which) -> {
					d.dismiss();
					Sort selected = Sort.values()[which];
					descending = selected == sort ? !descending : selected != Sort.NAME;
					sort = selected;
					positions.clear();
					load();
				}).setNeutralButton(descending ? R.string.explorer_ascending : R.string.explorer_descending,
						(d, n) -> {
							descending = !descending;
							positions.clear();
							load();
						}).setNegativeButton(android.R.string.cancel, null).show();
	}

	private void createFolder() {
		DialogEditBinding input = DialogEditBinding.inflate(getLayoutInflater());
		input.editTV.setText(R.string.explorer_new_name);
		dialog = new AlertDialog.Builder(this).setTitle(R.string.explorer_new).setView(input.getRoot())
				.setPositiveButton(android.R.string.ok, null).setNegativeButton(android.R.string.cancel, null).show();
		Button create = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
		AlertDialog prompt = dialog;
		create.setOnClickListener(v -> {
			String name = input.dialogEdittext.getText().toString().trim();
			File base = root, parent = folder;
			create.setEnabled(false);
			BackgroundWork.submit(this, () -> FileMgr.create(base, parent, name), (host, success) -> {
				if (success && host.folder.equals(parent)) {
					prompt.dismiss();
					host.navigate(new File(parent, name));
				} else {
					create.setEnabled(true);
					input.dialogEdittext.setError(host.getString(R.string.explorer_new_error));
				}
			});
		});
		input.dialogEdittext.requestFocus();
	}

	void details(Entry entry) {
		String date = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(entry.modified));
		dialog = new AlertDialog.Builder(this).setTitle(entry.name)
				.setMessage(getString(R.string.explorer_file_info, SettingUtil.getFormatSize(entry.size), date)
						+ "\n\n" + entry.file.getPath())
				.setNeutralButton(R.string.explorer_copy, (d, n) -> copy(entry.file))
				.setNegativeButton(R.string.ui_share, (d, n) -> files.open(entry.file, true))
				.setPositiveButton(R.string.explorer_open, (d, n) -> files.open(entry.file, false)).show();
	}

	private void copy(File path) {
		ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
		clipboard.setPrimaryClip(ClipData.newPlainText(path.getName(), path.getPath()));
		Toast.makeText(this, R.string.snack_bar_clipboard, Toast.LENGTH_SHORT).show();
	}

	private void closeSearch() {
		if (searchItem != null && searchItem.isActionViewExpanded()) searchItem.collapseActionView();
		if (!query.isEmpty()) {
			query = "";
			filter();
		}
	}

	@Override public void onBackPressed() {
		if (searchItem != null && searchItem.isActionViewExpanded()) closeSearch();
		else if (!folder.equals(root) && folder.getParentFile() != null) navigate(folder.getParentFile());
		else super.onBackPressed();
	}

	@Override protected void onActivityResult(int request, int result, Intent intent) {
		super.onActivityResult(request, result, intent);
		if (request == ExplorerFiles.INSTALL_PERMISSION) files.permissionResult();
	}

	@Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
		super.onRequestPermissionsResult(request, permissions, results);
		if (request == 0) load();
	}

	@Override protected void onSaveInstanceState(Bundle out) {
		out.putString("folder", folder.getPath());
		out.putString("query", query);
		out.putBoolean("hidden", showHidden);
		out.putBoolean("descending", descending);
		out.putInt("sort", sort.ordinal());
		out.putInt("position", views.listiewApp2333.getFirstVisiblePosition());
		super.onSaveInstanceState(out);
	}

	@Override protected void onDestroy() {
		if (reading != null) reading.cancel(true);
		if (dialog != null) dialog.dismiss();
		files.close();
		super.onDestroy();
	}
}
