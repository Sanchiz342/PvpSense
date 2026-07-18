package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.ProcessUtil;
import net.minecraft.client.MinecraftClient;

import java.util.List;

/**
 * Detects OBS/Streamlabs/XSplit/Discord via ProcessHandle; while any is running, our own
 * nickname is swapped for a pseudonym in tab list (MixinPlayerListEntry) and chat (MixinChatHud).
 * Client-side only — the server and other players still see the real name.
 */
public class StreamModeModule implements Module {

	private static final List<String> WATCHED = List.of("obs", "streamlabs", "xsplit", "discord");
	// ponytail: 5s poll instead of process-event API — process lists don't change fast enough
	// to justify anything fancier.
	private static final int CHECK_INTERVAL_TICKS = 100;

	private final ConfigManager config;
	private boolean maskingActive = false;
	private int tickCounter = 0;

	public StreamModeModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "stream_mode";
	}

	@Override
	public String displayName() {
		return "StreamMode Pro";
	}

	@Override
	public String description() {
		return "Ховає твій нік за псевдонімом у таб-листі й чаті, коли запущено OBS/Streamlabs/XSplit/Discord. Тільки локально.";
	}

	@Override
	public boolean isEnabled() {
		return config.streamMode;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.streamMode = enabled;
		if (!enabled) maskingActive = false;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofString("Pseudonym", () -> config.streamPseudonym, v -> config.streamPseudonym = v)
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (tickCounter++ % CHECK_INTERVAL_TICKS != 0) return;
		maskingActive = ProcessUtil.isAnyRunning(WATCHED);
	}

	/** Mixins check this: mask only while enabled AND a stream tool is actually running. */
	public boolean shouldMask() {
		return isEnabled() && maskingActive;
	}

	public String pseudonym() {
		return config.streamPseudonym;
	}
}
