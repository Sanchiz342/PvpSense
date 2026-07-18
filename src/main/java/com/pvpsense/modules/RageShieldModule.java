package com.pvpsense.modules;

import com.pvpsense.PvpSenseMod;
import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Suppresses incoming chat while you're in active combat (CombatFocus has a focus, or TargetBrand
 * has a branded target) so it can't distract you. MixinChatHud queues + cancels messages while
 * isCombatActive(); onTick flushes the queue once combat ends (or drops it if the queue setting
 * is off).
 */
public class RageShieldModule implements Module {

	private final ConfigManager config;
	private final Deque<Text> queued = new ArrayDeque<>();

	public RageShieldModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "rage_shield";
	}

	@Override
	public String displayName() {
		return "RageShield";
	}

	@Override
	public String description() {
		return "Блокує вхідний чат під час бою; після бою показує пропущені повідомлення (опційно).";
	}

	@Override
	public boolean isEnabled() {
		return config.rageShield;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.rageShield = enabled;
		if (!enabled) queued.clear();
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofString("Show queue after fight (true/false)",
						() -> String.valueOf(config.rageShieldShowQueue),
						v -> config.rageShieldShowQueue = Boolean.parseBoolean(v))
		);
	}

	public boolean isCombatActive() {
		PvpSenseMod mod = PvpSenseMod.INSTANCE;
		if (mod == null) return false;
		return mod.combatFocus.hasFocus() || mod.targetBrand.hasTarget();
	}

	/** Called from MixinChatHud to stash a message it cancelled. */
	public void queue(Text message) {
		queued.addLast(message);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (queued.isEmpty() || isCombatActive()) return;

		if (config.rageShieldShowQueue && client.inGameHud != null) {
			// combat is over — replay held messages; they pass through since isCombatActive() is now false
			while (!queued.isEmpty()) {
				client.inGameHud.getChatHud().addMessage(queued.pollFirst());
			}
		} else {
			queued.clear();
		}
	}

	@Override
	public void onDisconnect() {
		queued.clear();
	}
}
