package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/**
 * Shrinks the vanilla full-screen "on fire" overlay down to a thin translucent strip at the
 * bottom of the screen, so burning doesn't block your view in a fight. The actual draw swap
 * happens in MixinInGameOverlayRenderer, which cancels renderFireOverlay() and substitutes the
 * strip sized by height().
 */
public class LowFireModule implements Module {

	private final ConfigManager config;

	public LowFireModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "low_fire";
	}

	@Override
	public String displayName() {
		return "LowFire";
	}

	@Override
	public String description() {
		return "Замінює повноекранний вогонь тонкою смужкою внизу екрана (висота — частка екрана 0..1).";
	}

	@Override
	public boolean isEnabled() {
		return config.lowFire;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.lowFire = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Fire height (0..1)", () -> config.lowFireHeight,
						v -> config.lowFireHeight = MathHelper.clamp(v, 0.0, 1.0))
		);
	}

	/** Read by MixinInGameOverlayRenderer for the strip height fraction of the screen. */
	public double height() {
		return config.lowFireHeight;
	}
}
