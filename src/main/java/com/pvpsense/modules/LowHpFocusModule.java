package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;

/**
 * Declutters the HUD below 3 hearts so you focus on the fight. MixinInGameHud reads isActive()
 * and skips the experience bar and hotbar while it's true.
 *
 * ponytail: hides XP bar + hotbar only. The "keep just one weapon slot" and "keep armor/hunger
 * separate from HP" parts were cut — the hotbar renders as one unit, and armor/hunger share
 * renderStatusBars with the health bar, so splitting them needs a much deeper mixin than the
 * benefit warrants. Health bar (in renderStatusBars) stays visible. No fade — hard cut.
 */
public class LowHpFocusModule implements Module {

	private static final float HP_THRESHOLD = 6.0F;

	private final ConfigManager config;

	public LowHpFocusModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "low_hp_focus";
	}

	@Override
	public String displayName() {
		return "LowHPFocus";
	}

	@Override
	public String description() {
		return "Нижче 3 сердець ховає хотбар і смугу досвіду, щоб не відволікали в бою.";
	}

	@Override
	public boolean isEnabled() {
		return config.lowHpFocus;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.lowHpFocus = enabled;
	}

	/** True while HUD clutter should be hidden — read by MixinInGameHud. */
	public boolean isActive() {
		if (!isEnabled()) return false;
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player != null && client.player.getHealth() < HP_THRESHOLD;
	}
}
