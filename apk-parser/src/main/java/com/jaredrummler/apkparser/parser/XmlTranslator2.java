package com.jaredrummler.apkparser.parser;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;

import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/** Read compiled resources with the platform parser. Only return a complete document. */
public final class XmlTranslator2 {
	public String getXml(Context context, String pkg, String path)
			throws PackageManager.NameNotFoundException, IOException, XmlPullParserException {
		Resources resources = context.getPackageManager().getResourcesForApplication(pkg);
		try (XmlResourceParser xml = AppXml.open(resources.getAssets(), pkg, path)) {
			return render(xml);
		}
	}

	private static String render(XmlResourceParser xml) throws XmlPullParserException, IOException {
		StringBuilder out = new StringBuilder("<?xml version='1.0' encoding='utf-8'?>\n");
		int depth = 0;
		boolean start = false;
		for (int event = xml.getEventType(); event != XmlResourceParser.END_DOCUMENT; event = xml.next()) {
			if (event == XmlResourceParser.START_TAG) {
				if (start) out.append(">\n");
				indent(out, depth++);
				out.append('<').append(xml.getName());
				int count = xml.getAttributeCount();
				for (int i = 0; i < count; i++) {
					if (count == 1) out.append(' ');
					else indent(out.append('\n'), depth);
					out.append(xml.getAttributeName(i)).append("=\"").append(xml.getAttributeValue(i)).append('"');
				}
				start = true;
			} else if (event == XmlResourceParser.END_TAG) {
				depth--;
				if (start) out.append(" />\n");
				else {
					indent(out, depth);
					out.append("</").append(xml.getName()).append(">\n");
				}
				start = false;
			}
		}
		return out.toString();
	}

	private static void indent(StringBuilder out, int depth) {
		for (int i = 0; i < depth; i++) out.append('\t');
	}
}
