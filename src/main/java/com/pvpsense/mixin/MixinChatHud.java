package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Two chat hooks on the 3-arg addMessage (the public 1-arg overload delegates here, so both are
 * covered): StreamMode masks our username, RageShield queues + cancels messages during combat.
 *
 * ponytail: masking is getString + replace + re-literal, dropping per-run formatting on affected
 * lines. Fine — the point is the name is unreadable, not that colors survive.
 */
@Mixin(ChatHud.class)
public class MixinChatHud {

	@ModifyVariable(
			method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private Text pvpsense$maskOwnName(Text message) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod == null || !mod.streamMode.shouldMask()) return message;

		String realName = MinecraftClient.getInstance().getSession().getUsername();
		String text = message.getString();
		if (!text.contains(realName)) return message;

		return Text.literal(text.replace(realName, mod.streamMode.pseudonym()));
	}

	@Inject(
			method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void pvpsense$rageShield(Text message, MessageSignatureData signature, MessageIndicator indicator, CallbackInfo ci) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod != null && mod.rageShield.isEnabled() && mod.rageShield.isCombatActive()) {
			mod.rageShield.queue(message);
			ci.cancel();
		}
	}
}
