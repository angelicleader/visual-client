package dev.angelicleader.visual.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.ClickGuiScreen;
import dev.angelicleader.visual.gui.HudEditorScreen;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.CooldownTracker;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.mixin.visuals.OverlayTextureAccessor;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.hud.ArmorHud;
import dev.angelicleader.visual.modules.hud.ArrayListHud;
import dev.angelicleader.visual.modules.hud.CooldownsHud;
import dev.angelicleader.visual.modules.hud.Coordinates;
import dev.angelicleader.visual.modules.hud.FpsHud;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.modules.hud.KeystrokesHud;
import dev.angelicleader.visual.modules.hud.NotificationsHud;
import dev.angelicleader.visual.modules.hud.PotionHud;
import dev.angelicleader.visual.modules.hud.TargetHud;
import dev.angelicleader.visual.modules.hud.Watermark;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import dev.angelicleader.visual.modules.utilities.FreeLook;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import dev.angelicleader.visual.modules.utilities.Optimization;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.Crosshair;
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
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.Setting;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Comprehensive in-game verification covering:
 * <ol>
 *   <li>Module toggling, ClickGUI interaction, search, SettingsPanel controls, and keybind toggling</li>
 *   <li>Real in-game verification of module features and settings hooks</li>
 *   <li>HUD settings, live operation, HUD Editor toggling/dragging/snapping/clamping, and config persistence</li>
 *   <li>Layout, positioning, non-overlap, and sizing invariants across resolutions and UI scales</li>
 * </ol>
 */
public class VisualComprehensiveGameTest implements FabricClientGameTest {
	private static <M extends Module> M mod(Class<M> type) {
		M m = VisualClient.get().modules().get(type);
		check(m != null, "Module not registered: " + type.getSimpleName());
		return m;
	}

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError("[ComprehensiveTest] " + msg);
		}
	}

	private static void checkNear(double expected, double actual, double tol, String msg) {
		if (Math.abs(expected - actual) > tol) {
			throw new AssertionError("[ComprehensiveTest] " + msg + " (expected " + expected + " +/- " + tol + ", got " + actual + ")");
		}
	}

	private static void checkInside(float[] rect, float bx, float by, float bw, float bh, float eps, String label) {
		check(rect != null, label + ": null bounds");
		check(rect[2] > 0 && rect[3] > 0, label + ": non-positive size " + rect[2] + "x" + rect[3]);
		check(rect[0] >= bx - eps && rect[1] >= by - eps
						&& rect[0] + rect[2] <= bx + bw + eps && rect[1] + rect[3] <= by + bh + eps,
				String.format("%s [%.1f, %.1f, %.1fx%.1f] outside [%.1f, %.1f, %.1fx%.1f]",
						label, rect[0], rect[1], rect[2], rect[3], bx, by, bw, bh));
	}

	private static void checkNoOverlap(float[] a, float[] b, float tol, String label) {
		boolean overlapX = a[0] + a[2] > b[0] + tol && b[0] + b[2] > a[0] + tol;
		boolean overlapY = a[1] + a[3] > b[1] + tol && b[1] + b[3] > a[1] + tol;
		check(!(overlapX && overlapY), String.format("%s overlap: [%.1f,%.1f %.1fx%.1f] vs [%.1f,%.1f %.1fx%.1f]",
				label, a[0], a[1], a[2], a[3], b[0], b[1], b[2], b[3]));
	}

	private static final int LMB = InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RMB = InputConstants.MOUSE_BUTTON_RIGHT;

	private static void clickGui(ClientGameTestContext ctx, float gx, float gy, int button) {
		int gs = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
		ctx.getInput().setCursorPos(gx * gs, gy * gs);
		ctx.waitTicks(1);
		ctx.getInput().pressMouse(button);
		ctx.waitTicks(2);
	}

	private static void dragGui(ClientGameTestContext ctx, float x1, float y1, float x2, float y2, boolean release) {
		int gs = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
		ctx.getInput().setCursorPos(x1 * gs, y1 * gs);
		ctx.waitTicks(1);
		ctx.getInput().holdMouse(LMB);
		ctx.waitTicks(1);
		ctx.getInput().setCursorPos(((x1 + x2) / 2f) * gs, ((y1 + y2) / 2f) * gs);
		ctx.waitTicks(1);
		ctx.getInput().setCursorPos(x2 * gs, y2 * gs);
		ctx.waitTicks(2);
		if (release) {
			ctx.getInput().releaseMouse(LMB);
			ctx.waitTicks(2);
		}
	}

	private static List<String> captureChatLines(Minecraft mc) {
		List<String> lines = new ArrayList<>();
		ActiveTextCollector collector = new ActiveTextCollector() {
			private Parameters params = new Parameters(new Matrix3x2f());

			@Override
			public Parameters defaultParameters() {
				return params;
			}

			@Override
			public void defaultParameters(Parameters p) {
				params = p;
			}

			@Override
			public void accept(TextAlignment align, int x, int y, Parameters p, FormattedCharSequence seq) {
				StringBuilder sb = new StringBuilder();
				seq.accept((idx, style, cp) -> {
					sb.appendCodePoint(cp);
					return true;
				});
				lines.add(sb.toString());
			}

			@Override
			public void acceptScrolling(Component text, int x, int y, int minX, int maxX, int color, Parameters p) {
				lines.add(text.getString());
			}
		};
		mc.gui.hud.getChat().captureClickableText(collector, mc.getWindow().getGuiScaledHeight(),
				mc.gui.hud.getGuiTicks(), ChatComponent.DisplayMode.FOREGROUND);
		return lines;
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1920, 1080);
		String backend = ctx.computeOnClient(mc -> VisualClient.backendName());
		System.out.println("[ComprehensiveTest] Starting on backend " + backend);

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("time set 12000");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("gamerule show_advancement_messages false");
			sp.getServer().runCommand("difficulty easy");
			sp.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ 0 0");
			ctx.waitTicks(5);
			sp.getServer().runCommand("execute as @p at @p run setblock ~ ~ ~2 minecraft:stone");
			sp.getServer().runCommand("execute as @p at @p run summon minecraft:zombie ~ ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Invulnerable:1b,Rotation:[180f,0f]}");
			sp.getServer().runCommand("item replace entity @e[type=minecraft:zombie,limit=1] armor.head with minecraft:iron_helmet");
			sp.getServer().runCommand("item replace entity @e[type=minecraft:zombie,limit=1] weapon.mainhand with minecraft:iron_sword");
			sp.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:diamond_sword");
			sp.getServer().runCommand("effect give @p minecraft:speed 120 1 true");
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> {
				mc.options.renderDistance().set(6);
				mc.gui.toastManager().clear();
			});

			// Snapshot defaults so sections can cleanly reset
			Map<String, double[]> defaultHudPos = ctx.computeOnClient(mc -> {
				Map<String, double[]> map = new LinkedHashMap<>();
				for (Module m : VisualClient.get().modules().getModules()) {
					if (m instanceof HudModule hud) {
						map.put(hud.getName(), new double[]{hud.posX.get(), hud.posY.get(), hud.scale.get()});
					}
				}
				return map;
			});

			testClickGuiTogglesSettingsAndKeybinds(ctx);
			System.out.println("[ComprehensiveTest] 1/4 ClickGUI toggles, settings & keybinds PASSED");

			testModuleFeaturesAndSettingsWorkInGame(ctx, sp);
			System.out.println("[ComprehensiveTest] 2/4 In-game module features & settings PASSED");

			testHudSettingsOperationAndMovement(ctx, sp);
			System.out.println("[ComprehensiveTest] 3/4 HUD settings, operation & movement PASSED");

			testLayoutPositioningAndSizingAcrossResolutions(ctx, defaultHudPos);
			System.out.println("[ComprehensiveTest] 4/4 Layout, positioning & sizing invariants PASSED");
		}
		System.out.println("[ComprehensiveTest] ALL PASSED on backend " + backend);
	}

	// =========================================================================
	// 1. ClickGUI: tabs, toggling, notifications, search, SettingsPanel, keybinds
	// =========================================================================
	private void testClickGuiTogglesSettingsAndKeybinds(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> {
			ClickGuiScreen.resetWindowPosition();
			mod(ClientSettings.class).uiScale.set(1.2);
			mod(ClientSettings.class).toggleNotifications.set(true);
			mod(FullBright.class).setEnabled(false);
			mod(FullBright.class).getBind().set(BindSetting.NONE);
			mod(FpsHud.class).setEnabled(false);
			mod(ChatHelper.class).setEnabled(false);
			VisualClient.get().notifications().clear();
		});

		// Open ClickGUI with Right Shift
		ctx.getInput().pressKey(InputConstants.KEY_RSHIFT);
		ctx.waitForScreen(ClickGuiScreen.class);
		ctx.waitTicks(6);

		// Regression guard for Minecraft 26.3 SDL3 mouse button constants
		check(LMB == 1 && RMB == 3, "Expected MC 26.3 SDL3 mouse constants LMB=1, RMB=3, got " + LMB + "/" + RMB);

		// Verify ClientSettings is never rendered as a module card on any tab
		for (Category cat : Category.values()) {
			float[] tab = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).tabBoundsGui(cat));
			clickGui(ctx, tab[0] + tab[2] / 2f, tab[1] + tab[3] / 2f, LMB);
			Category actual = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).currentTab());
			check(actual == cat, "Clicking tab " + cat + " should switch tab, got " + actual);
			boolean hasClientCard = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).shownModules()
					.stream().anyMatch(m -> m instanceof ClientSettings));
			check(!hasClientCard, "ClientSettings must never appear as a card on tab " + cat);
		}

		// Toggle a module in Utilities (ChatHelper) by left-clicking its card (must toggle, NOT open settings!)
		float[] chatCard = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(mod(ChatHelper.class)));
		clickGui(ctx, chatCard[0] + 40, chatCard[1] + chatCard[3] / 2f, LMB);
		check(ctx.computeOnClient(mc -> mod(ChatHelper.class).isEnabled()), "LMB on ChatHelper card should enable it");
		check(!ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).isSettingsOpen()),
				"LMB on ChatHelper card must NOT open settings popup");
		int notifCount = ctx.computeOnClient(mc -> VisualClient.get().notifications().getActive().size());
		check(notifCount >= 1, "Toggling module with toggleNotifications=true should push a notification");

		// Turn off toggleNotifications and verify no new notification is pushed on toggle
		ctx.runOnClient(mc -> {
			mod(ClientSettings.class).toggleNotifications.set(false);
			VisualClient.get().notifications().clear();
		});
		clickGui(ctx, chatCard[4], chatCard[5], LMB);
		check(!ctx.computeOnClient(mc -> mod(ChatHelper.class).isEnabled()), "Second LMB on ChatHelper should disable it");
		check(ctx.computeOnClient(mc -> VisualClient.get().notifications().getActive().isEmpty()),
				"toggleNotifications=false must suppress toggle notifications");
		ctx.runOnClient(mc -> mod(ClientSettings.class).toggleNotifications.set(true));

		// Switch to HUD tab and toggle FPS via card click
		float[] hudTab = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).tabBoundsGui(Category.HUD));
		clickGui(ctx, hudTab[0] + hudTab[2] / 2f, hudTab[1] + hudTab[3] / 2f, LMB);
		float[] fpsCard = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(mod(FpsHud.class)));
		clickGui(ctx, fpsCard[4], fpsCard[5], LMB);
		check(ctx.computeOnClient(mc -> mod(FpsHud.class).isEnabled()), "Clicking FPS card toggle enables FpsHud");
		clickGui(ctx, fpsCard[4], fpsCard[5], LMB);
		check(!ctx.computeOnClient(mc -> mod(FpsHud.class).isEnabled()), "Clicking FPS card toggle again disables FpsHud");

		// Search bar: click search icon, type "zoom", verify filtering
		float[] searchIcon = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).searchIconBoundsGui());
		clickGui(ctx, searchIcon[0] + searchIcon[2] / 2f, searchIcon[1] + searchIcon[3] / 2f, LMB);
		ctx.getInput().typeChars("zoom");
		ctx.waitTicks(3);
		List<String> filtered = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).shownModules()
				.stream().map(Module::getName).toList());
		check(filtered.equals(List.of("Zoom")), "Search 'zoom' should show only Zoom, got " + filtered);
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(2);

		// Switch to Visuals tab (also clears search)
		float[] visTab = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).tabBoundsGui(Category.VISUALS));
		clickGui(ctx, visTab[0] + visTab[2] / 2f, visTab[1] + visTab[3] / 2f, LMB);
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).searchText().isEmpty()), "Tab click clears search");

		// Open Atmosphere settings via RMB on card (must open settings, NOT toggle!) -> test ModeSetting LMB (forward) & RMB (backward)
		float[] atmCard = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardBoundsGui(mod(Atmosphere.class)));
		boolean atmBefore = ctx.computeOnClient(mc -> mod(Atmosphere.class).isEnabled());
		clickGui(ctx, atmCard[0] + 40, atmCard[1] + atmCard[3] / 2f, RMB);
		ctx.waitTicks(4);
		check(ctx.computeOnClient(mc -> mod(Atmosphere.class).isEnabled() == atmBefore),
				"RMB on Atmosphere card must NOT toggle module");
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsModule() == mod(Atmosphere.class)),
				"RMB on Atmosphere card should open Atmosphere settings");
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Cycle Speed") == null),
				"Cycle Speed must be hidden in default Fixed Time Mode");

		float[] timeModeRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Time Mode"));
		clickGui(ctx, timeModeRow[0] + timeModeRow[2] / 2f, timeModeRow[1] + timeModeRow[3] / 2f, LMB); // Fixed -> Cycle
		check(ctx.computeOnClient(mc -> mod(Atmosphere.class).timeMode.is("Cycle")), "LMB on Time Mode cycles Fixed -> Cycle");
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Cycle Speed") != null),
				"Cycle Speed must become visible in Cycle mode");

		clickGui(ctx, timeModeRow[0] + timeModeRow[2] / 2f, timeModeRow[1] + timeModeRow[3] / 2f, RMB); // RMB: Cycle -> Fixed
		check(ctx.computeOnClient(mc -> mod(Atmosphere.class).timeMode.is("Fixed")), "RMB on Time Mode cycles backward Cycle -> Fixed");

		// Drag Atmosphere settings popup by its header bar
		float[] atmPopBefore = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsPopupBoundsGui());
		float atmGrabY = (atmPopBefore[1] + timeModeRow[1]) / 2f;
		dragGui(ctx, atmPopBefore[0] + atmPopBefore[2] * 0.4f, atmGrabY,
				atmPopBefore[0] + atmPopBefore[2] * 0.4f + 50f, atmGrabY + 35f, true);
		float[] atmPopAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsPopupBoundsGui());
		checkNear(atmPopBefore[0] + 50f, atmPopAfter[0], 3f, "Dragging module SettingsPanel header moves X");
		checkNear(atmPopBefore[1] + 35f, atmPopAfter[1], 3f, "Dragging module SettingsPanel header moves Y");

		// Close Atmosphere settings via header close button
		float[] closeBtn = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsCloseButtonCenterGui());
		clickGui(ctx, closeBtn[0], closeBtn[1], LMB);
		check(!ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).isSettingsOpen()), "Close button closes SettingsPanel");

		// Open CustomFog settings via "..." dots button -> test BoolSetting toggle + conditional Color row
		float[] fogDots = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardDotsCenterGui(mod(CustomFog.class)));
		clickGui(ctx, fogDots[0], fogDots[1], LMB);
		ctx.waitTicks(4);
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsModule() == mod(CustomFog.class)),
				"Clicking '...' button opens CustomFog settings");
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Color") != null),
				"CustomFog Color visible while Custom Color=true");
		float[] customColorRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Custom Color"));
		clickGui(ctx, customColorRow[0] + customColorRow[2] - 10, customColorRow[1] + customColorRow[3] / 2f, LMB);
		check(!ctx.computeOnClient(mc -> mod(CustomFog.class).customColor.isEnabled()), "Clicking BoolSetting row toggles Custom Color off");
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Color") == null),
				"Color row hidden after disabling Custom Color");
		clickGui(ctx, customColorRow[0] + customColorRow[2] - 10, customColorRow[1] + customColorRow[3] / 2f, LMB);
		check(ctx.computeOnClient(mc -> mod(CustomFog.class).customColor.isEnabled()), "Clicking again re-enables Custom Color");

		// Close popup by clicking outside it, then open FullBright settings -> test NumberSetting drag & BindSetting
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(2);
		float[] fbDots = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).cardDotsCenterGui(mod(FullBright.class)));
		clickGui(ctx, fbDots[0], fbDots[1], LMB);
		ctx.waitTicks(4);
		float[] strengthRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Strength"));
		// Click at ~25% of slider width, then drag to ~90%
		clickGui(ctx, strengthRow[0] + strengthRow[2] * 0.25f, strengthRow[1] + strengthRow[3] / 2f, LMB);
		double lowStrength = ctx.computeOnClient(mc -> mod(FullBright.class).strength.get());
		check(lowStrength >= 20 && lowStrength <= 45, "Clicking left part of Strength slider sets ~30%, got " + lowStrength);
		dragGui(ctx, strengthRow[0] + strengthRow[2] * 0.25f, strengthRow[1] + strengthRow[3] / 2f,
				strengthRow[0] + strengthRow[2] * 0.95f, strengthRow[1] + strengthRow[3] / 2f, true);
		double highStrength = ctx.computeOnClient(mc -> mod(FullBright.class).strength.get());
		check(highStrength >= 90, "Dragging Strength slider right sets >=90%, got " + highStrength);
		ctx.runOnClient(mc -> mod(FullBright.class).strength.set(100.0));

		// Bind FullBright to KEY_G via BindSetting row
		float[] bindRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Bind"));
		clickGui(ctx, bindRow[0] + bindRow[2] - 20, bindRow[1] + bindRow[3] / 2f, LMB);
		ctx.getInput().pressKey(InputConstants.KEY_G);
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> mod(FullBright.class).getBind().key() == InputConstants.KEY_G),
				"Pressing G while listening must bind FullBright to G");
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE); // close settings popup
		ctx.waitTicks(2);

		// Open ClientSettings via gear icon and click accent preset dots
		float[] gear = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).gearIconBoundsGui());
		clickGui(ctx, gear[0] + gear[2] / 2f, gear[1] + gear[3] / 2f, LMB);
		ctx.waitTicks(4);
		check(ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsModule() == mod(ClientSettings.class)),
				"Gear icon opens ClientSettings popup");
		float[] preset0 = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).accentPresetCenterGui(0));
		clickGui(ctx, preset0[0], preset0[1], LMB);
		check(ctx.computeOnClient(mc -> Theme.accent() == (ClientSettings.ACCENT_PRESETS[0] | 0xFF000000)),
				"Clicking accent preset 0 updates Theme.accent()");
		float[] preset5 = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).accentPresetCenterGui(5));
		clickGui(ctx, preset5[0], preset5[1], LMB);
		check(ctx.computeOnClient(mc -> Theme.accent() == (ClientSettings.ACCENT_PRESETS[5] | 0xFF000000)),
				"Clicking accent preset 5 restores default indigo accent");

		// Drag ClientSettings popup by its top grab bar
		float[] csPopBefore = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsPopupBoundsGui());
		float[] uiScaleRow = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("UI Scale"));
		float csGrabY = (csPopBefore[1] + uiScaleRow[1]) / 2f;
		dragGui(ctx, csPopBefore[0] + csPopBefore[2] * 0.5f, csGrabY,
				csPopBefore[0] + csPopBefore[2] * 0.5f - 60f, csGrabY + 30f, true);
		float[] csPopAfter = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingsPopupBoundsGui());
		checkNear(csPopBefore[0] - 60f, csPopAfter[0], 3f, "Dragging ClientSettings top bar moves X");
		checkNear(csPopBefore[1] + 30f, csPopAfter[1], 3f, "Dragging ClientSettings top bar moves Y");

		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE); // close ClientSettings
		ctx.waitTicks(2);

		// Drag ClickGUI window by header
		float[] beforeWin = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).windowBoundsGui());
		float dragStartX = beforeWin[0] + beforeWin[2] * 0.5f;
		float dragStartY = beforeWin[1] + 15f;
		dragGui(ctx, dragStartX, dragStartY, dragStartX + 45f, dragStartY + 25f, true);
		float[] afterWin = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).windowBoundsGui());
		checkNear(beforeWin[0] + 45f, afterWin[0], 3f, "Dragging ClickGUI header moves window X");
		checkNear(beforeWin[1] + 25f, afterWin[1], 3f, "Dragging ClickGUI header moves window Y");

		// Close ClickGUI with Right Shift
		ctx.getInput().pressKey(InputConstants.KEY_RSHIFT);
		ctx.waitForScreen(null);
		ctx.waitTicks(4);

		// Test in-world keybind toggling for FullBright (bound to KEY_G)
		check(!ctx.computeOnClient(mc -> mod(FullBright.class).isEnabled()), "FullBright starts off before keybind test");
		ctx.getInput().holdKeyFor(InputConstants.KEY_G, 2);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> mod(FullBright.class).isEnabled()), "Pressing bound key G toggles FullBright ON");
		ctx.getInput().holdKeyFor(InputConstants.KEY_G, 2);
		ctx.waitTicks(3);
		check(!ctx.computeOnClient(mc -> mod(FullBright.class).isEnabled()), "Pressing bound key G again toggles FullBright OFF");

		// Unbind via SettingsPanel Backspace and verify G no longer toggles
		ctx.setScreen(() -> ClickGuiScreen.withSettings(mod(FullBright.class)));
		ctx.waitTicks(4);
		float[] bindRow2 = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).settingRowBoundsGui("Bind"));
		clickGui(ctx, bindRow2[0] + bindRow2[2] - 20, bindRow2[1] + bindRow2[3] / 2f, LMB);
		ctx.getInput().pressKey(InputConstants.KEY_BACKSPACE);
		ctx.waitTicks(2);
		check(!ctx.computeOnClient(mc -> mod(FullBright.class).getBind().isBound()), "Backspace clears bind");
		ctx.setScreen(() -> null);
		ctx.waitTicks(2);
		ctx.getInput().holdKeyFor(InputConstants.KEY_G, 2);
		ctx.waitTicks(2);
		check(!ctx.computeOnClient(mc -> mod(FullBright.class).isEnabled()), "Cleared keybind must not toggle FullBright");
	}

	// =========================================================================
	// 2. Real in-game functional verification of Visuals & Utilities modules
	// =========================================================================
	private void testModuleFeaturesAndSettingsWorkInGame(ClientGameTestContext ctx, TestSingleplayerContext sp) {
		// ---- FullBright ----
		ctx.runOnClient(mc -> {
			FullBright fb = mod(FullBright.class);
			fb.strength.set(45.0);
			fb.setEnabled(true);
		});
		ctx.waitTicks(4);
		float nv45 = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().lightmapRenderState.nightVisionEffectIntensity);
		checkNear(0.45, nv45, 0.03, "FullBright at 45% sets lightmap nightVisionEffectIntensity");
		ctx.runOnClient(mc -> mod(FullBright.class).strength.set(100.0));
		ctx.waitTicks(4);
		float nv100 = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().lightmapRenderState.nightVisionEffectIntensity);
		checkNear(1.0, nv100, 0.02, "FullBright at 100% sets lightmap nightVisionEffectIntensity");
		ctx.runOnClient(mc -> mod(FullBright.class).setEnabled(false));
		ctx.waitTicks(4);
		float nvOff = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().lightmapRenderState.nightVisionEffectIntensity);
		check(nvOff < 0.05f, "Disabling FullBright restores normal lightmap, got " + nvOff);

		// ---- Zoom (real key hold + scroll adjust + release) ----
		float baseFov = ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
		ctx.runOnClient(mc -> {
			Zoom z = mod(Zoom.class);
			z.smooth.set(false);
			z.factor.set(4.0);
			z.scroll.set(true);
			z.setEnabled(true);
		});
		ctx.getInput().holdKey(InputConstants.KEY_C);
		ctx.waitTicks(4);
		float zoomedFov = ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
		checkNear(baseFov / 4f, zoomedFov, 2.0f, "Holding Zoom key divides camera FOV by factor 4");
		ctx.getInput().scroll(1.0);
		ctx.waitTicks(3);
		float scrolledFov = ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
		check(scrolledFov < zoomedFov - 0.5f, "Scrolling up while zooming zooms in further (" + scrolledFov + " vs " + zoomedFov + ")");
		ctx.getInput().releaseKey(InputConstants.KEY_C);
		ctx.waitTicks(4);
		float restoredFov = ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
		checkNear(baseFov, restoredFov, 2.0f, "Releasing Zoom key restores baseline FOV");
		ctx.runOnClient(mc -> mod(Zoom.class).setEnabled(false));

		// ---- Atmosphere (time modes + weather modes + WeatherRenderState) ----
		ctx.runOnClient(mc -> {
			Atmosphere atm = mod(Atmosphere.class);
			atm.timeMode.set("Fixed");
			atm.time.set(6000.0);
			atm.weather.set("Rain");
			atm.intensity.set(60.0);
			atm.setEnabled(true);
		});
		ctx.waitTicks(5);
		check(ctx.computeOnClient(mc -> mc.level.getDefaultClockTime() % 24000L) == 6000L, "Atmosphere Fixed time 6000");
		checkNear(0.6, ctx.computeOnClient(mc -> mc.level.getRainLevel(1f)), 0.02, "Atmosphere Rain intensity 60%");
		checkNear(0.0, ctx.computeOnClient(mc -> mc.level.getThunderLevel(1f)), 0.02, "Atmosphere Rain has 0 thunder");

		ctx.runOnClient(mc -> {
			Atmosphere atm = mod(Atmosphere.class);
			atm.timeMode.set("Cycle");
			atm.time.set(2000.0);
			atm.cycleSpeed.set(50.0);
			atm.weather.set("Thunder");
			atm.intensity.set(100.0);
		});
		ctx.waitTicks(6);
		long cycledTime = ctx.computeOnClient(mc -> mc.level.getDefaultClockTime() % 24000L);
		check(cycledTime > 2050L, "Atmosphere Cycle time advances rapidly, got " + cycledTime);
		checkNear(1.0, ctx.computeOnClient(mc -> mc.level.getThunderLevel(1f)), 0.02, "Atmosphere Thunder level 100%");

		ctx.runOnClient(mc -> {
			Atmosphere atm = mod(Atmosphere.class);
			atm.weather.set("Snow");
			atm.intensity.set(100.0);
		});
		ctx.waitTicks(5);
		int snowCols = ctx.computeOnClient(mc -> {
			WeatherRenderState ws = mc.gameRenderer.gameRenderState().levelRenderState.weatherRenderState;
			return ws.snowColumns.size();
		});
		check(snowCols > 0, "Atmosphere Snow generates snow columns regardless of biome, got " + snowCols);

		ctx.runOnClient(mc -> {
			Atmosphere atm = mod(Atmosphere.class);
			atm.weather.set("Clear");
			atm.timeMode.set("Server");
		});
		ctx.waitTicks(4);
		checkNear(0.0, ctx.computeOnClient(mc -> mc.level.getRainLevel(1f)), 0.01, "Atmosphere Clear zeroes rain");
		check(ctx.computeOnClient(mc -> mc.level.getDefaultClockTime() % 24000L) == 12000L, "Atmosphere Server mode restores server time");
		ctx.runOnClient(mc -> mod(Atmosphere.class).setEnabled(false));

		// ---- CustomFog (Distance + color + Hide Chunk Edge + Off) ----
		ctx.runOnClient(mc -> {
			CustomFog cf = mod(CustomFog.class);
			cf.mode.set("Distance");
			cf.start.set(24.0);
			cf.end.set(88.0);
			cf.hideEdge.set(true);
			cf.customColor.set(true);
			cf.color.set(0xFF336699);
			cf.setEnabled(true);
		});
		ctx.waitTicks(4);
		FogData fogDist = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData);
		checkNear(24.0, fogDist.environmentalStart, 0.5, "CustomFog Distance start");
		checkNear(88.0, fogDist.environmentalEnd, 0.5, "CustomFog Distance end");
		check(fogDist.renderDistanceEnd >= 1.0E5f, "CustomFog Hide Chunk Edge pushes renderDistanceEnd far");
		checkNear(0x33 / 255.0, fogDist.color.x, 0.02, "CustomFog custom red");
		checkNear(0x66 / 255.0, fogDist.color.y, 0.02, "CustomFog custom green");
		checkNear(0x99 / 255.0, fogDist.color.z, 0.02, "CustomFog custom blue");

		ctx.runOnClient(mc -> mod(CustomFog.class).mode.set("Off"));
		ctx.waitTicks(4);
		FogData fogOff = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData);
		check(fogOff.environmentalStart >= 1.0E5f && fogOff.environmentalEnd >= 1.0E5f, "CustomFog Off pushes fog to infinity");
		ctx.runOnClient(mc -> mod(CustomFog.class).setEnabled(false));

		// ---- AspectRatio (inspect real camera projection matrix ratio m11 / m00) ----
		float nativeAspect = ctx.computeOnClient(mc -> {
			Matrix4f p = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.projectionMatrix;
			return p.m11() / p.m00();
		});
		checkNear(16.0 / 9.0, nativeAspect, 0.05, "Baseline 1920x1080 projection aspect is 16:9");

		ctx.runOnClient(mc -> mod(AspectRatio.class).setEnabled(true));
		for (Object[] preset : new Object[][]{{"4:3", 4.0 / 3.0}, {"5:4", 5.0 / 4.0}, {"1:1", 1.0}, {"Custom", 2.2}}) {
			String name = (String) preset[0];
			double expected = (double) preset[1];
			ctx.runOnClient(mc -> {
				AspectRatio ar = mod(AspectRatio.class);
				ar.preset.set(name);
				if ("Custom".equals(name)) {
					ar.custom.set(expected);
				}
			});
			ctx.waitTicks(3);
			float actualAspect = ctx.computeOnClient(mc -> {
				Matrix4f p = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.projectionMatrix;
				return p.m11() / p.m00();
			});
			checkNear(expected, actualAspect, 0.03, "AspectRatio preset " + name + " changes projection matrix");
		}
		ctx.runOnClient(mc -> mod(AspectRatio.class).setEnabled(false));
		ctx.waitTicks(3);
		float restoredAspect = ctx.computeOnClient(mc -> {
			Matrix4f p = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.projectionMatrix;
			return p.m11() / p.m00();
		});
		checkNear(nativeAspect, restoredAspect, 0.03, "Disabling AspectRatio restores native projection");

		// ---- HitColor (inspect actual OverlayTexture NativeImage pixel) ----
		ctx.runOnClient(mc -> {
			HitColor hc = mod(HitColor.class);
			hc.color.set(0xFF22CC88);
			hc.opacity.set(80.0);
			hc.setEnabled(true);
		});
		ctx.waitTicks(3);
		int expectedHitPixel = ctx.computeOnClient(mc -> mod(HitColor.class).wanted());
		int actualHitPixel = ctx.computeOnClient(mc -> {
			NativeImage img = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).visualclient$texture().getPixels();
			return img.getPixel(0, 0);
		});
		check(actualHitPixel == expectedHitPixel, String.format("HitColor should repaint overlay texture to 0x%08X, got 0x%08X",
				expectedHitPixel, actualHitPixel));
		ctx.runOnClient(mc -> mod(HitColor.class).setEnabled(false));
		ctx.waitTicks(3);
		int restoredHitPixel = ctx.computeOnClient(mc -> {
			NativeImage img = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).visualclient$texture().getPixels();
			return img.getPixel(0, 0);
		});
		check(restoredHitPixel == HitColor.VANILLA, String.format("Disabling HitColor restores VANILLA 0x%08X, got 0x%08X",
				HitColor.VANILLA, restoredHitPixel));

		// ---- SelfNametag (third-person EntityRenderState.nameTag) ----
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		ctx.waitTicks(3);
		ctx.runOnClient(mc -> mod(SelfNametag.class).setEnabled(false));
		ctx.waitTicks(2);
		Component tagOff = ctx.computeOnClient(mc -> extractPlayerNameTag(mc));
		check(tagOff == null, "Without SelfNametag, local player nametag should be null in third person");
		ctx.runOnClient(mc -> mod(SelfNametag.class).setEnabled(true));
		ctx.waitTicks(2);
		Component tagOn = ctx.computeOnClient(mc -> extractPlayerNameTag(mc));
		check(tagOn != null, "With SelfNametag enabled, local player nametag must be extracted in third person");
		ctx.runOnClient(mc -> {
			mod(SelfNametag.class).setEnabled(false);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});

		// ---- RenderTweaks (Bad Effects cancels Blindness fog & Darkness lightmap pulse) ----
		sp.getServer().runCommand("effect give @p minecraft:blindness 10 0 true");
		sp.getServer().runCommand("effect give @p minecraft:darkness 10 0 true");
		ctx.waitTicks(5);
		ctx.runOnClient(mc -> mod(RenderTweaks.class).setEnabled(false));
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> new BlindnessFogEnvironment().isApplicable(FogType.NONE, mc.player)),
				"Blindness fog must apply while RenderTweaks is disabled");
		ctx.runOnClient(mc -> {
			RenderTweaks rt = mod(RenderTweaks.class);
			rt.badEffects.set(true);
			rt.setEnabled(true);
		});
		ctx.waitTicks(3);
		check(!ctx.computeOnClient(mc -> new BlindnessFogEnvironment().isApplicable(FogType.NONE, mc.player)),
				"RenderTweaks Bad Effects must disable Blindness fog");
		float darknessScale = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().lightmapRenderState.darknessEffectScale);
		checkNear(0.0, darknessScale, 1e-4, "RenderTweaks Bad Effects zeroes darknessEffectScale");
		ctx.runOnClient(mc -> mod(RenderTweaks.class).badEffects.set(false));
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> new BlindnessFogEnvironment().isApplicable(FogType.NONE, mc.player)),
				"Turning Bad Effects off re-enables Blindness fog");
		ctx.runOnClient(mc -> {
			mod(RenderTweaks.class).badEffects.set(true);
			mod(RenderTweaks.class).setEnabled(false);
		});
		sp.getServer().runCommand("effect clear @p minecraft:blindness");
		sp.getServer().runCommand("effect clear @p minecraft:darkness");

		// ---- HandAnimations, CustomHand, BlockOverlay, ChinaHat, Trails, Crosshair, NoFluid ----
		ctx.runOnClient(mc -> {
			mod(HandAnimations.class).setEnabled(true);
			mod(CustomHand.class).setEnabled(true);
			mod(BlockOverlay.class).setEnabled(true);
			mod(ChinaHat.class).setEnabled(true);
			mod(Trails.class).setEnabled(true);
			mod(Crosshair.class).setEnabled(true);
			mod(NoFluid.class).setEnabled(true);
		});
		for (String style : List.of("Smooth", "Chop", "Spin", "Vanilla")) {
			ctx.runOnClient(mc -> {
				mod(HandAnimations.class).style.set(style);
				mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
			});
			ctx.waitTicks(2);
		}
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		for (int i = 0; i < 6; i++) {
			sp.getServer().runCommand("execute as @p at @p run tp @p ~0.3 ~ ~");
			ctx.waitTicks(1);
		}
		check(ctx.computeOnClient(mc -> mod(Trails.class).pointCount() >= 3), "Trails records points while moving");
		ctx.runOnClient(mc -> {
			mod(Trails.class).setEnabled(false);
			mod(ChinaHat.class).setEnabled(false);
			mod(BlockOverlay.class).setEnabled(false);
			mod(CustomHand.class).setEnabled(false);
			mod(HandAnimations.class).setEnabled(false);
			mod(Crosshair.class).setEnabled(false);
			mod(NoFluid.class).setEnabled(false);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
		check(ctx.computeOnClient(mc -> mod(Trails.class).pointCount() == 0), "Disabling Trails clears recorded points");
		sp.getServer().runCommand("execute as @p at @p run tp @p ~-1.8 ~ ~ 0 0");
		ctx.waitTicks(3);

		// ---- ChatHelper (timestamps HH:mm / HH:mm:ss / off) ----
		ctx.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(true);
			mod(ChatHelper.class).setEnabled(false);
			mc.gui.hud.getChat().addClientSystemMessage(Component.literal("PlainMsg"));
		});
		ctx.waitTicks(2);
		List<String> chatPlain = ctx.computeOnClient(VisualComprehensiveGameTest::captureChatLines);
		check(chatPlain.stream().anyMatch(s -> s.equals("PlainMsg")), "Disabled ChatHelper keeps message undecorated, got " + chatPlain);

		ctx.runOnClient(mc -> {
			ChatHelper ch = mod(ChatHelper.class);
			ch.timestamps.set(true);
			ch.format.set("HH:mm");
			ch.setEnabled(true);
			mc.gui.hud.getChat().addClientSystemMessage(Component.literal("MinMsg"));
			ch.format.set("HH:mm:ss");
			mc.gui.hud.getChat().addClientSystemMessage(Component.literal("SecMsg"));
			ch.timestamps.set(false);
			mc.gui.hud.getChat().addClientSystemMessage(Component.literal("NoStampMsg"));
		});
		ctx.waitTicks(2);
		List<String> chatStamped = ctx.computeOnClient(VisualComprehensiveGameTest::captureChatLines);
		check(chatStamped.stream().anyMatch(s -> s.matches("\\[\\d{2}:\\d{2}] MinMsg")), "ChatHelper HH:mm timestamp missing: " + chatStamped);
		check(chatStamped.stream().anyMatch(s -> s.matches("\\[\\d{2}:\\d{2}:\\d{2}] SecMsg")), "ChatHelper HH:mm:ss timestamp missing: " + chatStamped);
		check(chatStamped.stream().anyMatch(s -> s.equals("NoStampMsg")), "ChatHelper timestamps=false keeps raw message: " + chatStamped);
		ctx.runOnClient(mc -> {
			mod(ChatHelper.class).timestamps.set(true);
			mod(ChatHelper.class).setEnabled(false);
			mc.gui.hud.getChat().clearMessages(true);
		});

		// ---- HideToasts (blocks enabled toast types, passes disabled toast types) ----
		ctx.runOnClient(mc -> {
			mc.gui.toastManager().clear();
			HideToasts ht = mod(HideToasts.class);
			ht.system.set(true);
			ht.tutorial.set(true);
			ht.setEnabled(true);
			mc.gui.toastManager().addToast(new SystemToast(SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
					Component.literal("Blocked"), Component.literal("Test")));
			mc.gui.toastManager().addToast(new TutorialToast(mc.font, TutorialToast.Icons.MOVEMENT_KEYS,
					Component.literal("BlockedTut"), null, false));
		});
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> mc.gui.toastManager().getToast(SystemToast.class,
				SystemToast.SystemToastId.PERIODIC_NOTIFICATION) == null), "HideToasts(system=true) must block SystemToast");
		check(ctx.computeOnClient(mc -> mc.gui.toastManager().getToast(TutorialToast.class,
				net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN) == null), "HideToasts(tutorial=true) must block TutorialToast");

		ctx.runOnClient(mc -> {
			mod(HideToasts.class).system.set(false);
			mc.gui.toastManager().addToast(new SystemToast(SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
					Component.literal("Allowed"), Component.literal("Test")));
		});
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> mc.gui.toastManager().getToast(SystemToast.class,
				SystemToast.SystemToastId.PERIODIC_NOTIFICATION) != null), "HideToasts(system=false) must allow SystemToast");
		ctx.runOnClient(mc -> {
			mc.gui.toastManager().clear();
			mod(HideToasts.class).setEnabled(false);
		});

		// ---- FreeLook (camera turns while player yaw/pitch stay fixed; Third Person auto-switch & restore) ----
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			FreeLook fl = mod(FreeLook.class);
			fl.thirdPerson.set(true);
			fl.setEnabled(true);
		});
		ctx.waitTicks(2);
		float initialPlayerYaw = ctx.computeOnClient(mc -> mc.player.getYRot());
		ctx.getInput().holdKey(InputConstants.KEY_LALT);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> mod(FreeLook.class).isActive()), "Holding LALT activates FreeLook");
		check(ctx.computeOnClient(mc -> mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK),
				"FreeLook(thirdPerson=true) switches to THIRD_PERSON_BACK");
		ctx.runOnClient(mc -> mod(FreeLook.class).turn(200, 50));
		ctx.waitTicks(3);
		float camYaw = ctx.computeOnClient(mc -> mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.yRot);
		float playerYawAfter = ctx.computeOnClient(mc -> mc.player.getYRot());
		checkNear(initialPlayerYaw, playerYawAfter, 0.1, "FreeLook must not rotate the player entity");
		check(Math.abs(camYaw - initialPlayerYaw) > 15f, "FreeLook camera yaw must diverge from player yaw (" + camYaw + " vs " + initialPlayerYaw + ")");
		ctx.getInput().releaseKey(InputConstants.KEY_LALT);
		ctx.waitTicks(3);
		check(!ctx.computeOnClient(mc -> mod(FreeLook.class).isActive()), "Releasing LALT deactivates FreeLook");
		check(ctx.computeOnClient(mc -> mc.options.getCameraType() == CameraType.FIRST_PERSON),
				"Releasing FreeLook restores FIRST_PERSON camera");
		ctx.runOnClient(mc -> mod(FreeLook.class).setEnabled(false));

		// ---- NameProtect & Optimization ----
		ctx.runOnClient(mc -> {
			NameProtect np = mod(NameProtect.class);
			np.setEnabled(true);
			np.alias.set("Hidden");
			mod(Optimization.class).setEnabled(true);
			mod(Optimization.class).unfocusedFps.set(20.0);
		});
		ctx.waitTicks(2);
		check("Hidden".equals(ctx.computeOnClient(mc -> mod(NameProtect.class).apply(mc.player.getGameProfile().name()))),
				"NameProtect masks player name");
		check(ctx.computeOnClient(mc -> mod(Optimization.class).limit(120, false) == 20 && mod(Optimization.class).limit(120, true) == 120),
				"Optimization caps only unfocused FPS");
		ctx.runOnClient(mc -> {
			mod(NameProtect.class).setEnabled(false);
			mod(Optimization.class).setEnabled(false);
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Component extractPlayerNameTag(Minecraft mc) {
		EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(mc.player);
		EntityRenderState state = renderer.createRenderState(mc.player, 1f);
		return state.nameTag;
	}

	// =========================================================================
	// 3. HUD settings, live operation, HUD Editor toggling/dragging/snapping/config
	// =========================================================================
	private void testHudSettingsOperationAndMovement(ClientGameTestContext ctx, TestSingleplayerContext sp) {
		// Ensure player looks straight at the zombie and has speed effect + pearl cooldown
		sp.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ 0 0");
		sp.getServer().runCommand("effect give @p minecraft:speed 120 1 true");
		ctx.waitTicks(8);

		// Watermark settings dynamically adjust width
		ctx.runOnClient(mc -> {
			Watermark wm = mod(Watermark.class);
			wm.setEnabled(true);
			((BoolSetting) wm.getSetting("Nickname")).set(true);
			((BoolSetting) wm.getSetting("Ping")).set(true);
			((BoolSetting) wm.getSetting("FPS")).set(true);
		});
		ctx.waitTicks(3);
		float wmFull = ctx.computeOnClient(mc -> mod(Watermark.class).getWidth());
		ctx.runOnClient(mc -> ((BoolSetting) mod(Watermark.class).getSetting("Ping")).set(false));
		ctx.waitTicks(3);
		float wmNoPing = ctx.computeOnClient(mc -> mod(Watermark.class).getWidth());
		check(wmNoPing < wmFull - 10f, "Disabling Watermark Ping should shrink width (" + wmNoPing + " vs " + wmFull + ")");
		ctx.runOnClient(mc -> ((BoolSetting) mod(Watermark.class).getSetting("FPS")).set(false));
		ctx.waitTicks(3);
		float wmNameOnly = ctx.computeOnClient(mc -> mod(Watermark.class).getWidth());
		check(wmNameOnly < wmNoPing - 10f, "Disabling Watermark FPS should shrink width further (" + wmNameOnly + " vs " + wmNoPing + ")");
		ctx.runOnClient(mc -> {
			((BoolSetting) mod(Watermark.class).getSetting("Ping")).set(true);
			((BoolSetting) mod(Watermark.class).getSetting("FPS")).set(true);
		});

		// TargetHud live tracking + Items & Armor height toggle
		check(ctx.computeOnClient(mc -> mod(TargetHud.class).shouldDraw()), "TargetHud tracks zombie under crosshair");
		ctx.runOnClient(mc -> ((BoolSetting) mod(TargetHud.class).getSetting("Items & Armor")).set(true));
		ctx.waitTicks(3);
		float thWithItems = ctx.computeOnClient(mc -> mod(TargetHud.class).getHeight());
		ctx.runOnClient(mc -> ((BoolSetting) mod(TargetHud.class).getSetting("Items & Armor")).set(false));
		ctx.waitTicks(3);
		float thNoItems = ctx.computeOnClient(mc -> mod(TargetHud.class).getHeight());
		check(thNoItems < thWithItems - 30f, "Disabling TargetHud Items & Armor shrinks height (" + thNoItems + " vs " + thWithItems + ")");
		ctx.runOnClient(mc -> ((BoolSetting) mod(TargetHud.class).getSetting("Items & Armor")).set(true));

		// PotionHud live shouldDraw & Hide Vanilla toggle
		check(ctx.computeOnClient(mc -> mod(PotionHud.class).shouldDraw()), "PotionHud shouldDraw with active Speed effect");
		check(ctx.computeOnClient(mc -> mod(PotionHud.class).hidesVanilla()), "PotionHud hides vanilla by default");
		sp.getServer().runCommand("effect clear @p");
		ctx.waitTicks(4);
		check(!ctx.computeOnClient(mc -> mod(PotionHud.class).shouldDraw()), "PotionHud hidden when player has no effects");
		sp.getServer().runCommand("effect give @p minecraft:speed 120 1 true");
		ctx.waitTicks(4);
		check(ctx.computeOnClient(mc -> mod(PotionHud.class).shouldDraw()), "PotionHud reappears when effect granted");

		// Hotkeys live shouldDraw tracks binds
		ctx.runOnClient(mc -> {
			for (Module m : VisualClient.get().modules().getModules()) {
				m.getBind().set(BindSetting.NONE);
			}
		});
		check(!ctx.computeOnClient(mc -> mod(Hotkeys.class).shouldDraw()), "Hotkeys hidden when no module has a bind");
		ctx.runOnClient(mc -> mod(Zoom.class).getBind().set(InputConstants.KEY_V));
		check(ctx.computeOnClient(mc -> mod(Hotkeys.class).shouldDraw()), "Hotkeys visible when a module is bound");
		ctx.runOnClient(mc -> mod(Zoom.class).getBind().set(BindSetting.NONE));

		// CooldownsHud fed by ItemCooldownsMixin -> CooldownTracker
		ctx.runOnClient(mc -> CooldownTracker.clear());
		check(!ctx.computeOnClient(mc -> mod(CooldownsHud.class).shouldDraw()), "CooldownsHud hidden without cooldowns");
		ctx.runOnClient(mc -> mc.player.getCooldowns().addCooldown(new ItemStack(Items.ENDER_PEARL), 200));
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> mod(CooldownsHud.class).shouldDraw()), "CooldownsHud visible after item cooldown starts");

		// Coordinates Nether Coords height change
		ctx.runOnClient(mc -> ((BoolSetting) mod(Coordinates.class).getSetting("Nether Coords")).set(true));
		ctx.waitTicks(3);
		float coordsTall = ctx.computeOnClient(mc -> mod(Coordinates.class).getHeight());
		ctx.runOnClient(mc -> ((BoolSetting) mod(Coordinates.class).getSetting("Nether Coords")).set(false));
		ctx.waitTicks(3);
		float coordsShort = ctx.computeOnClient(mc -> mod(Coordinates.class).getHeight());
		check(coordsShort < coordsTall - 10f, "Disabling Nether Coords shrinks Coordinates height (" + coordsShort + " vs " + coordsTall + ")");
		ctx.runOnClient(mc -> ((BoolSetting) mod(Coordinates.class).getSetting("Nether Coords")).set(true));

		// KeystrokesHud Mouse Buttons / Space settings change height
		ctx.runOnClient(mc -> {
			KeystrokesHud ks = mod(KeystrokesHud.class);
			ks.setEnabled(true);
			((BoolSetting) ks.getSetting("Mouse Buttons")).set(true);
			((BoolSetting) ks.getSetting("Space")).set(true);
		});
		ctx.waitTicks(3);
		float ksFull = ctx.computeOnClient(mc -> mod(KeystrokesHud.class).getHeight());
		ctx.runOnClient(mc -> ((BoolSetting) mod(KeystrokesHud.class).getSetting("Space")).set(false));
		ctx.waitTicks(3);
		float ksNoSpace = ctx.computeOnClient(mc -> mod(KeystrokesHud.class).getHeight());
		check(ksNoSpace < ksFull - 15f, "Disabling Keystrokes Space shrinks height");
		ctx.runOnClient(mc -> ((BoolSetting) mod(KeystrokesHud.class).getSetting("Mouse Buttons")).set(false));
		ctx.waitTicks(3);
		float ksWasdOnly = ctx.computeOnClient(mc -> mod(KeystrokesHud.class).getHeight());
		check(ksWasdOnly < ksNoSpace - 25f, "Disabling Keystrokes Mouse Buttons shrinks height further");
		ctx.runOnClient(mc -> {
			((BoolSetting) mod(KeystrokesHud.class).getSetting("Mouse Buttons")).set(true);
			((BoolSetting) mod(KeystrokesHud.class).getSetting("Space")).set(true);
		});

		// ArrayListHud grows with enabled modules
		ctx.runOnClient(mc -> mod(ArrayListHud.class).setEnabled(true));
		ctx.waitTicks(12);
		float alBefore = ctx.computeOnClient(mc -> mod(ArrayListHud.class).getHeight());
		ctx.runOnClient(mc -> {
			mod(FullBright.class).setEnabled(true);
			mod(CustomFog.class).setEnabled(true);
			mod(BlockOverlay.class).setEnabled(true);
		});
		ctx.waitTicks(15);
		float alAfter = ctx.computeOnClient(mc -> mod(ArrayListHud.class).getHeight());
		check(alAfter > alBefore + 40f, "ArrayListHud grows when additional modules are enabled (" + alAfter + " vs " + alBefore + ")");
		ctx.runOnClient(mc -> {
			mod(FullBright.class).setEnabled(false);
			mod(CustomFog.class).setEnabled(false);
			mod(BlockOverlay.class).setEnabled(false);
		});

		// ---- Open HudEditorScreen via ClickGUI dock button #1 ----
		ctx.runOnClient(mc -> {
			ClickGuiScreen.resetWindowPosition();
			HudEditorScreen.setGridMode(true);
			mod(FpsHud.class).setEnabled(true);
			mod(ArmorHud.class).setEnabled(true);
		});
		ctx.getInput().pressKey(InputConstants.KEY_RSHIFT);
		ctx.waitForScreen(ClickGuiScreen.class);
		ctx.waitTicks(5);
		float[] dockHudBtn = ctx.computeOnClient(mc -> ((ClickGuiScreen) mc.gui.screen()).dockButtonBoundsGui(1));
		clickGui(ctx, dockHudBtn[0] + dockHudBtn[2] / 2f, dockHudBtn[1] + dockHudBtn[3] / 2f, LMB);
		ctx.waitForScreen(HudEditorScreen.class);
		ctx.waitTicks(4);

		// Toggle ArmorHud OFF via its label 'x' button, then ON via its label '+' button
		float[] armorClose = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).labelButtonCenterGui(mod(ArmorHud.class)));
		clickGui(ctx, armorClose[0], armorClose[1], LMB);
		check(!ctx.computeOnClient(mc -> mod(ArmorHud.class).isEnabled()), "Clicking ArmorHud label 'x' disables ArmorHud");
		float[] armorPlus = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).labelButtonCenterGui(mod(ArmorHud.class)));
		clickGui(ctx, armorPlus[0], armorPlus[1], LMB);
		check(ctx.computeOnClient(mc -> mod(ArmorHud.class).isEnabled()), "Clicking ArmorHud label '+' re-enables ArmorHud");

		// RMB on Coordinates opens its settings popup in HudEditorScreen -> drag Scale slider -> verify scaled size grows
		float[] coordsBounds = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(Coordinates.class)));
		float coordsWBefore = ctx.computeOnClient(mc -> mod(Coordinates.class).getScaledWidth());
		clickGui(ctx, coordsBounds[0] + coordsBounds[2] / 2f, coordsBounds[1] + coordsBounds[3] / 2f, RMB);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).isPopupOpen()), "RMB on HUD element opens settings popup");
		int guiW = ctx.computeOnClient(mc -> mc.getWindow().getGuiScaledWidth());
		int guiH = ctx.computeOnClient(mc -> mc.getWindow().getGuiScaledHeight());
		float[] popupBounds = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupBoundsGui());
		checkInside(popupBounds, 0, 0, guiW, guiH, 1.5f, "HudEditor Coordinates settings popup");
		float[] scaleRow = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupRowBoundsGui("Scale"));
		dragGui(ctx, scaleRow[0] + scaleRow[2] * 0.35f, scaleRow[1] + scaleRow[3] / 2f,
				scaleRow[0] + scaleRow[2] * 0.70f, scaleRow[1] + scaleRow[3] / 2f, true);
		double newScale = ctx.computeOnClient(mc -> mod(Coordinates.class).scale.get());
		check(newScale > 1.2, "Dragging Coordinates Scale slider increases scale, got " + newScale);
		float coordsWAfter = ctx.computeOnClient(mc -> mod(Coordinates.class).getScaledWidth());
		checkNear(coordsWBefore * newScale, coordsWAfter, 2.0, "Scaled width follows Coordinates scale setting");

		// Drag Coordinates settings popup inside HudEditorScreen by its header
		float[] hudPopBefore = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupBoundsGui());
		float hudGrabY = (hudPopBefore[1] + scaleRow[1]) / 2f;
		dragGui(ctx, hudPopBefore[0] + hudPopBefore[2] * 0.4f, hudGrabY,
				hudPopBefore[0] + hudPopBefore[2] * 0.4f + 45f, hudGrabY - 30f, true);
		float[] hudPopAfter = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).popupBoundsGui());
		checkNear(hudPopBefore[0] + 45f, hudPopAfter[0], 3f, "Dragging HudEditor SettingsPanel moves X");
		checkNear(hudPopBefore[1] - 30f, hudPopAfter[1], 3f, "Dragging HudEditor SettingsPanel moves Y");

		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE); // close popup
		ctx.waitTicks(2);

		// Switch to Free mode via Grid/Free switch and drag FpsHud freely
		float[] gridSwitch = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).gridSwitchBoundsGui());
		check(ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).isGridMode()), "Starts in Grid mode");
		clickGui(ctx, gridSwitch[0] + gridSwitch[2] / 2f, gridSwitch[1] + gridSwitch[3] / 2f, LMB);
		check(!ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).isGridMode()), "Clicking switch toggles Free mode");

		float[] fpsStart = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(FpsHud.class)));
		float targetX = guiW * 0.32f;
		float targetY = guiH * 0.44f;
		dragGui(ctx, fpsStart[0] + fpsStart[2] / 2f, fpsStart[1] + fpsStart[3] / 2f,
				targetX + fpsStart[2] / 2f, targetY + fpsStart[3] / 2f, true);
		check(!ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).isPopupOpen()),
				"LMB drag on HUD element must NOT open settings popup");
		float[] fpsMoved = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(FpsHud.class)));
		checkNear(targetX, fpsMoved[0], 3.0, "Free-mode drag moves FpsHud X accurately");
		checkNear(targetY, fpsMoved[1], 3.0, "Free-mode drag moves FpsHud Y accurately");

		// Switch back to Grid mode and drag FpsHud centre near horizontal screen centre -> must snap + show guideX!
		clickGui(ctx, gridSwitch[0] + gridSwitch[2] / 2f, gridSwitch[1] + gridSwitch[3] / 2f, LMB);
		check(ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).isGridMode()), "Clicking switch returns to Grid mode");
		float snapOffsetGui = 1.5f; // within SNAP=8 reference px at any GUI scale
		dragGui(ctx, fpsMoved[0] + fpsMoved[2] / 2f, fpsMoved[1] + fpsMoved[3] / 2f,
				guiW / 2f + snapOffsetGui, guiH * 0.44f + fpsMoved[3] / 2f, false);
		float[] fpsSnapped = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(FpsHud.class)));
		Float guideX = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).guideX());
		check(guideX != null, "Grid-mode drag near screen centre must activate guideX");
		checkNear(guiW / 2f, fpsSnapped[0] + fpsSnapped[2] / 2f, 1.5, "Grid-mode drag snaps FpsHud centre to screen centre");
		ctx.getInput().releaseMouse(LMB);
		ctx.waitTicks(2);

		// Hold Alt in Grid mode -> disables snapping temporarily
		ctx.getInput().holdAlt();
		dragGui(ctx, fpsSnapped[0] + fpsSnapped[2] / 2f, fpsSnapped[1] + fpsSnapped[3] / 2f,
				guiW / 2f + snapOffsetGui, guiH * 0.44f + fpsSnapped[3] / 2f, false);
		Float guideWhileAlt = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).guideX());
		float[] fpsAlt = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(FpsHud.class)));
		check(guideWhileAlt == null, "Holding Alt in Grid mode must disable snap guide");
		checkNear(guiW / 2f + snapOffsetGui, fpsAlt[0] + fpsAlt[2] / 2f, 1.5, "Holding Alt keeps unsnapped position");
		ctx.getInput().releaseMouse(LMB);
		ctx.getInput().releaseAlt();
		ctx.waitTicks(2);

		// Drag past top-left and bottom-right screen edges -> must stay clamped inside viewport
		dragGui(ctx, fpsAlt[0] + fpsAlt[2] / 2f, fpsAlt[1] + fpsAlt[3] / 2f, -150f, -150f, true);
		float[] fpsTopLeft = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(FpsHud.class)));
		checkNear(0.0, fpsTopLeft[0], 1.5, "Dragging past left edge clamps X to 0");
		checkNear(0.0, fpsTopLeft[1], 1.5, "Dragging past top edge clamps Y to 0");

		dragGui(ctx, fpsTopLeft[0] + fpsTopLeft[2] / 2f, fpsTopLeft[1] + fpsTopLeft[3] / 2f, guiW + 200f, guiH + 200f, true);
		float[] fpsBotRight = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(FpsHud.class)));
		checkNear(guiW - fpsBotRight[2], fpsBotRight[0], 2.0, "Dragging past right edge clamps X inside screen");
		checkNear(guiH - fpsBotRight[3], fpsBotRight[1], 2.0, "Dragging past bottom edge clamps Y inside screen");

		// Drag centre-anchored Watermark and right-anchored ArrayListHud
		float[] wmBefore = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(Watermark.class)));
		dragGui(ctx, wmBefore[0] + wmBefore[2] / 2f, wmBefore[1] + wmBefore[3] / 2f,
				guiW * 0.28f + wmBefore[2] / 2f, guiH * 0.14f + wmBefore[3] / 2f, true);
		float[] wmAfter = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(Watermark.class)));
		check(Math.abs(wmAfter[0] - wmBefore[0]) > 40f, "Dragging Watermark moves its position");

		float[] alBeforeDrag = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(ArrayListHud.class)));
		dragGui(ctx, alBeforeDrag[0] + alBeforeDrag[2] / 2f, alBeforeDrag[1] + alBeforeDrag[3] / 2f,
				guiW * 0.72f + alBeforeDrag[2] / 2f, guiH * 0.25f + alBeforeDrag[3] / 2f, true);
		float[] alAfterDrag = ctx.computeOnClient(mc -> ((HudEditorScreen) mc.gui.screen()).elementBoundsGui(mod(ArrayListHud.class)));
		check(Math.abs(alAfterDrag[0] - alBeforeDrag[0]) > 40f, "Dragging ArrayListHud moves its position");

		// Record saved positions, close HudEditorScreen (auto-saves config), mutate in memory, reload config -> exact restore!
		double savedFpsX = ctx.computeOnClient(mc -> mod(FpsHud.class).posX.get());
		double savedFpsY = ctx.computeOnClient(mc -> mod(FpsHud.class).posY.get());
		double savedWmX = ctx.computeOnClient(mc -> mod(Watermark.class).posX.get());
		double savedCoordsScale = ctx.computeOnClient(mc -> mod(Coordinates.class).scale.get());

		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE); // returns to ClickGuiScreen and saves config
		ctx.waitForScreen(ClickGuiScreen.class);
		ctx.setScreen(() -> null);
		ctx.waitTicks(2);

		ctx.runOnClient(mc -> {
			mod(FpsHud.class).posX.set(0.11);
			mod(FpsHud.class).posY.set(0.22);
			mod(Watermark.class).posX.set(0.88);
			mod(Coordinates.class).scale.set(0.5);
			check(VisualClient.get().config().load(), "Config reload after HudEditor close must succeed");
		});
		checkNear(savedFpsX, ctx.computeOnClient(mc -> mod(FpsHud.class).posX.get()), 1e-4, "Config restored FpsHud posX");
		checkNear(savedFpsY, ctx.computeOnClient(mc -> mod(FpsHud.class).posY.get()), 1e-4, "Config restored FpsHud posY");
		checkNear(savedWmX, ctx.computeOnClient(mc -> mod(Watermark.class).posX.get()), 1e-4, "Config restored Watermark posX");
		checkNear(savedCoordsScale, ctx.computeOnClient(mc -> mod(Coordinates.class).scale.get()), 1e-4, "Config restored Coordinates scale");
	}

	// =========================================================================
	// 4. Layout, positioning, non-overlap & sizing invariants across resolutions
	// =========================================================================
	private void testLayoutPositioningAndSizingAcrossResolutions(ClientGameTestContext ctx, Map<String, double[]> defaultHudPos) {
		// Restore default HUD positions & enable all 11 HUD modules at 1920x1080
		ctx.getInput().resizeWindow(1920, 1080);
		ctx.runOnClient(mc -> {
			for (Module m : VisualClient.get().modules().getModules()) {
				if (m instanceof HudModule hud) {
					double[] d = defaultHudPos.get(hud.getName());
					hud.posX.set(d[0]);
					hud.posY.set(d[1]);
					hud.scale.set(d[2]);
					hud.setEnabled(true);
				}
			}
			mod(ClientSettings.class).uiScale.set(1.2);
			HudEditorScreen.setGridMode(true);
			VisualClient.get().notifications().clear();
		});
		ctx.setScreen(() -> new HudEditorScreen(null));
		ctx.waitTicks(6);

		// Verify all 11 HUD modules have valid positive sizes, lie inside 1080p, do NOT overlap each other,
		// and every label / switch fits cleanly in viewport
		ctx.runOnClient(mc -> {
			HudEditorScreen ed = (HudEditorScreen) mc.gui.screen();
			int guiW = mc.getWindow().getGuiScaledWidth();
			int guiH = mc.getWindow().getGuiScaledHeight();

			checkInside(ed.gridSwitchBoundsGui(), 0, 0, guiW, guiH, 1.5f, "HudEditor Grid/Free switch");

			List<HudModule> huds = new ArrayList<>();
			List<float[]> bounds = new ArrayList<>();
			for (Module m : VisualClient.get().modules().getModules()) {
				if (m instanceof HudModule hud) {
					huds.add(hud);
					check(hud.getWidth() > 0 && hud.getHeight() > 0, hud.getName() + " positive unscaled dimensions");
					checkNear(hud.getWidth() * hud.scale.floatValue(), hud.getScaledWidth(), 1e-3, hud.getName() + " scaled width");
					checkNear(hud.getHeight() * hud.scale.floatValue(), hud.getScaledHeight(), 1e-3, hud.getName() + " scaled height");
					float[] b = ed.elementBoundsGui(hud);
					checkInside(b, 0, 0, guiW, guiH, 1.5f, "HUD element " + hud.getName() + " at 1920x1080");
					float[] lb = ed.labelBoundsGui(hud);
					checkInside(lb, 0, 0, guiW, guiH, 2.0f, "HUD label " + hud.getName() + " at 1920x1080");
					float[] btn = ed.labelButtonCenterGui(hud);
					check(btn[0] >= 0 && btn[0] <= guiW && btn[1] >= 0 && btn[1] <= guiH,
							"HUD label button " + hud.getName() + " inside viewport");
					bounds.add(b);
				}
			}
			check(huds.size() == 11, "Expected 11 HUD modules, found " + huds.size());

			// Pairwise non-overlap check on default 1080p layout
			for (int i = 0; i < huds.size(); i++) {
				for (int j = i + 1; j < huds.size(); j++) {
					checkNoOverlap(bounds.get(i), bounds.get(j), 1.0f,
							"Default 1080p HUD " + huds.get(i).getName() + " vs " + huds.get(j).getName());
				}
			}
		});
		ctx.setScreen(() -> null);

		// Verify ClickGUI + SettingsPanel + HudEditor across 3 resolutions and 3 UI scales
		int[][] resolutions = {{1920, 1080}, {1280, 720}, {854, 480}};
		double[] uiScales = {0.8, 1.2, 1.6};

		for (int[] res : resolutions) {
			ctx.getInput().resizeWindow(res[0], res[1]);
			ctx.waitTicks(3);
			String resLabel = res[0] + "x" + res[1];

			// Every HUD module must remain clamped strictly inside viewport after resize
			ctx.setScreen(() -> new HudEditorScreen(null));
			ctx.waitTicks(4);
			ctx.runOnClient(mc -> {
				HudEditorScreen ed = (HudEditorScreen) mc.gui.screen();
				int guiW = mc.getWindow().getGuiScaledWidth();
				int guiH = mc.getWindow().getGuiScaledHeight();
				for (Module m : VisualClient.get().modules().getModules()) {
					if (m instanceof HudModule hud) {
						checkInside(ed.elementBoundsGui(hud), 0, 0, guiW, guiH, 1.5f,
								"HUD " + hud.getName() + " at " + resLabel);
					}
				}
			});
			ctx.setScreen(() -> null);

			for (double uiScale : uiScales) {
				String tag = resLabel + " uiScale=" + uiScale;
				ctx.runOnClient(mc -> {
					mod(ClientSettings.class).uiScale.set(uiScale);
					ClickGuiScreen.resetWindowPosition();
				});
				ctx.setScreen(ClickGuiScreen::new);
				ctx.waitTicks(4);

				ctx.runOnClient(mc -> {
					ClickGuiScreen gui = (ClickGuiScreen) mc.gui.screen();
					int guiW = mc.getWindow().getGuiScaledWidth();
					int guiH = mc.getWindow().getGuiScaledHeight();

					float[] win = gui.windowBoundsGui();
					float[] header = gui.headerBoundsGui();
					float[] dock = gui.dockBoundsGui();
					checkInside(win, 0, 0, guiW, guiH, 1.5f, "ClickGUI window (" + tag + ")");
					checkNear(958.0 / 598.0, win[2] / win[3], 0.01, "ClickGUI aspect ratio (" + tag + ")");
					checkInside(dock, 0, 0, guiW, guiH, 1.5f, "ClickGUI dock (" + tag + ")");
					checkNear(win[0] + win[2] / 2f, dock[0] + dock[2] / 2f, 1.5, "Dock horizontally centred (" + tag + ")");
					check(dock[1] < win[1] + win[3] && dock[1] + dock[3] > win[1] + win[3],
							"Dock overlaps bottom edge of ClickGUI window (" + tag + ")");

					// 4 dock buttons: strictly inside dock, equal squares, ordered L->R, non-overlapping
					float[] prevBtn = null;
					for (int i = 0; i < 4; i++) {
						float[] btn = gui.dockButtonBoundsGui(i);
						checkInside(btn, dock[0], dock[1], dock[2], dock[3], 1.0f, "Dock button " + i + " (" + tag + ")");
						checkNear(btn[2], btn[3], 0.5, "Dock button " + i + " is square (" + tag + ")");
						if (prevBtn != null) {
							check(btn[0] > prevBtn[0] + prevBtn[2], "Dock button " + i + " right of " + (i - 1) + " (" + tag + ")");
							checkNoOverlap(prevBtn, btn, 0.5f, "Dock buttons " + (i - 1) + " & " + i + " (" + tag + ")");
						}
						prevBtn = btn;
					}

					// Category tabs: inside header, ordered L->R, non-overlapping, left of search icon
					float[] search = gui.searchIconBoundsGui();
					float[] gear = gui.gearIconBoundsGui();
					float[] avatar = gui.avatarBoundsGui();
					checkInside(search, header[0], header[1], header[2], header[3], 1.5f, "Search icon (" + tag + ")");
					checkInside(gear, header[0], header[1], header[2], header[3], 1.5f, "Gear icon (" + tag + ")");
					checkInside(avatar, header[0], header[1], header[2], header[3], 1.5f, "Avatar (" + tag + ")");
					check(search[0] + search[2] <= gear[0] + 1f && gear[0] + gear[2] <= avatar[0] + 1f,
							"Header right icons ordered search < gear < avatar (" + tag + ")");

					float[] prevTab = null;
					for (Category c : Category.values()) {
						float[] tb = gui.tabBoundsGui(c);
						checkInside(tb, header[0], header[1], header[2], header[3], 1.5f, "Tab " + c + " (" + tag + ")");
						if (prevTab != null) {
							check(tb[0] > prevTab[0] + prevTab[2], "Tab " + c + " ordered L->R (" + tag + ")");
							checkNoOverlap(prevTab, tb, 0.5f, "Tabs overlap (" + tag + ")");
						}
						check(tb[0] + tb[2] < search[0], "Tab " + c + " stays left of search icon (" + tag + ")");
						prevTab = tb;
					}

					// Cards on every category tab: 2 columns, equal size, inside window X, pairwise non-overlapping
					for (Category c : Category.values()) {
						gui.openTab(c);
						List<Module> shown = gui.shownModules();
						check(!shown.isEmpty(), "Tab " + c + " has modules (" + tag + ")");
						List<float[]> cards = new ArrayList<>();
						float refW = -1, refH = -1;
						for (Module m : shown) {
							float[] cb = gui.cardBoundsGui(m);
							float[] dots = gui.cardDotsCenterGui(m);
							check(cb != null && dots != null, "Bounds for card " + m.getName());
							if (refW < 0) {
								refW = cb[2];
								refH = cb[3];
							} else {
								checkNear(refW, cb[2], 0.5, "Uniform card width (" + tag + ")");
								checkNear(refH, cb[3], 0.5, "Uniform card height (" + tag + ")");
							}
							check(cb[0] >= win[0] && cb[0] + cb[2] <= win[0] + win[2] + 0.5f,
									"Card " + m.getName() + " within window X (" + tag + ")");
							// Toggle centre and '...' centre strictly inside card with dots left of toggle
							check(cb[4] > cb[0] && cb[4] < cb[0] + cb[2] && cb[5] > cb[1] && cb[5] < cb[1] + cb[3],
									"Toggle inside card " + m.getName() + " (" + tag + ")");
							check(dots[0] > cb[0] && dots[0] < cb[4] && dots[1] > cb[1] && dots[1] < cb[1] + cb[3],
									"Dots button inside card & left of toggle for " + m.getName() + " (" + tag + ")");
							cards.add(cb);
						}
						for (int i = 0; i < cards.size(); i++) {
							for (int j = i + 1; j < cards.size(); j++) {
								checkNoOverlap(cards.get(i), cards.get(j), 0.5f,
										"Cards " + shown.get(i).getName() + " vs " + shown.get(j).getName() + " (" + tag + ")");
							}
						}
					}

					// SettingsPanel positioning & row non-overlap: left column card, right column card, ClientSettings
					gui.openTab(Category.VISUALS);
					List<Module> visMods = gui.shownModules();
					for (Module sample : List.of(visMods.get(0), visMods.get(1), mod(ClientSettings.class))) {
						gui.openSettings(sample);
						float[] pop = gui.settingsPopupBoundsGui();
						checkInside(pop, win[0], win[1], win[2], win[3], 1.5f,
								"SettingsPanel for " + sample.getName() + " (" + tag + ")");
						List<float[]> rows = gui.allSettingRowBoundsGui();
						check(!rows.isEmpty(), "SettingsPanel has rows for " + sample.getName());
						for (int i = 0; i < rows.size(); i++) {
							float[] r = rows.get(i);
							check(r[2] > 0 && r[3] > 0, "Positive row size in " + sample.getName());
							check(r[0] >= pop[0] - 0.5f && r[0] + r[2] <= pop[0] + pop[2] + 0.5f,
									"Setting row " + i + " fits horizontally in popup (" + sample.getName() + ", " + tag + ")");
							if (i > 0) {
								float[] prev = rows.get(i - 1);
								check(r[1] >= prev[1] + prev[3] - 0.5f,
										"Setting rows " + (i - 1) + " & " + i + " must not overlap vertically (" + sample.getName() + ")");
							}
						}
					}
				});
				ctx.setScreen(() -> null);
			}
		}

		// Restore 1080p & default UI scale
		ctx.getInput().resizeWindow(1920, 1080);
		ctx.runOnClient(mc -> {
			mod(ClientSettings.class).uiScale.set(1.2);
			ClickGuiScreen.resetWindowPosition();
		});
	}
}
