package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.visuals.DeathMarker;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.util.Locale;

/** Dynamically formats the Minecraft GLFW window title and cleanly restores the vanilla title on disable. */
public class WindowTitle extends Module {
	public static final String DEFAULT_PREFIX = "Visual Client 26.3";

	public final ModeSetting customPrefix = add(new ModeSetting("Custom Prefix", DEFAULT_PREFIX,
			DEFAULT_PREFIX, "Visual Client", "Minecraft 26.3", "Visual"));
	public final ModeSetting separator = add(new ModeSetting("Separator", "Pipe ( | )",
			"Pipe ( | )", "Dash ( - )", "Bullet ( • )", "Slash ( / )"));
	public final BoolSetting showFps = add(new BoolSetting("Show FPS", true));
	public final BoolSetting showPlayer = add(new BoolSetting("Show Player Name", true));
	public final BoolSetting showWorld = add(new BoolSetting("Show World/Server", true));
	public final BoolSetting showCoords = add(new BoolSetting("Show Coordinates", false));
	public final BoolSetting showDimension = add(new BoolSetting("Show Dimension", false));
	public final BoolSetting showActiveModules = add(new BoolSetting("Show Active Modules", false));
	public final BoolSetting showGameMode = add(new BoolSetting("Show Game Mode", false));
	public final NumberSetting refreshInterval = add(new NumberSetting("Refresh Rate", 0.5, 0.2, 5.0, 0.1, "s"));

	private String customPrefixOverride;
	private String lastAppliedTitle;
	private int tickCounter;

	public WindowTitle() {
		super("Custom Title", "Customizes the Minecraft window title with FPS, player, and world info", Category.UTILITIES);
	}

	/** Optional programmatic prefix override; pass null to use the configured {@link #customPrefix} preset. */
	public void setCustomPrefixOverride(String override) {
		this.customPrefixOverride = override;
		this.tickCounter = 0;
	}

	public String effectivePrefix() {
		return customPrefixOverride != null ? customPrefixOverride : customPrefix.get();
	}

	public String resolvedSeparator() {
		return switch (separator.get()) {
			case "Dash ( - )" -> " - ";
			case "Bullet ( • )" -> " • ";
			case "Slash ( / )" -> " / ";
			default -> " | ";
		};
	}

	@Override
	protected void onEnable() {
		lastAppliedTitle = null;
		tickCounter = 0;
		applyNow();
	}

	@Override
	public void onTick() {
		int period = Math.max(4, (int) Math.round(refreshInterval.get() * 20.0));
		if (tickCounter++ % period != 0) {
			return;
		}
		applyNow();
	}

	private void applyNow() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getWindow() == null) {
			return;
		}
		String playerName = resolvePlayerName(mc);
		String worldName = resolveWorldOrServer(mc);
		String coords = mc.player != null
				? "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()
				: null;
		String dim = mc.level != null
				? DeathMarker.dimensionLabel(mc.level.dimension().identifier().toString())
				: null;
		int activeCount = 0;
		VisualClient vc = VisualClient.get();
		if (vc != null) {
			for (Module m : vc.modules().getModules()) {
				if (m.isEnabled() && m.isVisibleInArrayList()) {
					activeCount++;
				}
			}
		}
		String gameMode = mc.gameMode != null && mc.gameMode.getPlayerMode() != null
				? formatGameMode(mc.gameMode.getPlayerMode().getName())
				: null;

		String title = formatExtendedTitle(
				effectivePrefix(),
				resolvedSeparator(),
				showFps.isEnabled(), mc.getFps(),
				showPlayer.isEnabled(), playerName,
				showWorld.isEnabled(), worldName,
				showCoords.isEnabled(), coords,
				showDimension.isEnabled(), dim,
				showActiveModules.isEnabled(), activeCount,
				showGameMode.isEnabled(), gameMode);
		if (!title.equals(lastAppliedTitle)) {
			mc.getWindow().setTitle(title);
			lastAppliedTitle = title;
		}
	}

	private static String formatGameMode(String name) {
		if (name == null || name.isBlank()) {
			return null;
		}
		String lower = name.toLowerCase(Locale.ROOT);
		return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
	}

	private static String resolvePlayerName(Minecraft mc) {
		String raw = mc.player != null
				? mc.player.getName().getString()
				: (mc.getUser() != null ? mc.getUser().getName() : "");
		VisualClient vc = VisualClient.get();
		if (vc != null) {
			NameProtect np = vc.modules().get(NameProtect.class);
			if (np != null && np.isEnabled()) {
				return np.applyTitle(raw);
			}
		}
		return raw;
	}

	private static String resolveWorldOrServer(Minecraft mc) {
		ServerData server = mc.getCurrentServer();
		if (server != null) {
			if (server.ip != null && !server.ip.isBlank()) {
				return server.ip;
			}
			if (server.name != null && !server.name.isBlank()) {
				return server.name;
			}
			return "Multiplayer";
		}
		if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
			String levelName = mc.getSingleplayerServer().getWorldData().getLevelName();
			if (levelName != null && !levelName.isBlank()) {
				return levelName;
			}
			return "Singleplayer";
		}
		if (mc.level != null) {
			return "Singleplayer";
		}
		return "Main Menu";
	}

	/** Pure helper: joins enabled title segments cleanly with " | ". */
	public static String formatTitle(
			String prefix,
			boolean showFps, int fps,
			boolean showPlayer, String playerName,
			boolean showWorld, String worldOrServer) {
		return formatExtendedTitle(prefix, " | ", showFps, fps, showPlayer, playerName, showWorld, worldOrServer,
				false, null, false, null, false, 0, false, null);
	}

	/** Pure helper: joins enabled title segments with a configurable separator and optional coords/dimension/modules/mode. */
	public static String formatExtendedTitle(
			String prefix,
			String separator,
			boolean showFps, int fps,
			boolean showPlayer, String playerName,
			boolean showWorld, String worldOrServer,
			boolean showCoords, String coords,
			boolean showDimension, String dimension,
			boolean showModules, int activeModules,
			boolean showMode, String gameMode) {
		String sep = (separator == null || separator.isEmpty()) ? " | " : separator;
		StringBuilder sb = new StringBuilder();
		if (prefix != null && !prefix.isBlank()) {
			sb.append(prefix.trim());
		}
		if (showFps) {
			appendSegment(sb, sep, Math.max(0, fps) + " FPS");
		}
		if (showPlayer && playerName != null && !playerName.isBlank()) {
			appendSegment(sb, sep, playerName.trim());
		}
		if (showWorld && worldOrServer != null && !worldOrServer.isBlank()) {
			appendSegment(sb, sep, worldOrServer.trim());
		}
		if (showCoords && coords != null && !coords.isBlank()) {
			appendSegment(sb, sep, coords.trim());
		}
		if (showDimension && dimension != null && !dimension.isBlank()) {
			appendSegment(sb, sep, dimension.trim());
		}
		if (showModules) {
			appendSegment(sb, sep, Math.max(0, activeModules) + " Modules");
		}
		if (showMode && gameMode != null && !gameMode.isBlank()) {
			appendSegment(sb, sep, gameMode.trim());
		}
		return sb.isEmpty() ? "Minecraft 26.3" : sb.toString();
	}

	private static void appendSegment(StringBuilder sb, String sep, String part) {
		if (!sb.isEmpty()) {
			sb.append(sep);
		}
		sb.append(part);
	}

	@Override
	protected void onDisable() {
		lastAppliedTitle = null;
		tickCounter = 0;
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.getWindow() != null) {
			mc.updateTitle();
		}
	}
}
