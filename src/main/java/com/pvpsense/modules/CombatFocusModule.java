package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Extends TargetBrand to two-way combat: tracks hits we deal AND hits we take, per player.
 * Whoever has the highest dealt+received total is "focus" — a red glow via a REAL client-side
 * scoreboard team (not a color override like TargetBrand uses), so the game's own team-color
 * pipeline colors the outline. isGlowing() is still forced through MixinEntity, same as
 * TargetBrand, since actual Glowing status is server-authoritative.
 */
public class CombatFocusModule implements Module {

	private static final String TEAM_NAME = "pvpsense_focus";

	// ponytail: "who hit us" is approximated as the nearest player in melee range the tick our
	// hurtTime ticks up — a client-only mod has no attacker id for incoming damage. Good enough
	// for 1v1s, gets noisy in group fights. Upgrade path: a server-side companion that reports
	// the real attacker.
	private static final double ATTACKER_REACH = 4.0;

	private record CombatData(int dealtHits, int receivedHits, long lastCombatTime) {
		int total() {
			return dealtHits + receivedHits;
		}
	}

	private final ConfigManager config;
	private final Map<UUID, CombatData> combat = new HashMap<>();
	private UUID focusTarget;
	private int prevHurtTime = 0;

	public CombatFocusModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "combat_focus";
	}

	@Override
	public String displayName() {
		return "CombatFocus";
	}

	@Override
	public String description() {
		return "Виділяє гравця з найактивнішим обміном ударами червоним світінням і написом FOCUS.";
	}

	@Override
	public boolean isEnabled() {
		return config.combatFocus;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.combatFocus = enabled;
		if (!enabled) reset();
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofDouble("Focus timeout (sec)", () -> config.combatFocusTimeoutSeconds, v -> config.combatFocusTimeoutSeconds = Math.max(0.5, v))
		);
	}

	/** Fed from AttackEntityCallback in PvpSenseMod — a hit we dealt. */
	public void onAttack(Entity target) {
		if (!isEnabled() || !(target instanceof AbstractClientPlayerEntity)) return;
		record(target.getUuid(), true);
	}

	private void record(UUID uuid, boolean dealt) {
		CombatData old = combat.get(uuid);
		int dealtHits = (old == null ? 0 : old.dealtHits()) + (dealt ? 1 : 0);
		int receivedHits = (old == null ? 0 : old.receivedHits()) + (dealt ? 0 : 1);
		combat.put(uuid, new CombatData(dealtHits, receivedHits, System.currentTimeMillis()));
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null || client.world == null) {
			prevHurtTime = 0;
			return;
		}

		detectIncomingHit(client);

		long cutoff = System.currentTimeMillis() - (long) (config.combatFocusTimeoutSeconds * 1000);
		combat.values().removeIf(data -> data.lastCombatTime() < cutoff);

		UUID best = null;
		int bestTotal = 0;
		for (Map.Entry<UUID, CombatData> entry : combat.entrySet()) {
			if (entry.getValue().total() > bestTotal) {
				bestTotal = entry.getValue().total();
				best = entry.getKey();
			}
		}
		if (!java.util.Objects.equals(best, focusTarget)) {
			applyFocusTeam(client, best);
		}
	}

	/** Nearest player in melee range the tick we get hurt — see the ponytail note above onAttack. */
	private void detectIncomingHit(MinecraftClient client) {
		int hurtTime = client.player.hurtTime;
		boolean justHurt = hurtTime > prevHurtTime;
		prevHurtTime = hurtTime;
		if (!justHurt) return;

		AbstractClientPlayerEntity nearest = null;
		double nearestDist = ATTACKER_REACH;
		for (AbstractClientPlayerEntity other : client.world.getPlayers()) {
			if (other == client.player) continue;
			double dist = other.getPos().distanceTo(client.player.getPos());
			if (dist < nearestDist) {
				nearestDist = dist;
				nearest = other;
			}
		}
		if (nearest != null) record(nearest.getUuid(), false);
	}

	/** Moves real scoreboard-team membership to the new focus target so vanilla colors the glow red. */
	private void applyFocusTeam(MinecraftClient client, UUID newFocus) {
		Scoreboard scoreboard = client.world.getScoreboard();
		Team team = getOrCreateTeam(scoreboard);
		for (String member : new ArrayList<>(team.getPlayerList())) {
			scoreboard.removeScoreHolderFromTeam(member, team);
		}

		focusTarget = newFocus;
		if (focusTarget == null) return;

		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			if (player.getUuid().equals(focusTarget)) {
				scoreboard.addScoreHolderToTeam(player.getNameForScoreboard(), team);
				break;
			}
		}
	}

	private Team getOrCreateTeam(Scoreboard scoreboard) {
		Team team = scoreboard.getTeam(TEAM_NAME);
		if (team == null) {
			team = scoreboard.addTeam(TEAM_NAME);
			team.setColor(Formatting.RED);
		}
		return team;
	}

	/** Read by MixinEntity to force the vanilla glow outline on the focus target. */
	public boolean isFocusTarget(UUID uuid) {
		return isEnabled() && uuid.equals(focusTarget);
	}

	/** True while we have an active focus target — used by RageShield to know we're in combat. */
	public boolean hasFocus() {
		return isEnabled() && focusTarget != null;
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		if (focusTarget == null) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) return;

		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			if (!player.getUuid().equals(focusTarget)) continue;
			Box box = player.getBoundingBox();
			RenderUtil.drawWorldText(context, new Vec3d(player.getX(), box.maxY + 0.4, player.getZ()), "FOCUS", 0xFFFF3030);
			break;
		}
	}

	private void reset() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (focusTarget != null && client.world != null) {
			applyFocusTeam(client, null);
		}
		focusTarget = null;
		combat.clear();
	}

	@Override
	public void onDisconnect() {
		// no need to touch the scoreboard here — it belongs to the ClientWorld being torn down
		focusTarget = null;
		combat.clear();
		prevHurtTime = 0;
	}
}
