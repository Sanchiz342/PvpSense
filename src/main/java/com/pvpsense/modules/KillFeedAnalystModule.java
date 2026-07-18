package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses death messages from chat; killers stay "hot" for N seconds and are recolored
 * in the tab list by MixinPlayerListEntry.
 *
 * The death parser is shared: TiltDetectorModule calls parseDeath() too — one regex, one place.
 * ponytail: matches the "<victim> ... by <killer>" family of vanilla death messages only;
 * environmental deaths (fall/lava) have no killer and aren't PvP-relevant.
 */
public class KillFeedAnalystModule implements Module {

	private static final Pattern KILLED_BY = Pattern.compile("^(\\w+) .*\\bby (\\w+)");

	private final ConfigManager config;
	private final Map<String, Long> lastKillAt = new HashMap<>();

	public KillFeedAnalystModule(ConfigManager config) {
		this.config = config;
	}

	public record Death(String victim, String killer) {
	}

	public static Optional<Death> parseDeath(String message) {
		Matcher m = KILLED_BY.matcher(message);
		return m.find() ? Optional.of(new Death(m.group(1), m.group(2))) : Optional.empty();
	}

	@Override
	public String id() {
		return "killfeed_analyst";
	}

	@Override
	public String displayName() {
		return "KillFeedAnalyst";
	}

	@Override
	public String description() {
		return "Підсвічує в таб-листі гравців, що щойно когось убили (кілька секунд після килу).";
	}

	@Override
	public boolean isEnabled() {
		return config.killFeedAnalyst;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.killFeedAnalyst = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofInt("Hot duration (sec)", () -> config.killFeedHotSeconds, v -> config.killFeedHotSeconds = v)
		);
	}

	/** Fed from the game-message hook in PvpSenseMod. */
	public void onGameMessage(String message) {
		parseDeath(message).ifPresent(death -> lastKillAt.put(death.killer(), System.currentTimeMillis()));
	}

	public boolean isHot(String playerName) {
		Long at = lastKillAt.get(playerName);
		return at != null && System.currentTimeMillis() - at < config.killFeedHotSeconds * 1000L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (lastKillAt.isEmpty()) return;
		long cutoff = System.currentTimeMillis() - config.killFeedHotSeconds * 1000L;
		lastKillAt.values().removeIf(at -> at < cutoff);
	}

	@Override
	public void onDisconnect() {
		lastKillAt.clear();
	}
}
