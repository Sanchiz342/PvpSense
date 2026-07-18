package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * WitherHearts: InGameHud$HeartType#fromPlayerState is the single place vanilla decides to use the
 * blackened WITHERED hearts. Redirecting its hasStatusEffect() call to lie about WITHER (only
 * WITHER — poison/frozen hearts still work) makes it fall through to NORMAL red hearts.
 *
 * Targeted by string because HeartType is a package-private inner enum: it cannot be named in
 * our package's source, but @Mixin(targets = ...) refers to it by internal name.
 */
@Mixin(targets = "net.minecraft.client.gui.hud.InGameHud$HeartType")
public class MixinHeartType {

	@Redirect(
			method = "fromPlayerState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;hasStatusEffect(Lnet/minecraft/entity/effect/StatusEffect;)Z")
	)
	private static boolean pvpsense$ignoreWither(PlayerEntity player, StatusEffect effect) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod != null && mod.witherHearts.isEnabled() && effect == StatusEffects.WITHER) {
			return false; // pretend we're not withered → vanilla keeps the normal red hearts
		}
		return player.hasStatusEffect(effect);
	}
}
