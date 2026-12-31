package dev.elv1n200.sessionlogin.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Session;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Thin wrapper around the official Mojang/Microsoft endpoints, using
 * {@link HttpURLConnection} for Java 8 compatibility with zero external HTTP
 * dependencies. Every request targets api.minecraftservices.com only.
 */
public final class ApiUtils {

	private static final String PROFILE_URL =
			"https://api.minecraftservices.com/minecraft/profile";
	private static final String SKINS_URL =
			"https://api.minecraftservices.com/minecraft/profile/skins";
	private static final String NAME_URL =
			"https://api.minecraftservices.com/minecraft/profile/name/";

	private static final int CONNECT_TIMEOUT_MS = 15_000;
	private static final int READ_TIMEOUT_MS = 20_000;

	private ApiUtils() {
	}

	/** @return {ign, undashedUuid} for the account owning {@code token}. */
	public static String[] getProfileInfo(String token) throws IOException {
		HttpURLConnection conn = null;
		try {
			conn = (HttpURLConnection) new URL(PROFILE_URL).openConnection();
			conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
			conn.setReadTimeout(READ_TIMEOUT_MS);
			conn.setRequestMethod("GET");
			conn.setRequestProperty("Authorization", "Bearer " + token);

			int code = conn.getResponseCode();
			if (code != 200) {
				throw new IOException("Mojang API HTTP " + code);
			}
			String body;
			try (InputStream in = conn.getInputStream()) {
				body = readAllUtf8(in);
			}
			JsonObject json = new JsonParser().parse(body).getAsJsonObject();
			if (!json.has("name") || !json.has("id")) {
				throw new IOException("Token rejected by Mojang API");
			}
			return new String[]{
					json.get("name").getAsString(),
					json.get("id").getAsString()
			};
		} catch (IOException e) {
			throw e;
		} catch (Exception e) {
			throw new IOException("Request failed: " + e.getMessage(), e);
		} finally {
			if (conn != null) {
				conn.disconnect();
			}
		}
	}

	/** True only if the token resolves to the currently active session. */
	public static boolean validateSession(String token) {
		try {
			String[] info = getProfileInfo(token);
			String ign = info[0];
			UUID uuid = UUID.fromString(SessionUtils.dashUuid(info[1]));
			Session session = MinecraftClient.getInstance().getSession();
			UUID activeUuid = UUID.fromString(SessionUtils.dashUuid(session.getUuid()));
			return ign.equals(session.getUsername()) && uuid.equals(activeUuid);
		} catch (Exception e) {
			return false;
		}
	}

	/** True if the token still resolves to a Minecraft profile. */
	public static boolean tokenLooksValid(String token) {
		try {
			getProfileInfo(token);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	public static int changeSkin(String url, String token) {
		HttpURLConnection conn = null;
		try {
			String body = String.format(
					"{ \"variant\": \"classic\", \"url\": \"%s\"}", url);
			byte[] payload = body.getBytes(StandardCharsets.UTF_8);

			conn = (HttpURLConnection) new URL(SKINS_URL).openConnection();
			conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
			conn.setReadTimeout(READ_TIMEOUT_MS);
			conn.setRequestMethod("POST");
			conn.setDoOutput(true);
			conn.setRequestProperty("Authorization", "Bearer " + token);
			conn.setRequestProperty("Content-Type", "application/json");
			conn.setFixedLengthStreamingMode(payload.length);
			try (OutputStream out = conn.getOutputStream()) {
				out.write(payload);
			}
			return conn.getResponseCode();
		} catch (Exception e) {
			return -1;
		} finally {
			if (conn != null) {
				conn.disconnect();
			}
		}
	}

	public static int changeName(String newName, String token) {
		HttpURLConnection conn = null;
		try {
			conn = (HttpURLConnection) new URL(NAME_URL + newName).openConnection();
			conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
			conn.setReadTimeout(READ_TIMEOUT_MS);
			conn.setRequestMethod("PUT");
			conn.setDoOutput(true);
			conn.setFixedLengthStreamingMode(0);
			conn.setRequestProperty("Authorization", "Bearer " + token);
			try (OutputStream out = conn.getOutputStream()) {
				out.flush();
			}
			return conn.getResponseCode();
		} catch (Exception e) {
			return -1;
		} finally {
			if (conn != null) {
				conn.disconnect();
			}
		}
	}

	private static String readAllUtf8(InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buf = new byte[4096];
		int n;
		while ((n = in.read(buf)) != -1) {
			out.write(buf, 0, n);
		}
		return new String(out.toByteArray(), StandardCharsets.UTF_8);
	}
}
