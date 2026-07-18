package com.pvpsense.modules;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffects;

import java.util.List;

/**
 * Under Wither, vanilla swaps the heart texture to the blackened variant, which makes your
 * remaining HP genuinely hard to read mid-fight. This forces the normal red hearts to stay, and
 * optionally prints the exact HP number next to the bar.
 *
 * The heart swap itself is one @Redirect in MixinHeartType — vanilla picks WITHERED in exactly
 * one place (HeartType#fromPlayerState), so lying about hasStatusEffect(WITHER) there is the
 * whole fix; no texture coordinates involved.
 */
public class WitherHeartsModule implements Module {

	private final ConfigManager config;

	public WitherHeartsModule(ConfigManager config) {
		this.config = config;
	}

	@Override
	public String id() {
		return "wither_hearts";
	}

	@Override
	public String displayName() {
		return "WitherHearts";
	}

	@Override
	public String description() {
		return "Під ефектом Wither лишає звичайні червоні серця замість чорних; опційно — точне число HP.";
	}

	@Override
	public boolean isEnabled() {
		return config.witherHearts;
	}

	@Override
	public void setEnabled(boolean enabled) {
		config.witherHearts = enabled;
	}

	@Override
	public List<Setting> settings() {
		return List.of(
				Setting.ofString("Show actual value (true/false)",
						() -> String.valueOf(config.witherHeartsShowValue),
						v -> config.witherHeartsShowValue = Boolean.parseBoolean(v))
		);
	}

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		if (!config.witherHeartsShowValue) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || !client.player.hasStatusEffect(StatusEffects.WITHER)) return;

		// left of the vanilla health bar (which starts at width/2 - 91, bottom row at height - 39)
		int x = context.getScaledWindowWidth() / 2 - 91 - 22;
		int y = context.getScaledWindowHeight() - 39;
		String hp = String.valueOf(Math.round(client.player.getHealth()));
		context.drawTextWithShadow(client.textRenderer, hp, x, y, 0xFFFF5555);
	}
}
