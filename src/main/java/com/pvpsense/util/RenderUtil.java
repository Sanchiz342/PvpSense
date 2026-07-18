package com.pvpsense.util;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared world/HUD drawing helpers so modules don't each re-derive camera-relative rendering.
 */
public final class RenderUtil {

	private RenderUtil() {
	}

	public static void drawBoxOutline(WorldRenderContext context, Box box, float r, float g, float b, float a) {
		if (context.consumers() == null) return;
		MatrixStack matrices = context.matrixStack();
		Vec3d cam = context.camera().getPos();
		matrices.push();
		matrices.translate(-cam.x, -cam.y, -cam.z);
		VertexConsumer vc = context.consumers().getBuffer(RenderLayer.getLines());
		WorldRenderer.drawBox(matrices, vc, box, r, g, b, a);
		matrices.pop();
	}

	public static void drawLine(WorldRenderContext context, Vec3d from, Vec3d to, float r, float g, float b, float a) {
		if (context.consumers() == null) return;
		MatrixStack matrices = context.matrixStack();
		Vec3d cam = context.camera().getPos();
		matrices.push();
		matrices.translate(-cam.x, -cam.y, -cam.z);
		VertexConsumer vc = context.consumers().getBuffer(RenderLayer.getLines());
		Matrix4f pose = matrices.peek().getPositionMatrix();
		Matrix3f normalMatrix = matrices.peek().getNormalMatrix();
		Vector3f normal = new Vector3f((float) (to.x - from.x), (float) (to.y - from.y), (float) (to.z - from.z)).normalize();
		vc.vertex(pose, (float) from.x, (float) from.y, (float) from.z).color(r, g, b, a)
				.normal(normalMatrix, normal.x(), normal.y(), normal.z()).next();
		vc.vertex(pose, (float) to.x, (float) to.y, (float) to.z).color(r, g, b, a)
				.normal(normalMatrix, normal.x(), normal.y(), normal.z()).next();
		matrices.pop();
	}

	/** Small "^" chevron floating above a world position — cheap threat marker. */
	public static void drawChevronAbove(WorldRenderContext context, Vec3d headTop, float r, float g, float b, float a) {
		Vec3d apex = headTop.add(0, 0.35, 0);
		drawLine(context, headTop.add(-0.18, 0, 0), apex, r, g, b, a);
		drawLine(context, apex, headTop.add(0.18, 0, 0), r, g, b, a);
	}

	/** Camera-facing billboard text at a world position (e.g. "2/4" above a head). */
	public static void drawWorldText(WorldRenderContext context, Vec3d pos, String text, int argb) {
		if (context.consumers() == null) return;
		MinecraftClient client = MinecraftClient.getInstance();
		TextRenderer tr = client.textRenderer;
		MatrixStack matrices = context.matrixStack();
		Vec3d cam = context.camera().getPos();
		matrices.push();
		matrices.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
		matrices.multiply(context.camera().getRotation());
		matrices.scale(-0.025F, -0.025F, 0.025F);
		Matrix4f matrix = matrices.peek().getPositionMatrix();
		float x = -tr.getWidth(text) / 2.0F;
		tr.draw(text, x, 0, argb, false, matrix, context.consumers(),
				TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
		matrices.pop();
	}

	/** Solid frame around the screen edges — FocusZone vignette and LowHpPulse border share this. */
	public static void drawScreenBorder(DrawContext context, int thickness, int argb) {
		int w = context.getScaledWindowWidth();
		int h = context.getScaledWindowHeight();
		context.fill(0, 0, w, thickness, argb);
		context.fill(0, h - thickness, w, h, argb);
		context.fill(0, thickness, thickness, h - thickness, argb);
		context.fill(w - thickness, thickness, w, h - thickness, argb);
	}

	// ---- X-ray world rendering (immediate mode, depth test off) ----
	// Trajectory/projectile modules need lines visible through blocks. Building a custom
	// no-depth RenderLayer needs access-widened internals; the immediate-mode Tessellator path
	// below is the lazy route that draws straight away with depth disabled.

	/** Polyline through world points, visible through blocks. */
	public static void drawPolylineXray(WorldRenderContext context, List<Vec3d> points, float r, float g, float b, float a) {
		if (points.size() < 2) return;
		Vec3d cam = context.camera().getPos();
		MatrixStack matrices = context.matrixStack();
		matrices.push();
		matrices.translate(-cam.x, -cam.y, -cam.z);
		Matrix4f m = matrices.peek().getPositionMatrix();

		RenderSystem.disableDepthTest();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		RenderSystem.lineWidth(2.0F);

		Tessellator tess = Tessellator.getInstance();
		BufferBuilder buf = tess.getBuffer();
		buf.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
		for (Vec3d p : points) {
			buf.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).next();
		}
		tess.draw();

		RenderSystem.enableDepthTest();
		matrices.pop();
	}

	/** 3D "+" cross at a point (e.g. arrow landing spot), through blocks. */
	public static void drawImpactCrossXray(WorldRenderContext context, Vec3d center, double size, float r, float g, float b, float a) {
		drawPolylineXray(context, List.of(center.add(-size, 0, 0), center.add(size, 0, 0)), r, g, b, a);
		drawPolylineXray(context, List.of(center.add(0, -size, 0), center.add(0, size, 0)), r, g, b, a);
		drawPolylineXray(context, List.of(center.add(0, 0, -size), center.add(0, 0, size)), r, g, b, a);
	}

	/** Wireframe sphere as 3 orthogonal rings — cheap stand-in for a splash-effect radius. */
	public static void drawSphereXray(WorldRenderContext context, Vec3d center, double radius, float r, float g, float b, float a) {
		int segments = 24;
		List<Vec3d> ringXY = new ArrayList<>();
		List<Vec3d> ringXZ = new ArrayList<>();
		List<Vec3d> ringYZ = new ArrayList<>();
		for (int i = 0; i <= segments; i++) {
			double t = 2 * Math.PI * i / segments;
			double c = Math.cos(t) * radius;
			double s = Math.sin(t) * radius;
			ringXY.add(center.add(c, s, 0));
			ringXZ.add(center.add(c, 0, s));
			ringYZ.add(center.add(0, c, s));
		}
		drawPolylineXray(context, ringXY, r, g, b, a);
		drawPolylineXray(context, ringXZ, r, g, b, a);
		drawPolylineXray(context, ringYZ, r, g, b, a);
	}
}
