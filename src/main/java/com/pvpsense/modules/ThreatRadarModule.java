package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Flags nearby players whose velocity points at us:
 * dot(normalize(velocity), normalize(us - them)) > threshold && dist < radius.
 */
public class ThreatRadarModule implements Module {

	private final ConfigManager config;
	private final Set<AbstractClientPlayerEntity> threats = new HashSet<>();

	public ThreatRadarModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "threat_radar";
	}

	@Override
	public String displayName() {
		return "ThreatRadar";
	}

	@Override
	public String description() {
		return "Підсвічує ворогів, що рухаються прямо на тебе: outline + стрілка над головою.";
	}

	@Override
	public boolean isEnabled() {
		return config.threatRadar;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.threatRadar = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Radius", () -> config.threatRadarRadius, v -> config.threatRadarRadius = v),
				Setting.ofDouble("Dot threshold", () -> config.threatRadarDot, v -> config.threatRadarDot = v)
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		threats.clear();
		if (client.player == null || client.world == null) return;

		Vec3d us = client.player.getPos();
		for (AbstractClientPlayerEntity other : client.world.getPlayers()) {
			if (other == client.player) continue;

			double dist = other.getPos().distanceTo(us);
			if (dist > config.threatRadarRadius || dist < 0.001) continue;

			Vec3d velocity = other.getVelocity();
			if (velocity.lengthSquared() < 1.0E-4) continue; // standing still — no direction to judge

			Vec3d towardUs = us.subtract(other.getPos()).normalize();
			if (velocity.normalize().dotProduct(towardUs) > config.threatRadarDot) {
				threats.add(other);
			}
		}
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		for (AbstractClientPlayerEntity threat : threats) {
			Box box = threat.getBoundingBox();
			RenderUtil.drawBoxOutline(context, box, 1.0F, 0.15F, 0.15F, 0.9F);
			RenderUtil.drawChevronAbove(context, new Vec3d(threat.getX(), box.maxY + 0.2, threat.getZ()), 1.0F, 0.85F, 0.1F, 1.0F);
		}
	}

	@Override
	public void onDisconnect() {
		threats.clear();
	}
}
