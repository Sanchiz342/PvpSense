package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NauseaCancel: skip the nausea screen-warp overlay when the module is on. renderNausea only
 * draws while the player is nauseated, so cancelling at HEAD unconditionally (module-gated) is
 * enough — no need to also check the effect here.
 */
@Mixin(GameRenderer.class)
public class MixinGameRenderer {

	@Inject(method = "renderNausea", at = @At("HEAD"), cancellable = true)
	private void pvpsense$cancelNausea(DrawContext context, float distortionStrength, CallbackInfo ci) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod != null && mod.nauseaCancel.isEnabled()) {
			ci.cancel();
		}
	}
}
