package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HUD hooks: overlay draw for all modules (render TAIL), plus LowHPFocus hiding the hotbar and
 * experience bar at low health by cancelling their render methods at HEAD.
 */
@Mixin(InGameHud.class)
public class MixinInGameHud {

	@Inject(method = "render", at = @At("TAIL"))
	private void pvpsense$hudRender(DrawContext context, float tickDelta, CallbackInfo ci) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod != null) {
			mod.moduleManager.hudRender(context, tickDelta);
		}
	}

	@Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
	private void pvpsense$hideHotbar(float tickDelta, DrawContext context, CallbackInfo ci) {
		if (lowHpActive()) ci.cancel();
	}

	@Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
	private void pvpsense$hideXpBar(DrawContext context, int x, CallbackInfo ci) {
		if (lowHpActive()) ci.cancel();
	}

	private boolean lowHpActive() {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		return mod != null && mod.lowHpFocus.isActive();
	}
}
