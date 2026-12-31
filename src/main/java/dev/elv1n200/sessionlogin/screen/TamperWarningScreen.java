package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.util.IntegrityCheck;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

public class TamperWarningScreen extends Screen {

	private static final int COLOR_RED = 0xFFFF5555;
	private static final int COLOR_YELLOW = 0xFFFFFF55;
	private static final int COLOR_WHITE = 0xFFFFFFFF;
	private static final int COLOR_GREY = 0xFFAAAAAA;

	public TamperWarningScreen() {
		super(new LiteralText("SessionLogin tamper warning"));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		this.addButton(new ButtonWidget(cx - 160, cy + 50, 320, 20,
				new LiteralText("Trust this build (update recorded hash)"), b -> {
					IntegrityCheck.acceptCurrent();
					assert this.client != null;
					this.client.openScreen(new TitleScreen());
				}));

		this.addButton(new ButtonWidget(cx - 160, cy + 75, 320, 20,
				new LiteralText("Quit game"),
				b -> MinecraftClient.getInstance().scheduleStop()));
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);

		int cx = this.width / 2;
		int cy = this.height / 2;

		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("SessionLogin: jar tampering detected"),
				cx, cy - 80, COLOR_RED);
		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("The mod jar's hash changed since the last launch."),
				cx, cy - 60, COLOR_YELLOW);
		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("If you just updated the mod, choose Trust."),
				cx, cy - 46, COLOR_WHITE);
		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("If you did NOT, quit and reinstall from the official source."),
				cx, cy - 32, COLOR_WHITE);

		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("Recorded: " + shortHash(IntegrityCheck.storedHash())),
				cx, cy - 10, COLOR_GREY);
		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("Current:  " + shortHash(IntegrityCheck.currentHash())),
				cx, cy + 4, COLOR_GREY);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private static String shortHash(String hash) {
		if (hash == null) {
			return "<none>";
		}
		return hash.length() > 16 ? hash.substring(0, 16) + "..." : hash;
	}
}
