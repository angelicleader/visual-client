package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;

/**
 * Mutes or attenuates noisy ambient and mob sounds client-side with per-category toggles and a volume slider.
 */
public class SoundMuffler extends Module {
	public final NumberSetting volume = add(new NumberSetting("Volume", 0, 0, 100, 5, "%"));
	public final BoolSetting weather = add(new BoolSetting("Weather / Rain", true));
	public final BoolSetting netherPortal = add(new BoolSetting("Nether Portal", true));
	public final BoolSetting beacon = add(new BoolSetting("Beacon", true));
	public final BoolSetting elytraWind = add(new BoolSetting("Elytra Wind", true));
	public final BoolSetting explosions = add(new BoolSetting("Explosions", false));
	public final BoolSetting villagers = add(new BoolSetting("Villagers", true));
	public final BoolSetting endermen = add(new BoolSetting("Endermen", true));

	public SoundMuffler() {
		super("Sound Muffler", "Mute or quiet noisy ambient and mob sounds", Category.UTILITIES);
	}

	/** Returns the volume multiplier (0..1) to apply to {@code sound}, or 1.0 when not filtered. */
	public float volumeMultiplier(SoundInstance sound) {
		if (sound == null) {
			return 1.0f;
		}
		Identifier id = sound.getIdentifier();
		String path = id != null ? id.getPath() : "";
		boolean isWeather = sound.getSource() == SoundSource.WEATHER;
		return volumeMultiplier(path, isWeather);
	}

	/** Pure-Java volume multiplier calculation for unit tests and mixin hooks. */
	public float volumeMultiplier(String soundPath, boolean isWeatherSource) {
		if (!matches(soundPath, isWeatherSource)) {
			return 1.0f;
		}
		return Math.max(0.0f, Math.min(1.0f, volume.floatValue() / 100.0f));
	}

	/** Returns true if the given sound path / source is targeted by any enabled muffler category. */
	public boolean matches(String soundPath, boolean isWeatherSource) {
		String p = soundPath == null ? "" : soundPath.toLowerCase(Locale.ROOT);
		if (weather.isEnabled() && (isWeatherSource || p.contains("weather.rain") || p.contains("entity.lightning_bolt"))) {
			return true;
		}
		if (netherPortal.isEnabled() && p.contains("block.portal")) {
			return true;
		}
		if (beacon.isEnabled() && p.contains("block.beacon")) {
			return true;
		}
		if (elytraWind.isEnabled() && p.contains("item.elytra.flying")) {
			return true;
		}
		if (explosions.isEnabled() && (p.contains("explode") || p.contains("wind_burst") || p.contains("respawn_anchor.deplete"))) {
			return true;
		}
		if (villagers.isEnabled() && (p.contains("entity.villager") || p.contains("entity.wandering_trader"))) {
			return true;
		}
		if (endermen.isEnabled() && p.contains("entity.enderman")) {
			return true;
		}
		return false;
	}
}
