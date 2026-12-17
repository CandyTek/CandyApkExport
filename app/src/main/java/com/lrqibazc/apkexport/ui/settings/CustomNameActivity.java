package com.lrqibazc.apkexport.ui.settings;

import com.lrqibazc.apkexport.databinding.ActivityCustomNameBinding;

import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

import com.lrqibazc.apkexport.common.Constants;
import com.lrqibazc.apkexport.ui.base.BaseActivity;
import com.lrqibazc.apkexport.util.EnvironmentUtil;
//███████████████ 索引　索引　索引 ███████████████

// onCreate()
// onWindowFocusChanged()
// onClick()

// 菜单_初始化
// 点击菜单_功能事件
// 提交_完成

//███████████████ 索引　索引　索引 ███████████████

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.SettingUtil;
import com.lrqibazc.apkexport.util.ShowToast;

import java.util.Calendar;

/** @see R.layout#activity_custom_name */
public class CustomNameActivity extends BaseActivity implements View.OnClickListener {
	private ActivityCustomNameBinding binding;
	private static final String TAG = "CustomNameActivity";

	private EditText edit_apk;
	private EditText edit_detail;
	private EditText edit_share_apk;
	/** 规则结果预览 */
	private TextView preview;
	/** 附加在 EditText 框旁的 TextView */
	private TextView mEditTV1;
	private TextView mEditTV2;
	private TextView mEditTV3;

	private int colorAccent;
	private float dip;
	private boolean onWindowFocusChangedFirst = true;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 更改主题
		setTheme(SettingUtil.mainTheme);
		binding = ActivityCustomNameBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		// 界面细节
		ThemeUtil.setActionBarHomeIndicatorClose(this);
		colorAccent = ThemeUtil.getAttrColor(this,android.R.attr.colorAccent);
		dip = ScreenUtil.getDensity(this);

		// 初始化控件
		initView();
	}

	private void initView() {
		edit_apk = binding.filenameApk;
		edit_detail = binding.etDetailTextRule;
		edit_share_apk = binding.shareFilenameApk;
		mEditTV1 = binding.editTV1;
		mEditTV2 = binding.editTV2;
		mEditTV3 = binding.editTV3;
		// 仿 MD风格 EditText 的动画实现
		edit_apk.setOnFocusChangeListener((v,hasFocus) -> changeEdit(edit_apk,mEditTV1,hasFocus));
		edit_detail.setOnFocusChangeListener((v,hasFocus) -> changeEdit(edit_detail,mEditTV2,hasFocus));
		edit_share_apk.setOnFocusChangeListener((v,hasFocus) -> changeEdit(edit_share_apk,mEditTV3,hasFocus));

		preview = binding.filenamePreview;
		Spinner spinner = binding.spinnerZipLevel;

		edit_apk.setText(SettingUtil.apkFileName());
		edit_detail.setText(SettingUtil.textFileName());
		edit_share_apk.setText(SettingUtil.shareFileName());
		preview.setText(getFormatedExportFileName());
		spinner.setAdapter(new ArrayAdapter<>(this,R.layout.item_spinner_single_text,R.id.spinner_text,new String[]{this.getResources().getString(R.string.zip_level_default),
				getResources().getString(R.string.zip_level_stored),this.getResources().getString(R.string.zip_level_low),this.getResources().getString(R.string.zip_level_normal),getResources().getString(R.string.zip_level_high)}));

		int level_set = SettingUtil.compressionLevel();
		try {
			switch (level_set) {
				default:
					spinner.setSelection(0);
					break;
				case Constants.ZIP_LEVEL_STORED:
					spinner.setSelection(1);
					break;
				case Constants.ZIP_LEVEL_LOW:
					spinner.setSelection(2);
					break;
				case Constants.ZIP_LEVEL_NORMAL:
					spinner.setSelection(3);
					break;
				case Constants.ZIP_LEVEL_HIGH:
					spinner.setSelection(4);
					break;
			}
		}
		catch (Exception e) {android.util.Log.w("CustomNameActivity", e.getClass().getSimpleName());}
		// 看看一开始需不需要设置告警提醒，即该规则为空
		updateNameWarning(edit_apk.getText().toString(), binding.filenameApkWarn);
		updateNameWarning(edit_detail.getText().toString(), binding.filenameZipWarn);
		updateNameWarning(edit_share_apk.getText().toString(), binding.shareFilenameApkWarn);
		// EditText 的实时更改事件
		edit_apk.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s,int start,int count,int after) {}

			@Override
			public void onTextChanged(CharSequence s,int start,int before,int count) {}

			@Override
			public void afterTextChanged(Editable s) {
				preview.setText(getFormatedExportFileName());
				updateNameWarning(edit_apk.getText().toString(), binding.filenameApkWarn);
			}
		});
		edit_share_apk.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s,int start,int count,int after) {}

			@Override
			public void onTextChanged(CharSequence s,int start,int before,int count) {}

			@Override
			public void afterTextChanged(Editable s) {
				preview.setText(getFormatedExportFileName());
				updateNameWarning(edit_share_apk.getText().toString(), binding.shareFilenameApkWarn);
			}
		});
		edit_detail.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s,int start,int count,int after) {}

			@Override
			public void onTextChanged(CharSequence s,int start,int before,int count) {}

			@Override
			public void afterTextChanged(Editable s) {
				preview.setText(getFormatedExportFileName());
				updateNameWarning(edit_detail.getText().toString(), binding.filenameZipWarn);
			}
		});

		binding.filenameAppname.setOnClickListener(this);
		binding.filenamePackagename.setOnClickListener(this);
		binding.filenameVersion.setOnClickListener(this);
		binding.filenameVersioncode.setOnClickListener(this);
		binding.filenameConnector.setOnClickListener(this);
		binding.filenameUnderline.setOnClickListener(this);
		binding.filenameYear.setOnClickListener(this);
		binding.filenameMonth.setOnClickListener(this);
		binding.filenameDayOfMonth.setOnClickListener(this);
		binding.filenameHourOfDay.setOnClickListener(this);
		binding.filenameMinute.setOnClickListener(this);
		binding.filenameSecond.setOnClickListener(this);
		binding.filenameSequenceNumber.setOnClickListener(this);
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (onWindowFocusChangedFirst) {
			onWindowFocusChangedFirst = false;
			defTextEdit1(mEditTV1);
			defTextEdit1(mEditTV2);
			defTextEdit1(mEditTV3);
		}
	}

	@Override
	public void onClick(View v) {
		if (v.getId() == R.id.filename_appname) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_APP_NAME);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_APP_NAME);
			}
		} else if (v.getId() == R.id.filename_packagename) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_APP_PACKAGE_NAME);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_APP_PACKAGE_NAME);
			}
		} else if (v.getId() == R.id.filename_version) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_APP_VERSIONNAME);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_APP_VERSIONNAME);
			}
		} else if (v.getId() == R.id.filename_versioncode) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_APP_VERSIONCODE);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_APP_VERSIONCODE);
			}
		} else if (v.getId() == R.id.filename_connector) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),"-");
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),"-");
			}
		} else if (v.getId() == R.id.filename_underline) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),"_");
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),"_");
			}
		} else if (v.getId() == R.id.filename_year) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_YEAR);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_YEAR);
			}
		} else if (v.getId() == R.id.filename_month) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_MONTH);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_MONTH);
			}
		} else if (v.getId() == R.id.filename_day_of_month) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_DAY_OF_MONTH);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_DAY_OF_MONTH);
			}
		} else if (v.getId() == R.id.filename_hour_of_day) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_HOUR_OF_DAY);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_HOUR_OF_DAY);
			}
		} else if (v.getId() == R.id.filename_minute) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_MINUTE);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_MINUTE);
			}
		} else if (v.getId() == R.id.filename_second) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_SECOND);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_SECOND);
			}
		} else if (v.getId() == R.id.filename_sequence_number) {
			if (edit_apk.isFocused()) {
				edit_apk.getText().insert(edit_apk.getSelectionStart(),Constants.FONT_AUTO_SEQUENCE_NUMBER);
			}
			if (edit_detail.isFocused()) {
				edit_detail.getText().insert(edit_detail.getSelectionStart(),Constants.FONT_AUTO_SEQUENCE_NUMBER);
			}
		}
	}

	/** ██ 显示规则为空的提醒 ██ */
	private void updateNameWarning(String text, View warning) {
		if (!text.contains(Constants.FONT_APP_NAME) && !text.contains(Constants.FONT_APP_PACKAGE_NAME)
				&& !text.contains(Constants.FONT_APP_VERSIONCODE) && !text.contains(Constants.FONT_APP_VERSIONNAME)) {
			warning.setVisibility(View.VISIBLE);
		} else {
			warning.setVisibility(View.INVISIBLE);
		}
	}

	/**
	 * ██ 仿 MD风格 EditText 的动画实现 ██
	 *
	 * <p>恢复到初始状态
	 */
	private void defTextEdit1(TextView mEditTV001) {
		AnimatorSet set = new AnimatorSet();
		set.playTogether(
				ObjectAnimator.ofFloat(mEditTV001,"translationX",0,mEditTV001.getWidth() * -0.115f),//X轴平移
				ObjectAnimator.ofFloat(mEditTV001,"translationY",0,(-26f * dip)),//y轴平移
				ObjectAnimator.ofFloat(mEditTV001,"scaleX",1,0.75f),//X轴拉伸
				ObjectAnimator.ofFloat(mEditTV001,"scaleY",1,0.75f)//Y轴从零拉伸
		);
		set.setDuration(0).start();//时间
	}

	/**
	 * ██ 仿 MD风格 EditText 的动画实现 ██
	 *
	 * <p>根据获取焦点与否，以更改EditText背景，变动旁边TextView的位置
	 */
	private void changeEdit(EditText mEdit001,TextView mEditTV001,boolean hasFocus) {
		if (hasFocus) {
			// 获得焦点
			mEditTV001.setTextColor(colorAccent);
			mEdit001.setBackgroundResource(R.drawable.bg_edit_stroke1);
			AnimatorSet set = new AnimatorSet();
			if (mEdit001.length() == 0) {
				set.playTogether(
						ObjectAnimator.ofFloat(mEditTV001,"translationX",0,mEditTV001.getWidth() * -0.115f),//X轴平移
						ObjectAnimator.ofFloat(mEditTV001,"translationY",0,(-26f * dip)),//y轴平移
						ObjectAnimator.ofFloat(mEditTV001,"scaleX",1,0.75f),//X轴拉伸
						ObjectAnimator.ofFloat(mEditTV001,"scaleY",1,0.75f)//Y轴从零拉伸
				);
				set.setDuration(100).start();//时间
			}
		} else {
			// 失去焦点
			mEditTV001.setTextColor(0xff666666);
			mEdit001.setBackgroundResource(R.drawable.bg_edit_stroke2);
			if (mEdit001.length() == 0) {
				AnimatorSet set = new AnimatorSet();
				set.playTogether(
						ObjectAnimator.ofFloat(mEditTV001,"translationX",mEditTV001.getWidth() * -0.115f,0),//X轴平移
						ObjectAnimator.ofFloat(mEditTV001,"translationY",(-26f * dip),0),//y轴平移
						ObjectAnimator.ofFloat(mEditTV001,"scaleX",0.75f,1),//X轴拉伸
						ObjectAnimator.ofFloat(mEditTV001,"scaleY",0.75f,1)//Y轴从零拉伸
				);
				set.setDuration(100).start();//时间
			}
		}
	}

	/** ██ 菜单_初始化 ██ */
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_hide,menu);
		return true;
	}

	/** ██ 点击菜单_功能事件 ██ */
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == R.id.confirm1) {
			allDone();
			return true;
		} else if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	/** ██ 提交_完成 ██ */
	private void allDone() {
		// 判断用户输入的规则 是否为空
		if ("".equals(edit_apk.getText().toString().trim())
				|| "".equals(edit_detail.getText().toString().trim())
				|| "".equals(edit_share_apk.getText().toString().trim())) {
			ShowToast.toast(this,getResources().getString(R.string.dialog_filename_toast_blank));
			return;
		}
		// 判断用户输入的规则 是否包含非法字符
		final String apk_replaced_variables = EnvironmentUtil.getEmptyVariableString(edit_apk.getText().toString());
		final String zip_replaced_variables = EnvironmentUtil.getEmptyVariableString(edit_detail.getText().toString());
		final String share_replaced_variables = EnvironmentUtil.getEmptyVariableString(edit_share_apk.getText().toString());
		if (!EnvironmentUtil.isALegalFileName(apk_replaced_variables)
				|| !EnvironmentUtil.isALegalFileName(zip_replaced_variables)
				|| !EnvironmentUtil.isALegalFileName(share_replaced_variables)) {
			ShowToast.toast(this,getResources().getString(R.string.file_invalid_name));
			return;
		}
		SettingUtil.saveFileNames(edit_apk.getText().toString(), edit_detail.getText().toString(),
				edit_share_apk.getText().toString());
		this.finish();
	}

	private String getFormatedExportFileName() {
		return "APK:  " + getReplacedString(edit_apk.getText().toString()) + ".apk\n\n" +
				"Share:  " + getReplacedString(edit_share_apk.getText().toString()) + ".apk\n\n" +
				"Text:  " + getReplacedString(edit_detail.getText().toString());
	}

	private String getReplacedString(String value) {
		final String PREVIEW_APPNAME = getResources().getString(R.string.dialog_filename_preview_appname);
		final String PREVIEW_PACKAGENAME = getResources().getString(R.string.dialog_filename_preview_packagename);
		final String PREVIEW_VERSION = getResources().getString(R.string.dialog_filename_preview_version);
		final String PREVIEW_VERSIONCODE = getResources().getString(R.string.dialog_filename_preview_versioncode);
		value = value.replace(Constants.FONT_APP_NAME,PREVIEW_APPNAME);
		value = value.replace(Constants.FONT_APP_PACKAGE_NAME,PREVIEW_PACKAGENAME);
		value = value.replace(Constants.FONT_APP_VERSIONNAME,PREVIEW_VERSION);
		value = value.replace(Constants.FONT_APP_VERSIONCODE,PREVIEW_VERSIONCODE);
		Calendar time = Calendar.getInstance();
		value = value.replace(Constants.FONT_YEAR,EnvironmentUtil.getTimeValue(time, Calendar.YEAR));
		value = value.replace(Constants.FONT_MONTH,EnvironmentUtil.getTimeValue(time, Calendar.MONTH));
		value = value.replace(Constants.FONT_DAY_OF_MONTH,EnvironmentUtil.getTimeValue(time, Calendar.DAY_OF_MONTH));
		value = value.replace(Constants.FONT_HOUR_OF_DAY,EnvironmentUtil.getTimeValue(time, Calendar.HOUR_OF_DAY));
		value = value.replace(Constants.FONT_MINUTE,EnvironmentUtil.getTimeValue(time, Calendar.MINUTE));
		value = value.replace(Constants.FONT_SECOND,EnvironmentUtil.getTimeValue(time, Calendar.SECOND));
		value = value.replace(Constants.FONT_AUTO_SEQUENCE_NUMBER,String.valueOf(2));
		return value;
	}

	@Override
	public void finish() {
		setResult(RESULT_OK);
		super.finish();
	}
}
