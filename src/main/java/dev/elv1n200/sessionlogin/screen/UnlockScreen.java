package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

/** Prompts for the master password and unlocks the vault. */
public class UnlockScreen extends Screen {

	private TextFieldWidget pwField;
	private Text status = new LiteralText("Vault is locked")
			.formatted(Formatting.YELLOW);

	public UnlockScreen() {
		super(new LiteralText(""));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		pwField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy, 200, 20, new LiteralText("Master password"));
		pwField.setMaxLength(128);
		pwField.setRenderTextProvider((s, i) ->
				new LiteralText(maskStars(s.length())).asOrderedText());
		pwField.setTextFieldFocused(true);
		this.addChild(pwField);

		this.addButton(new ButtonWidget(cx - 100, cy + 25, 97, 20,
				new LiteralText("Unlock"), b -> {
					char[] pw = pwField.getText().toCharArray();
					if (SessionLogin.vault.unlock(pw)) {
						SessionLogin.accountStore.decryptAll();
						assert this.client != null;
						this.client.openScreen(new AccountManagerScreen());
					} else {
						status = surroundWithObfuscated(new LiteralText("Wrong password")
								.formatted(Formatting.RED), 4);
					}
				}));

		this.addButton(new ButtonWidget(cx + 3, cy + 25, 97, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new MultiplayerScreen(new TitleScreen()));
				}));
	}

	private static String maskStars(int length) {
		StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append('*');
		}
		return sb.toString();
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer, this.status,
				this.width / 2, this.height / 2 - 30, 0xFFFFFF);
		pwField.render(matrices, mouseX, mouseY, delta);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return pwField.keyPressed(keyCode, scanCode, modifiers) || pwField.isActive()
				|| super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		return pwField.charTyped(chr, modifiers) || super.charTyped(chr, modifiers);
	}
}
