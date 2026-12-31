package com.lrqibazc.apkexport.server;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import com.lrqibazc.apkexport.util.FileUtil;
import com.lrqibazc.apkexport.util.SPUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.ProviderException;
import java.util.Arrays;

import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** The QR code and the preference summary never contain the user's permanent password. */
public final class WebPassword {
	static final String KEY = "webPasswordHash";
	private static final String DEVICE = "AndroidKeyStore";
	private static final String ALIAS = "apkexport.web.password";
	private static final String MODERN = "PBKDF2WithHmacSHA256";
	private static final String COMPAT = "PBKDF2WithHmacSHA1";
	private static final int ITERATIONS = 210_000;
	private final String encoded;
	private final boolean legacy;

	private WebPassword(String encoded, boolean legacy) {
		this.encoded = encoded;
		this.legacy = legacy;
	}

	static WebPassword read(Context context) {
		SharedPreferences prefs = SPUtil.getGlobalSharedPreferences(context);
		try {
			if (prefs.contains(KEY)) return new WebPassword(prefs.getString(KEY, ""), false);
			// RC3 wrote a default password even when authentication was disabled.
			if ("passwd".equals(prefs.getString("authType", null))) {
				String old = prefs.getString("password", "");
				if (!old.isEmpty()) return new WebPassword(old, true);
			}
			return null;
		} catch (ClassCastException malformed) {
			return new WebPassword("", false); // Reject sign-ins until the password is reset.
		}
	}

	public static boolean configured(Context context) {
		return read(context) != null;
	}

	/** Run on a worker. An empty value explicitly removes password protection. */
	public static boolean save(Context context, String input) {
		SharedPreferences.Editor edit = SPUtil.getGlobalSharedPreferences(context).edit();
		try {
			if (input.isEmpty()) edit.remove(KEY);
			else edit.putString(KEY, verifier(input));
		} catch (GeneralSecurityException | ProviderException unavailable) {
			return false;
		}
		return edit.remove("password").remove("authType").commit();
	}

	private static String verifier(String input) throws GeneralSecurityException {
		if (Build.VERSION.SDK_INT >= 23) {
			String salt = ServerUtils.getRandomString(32);
			try {
				return DEVICE + ":" + salt + ":" + deviceTag(input, salt, true);
			} catch (GeneralSecurityException | IOException | ProviderException unavailable) {
				// Some ROMs have no working keystore. Store a salted password verifier instead.
			}
		}
		return encode(input, Build.VERSION.SDK_INT >= 26).encoded;
	}

	/** A preferences backup alone cannot be used to verify passwords. Never create a key on login. */
	@android.annotation.TargetApi(23)
	private static String deviceTag(String input, String salt, boolean create)
			throws GeneralSecurityException, IOException {
		KeyStore store = KeyStore.getInstance(DEVICE);
		store.load(null);
		Key key = store.getKey(ALIAS, null);
		if (key == null && create) {
			KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, DEVICE);
			generator.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN)
					.setDigests(KeyProperties.DIGEST_SHA256).build());
			key = generator.generateKey();
		}
		if (key == null) throw new GeneralSecurityException();
		Mac mac = Mac.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256);
		mac.init(key);
		mac.update(salt.getBytes(StandardCharsets.US_ASCII));
		return FileUtil.getHexString(mac.doFinal(input.getBytes(StandardCharsets.UTF_8)));
	}

	static WebPassword encode(String input, boolean modern) throws GeneralSecurityException {
		String algorithm = modern ? MODERN : COMPAT;
		String salt = ServerUtils.getRandomString(32);
		return new WebPassword(algorithm + ":" + salt + ":" + derive(input, algorithm, salt), false);
	}

	boolean matches(String input) {
		if (input == null || input.isEmpty()) return false;
		if (legacy) return equal(encoded, input);
		String[] fields = encoded.split(":", 3);
		if (fields.length != 3) return false;
		try {
			if (DEVICE.equals(fields[0]) && Build.VERSION.SDK_INT >= 23) {
				return equal(fields[2], deviceTag(input, fields[1], false));
			}
			if (!(MODERN.equals(fields[0]) || COMPAT.equals(fields[0]))) return false;
			return equal(fields[2], derive(input, fields[0], fields[1]));
		} catch (GeneralSecurityException | IOException | IllegalArgumentException | ProviderException unavailable) {
			return false;
		}
	}

	private static boolean equal(String expected, String provided) {
		return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8));
	}

	private static String derive(String input, String algorithm, String salt) throws GeneralSecurityException {
		char[] chars = input.toCharArray();
		PBEKeySpec spec = new PBEKeySpec(chars, salt.getBytes(StandardCharsets.US_ASCII), ITERATIONS, 256);
		Arrays.fill(chars, '\0');
		try {
			return FileUtil.getHexString(SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded());
		} finally {
			spec.clearPassword();
		}
	}
}
