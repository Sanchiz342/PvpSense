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
import java.util.Map;
import java.util.UUID;

/**
 * Marks a player "OPEN" for 3s when they open an ender chest, drawing an icon + red text overhead.
 *
 * ponytail: the server only sends the ender-chest OpenScreen packet to the player who opened it —
 * i.e. US. There is NO client-side signal for an ENEMY opening their ender chest, so this can
 * realistically only flag the local player. Kept as-is for honesty; enemy detection would require
 * a server-side companion mod that broadcasts container opens.
 */
public class EnderChestRadarModule implements Module {

	private static final long VULNERABLE_MS = 3000;

	private final ConfigManager config;
	private final Map<UUID, Long> openedAt = new HashMap<>();

	public EnderChestRadarModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "ender_chest_radar";
	}

	@Override
	public String displayName() {
		return "EnderChestRadar";
	}

	@Override
	public String description() {
		return "Позначає гравця 'OPEN', коли він відкрив ендер-скриню. Клієнтськи видно лише власне відкриття.";
	}

	@Override
	public boolean isEnabled() {
		return config.enderChestRadar;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.enderChestRadar = enabled;
		if (!enabled) openedAt.clear();
	}

	/** Called from MixinClientPlayNetworkHandler when an ender-chest screen opens. */
	public void markOpen(UUID uuid) {
		if (isEnabled()) openedAt.put(uuid, System.currentTimeMillis());
	}

	private boolean isVulnerable(UUID uuid) {
		Long at = openedAt.get(uuid);
		return at != null && System.currentTimeMillis() - at < VULNERABLE_MS;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (openedAt.isEmpty()) return;
		long cutoff = System.currentTimeMillis() - VULNERABLE_MS;
		openedAt.values().removeIf(at -> at < cutoff);
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		if (openedAt.isEmpty()) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) return;

		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			if (!isVulnerable(player.getUuid())) continue;
			Box box = player.getBoundingBox();
			RenderUtil.drawWorldText(context, new Vec3d(player.getX(), box.maxY + 0.5, player.getZ()), "📦 OPEN", 0xFFFF3030);
		}
	}

	@Override
	public void onDisconnect() {
		openedAt.clear();
	}
}
