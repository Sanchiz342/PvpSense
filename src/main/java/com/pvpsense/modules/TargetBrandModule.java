package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Counts our hits per target UUID (fed from AttackEntityCallback in PvpSenseMod).
 * Below the threshold → "n/4" counter above the target's head; at threshold → a real glow
 * highlight (the same silhouette effect as the vanilla Glowing potion / spectator mode,
 * visible through walls) instead of a hand-drawn wireframe box.
 * MixinEntity forces isGlowing()/getTeamColorValue() for branded UUIDs — see isBranded().
 * Entry expires after N seconds without a hit; everything resets on disconnect.
 */
public class TargetBrandModule implements Module {

	private static final int BRAND_COLOR = 0xFFAA00; // orange, read by MixinEntity#getTeamColorValue

	private record HitData(int hits, long lastHitAt) {
	}

	private final ConfigManager config;
	private final Map<UUID, HitData> targets = new HashMap<>();

	public TargetBrandModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "target_brand";
	}

	@Override
	public String displayName() {
		return "TargetBrand";
	}

	@Override
	public String description() {
		return "Рахує твої удари по цілі; після N ударів — outline на ворозі + лічильник над головою.";
	}

	@Override
	public boolean isEnabled() {
		return config.targetBrand;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.targetBrand = enabled;
		if (!enabled) targets.clear();
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofInt("Hits to brand", () -> config.targetBrandHits, v -> config.targetBrandHits = Math.max(1, v)),
				Setting.ofDouble("Fade after (sec)", () -> config.targetBrandFadeSeconds, v -> config.targetBrandFadeSeconds = v)
		);
	}

	/** Fed from AttackEntityCallback in PvpSenseMod. */
	public void onAttack(Entity target) {
		if (!isEnabled() || !(target instanceof AbstractClientPlayerEntity)) return;
		HitData old = targets.get(target.getUuid());
		int hits = old == null ? 1 : old.hits() + 1;
		targets.put(target.getUuid(), new HitData(hits, System.currentTimeMillis()));
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (targets.isEmpty()) return;
		long cutoff = System.currentTimeMillis() - (long) (config.targetBrandFadeSeconds * 1000);
		targets.values().removeIf(data -> data.lastHitAt() < cutoff);
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		if (targets.isEmpty()) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) return;

		// branded targets need no manual draw here: MixinEntity makes them glow every frame
		// through the vanilla entity renderer. Only the pre-brand "n/4" counter is our own draw.
		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			HitData data = targets.get(player.getUuid());
			if (data == null || data.hits() >= config.targetBrandHits) continue;

			Box box = player.getBoundingBox();
			RenderUtil.drawWorldText(context,
					new Vec3d(player.getX(), box.maxY + 0.4, player.getZ()),
					data.hits() + "/" + config.targetBrandHits, 0xFFFFAA00);
		}
	}

	/** Read by MixinEntity to force the vanilla glow outline on branded targets. */
	public boolean isBranded(UUID uuid) {
		HitData data = targets.get(uuid);
		return data != null && data.hits() >= config.targetBrandHits;
	}

	public int brandColor() {
		return BRAND_COLOR;
	}

	/** True while any target is branded — used by RageShield to know we're in combat. */
	public boolean hasTarget() {
		if (!isEnabled()) return false;
		return targets.values().stream().anyMatch(d -> d.hits() >= config.targetBrandHits);
	}

	@Override
	public void onDisconnect() {
		targets.clear();
	}
}
