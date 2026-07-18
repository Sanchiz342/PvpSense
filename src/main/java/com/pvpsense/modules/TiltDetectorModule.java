package com.pvpsense.modules;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Session K/D vs your historical average (pvpsense_stats.json). Session K/D below
 * tiltThreshold (default 60%) of average → on-screen warning. Session folds into
 * history on disconnect. Stats persistence lives here — this module is its only user.
 */
public class TiltDetectorModule implements Module {

	private static final int MIN_DEATHS_FOR_WARNING = 3;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path STATS_PATH = FabricLoader.getInstance().getConfigDir().resolve("pvpsense_stats.json");

	private static class Stats {
		long totalKills = 0;
		long totalDeaths = 0;
	}

	private final ConfigManager config;
	private final Stats stats;
	private long sessionKills = 0;
	private long sessionDeaths = 0;

	public TiltDetectorModule(ConfigManager config) {
		this.config = config;
		this.stats = loadStats();
	}

	@Override
	public String id() {
		return "tilt_detector";
	}

	@Override
	public String displayName() {
		return "TiltDetector";
	}

	@Override
	public String description() {
		return "Попереджає на екрані, коли твій K/D у сесії просів нижче історичного середнього.";
	}

	@Override
	public boolean isEnabled() {
		return config.tiltDetector;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.tiltDetector = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Warn below (fraction of avg K/D)", () -> config.tiltThreshold, v -> config.tiltThreshold = v)
		);
	}

	/** Fed from the game-message hook in PvpSenseMod (shared parser in KillFeedAnalystModule). */
	public void onDeath(String victim, String killer, String ownName) {
		if (ownName.equals(killer)) sessionKills++;
		if (ownName.equals(victim)) sessionDeaths++;
	}

	@Override
	public void onDisconnect() {
		if (sessionKills == 0 && sessionDeaths == 0) return;
		stats.totalKills += sessionKills;
		stats.totalDeaths += sessionDeaths;
		saveStats();
		sessionKills = 0;
		sessionDeaths = 0;
	}

	private double averageKD() {
		if (stats.totalDeaths == 0) return stats.totalKills > 0 ? stats.totalKills : 1.0;
		return (double) stats.totalKills / stats.totalDeaths;
	}

	private boolean isTilted() {
		if (sessionDeaths < MIN_DEATHS_FOR_WARNING) return false;
		double sessionKD = (double) sessionKills / sessionDeaths;
		return sessionKD < averageKD() * config.tiltThreshold;
	}

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		if (!isTilted()) return;
		MinecraftClient client = MinecraftClient.getInstance();
		Text warning = Text.literal("⚠ K/D well below your average — maybe take a break");
		int x = (context.getScaledWindowWidth() - client.textRenderer.getWidth(warning)) / 2;
		context.drawTextWithShadow(client.textRenderer, warning, x, 20, 0xFFFF5555);
	}

	private static Stats loadStats() {
		if (Files.exists(STATS_PATH)) {
			try (Reader reader = Files.newBufferedReader(STATS_PATH, StandardCharsets.UTF_8)) {
				Stats loaded = GSON.fromJson(reader, Stats.class);
				if (loaded != null) return loaded;
			} catch (IOException e) {
				System.err.println("[PvPSense] Failed to load stats: " + e.getMessage());
			}
		}
		return new Stats();
	}

	private void saveStats() {
		try {
			Files.createDirectories(STATS_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(STATS_PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(stats, writer);
			}
		} catch (IOException e) {
			System.err.println("[PvPSense] Failed to save stats: " + e.getMessage());
		}
	}
}
