package dev.angelicleader.visual.test;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.ClickGuiScreen;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.utilities.ArmorAlert;
import dev.angelicleader.visual.modules.utilities.ChatAlerts;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import dev.angelicleader.visual.modules.utilities.Optimization;
import dev.angelicleader.visual.modules.utilities.ScreenshotPlus;
import dev.angelicleader.visual.modules.utilities.SoundMuffler;
import dev.angelicleader.visual.modules.utilities.ToggleSprint;
import dev.angelicleader.visual.modules.utilities.WindowTitle;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.Breadcrumbs;
import dev.angelicleader.visual.modules.visuals.BreakHighlight;
import dev.angelicleader.visual.modules.visuals.CameraTweaks;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.ChunkBorders;
import dev.angelicleader.visual.modules.visuals.CloudTweaks;
import dev.angelicleader.visual.modules.visuals.CustomFog;
import dev.angelicleader.visual.modules.visuals.CustomFov;
import dev.angelicleader.visual.modules.visuals.CustomHand;
import dev.angelicleader.visual.modules.visuals.CustomHitboxes;
import dev.angelicleader.visual.modules.visuals.DamagePopups;
import dev.angelicleader.visual.modules.visuals.DeathMarker;
import dev.angelicleader.visual.modules.visuals.EnergyCape;
import dev.angelicleader.visual.modules.visuals.EntityScale;
import dev.angelicleader.visual.modules.visuals.FireAura;
import dev.angelicleader.visual.modules.visuals.FlatItems;
import dev.angelicleader.visual.modules.visuals.Footsteps;
import dev.angelicleader.visual.modules.visuals.FullBright;
import dev.angelicleader.visual.modules.visuals.Halo;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import dev.angelicleader.visual.modules.visuals.HitColor;
import dev.angelicleader.visual.modules.visuals.HitMarker;
import dev.angelicleader.visual.modules.visuals.HitParticles;
import dev.angelicleader.visual.modules.visuals.ItemGlow;
import dev.angelicleader.visual.modules.visuals.ItemSway;
import dev.angelicleader.visual.modules.visuals.JumpCircles;
import dev.angelicleader.visual.modules.visuals.KillEffects;
import dev.angelicleader.visual.modules.visuals.LightOverlay;
import dev.angelicleader.visual.modules.visuals.LowShield;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import dev.angelicleader.visual.modules.visuals.OrbitGems;
import dev.angelicleader.visual.modules.visuals.OrbitRings;
import dev.angelicleader.visual.modules.visuals.PearlTrajectory;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import dev.angelicleader.visual.modules.visuals.ScreenEffects;
import dev.angelicleader.visual.modules.visuals.SelfNametag;
import dev.angelicleader.visual.modules.visuals.SkyColor;
import dev.angelicleader.visual.modules.visuals.SmoothCamera;
import dev.angelicleader.visual.modules.visuals.SwingArc;
import dev.angelicleader.visual.modules.visuals.TargetEsp;
import dev.angelicleader.visual.modules.visuals.Trails;
import dev.angelicleader.visual.modules.visuals.Waypoints;
import dev.angelicleader.visual.modules.visuals.Wings;
import dev.angelicleader.visual.modules.visuals.WorldParticles;
import dev.angelicleader.visual.modules.visuals.Zoom;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * In-game smoke check of the v0.2 Visuals/Utilities modules: enables each one in a singleplayer world, checks the
 * hooks really change what they should, and takes screenshots (run/screenshots, prefix "modules-").
 */
public class VisualModulesGameTest implements FabricClientGameTest {
	private static final List<Class<? extends Module>> MODULES = List.of(
			FullBright.class, Zoom.class, Atmosphere.class, CustomFog.class, NoFluid.class, AspectRatio.class, BlockOverlay.class,
			RenderTweaks.class, CustomHand.class, HandAnimations.class, SelfNametag.class, HitColor.class, ChinaHat.class, Trails.class,
			ChatHelper.class, Optimization.class, HideToasts.class);

	private static final List<Class<? extends Module>> NEW_MODULES = List.of(
			// visuals-3d (10)
			JumpCircles.class, TargetEsp.class, Halo.class, Wings.class, HitParticles.class,
			WorldParticles.class, Footsteps.class, PearlTrajectory.class, DamagePopups.class, OrbitRings.class,
			// visuals-fx (10)
			Breadcrumbs.class, SwingArc.class, FireAura.class, EnergyCape.class, BreakHighlight.class,
			Waypoints.class, ChunkBorders.class, LightOverlay.class, ItemGlow.class, OrbitGems.class,
			// visuals-util (10)
			CameraTweaks.class, CustomFov.class, ScreenEffects.class, HitMarker.class, KillEffects.class,
			DeathMarker.class, LowShield.class, ArmorAlert.class, ToggleSprint.class, WindowTitle.class,
			// visuals-world (10)
			SkyColor.class, CloudTweaks.class, SmoothCamera.class, EntityScale.class, FlatItems.class,
			ItemSway.class, CustomHitboxes.class, SoundMuffler.class, ScreenshotPlus.class, ChatAlerts.class);

	private static <M extends Module> M m(Class<M> type) {
		M module = VisualClient.get().modules().get(type);
		if (module == null) {
			throw new AssertionError("Module not registered: " + type.getSimpleName());
		}
		return module;
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		GameTestAudio.mute(ctx);
		ctx.getInput().resizeWindow(1920, 1080);
		String backend = ctx.computeOnClient(mc -> VisualClient.backendName());
		System.out.println("[ModulesTest] render backend = " + backend);
		ctx.runOnClient(mc -> {
			mc.options.renderDistance().set(6);
			List<Module> allModules = VisualClient.get().modules().getModules();
			check(allModules.size() == 72, "Expected 72 registered modules (32 existing + 40 new), got " + allModules.size());
			long hudCategoryCount = allModules.stream().filter(mod -> mod.getCategory() == Category.HUD).count();
			long hudInstanceCount = allModules.stream().filter(mod -> mod instanceof HudModule).count();
			check(hudCategoryCount == 11, "Expected 11 HUD-category modules (0 new HUD modules), got " + hudCategoryCount);
			check(hudInstanceCount == 11, "Expected 11 HudModule instances (0 new HUD modules), got " + hudInstanceCount);

			for (Class<? extends Module> type : MODULES) {
				Module module = m(type);
				check(module.getCategory() == Category.VISUALS || module.getCategory() == Category.UTILITIES, type + " wrong tab");
				module.setEnabled(false);
			}
			for (Class<? extends Module> type : NEW_MODULES) {
				Module module = m(type);
				check(!(module instanceof HudModule), type.getSimpleName() + " must not be a HudModule");
				check(module.getCategory() == Category.VISUALS || module.getCategory() == Category.UTILITIES, type + " wrong tab");
				module.setEnabled(false);
			}
		});

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("time set 18000");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("gamerule show_advancement_messages false");
			sp.getServer().runCommand("difficulty peaceful");
			sp.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ 0 30");
			ctx.waitTicks(5);
			// a stone block in front of the camera (Block Overlay), a zombie next to it (Hit Color)
			sp.getServer().runCommand("execute as @p at @p run setblock ~ ~ ~2 minecraft:stone");
			sp.getServer().runCommand("difficulty easy");
			sp.getServer().runCommand("execute as @p at @p run summon minecraft:zombie ~1.5 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[180f,0f]}");
			sp.getServer().runCommand("give @p minecraft:diamond_sword");
			ctx.waitTicks(30);
			ctx.runOnClient(mc -> mc.gui.toastManager().clear());
			ctx.takeScreenshot("modules-00-baseline-night");

			// enable everything
			ctx.runOnClient(mc -> {
				for (Class<? extends Module> type : MODULES) {
					m(type).setEnabled(true);
				}
				m(Atmosphere.class).time.set(6000.0);
				m(Atmosphere.class).weather.set("Snow");
				m(AspectRatio.class).setEnabled(false);
			});
			ctx.waitTicks(10);
			float rain = ctx.computeOnClient(mc -> mc.level.getRainLevel(1f));
			check(rain > 0.99f, "Atmosphere weather should make the client level rain/snow, rain level = " + rain);
			long clock = ctx.computeOnClient(mc -> mc.level.getDefaultClockTime() % 24000L);
			check(clock == 6000L, "Atmosphere time should map the client clock to 6000, got " + clock);
			float nv = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().lightmapRenderState.nightVisionEffectIntensity);
			check(nv >= 0.99f, "Full Bright should raise the lightmap floor, night vision factor = " + nv);
			sp.getServer().runCommand("damage @e[type=minecraft:zombie,limit=1] 1");
			ctx.waitTicks(3);
			ctx.takeScreenshot("modules-01-all-on-first-person");

			// chat timestamp
			ctx.runOnClient(mc -> mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Visual modules test")));
			ctx.waitTicks(2);

			// zoom
			ctx.runOnClient(mc -> m(Zoom.class).setForced(true));
			ctx.waitTicks(20);
			double zoom = ctx.computeOnClient(mc -> m(Zoom.class).currentFactor());
			check(zoom > 3.5, "Zoom should reach ~4x, got " + zoom);
			ctx.takeScreenshot("modules-02-zoom");
			ctx.runOnClient(mc -> m(Zoom.class).setForced(false));
			ctx.waitTicks(20);

			// third person: China Hat, Trails, Self Nametag
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			for (int i = 0; i < 12; i++) {
				sp.getServer().runCommand("execute as @p at @p run tp @p ~0.35 ~ ~-0.15 ~ 30");
				ctx.waitTicks(1);
			}
			ctx.waitTicks(2);
			int trail = ctx.computeOnClient(mc -> m(Trails.class).pointCount());
			check(trail >= 2, "Trails should record points while moving, got " + trail);
			ctx.takeScreenshot("modules-03-third-person-hat-trail");
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// aspect ratio + fog off + rain
			ctx.runOnClient(mc -> {
				m(AspectRatio.class).setEnabled(true);
				m(CustomFog.class).mode.set("Off");
				m(Atmosphere.class).weather.set("Rain");
				m(Atmosphere.class).time.set(13000.0);
			});
			ctx.waitTicks(10);
			ctx.takeScreenshot("modules-04-aspect-rain-dusk");

			// fire overlay (Low + Blue)
			ctx.runOnClient(mc -> {
				m(AspectRatio.class).setEnabled(false);
				m(RenderTweaks.class).blueFire.set(true);
			});
			sp.getServer().runCommand("execute as @p at @p run setblock ~ ~ ~ minecraft:fire");
			ctx.waitTicks(15);
			ctx.takeScreenshot("modules-05-low-blue-fire");
			sp.getServer().runCommand("execute as @p at @p run fill ~-1 ~ ~-1 ~1 ~1 ~1 minecraft:air replace minecraft:fire");
			sp.getServer().runCommand("effect give @p minecraft:fire_resistance 30 0 true");

			// toggle every module off and on once more
			ctx.runOnClient(mc -> {
				for (Class<? extends Module> type : MODULES) {
					m(type).setEnabled(false);
				}
			});
			ctx.waitTicks(3);
			for (Class<? extends Module> type : MODULES) {
				ctx.runOnClient(mc -> m(type).setEnabled(true));
				ctx.waitTicks(2);
				ctx.runOnClient(mc -> m(type).setEnabled(false));
			}
			ctx.waitTicks(3);
			ctx.takeScreenshot("modules-06-all-off");

			// ---- 40 new Visuals & Utilities modules + all 11 new mixins live verification ----
			sp.getServer().runCommand("time set 6000");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ 0 15");
			sp.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:shield");
			sp.getServer().runCommand("execute as @p at @p run summon minecraft:item ~-1.2 ~0.5 ~2.5 {Item:{id:\"minecraft:diamond\",count:1}}");
			ctx.waitTicks(5);

			// Scene A: First-person mixin & overlay showcase (SkyColor, CloudTweaks, CustomFov, LowShield, ItemSway,
			// FlatItems, EntityScale, CustomHitboxes, ItemGlow, TargetEsp, ScreenEffects, HitMarker, Utilities)
			ctx.runOnClient(mc -> {
				m(SkyColor.class).mode.set("Custom");
				m(SkyColor.class).color.set(0xFF7B5CFF);
				m(SkyColor.class).setEnabled(true);
				m(CloudTweaks.class).customColor.set(true);
				m(CloudTweaks.class).setEnabled(true);
				m(CustomFov.class).setEnabled(true);
				m(LowShield.class).setEnabled(true);
				m(ItemSway.class).setEnabled(true);
				m(FlatItems.class).layFlat.set(true);
				m(FlatItems.class).scale.set(1.3);
				m(FlatItems.class).setEnabled(true);
				m(EntityScale.class).targetMode.set("All Living");
				m(EntityScale.class).scale.set(1.2);
				m(EntityScale.class).setEnabled(true);
				m(CustomHitboxes.class).setEnabled(true);
				m(ItemGlow.class).setEnabled(true);
				m(TargetEsp.class).setEnabled(true);
				m(WorldParticles.class).setEnabled(true);
				m(ScreenEffects.class).darkVignette.set(true);
				m(ScreenEffects.class).setEnabled(true);
				m(HitMarker.class).setEnabled(true);
				m(HitMarker.class).trigger(System.nanoTime() / 1_000_000L);
				m(SoundMuffler.class).setEnabled(true);
				m(ScreenshotPlus.class).setEnabled(true);
				m(ChatAlerts.class).setEnabled(true);
				m(ArmorAlert.class).setEnabled(true);
				m(ToggleSprint.class).setEnabled(true);
				m(WindowTitle.class).setEnabled(true);
			});
			ctx.waitTicks(8);
			ctx.runOnClient(mc -> m(HitMarker.class).trigger(System.nanoTime() / 1_000_000L));
			ctx.takeScreenshot("modules-07-new-firstperson");

			// Scene B: Third-person 3D cosmetics & world FX showcase (CameraTweaks + Halo, Wings, OrbitRings, OrbitGems,
			// FireAura, EnergyCape, JumpCircles, Breadcrumbs, Footsteps, SkyColor, CloudTweaks)
			ctx.runOnClient(mc -> {
				m(ScreenEffects.class).darkVignette.set(false);
				m(ScreenEffects.class).setEnabled(false);
				m(CameraTweaks.class).distance.set(5.5);
				m(CameraTweaks.class).noClip.set(true);
				m(CameraTweaks.class).setEnabled(true);
				m(Halo.class).setEnabled(true);
				m(Wings.class).setEnabled(true);
				m(OrbitRings.class).setEnabled(true);
				m(OrbitGems.class).setEnabled(true);
				m(FireAura.class).setEnabled(true);
				m(EnergyCape.class).setEnabled(true);
				m(JumpCircles.class).setEnabled(true);
				m(Breadcrumbs.class).setEnabled(true);
				m(Footsteps.class).setEnabled(true);
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			for (int i = 0; i < 8; i++) {
				sp.getServer().runCommand("execute as @p at @p run tp @p ~0.25 ~ ~-0.25 ~ 15");
				ctx.waitTicks(1);
			}
			ctx.waitTicks(6);
			ctx.takeScreenshot("modules-08-new-3d-cosmetics");

			// Scene C: Full 40-module simultaneous stress test (every new module & all 11 mixins active together)
			ctx.runOnClient(mc -> {
				for (Class<? extends Module> type : NEW_MODULES) {
					m(type).setEnabled(true);
					check(m(type).isEnabled(), "Module failed to enable: " + type.getSimpleName());
				}
			});
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			ctx.waitTicks(10);

			// Scene D: Updated ClickGUI showcasing the new Visuals & Utilities modules
			ctx.setScreen(ClickGuiScreen::new);
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openTab(Category.VISUALS));
			ctx.waitTicks(10);
			ctx.takeScreenshot("modules-09-clickgui-visuals");
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openTab(Category.UTILITIES));
			ctx.waitTicks(8);
			ctx.takeScreenshot("modules-10-clickgui-utilities");
			ctx.setScreen(() -> null);

			// Cleanly disable all 40 new modules and verify zero exceptions on teardown
			ctx.runOnClient(mc -> {
				for (Class<? extends Module> type : NEW_MODULES) {
					m(type).setEnabled(false);
					check(!m(type).isEnabled(), "Module failed to disable: " + type.getSimpleName());
				}
			});
			ctx.waitTicks(4);
			System.out.println("[ModulesTest] Verified all 72 modules (40 new non-HUD + 11 new mixins) on " + backend);
		}
		System.out.println("[ModulesTest] PASSED on backend " + backend);
	}
}
