package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;

/**
 * While strafing (A/D held), raycasts left and right of the look direction and highlights
 * the nearer wall — the corner you'd peek around with the least exposure.
 *
 * ponytail: two straight side-rays, not an angular sweep — answers "which side is the wall",
 * not precise optimal-angle geometry.
 */
public class PeekAssistModule implements Module {

	private final ConfigManager config;
	private BlockHitResult bestHit;

	public PeekAssistModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "peek_assist";
	}

	@Override
	public String displayName() {
		return "PeekAssist";
	}

	@Override
	public String description() {
		return "При страфі підсвічує найближчу стіну збоку — оптимальний кут для піку.";
	}

	@Override
	public boolean isEnabled() {
		return config.peekAssist;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.peekAssist = enabled;
		if (!enabled) bestHit = null;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Ray range", () -> config.peekRayRange, v -> config.peekRayRange = v)
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		bestHit = null;
		if (client.player == null || client.world == null) return;
		if (!client.options.leftKey.isPressed() && !client.options.rightKey.isPressed()) return;

		Vec3d eye = client.player.getEyePos();
		Vec3d look = client.player.getRotationVec(1.0F);
		Vec3d right = new Vec3d(-look.z, 0, look.x).normalize();

		BlockHitResult leftHit = raycast(client, eye, eye.subtract(right.multiply(config.peekRayRange)));
		BlockHitResult rightHit = raycast(client, eye, eye.add(right.multiply(config.peekRayRange)));

		double leftDist = leftHit != null ? leftHit.getPos().distanceTo(eye) : Double.MAX_VALUE;
		double rightDist = rightHit != null ? rightHit.getPos().distanceTo(eye) : Double.MAX_VALUE;
		if (leftDist == Double.MAX_VALUE && rightDist == Double.MAX_VALUE) return;

		bestHit = leftDist <= rightDist ? leftHit : rightHit;
	}

	private BlockHitResult raycast(MinecraftClient client, Vec3d from, Vec3d to) {
		BlockHitResult result = client.world.raycast(new RaycastContext(
				from, to, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, client.player));
		return result != null && result.getType() == HitResult.Type.BLOCK ? result : null;
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		if (bestHit == null) return;
		Box box = new Box(bestHit.getBlockPos()).expand(0.02);
		RenderUtil.drawBoxOutline(context, box, 0.2F, 1.0F, 0.4F, 0.9F);
	}
}
