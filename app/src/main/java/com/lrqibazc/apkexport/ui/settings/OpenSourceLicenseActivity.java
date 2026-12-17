package com.lrqibazc.apkexport.ui.settings;

import com.lrqibazc.apkexport.databinding.ListitemOpenSourceBinding;

import com.lrqibazc.apkexport.databinding.ActivityLicenceBinding;

import com.lrqibazc.apkexport.util.AppUtil;
import com.lrqibazc.apkexport.util.BitmapUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;

//███████████████ 索引　索引　索引 ███████████████

// onCreate()
// get_View()
// View_Holder()

// ListView列表_点击事件

// 菜单_方法相关

//███████████████ 索引　索引　索引 ███████████████

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;

import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.SettingUtil;

import java.util.HashMap;
import java.util.Objects;

public class OpenSourceLicenseActivity extends Activity {
	private ActivityLicenceBinding binding;
	private static final String TAG = "OpenSourceLicenseActivity";
	private ListView listview;
	private boolean firstWindowFocusChanged = true;
	private MyAdapter myAdapter;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// 更改主题
		setTheme(SettingUtil.mainTheme);
		ThemeUtil.setScrollHide(this,0);
		binding = ActivityLicenceBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		ThemeUtil.setScrollHide(this,1);

		// 调整界面细节
		ThemeUtil.setMDTheme(this);
		ThemeUtil.setActionBarHomeIndicator(this);

		listview = binding.listviewApp2333;
		listview.setFastScrollEnabled(false);
		myAdapter = new MyAdapter(this, getIcons(this));
		listview.setAdapter(myAdapter);
		listview.setOnItemClickListener((parent, view, position, id) -> {
			// ListView列表_点击事件
			myAdapter.isExpandDetail[position] = !myAdapter.isExpandDetail[position];
			updateListItemExpand(position, myAdapter.isExpandDetail[position]);
		});
	}

	//██ 获取项目的所有图标 ██
	private static HashMap<Integer, Bitmap> getIcons(Context c){
		HashMap<Integer, Bitmap> mapIcon = new HashMap<>();
		// 添加图标 Map
		int index = -1;
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_icons8),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.sourse_apkkit),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.sourse_fileshare2),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_github),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_sourse_jquery),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.sourse_undraw2),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_source_google_font),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_source_mdicon),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.sourse_iconfont),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_round_emoji_symbols_24),192));
		mapIcon.put(++index,BitmapUtil.drawableToBitmap(c.getDrawable(R.drawable.ic_round_ac_unit_24),192));
		return mapIcon;
	}

	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// 处理沉浸式
		if (firstWindowFocusChanged){
			firstWindowFocusChanged = false;
			if(SettingUtil.isTransTopBar) {
				// 设置高度 假标题栏
				ScreenUtil.setViewHeight(binding.topBarSpace,listview.getPaddingTop());
			}
		}
	}

	//██ 菜单_方法相关 ██
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	private static class MyAdapter extends BaseAdapter {
		private final LayoutInflater inflater;
		private final Context context;
		private final HashMap<Integer, Bitmap> mapIcon;
		private final boolean[] isExpandDetail;

		public MyAdapter(Context context, HashMap<Integer, Bitmap> map){
			this.context = context;
			this.inflater = LayoutInflater.from(context);
			this.mapIcon = map;
			this.isExpandDetail = new boolean[getCount()];
		}

		@Override
		public int getCount() {
			return projectName.length;
		}

		@Override
		public Object getItem(int position) {
			return null;
		}

		@Override
		public long getItemId(int position) {
			return 0;
		}

		@Override
		public View getView(int i, View convertView, ViewGroup parent) {
			ListitemOpenSourceBinding row;
			if (convertView == null) {
				row = ListitemOpenSourceBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
				convertView = row.getRoot();
				convertView.setTag(row);
			} else {
				row = (ListitemOpenSourceBinding) convertView.getTag();
			}
			row.itemOpenBtn.setOnClickListener(view -> AppUtil.openBrowser(context, projectUri[i]));
			row.itemImageView1.setImageBitmap(mapIcon.get(i));

			row.tvLabel.setText(projectName[i]);
			row.tvMore.setText(projectMore[i]);
			if(isExpandDetail[i]){
				row.tvDetail.setVisibility(View.VISIBLE);
				row.tvDetail.setText(projectDetail[i]);
			}else{
				row.tvDetail.setVisibility(View.GONE);
			}

			return convertView;
		}

	}

	//██ 仅单独更新 TextView控件的展开状态 ██
	private void updateListItemExpand(final int position,final boolean isExpand) {
		//第一个可见的位置 //最后一个可见的位置
		int firstVisiblePosition = listview.getFirstVisiblePosition();
		//在看见范围内才更新，不可见的滑动后自动会调用getView方法更新
		if (position >= firstVisiblePosition && position <= listview.getLastVisiblePosition()) {
			//获取指定位置view对象
			View convertView = listview.getChildAt(position - firstVisiblePosition);
			if (convertView == null) return;
			ListitemOpenSourceBinding row = (ListitemOpenSourceBinding) convertView.getTag();
			if(isExpand){
				row.tvDetail.setVisibility(View.VISIBLE);
				row.tvDetail.setText(projectDetail[position]);
			}else{
				row.tvDetail.setVisibility(View.GONE);
			}
		}
	}

	private static final String[] projectName ={
			"ICONS8",
			"APK Kit",
			"FileShare",
			"APKParser",
			"PhotoView",
			"Showdown",
			"ZXing",
			"SmartRefreshLayout",
			"Commons FileUpload",
			"Commons IO",
			"download",
			"Waves",
			"jQuery",
			"unDraw",
			"Google Fonts",
			"Material Design Icons",
			"IconFont",
			"Logo",
			"Disable API"
	};

	private static final String[] projectMore ={
			"本软件图标来源于 ICONS8",
			"开源项目ghmxr/apkextractor",
			"开源项目uebian/FileShare",
			"jaredrummler/APKParser · BSD-3-Clause，保留本地文件的 Apache 声明",
			"bm-x/PhotoView · 本地修改版，上游授权范围待确认",
			"开源项目showdownjs/showdown",
			"开源项目zxing/zxing",
			"开源项目scwang90/SmartRefreshLayout",
			"开源项目apache/commons-fileupload",
			"开源项目apache/commons-io",
			"开源项目rndme/download",
			"开源项目fians/Waves",
			"开源项目jQuery",
			"部分插画来源于 unDraw",
			"多数交互图标来源于 Google Fonts",
			"多数交互图标来源于 Templarian/MaterialDesign",
			"多数交互图标来源于 IconFont，已与部分作者取得许可",
			"软件内出现的商标属于其合法持有人",
			"黑阈 brevent-protocol-base 3.0.7 · 二进制再分发授权待确认",
	};
	//"由黑阈、冰箱、Shizuku 提供冻结API",
//"https://icons8.com/icons/authors/E5Hm3QPzgyLi/lafs/external-icematte-lafs/external-it-icematte-lafs",
	private static final String[] projectUri ={
			"https://icons8.com",
			"https://github.com/ghmxr/apkextractor",
			"https://github.com/uebian/FileShare",
			"https://github.com/jaredrummler/APKParser",
			"https://github.com/bm-x/PhotoView",
			"https://github.com/showdownjs/showdown",
			"https://github.com/zxing/zxing",
			"https://github.com/scwang90/SmartRefreshLayout",
			"https://github.com/apache/commons-fileupload",
			"https://github.com/apache/commons-io",
			"https://github.com/rndme/download",
			"https://github.com/fians/Waves",
			"https://jquery.com/",
			"https://undraw.co/illustrations",
			"https://fonts.google.com",
			"https://github.com/Templarian/MaterialDesign",
			"https://www.iconfont.cn",
			"https://baike.baidu.com/item/logo",
			"https://github.com/brevent/brevent-disabled"
	};

	private static final String[] projectDetail = {
	"Image License\n\na. Icons8 and its' subsidiaries grant the User or Licensee a worldwide, non-exclusive, " +
	"non-transferable right to use; modify; or reproduce images; icons; photographs; and illustrations subject to restrictions or limitations as " +
	"provided within this Licensing Agreement.\n\nFree and paid account holders may provide the third parties with the final product containing the " +
	"Licensed Materials, if the third party agrees to the same terms and conditions (this document) as the Licensee. It is the Licensee’s " +
	"responsibility to include a copy of the terms and conditions (this document) when providing third parties with the final product. Licensees " +
	"are obligated to make third parties aware of the rules for crediting and distributing Licensed Materials stated in previous paragraphs.\n\n" +
	"There is no restriction on personal or commercial use of any kind providing:\n\nI. Free Account Holders\n\nFree Account Holders must not make " +
	"derivative copies of any icons or music accessed, used, or downloaded from our website; however, Free Account Holders may use Icons8 Desktop " +
	"Tools (Photo Creator, Ouch Creator, Icon Effects, OMGIMG, Pichon, Lunacy) to modify or change illustrations or photographs.\n\nFree Account " +
	"Holders must provide two hyperlinks to Licensed Materials used or embedded in a website or social media site as generated by the Icons8 website " +
	"(or subsidiary site). One link shall be to the Icons8 website, and a secondary link to the location of the downloaded work, icon, photograph, " +
	"illustration, or music. To maintain Free Account Holder status usage must comply with terms of this Agreement.\n\nII.Paid Users/Licensees\n\n" +
	"All paid Users and Licensees may make changes to photographs using our Photo Creator: https://photos.icons8.com/creator, including but not " +
	"limited to derivative copies.\n\nAll paid Users and Licensees may make changes to or derivative copies of all Licensed Material found on the " +
	"Icons8 website or subsidiary website including but not limited to: icons; illustrations; photographs; and music.\n\nA User or Licensee may " +
	"not resell or distribute Licensed Materials as stand-alone files (Example: Separate icon files in SVG format) without the express written " +
	"consent of Icons8.\n\nA User or Licensee is prohibited from exporting, distributing, or otherwise sharing our Licensed Content and Materials " +
	"as stand-alone files (separating, reverse engineering, or making derivative copies of our Licensed Materials).\n\nb. Images and Licensed " +
	"Materials may be used in any manner without restriction as to the number of copies, or personal or commercial usage provided such usage " +
	"complies with provisions within this Agreement.\n\nc. The Licensee acknowledges that Icons8 retains all rights, title, and interest in " +
	"copyrighted illustrations, icons, photographs, music, or other media created by Icons8 staff; employees; or agents. Independent artists " +
	"that create icons; photographs;\nmusic; or other Licensed Material for sale or distribution on the Icons8 website retain full rights of ownership " +
	"and interest in their original works as provided herein.\n\nhttps://intercom.help/icons8-7fb7577e8170/en/articles/5534926-universal-multime" +
	"dia-licensing-agreement-for-icons8",
	//██ ICONS8
	"Copyright (C) 2022  MXR:https://github.com/ghmxr/apkextractor\n\n" +
	"This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by" +
	" the Free Software Foundation, either version 3 of the License, or (at your option) any later version.\n\n" +
	"This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of " +
	"MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.\n\n" +
	"You should have received a copy of the GNU General Public License along with this program.  If not, see <http://www.gnu.org/licenses/>.\n" +
	"Also add information on how to contact you by electronic and paper mail." +
	"\n\nhttps://github.com/ghmxr/apkextractor/blob/master/LICENSE",
	//██ APK Kit
	"GNU General Public License v3.0\n\n" +
	"Copyright (C) 2018  Bocheng Zou\n\n" +
	"This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version" +
	" 3 of the License, or (at your option) any later version.\n\nThis program is distributed in the hope that it will be useful,but WITHOUT ANY WARRANTY; without even the implied" +
	" warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.\n\nYou should have received a copy of the GNU General" +
	" Public License along with this program.  If not, see <http://www.gnu.org/licenses/>.\n\nAlso add information on how to contact you by electronic and paper mail." +
	"\n\nhttps://github.com/uebian/FileShare/blob/master/LICENSE",
	//██ FileShare
	"Apk-Parser License\n\n" +
	"Copyright (c) 2015, Jared Rummler\n" +
	"Copyright (c) 2015, Liu Dong\n" +
	"All rights reserved.\n\n" +
	"Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:\n\n" +
	" - Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.\n" +
	" - Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the " +
	"documentation and/or other materials provided with the distribution.\n" +
	" - Neither the name of the <ORGANIZATION> nor the names of its contributors may be used to endorse or promote products derived from this software without specific prior written permission.\n" +
	"\nTHIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO," +
	" THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CON" +
	"TRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUR" +
	"EMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY," +
	" WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF" +
	" ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.\n\nhttps://github.com/jaredrummler/APKParser/blob/master/LICENSE.txt",
	//██ APKParser
	"The GitHub project license was not found. If there is any infringement, please contact me and I will deal with it in time. Find the following in the code" +
	" possibly a license:\n\n" +
	"//licenses {\n" +
	"//license {\n" +
	"//name 'The Apache Software License, Version 2.0'\n" +
	"//url 'http://www.apache.org/licenses/LICENSE-2.0.txt'\n" +
	"//}\n" +
	"//}\n\n" +
	"https://github.com/bm-x/PhotoView/blob/master/library/build.gradle",
	//██ PhotoView
	"MIT License\n\n" +
	"Copyright (c) 2018,2021 ShowdownJS\n\n" +
	"Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (" +
	"the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, " +
	"distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the " +
	"following conditions:\n\n" +
	"The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\n" +
	"THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF " +
	"MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY " +
	"CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE " +
	"OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.\n\nhttps://github.com/showdownjs/showdown/blob/master/LICENSE",
	//██ Showdown
	"Apache License 2.0\n\n" +
	"Copyright (c) 2005 Sun Microsystems, Inc.\n" +
	"Copyright © 2010-2014 University of Manchester\n" +
	"Copyright © 2010-2015 Stian Soiland-Reyes\n" +
	"Copyright © 2015 Peter Hull\n" +
	"All Rights Reserved.\n" +
	"\nRedistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:\n" +
	"\n- Redistribution of source code must retain the above copyright notice, this list of conditions and the following disclaimer.\n" +
	"\n- Redistribution in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation " +
	"and/or other materials provided with the distribution.\n" +
	"\nNeither the name of Sun Microsystems, Inc. or the names of contributors may be used to endorse or promote products derived from this software without specific prior written permission.\n" +
	"\nThis software is provided \"AS IS,\" without a warranty of any kind. ALL EXPRESS OR IMPLIED CONDITIONS, REPRESENTATIONS AND WARRANTIES, INCLUDING ANY IMPLIED WARRANTY OF MERCHANTABILITY" +
	", FITNESS FOR A PARTICULAR PURPOSE OR NON-INFRINGEMENT, ARE HEREBY EXCLUDED. SUN MIDROSYSTEMS, INC. (\"SUN\") AND ITS LICENSORS SHALL NOT BE LIABLE FOR ANY DAMAGES SUFFERED BY " +
	"LICENSEE AS A RESULT OF USING, MODIFYING OR DISTRIBUTING THIS SOFTWARE OR ITS DERIVATIVES. IN NO EVENT WILL SUN OR ITS LICENSORS BE LIABLE FOR ANY LOST REVENUE, PROFIT OR DATA, " +
	"OR FOR DIRECT, INDIRECT, SPECIAL, CONSEQUENTIAL, INCIDENTAL OR PUNITIVE DAMAGES, HOWEVER CAUSED AND REGARDLESS OF THE THEORY OF LIABILITY, ARISING OUT OF THE USE OF OR INABILITY " +
	"TO USE THIS SOFTWARE, EVEN IF SUN HAS BEEN ADVISED OF THE POSSIBILITY OF SUCH DAMAGES.\n" +
	"\nYou acknowledge that this software is not designed or intended for use in the design, construction, operation or maintenance of any nuclear facility." +
	"\n\nhttps://github.com/zxing/zxing/blob/master/LICENSE",
	//██ ZXing
	"Apache License 2.0\n\nCopyright 2017 scwang90\n" +
	"\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the" +
	" License. You may obtain a copy of the License at\n" +
	"\nhttp://www.apache.org/licenses/LICENSE-2.0\n" +
	"\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an" +
	" \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific" +
	" language governing permissions and limitations under the License." +
	"\n\nhttps://github.com/scwang90/SmartRefreshLayout/blob/main/LICENSE",
	//██ SmartRefreshLayout
	"This code is under the Apache Licence v2.\n\nApache Commons FileUpload\nCopyright 2002-2025 The Apache Software Foundation\n\n" +
	"This product includes software developed at\n" +
	"The Apache Software Foundation (https://www.apache.org/).\n\nhttps://github.com/apache/commons-fileupload/blob/master/NOTICE.txt",
	//██ Commons FileUpload
	"This code is under the Apache Licence v2.\n\nApache Commons IO\nCopyright 2002-2025 The Apache Software Foundation\n\n" +
	"This product includes software developed at\n" +
	"The Apache Software Foundation (https://www.apache.org/).\n\nhttps://github.com/apache/commons-io/blob/master/NOTICE.txt",
	//██ Commons IO
	"MIT License\n\nCopyright (c) 2016 dandavis\n" +
	"\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without" +
	" restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to " +
	"whom the Software is furnished to do so, subject to the following conditions:\n" +
	"\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n" +
	"\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE " +
	"AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE," +
	" ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.\n\nhttps://github.com/rndme/download/blob/master/LICENSE.md",
	//██ download
	"The MIT License (MIT)\n\nCopyright (c) 2014-2018 Alfiana E. Sibuea\n\n" +
	"Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction" +
	", including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is " +
	"furnished to do so, subject to the following conditions:\n" +
	"\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n" +
	"\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND " +
	"NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT " +
	"OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.\n\nhttps://github.com/fians/Waves/blob/master/LICENSE",
	//██ Waves
	"MIT License\n\nCopyright (c) JS Foundation and other contributors\n" +
	"\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without" +
	" restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to " +
	"whom the Software is furnished to do so, subject to the following conditions:\n" +
	"\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n" +
	"\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE " +
	"AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE," +
	" ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.\n\nhttps://jquery.org/license",
	//██ jQuery
	"unDraw License\n\n" +
	"Copyright 2022 Katerina Limpitsouni\n" +
	"All images, assets and vectors published on unDraw can be used for free. You can use them for noncommercial and commercial purposes. You do not need to ask permission from or provide " +
	"credit to the creator or unDraw.\n\n" +
	"More precisely, unDraw grants you an nonexclusive, worldwide copyright license to download, copy, modify, distribute, perform, and use the assets provided from unDraw for free, including" +
	" for commercial purposes, without permission from or attributing the creator or unDraw. This license does not include the right to compile assets, vectors or images from unDraw to " +
	"replicate a similar or competing service, in any form or distribute the assets in packs or otherwise. This extends to automated and non-automated ways to link, embed, scrape, search " +
	"or download the assets included on the website without our consent.\n\n" +
	"Regarding brand logos that are included:\n" +
	"Are registered trademarks of their respected owners. Are included on a promotional basis and do not represent an association with unDraw or its users. Do not indicate any kind of " +
	"endorsement of the trademark holder towards unDraw, nor vice versa. Are provided with the sole purpose to represent the actual brand/service/company that has registered the trademark " +
	"and must not be used otherwise.\n\nhttps://undraw.co/license",
	//██ unDraw
	"- SIL Open Font License (OFL)" +
	"\n\n- APACHE LICENSE, VERSION 2.0" +
	"\n\n- Ubuntu font licence" +
	"\n\nhttps://developers.google.com/fonts/faq#can_i_use_any_font_in_a_commercial_product" +
	"\n\nhttps://scripts.sil.org/cms/scripts/page.php?site_id=nrsi&id=OFL" +
	"\n\nhttps://www.apache.org/licenses/LICENSE-2.0" +
	"\n\nhttps://ubuntu.com/legal/font-licence",
	//██ Google Fonts
	"Pictogrammers Free License\n\n" +
	"This icon collection is released as free, open source, and GPL friendly by the [Pictogrammers](http://pictogrammers.com/) icon group. " +
	"You may use it for commercial projects, open source projects, or anything really.\n\n" +
	"# Icons: Apache 2.0 (https://www.apache.org/licenses/LICENSE-2.0)\n" +
	"Some of the icons are redistributed under the Apache 2.0 license. All other icons are either redistributed under their respective " +
	"licenses or are distributed under the Apache 2.0 license.\n\n" +
	"# Fonts: Apache 2.0 (https://www.apache.org/licenses/LICENSE-2.0)\n" +
	"All web and desktop fonts are distributed under the Apache 2.0 license. Web and desktop fonts contain some icons that are " +
	"redistributed under the Apache 2.0 license. All other icons are either redistributed under their respective licenses " +
	"or are distributed under the Apache 2.0 license.\n\n# Code: MIT (https://opensource.org/licenses/MIT)\n" +
	"The MIT license applies to all non-font and non-icon files.\n\nhttps://github.com/Templarian/MaterialDesign/blob/master/LICENSE",
	//██
	"iconfont 法律声明\n\n" +
	"4. iconfont个人公共库旨在给广大用户提供更广阔的学习交流环境和更便利的体验，用户选择生成个人公共库即意味着同意授权其他用户浏览、收藏、下载对应个人公共库及库内所有信息，亦同意授权iconfont平台出于传递更多信息之目的" +
	"免费转载、推荐、引用对应个人公共库的部分或全部内容。请用户保持个人公共库图标/插画设计的原创性，或者已经自相关知识产权权利人处获得充分授权，避免产生不必要的纠纷。\n" +
	"\n5. 用户如需出于商业目的使用iconfont平台任意个人公共库中的任意图标/插画，均应事先获得相关知识产权权利人的授权，以避免产生不必要的纠纷。\n" +
	"\n6. iconfont平台提供的官方图标库/官方插画库仅供广大用户交流学习使用，未经iconfont或其关联公司书面授权许可，不得用于任何商业用途。\n" +
	"\n7. iconfont尊重知识产权，如知识产权权利人认为iconfont平台内容（包括但不限于用户自行上传的信息）涉嫌侵权，可以通过iconfont平台网站下方公布的联系方式联系iconfont提出书面通知，iconfont收到后将及时处理。\n\n" +
	"https://mos.m.taobao.com/iconfont-legal-agreement\n\n- 如图标侵犯到您的权益，请联系我们，我们会立刻处理",
	//██ IconFont
	"Logos are for informational purposes only and not for commercial use. If this inadvertently violates your rights, please contact us and we will deal with it immediately.\n\n" +
	"商标仅供传递信息之用，非商务用途。如无意侵犯到您的权益，请联系我们，我们会立刻处理。",
	//██ Logo
	"https://github.com/brevent/brevent-disabled"
	//██ Disable API
	};

	//██ Activity销毁时，应释放 Bitmap ██
	@Override
	protected void onDestroy() {
		//mapIconsBitmap.get(o)!=null &&
		for (Integer o : myAdapter.mapIcon.keySet()) {
			if (!Objects.requireNonNull(myAdapter.mapIcon.get(o)).isRecycled()) Objects.requireNonNull(myAdapter.mapIcon.get(o)).recycle();
		}
		Runtime.getRuntime().gc();
		super.onDestroy();
	}
}
