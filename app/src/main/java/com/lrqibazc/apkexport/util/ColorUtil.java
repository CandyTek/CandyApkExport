package com.lrqibazc.apkexport.util;

import android.graphics.Color;
import com.lrqibazc.apkexport.R;

/** Color helpers. */
public final class ColorUtil {
	private ColorUtil() {
	}

	//██ 将 颜色值 转化为 #RRGGBB ██
	public static String color2HexRGB(int color,boolean a) {
		// 转化为16进制字符串
		String R = Integer.toHexString(Color.red(color));
		String G = Integer.toHexString(Color.green(color));
		String B = Integer.toHexString(Color.blue(color));
		// 判断获取到的R,G,B值的长度 如果长度等于1 给R,G,B值的前边添0
		R = R.length() == 1 ? "0" + R : R;
		G = G.length() == 1 ? "0" + G : G;
		B = B.length() == 1 ? "0" + B : B;
		StringBuilder sb = new StringBuilder();
		if (a) {
			sb.append("#");
		}
		sb.append(R);
		sb.append(G);
		sb.append(B);
		return sb.toString();
	}

	//██ 将 颜色值 转化为 #RRGGBB ██
	public static String color2HexARGB(int color,boolean a) {
		// 转化为16进制字符串
		String A = Integer.toHexString(Color.alpha(color));
		String R = Integer.toHexString(Color.red(color));
		String G = Integer.toHexString(Color.green(color));
		String B = Integer.toHexString(Color.blue(color));
		// 判断获取到的R,G,B值的长度 如果长度等于1 给R,G,B值的前边添0
		A = A.length() == 1 ? "0" + A : A;
		R = R.length() == 1 ? "0" + R : R;
		G = G.length() == 1 ? "0" + G : G;
		B = B.length() == 1 ? "0" + B : B;
		StringBuilder sb = new StringBuilder();
		if (a) {
			sb.append("#");
		}
		sb.append(A);
		sb.append(R);
		sb.append(G);
		sb.append(B);
		return sb.toString();
	}

	public static String color2HexRGB(int color) {
		return color2HexRGB(color,false);
	}

	public static String color2HexARGB(int color) {
		return color2HexARGB(color,false);
	}

	/**
	 * 使颜色变暗
	 * colorToHSV这句语句有问题，如果是纯黑或纯白，会将颜色转成红色
	 * 所以需要加一个纯黑纯白判断
	 *
	 * @param base   base color
	 * @param amount amount between 0 and 100
	 * @return darken color
	 */
	public static int darken(int base,int amount) {
		float[] hsv = new float[3];
		if (Integer.toHexString(base).endsWith("ffffff")) {
			Color.colorToHSV(0xfffefefe,hsv);
		} else if (Integer.toHexString(base).endsWith("000000")) {
			Color.colorToHSV(0xff010101,hsv);
		} else {
			Color.colorToHSV(base,hsv);
		}
		float[] hsl = hsv2hsl(hsv);
		hsl[2] -= amount / 100f;
		if (hsl[2] < 0) {
			hsl[2] = 0f;
		}
		hsv = hsl2hsv(hsl);
		return Color.HSVToColor(hsv);
	}

	/**
	 * 给颜色 指定亮度
	 *
	 * @param base  base color
	 * @param level between 0.01 and 1
	 * @return darken color
	 */
	public static int getMaterialColorLevel(int base,float level) {
		float[] hsv = new float[3];
		if (Integer.toHexString(base).endsWith("ffffff")) {
			Color.colorToHSV(0xfffefefe,hsv);
		} else if (Integer.toHexString(base).endsWith("000000")) {
			Color.colorToHSV(0xff010101,hsv);
		} else {
			Color.colorToHSV(base,hsv);
		}
		float[] hsl = hsv2hsl(hsv);
		hsl[2] = level;
		hsv = hsl2hsv(hsl);
		return Color.HSVToColor(hsv);
	}

	public static int getLighten50(int base) {return getMaterialColorLevel(base,0.95f);}

	/**
	 * Converts HSV (Hue, Saturation, Value) color to HSL (Hue, Saturation, Lightness)
	 * Credit goes to xpansive
	 * https://gist.github.com/xpansive/1337890
	 *
	 * @param hsv HSV color array
	 * @return hsl
	 */
	public static float[] hsv2hsl(float[] hsv) {
		float hue = hsv[0];
		float sat = hsv[1];
		float val = hsv[2];

		//Saturation is very different between the two color spaces
		//If (2-sat)*val < 1 set it to sat*val/((2-sat)*val)
		//Otherwise sat*val/(2-(2-sat)*val)
		//Conditional is not operating with hue, it is reassigned!
		// sat*val/((hue=(2-sat)*val)<1?hue:2-hue)
		float nhue = (2f - sat) * val;
		float nsat = sat * val / (nhue < 1f ? nhue : 2f - nhue);
		if (nsat > 1f) {
			nsat = 1f;
		}

		return new float[]{
				//[hue, saturation, lightness]
				//Range should be between 0 - 1
				hue, //Hue stays the same

				// check nhue and nsat logic
				nsat,

				nhue / 2f //Lightness is (2-sat)*val/2
				//See reassignment of hue above
		};
	}

	/**
	 * Reverses hsv2hsl
	 * Credit goes to xpansive
	 * https://gist.github.com/xpansive/1337890
	 *
	 * @param hsl HSL color array
	 * @return hsv color array
	 */
	public static float[] hsl2hsv(float[] hsl) {
		float hue = hsl[0];
		float sat = hsl[1];
		float light = hsl[2];

		sat *= light < .5 ? light : 1 - light;

		return new float[]{
				//[hue, saturation, value]
				//Range should be between 0 - 1

				hue, //Hue stays the same
				2f * sat / (light + sat), //Saturation
				light + sat //Value
		};
	}
}
