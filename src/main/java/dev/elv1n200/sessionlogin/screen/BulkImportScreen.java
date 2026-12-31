package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.Account;
import dev.elv1n200.sessionlogin.util.ApiUtils;
import dev.elv1n200.sessionlogin.util.LauncherImport;
import dev.elv1n200.sessionlogin.util.ModrinthImport;
import dev.elv1n200.sessionlogin.util.SessionUtils;
import dev.elv1n200.sessionlogin.util.TokenUtils;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Formatting;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class BulkImportScreen extends Screen {

	private volatile String status = "Copy your token list to the clipboard, "
			+ "then click Import.";
	private volatile boolean running = false;

	public BulkImportScreen() {
		super(new LiteralText(""));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		this.addButton(new ButtonWidget(cx - 100, cy, 200, 20,
				new LiteralText("Import from clipboard"), b -> startImport()));

		this.addButton(new ButtonWidget(cx - 100, cy + 25, 200, 20,
				new LiteralText("Import from MC Launcher"), b -> startLauncherImport()));

		this.addButton(new ButtonWidget(cx - 100, cy + 50, 200, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));
	}

	private void startLauncherImport() {
		if (running) {
			return;
		}
		List<Account> all = new ArrayList<>();
		List<String> sources = new ArrayList<>();

		Path mojang = LauncherImport.findFile();
		if (mojang != null) {
			List<Account> a = LauncherImport.read(mojang);
			if (!a.isEmpty()) {
				all.addAll(a);
				sources.add("Mojang launcher (" + a.size() + ")");
			}
		}
		Path modrinth = ModrinthImport.findFile();
		if (modrinth != null) {
			List<Account> a = ModrinthImport.read(modrinth);
			if (!a.isEmpty()) {
				all.addAll(a);
				sources.add("Modrinth App (" + a.size() + ")");
			}
		}

		if (all.isEmpty()) {
			status = "No accounts found in the Mojang launcher or Modrinth App.";
			return;
		}
		for (Account a : all) {
			SessionLogin.accountStore.add(a);
		}
		status = "Imported " + all.size() + " account(s) from "
				+ String.join(", ", sources) + ".";
	}

	private void startImport() {
		if (running) {
			return;
		}
		assert this.client != null;
		String clip = this.client.keyboard.getClipboard();
		if (clip == null || clip.trim().isEmpty()) {
			status = "Clipboard is empty.";
			return;
		}
		final String[] lines = clip.split("\\r?\\n");
		running = true;
		status = "Importing 0/" + lines.length + " ...";

		new Thread(() -> {
			AtomicInteger ok = new AtomicInteger();
			AtomicInteger fail = new AtomicInteger();
			int total = lines.length;
			for (int i = 0; i < total; i++) {
				String token = TokenUtils.clean(lines[i]);
				if (!token.isEmpty()) {
					try {
						String[] info = ApiUtils.getProfileInfo(token);
						Account acc = new Account(info[0], info[0],
								SessionUtils.dashUuid(info[1]), token);
						SessionLogin.accountStore.add(acc);
						ok.incrementAndGet();
					} catch (Exception e) {
						fail.incrementAndGet();
					}
				} else {
					fail.incrementAndGet();
				}
				status = "Importing " + (i + 1) + "/" + total
						+ " (ok " + ok.get() + ", failed " + fail.get() + ")";
			}
			status = "Done: " + ok.get() + " imported, " + fail.get()
					+ " failed/skipped.";
			running = false;
		}, "BulkImportThread").start();
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText("Bulk Import")
						.formatted(Formatting.AQUA), 4),
				this.width / 2, this.height / 2 - 40, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer,
				new LiteralText(status).formatted(Formatting.GRAY),
				this.width / 2, this.height / 2 - 22, 0xFFFFFF);
	}
}
