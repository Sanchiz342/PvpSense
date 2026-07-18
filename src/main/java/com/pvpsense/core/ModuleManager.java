package com.pvpsense.core;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * Holds the module list and fans out events to enabled modules.
 * Registration of Fabric events lives in PvpSenseMod; this class is just dispatch.
 */
public class ModuleManager {

	private final List<Module> modules;

	public ModuleManager(List<Module> modules) {
		this.modules = modules;
	}

	public List<Module> all() {
		return modules;
	}

	public void tick(MinecraftClient client) {
		for (Module module : modules) {
			if (module.isEnabled()) module.onTick(client);
		}
	}

	public void worldRender(WorldRenderContext context) {
		for (Module module : modules) {
			if (module.isEnabled()) module.onWorldRender(context);
		}
	}

	public void hudRender(DrawContext context, float tickDelta) {
		for (Module module : modules) {
			if (module.isEnabled()) module.onHudRender(context, tickDelta);
		}
	}

	public void disconnect() {
		for (Module module : modules) {
			module.onDisconnect();
		}
	}
}
