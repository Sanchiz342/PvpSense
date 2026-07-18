package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import com.pvpsense.util.TrajectorySim;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.potion.PotionUtil;

/**
 * Predicts thrown-splash-potion trajectories and draws a 4-block sphere at the impact point —
 * the actual splash radius. Sphere color = the potion's own mixed color (harming reads red,
 * slowness blue, poison green), so type is obvious without decoding effects by hand.
 */
public class PotionAimPredictorModule implements Module {

	private static final int MAX_TICKS = 60;
	private static final double SPLASH_RADIUS = 4.0;

	private final ConfigManager config;

	public PotionAimPredictorModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "potion_aim_predictor";
	}

	@Override
	public String displayName() {
		return "PotionAimPredictor";
	}

	@Override
	public String description() {
		return "Прогнозує політ кинутих зіль і малює сферу сплеску (4б) кольором за типом зілля, крізь блоки.";
	}

	@Override
	public boolean isEnabled() {
		return config.potionAimPredictor;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.potionAimPredictor = enabled;
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || client.player == null) return;

		for (Entity entity : client.world.getEntities()) {
			if (!(entity instanceof PotionEntity potion)) continue;

			int rgb = PotionUtil.getColor(potion.getStack());
			float r = ((rgb >> 16) & 0xFF) / 255.0F;
			float g = ((rgb >> 8) & 0xFF) / 255.0F;
			float b = (rgb & 0xFF) / 255.0F;

			TrajectorySim.Result result = TrajectorySim.simulate(
					client.world, potion.getPos(), potion.getVelocity(), 0.05, 0.99, MAX_TICKS);
			RenderUtil.drawPolylineXray(context, result.points(), r, g, b, 0.9F);
			RenderUtil.drawSphereXray(context, result.impact(), SPLASH_RADIUS, r, g, b, 0.7F);
		}
	}
}
