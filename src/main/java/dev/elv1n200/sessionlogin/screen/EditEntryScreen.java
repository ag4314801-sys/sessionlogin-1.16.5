package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.Account;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Formatting;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class EditEntryScreen extends Screen {
	private final Account account;
	private TextFieldWidget labelField;
	private TextFieldWidget notesField;

	public EditEntryScreen(Account account) {
		super(new LiteralText(""));
		this.account = account;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		labelField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy - 30, 200, 20, new LiteralText("Label"));
		labelField.setMaxLength(48);
		labelField.setText(account.label());
		this.addChild(labelField);

		notesField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy + 10, 200, 20, new LiteralText("Notes"));
		notesField.setMaxLength(256);
		notesField.setText(account.notes());
		this.addChild(notesField);

		this.addButton(new ButtonWidget(cx - 100, cy + 40, 97, 20,
				new LiteralText("Save"), b -> {
					String lbl = labelField.getText().trim();
					account.setLabel(lbl.isEmpty() ? account.username() : lbl);
					account.setNotes(notesField.getText().trim());
					SessionLogin.accountStore.save();
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));

		this.addButton(new ButtonWidget(cx + 3, cy + 40, 97, 20,
				new LiteralText("Cancel"), b -> {
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText(
						"Edit: " + account.username()).formatted(Formatting.AQUA), 4),
				this.width / 2, this.height / 2 - 60, 0xFFFFFF);
		drawTextWithShadow(matrices, this.textRenderer, new LiteralText("Label:"),
				this.width / 2 - 100, this.height / 2 - 42, 0xA0A0A0);
		labelField.render(matrices, mouseX, mouseY, delta);
		drawTextWithShadow(matrices, this.textRenderer, new LiteralText("Notes:"),
				this.width / 2 - 100, this.height / 2 - 2, 0xA0A0A0);
		notesField.render(matrices, mouseX, mouseY, delta);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return labelField.keyPressed(keyCode, scanCode, modifiers)
				|| notesField.keyPressed(keyCode, scanCode, modifiers)
				|| super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		return labelField.charTyped(chr, modifiers)
				|| notesField.charTyped(chr, modifiers)
				|| super.charTyped(chr, modifiers);
	}
}
