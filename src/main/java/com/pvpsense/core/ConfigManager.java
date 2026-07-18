package com.pvpsense.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * pvpsense.json — this class IS the config: Gson (de)serializes its public fields directly.
 * Static fields (GSON, PATH) are skipped by Gson by default.
 */
public class ConfigManager {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("pvpsense.json");

	// module toggles
	public boolean threatRadar = true;
	public boolean streamMode = false;
	public boolean killFeedAnalyst = true;
	public boolean strafeMirror = false;
	public boolean engageSense = true;
	public boolean tiltDetector = true;
	public boolean peekAssist = false;
	public boolean focusZone = true;
	public boolean lowHpPulse = true;
	public boolean targetBrand = true;
	public boolean combatFocus = true;
	public boolean jitterCorrection = false;
	public boolean enemyFoodLevel = true;
	public boolean projectileTracker = true;
	public boolean potionAimPredictor = true;
	public boolean enderChestRadar = true;
	public boolean tridentReturn = true;
	public boolean voidProximityAlert = true;
	public boolean antiBlind = false;
	public boolean nauseaCancel = false;
	public boolean lowHpFocus = false;
	public boolean rageShield = false;
	public boolean throwPreview = true;
	public boolean throwPreviewShowPotions = true;
	public boolean throwPreviewShowPearls = true;
	public boolean throwPreviewShowTridents = true;
	public boolean throwPreviewShowBow = true;
	public boolean throwPreviewShowCrossbow = true;
	public boolean lowFire = true;
	public boolean nightVision = false;
	public boolean witherHearts = true;
	public boolean witherHeartsShowValue = true;

	// tunables
	public double threatRadarRadius = 20.0;
	public double threatRadarDot = 0.7;
	public String streamPseudonym = "Player";
	public int killFeedHotSeconds = 10;
	public int strafeTrailTicks = 30;
	public double engageDot = 0.95;
	public double engageFov = 60.0;
	public double engageRange = 25.0;
	public double tiltThreshold = 0.6;
	public double peekRayRange = 4.0;
	public double focusFadeSeconds = 2.0;
	public double lowHpThresholdPercent = 30.0;
	public int targetBrandHits = 4;
	public double targetBrandFadeSeconds = 5.0;
	public double combatFocusTimeoutSeconds = 8.0;
	public double jitterThreshold = 2.0;
	public double jitterSmoothingWeight = 0.7;
	public double enemyFoodRadius = 20.0;
	public double projectileTrackerRange = 64.0;
	public double voidProximityRadius = 15.0;
	public boolean rageShieldShowQueue = true;
	public double lowFireHeight = 0.1;

	public static ConfigManager load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
				ConfigManager loaded = GSON.fromJson(reader, ConfigManager.class);
				if (loaded != null) return loaded;
			} catch (IOException e) {
				System.err.println("[PvPSense] Failed to load config, using defaults: " + e.getMessage());
			}
		}
		ConfigManager defaults = new ConfigManager();
		defaults.save();
		return defaults;
	}

	public void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			System.err.println("[PvPSense] Failed to save config: " + e.getMessage());
		}
	}
}
