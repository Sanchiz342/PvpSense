package com.pvpsense.mixin;

import com.pvpsense.PvpSenseMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EnderChestRadar hook: when the server tells us to open a screen titled "Ender Chest", feed the
 * local player's UUID to the module. This is the only ender-chest-open signal a client receives
 * (it's sent solely to the opener), so it can't see enemies — see the module's ponytail note.
 */
@Mixin(ClientPlayNetworkHandler.class)
public class MixinClientPlayNetworkHandler {

	@Inject(method = "onOpenScreen", at = @At("TAIL"))
	private void pvpsense$onOpenScreen(OpenScreenS2CPacket packet, CallbackInfo ci) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		MinecraftClient client = MinecraftClient.getInstance();
		if (mod == null || client.player == null) return;

		String enderName = Text.translatable("container.enderchest").getString();
		if (packet.getName().getString().equals(enderName)) {
			mod.enderChestRadar.markOpen(client.player.getUuid());
		}
	}
}
