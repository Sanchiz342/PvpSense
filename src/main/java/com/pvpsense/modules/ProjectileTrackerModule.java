package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import com.pvpsense.util.TrajectorySim;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;

/**
 * Predicts and draws arrow and ender-pearl trajectories, X-ray (through blocks), with a cross at
 * the landing spot. Own vs enemy is colored differently so you can read the board at a glance:
 * enemy pearl = red, own pearl = green, arrows = orange. Simulation matches vanilla drag/gravity
 * (arrow gravity 0.05, pearl 0.03, drag 0.99) via the shared TrajectorySim.
 */
public class ProjectileTrackerModule implements Module {

	private static final int MAX_TICKS = 60;

	private final ConfigManager config;

	public ProjectileTrackerModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "projectile_tracker";
	}

	@Override
	public String displayName() {
		return "ProjectileTracker";
	}

	@Override
	public String description() {
		return "Прогнозує траєкторії стріл і перлів крізь блоки: своє зелене, вороже червоне, стріли помаранчеві.";
	}

	@Override
	public boolean isEnabled() {
		return config.projectileTracker;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.projectileTracker = enabled;
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || client.player == null) return;

		for (Entity entity : client.world.getEntities()) {
			if (entity.getPos().distanceTo(client.player.getPos()) > config.projectileTrackerRange) continue;

			double gravity;
			float r, g, b;
			if (entity instanceof EnderPearlEntity pearl) {
				gravity = 0.03;
				boolean own = pearl.getOwner() == client.player;
				r = own ? 0.2F : 1.0F;
				g = own ? 1.0F : 0.2F;
				b = 0.2F;
			} else if (entity instanceof PersistentProjectileEntity arrow) {
				if (arrow.isOnGround()) continue; // already landed
				gravity = 0.05;
				r = 1.0F;
				g = 0.55F;
				b = 0.1F;
			} else {
				continue;
			}

			TrajectorySim.Result result = TrajectorySim.simulate(
					client.world, entity.getPos(), entity.getVelocity(), gravity, 0.99, MAX_TICKS);
			RenderUtil.drawPolylineXray(context, result.points(), r, g, b, 0.9F);
			if (result.hitBlock()) {
				RenderUtil.drawImpactCrossXray(context, result.impact(), 0.4, 1.0F, 1.0F, 0.0F, 0.9F);
			}
		}
	}
}
