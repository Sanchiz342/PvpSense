package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import com.pvpsense.util.RenderUtil;
import com.pvpsense.util.TrajectorySim;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.LingeringPotionItem;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.math.Vec3d;

/**
 * Shows where your own throw/launch will land while the matching item is in your main hand —
 * splash/lingering potions, ender pearls, tridents. Disappears the instant the item leaves your
 * hand; no state to carry across ticks.
 *
 * ponytail: speed/gravity/drag per item are fixed constants (not vanilla-read), tuned to look
 * right for a straight throw. Real charge-based throw power (e.g. holding a bow-like charge)
 * isn't modeled since none of these three items charge.
 */
public class ThrowPreviewModule implements Module {

	private static final int MAX_TICKS = 80;

	private final ConfigManager config;

	public ThrowPreviewModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "throw_preview";
	}

	@Override
	public String displayName() {
		return "ThrowPreview";
	}

	@Override
	public String description() {
		return "Показує траєкторію кидка/пуску предмета в руці (зілля, перла, тризуб) крізь блоки.";
	}

	@Override
	public boolean isEnabled() {
		return config.throwPreview;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.throwPreview = enabled;
	}

	@Override
	public java.util.List<Setting> settings() {
		return java.util.List.of(
				Setting.ofString("Show potions (true/false)",
						() -> String.valueOf(config.throwPreviewShowPotions),
						v -> config.throwPreviewShowPotions = Boolean.parseBoolean(v)),
				Setting.ofString("Show pearls (true/false)",
						() -> String.valueOf(config.throwPreviewShowPearls),
						v -> config.throwPreviewShowPearls = Boolean.parseBoolean(v)),
				Setting.ofString("Show tridents (true/false)",
						() -> String.valueOf(config.throwPreviewShowTridents),
						v -> config.throwPreviewShowTridents = Boolean.parseBoolean(v)),
				Setting.ofString("Show bow (true/false)",
						() -> String.valueOf(config.throwPreviewShowBow),
						v -> config.throwPreviewShowBow = Boolean.parseBoolean(v)),
				Setting.ofString("Show crossbow (true/false)",
						() -> String.valueOf(config.throwPreviewShowCrossbow),
						v -> config.throwPreviewShowCrossbow = Boolean.parseBoolean(v))
		);
	}

	@Override
	public void onWorldRender(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) return;

		ItemStack stack = client.player.getMainHandStack();
		Item item = stack.getItem();

		double speed, gravity;
		float r, g, b;
		if ((item instanceof SplashPotionItem || item instanceof LingeringPotionItem) && config.throwPreviewShowPotions) {
			speed = 0.5;
			gravity = 0.05;
			r = 0.7F; g = 0.2F; b = 1.0F; // purple
		} else if (item instanceof EnderPearlItem && config.throwPreviewShowPearls) {
			speed = 1.5;
			gravity = 0.03;
			r = 1.0F; g = 0.9F; b = 0.1F; // yellow
		} else if (item instanceof TridentItem && config.throwPreviewShowTridents) {
			speed = 2.5;
			gravity = 0.05;
			r = 0.2F; g = 0.8F; b = 1.0F; // cyan
		} else if (item instanceof BowItem && config.throwPreviewShowBow) {
			if (!client.player.isUsingItem()) return;
			// vanilla's own charge curve (quadratic, not linear) — same call BowItem#onStoppedUsing uses
			float charge = BowItem.getPullProgress(stack.getMaxUseTime() - client.player.getItemUseTimeLeft());
			if (charge <= 0.1F) return; // barely drawn: no useful prediction
			speed = 3.0 * charge;
			gravity = 0.05;
			r = 1.0F; g = 1.0F; b = 1.0F; // white
		} else if (item instanceof CrossbowItem && CrossbowItem.isCharged(stack) && config.throwPreviewShowCrossbow) {
			speed = 3.15; // vanilla arrow speed; CrossbowItem#getSpeed is private
			gravity = 0.05;
			r = 1.0F; g = 1.0F; b = 1.0F; // white
		} else {
			return; // nothing throwable in hand — preview simply doesn't draw
		}

		Vec3d eyePos = client.player.getEyePos();
		Vec3d look = client.player.getRotationVec(1.0F);
		Vec3d start = eyePos.add(look.multiply(0.5));
		Vec3d velocity = look.multiply(speed);

		TrajectorySim.Result result = TrajectorySim.simulate(client.world, start, velocity, gravity, 0.99, MAX_TICKS);
		RenderUtil.drawPolylineXray(context, result.points(), r, g, b, 0.9F);
	}
}
