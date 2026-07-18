package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tab-list display name: StreamMode pseudonym for our own entry, red highlight for
 * KillFeedAnalyst "hot" players. Returning non-null here overrides the vanilla
 * team-decorated fallback in PlayerListHud, which is exactly what we want.
 */
@Mixin(PlayerListEntry.class)
public class MixinPlayerListEntry {

	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void pvpsense$displayName(CallbackInfoReturnable<Text> cir) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod == null) return;

		PlayerListEntry self = (PlayerListEntry) (Object) this;
		String name = self.getProfile().getName();

		if (mod.streamMode.shouldMask()
				&& MinecraftClient.getInstance().getSession().getUsername().equals(name)) {
			cir.setReturnValue(Text.literal(mod.streamMode.pseudonym()));
			return;
		}

		if (mod.killFeed.isEnabled() && mod.killFeed.isHot(name)) {
			Text current = cir.getReturnValue();
			MutableText base = current != null ? current.copy() : Text.literal(name);
			cir.setReturnValue(base.formatted(Formatting.RED));
		}
	}
}
