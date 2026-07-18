package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Someone is aiming at us (dot(their look, toward us) > threshold) while being outside
 * our own FOV → one beep (cooldown) + red marker at the screen edge in their direction.
 */
public class EngageSenseModule implements Module {

	private static final long SOUND_COOLDOWN_MS = 2000;

	private final ConfigManager config;
	private AbstractClientPlayerEntity watcher;
	private double watcherRelativeYaw; // angle used both to trigger and to place the marker — must match
	private long lastSoundAt = 0;

	public EngageSenseModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "engage_sense";
	}

	@Override
	public String displayName() {
		return "EngageSense";
	}

	@Override
	public String description() {
		return "Звук + маркер на краю екрана, коли хтось цілиться в тебе, а він поза твоїм оглядом.";
	}

	@Override
	public boolean isEnabled() {
		return config.engageSense;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.engageSense = enabled;
		if (!enabled) watcher = null;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Dot threshold", () -> config.engageDot, v -> config.engageDot = v),
				Setting.ofDouble("Our FOV (deg)", () -> config.engageFov, v -> config.engageFov = v),
				Setting.ofDouble("Range", () -> config.engageRange, v -> config.engageRange = v)
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		watcher = null;
		if (client.player == null || client.world == null) return;

		Vec3d us = client.player.getEyePos();

		for (AbstractClientPlayerEntity other : client.world.getPlayers()) {
			if (other == client.player) continue;
			if (other.getPos().distanceTo(client.player.getPos()) > config.engageRange) continue;

			Vec3d theirEye = other.getEyePos();
			Vec3d towardUs = us.subtract(theirEye).normalize();
			// are THEY aiming at us — full 3D, their pitch matters for whether they're aiming at our head
			if (other.getRotationVec(1.0F).dotProduct(towardUs) < config.engageDot) continue;

			// are they outside OUR view — horizontal-only (yaw), same angle the marker below uses.
			// Using the full 3D angle here (with our pitch) made the trigger and the on-screen
			// position disagree: looking straight down could "hide" someone standing right in
			// front of us horizontally, and the marker would land somewhere that didn't match.
			double dx = theirEye.x - us.x;
			double dz = theirEye.z - us.z;
			double bearingToThem = Math.toDegrees(Math.atan2(-dx, dz));
			double relativeYaw = MathHelper.wrapDegrees(bearingToThem - client.player.getYaw());
			if (Math.abs(relativeYaw) > config.engageFov / 2.0) {
				watcher = other; // they see us, we don't have them in our horizontal view
				watcherRelativeYaw = relativeYaw;
				break;
			}
		}

		if (watcher != null && System.currentTimeMillis() - lastSoundAt > SOUND_COOLDOWN_MS) {
			lastSoundAt = System.currentTimeMillis();
			client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.4F));
		}
	}

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		if (watcher == null) return;

		// screen-edge marker at the same relative yaw that triggered the alert — guaranteed to match
		double rad = Math.toRadians(watcherRelativeYaw);
		int cx = context.getScaledWindowWidth() / 2;
		int cy = context.getScaledWindowHeight() / 2;
		int radius = Math.min(cx, cy) - 24;
		int ix = cx + (int) Math.round(Math.sin(rad) * radius);
		int iy = cy - (int) Math.round(Math.cos(rad) * radius);

		context.fill(ix - 4, iy - 4, ix + 4, iy + 4, 0xFFFF3B30);
	}

	@Override
	public void onDisconnect() {
		watcher = null;
	}
}
