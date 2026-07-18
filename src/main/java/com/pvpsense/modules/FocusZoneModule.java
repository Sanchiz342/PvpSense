package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * On taking damage → red vignette on the screen edges, fading out over N seconds.
 * Damage detection: hurtTime jumps up when the client is hurt — no mixin needed.
 *
 * ponytail: "vignette" is 3 nested translucent frames, not a gradient texture.
 * Swap for a real vignette texture overlay if the look matters.
 */
public class FocusZoneModule implements Module {

	private final ConfigManager config;
	private int prevHurtTime = 0;
	private long hurtAt = 0;

	public FocusZoneModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "focus_zone";
	}

	@Override
	public String displayName() {
		return "FocusZone";
	}

	@Override
	public String description() {
		return "Червона віньєтка по краях екрана при отриманні удару, згасає за пару секунд.";
	}

	@Override
	public boolean isEnabled() {
		return config.focusZone;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.focusZone = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Fade (sec)", () -> config.focusFadeSeconds, v -> config.focusFadeSeconds = Math.max(0.1, v))
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null) {
			prevHurtTime = 0;
			return;
		}
		int hurtTime = client.player.hurtTime;
		if (hurtTime > prevHurtTime) {
			hurtAt = System.currentTimeMillis();
		}
		prevHurtTime = hurtTime;
	}

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		if (hurtAt == 0) return;
		double elapsed = (System.currentTimeMillis() - hurtAt) / 1000.0;
		if (elapsed >= config.focusFadeSeconds) return;

		float fade = 1.0F - (float) (elapsed / config.focusFadeSeconds);
		int thickness = Math.min(context.getScaledWindowWidth(), context.getScaledWindowHeight()) / 12;
		// nested frames, thicker = fainter → cheap vignette
		for (int i = 0; i < 3; i++) {
			int alpha = (int) (fade * (90 - i * 25));
			RenderUtil.drawScreenBorder(context, thickness * (i + 1) / 3, (alpha << 24) | 0xCC0000);
		}
	}

	@Override
	public void onDisconnect() {
		hurtAt = 0;
		prevHurtTime = 0;
	}
}
