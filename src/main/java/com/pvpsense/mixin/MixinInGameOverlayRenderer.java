package com.pvpsense.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pvpsense.PvpSenseMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * LowFire: the vanilla fire overlay (renderFireOverlay) is a full-screen quad covering the whole
 * view. When the module is on, cancel it at HEAD and draw a thin translucent strip at the bottom
 * instead — a flat color quad (not the animated fire sprite; a solid tint reads just as clearly
 * as "you're burning" without reproducing the fire texture's atlas/animation lookup).
 *
 * ponytail: the real fire texture (ModelLoader.FIRE_1 sprite) isn't reused here — a colored quad
 * is a much smaller diff for the same "you're on fire, deal with it" signal. Swap in the sprite
 * if the flat tint ever looks wrong in-game.
 */
@Mixin(InGameOverlayRenderer.class)
public class MixinInGameOverlayRenderer {

	@Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
	private static void pvpsense$lowFire(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod == null || !mod.lowFire.isEnabled()) return;
		ci.cancel();

		float top = -1.0F + 2.0F * (float) mod.lowFire.height(); // NDC: -1 bottom, +1 top

		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.depthMask(false);

		Matrix4f m = matrices.peek().getPositionMatrix();
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		buf.vertex(m, -1.0F, -1.0F, -0.5F).color(1.0F, 0.35F, 0.0F, 0.55F).next();
		buf.vertex(m, 1.0F, -1.0F, -0.5F).color(1.0F, 0.35F, 0.0F, 0.55F).next();
		buf.vertex(m, 1.0F, top, -0.5F).color(1.0F, 0.35F, 0.0F, 0.0F).next();
		buf.vertex(m, -1.0F, top, -0.5F).color(1.0F, 0.35F, 0.0F, 0.0F).next();
		Tessellator.getInstance().draw();

		RenderSystem.depthMask(true);
		RenderSystem.disableBlend();
	}
}
