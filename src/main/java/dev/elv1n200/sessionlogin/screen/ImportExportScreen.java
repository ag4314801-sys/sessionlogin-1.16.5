package dev.elv1n200.sessionlogin.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.AccountStore;
import dev.elv1n200.sessionlogin.vault.VaultManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class ImportExportScreen extends Screen {

	private static final String FILE_NAME = "sessionlogin-export.json";

	private final boolean importMode;
	private Text status;

	public ImportExportScreen(boolean importMode) {
		super(new LiteralText(""));
		this.importMode = importMode;
		this.status = new LiteralText(importMode
				? "Place export file as <gameDir>/" + FILE_NAME
				: "Will write to <gameDir>/" + FILE_NAME)
				.formatted(Formatting.GRAY);
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		String action = importMode ? "Import" : "Export";
		this.addButton(new ButtonWidget(cx - 100, cy, 200, 20,
				new LiteralText(action), b -> {
					if (importMode) {
						doImport();
					} else {
						doExport();
					}
				}));

		this.addButton(new ButtonWidget(cx - 100, cy + 25, 200, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));
	}

	private Path file() {
		return FabricLoader.getInstance().getGameDir().resolve(FILE_NAME);
	}

	private Path metaFile() {
		return FabricLoader.getInstance().getConfigDir()
				.resolve(SessionLogin.MOD_ID).resolve("meta.json");
	}

	private Path accountsFile() {
		return FabricLoader.getInstance().getConfigDir()
				.resolve(SessionLogin.MOD_ID).resolve("accounts.json");
	}

	private void doExport() {
		try {
			JsonParser parser = new JsonParser();
			JsonObject out = new JsonObject();
			out.addProperty("version", 1);
			out.add("meta", Files.exists(metaFile())
					? parser.parse(new String(Files.readAllBytes(metaFile()), StandardCharsets.UTF_8))
					: new JsonObject());
			out.add("accounts", Files.exists(accountsFile())
					? parser.parse(new String(Files.readAllBytes(accountsFile()), StandardCharsets.UTF_8))
					: new JsonObject());
			Files.write(file(), out.toString().getBytes(StandardCharsets.UTF_8));
			status = new LiteralText("Exported to " + file())
					.formatted(Formatting.GREEN);
		} catch (Exception e) {
			status = new LiteralText("Export failed: " + e.getMessage())
					.formatted(Formatting.RED);
		}
	}

	private void doImport() {
		try {
			if (!Files.exists(file())) {
				status = new LiteralText("No file at " + file())
						.formatted(Formatting.RED);
				return;
			}
			String content = new String(Files.readAllBytes(file()), StandardCharsets.UTF_8);
			JsonObject in = new JsonParser().parse(content).getAsJsonObject();
			JsonObject meta = in.has("meta")
					? in.getAsJsonObject("meta") : new JsonObject();
			JsonObject accs = in.has("accounts")
					? in.getAsJsonObject("accounts") : new JsonObject();
			Files.createDirectories(metaFile().getParent());
			Files.write(metaFile(), meta.toString().getBytes(StandardCharsets.UTF_8));
			Files.write(accountsFile(), accs.toString().getBytes(StandardCharsets.UTF_8));
			SessionLogin.vault = new VaultManager(metaFile().getParent());
			SessionLogin.vault.init();
			SessionLogin.accountStore = new AccountStore(
					metaFile().getParent(), SessionLogin.vault);
			SessionLogin.accountStore.load();
			status = new LiteralText("Imported. " + (SessionLogin.vault.isPasswordMode()
					? "Vault locked - unlock to use." : "Done."))
					.formatted(Formatting.GREEN);
		} catch (Exception e) {
			status = new LiteralText("Import failed: " + e.getMessage())
					.formatted(Formatting.RED);
		}
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		int cx = this.width / 2;
		int cy = this.height / 2;
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText(
						importMode ? "Import vault" : "Export vault")
						.formatted(Formatting.AQUA), 4),
				cx, cy - 40, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer, status,
				cx, cy - 22, 0xFFFFFF);
	}
}
