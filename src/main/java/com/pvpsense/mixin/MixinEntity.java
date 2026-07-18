package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forces the vanilla glow outline (the same silhouette-through-walls effect as the Glowing
 * potion / spectator highlight) on TargetBrand's branded targets and CombatFocus's focus
 * target — reusing the game's own entity outline renderer instead of hand-drawing a box.
 * isGlowing() flips the renderer into outline mode. Color comes from two different sources:
 * TargetBrand has no real team, so getTeamColorValue() is overridden with its fixed orange;
 * CombatFocus assigns the entity to a REAL client-side scoreboard team (red), so the
 * unmodified vanilla getTeamColorValue() already returns the right color — the override here
 * only applies when the entity is branded AND not the current focus target, so focus (real
 * team, red) always wins over brand (fake color, orange) if both happen to be true.
 */
@Mixin(Entity.class)
public class MixinEntity {

	@Inject(method = "isGlowing", at = @At("RETURN"), cancellable = true)
	private void pvpsense$forceGlow(CallbackInfoReturnable<Boolean> cir) {
		if (isBranded() || isFocusTarget()) cir.setReturnValue(true);
	}

	@Inject(method = "getTeamColorValue", at = @At("RETURN"), cancellable = true)
	private void pvpsense$brandColor(CallbackInfoReturnable<Integer> cir) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod != null && isBranded() && !isFocusTarget()) {
			cir.setReturnValue(mod.targetBrand.brandColor());
		}
	}

	private boolean isBranded() {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod == null || !mod.targetBrand.isEnabled()) return false;
		return mod.targetBrand.isBranded(((Entity) (Object) this).getUuid());
	}

	private boolean isFocusTarget() {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod == null) return false;
		return mod.combatFocus.isFocusTarget(((Entity) (Object) this).getUuid());
	}
}
