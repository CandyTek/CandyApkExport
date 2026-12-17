package com.jaredrummler.apkparser.parser;

import com.jaredrummler.apkparser.struct.xml.Attribute;
import com.jaredrummler.apkparser.struct.xml.XmlCData;
import com.jaredrummler.apkparser.struct.xml.XmlNamespaceEndTag;
import com.jaredrummler.apkparser.struct.xml.XmlNamespaceStartTag;
import com.jaredrummler.apkparser.struct.xml.XmlNodeEndTag;
import com.jaredrummler.apkparser.struct.xml.XmlNodeStartTag;
import com.jaredrummler.apkparser.utils.xml.XmlEscaper;

import java.util.List;

public class XmlTranslator implements XmlStreamer {

	private StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
	private XmlNamespaces namespaces = new XmlNamespaces();
	private boolean isLastStartTag;
	private int shift;

	@Override
	public void onStartTag(XmlNodeStartTag xmlNodeStartTag) {
		if (isLastStartTag) {
			sb.append(">\n");
		}
		appendShift(shift++);
		sb.append('<');
		if (xmlNodeStartTag.getNamespace() != null) {
			String prefix = namespaces.getPrefixViaUri(xmlNodeStartTag.getNamespace());
			if (prefix != null) {
				sb.append(prefix).append(':');
			} else {
				sb.append(xmlNodeStartTag.getNamespace()).append(':');
			}
		}
		sb.append(xmlNodeStartTag.getName());// 这个是tab头，比如 activity intent-filter

		List<XmlNamespaces.XmlNamespace> nps = namespaces.consumeNameSpaces();
		if (!nps.isEmpty()) {
			for (XmlNamespaces.XmlNamespace np : nps) {
				sb.append(" xmlns:")
						.append(np.prefix)
						.append("=\"")
						.append(np.uri)
						.append("\"");
			}
		}
		isLastStartTag = true;

		for (Attribute attribute : xmlNodeStartTag.getAttributes().value()) {
			//onAttribute(attribute,xmlNodeStartTag.getName().equals("uses-permission"));
			onAttribute(attribute,xmlNodeStartTag.getAttributes().size()==1);// 此处修改██
		}
	}

	private void onAttribute(Attribute attribute,boolean a) {
		if(!a){sb.append('\n');appendShift(shift);}// 此处修改██
		else sb.append(' ');
		// 这上面是重点
		String namespace = this.namespaces.getPrefixViaUri(attribute.getNamespace());
		if (namespace == null) {
			namespace = attribute.getNamespace();
		}
		if (namespace != null && !namespace.isEmpty()) {
			sb.append(namespace).append(':');
		}
		String escapedFinalValue = XmlEscaper.escapeXml10(attribute.getValue());// 这是值 比如 true null 这些
		sb.append(attribute.getName()).append('=').append('"')
				.append(escapedFinalValue).append('"');
	}

	@Override
	public void onEndTag(XmlNodeEndTag xmlNodeEndTag) {
		--shift;
		if (isLastStartTag) {
			sb.append(" />\n");
		} else {
			appendShift(shift);
			sb.append("</");
			if (xmlNodeEndTag.getNamespace() != null) {
				sb.append(xmlNodeEndTag.getNamespace()).append(':');
			}
			sb.append(xmlNodeEndTag.getName());
			sb.append(">\n");// tab标签 尾部添加换行 如 </activity>\n
		}
		isLastStartTag = false;
	}

	@Override
	public void onCData(XmlCData xmlCData) {
		appendShift(shift);
		sb.append(xmlCData.getValue()).append('\n');
		isLastStartTag = false;
	}

	@Override
	public void onNamespaceStart(XmlNamespaceStartTag tag) {
		this.namespaces.addNamespace(tag);
	}

	@Override
	public void onNamespaceEnd(XmlNamespaceEndTag tag) {
		this.namespaces.removeNamespace(tag);
	}

	private void appendShift(int shift) {
		for (int i = 0; i < shift; i++) {
			sb.append('\t');
		}
	}

	public String getXml() {
		return sb.toString();
	}
}
