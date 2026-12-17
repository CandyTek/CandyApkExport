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

// All linear row styles expose the default IDs. Card 8 has a RelativeLayout root.
public final class AppRowViews {
	public final ImageView appIcon;
	public final TextView tvAppLabel, tvPkgName, tvAppVersion, tvAppTime, tvAppSize, tvCheckedTips;
	public final LinearLayout lin01;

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
	}
}
