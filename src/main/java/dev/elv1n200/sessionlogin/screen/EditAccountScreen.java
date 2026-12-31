package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.util.ApiUtils;
import dev.elv1n200.sessionlogin.util.SessionUtils;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.UUID;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class EditAccountScreen extends Screen {
	private TextFieldWidget nameField;
	private TextFieldWidget skinUrlField;
	private ButtonWidget nameButton;
	private ButtonWidget skinButton;
	private Text currentTitle;

	public EditAccountScreen() {
		super(new LiteralText(""));
		this.currentTitle = surroundWithObfuscated(
				new LiteralText("Edit Account").formatted(Formatting.AQUA), 5);
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		nameField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy - 40, 200, 20, new LiteralText("New Username"));
		nameField.setMaxLength(16);
		nameField.setTextFieldFocused(true);
		this.addChild(nameField);

		skinUrlField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy, 200, 20, new LiteralText("Skin URL"));
		skinUrlField.setMaxLength(2048);
		this.addChild(skinUrlField);

		nameButton = new ButtonWidget(cx - 100, cy + 25, 97, 20,
				new LiteralText("Change Name"), b -> {
					String newName = nameField.getText().trim();
					if (newName.isEmpty()) {
						currentTitle = surroundWithObfuscated(
								new LiteralText("Please input a name")
										.formatted(Formatting.RED), 5);
						return;
					}
					if (!newName.matches("^[a-zA-Z0-9_]{3,16}$")) {
						currentTitle = surroundWithObfuscated(
								new LiteralText("Invalid name").formatted(Formatting.RED), 7);
						return;
					}
					int code = ApiUtils.changeName(newName,
							SessionLogin.currentSession.getAccessToken());
					switch (code) {
						case 200:
							UUID currentUuid = UUID.fromString(
									SessionUtils.dashUuid(SessionLogin.currentSession.getUuid()));
							SessionLogin.currentSession = SessionUtils.createSession(
									newName,
									currentUuid,
									SessionLogin.currentSession.getAccessToken());
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Successfully changed name").formatted(Formatting.GREEN), 4);
							break;
						case 429:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Too many requests").formatted(Formatting.RED), 5);
							break;
						case 400:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Invalid name").formatted(Formatting.RED), 7);
							break;
						case 401:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Invalid token").formatted(Formatting.RED), 7);
							break;
						case 403:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Name unavailable or changed in the last 35 days")
									.formatted(Formatting.RED), 2);
							break;
						default:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Unknown error").formatted(Formatting.RED), 2);
							break;
					}
				});
		this.addButton(nameButton);

		skinButton = new ButtonWidget(cx + 3, cy + 25, 97, 20,
				new LiteralText("Change Skin"), b -> {
					String skinUrl = skinUrlField.getText().trim();
					if (skinUrl.isEmpty()) {
						currentTitle = surroundWithObfuscated(
								new LiteralText("Please input an URL")
										.formatted(Formatting.RED), 5);
						return;
					}
					int code = ApiUtils.changeSkin(skinUrl,
							SessionLogin.currentSession.getAccessToken());
					switch (code) {
						case 200:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Successfully changed skin").formatted(Formatting.GREEN), 4);
							break;
						case 429:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Too many requests").formatted(Formatting.RED), 5);
							break;
						case 401:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Invalid token").formatted(Formatting.RED), 7);
							break;
						case -1:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Unknown error").formatted(Formatting.RED), 7);
							break;
						default:
							currentTitle = surroundWithObfuscated(new LiteralText(
									"Invalid Skin").formatted(Formatting.RED), 7);
							break;
					}
				});
		this.addButton(skinButton);

		this.addButton(new ButtonWidget(cx - 100, cy + 50, 200, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new MultiplayerScreen(new TitleScreen()));
				}));

		if (SessionUtils.isOriginalActive()) {
			nameButton.active = false;
			skinButton.active = false;
			currentTitle = surroundWithObfuscated(new LiteralText(
					"Cannot modify original session")
					.formatted(Formatting.YELLOW), 4);
		}
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawTextWithShadow(matrices, this.textRenderer, new LiteralText("Username:"),
				this.width / 2 - 100, this.height / 2 - 52, 0xA0A0A0);
		nameField.render(matrices, mouseX, mouseY, delta);
		drawTextWithShadow(matrices, this.textRenderer, new LiteralText("Skin URL:"),
				this.width / 2 - 100, this.height / 2 - 10, 0xA0A0A0);
		skinUrlField.render(matrices, mouseX, mouseY, delta);
		drawCenteredText(matrices, this.textRenderer, this.currentTitle,
				this.width / 2, this.height / 2 - 75, 0xFFFFFF);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return nameField.keyPressed(keyCode, scanCode, modifiers)
				|| skinUrlField.keyPressed(keyCode, scanCode, modifiers)
				|| super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		return nameField.charTyped(chr, modifiers)
				|| skinUrlField.charTyped(chr, modifiers)
				|| super.charTyped(chr, modifiers);
	}
}
