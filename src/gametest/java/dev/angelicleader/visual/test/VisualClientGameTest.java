package dev.angelicleader.visual.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.ClickGuiScreen;
import dev.angelicleader.visual.gui.HudEditorScreen;
import dev.angelicleader.visual.gui.LiquidGlassScreen;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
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
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.Breadcrumbs;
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
	private static double[] guiToScreen(ClientGameTestContext ctx, double guiX, double guiY) {
		return ctx.computeOnClient(mc -> {
			var w = mc.getWindow();
			return new double[]{
					guiX * w.getScreenWidth() / (double) w.getGuiScaledWidth(),
					guiY * w.getScreenHeight() / (double) w.getGuiScaledHeight()
			};
		});
	}

	private static void clickGui(ClientGameTestContext ctx, double guiX, double guiY, int button) {
		double[] pos = guiToScreen(ctx, guiX, guiY);
		ctx.getInput().setCursorPos(pos[0], pos[1]);
		ctx.waitTicks(1);
		ctx.getInput().pressMouse(button);
		ctx.waitTicks(2);
	}

	private static void dragGui(ClientGameTestContext ctx, double fromGuiX, double fromGuiY, double toGuiX, double toGuiY) {
		double[] from = guiToScreen(ctx, fromGuiX, fromGuiY);
		double[] to = guiToScreen(ctx, toGuiX, toGuiY);
		// prime cursor position twice so MouseHandler.ignoreFirstMove is cleared before dragging
		ctx.getInput().setCursorPos(from[0], from[1]);
		ctx.waitTicks(1);
		ctx.getInput().setCursorPos(from[0], from[1]);
		ctx.waitTicks(1);
		ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(1);
		ctx.getInput().setCursorPos((from[0] + to[0]) * 0.5, (from[1] + to[1]) * 0.5);
		ctx.waitTicks(2);
		ctx.getInput().setCursorPos(to[0], to[1]);
		ctx.waitTicks(2);
		ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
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
		System.out.println("[VisualTest] render backend = " + backend);
		// the game in English, like the client interface
		java.util.concurrent.CompletableFuture<Void> reload = ctx.computeOnClient(mc -> {
			mc.options.languageCode = "en_us";
			mc.getLanguageManager().setSelected("en_us");
			return mc.reloadResourcePacks();
		});
		ctx.waitFor(mc -> reload.isDone(), 2400);
		GameTestAudio.mute(ctx);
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
			// 1. Real MC 26.3 SDL3 left-click on FPS toggle enables AND clicking again disables ("и наоборот")
			float[] card = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(VisualClient.get().modules().get(FpsHud.class)));
			check(card != null, "FPS card bounds missing");
			clickGui(ctx, card[4], card[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(FpsHud.class).isEnabled()),
					"Left-clicking the FPS toggle in ClickGUI did not enable the module");
			check(!ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).isSettingsOpen()),
					"Left-clicking a module toggle must NOT open SettingsPanel");
			// Click toggle again -> must disable
			clickGui(ctx, card[4], card[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(!ctx.computeOnClient(mc -> VisualClient.get().modules().get(FpsHud.class).isEnabled()),
					"Left-clicking the FPS toggle a second time did not disable the module");
			// Click on card body (module name area) -> must enable again
			clickGui(ctx, card[0] + card[2] * 0.25f, card[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(FpsHud.class).isEnabled()),
					"Left-clicking the FPS card body did not enable the module");
			ctx.waitTicks(4);
			ctx.takeScreenshot("visual-04-clickgui-hud");

			// 2. Visuals tab: new module toggle ON/OFF, right-click & "..." settings, SettingsPanel drag + controls
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openTab(Category.VISUALS));
			ctx.waitTicks(6);
			float[] bcCard = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(VisualClient.get().modules().get(Breadcrumbs.class)));
			check(bcCard != null, "Breadcrumbs card bounds missing on Visuals tab");
			clickGui(ctx, bcCard[4], bcCard[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()),
					"Left-clicking Breadcrumbs did not enable it");
			clickGui(ctx, bcCard[4], bcCard[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(!ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()),
					"Left-clicking Breadcrumbs again did not disable it");
			// Right-click opens SettingsPanel without toggling module
			clickGui(ctx, bcCard[0] + bcCard[2] * 0.25f, bcCard[5], InputConstants.MOUSE_BUTTON_RIGHT);
			check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).isSettingsOpen()),
					"Right-clicking Breadcrumbs card did not open SettingsPanel");
			check(!ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()),
					"Right-clicking Breadcrumbs must not toggle the module");
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
			ctx.waitTicks(2);
			check(!ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).isSettingsOpen()),
					"Escape did not close SettingsPanel");
			// Left-click "..." dots opens SettingsPanel without toggling
			clickGui(ctx, bcCard[6], bcCard[7], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).isSettingsOpen()),
					"Left-clicking '...' dots did not open SettingsPanel");
			check(!ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()),
					"Left-clicking '...' dots must not toggle the module");
			ctx.waitTicks(6);

			// 3. Dragging the SettingsPanel popup header moves the popup
			float[] spBefore = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsBoundsGui());
			check(spBefore != null, "SettingsPanel bounds missing");
			dragGui(ctx, spBefore[4], spBefore[5], spBefore[4] + 80, spBefore[5] + 40);
			float[] spAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsBoundsGui());
			check(spAfter != null && spAfter[0] > spBefore[0] + 35 && spAfter[1] > spBefore[1] + 15,
					"Dragging SettingsPanel header did not move popup: before=(" + spBefore[0] + "," + spBefore[1]
							+ ") after=(" + (spAfter == null ? "null" : spAfter[0] + "," + spAfter[1]) + ")");

			// 4. Inside SettingsPanel: BoolSetting checkbox toggle + NumberSetting slider drag (without moving panel!)
			boolean nodesBefore = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).showNodes.isEnabled());
			float[] boolRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Diamond Nodes"));
			check(boolRow != null, "Breadcrumbs Diamond Nodes row bounds missing");
			clickGui(ctx, boolRow[0] + boolRow[2] - 8f, boolRow[1] + boolRow[3] / 2f, InputConstants.MOUSE_BUTTON_LEFT);
			boolean nodesMid = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).showNodes.isEnabled());
			check(nodesMid != nodesBefore, "Clicking checkbox in SettingsPanel did not toggle BoolSetting");
			float[] boolRowAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Diamond Nodes"));
			check(boolRowAfter != null, "Breadcrumbs Diamond Nodes row bounds missing after toggle");
			clickGui(ctx, boolRowAfter[0] + boolRowAfter[2] - 8f, boolRowAfter[1] + boolRowAfter[3] / 2f, InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).showNodes.isEnabled()) == nodesBefore,
					"Clicking checkbox a second time did not restore BoolSetting");

			float[] spBeforeSlider = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsBoundsGui());
			float[] sliderRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Max Distance"));
			check(sliderRow != null, "Breadcrumbs Max Distance slider row bounds missing");
			double distBefore = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).maxDistance.get());
			dragGui(ctx, sliderRow[0] + sliderRow[2] * 0.2, sliderRow[1] + sliderRow[3] * 0.6f,
					sliderRow[0] + sliderRow[2] * 0.9, sliderRow[1] + sliderRow[3] * 0.6f);
			double distAfter = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).maxDistance.get());
			float[] spAfterSlider = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsBoundsGui());
			check(distAfter > distBefore + 50.0,
					"Dragging slider in SettingsPanel did not update NumberSetting: before=" + distBefore + " after=" + distAfter);
			check(Math.abs(spAfterSlider[0] - spBeforeSlider[0]) < 1f && Math.abs(spAfterSlider[1] - spBeforeSlider[1]) < 1f,
					"Dragging a slider must not move SettingsPanel");
			ctx.runOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).maxDistance.reset());
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
			ctx.waitTicks(2);

			// 5. ModeSetting left-click cycles forward and right-click cycles backward
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openSettings(VisualClient.get().modules().get(Atmosphere.class)));
			ctx.waitTicks(6);
			String mode0 = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Atmosphere.class).weather.get());
			float[] modeRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Weather"));
			check(modeRow != null, "Atmosphere Weather row bounds missing");
			clickGui(ctx, modeRow[0] + modeRow[2] / 2f, modeRow[1] + modeRow[3] * 0.65f, InputConstants.MOUSE_BUTTON_LEFT);
			String mode1 = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Atmosphere.class).weather.get());
			check(!mode1.equals(mode0), "Left-clicking ModeSetting did not advance mode");
			// Re-query row bounds because toggling Weather reveals conditional settings (Intensity, Force Dry Biomes)
			float[] modeRowAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Weather"));
			check(modeRowAfter != null, "Atmosphere Weather row bounds missing after mode cycle");
			clickGui(ctx, modeRowAfter[0] + modeRowAfter[2] / 2f, modeRowAfter[1] + modeRowAfter[3] * 0.65f, InputConstants.MOUSE_BUTTON_RIGHT);
			String mode2 = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Atmosphere.class).weather.get());
			check(mode2.equals(mode0), "Right-clicking ModeSetting did not cycle backward to " + mode0 + ", got " + mode2);
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
			ctx.waitTicks(2);

			// 6. Dragging the ClickGUI main window header moves winX / winY
			float[] winBefore = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).windowPosLayout());
			float[] hdrPt = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).headerDragPointGui());
			dragGui(ctx, hdrPt[0], hdrPt[1], hdrPt[0] + 65, hdrPt[1] + 35);
			float[] winAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).windowPosLayout());
			check(winAfter[0] > winBefore[0] + 30 && winAfter[1] > winBefore[1] + 15,
					"Dragging ClickGUI window header did not move window: before=(" + winBefore[0] + "," + winBefore[1]
							+ ") after=(" + winAfter[0] + "," + winAfter[1] + ")");

			// 7. Dragging the ClientSettings popup top grip moves it
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openSettings(VisualClient.get().modules().get(ClientSettings.class)));
			ctx.waitTicks(6);
			float[] csBefore = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsBoundsGui());
			check(csBefore != null, "ClientSettings bounds missing");
			dragGui(ctx, csBefore[4], csBefore[5], csBefore[4] - 55, csBefore[5] + 25);
			float[] csAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsBoundsGui());
			check(csAfter != null && csAfter[0] < csBefore[0] - 25 && csAfter[1] > csBefore[1] + 10,
					"Dragging ClientSettings popup did not move it: before=(" + csBefore[0] + "," + csBefore[1]
							+ ") after=(" + (csAfter == null ? "null" : csAfter[0] + "," + csAfter[1]) + ")");
			ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
			ctx.waitTicks(2);

			// 8. Non-default window size & GUI scale (1280x720, guiScale=3): toggling modules still matches hit-test
			ctx.getInput().resizeWindow(1280, 720);
			ctx.runOnClient(mc -> {
				mc.options.guiScale().set(3);
				mc.resizeGui();
				mc.gui.setScreen(new ClickGuiScreen());
			});
			ctx.waitForScreen(ClickGuiScreen.class);
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openTab(Category.HUD));
			ctx.waitTicks(8);
			float[] scaledCard = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(VisualClient.get().modules().get(FpsHud.class)));
			check(scaledCard != null, "Scaled FPS card bounds missing");
			clickGui(ctx, scaledCard[4], scaledCard[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(!ctx.computeOnClient(mc -> VisualClient.get().modules().get(FpsHud.class).isEnabled()),
					"Toggling FPS OFF failed at 1280x720 guiScale=3");
			clickGui(ctx, scaledCard[4], scaledCard[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(FpsHud.class).isEnabled()),
					"Toggling FPS ON failed at 1280x720 guiScale=3");
			// Restore 1920x1080 & Auto GUI scale for remaining screenshots
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.runOnClient(mc -> {
				mc.options.guiScale().set(0);
				mc.resizeGui();
				mc.gui.setScreen(new ClickGuiScreen());
			});
			ctx.waitForScreen(ClickGuiScreen.class);
			ctx.runOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).openTab(Category.HUD));
			ctx.waitTicks(8);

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
			// 9. HudEditorScreen: left-drag moves HUD widget, right-click opens SettingsPanel, dragging popup moves it
			float[] hudBefore = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementCenterGui(VisualClient.get().modules().get(FpsHud.class)));
			dragGui(ctx, hudBefore[0], hudBefore[1], hudBefore[0] + 75, hudBefore[1] + 40);
			float[] hudAfter = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementCenterGui(VisualClient.get().modules().get(FpsHud.class)));
			check(ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupBoundsGui() == null),
					"Left-dragging HUD widget must NOT open settings popup");
			check(Math.abs(hudAfter[0] - hudBefore[0]) > 25 || Math.abs(hudAfter[1] - hudBefore[1]) > 15,
					"Left-dragging FPS HUD widget in HudEditorScreen did not move it: before=(" + hudBefore[0] + "," + hudBefore[1]
							+ ") after=(" + hudAfter[0] + "," + hudAfter[1] + ")");
			float[] targetCenter = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementCenterGui(VisualClient.get().modules().get(TargetHud.class)));
			clickGui(ctx, targetCenter[0], targetCenter[1], InputConstants.MOUSE_BUTTON_RIGHT);
			ctx.waitTicks(6);
			float[] hudPopupBefore = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupBoundsGui());
			check(hudPopupBefore != null, "Right-clicking TargetHud in HudEditorScreen did not open SettingsPanel");
			dragGui(ctx, hudPopupBefore[4], hudPopupBefore[5], hudPopupBefore[4] + 55, hudPopupBefore[5] + 30);
			float[] hudPopupAfter = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupBoundsGui());
			check(hudPopupAfter != null && hudPopupAfter[0] > hudPopupBefore[0] + 20 && hudPopupAfter[1] > hudPopupBefore[1] + 10,
					"Dragging TargetHud settings popup in HudEditorScreen did not move it");
			ctx.takeScreenshot("visual-07b-hud-editor-target-settings");
			ctx.setScreen(() -> null);

			ctx.runOnClient(mc -> VisualClient.get().modules().get(ArrayListHud.class).setEnabled(true));
			ctx.waitTicks(6);
			ctx.takeScreenshot("visual-08-notification-arraylist");

			// ClickGUI again after the HUD editor (English interface)
			ctx.setScreen(ClickGuiScreen::new);
			ctx.waitTicks(10);
			ctx.takeScreenshot("visual-09-clickgui-english");
			ctx.setScreen(() -> null);
			ctx.waitTicks(2);

			// 10. Ultra213 Liquid Glass ClickGUI end-to-end flow:
			// Trigger "Ultra213" via Fabric ALLOW_CHAT -> cancels send, enables liquidGlassGui, opens LiquidGlassScreen
			ctx.runOnClient(mc -> VisualClient.get().notifications().clear());
			boolean ultraAllowed = ctx.computeOnClient(mc ->
					ClientSendMessageEvents.ALLOW_CHAT.invoker().allowSendChatMessage("Ultra213"));
			check(!ultraAllowed, "Ultra213 chat message must be cancelled by UltraChatTrigger");
			ctx.waitForScreen(LiquidGlassScreen.class);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(ClientSettings.class).liquidGlassGui.isEnabled()),
					"Ultra213 trigger did not enable ClientSettings.liquidGlassGui");
			ctx.waitTicks(12);
			ctx.takeScreenshot("liquid-01-main");

			// Left-click a module card (Breadcrumbs) -> toggles ON, click again -> toggles OFF
			float[] lgCard = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen())
					.cardBoundsGui(VisualClient.get().modules().get(Breadcrumbs.class)));
			check(lgCard != null, "Breadcrumbs card bounds missing in LiquidGlassScreen");
			boolean lgBcInitial = ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled());
			clickGui(ctx, lgCard[4], lgCard[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()) == !lgBcInitial,
					"Left-clicking Breadcrumbs in LiquidGlassScreen did not toggle it ON");
			check(!ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).isSettingsOpen()),
					"Left-clicking Breadcrumbs switch must not open LiquidGlassSheet");
			clickGui(ctx, lgCard[4], lgCard[5], InputConstants.MOUSE_BUTTON_LEFT);
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()) == lgBcInitial,
					"Left-clicking Breadcrumbs a second time in LiquidGlassScreen did not toggle it OFF");

			// Left-drag header -> moves LiquidGlassScreen smoothly
			float[] lgWinBefore = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).windowPosLayout());
			float[] lgHdr = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).headerDragPointGui());
			dragGui(ctx, lgHdr[0], lgHdr[1], lgHdr[0] - 18, lgHdr[1] + 8);
			float[] lgWinAfter = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).windowPosLayout());
			check(lgWinAfter[0] < lgWinBefore[0] - 25 && lgWinAfter[1] > lgWinBefore[1] + 10,
					"Dragging LiquidGlassScreen header did not move window: before=(" + lgWinBefore[0] + "," + lgWinBefore[1]
							+ ") after=(" + lgWinAfter[0] + "," + lgWinAfter[1] + ")");

			// Right-click Breadcrumbs card -> opens floating Liquid Glass settings sheet without toggling
			float[] lgCardMoved = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen())
					.cardBoundsGui(VisualClient.get().modules().get(Breadcrumbs.class)));
			check(lgCardMoved != null, "Moved Breadcrumbs card bounds missing in LiquidGlassScreen");
			clickGui(ctx, lgCardMoved[0] + lgCardMoved[2] * 0.25f, lgCardMoved[5], InputConstants.MOUSE_BUTTON_RIGHT);
			ctx.runOnClient(mc -> VisualClient.get().notifications().clear());
			ctx.waitTicks(10);
			check(ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).isSettingsOpen()),
					"Right-clicking Breadcrumbs in LiquidGlassScreen did not open settings sheet");
			check(ctx.computeOnClient(mc -> VisualClient.get().modules().get(Breadcrumbs.class).isEnabled()) == lgBcInitial,
					"Right-clicking Breadcrumbs in LiquidGlassScreen must not toggle it");
			ctx.takeScreenshot("liquid-02-settings");

			// Left-drag settings sheet header -> moves floating sheet independently
			float[] sheetBefore = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).settingsBoundsGui());
			check(sheetBefore != null, "LiquidGlassSheet bounds missing");
			dragGui(ctx, sheetBefore[4], sheetBefore[5], sheetBefore[4] + 30, sheetBefore[5] + 20);
			float[] sheetAfter = ctx.computeOnClient(mc -> ((LiquidGlassScreen) mc.gui.screen()).settingsBoundsGui());
			check(sheetAfter != null && sheetAfter[0] > sheetBefore[0] + 15 && sheetAfter[1] > sheetBefore[1] + 10,
					"Dragging LiquidGlassSheet header did not move sheet: before=(" + sheetBefore[0] + "," + sheetBefore[1]
							+ ") after=(" + (sheetAfter == null ? "null" : sheetAfter[0] + "," + sheetAfter[1]) + ")");

			// Close screen and trigger "Ultra213" again -> toggles cleanly back to Classic GUI mode
			ctx.setScreen(() -> null);
			ctx.waitTicks(2);
			boolean ultraAllowedBack = ctx.computeOnClient(mc ->
					ClientSendMessageEvents.ALLOW_CHAT.invoker().allowSendChatMessage("Ultra213"));
			check(!ultraAllowedBack, "Second Ultra213 chat trigger must also cancel outgoing chat");
			ctx.waitForScreen(ClickGuiScreen.class);
			check(!ctx.computeOnClient(mc -> VisualClient.get().modules().get(ClientSettings.class).liquidGlassGui.isEnabled()),
					"Second Ultra213 trigger did not toggle back to Classic GUI mode");
			ctx.setScreen(() -> null);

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
