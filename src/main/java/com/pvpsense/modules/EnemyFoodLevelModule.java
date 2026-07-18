package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Estimates a nearby player's hunger from observable behavior and shows LOW/MED/HIGH over head.
 *
 * ponytail: a real food level is never sent to other clients — this is a HEURISTIC, not a read.
 * Signals: eating food (isUsingItem + active item is food) nudges the guess up; health regen with
 * no visible regen potion implies foodLevel >= 18 (HIGH); sprinting proves foodLevel > 6 (not LOW).
 * It will be wrong sometimes; treat it as a hint, not truth.
 */
public class EnemyFoodLevelModule implements Module {

	private enum Level { LOW, MED, HIGH }

	private final ConfigManager config;
	private final Map<UUID, Level> estimate = new HashMap<>();
	private final Map<UUID, Float> lastHealth = new HashMap<>();

	public EnemyFoodLevelModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "enemy_food_level";
	}

	@Override
	public String displayName() {
		return "EnemyFoodLevel";
	}

	@Override
	public String description() {
		return "Оцінює рівень голоду ворога за поведінкою (їда/реген/спринт) — приблизно, не точно.";
	}

	@Override
	public boolean isEnabled() {
		return config.enemyFoodLevel;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.enemyFoodLevel = enabled;
		if (!enabled) {
			estimate.clear();
			lastHealth.clear();
		}
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Radius", () -> config.enemyFoodRadius, v -> config.enemyFoodRadius = v)
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null || client.world == null) return;

		for (AbstractClientPlayerEntity other : client.world.getPlayers()) {
			if (other == client.player) continue;
			if (other.getPos().distanceTo(client.player.getPos()) > config.enemyFoodRadius) continue;

			UUID uuid = other.getUuid();
			Level level = estimate.getOrDefault(uuid, Level.MED);

			// eating food → they were hungry enough to eat; assume MED afterwards, not LOW
			if (other.isUsingItem() && other.getActiveItem().getItem().isFood()) {
				level = Level.MED;
			}

			// health went up without a regen effect → food is high enough for natural regen (>=18)
			Float prev = lastHealth.get(uuid);
			if (prev != null && other.getHealth() > prev + 0.01f
					&& !other.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION)) {
				level = Level.HIGH;
			}
			lastHealth.put(uuid, other.getHealth());

			// sprinting is impossible at foodLevel <= 6 → definitely not LOW
			if (other.isSprinting() && level == Level.LOW) {
				level = Level.MED;
			}

			estimate.put(uuid, level);
		}
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		if (estimate.isEmpty()) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) return;

		for (AbstractClientPlayerEntity other : client.world.getPlayers()) {
			if (other == client.player) continue;
			Level level = estimate.get(other.getUuid());
			if (level == null) continue;
			if (other.getPos().distanceTo(client.player.getPos()) > config.enemyFoodRadius) continue;

			Box box = other.getBoundingBox();
			int color = switch (level) {
				case LOW -> 0xFFFF5555;
				case MED -> 0xFFFFD700;
				case HIGH -> 0xFF55FF55;
			};
			RenderUtil.drawWorldText(context, new Vec3d(other.getX(), box.maxY + 0.7, other.getZ()), "🍞 " + level, color);
		}
	}

	@Override
	public void onDisconnect() {
		estimate.clear();
		lastHealth.clear();
	}
}
