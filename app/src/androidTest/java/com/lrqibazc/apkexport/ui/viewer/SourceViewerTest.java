package com.lrqibazc.apkexport.ui.viewer;

import android.content.Context;
import android.content.Intent;
import android.webkit.WebView;
import java.util.concurrent.atomic.AtomicBoolean;

import androidx.test.platform.app.InstrumentationRegistry;

import com.jaredrummler.apkparser.ApkParser;
import com.jaredrummler.apkparser.parser.XmlTranslator2;
import com.lrqibazc.apkexport.R;
import com.lrqibazc.apkexport.testing.Ui;

import org.junit.Test;

public class SourceViewerTest {
	@Test public void platformReaderRejectsMissingEntriesAndCanReadAgain() throws Exception {
		android.content.Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
		XmlTranslator2 reader = new XmlTranslator2();
		String pkg = context.getPackageName();
		String manifest = reader.getXml(context, pkg, "AndroidManifest.xml");
		org.junit.Assert.assertTrue(manifest.contains("package=\"" + pkg + "\""));
		try {
			reader.getXml(context, pkg, "res/xml/does_not_exist.xml");
			org.junit.Assert.fail("Missing entry returned a partial document");
		} catch (java.io.IOException expected) {
			// The viewer must keep export disabled for a missing document.
		}
		org.junit.Assert.assertEquals(manifest, reader.getXml(context, pkg, "AndroidManifest.xml"));
	}

	@Test public void recreateThenExportTheUnescapedManifestWithoutOverwriting() throws Exception {
		Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
		org.junit.Assume.assumeTrue(app.getPackageName().endsWith(".p2test"));
		java.io.File folder = new java.io.File(app.getExternalFilesDir(null), "xml-" + System.nanoTime());
		String relative = folder.getPath().substring(android.os.Environment.getExternalStorageDirectory().getPath().length());
		Intent intent = new Intent().putExtra("mainTheme", R.style.DarkMode01)
				.putExtra("app", app.getPackageManager().getPackageInfo(app.getPackageName(), 0))
				.putExtra("xml", "AndroidManifest.xml").putExtra("xmlParser", 0).putExtra("mailFolderDir", relative);
		int expectedLength;
		try (ApkParser parser = ApkParser.create(app.getApplicationInfo())) {
			expectedLength = parser.getManifestXml().getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
		}
		org.junit.Assert.assertTrue(expectedLength > 0);
		SourceViewerActivity first = Ui.launch(SourceViewerActivity.class, intent);
		android.app.Instrumentation runner = InstrumentationRegistry.getInstrumentation();
		SourceViewerActivity screen = first;
		try {
			for (int i = 0; i < 2; i++) {
				SourceViewerActivity current = screen;
				Ui.await("rendered manifest", () -> {
					WebView view = current.findViewById(R.id.source_view);
					return view != null && view.getContentHeight() > 0 && view.getProgress() == 100;
				});
				AtomicBoolean highlighted = new AtomicBoolean();
				Ui.await("offline syntax highlighting in dark mode", () -> {
					WebView page = current.findViewById(R.id.source_view);
					page.evaluateJavascript("!!document.querySelector('pre.prettyprinted span')",
							result -> highlighted.set("true".equals(result)));
					return highlighted.get();
				});
				runner.runOnMainSync(() -> {
					WebView view = current.findViewById(R.id.source_view);
					org.junit.Assert.assertFalse(view.getSettings().getAllowFileAccess());
					org.junit.Assert.assertFalse(view.getSettings().getAllowContentAccess());
					org.junit.Assert.assertTrue(view.getSettings().getBlockNetworkLoads());
					current.btnExportXml();
				});
				java.io.File file = new java.io.File(folder, i == 0 ? "Xml/AndroidManifest.xml" : "Xml/AndroidManifest(1).xml");
				Ui.await("complete raw XML", () -> file.length() == expectedLength);
				if (i == 0) screen = Ui.recreate(current, SourceViewerActivity.class);
			}
			java.io.File original = new java.io.File(folder, "Xml/AndroidManifest.xml");
			java.io.File copy = new java.io.File(folder, "Xml/AndroidManifest(1).xml");
			org.junit.Assert.assertArrayEquals(com.lrqibazc.apkexport.util.FileUtil.fileHashes(original),
					com.lrqibazc.apkexport.util.FileUtil.fileHashes(copy));
			try (java.io.FileInputStream in = new java.io.FileInputStream(copy)) {
				org.junit.Assert.assertEquals('<', in.read());
			}
		} finally {
			if (screen != null) Ui.finish(screen);
			com.lrqibazc.apkexport.util.FileUtil.deleteFolder(folder);
		}
	}

	@Test public void textEntryCanBeReopenedWithoutStaticData() {
		Context fixture = InstrumentationRegistry.getInstrumentation().getContext();
		Intent intent = new Intent().putExtra(TextViewerActivity.APK, fixture.getApplicationInfo().sourceDir)
				.putExtra(TextViewerActivity.ENTRY, "assets/preview.md");
		TextViewerActivity screen = Ui.launch(TextViewerActivity.class, intent);
		try {
			for (int i = 0; i < 2; i++) {
				TextViewerActivity page = screen;
				Ui.await("plain text preview", () -> ((android.widget.TextView) page.findViewById(R.id.txtEdit))
						.getText().toString().startsWith("# Local preview"));
				if (i == 0) screen = Ui.recreate(page, TextViewerActivity.class);
			}
		} finally {
			Ui.finish(screen);
		}
		TextViewerActivity missing = Ui.launch(TextViewerActivity.class,
				intent.putExtra(TextViewerActivity.ENTRY, "missing.txt"));
		try {
			Ui.await("missing text", () -> ((android.widget.TextView) missing.findViewById(R.id.txtEdit))
					.getText().toString().equals(missing.getString(R.string.text_unavailable)));
		} finally {
			Ui.finish(missing);
		}
	}

	@Test public void markdownKeepsFormattingWithoutExternalContent() throws Exception {
		Context fixture = InstrumentationRegistry.getInstrumentation().getContext();
		Intent intent = new Intent()
				.putExtra("app", fixture.getPackageManager().getPackageInfo(fixture.getPackageName(), 0))
				.putExtra("xml", "assets/preview.md").putExtra("markdown", true);
		SourceViewerActivity page = Ui.launch(SourceViewerActivity.class, intent);
		try {
			AtomicBoolean rendered = new AtomicBoolean();
			Ui.await("local Markdown without active content", () -> {
				WebView view = page.findViewById(R.id.source_view);
				view.evaluateJavascript("!!document.querySelector('#result h1') && "
						+ "!!document.querySelector('#result strong') && "
						+ "!document.querySelector('#result img, #result a[href], #result [style]')",
						result -> rendered.set("true".equals(result)));
				return rendered.get();
			});
		} finally {
			Ui.finish(page);
		}
	}

	@Test public void closeWhileLoadingThenViewManifestAgain() throws Exception {
		Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
		Intent intent = new Intent()
				.putExtra("app", app.getPackageManager().getPackageInfo(app.getPackageName(), 0))
				.putExtra("xml", "AndroidManifest.xml");
		for (int mode : new int[]{10, 0}) {
			intent.putExtra("xmlParser", mode);
			SourceViewerActivity screen = Ui.launch(SourceViewerActivity.class, intent);
			try {
				if (mode == 0) {
					Ui.await("manifest rendering", () -> {
						WebView view = screen.findViewById(R.id.source_view);
						return view.getContentHeight() > 0 && view.getProgress() == 100;
					});
				}
			} finally {
				Ui.finish(screen);
			}
		}
	}
}
