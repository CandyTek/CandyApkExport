package com.lrqibazc.apkexport.view;

import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.databinding.AppitemAccessibilityBinding;
import com.lrqibazc.apkexport.databinding.AppitemDefaultBinding;
import com.lrqibazc.apkexport.databinding.AppitemList01IrBinding;
import com.lrqibazc.apkexport.databinding.AppitemCard8IrBinding;
import com.lrqibazc.apkexport.model.AppInfo;
import com.lrqibazc.apkexport.util.ListFont;
import com.lrqibazc.apkexport.util.SettingUtil;

// All linear row styles expose the default IDs. Card 8 has a RelativeLayout root.
public final class AppRowViews {
	public final ImageView appIcon;
	public final TextView tvAppLabel, tvPkgName, tvAppVersion, tvAppTime, tvAppSize, tvCheckedTips;
	public final LinearLayout lin01;

	public static void bindPackageSize(TextView size, TextView label, AppInfo row) {
		String formatted = row.getSizeStr();
		bindPackageSize(size, label, row.getSplitSourceDirs(),
				formatted == null ? SettingUtil.getFormatSize(row.getSize()) : formatted);
	}

	/** Compact layouts can hide the size. Keep the split indicator on a visible field. */
	public static void bindPackageSize(TextView size, TextView label, String[] splits, String formatted) {
		size.setText(formatted);
		TextView target = size.getVisibility() == View.VISIBLE ? size : label;
		boolean split = splits != null && splits.length > 0;
		target.setCompoundDrawablesRelativeWithIntrinsicBounds(split ? R.drawable.ic_android_split : 0, 0, 0, 0);
		target.setCompoundDrawablePadding(split ? Math.round(4 * target.getResources().getDisplayMetrics().density) : 0);
		CharSequence description = null;
		if (split) {
			String summary = target.getResources().getQuantityString(R.plurals.apk_split_info,
					splits.length, splits.length, formatted);
			description = target == size ? summary : label.getText() + ", " + summary;
		}
		target.setContentDescription(description);
	}

	public AppRowViews(View row, int layout) {
		if (layout == R.layout.appitem_card8_ir) {
			AppitemCard8IrBinding card = AppitemCard8IrBinding.bind(row);
			appIcon = card.browseappitemImageView1;
			tvAppLabel = card.tvAppLabel;
			tvPkgName = card.tvPkgName;
			tvAppVersion = card.tvVersion;
			tvAppTime = card.tvApptime;
			tvAppSize = card.tvAppsize;
			lin01 = card.itemLinearLayoutShadows1;
			tvCheckedTips = null;
		} else if (row.getId() == R.id.itemLinearLayoutShadows1) {
			AppitemList01IrBinding compact = AppitemList01IrBinding.bind(row);
			appIcon = compact.browseappitemImageView1;
			tvAppLabel = compact.tvAppLabel;
			tvPkgName = compact.tvPkgName;
			tvAppVersion = compact.tvVersion;
			tvAppTime = compact.tvApptime;
			tvAppSize = compact.tvAppsize;
			lin01 = compact.getRoot();
			tvCheckedTips = null;
		} else {
			AppitemDefaultBinding views = AppitemDefaultBinding.bind(row);
			appIcon = views.browseappitemImageView1;
			tvAppLabel = views.tvAppLabel;
			tvPkgName = views.tvPkgName;
			tvAppVersion = views.tvVersion;
			tvAppTime = views.tvApptime;
			tvAppSize = views.tvAppsize;
			lin01 = views.itemLinearLayoutShadows1;
			tvCheckedTips = layout == R.layout.appitem_accessibility
					? AppitemAccessibilityBinding.bind(row).checkBox11 : null;
		}
		ListFont.apply(tvAppLabel, tvPkgName, tvAppVersion, tvAppTime, tvAppSize, tvCheckedTips);
	}
}
