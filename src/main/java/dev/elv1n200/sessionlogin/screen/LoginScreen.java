package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.Account;
import dev.elv1n200.sessionlogin.util.ApiUtils;
import dev.elv1n200.sessionlogin.util.Notifier;
import dev.elv1n200.sessionlogin.util.SessionUtils;
import dev.elv1n200.sessionlogin.util.TokenUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class LoginScreen extends Screen {

	private static final int KEY_ENTER = 257;
	private static final int KEY_KP_ENTER = 335;

	private TextFieldWidget sessionField;
	private ButtonWidget loginButton;
	private ButtonWidget restoreButton;
	private ButtonWidget saveButton;

	private volatile Text status = new LiteralText("Paste a session ID and press Login")
			.formatted(Formatting.GRAY);
	private volatile Text expiryText = new LiteralText("");
	private volatile boolean busy = false;

	private String[] lastInfo;
	private String lastToken;

	public LoginScreen() {
		super(new LiteralText("Session Login"));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;

		sessionField = new TextFieldWidget(this.textRenderer,
				cx - 100, cy, 200, 20, new LiteralText("Session Input"));
		sessionField.setMaxLength(32767);
		sessionField.setTextFieldFocused(true);
		this.addChild(sessionField);

		loginButton = new ButtonWidget(cx - 100, cy + 25, 64, 20,
				new LiteralText("Login"), b -> doLogin());
		this.addButton(loginButton);

		this.addButton(new ButtonWidget(cx - 33, cy + 25, 64, 20,
				new LiteralText("Paste"), b -> {
					String clip = MinecraftClient.getInstance().keyboard.getClipboard();
					sessionField.setText(TokenUtils.clean(clip));
					status = new LiteralText("Pasted from clipboard").formatted(Formatting.GRAY);
				}));

		restoreButton = new ButtonWidget(cx + 34, cy + 25, 66, 20,
				new LiteralText("Restore"), b -> {
					SessionUtils.restoreSession();
					expiryText = new LiteralText("");
					lastInfo = null;
					lastToken = null;
					status = new LiteralText("Restored your original session")
							.formatted(Formatting.GREEN);
					saveButton.active = false;
					restoreButton.active = false;
				});
		this.addButton(restoreButton);

		saveButton = new ButtonWidget(cx - 100, cy + 50, 200, 20,
				new LiteralText("Save to accounts"), b -> {
					if (lastInfo == null || lastToken == null) {
						status = new LiteralText("Log in first").formatted(Formatting.RED);
						return;
					}
					Account acc = new Account(lastInfo[0], lastInfo[0],
							SessionUtils.dashUuid(lastInfo[1]), lastToken);
					acc.touch();
					SessionLogin.accountStore.add(acc);
					status = new LiteralText("Saved " + lastInfo[0] + " to accounts")
							.formatted(Formatting.GREEN);
				});
		this.addButton(saveButton);

		this.addButton(new ButtonWidget(cx - 100, cy + 75, 97, 20,
				new LiteralText("Accounts"), b -> {
					assert this.client != null;
					this.client.openScreen(new AccountManagerScreen());
				}));

		this.addButton(new ButtonWidget(cx + 3, cy + 75, 97, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new MultiplayerScreen(new TitleScreen()));
				}));

		restoreButton.active = !SessionUtils.isOriginalActive();
		saveButton.active = false;
	}

	private void doLogin() {
		if (busy) {
			return;
		}
		final String input = TokenUtils.clean(sessionField.getText());
		if (input.isEmpty()) {
			status = new LiteralText("Session ID cannot be empty")
					.formatted(Formatting.RED);
			return;
		}

		busy = true;
		loginButton.active = false;
		status = new LiteralText("Checking session ...").formatted(Formatting.YELLOW);
		expiryText = new LiteralText("");

		new Thread(() -> {
			try {
				final String[] info = ApiUtils.getProfileInfo(input);
				MinecraftClient.getInstance().execute(() -> {
					lastInfo = info;
					lastToken = input;
					SessionUtils.setSession(SessionUtils.createSession(
							info[0], info[1], input));
					status = new LiteralText("\u2714 Logged in as " + info[0])
							.formatted(Formatting.GREEN, Formatting.BOLD);
					updateExpiry(input);
					restoreButton.active = true;
					saveButton.active = true;
					busy = false;
					loginButton.active = true;
					Notifier.loggedIn(info[0]);
				});
			} catch (final Throwable t) {
				MinecraftClient.getInstance().execute(() -> {
					lastInfo = null;
					status = new LiteralText("\u2718 " + reason(t))
							.formatted(Formatting.RED);
					busy = false;
					loginButton.active = true;
				});
			}
		}, "SessionLoginThread").start();
	}

	private static String reason(Throwable e) {
		String m = e.getMessage();
		if (m != null && m.toLowerCase().contains("401")) {
			return "Token invalid or expired";
		}
		if (m != null && m.toLowerCase().contains("rejected")) {
			return "Token invalid or expired";
		}
		return "Login failed (network or invalid token)";
	}

	private void updateExpiry(String token) {
		String label = TokenUtils.expiryLabel(token);
		Formatting color;
		if ("expired".equals(label)) {
			color = Formatting.RED;
		} else if ("unknown".equals(label)) {
			color = Formatting.GRAY;
		} else {
			color = TokenUtils.expiryEpochSeconds(token)
					- System.currentTimeMillis() / 1000L < 3600
					? Formatting.YELLOW : Formatting.GREEN;
		}
		expiryText = new LiteralText("Token expires: " + label).formatted(color);
	}

	private Text activeLine() {
		String name = SessionUtils.getUsername();
		if (SessionUtils.isOriginalActive()) {
			return new LiteralText("Active: ").formatted(Formatting.GRAY)
					.append(new LiteralText(name + " (original)")
							.formatted(Formatting.WHITE));
		}
		return new LiteralText("Active: ").formatted(Formatting.GRAY)
				.append(new LiteralText(name).formatted(Formatting.GREEN))
				.append(new LiteralText(" \u2714").formatted(Formatting.GREEN));
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		int cx = this.width / 2;
		int cy = this.height / 2;

		drawCenteredText(matrices, this.textRenderer,
				new LiteralText("Session Login").formatted(Formatting.GOLD),
				cx, cy - 60, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer, activeLine(),
				cx, cy - 46, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer, this.status,
				cx, cy - 28, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer, this.expiryText,
				cx, cy - 16, 0xFFFFFF);

		sessionField.render(matrices, mouseX, mouseY, delta);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == KEY_ENTER || keyCode == KEY_KP_ENTER) {
			doLogin();
			return true;
		}
		if (sessionField.keyPressed(keyCode, scanCode, modifiers) || sessionField.isActive()) {
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (sessionField.charTyped(chr, modifiers)) {
			return true;
		}
		return super.charTyped(chr, modifiers);
	}
}
