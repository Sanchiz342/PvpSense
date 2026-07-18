package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;

/**
 * While the local player has Blindness, forces brightness (gamma) to max and restores the
 * original value when it ends.
 *
 * ponytail: gamma only fights the darkness, not the blindness fog (which needs a fog mixin).
 * Good enough to see your hotbar/nearby; upgrade to a BackgroundRenderer fog mixin if you need
 * full-distance vision under blindness.
 */
public class AntiBlindModule implements Module {

	private final ConfigManager config;
	private Double savedGamma;

	public AntiBlindModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "anti_blind";
	}

	@Override
	public String displayName() {
		return "AntiBlind";
	}

	@Override
	public String description() {
		return "Піднімає яскравість на максимум під час ефекту сліпоти й повертає назад після нього.";
	}

	@Override
	public boolean isEnabled() {
		return config.antiBlind;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.antiBlind = enabled;
		if (!enabled) restore();
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null) {
			restore();
			return;
		}

		boolean blind = client.player.hasStatusEffect(StatusEffects.BLINDNESS);
		if (blind && savedGamma == null) {
			savedGamma = client.options.getGamma().getValue();
			client.options.getGamma().setValue(1.0); // SimpleOption clamps to its 0..1 range
		} else if (!blind && savedGamma != null) {
			restore();
		}
	}

	private void restore() {
		if (savedGamma == null) return;
		MinecraftClient.getInstance().options.getGamma().setValue(savedGamma);
		savedGamma = null;
	}

	@Override
	public void onDisconnect() {
		restore();
	}
}
