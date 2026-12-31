package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class SetPasswordScreen extends Screen {

	private TextFieldWidget pwField;
	private TextFieldWidget confirmField;
	private Text status = new LiteralText("");

	public SetPasswordScreen() {
		super(new LiteralText(""));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		pwField = passwordField(cx - 100, cy - 20, "New password");
		this.addChild(pwField);
		confirmField = passwordField(cx - 100, cy + 10, "Confirm password");
		this.addChild(confirmField);

		boolean unlocked = SessionLogin.vault.isUnlocked();
		boolean pwMode = SessionLogin.vault.isPasswordMode();

		ButtonWidget setBtn = new ButtonWidget(cx - 100, cy + 40, 97, 20,
				new LiteralText(pwMode ? "Change" : "Enable"), b -> {
					String p = pwField.getText();
					if (p.length() < 4) {
						status = err("Password too short (min 4)");
						return;
					}
					if (!p.equals(confirmField.getText())) {
						status = err("Passwords do not match");
						return;
					}
					if (SessionLogin.vault.enablePassword(p.toCharArray())) {
						SessionLogin.accountStore.reencryptAll();
						status = surroundWithObfuscated(new LiteralText(
								"Master password set")
								.formatted(Formatting.GREEN), 4);
					} else {
						status = err("Unlock the vault first");
					}
				});
		setBtn.active = unlocked;
		this.addButton(setBtn);

		ButtonWidget removeBtn = new ButtonWidget(cx + 3, cy + 40, 97, 20,
				new LiteralText("Remove"), b -> {
					if (SessionLogin.vault.disablePassword()) {
						SessionLogin.accountStore.reencryptAll();
						status = surroundWithObfuscated(new LiteralText(
								"Switched to local mode")
								.formatted(Formatting.GREEN), 4);
					} else {
						status = err("Unlock the vault first");
					}
				});
		removeBtn.active = unlocked && pwMode;
		this.addButton(removeBtn);

		this.addButton(new ButtonWidget(cx - 100, cy + 64, 200, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));

		if (!unlocked) {
			status = err("Vault locked - unlock before changing password");
		}
	}

	private TextFieldWidget passwordField(int x, int y, String hint) {
		TextFieldWidget f = new TextFieldWidget(this.textRenderer,
				x, y, 200, 20, new LiteralText(hint));
		f.setMaxLength(128);
		f.setRenderTextProvider((s, i) ->
				new LiteralText(maskStars(s.length())).asOrderedText());
		return f;
	}

	private static String maskStars(int length) {
		StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append('*');
		}
		return sb.toString();
	}

	private static Text err(String m) {
		return surroundWithObfuscated(
				new LiteralText(m).formatted(Formatting.RED), 4);
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText("Master Password")
						.formatted(Formatting.AQUA), 4),
				this.width / 2, this.height / 2 - 46, 0xFFFFFF);
		pwField.render(matrices, mouseX, mouseY, delta);
		confirmField.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer, this.status,
				this.width / 2, this.height / 2 + 90, 0xFFFFFF);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return pwField.keyPressed(keyCode, scanCode, modifiers)
				|| confirmField.keyPressed(keyCode, scanCode, modifiers)
				|| super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		return pwField.charTyped(chr, modifiers)
				|| confirmField.charTyped(chr, modifiers)
				|| super.charTyped(chr, modifiers);
	}
}
