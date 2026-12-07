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
 * Mutes or attenuates noisy ambient, mechanical and mob sounds client-side with per-category toggles and volume controls.
 */
public class SoundMuffler extends Module {
	public final NumberSetting volume = add(new NumberSetting("Volume", 0, 0, 100, 5, "%"));
	public final NumberSetting globalScale = add(new NumberSetting("Global Scale", 100, 0, 100, 5, "%"));
	public final BoolSetting weather = add(new BoolSetting("Weather / Rain", true));
	public final BoolSetting thunder = add(new BoolSetting("Thunder", true));
	public final BoolSetting netherPortal = add(new BoolSetting("Nether Portal", true));
	public final BoolSetting beacon = add(new BoolSetting("Beacon", true));
	public final BoolSetting elytraWind = add(new BoolSetting("Elytra Wind", true));
	public final BoolSetting explosions = add(new BoolSetting("Explosions", false));
	public final BoolSetting villagers = add(new BoolSetting("Villagers", true));
	public final BoolSetting endermen = add(new BoolSetting("Endermen", true));
	public final BoolSetting fireLava = add(new BoolSetting("Fire / Lava", false));
	public final BoolSetting waterSplash = add(new BoolSetting("Water / Splash", false));
	public final BoolSetting chestsDoors = add(new BoolSetting("Chests / Doors", false));
	public final BoolSetting footsteps = add(new BoolSetting("Footsteps", false));
	public final BoolSetting minecarts = add(new BoolSetting("Minecarts", false));
	public final BoolSetting pistonsAnvils = add(new BoolSetting("Pistons / Anvils", false));
	public final BoolSetting farmAnimals = add(new BoolSetting("Farm Animals", false));

	public SoundMuffler() {
		super("Sound Muffler", "Mute or quiet noisy ambient and mob sounds", Category.UTILITIES);
	}

	/** Returns the volume multiplier (0..1) to apply to {@code sound}, or globalScale when not filtered. */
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
		float global = Math.max(0.0f, Math.min(1.0f, globalScale.floatValue() / 100.0f));
		if (!matches(soundPath, isWeatherSource)) {
			return global;
		}
		float muffled = Math.max(0.0f, Math.min(1.0f, volume.floatValue() / 100.0f));
		return muffled * global;
	}

	/** Returns true if the given sound path / source is targeted by any enabled muffler category. */
	public boolean matches(String soundPath, boolean isWeatherSource) {
		String p = soundPath == null ? "" : soundPath.toLowerCase(Locale.ROOT);
		if (weather.isEnabled() && (isWeatherSource || p.contains("weather.rain"))) {
			return true;
		}
		if (thunder.isEnabled() && p.contains("entity.lightning_bolt")) {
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
		if (fireLava.isEnabled() && (p.contains("block.fire") || p.contains("block.lava") || p.contains("block.campfire") || p.contains("generic.burn"))) {
			return true;
		}
		if (waterSplash.isEnabled() && (p.contains("block.water") || p.contains(".splash") || p.contains(".swim") || p.contains("ambient.underwater"))) {
			return true;
		}
		if (chestsDoors.isEnabled() && (p.contains("block.chest") || p.contains("block.ender_chest") || p.contains("block.barrel")
				|| p.contains("door.open") || p.contains("door.close") || p.contains("trapdoor") || p.contains("fence_gate"))) {
			return true;
		}
		if (footsteps.isEnabled() && p.endsWith(".step")) {
			return true;
		}
		if (minecarts.isEnabled() && p.contains("entity.minecart")) {
			return true;
		}
		if (pistonsAnvils.isEnabled() && (p.contains("block.piston") || p.contains("block.anvil")
				|| p.contains("block.dispenser") || p.contains("block.comparator") || p.contains("block.lever"))) {
			return true;
		}
		if (farmAnimals.isEnabled() && (p.contains("entity.cow") || p.contains("entity.pig")
				|| p.contains("entity.sheep") || p.contains("entity.chicken"))) {
			return true;
		}
		return false;
	}
}
