package com.pvpsense.core;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Contract for every PvPSense feature. Modules only receive events while enabled
 * (except onDisconnect, which is always delivered for state cleanup).
 */
public interface Module {

	String id();

	String displayName();

	/**
	 * One-line explanation shown as a hover tooltip in the menu, resolved from the language files
	 * as "pvpsense.module.<id>.description" — so adding a module means adding a lang entry, not
	 * another hardcoded string here.
	 */
	default Text description() {
		return Text.translatable("pvpsense.module." + id() + ".description");
	}

	boolean isEnabled();

	void setEnabled(boolean enabled);

	default void onTick(MinecraftClient client) {
	}

	default void onWorldRender(WorldRenderContext context) {
	}

	default void onHudRender(DrawContext context, float tickDelta) {
	}

	/** Always called on disconnect, even when disabled — clear per-session state here. */
	default void onDisconnect() {
	}

	/** Settings shown in the right panel of the menu. Edited as text, applied on Save. */
	default List<Setting> settings() {
		return List.of();
	}

	record Setting(String label, Supplier<String> get, Consumer<String> set) {

		public static Setting ofDouble(String label, DoubleSupplier get, DoubleConsumer set) {
			return new Setting(label, () -> String.valueOf(get.getAsDouble()), text -> {
				try {
					set.accept(Double.parseDouble(text.trim()));
				} catch (NumberFormatException ignored) {
					// invalid input keeps the old value
				}
			});
		}

		public static Setting ofInt(String label, IntSupplier get, IntConsumer set) {
			return new Setting(label, () -> String.valueOf(get.getAsInt()), text -> {
				try {
					set.accept(Integer.parseInt(text.trim()));
				} catch (NumberFormatException ignored) {
				}
			});
		}

		public static Setting ofBoolean(String label, BooleanSupplier get, Consumer<Boolean> set) {
			return new Setting(label + " (true/false)", () -> String.valueOf(get.getAsBoolean()),
					text -> set.accept(Boolean.parseBoolean(text.trim())));
		}

		public static Setting ofString(String label, Supplier<String> get, Consumer<String> set) {
			return new Setting(label, get, text -> {
				if (!text.isBlank()) set.accept(text.trim());
			});
		}
	}
}
