package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Draws the return path of an enemy's loyalty trident (trident → its owner) and warns if that
 * straight line passes near us, with a beep the first frame it does.
 *
 * ponytail: "returning" is detected as flight (not inGround) with velocity pointing at the owner —
 * TridentEntity exposes no public isReturning(). Straight line to owner, since loyalty return
 * homes directly rather than arcing.
 */
public class TridentReturnModule implements Module {

	private static final double WARN_DISTANCE = 1.5;

	private final ConfigManager config;
	private boolean crossingLastFrame = false;

	public TridentReturnModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "trident_return";
	}

	@Override
	public String displayName() {
		return "TridentReturn";
	}

	@Override
	public String description() {
		return "Показує шлях повернення ворожого лоялті-тризуба і попереджає звуком, якщо він летить крізь нас.";
	}

	@Override
	public boolean isEnabled() {
		return config.tridentReturn;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.tridentReturn = enabled;
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || client.player == null) return;

		boolean crossingNow = false;
		Vec3d us = client.player.getEyePos();

		for (Entity entity : client.world.getEntities()) {
			if (!(entity instanceof TridentEntity trident)) continue;
			Entity owner = trident.getOwner();
			if (owner == null || owner == client.player) continue;   // only enemy tridents
			if (trident.isOnGround()) continue;   // must be in flight

			Vec3d from = trident.getPos();
			Vec3d toOwner = owner.getPos().add(0, owner.getStandingEyeHeight(), 0);
			Vec3d dir = toOwner.subtract(from);
			if (trident.getVelocity().normalize().dotProduct(dir.normalize()) < 0.5) continue; // not homing to owner

			RenderUtil.drawPolylineXray(context, List.of(from, toOwner), 1.0F, 0.2F, 0.2F, 0.9F);

			if (distancePointToSegment(us, from, toOwner) < WARN_DISTANCE) {
				crossingNow = true;
			}
		}

		if (crossingNow && !crossingLastFrame) {
			client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.8F));
		}
		crossingLastFrame = crossingNow;
	}

	private static double distancePointToSegment(Vec3d p, Vec3d a, Vec3d b) {
		Vec3d ab = b.subtract(a);
		double lenSq = ab.lengthSquared();
		if (lenSq < 1.0E-6) return p.distanceTo(a);
		double t = Math.max(0, Math.min(1, p.subtract(a).dotProduct(ab) / lenSq));
		return p.distanceTo(a.add(ab.multiply(t)));
	}

	@Override
	public void onDisconnect() {
		crossingLastFrame = false;
	}
}
