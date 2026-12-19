package com.lrqibazc.apkexport.ui.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import com.lrqibazc.apkexport.BuildConfig;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.AppitemDefaultBinding;
import com.lrqibazc.apkexport.databinding.DialogListFontsBinding;
import com.lrqibazc.apkexport.util.BackgroundWork;
import com.lrqibazc.apkexport.util.ListFont;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ListFontSettings extends PreferenceFragment {
	private static final int OPEN_FONT = 1081;
	private Preference choose, importFont, reset;
	private Preview preview;
	private AlertDialog picker;
	private boolean busy;

	@Override public void onCreate(Bundle state) {
		super.onCreate(state);
		addPreferencesFromResource(R.xml.pref_custom);
		preview = new Preview(getActivity());
		getPreferenceScreen().addPreference(preview);
		choose = findPreference("list_font_choose");
		importFont = findPreference("list_font_import");
		reset = findPreference("list_font_reset");
		choose.setOnPreferenceClickListener(pref -> {
			setBusy(true);
			Context app = getActivity().getApplicationContext();
			BackgroundWork.submit(getActivity(), () -> ListFont.choices(app), (host, choices) -> {
				ListFontSettings page = page(host);
				if (page == null) return;
				page.setBusy(false);
				if (page.isResumed()) page.showPicker(choices);
			});
			return true;
		});
		importFont.setOnPreferenceClickListener(pref -> {
			// Many providers report fonts as application/octet-stream. Validate the stream after selection.
			try {
				startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
						.addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), OPEN_FONT);
			} catch (ActivityNotFoundException | SecurityException unavailable) {
				Toast.makeText(getActivity(), R.string.font_picker_missing, Toast.LENGTH_SHORT).show();
			}
			return true;
		});
		reset.setOnPreferenceClickListener(pref -> {
			ListFont.select(getActivity(), ListFont.DEFAULT);
			refresh();
			return true;
		});
	}

	private static ListFontSettings page(Activity host) {
		android.app.Fragment page = host.getFragmentManager().findFragmentById(R.id.root_fragment_layout);
		return page instanceof ListFontSettings ? (ListFontSettings) page : null;
	}

	@Override public void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode != OPEN_FONT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
		Uri uri = data.getData();
		Context app = getActivity().getApplicationContext();
		importFont.setSummary(R.string.font_importing);
		setBusy(true);
		BackgroundWork.submit(getActivity(), () -> ListFont.importDocument(app, uri), (host, message) -> {
			ListFontSettings page = page(host);
			if (page == null) return;
			page.importFont.setSummary(R.string.font_import_hint);
			page.setBusy(false);
			Toast.makeText(host, message, Toast.LENGTH_SHORT).show();
		});
	}

	@Override public void onResume() {
		super.onResume();
		refresh();
	}

	private void setBusy(boolean value) {
		busy = value;
		choose.setEnabled(!busy);
		importFont.setEnabled(!busy);
		refresh();
	}

	private void refresh() {
		preview.refresh();
		String key = ListFont.selected(getActivity());
		choose.setSummary(ListFont.name(getActivity(), key));
		reset.setEnabled(!busy && !ListFont.DEFAULT.equals(key));
	}

	private void showPicker(List<String> choices) {
		Activity host = getActivity();
		DialogListFontsBinding views = DialogListFontsBinding.inflate(host.getLayoutInflater());
		List<String> filtered = new ArrayList<>(choices);
		String selected = ListFont.selected(host);
		ArrayAdapter<String> fonts = new ArrayAdapter<String>(host, android.R.layout.simple_list_item_single_choice,
				filtered) {
			@Override public View getView(int position, View recycled, ViewGroup parent) {
				TextView row = (TextView) super.getView(position, recycled, parent);
				String key = getItem(position);
				String name = ListFont.name(host, key);
				// Several named families share the same Chinese fallback. Show their Latin glyphs too.
				row.setText(ListFont.isFamily(key) ? host.getString(R.string.font_choice_sample, name) : name);
				row.setContentDescription(name);
				row.setTypeface(ListFont.resolve(host, key));
				return row;
			}
		};
		views.fonts.setEmptyView(views.empty);
		views.fonts.setAdapter(fonts);
		int checked = choices.indexOf(selected);
		if (checked >= 0) {
			views.fonts.setItemChecked(checked, true);
			views.fonts.setSelection(checked);
		}
		views.search.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
			@Override public boolean onQueryTextSubmit(String query) {
				views.search.clearFocus();
				return true;
			}

			@Override public boolean onQueryTextChange(String query) {
				String search = query.trim().toLowerCase(Locale.ROOT);
				filtered.clear();
				for (String key : choices) {
					if (ListFont.name(host, key).toLowerCase(Locale.ROOT).contains(search)
							|| (ListFont.isFamily(key) && key.contains(search))) filtered.add(key);
				}
				views.fonts.clearChoices();
				fonts.notifyDataSetChanged();
				int index = filtered.indexOf(selected);
				if (index >= 0) views.fonts.setItemChecked(index, true);
				views.fonts.setSelection(0);
				return true;
			}
		});
		picker = new AlertDialog.Builder(host).setTitle(R.string.font_choose).setView(views.getRoot())
				.setNegativeButton(android.R.string.cancel, null).create();
		views.fonts.setOnItemClickListener((parent, row, position, id) -> {
			if (!ListFont.select(host, fonts.getItem(position))) {
				Toast.makeText(host, R.string.font_import_failed, Toast.LENGTH_SHORT).show();
			}
			refresh();
			picker.dismiss();
		});
		picker.setOnDismissListener(dialog -> picker = null);
		picker.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
		picker.show();
	}

	@Override public void onDestroyView() {
		if (picker != null) picker.dismiss();
		super.onDestroyView();
	}

	private static final class Preview extends Preference {
		Preview(Context context) {
			super(context);
			setLayoutResource(R.layout.appitem_default);
			setOrder(-1);
			setSelectable(false);
		}

		void refresh() { notifyChanged(); }

		@Override protected void onBindView(View view) {
			super.onBindView(view);
			AppitemDefaultBinding row = AppitemDefaultBinding.bind(view);
			row.browseappitemImageView1.setImageResource(R.drawable.ic_launcher);
			row.tvAppLabel.setText(R.string.app_name);
			row.tvPkgName.setText(BuildConfig.APPLICATION_ID);
			row.tvVersion.setText(BuildConfig.VERSION_NAME);
			row.tvAppsize.setText(SettingUtil.getFormatSize(new File(getContext().getApplicationInfo().sourceDir).length()));
			row.tvApptime.setVisibility(View.GONE);
			Typeface font = ListFont.current(getContext());
			row.tvAppLabel.setTypeface(font, Typeface.BOLD);
			row.tvPkgName.setTypeface(font);
			row.tvVersion.setTypeface(font);
			row.tvAppsize.setTypeface(font);
		}
	}
}
