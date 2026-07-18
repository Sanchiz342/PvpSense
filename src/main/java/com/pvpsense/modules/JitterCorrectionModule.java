package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Smooths shaky aim: keeps the last 5 yaw values, and if the stddev of their per-tick deltas
 * exceeds a threshold (i.e. the camera is jittering), blends the current yaw toward the previous
 * one via a moving average (weight*current + (1-weight)*previous).
 *
 * ponytail: only yaw is smoothed (horizontal shake is what jitter looks like); this fights raw
 * mouse input by design, so it's off by default. Add pitch smoothing the same way if needed.
 */
public class JitterCorrectionModule implements Module {

	private static final int WINDOW = 5;

	private final ConfigManager config;
	private final Deque<Float> yawHistory = new ArrayDeque<>();
	private float prevYaw;
	private boolean hasPrev;

	public JitterCorrectionModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "jitter_correction";
	}

	@Override
	public String displayName() {
		return "JitterCorrection";
	}

	@Override
	public String description() {
		return "Згладжує тремтіння прицілу (moving average по yaw), коли відхилення руху надто велике.";
	}

	@Override
	public boolean isEnabled() {
		return config.jitterCorrection;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.jitterCorrection = enabled;
		if (!enabled) {
			yawHistory.clear();
			hasPrev = false;
		}
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Jitter threshold", () -> config.jitterThreshold, v -> config.jitterThreshold = v),
				Setting.ofDouble("Smoothing weight", () -> config.jitterSmoothingWeight, v -> config.jitterSmoothingWeight = MathHelper.clamp(v, 0.0, 1.0))
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null) {
			yawHistory.clear();
			hasPrev = false;
			return;
		}

		float yaw = client.player.getYaw();
		yawHistory.addLast(yaw);
		while (yawHistory.size() > WINDOW) yawHistory.removeFirst();

		if (yawHistory.size() >= WINDOW && hasPrev && stddevOfDeltas() > config.jitterThreshold) {
			float w = (float) config.jitterSmoothingWeight;
			float smoothed = w * yaw + (1 - w) * prevYaw;
			client.player.setYaw(smoothed);
			yaw = smoothed;
		}

		prevYaw = yaw;
		hasPrev = true;
	}

	private double stddevOfDeltas() {
		Float[] values = yawHistory.toArray(new Float[0]);
		double[] deltas = new double[values.length - 1];
		double mean = 0;
		for (int i = 0; i < deltas.length; i++) {
			deltas[i] = MathHelper.wrapDegrees(values[i + 1] - values[i]);
			mean += deltas[i];
		}
		mean /= deltas.length;
		double variance = 0;
		for (double d : deltas) variance += (d - mean) * (d - mean);
		return Math.sqrt(variance / deltas.length);
	}
}
