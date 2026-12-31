package dev.elv1n200.sessionlogin.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Helpers for the raw bearer token: cleanup + expiry parsing. */
public final class TokenUtils {

	private TokenUtils() {
	}

	public static String clean(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw.trim();
		if (s.regionMatches(true, 0, "Bearer ", 0, 7)) {
			s = s.substring(7).trim();
		}
		int colon = s.lastIndexOf(':');
		if (colon > 0) {
			String tail = s.substring(colon + 1);
			if (tail.matches("[0-9a-fA-F]{32}")
					|| tail.matches("[0-9a-fA-F-]{36}")) {
				s = s.substring(0, colon);
			}
		}
		return s.trim();
	}

	public static long expiryEpochSeconds(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length < 2) {
				return -1;
			}
			byte[] payload = Base64.getUrlDecoder().decode(pad(parts[1]));
			String jsonStr = new String(payload, StandardCharsets.UTF_8);
			JsonObject json = new JsonParser().parse(jsonStr).getAsJsonObject();
			return json.has("exp") ? json.get("exp").getAsLong() : -1;
		} catch (Exception e) {
			return -1;
		}
	}

	public static String expiryLabel(String token) {
		long exp = expiryEpochSeconds(token);
		if (exp < 0) {
			return "unknown";
		}
		long secs = exp - (System.currentTimeMillis() / 1000L);
		if (secs <= 0) {
			return "expired";
		}
		long h = secs / 3600;
		long m = (secs % 3600) / 60;
		if (h >= 24) {
			return (h / 24) + "d " + (h % 24) + "h";
		}
		return h + "h " + m + "m";
	}

	public static boolean isExpired(String token) {
		long exp = expiryEpochSeconds(token);
		return exp >= 0 && exp <= System.currentTimeMillis() / 1000L;
	}

	private static String pad(String b64url) {
		int rem = b64url.length() % 4;
		if (rem == 0) {
			return b64url;
		}
		return b64url + "====".substring(rem);
	}
}
