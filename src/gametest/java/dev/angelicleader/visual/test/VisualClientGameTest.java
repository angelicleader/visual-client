package dev.angelicleader.visual.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.ClickGuiScreen;
import dev.angelicleader.visual.gui.HudEditorScreen;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.hud.ArrayListHud;
import dev.angelicleader.visual.modules.hud.FpsHud;
import dev.angelicleader.visual.modules.hud.KeystrokesHud;
import dev.angelicleader.visual.render.HudBlur;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.angelicleader.visual.modules.hud.TargetHud;
import dev.angelicleader.visual.modules.visuals.Crosshair;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * In-game check of the visual client: creates a singleplayer world, shows the HUD, a Target HUD on a zombie,
 * the Potion HUD, opens the ClickGUI with Right Shift, the settings panel, the HUD editor and a notification,
 * taking a screenshot at each step (run/screenshots). Fails on any exception in the client.
 */
public class VisualClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1920, 1080);
		String backend = ctx.computeOnClient(mc -> VisualClient.backendName());
		System.out.println("[VisualTest] render backend = " + backend);
		// the game in Russian too, so effect / mob names match the client's default language
		java.util.concurrent.CompletableFuture<Void> reload = ctx.computeOnClient(mc -> {
			mc.options.languageCode = "ru_ru";
			mc.getLanguageManager().setSelected("ru_ru");
			return mc.reloadResourcePacks();
		});
		ctx.waitFor(mc -> reload.isDone(), 2400);
		ctx.runOnClient(mc -> {
			mc.options.renderDistance().set(6);
			VisualClient.get().modules().get(Crosshair.class).setEnabled(true);
		});

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("time set 6000");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("difficulty easy");
			sp.getServer().runCommand("gamerule show_advancement_messages false");
			// face south, horizontal, and put a zombie 3 blocks in front of the camera
			sp.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ 0 0");
			ctx.waitTicks(5);
			sp.getServer().runCommand("execute as @p at @p run summon minecraft:zombie ~ ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[180f,0f]}");
			sp.getServer().runCommand("item replace entity @e[type=minecraft:zombie,limit=1] armor.head with minecraft:iron_helmet");
			sp.getServer().runCommand("item replace entity @e[type=minecraft:zombie,limit=1] armor.chest with minecraft:diamond_chestplate");
			sp.getServer().runCommand("item replace entity @e[type=minecraft:zombie,limit=1] weapon.mainhand with minecraft:iron_sword");
			sp.getServer().runCommand("effect give @p minecraft:speed 95 1 true");
			sp.getServer().runCommand("effect give @p minecraft:strength 30 0 true");
			sp.getServer().runCommand("effect give @p minecraft:night_vision infinite 0 true");
			sp.getServer().runCommand("item replace entity @p armor.chest with minecraft:netherite_chestplate");
			sp.getServer().runCommand("item replace entity @p armor.head with minecraft:diamond_helmet");
			sp.getServer().runCommand("item replace entity @p armor.legs with minecraft:diamond_leggings");
			sp.getServer().runCommand("item replace entity @p armor.feet with minecraft:diamond_boots");
			ctx.runOnClient(mc -> {
				VisualClient.get().modules().get(KeystrokesHud.class).setEnabled(true);
				// a local item cooldown for the Cooldowns HUD (client side only, nothing is used)
				mc.player.getCooldowns().addCooldown(new ItemStack(Items.ENDER_PEARL), 400);
				VisualClient.get().notifications().clear();
			});
			ctx.waitTicks(30);
			ctx.runOnClient(mc -> mc.gui.toastManager().clear());
			ctx.waitTicks(2);
			ctx.takeScreenshot("visual-01-world-hud");

			sp.getServer().runCommand("damage @e[type=minecraft:zombie,limit=1] 7");
			ctx.waitTicks(25);
			LivingEntity target = ctx.computeOnClient(mc -> VisualClient.get().targets().getTarget());
			if (!(target instanceof Zombie)) {
				throw new AssertionError("Target HUD should track the zombie under the crosshair, got " + target);
			}
			ctx.takeScreenshot("visual-02-target-potions");
			int blurFrames = ctx.computeOnClient(mc -> HudBlur.processedFrames());
			System.out.println("[VisualTest] HUD blur frames = " + blurFrames);
			if (blurFrames <= 0) {
				throw new AssertionError("HUD backdrop blur never ran");
			}

			// Right Shift opens the ClickGUI
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RSHIFT));
			ctx.waitForScreen(ClickGuiScreen.class);
			ctx.waitTicks(10);
			ctx.takeScreenshot("visual-03-clickgui-visuals");
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openTab(Category.HUD));
			ctx.waitTicks(6);
			// a real mouse click on the FPS card's toggle must enable the module
			float[] card = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(VisualClient.get().modules().get(FpsHud.class)));
			int gs = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
			ctx.getInput().setCursorPos(card[4] * gs, card[5] * gs);
			ctx.getInput().pressMouse(0);
			ctx.waitTicks(4);
			boolean fpsOn = ctx.computeOnClient(mc -> VisualClient.get().modules().get(FpsHud.class).isEnabled());
			if (!fpsOn) {
				throw new AssertionError("Clicking the FPS toggle in the ClickGUI did not enable the module");
			}
			ctx.waitTicks(4);
			ctx.takeScreenshot("visual-04-clickgui-hud");
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openSettings(VisualClient.get().modules().get(TargetHud.class)));
			ctx.waitTicks(8);
			ctx.takeScreenshot("visual-05-target-settings");
			ctx.runOnClient(mc -> {
				ClickGuiScreen gui = (ClickGuiScreen) mc.gui.screen();
				gui.openTab(Category.UTILITIES);
			});
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
			ctx.waitTicks(8);
			ctx.takeScreenshot("visual-05b-clickgui-utilities");
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openSettings(VisualClient.get().modules().get(ClientSettings.class)));
			ctx.waitTicks(8);
			ctx.takeScreenshot("visual-06-client-settings");

			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openSettings(VisualClient.get().modules().get(ClientSettings.class)));
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RSHIFT));
			ctx.waitForScreen(null);
			ctx.waitTicks(4);
			ctx.takeScreenshot("visual-06b-closed-fps-hud");

			ctx.setScreen(() -> new HudEditorScreen(null));
			ctx.waitTicks(6);
			ctx.takeScreenshot("visual-07-hud-editor");
			ctx.runOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).openSettings(VisualClient.get().modules().get(TargetHud.class)));
			ctx.waitTicks(8);
			ctx.takeScreenshot("visual-07b-hud-editor-target-settings");
			ctx.setScreen(() -> null);

			ctx.runOnClient(mc -> VisualClient.get().modules().get(ArrayListHud.class).setEnabled(true));
			ctx.waitTicks(6);
			ctx.takeScreenshot("visual-08-notification-arraylist");

			// the whole interface follows the language setting: English run of the ClickGUI
			ctx.runOnClient(mc -> VisualClient.get().modules().get(ClientSettings.class).language.set("English"));
			ctx.setScreen(ClickGuiScreen::new);
			ctx.waitTicks(10);
			ctx.takeScreenshot("visual-09-clickgui-english");
			ctx.setScreen(() -> null);
			ctx.runOnClient(mc -> VisualClient.get().modules().get(ClientSettings.class).language.set("Русский"));

			int hudCount = ctx.computeOnClient(mc -> {
				int n = 0;
				for (Module m : VisualClient.get().modules().getModules()) {
					if (m instanceof HudModule && m.isEnabled()) {
						n++;
					}
				}
				return n;
			});
			System.out.println("[VisualTest] enabled HUD modules = " + hudCount);
			ctx.runOnClient(mc -> VisualClient.get().saveConfig());
		}
		System.out.println("[VisualTest] PASSED on backend " + backend);
	}
}
