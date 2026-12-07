package dev.angelicleader.visual;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.angelicleader.visual.config.BootstrapPrefs;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.gui.ClickGuiScreen;
import dev.angelicleader.visual.gui.LiquidGlassScreen;
import dev.angelicleader.visual.gui.UltraChatTrigger;
import dev.angelicleader.visual.hud.HudRenderer;
import dev.angelicleader.visual.hud.TargetTracker;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualsUtilBatch;
import dev.angelicleader.visual.modules.VisualsWorldBatch;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.hud.ArmorHud;
import dev.angelicleader.visual.modules.hud.ArrayListHud;
import dev.angelicleader.visual.modules.hud.Coordinates;
import dev.angelicleader.visual.modules.hud.FpsHud;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.modules.hud.NotificationsHud;
import dev.angelicleader.visual.modules.hud.PotionHud;
import dev.angelicleader.visual.modules.hud.TargetHud;
import dev.angelicleader.visual.modules.hud.Watermark;
import dev.angelicleader.visual.modules.visuals.Crosshair;
import dev.angelicleader.visual.modules.visuals.Visuals3dBatch;
import dev.angelicleader.visual.modules.visuals.VisualsFxBatch;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.notification.NotificationManager;
import dev.angelicleader.visual.render.VcPipelines;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Entry point of the visual client: modules, config, ClickGUI key (Right Shift) and the HUD layer. */
public final class VisualClient implements ClientModInitializer {
	public static final String MOD_ID = "visualclient";
	public static final String NAME = "Visual";
	public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

	private static VisualClient instance;
	private static BootstrapPrefs bootstrapPrefs;

	private final ModuleManager modules = new ModuleManager();
	private final NotificationManager notifications = new NotificationManager();
	private final TargetTracker targets = new TargetTracker();
	private final Map<Integer, Boolean> keyStates = new HashMap<>();
	private ConfigManager config;
	private KeyMapping clickGuiKey;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static VisualClient get() {
		return instance;
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
	}

	/** Available before the client initialiser (read from the Options mixin). */
	public static synchronized BootstrapPrefs bootstrapPrefs() {
		if (bootstrapPrefs == null) {
			bootstrapPrefs = new BootstrapPrefs(configDir().resolve("bootstrap.json"));
		}
		return bootstrapPrefs;
	}

	@Override
	public void onInitializeClient() {
		instance = this;
		VcPipelines.init();

		ClientSettings settings = modules.register(new ClientSettings());
		modules.register(new NameProtect());
		modules.register(new Crosshair());
		modules.register(new Watermark());
		modules.register(new TargetHud());
		modules.register(new PotionHud());
		modules.register(new Hotkeys());
		modules.register(new ArrayListHud());
		modules.register(new NotificationsHud());
		modules.register(new Coordinates());
		modules.register(new FpsHud());
		modules.register(new ArmorHud());
		modules.register(new dev.angelicleader.visual.modules.hud.KeystrokesHud());
		modules.register(new dev.angelicleader.visual.modules.hud.CooldownsHud());
		dev.angelicleader.visual.modules.VisualModules.registerAll(modules);

		settings.preferVulkan.onChange(v -> bootstrapPrefs().setPreferVulkan(v));
		config = new ConfigManager(modules, configDir().resolve("config.json"));
		boolean loaded = config.load();
		LOGGER.info("[Visual] {} modules registered, config {}", modules.getModules().size(), loaded ? "loaded" : "defaults");

		modules.addToggleListener((m, enabled) -> {
			if (settings.toggleNotifications.isEnabled() && m.isVisibleInArrayList()) {
				notifications.push(dev.angelicleader.visual.gui.Lang.name(m), dev.angelicleader.visual.gui.Lang.t(enabled ? "Module enabled" : "Module disabled"),
						enabled ? Notification.Type.SUCCESS : Notification.Type.ERROR, 2800);
			}
		});

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		clickGuiKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.visualclient.clickgui", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category));

		HudElementRegistry.addLast(id("hud"), HudRenderer::render);
		HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, vanilla -> (g, delta) -> {
			PotionHud potions = modules.get(PotionHud.class);
			if (potions == null || !potions.hidesVanilla()) {
				vanilla.extractRenderState(g, delta);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
			Crosshair crosshair = modules.get(Crosshair.class);
			Minecraft mc = Minecraft.getInstance();
			if (crosshair != null && crosshair.isEnabled() && mc.options.getCameraType().isFirstPerson()) {
				crosshair.draw(g);
			} else {
				vanilla.extractRenderState(g, delta);
			}
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, id("visuals_overlay"), VisualsUtilBatch::renderOverlay);

		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
		UltraChatTrigger.register(this::toggleLiquidGlassGui);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) {
				targets.onAttack(entity);
			}
			return InteractionResult.PASS;
		});
		Visuals3dBatch.initEvents(modules);
		VisualsFxBatch.initEvents(modules);
		VisualsUtilBatch.initEvents(modules);
		VisualsWorldBatch.initEvents(modules);
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> LOGGER.info("[Visual] Render backend: {}", backendName()));
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> saveConfig());
	}

	public Screen createClickGui() {
		ClientSettings cs = modules.get(ClientSettings.class);
		return cs != null && cs.liquidGlassGui.isEnabled()
				? new LiquidGlassScreen()
				: new ClickGuiScreen();
	}

	public boolean toggleLiquidGlassGui() {
		ClientSettings cs = modules.get(ClientSettings.class);
		if (cs == null) {
			return false;
		}
		cs.liquidGlassGui.toggle();
		boolean enabled = cs.liquidGlassGui.isEnabled();
		saveConfig();
		notifications.push(
				dev.angelicleader.visual.gui.Lang.t("Visual GUI"),
				dev.angelicleader.visual.gui.Lang.t(enabled ? "Liquid Glass enabled" : "Classic GUI enabled"),
				enabled ? Notification.Type.SUCCESS : Notification.Type.INFO, 2800);
		UltraChatTrigger.requestOpen();
		return enabled;
	}

	private void onTick(Minecraft mc) {
		while (clickGuiKey.consumeClick()) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(createClickGui());
			}
		}
		if (mc.gui.screen() == null && UltraChatTrigger.consumePendingOpen()) {
			mc.gui.setScreen(createClickGui());
		}
		if (mc.gui.screen() == null && mc.player != null) {
			for (Module m : modules.getModules()) {
				int key = m.getBind().key();
				if (key <= 0) {
					continue;
				}
				boolean down = InputConstants.isKeyDown(key);
				boolean was = keyStates.getOrDefault(key, false);
				if (down && !was) {
					m.toggle();
				}
			}
		}
		keyStates.clear();
		for (Module m : modules.getModules()) {
			int key = m.getBind().key();
			if (key > 0) {
				keyStates.put(key, InputConstants.isKeyDown(key));
			}
		}
		TargetHud targetHud = modules.get(TargetHud.class);
		targets.tick(mc, targetHud == null ? 1500 : targetHud.lingerMs());
		notifications.tick();
		modules.tick();
	}

	public static String backendName() {
		try {
			return RenderSystem.getDevice().getDeviceInfo().backendName();
		} catch (Throwable t) {
			return "unknown";
		}
	}

	public void saveConfig() {
		try {
			config.save();
		} catch (IOException e) {
			LOGGER.warn("[Visual] Could not save config", e);
		}
	}

	public ModuleManager modules() {
		return modules;
	}

	public NotificationManager notifications() {
		return notifications;
	}

	public TargetTracker targets() {
		return targets;
	}

	public ConfigManager config() {
		return config;
	}

	public KeyMapping clickGuiKey() {
		return clickGuiKey;
	}
}
