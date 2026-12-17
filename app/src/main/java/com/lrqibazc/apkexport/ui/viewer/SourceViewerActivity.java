package com.lrqibazc.apkexport.ui.viewer;

import java.util.concurrent.Executors;

import java.util.concurrent.ExecutorService;

import com.lrqibazc.apkexport.databinding.ActivitySourceViewerBinding;

import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.ScreenUtil;
import com.lrqibazc.apkexport.util.ThemeUtil;
import com.lrqibazc.apkexport.util.SettingUtil;

import com.lrqibazc.apkexport.ui.base.BaseActivity;

import android.annotation.SuppressLint;
import android.app.ActionBar;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Html;
import android.text.TextUtils;
import android.util.JsonReader;
import android.util.JsonToken;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.RelativeLayout;
import android.widget.Space;

import com.jaredrummler.apkparser.ApkParser;
import com.jaredrummler.apkparser.parser.XmlTranslator2;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.util.ShowToast;
import com.lrqibazc.apkexport.view.MyWebView;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

public class SourceViewerActivity extends BaseActivity {
	private ActivitySourceViewerBinding binding;
	private MyWebView webView;
	private RelativeLayout rel1;
	private WebSettings ws;

	private PackageInfo app;
	private final ExecutorService reader = Executors.newSingleThreadExecutor();
	private String previewScript;
	private String sourceCodeText;				// 当前文件的 源 String 文本
	private String rawXml;				// 当前文件的 源 String 文本
	private String xml;							// 压缩包相关， 目标文件路径
	private int navHeight;
	private boolean xmlViewerMode;				// 设置项
	private boolean mIsTransNavBar;				// 设置项
	private boolean mIsDarkMode1 =false;		// 设置项
	private boolean isMD;						// 传进来的文件为 MD 文档
	private boolean isWebBrowser;						// 传进来的文件为 MD 文档
	private boolean firstWindowFocusChanged = true;		// 方法第一次执行 onWindowFocusChanged
	private boolean mIsTransTopBar;
	private int xmlParserMode;
	private String mBackupFolder;

	@SuppressLint("SetJavaScriptEnabled")
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		//更改主题
		Intent temp = getIntent();
		int theme = temp.getIntExtra("mainTheme", R.style.WhiteTheme);
		app = temp.getParcelableExtra("app");
		xml = temp.getStringExtra("xml");
		xmlParserMode = temp.getIntExtra("xmlParser", 10);
		isMD = temp.getBooleanExtra("markdown", false);
		isWebBrowser = temp.getBooleanExtra("WebBrowser", false);
		mBackupFolder = temp.getStringExtra("mailFolderDir");
		setTheme(theme);
		boolean whiteTheme = (theme == R.style.WhiteTheme);
		mIsDarkMode1 = (theme == R.style.DarkMode01 || theme == R.style.DarkMode02);
		binding = ActivitySourceViewerBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());

		//获取设置项
		mIsTransNavBar = SettingUtil.transparentNavigation();            // 是否 开启导航栏透明
		if (mIsTransNavBar)
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode())
				mIsTransNavBar = false;
		mIsTransTopBar = SettingUtil.transparentTopBar(false);            // 是否 开启标题栏透明
		boolean mIsTransTopBarAll = SettingUtil.fullyTransparentTopBar();        // 是否 开启标题栏全透明
		if (mIsTransTopBarAll) mIsTransTopBar = true;
		boolean mIsDispMainTitleShadow = SettingUtil.showTitleShadow();// 是否 显示标题栏的阴影
		int mZoom1 = SettingUtil.xmlZoom();    // 获取 缩放大小
		xmlViewerMode = SettingUtil.highlightXml();                    // 是否 使用 mimeType 浏览模式 来打开 xml 文件
		boolean mIsStatusDark = SettingUtil.darkStatusBar();// 是否

		//调整界面细节
		float dpi = ScreenUtil.getDensity(this);
		ActionBar actionBar = getActionBar();
		actionBar.setTitle(xml);
		actionBar.setDisplayHomeAsUpEnabled(true);
		webView = binding.sourceView;
		webView.setVerticalScrollBarEnabled(true);

		if (((Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !xmlViewerMode) || isMD) && mIsDarkMode1)
			webView.setBackgroundColor(0xffaaaaaa);
		else if (mIsDarkMode1)
			webView.setBackgroundColor(0xff212121);

		navHeight = ScreenUtil.getNavigationBarHeight(this);
		rel1 = binding.xmlViewerRel1;
		ThemeUtil.setMDThemeUI(this, whiteTheme, mIsDarkMode1, mIsTransTopBar, mIsTransTopBarAll, mIsTransNavBar, mIsDispMainTitleShadow, mIsStatusDark);
		if (mIsTransTopBar) {
			rel1.setPadding(0, ScreenUtil.getStatusBarHeight(this) + (int) (56 * dpi), 0, 0);
		}

		//更改主界面 悬浮按钮的位置
		if (mIsTransNavBar) {
			Space mainFloatBtnDiv1 = binding.mainBlankSpace1;
			ViewGroup.LayoutParams params = mainFloatBtnDiv1.getLayoutParams();
			params.height = (int) (28 * dpi + navHeight);
			mainFloatBtnDiv1.setLayoutParams(params);
		}
		//

		//WebView 相关设置
		ws = webView.getSettings();
		ws.setDisplayZoomControls(false);        // 设置WebView 可缩放
		ws.setUseWideViewPort(true);
		ws.setBuiltInZoomControls(true);
		ws.setSupportZoom(true);
		ws.setJavaScriptEnabled(isWebBrowser || isMD || xmlViewerMode);
		ws.setAllowContentAccess(false);
		ws.setAllowFileAccess(false);
		ws.setAllowUniversalAccessFromFileURLs(false);
		ws.setAllowFileAccessFromFileURLs(false);
		ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
		ws.setBlockNetworkLoads(!isWebBrowser);
		// 设置无痕模式
		ws.setCacheMode(WebSettings.LOAD_NO_CACHE);    // 不要缓存
		ws.setDomStorageEnabled(false);
		ws.setDatabaseEnabled(false);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mIsDarkMode1 && !xmlViewerMode)
			ws.setForceDark(WebSettings.FORCE_DARK_ON);
		ws.setDefaultTextEncodingName("UTF-8");
		webView.setWebViewClient(webViewClient);
		webView.setInitialScale(mZoom1);        // 设置网页 初始的缩放等级

		// 开始 读取文件
		if (isWebBrowser) {
			String link = temp.getStringExtra("link");
			if (marketPage(link)) webView.loadUrl(link);
			else finish();
		} else {
			reader.execute(this::readDocument);
		}
	}

	private static boolean marketPage(String url) {
		return url != null && url.startsWith("https://www.wandoujia.com/apps/");
	}

	//██ 视图初始化完成后 ██
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus && firstWindowFocusChanged) {
			firstWindowFocusChanged = false;
			if (mIsTransNavBar) {
				navHeight = ScreenUtil.getNavigationBarHeight(this);
				ScreenUtil.setViewHeight(binding.mainBlankSpace1, (int) (28 * ScreenUtil.getDensity(this)) + navHeight);
			}
			// 给顶栏 占用一些空白位置 padding
			if(mIsTransTopBar || mIsTransNavBar) rel1.setPadding(0,binding.linFits.getPaddingTop(),0,0);
		}
	}

	private final WebViewClient webViewClient = new WebViewClient() {
		@Override public void onPageFinished(WebView view, String url) {
			if (isFinishing() || isDestroyed()) return;
			binding.progress.setVisibility(View.GONE);
			if (isWebBrowser) {
				if (marketPage(url)) parseSourceCode(view);
				else finish();
			} else if (isMD) {
				// Treat the input solely as data. Only inert formatting elements enter the live document.
				String script = "(function(text){var box=document.createElement('template');"
						+ "box.innerHTML=new showdown.Converter().makeHtml(text);"
						+ "var all=box.content.querySelectorAll('*');for(var i=all.length-1;i>=0;--i){"
						+ "var e=all[i];if(!/^(P|H[1-6]|HR|BR|BLOCKQUOTE|CODE|PRE|EM|STRONG|UL|OL|LI|A|DEL|"
						+ "TABLE|THEAD|TBODY|TR|TD|TH)$/.test(e.tagName)){"
						+ "e.parentNode.replaceChild(document.createTextNode(e.textContent),e);continue;}"
						+ "while(e.attributes.length)e.removeAttribute(e.attributes[0].name);}"
						+ "document.getElementById('result').appendChild(box.content);})("
						+ org.json.JSONObject.quote(sourceCodeText) + ")";
				view.evaluateJavascript(previewScript + "\n;" + script, null);
			} else if (xmlViewerMode) {
				view.evaluateJavascript(previewScript + "\n;window.prettyPrint()", null);
			}
		}

		@Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
			return !isWebBrowser || !marketPage(url);
		}

		@Override public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
			if (isWebBrowser && url.startsWith("https://")) return null;
			if (!isWebBrowser && url.startsWith("data:text/html;base64,")) return null;
			return new WebResourceResponse("text/plain", "UTF-8", null);
		}
	};

	@Override
	protected void onDestroy() {
		reader.shutdownNow();
		webView.stopLoading();
		webView.setWebViewClient(null);
		ViewGroup parent = (ViewGroup) webView.getParent();
		if (parent != null) parent.removeView(webView);
		webView.destroy();
		super.onDestroy();
	}

	private void parseSourceCode(WebView webView) {
		webView.evaluateJavascript("(function() {return ('<html>'+document.getElementsByTagName('html')[0].innerHTML+'</html>'); })();", html -> {
			if (isFinishing() || isDestroyed() || html == null) return;
			try (JsonReader reader = new JsonReader(new StringReader(html))) {
				reader.setLenient(true);
				if(reader.peek() == JsonToken.STRING) {
					String domStr = reader.nextString();
					if(!TextUtils.isEmpty(domStr)) {
						String version = com.lrqibazc.apkexport.ui.share.Market.WANDOUJIA.version(domStr);
						if (version != null) {
							Intent intent = new Intent();
							intent.putExtra("apkVersion", true);
							intent.putExtra("done", version);
							setResult(RESULT_OK,intent);
							finish();
							return;
						}
					}
				}
			} catch (IOException malformed) {
				// Report a missing market version below. Never log the response body.
			}
			Intent intent = new Intent();
			intent.putExtra("apkVersion",false);
			setResult(RESULT_OK,intent);
			finish();
		});
	}

	private void readDocument() {
		try {
			String raw;
			if (!isMD && xmlParserMode == 10) {
				raw = new XmlTranslator2().getXml(getApplicationContext(), app.packageName, xml);
			} else {
				try (ApkParser parser = ApkParser.create(app.applicationInfo)) {
					if (isMD) {
						byte[] bytes = parser.getFileData(xml);
						if (bytes == null) throw new IOException("Missing Markdown entry");
						raw = new String(bytes, StandardCharsets.UTF_8);
					} else {
						raw = "AndroidManifest.xml".equals(xml) ? parser.getManifestXml() : parser.transBinaryXml(xml);
					}
				}
			}
			if (TextUtils.isEmpty(raw)) throw new IOException("Empty document");
			String escaped = isMD ? "" : Html.escapeHtml(raw);
			// Some WebViews apply blockNetworkLoads before shouldInterceptRequest.
			// Read fixed packaged assets here and keep all local network loads disabled.
			String script = isMD ? asset("showdown.min.js") : xmlViewerMode ? asset("prettify.js") : "";
			String css = !isMD && xmlViewerMode ? asset(mIsDarkMode1 ? "sons-of-obsidian.css" : "github.css") : "";
			if (Thread.currentThread().isInterrupted()) return;
			runOnUiThread(() -> {
				if (isFinishing() || isDestroyed()) return;
				if (isMD) sourceCodeText = raw;
				else rawXml = raw;
				invalidateOptionsMenu();
				previewScript = script;
				showDocument(escaped, css);
			});
		} catch (Exception invalidDocument) {
			if (Thread.currentThread().isInterrupted()) return;
			runOnUiThread(() -> {
				if (isFinishing() || isDestroyed()) return;
				binding.progress.setVisibility(View.GONE);
				ShowToast.toast(this, getString(R.string.xml_unavailable));
			});
		}
	}

	private String asset(String name) throws IOException {
		try (java.io.Reader stream = new java.io.InputStreamReader(getAssets().open(name), StandardCharsets.UTF_8)) {
			StringBuilder data = new StringBuilder();
			char[] chars = new char[4096];
			int count;
			while ((count = stream.read(chars)) != -1) data.append(chars, 0, count);
			return data.toString();
		}
	}

	private void showDocument(String escaped, String css) {
		String colors = mIsDarkMode1 ? "color:#ddd;background:#212121" : "color:#222;background:white";
		String page = "<!doctype html><html><head><meta charset=utf-8>"
				+ "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; "
				+ "style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'\">"
				+ "<style>" + css + "\nbody{padding-bottom:" + (mIsTransNavBar ? navHeight : 0) + "px;" + colors + "}</style>"
				+ "</head><body>" + (isMD ? "<div id=result></div>"
				: "<pre class=\"prettyprint linenums\">" + escaped + "</pre>") + "</body></html>";
		webView.loadData(android.util.Base64.encodeToString(page.getBytes(StandardCharsets.UTF_8),
				android.util.Base64.NO_WRAP), "text/html", "base64");
	}

	//██ 重写返回按钮 ██
	@Override
	public void onBackPressed() {
		webView.clearHistory();
		//清除 表单数据
		webView.clearFormData();
		webView.clearCache(true);

		super.onBackPressed();
	}

	//██ 菜单 方法相关 ██
	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_xml_viewer, menu);
		menu.findItem(R.id.save1).setVisible(!isMD && !isWebBrowser).setEnabled(rawXml != null);
		return true;
	}
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		if (item.getItemId() == android.R.id.home) {
			this.finish();
			return true;
		}else if(item.getItemId() == R.id.save1){
			btnExportXml();
			return true;
		}else if(item.getItemId() == R.id.scrollbar1){
			webView.fastScrollMode = !webView.fastScrollMode;
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	public void btnExportXml(){
		if (rawXml == null) {
			ShowToast.toast(this, getString(R.string.xml_unavailable));
			return;
		}
		String folder = mBackupFolder != null ? mBackupFolder
				: com.lrqibazc.apkexport.util.SPUtil.exportFolder(this);
		File directory = new File(Environment.getExternalStorageDirectory() + folder, "Xml");
		reader.execute(() -> {
			try {
				exportXml(directory, xml, rawXml);
				showExportResult(getString(R.string.xml_saved));
			} catch (IOException | SecurityException failure) {
				showExportResult(com.lrqibazc.apkexport.util.FailureMessage.describe(this, failure));
			}
		});
	}

	private void showExportResult(String text) {
		runOnUiThread(() -> {
			if (!isFinishing() && !isDestroyed()) ShowToast.toast(this, text);
		});
	}

	static File exportXml(File directory, String source, String raw) throws IOException {
		String name = com.lrqibazc.apkexport.util.FileNames.toSafeFileName(source);
		String stem = name.toLowerCase(java.util.Locale.ROOT).endsWith(".xml")
				? name.substring(0, name.length() - 4) : "XML";
		File file = FileUtil.makeFilePath(directory.getPath(), stem, ".xml");
		try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
			out.write(raw.getBytes(StandardCharsets.UTF_8));
		} catch (IOException | SecurityException failure) {
			file.delete();
			throw failure;
		}
		return file;
	}
}
