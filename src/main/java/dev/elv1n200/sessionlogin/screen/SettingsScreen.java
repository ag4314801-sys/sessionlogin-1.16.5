package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class SettingsScreen extends Screen {

	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(new LiteralText(""));
		this.parent = parent;
	}

	public SettingsScreen() {
		this(null);
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int top = this.height / 2 - 80;

		addToggle(top + 0,
				"Isolate pack cache per account",
				"Servers can fingerprint your machine across alts via cached resource\n"
						+ "packs. (Saved in config; active on 1.21+)",
				SessionLogin.settings::isolatePackCache,
				SessionLogin.settings::setIsolatePackCache);

		addToggle(top + 28,
				"Spoof brand as Vanilla",
				"Tell servers you're a vanilla client (instead of 'fabric').",
				SessionLogin.settings::spoofBrandAsVanilla,
				SessionLogin.settings::setSpoofBrandAsVanilla);

		addToggle(top + 56,
				"Block Mojang telemetry",
				"Drop telemetry events Mojang would otherwise receive.\n"
						+ "(Saved in config; 1.16.5 has no Mojang telemetry)",
				SessionLogin.settings::blockTelemetry,
				SessionLogin.settings::setBlockTelemetry);

		addToggle(top + 84,
				"Show toasts on login/switch",
				"Pop a Minecraft toast in the corner when an account is swapped.",
				SessionLogin.settings::showToasts,
				SessionLogin.settings::setShowToasts);

		this.addButton(new ButtonWidget(cx - 100, top + 140, 200, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(parent != null ? parent : new AccountManagerScreen());
				}));
	}

	private void addToggle(int y, String label, final String tooltip,
						   final BooleanSupplier get, final Consumer<Boolean> set) {
		int cx = this.width / 2;
		boolean current = get.getAsBoolean();
		Text msg = new LiteralText(label + ": ")
				.append(new LiteralText(current ? "ON" : "OFF")
						.formatted(current ? Formatting.GREEN : Formatting.RED));
		ButtonWidget btn = new ButtonWidget(
				cx - 150, y, 300, 20, msg,
				b -> {
					set.accept(!get.getAsBoolean());
					if (this.client != null) {
						this.init(this.client, this.width, this.height);
					}
				},
				(button, matrices, mouseX, mouseY) -> {
					List<Text> lines = new ArrayList<>();
					for (String line : tooltip.split("\n")) {
						lines.add(new LiteralText(line));
					}
					this.renderTooltip(matrices, lines, mouseX, mouseY);
				}
		);
		this.addButton(btn);
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText("Settings")
						.formatted(Formatting.AQUA), 4),
				this.width / 2, this.height / 2 - 100, 0xFFFFFF);
	}
}
