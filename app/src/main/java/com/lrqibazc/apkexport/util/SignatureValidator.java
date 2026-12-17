package com.lrqibazc.apkexport.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;

import androidx.annotation.NonNull;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

public class SignatureValidator {
	public static final String TAG = "SignatureValidator█";
	public X509Certificate c;
	public String status;

	public SignatureValidator(Context mContext,String packageName) {
		//获取包管理器
		PackageManager pm = mContext.getPackageManager();

		//获取当前要获取 SHA1 值的包名，也可以用其他的包名，但需要注意，
		//在用其他包名的前提是，此方法传递的参数 Context 应该是对应包的上下文。

		//返回包括在包中的签名信息
		int flags = PackageManager.GET_SIGNATURES;

		PackageInfo packageInfo;

		try {
			//获得包的所有内容信息类
			packageInfo = pm.getPackageInfo(packageName, flags);
		} catch (PackageManager.NameNotFoundException e) {
			status = "尝试查找签名失败" +e;
			return;
		}

		//签名信息
		Signature[] signatures = packageInfo.signatures;
		byte[] cert = signatures[0].toByteArray();

		//将签名转换为字节数组流
		InputStream input = new ByteArrayInputStream(cert);

		//证书工厂类，这个类实现了出厂合格证算法的功能
		CertificateFactory cf;

		try {
			cf = CertificateFactory.getInstance("X509");
		} catch (CertificateException e) {
			status = "尝试获取证书失败" +e;
			return;
		}

		//X509 证书，X.509 是一种非常通用的证书格式

		try {
			c = (X509Certificate) cf.generateCertificate(input);
		} catch (CertificateException e) {
			status = "尝试获取证书失败" +e;
			return;
		}

		status = "success";
	}

	@NonNull
	public static String getHashString(X509Certificate c, String algorithm) {
		String hexString;

		try {
			//加密算法的类，这里的参数可以使 MD4,MD5 等加密算法
			MessageDigest md = MessageDigest.getInstance(algorithm);
			//获得公钥
			byte[] publicKey = md.digest(c.getEncoded());
			//字节到十六进制的格式转换
			hexString = byte2HexFormatted(publicKey);
		} catch (NoSuchAlgorithmException | CertificateEncodingException e1) {
			return "尝试获取哈希值失败" +e1;
		}
		return hexString;
	}

	/**
	 * 这里是将获取到得编码进行16 进制转换
	 * @param arr	字节
	 * @return		返回16进制数
	 */
	private static String byte2HexFormatted(byte[] arr) {
		StringBuilder str = new StringBuilder(arr.length * 2);

		for (int i = 0; i < arr.length; i++) {
			String h = Integer.toHexString(arr[i]);
			int l = h.length();
			if (l == 1)
				h = "0" + h;
			if (l > 2)
				h = h.substring(l - 2, l);
			str.append(h.toUpperCase(java.util.Locale.ROOT));
			if (i < (arr.length - 1))
				str.append(':');
		}
		return str.toString();
	}
}
