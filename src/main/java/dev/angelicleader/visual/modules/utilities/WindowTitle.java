package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Dynamically formats the Minecraft GLFW window title and cleanly restores the vanilla title on disable. */
public class WindowTitle extends Module {
	public static final String DEFAULT_PREFIX = "Visual Client 26.3";

	public final ModeSetting customPrefix = add(new ModeSetting("Custom Prefix", DEFAULT_PREFIX,
			DEFAULT_PREFIX, "Visual Client", "Minecraft 26.3", "Visual"));
	public final BoolSetting showFps = add(new BoolSetting("Show FPS", true));
	public final BoolSetting showPlayer = add(new BoolSetting("Show Player Name", true));
	public final BoolSetting showWorld = add(new BoolSetting("Show World/Server", true));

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

	@Override
	protected void onEnable() {
		lastAppliedTitle = null;
		tickCounter = 0;
		applyNow();
	}

	@Override
	public void onTick() {
		if (tickCounter++ % 10 != 0) {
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
		String title = formatTitle(
				effectivePrefix(),
				showFps.isEnabled(), mc.getFps(),
				showPlayer.isEnabled(), playerName,
				showWorld.isEnabled(), worldName);
		if (!title.equals(lastAppliedTitle)) {
			mc.getWindow().setTitle(title);
			lastAppliedTitle = title;
		}
	}

	private static String resolvePlayerName(Minecraft mc) {
		String raw = mc.player != null
				? mc.player.getName().getString()
				: (mc.getUser() != null ? mc.getUser().getName() : "");
		VisualClient vc = VisualClient.get();
		if (vc != null) {
			NameProtect np = vc.modules().get(NameProtect.class);
			if (np != null && np.isEnabled()) {
				return np.apply(raw);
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
		StringBuilder sb = new StringBuilder();
		if (prefix != null && !prefix.isBlank()) {
			sb.append(prefix.trim());
		}
		if (showFps) {
			appendSegment(sb, Math.max(0, fps) + " FPS");
		}
		if (showPlayer && playerName != null && !playerName.isBlank()) {
			appendSegment(sb, playerName.trim());
		}
		if (showWorld && worldOrServer != null && !worldOrServer.isBlank()) {
			appendSegment(sb, worldOrServer.trim());
		}
		return sb.isEmpty() ? "Minecraft 26.3" : sb.toString();
	}

	private static void appendSegment(StringBuilder sb, String part) {
		if (!sb.isEmpty()) {
			sb.append(" | ");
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
