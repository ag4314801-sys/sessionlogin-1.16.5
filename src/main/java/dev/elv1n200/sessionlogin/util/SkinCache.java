package dev.elv1n200.sessionlogin.util;

import dev.elv1n200.sessionlogin.SessionLogin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lazy player-head cache using {@link HttpURLConnection} for Java 8.
 */
public final class SkinCache {

	private static final Map<UUID, Identifier> CACHE = new ConcurrentHashMap<>();
	private static final Set<UUID> LOADING = ConcurrentHashMap.newKeySet();

	private SkinCache() {
	}

	/** @return the head texture id, or null while loading / on failure. */
	public static Identifier head(String uuidString) {
		if (uuidString == null || uuidString.isEmpty()) {
			return null;
		}
		final UUID uuid;
		try {
			uuid = UUID.fromString(SessionUtils.dashUuid(uuidString));
		} catch (Exception e) {
			return null;
		}
		Identifier hit = CACHE.get(uuid);
		if (hit != null) {
			return hit;
		}
		if (LOADING.add(uuid)) {
			new Thread(() -> load(uuid), "SLSkinFetch-" + uuid).start();
		}
		return null;
	}

	private static void load(final UUID uuid) {
		HttpURLConnection conn = null;
		try {
			URL url = new URL("https://crafatar.com/avatars/"
					+ uuid + "?size=16&overlay");
			conn = (HttpURLConnection) url.openConnection();
			conn.setConnectTimeout(5_000);
			conn.setReadTimeout(10_000);
			conn.setRequestMethod("GET");
			conn.setRequestProperty("User-Agent", "SessionLogin/1.16.5");

			if (conn.getResponseCode() != 200) {
				return;
			}
			byte[] data;
			try (InputStream in = conn.getInputStream()) {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buf = new byte[4096];
				int n;
				while ((n = in.read(buf)) != -1) {
					out.write(buf, 0, n);
				}
				data = out.toByteArray();
			}
			final NativeImage img = NativeImage.read(new ByteArrayInputStream(data));
			final Identifier id = new Identifier(SessionLogin.MOD_ID,
					"head/" + uuid.toString().replace('-', '_').toLowerCase());

			MinecraftClient.getInstance().execute(() -> {
				try {
					NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
					MinecraftClient.getInstance().getTextureManager()
							.registerTexture(id, tex);
					CACHE.put(uuid, id);
				} catch (Exception e) {
					SessionLogin.LOGGER.debug("Could not register head", e);
				}
			});
		} catch (Exception e) {
			// fall through - stays null, fallback drawn
		} finally {
			if (conn != null) {
				conn.disconnect();
			}
			LOADING.remove(uuid);
		}
	}
}
