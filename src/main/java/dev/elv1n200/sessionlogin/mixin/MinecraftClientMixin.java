package dev.elv1n200.sessionlogin.mixin;

import dev.elv1n200.sessionlogin.SessionLogin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Session;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

	@Inject(method = "getSession", at = @At("HEAD"), cancellable = true)
	private void sessionlogin$onGetSession(CallbackInfoReturnable<Session> cir) {
		if (!SessionLogin.overrideSession || SessionLogin.currentSession == null) {
			return;
		}
		cir.setReturnValue(SessionLogin.currentSession);
	}
}
