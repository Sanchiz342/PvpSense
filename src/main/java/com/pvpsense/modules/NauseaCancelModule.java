package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;

/**
 * Toggle holder for the nausea overlay cancel — the actual work is in MixinGameRenderer, which
 * skips renderNausea() while this module is enabled (the warp only draws when nauseated anyway).
 */
public class NauseaCancelModule implements Module {

	private final ConfigManager config;

	public NauseaCancelModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "nausea_cancel";
	}

	@Override
	public String displayName() {
		return "NauseaCancel";
	}

	@Override
	public String description() {
		return "Прибирає екранне спотворення від ефекту нудоти (Nausea).";
	}

	@Override
	public boolean isEnabled() {
		return config.nauseaCancel;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.nauseaCancel = enabled;
	}
}
