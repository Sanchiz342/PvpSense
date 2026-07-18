package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/**
 * Client-side permanent night vision: applies the effect locally (ambient/no particles/no HUD icon)
 * and refreshes it before the 800-tick duration can run out, so it never flickers at the end.
 *
 * ponytail: the effect is client-only — the server never knows, and any server-sent effect update
 * for the player will overwrite it until the next refresh tick. Fine for a visibility tweak.
 */
public class NightVisionModule implements Module {

	private static final int DURATION = 800;
	private static final int REFRESH_INTERVAL = 600; // < DURATION, so it tops up before expiry

	private final ConfigManager config;
	private int ticks;

	public NightVisionModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "night_vision";
	}

	@Override
	public String displayName() {
		return "NightVision";
	}

	@Override
	public String description() {
		return "Постійний нічний зір (клієнтський ефект, без частинок та іконки).";
	}

	@Override
	public boolean isEnabled() {
		return config.nightVision;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.nightVision = enabled;
		if (!enabled) {
			MinecraftClient client = MinecraftClient.getInstance();
			if (client.player != null) {
				client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
			}
			ticks = 0;
		}
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null) return;

		boolean missing = !client.player.hasStatusEffect(StatusEffects.NIGHT_VISION);
		if (missing || ticks++ >= REFRESH_INTERVAL) {
			client.player.addStatusEffect(new StatusEffectInstance(
					StatusEffects.NIGHT_VISION, DURATION, 0, false, false, false));
			ticks = 0;
		}
	}

	@Override
	public void onDisconnect() {
		ticks = 0;
	}
}
