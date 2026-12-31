package dev.elv1n200.sessionlogin.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.Account;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads accounts directly from the official Minecraft Launcher's
 * {@code launcher_accounts.json}.
 */
public final class LauncherImport {

	private LauncherImport() {
	}

	public static Path findFile() {
		List<Path> candidates = new ArrayList<>();
		String appData = System.getenv("APPDATA");
		String home = System.getProperty("user.home");

		if (appData != null) {
			candidates.add(Paths.get(appData, ".minecraft", "launcher_accounts.json"));
		}
		if (home != null) {
			candidates.add(Paths.get(home, "Library", "Application Support",
					"minecraft", "launcher_accounts.json"));
			candidates.add(Paths.get(home, ".minecraft", "launcher_accounts.json"));
		}
		for (Path p : candidates) {
			if (Files.isRegularFile(p)) {
				return p;
			}
		}
		return null;
	}

	public static List<Account> read(Path file) {
		List<Account> out = new ArrayList<>();
		try {
			String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
			JsonObject root = new JsonParser().parse(content).getAsJsonObject();
			JsonObject accounts = root.getAsJsonObject("accounts");
			if (accounts == null) {
				return out;
			}
			for (Map.Entry<String, JsonElement> entry : accounts.entrySet()) {
				JsonObject acc = entry.getValue().getAsJsonObject();
				if (!acc.has("accessToken") || !acc.has("minecraftProfile")) {
					continue;
				}
				String token = acc.get("accessToken").getAsString();
				JsonObject profile = acc.getAsJsonObject("minecraftProfile");
				if (!profile.has("id") || !profile.has("name")) {
					continue;
				}
				String name = profile.get("name").getAsString();
				String uuid = SessionUtils.dashUuid(profile.get("id").getAsString());
				Account a = new Account(name, name, uuid, token);
				a.touch();
				out.add(a);
			}
		} catch (Exception e) {
			SessionLogin.LOGGER.warn("Could not parse launcher_accounts.json", e);
		}
		return out;
	}
}
