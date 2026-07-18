package com.pvpsense;

import com.pvpsense.core.ConfigManager;
import com.pvpsense.core.ModuleManager;
import com.pvpsense.gui.PvpSenseScreen;
import com.pvpsense.modules.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Entrypoint: builds config + modules, registers Fabric events, opens the menu on R.
 * HUD rendering goes through MixinInGameHud; world rendering through WorldRenderEvents.
 */
public class PvpSenseMod implements ClientModInitializer {

	public static PvpSenseMod INSTANCE;

	public ConfigManager config;
	public ModuleManager moduleManager;

	// direct references for mixins and cross-module hooks
	public StreamModeModule streamMode;
	public KillFeedAnalystModule killFeed;
	public TiltDetectorModule tiltDetector;
	public TargetBrandModule targetBrand;
	public CombatFocusModule combatFocus;
	public NauseaCancelModule nauseaCancel;
	public EnderChestRadarModule enderChestRadar;
	public LowHpFocusModule lowHpFocus;
	public RageShieldModule rageShield;
	public LowFireModule lowFire;
	public WitherHeartsModule witherHearts;

	private KeyBinding openMenuKey;

	@Override
	public void onInitializeClient() {
		INSTANCE = this;
		config = ConfigManager.load();

		streamMode = new StreamModeModule(config);
		killFeed = new KillFeedAnalystModule(config);
		tiltDetector = new TiltDetectorModule(config);
		targetBrand = new TargetBrandModule(config);
		combatFocus = new CombatFocusModule(config);
		nauseaCancel = new NauseaCancelModule(config);
		enderChestRadar = new EnderChestRadarModule(config);
		lowHpFocus = new LowHpFocusModule(config);
		rageShield = new RageShieldModule(config);
		lowFire = new LowFireModule(config);
		witherHearts = new WitherHeartsModule(config);

		moduleManager = new ModuleManager(List.of(
				new ThreatRadarModule(config),
				streamMode,
				killFeed,
				new StrafeMirrorModule(config),
				new EngageSenseModule(config),
				tiltDetector,
				new PeekAssistModule(config),
				new FocusZoneModule(config),
				new LowHpPulseModule(config),
				targetBrand,
				combatFocus,
				new JitterCorrectionModule(config),
				new EnemyFoodLevelModule(config),
				new ProjectileTrackerModule(config),
				new PotionAimPredictorModule(config),
				new TridentReturnModule(config),
				new VoidProximityAlertModule(config),
				new AntiBlindModule(config),
				nauseaCancel,
				enderChestRadar,
				lowHpFocus,
				rageShield,
				new ThrowPreviewModule(config),
				lowFire,
				new NightVisionModule(config),
				witherHearts
		));

		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.pvpsense.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.pvpsense"));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new PvpSenseScreen(this));
				}
			}
			moduleManager.tick(client);
		});

		WorldRenderEvents.AFTER_ENTITIES.register(moduleManager::worldRender);

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) onGameMessage(message.getString());
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> moduleManager.disconnect());

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (world.isClient) {
				targetBrand.onAttack(entity);
				combatFocus.onAttack(entity);
			}
			return ActionResult.PASS;
		});
	}

	private void onGameMessage(String text) {
		if (killFeed.isEnabled()) {
			killFeed.onGameMessage(text);
		}
		if (tiltDetector.isEnabled()) {
			String ownName = MinecraftClient.getInstance().getSession().getUsername();
			KillFeedAnalystModule.parseDeath(text).ifPresent(death ->
					tiltDetector.onDeath(death.victim(), death.killer(), ownName));
		}
	}
}
