package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Flags nearby players standing over the void (low Y, or no blocks within 10 below them) with a
 * purple glow and "VOID" text — spot who's one hit away from falling out of the map.
 */
public class VoidProximityAlertModule implements Module {

	private static final int SCAN_DOWN = 10;

	private final ConfigManager config;
	private final Set<AbstractClientPlayerEntity> atRisk = new HashSet<>();

	public VoidProximityAlertModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "void_proximity_alert";
	}

	@Override
	public String displayName() {
		return "VoidProximityAlert";
	}

	@Override
	public String description() {
		return "Підсвічує пурпуром гравців над безоднею (низький Y або немає блоків на 10б вниз).";
	}

	@Override
	public boolean isEnabled() {
		return config.voidProximityAlert;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.voidProximityAlert = enabled;
		if (!enabled) atRisk.clear();
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Radius", () -> config.voidProximityRadius, v -> config.voidProximityRadius = v)
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		atRisk.clear();
		if (client.player == null || client.world == null) return;

		int bottomY = client.world.getBottomY();
		for (AbstractClientPlayerEntity other : client.world.getPlayers()) {
			if (other == client.player) continue;
			if (other.getPos().distanceTo(client.player.getPos()) > config.voidProximityRadius) continue;

			if (other.getY() < 5 || other.getY() < bottomY + 3 || noGroundBelow(client, other)) {
				atRisk.add(other);
			}
		}
	}

	private boolean noGroundBelow(MinecraftClient client, AbstractClientPlayerEntity player) {
		BlockPos base = player.getBlockPos();
		for (int dy = 1; dy <= SCAN_DOWN; dy++) {
			BlockPos bp = base.down(dy);
			if (!client.world.getBlockState(bp).getCollisionShape(client.world, bp).isEmpty()) {
				return false; // solid ground found within reach
			}
		}
		return true;
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		for (AbstractClientPlayerEntity player : atRisk) {
			Box box = player.getBoundingBox();
			RenderUtil.drawBoxOutline(context, box, 0.7F, 0.2F, 1.0F, 0.95F);
			RenderUtil.drawWorldText(context, new Vec3d(player.getX(), box.maxY + 0.4, player.getZ()), "VOID", 0xFFBB33FF);
		}
	}

	@Override
	public void onDisconnect() {
		atRisk.clear();
	}
}
