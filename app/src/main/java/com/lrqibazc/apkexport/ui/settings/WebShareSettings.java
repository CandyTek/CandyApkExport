package com.lrqibazc.apkexport.ui.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.DialogEditBinding;
import com.lrqibazc.apkexport.server.FileServerService;
import com.lrqibazc.apkexport.server.WebPassword;
import com.lrqibazc.apkexport.ui.viewer.FileExplorerActivity;
import com.lrqibazc.apkexport.util.BackgroundWork;
import com.lrqibazc.apkexport.util.SPUtil;

public final class WebShareSettings extends PreferenceFragment {
	private static final int PICK_FOLDER = 1082;
	private Preference password, folder;
	private AlertDialog dialog;

	@Override public void onCreate(Bundle state) {
		super.onCreate(state);
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(getActivity());
		if (!prefs.contains("webUploadEnabled") && prefs.contains("allowUpload")) {
			prefs.edit().putBoolean("webUploadEnabled", SPUtil.allowWebUploads(getActivity())).apply();
		}
		addPreferencesFromResource(R.xml.pref_share);
		password = findPreference("webPassword");
		folder = findPreference("webFolder");
		password.setOnPreferenceClickListener(item -> {
			editPassword();
			return true;
		});
		folder.setOnPreferenceClickListener(item -> {
			startActivityForResult(new Intent(getActivity(), FileExplorerActivity.class)
					.putExtra(FileExplorerActivity.PICK_FOLDER, true), PICK_FOLDER);
			return true;
		});
		findPreference("cleanv").setOnPreferenceClickListener(item -> {
			FileServerService.revokeAccess();
			Toast.makeText(getActivity(), R.string.share_revoked, Toast.LENGTH_SHORT).show();
			return true;
		});
	}

	@Override public void onResume() {
		super.onResume();
		refresh();
	}

	private void refresh() {
		password.setSummary(WebPassword.configured(getActivity()) ? R.string.pref_password_set : R.string.pref_password_empty);
		folder.setSummary(SPUtil.webFolder(getActivity()).getPath());
	}

	private void editPassword() {
		DialogEditBinding binding = DialogEditBinding.inflate(getActivity().getLayoutInflater());
		binding.editTV.setText(R.string.pref_password);
		EditText input = binding.dialogEdittext;
		input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
		input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(128)});
		input.setSaveEnabled(false);
		AlertDialog.Builder builder = new AlertDialog.Builder(getActivity()).setTitle(R.string.pref_password)
				.setMessage(R.string.pref_password_hint).setView(binding.getRoot())
				.setPositiveButton(android.R.string.ok, null).setNegativeButton(android.R.string.cancel, null);
		if (WebPassword.configured(getActivity())) {
			builder.setNeutralButton(R.string.pref_password_clear, (d, which) -> save(""));
		}
		dialog = builder.show();
		dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
			String value = input.getText().toString();
			if (value.isEmpty()) {
				input.setError(getString(R.string.pref_password_required));
				return;
			}
			save(value);
			dialog.dismiss();
		});
		SettingActivity.showIME(input);
	}

	private void save(String value) {
		password.setEnabled(false);
		Context app = getActivity().getApplicationContext();
		BackgroundWork.submit(getActivity(), () -> WebPassword.save(app, value), (host, saved) -> {
			android.app.Fragment fragment = host.getFragmentManager().findFragmentById(R.id.root_fragment_layout);
			if (!(fragment instanceof WebShareSettings)) return;
			WebShareSettings page = (WebShareSettings) fragment;
			page.password.setEnabled(true);
			page.refresh();
			if (!saved) Toast.makeText(host, R.string.pref_password_failed, Toast.LENGTH_LONG).show();
		});
	}

	@Override public void onActivityResult(int request, int result, Intent data) {
		super.onActivityResult(request, result, data);
		if (request != PICK_FOLDER || result != Activity.RESULT_OK || data == null) return;
		String path = data.getStringExtra(FileExplorerActivity.SELECTED_FOLDER);
		if (path == null) return;
		SPUtil.getGlobalSharedPreferences(getActivity()).edit().putString("webFolder", path).apply();
		refresh();
	}

	@Override public void onDestroyView() {
		if (dialog != null) dialog.dismiss();
		dialog = null;
		super.onDestroyView();
	}
}
