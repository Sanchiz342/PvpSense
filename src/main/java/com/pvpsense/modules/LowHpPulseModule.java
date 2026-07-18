package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * HP below threshold → pulsing red screen border.
 * Pulse rate: 60 + (threshold - hpPercent) * 3 BPM — lower HP, faster pulse.
 */
public class LowHpPulseModule implements Module {

	private final ConfigManager config;

	public LowHpPulseModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "low_hp_pulse";
	}

	@Override
	public String displayName() {
		return "LowHpPulse";
	}

	@Override
	public String description() {
		return "Пульсуючий червоний бордер, коли HP нижче порогу. Що менше HP — то швидший пульс.";
	}

	@Override
	public boolean isEnabled() {
		return config.lowHpPulse;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.lowHpPulse = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("HP threshold (%)", () -> config.lowHpThresholdPercent, v -> config.lowHpThresholdPercent = v)
		);
	}

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.player.isDead()) return;

		double hpPercent = client.player.getHealth() / client.player.getMaxHealth() * 100.0;
		if (hpPercent >= config.lowHpThresholdPercent) return;

		double bpm = 60.0 + (config.lowHpThresholdPercent - hpPercent) * 3.0;
		double phase = System.currentTimeMillis() / 1000.0 * (bpm / 60.0) * 2.0 * Math.PI;
		float pulse = (float) (Math.sin(phase) + 1.0) / 2.0F; // 0..1

		int alpha = (int) (60 + pulse * 140); // never fully invisible while low
		RenderUtil.drawScreenBorder(context, 4, (alpha << 24) | 0xFF0000);
	}
}
