package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.Account;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class AddOfflineAccountScreen extends Screen {

	private TextFieldWidget nameField;
	private Text status = new LiteralText("Enter a username (3-16 chars, A-Z 0-9 _)")
			.formatted(Formatting.GRAY);

	public AddOfflineAccountScreen() {
		super(new LiteralText(""));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		nameField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy, 200, 20, new LiteralText("Username"));
		nameField.setMaxLength(16);
		nameField.setTextFieldFocused(true);
		this.addChild(nameField);

		this.addButton(new ButtonWidget(cx - 100, cy + 25, 97, 20,
				new LiteralText("Add"), b -> {
					String name = nameField.getText().trim();
					if (!name.matches("^[a-zA-Z0-9_]{3,16}$")) {
						status = new LiteralText("Invalid username").formatted(Formatting.RED);
						return;
					}
					Account acc = new Account(name, name,
							Account.offlineUuid(name).toString(), "",
							Account.Type.OFFLINE);
					acc.touch();
					SessionLogin.accountStore.add(acc);
					status = new LiteralText("Saved offline account: " + name)
							.formatted(Formatting.GREEN);
				}));

		this.addButton(new ButtonWidget(cx + 3, cy + 25, 97, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		int cx = this.width / 2;
		int cy = this.height / 2;
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText("Add Offline Account")
						.formatted(Formatting.AQUA), 4),
				cx, cy - 40, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer, status,
				cx, cy - 22, 0xFFFFFF);
		nameField.render(matrices, mouseX, mouseY, delta);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return nameField.keyPressed(keyCode, scanCode, modifiers) || nameField.isActive()
				|| super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		return nameField.charTyped(chr, modifiers) || super.charTyped(chr, modifiers);
	}
}
