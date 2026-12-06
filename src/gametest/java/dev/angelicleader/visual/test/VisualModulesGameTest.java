package dev.angelicleader.visual.test;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import dev.angelicleader.visual.modules.utilities.Optimization;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.CustomFog;
import dev.angelicleader.visual.modules.visuals.CustomHand;
import dev.angelicleader.visual.modules.visuals.FullBright;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import dev.angelicleader.visual.modules.visuals.HitColor;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import dev.angelicleader.visual.modules.visuals.SelfNametag;
import dev.angelicleader.visual.modules.visuals.Trails;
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
		ctx.getInput().resizeWindow(1920, 1080);
		String backend = ctx.computeOnClient(mc -> VisualClient.backendName());
		System.out.println("[ModulesTest] render backend = " + backend);
		ctx.runOnClient(mc -> {
			mc.options.renderDistance().set(6);
			for (Class<? extends Module> type : MODULES) {
				Module module = m(type);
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
		}
		System.out.println("[ModulesTest] PASSED on backend " + backend);
	}
}
