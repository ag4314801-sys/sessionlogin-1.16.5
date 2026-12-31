package dev.elv1n200.sessionlogin.mixin;

import dev.elv1n200.sessionlogin.screen.AccountManagerScreen;
import dev.elv1n200.sessionlogin.screen.EditAccountScreen;
import dev.elv1n200.sessionlogin.screen.LoginScreen;
import dev.elv1n200.sessionlogin.util.ApiUtils;
import dev.elv1n200.sessionlogin.util.SessionUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerScreen.class)
public abstract class MultiplayerScreenMixin extends Screen {

	@Unique
	private static volatile Boolean sessionlogin$valid = null;

	@Unique
	private static volatile String sessionlogin$validatedToken = null;

	protected MultiplayerScreenMixin(Text title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void sessionlogin$onInit(CallbackInfo ci) {
		int y = 5;
		int w = 80;
		int h = 20;

		this.addButton(new ButtonWidget(this.width - 90, y, w, h,
				new LiteralText("Login"),
				b -> MinecraftClient.getInstance().openScreen(new LoginScreen())));

		this.addButton(new ButtonWidget(this.width - 180, y, w, h,
				new LiteralText("Accounts"),
				b -> MinecraftClient.getInstance().openScreen(new AccountManagerScreen())));

		this.addButton(new ButtonWidget(this.width - 270, y, w, h,
				new LiteralText("Edit"),
				b -> MinecraftClient.getInstance().openScreen(new EditAccountScreen())));
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void sessionlogin$onRender(MatrixStack matrices, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		String token = MinecraftClient.getInstance().getSession().getAccessToken();
		if (token == null) {
			token = "";
		}
		sessionlogin$revalidateIfNeeded(token);

		Text statusPart;
		if (!token.equals(sessionlogin$validatedToken)
				|| sessionlogin$valid == null) {
			statusPart = new LiteralText("[checking...]").formatted(Formatting.GRAY);
		} else if (sessionlogin$valid) {
			statusPart = new LiteralText("[\u2714 valid]").formatted(Formatting.GREEN);
		} else {
			statusPart = new LiteralText("[\u2718 invalid]").formatted(Formatting.RED);
		}

		boolean swapped = !SessionUtils.isOriginalActive();
		Text display = new LiteralText(swapped ? "Logged in: " : "Account: ")
				.formatted(swapped ? Formatting.GOLD : Formatting.GRAY)
				.append(new LiteralText(SessionUtils.getUsername())
						.formatted(Formatting.WHITE))
				.append(new LiteralText(" "))
				.append(statusPart);

		this.textRenderer.drawWithShadow(matrices, display, 5, 6, 0xFFFFFF);
	}

	@Unique
	private static void sessionlogin$revalidateIfNeeded(final String token) {
		if (token.equals(sessionlogin$validatedToken)
				&& sessionlogin$valid != null) {
			return;
		}
		synchronized (MultiplayerScreenMixin.class) {
			if (token.equals(sessionlogin$validatedToken)) {
				return;
			}
			sessionlogin$validatedToken = token;
			sessionlogin$valid = null;
			new Thread(() -> {
				boolean v = ApiUtils.tokenLooksValid(token);
				if (token.equals(sessionlogin$validatedToken)) {
					sessionlogin$valid = v;
				}
			}, "SessionValidationThread").start();
		}
	}
}
