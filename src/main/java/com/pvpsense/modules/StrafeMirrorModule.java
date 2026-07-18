package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Last N ticks of our own positions rendered as a fading trail — see your strafe
 * pattern the way an opponent does.
 *
 * ponytail: trail = translucent bounding-box outlines, not a skinned player-model silhouette
 * (that needs EntityRenderDispatcher + per-limb alpha). Upgrade if boxes aren't readable enough.
 */
public class StrafeMirrorModule implements Module {

	private final ConfigManager config;
	private final ArrayDeque<Vec3d> trail = new ArrayDeque<>();

	public StrafeMirrorModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "strafe_mirror";
	}

	@Override
	public String displayName() {
		return "StrafeMirror";
	}

	@Override
	public String description() {
		return "Малює напівпрозорий слід твоїх останніх позицій — видно власний strafe-патерн.";
	}

	@Override
	public boolean isEnabled() {
		return config.strafeMirror;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.strafeMirror = enabled;
		if (!enabled) trail.clear();
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofInt("Trail length (ticks)", () -> config.strafeTrailTicks, v -> config.strafeTrailTicks = Math.max(1, v))
		);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null) return;
		trail.addLast(client.player.getPos());
		while (trail.size() > config.strafeTrailTicks) trail.removeFirst();
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || trail.isEmpty()) return;

		double halfWidth = client.player.getWidth() / 2.0;
		double height = client.player.getHeight();
		int i = 0;
		int count = trail.size();
		for (Vec3d pos : trail) {
			float alpha = 0.35F * (i + 1) / count; // oldest faintest
			Box box = new Box(pos.x - halfWidth, pos.y, pos.z - halfWidth, pos.x + halfWidth, pos.y + height, pos.z + halfWidth);
			RenderUtil.drawBoxOutline(context, box, 0.2F, 0.6F, 1.0F, alpha);
			i++;
		}
	}

	@Override
	public void onDisconnect() {
		trail.clear();
	}
}
