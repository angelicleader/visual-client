package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.biome.Biome;

/** Client-side time of day and weather look. Only what you see changes; the server's time and weather stay. */
public class Atmosphere extends Module {
	public final ModeSetting timeMode = add(new ModeSetting("Time Mode", "Fixed", "Server", "Fixed", "Cycle"));
	public final ModeSetting timePreset = add(new ModeSetting("Time Preset", "Custom", "Custom", "Dawn", "Noon", "Sunset", "Midnight")
			.visibleWhen(() -> timeMode.is("Fixed")));
	public final NumberSetting time = add(new NumberSetting("Time", 6000, 0, 23900, 100)
			.visibleWhen(() -> timeMode.is("Cycle") || (timeMode.is("Fixed") && timePreset.is("Custom"))));
	public final NumberSetting cycleSpeed = add(new NumberSetting("Cycle Speed", 10, 1, 100, 1, "x")
			.visibleWhen(() -> timeMode.is("Cycle")));
	public final BoolSetting reverseCycle = add(new BoolSetting("Reverse Cycle", false)
			.visibleWhen(() -> timeMode.is("Cycle")));
	public final BoolSetting pauseCycleInGui = add(new BoolSetting("Pause in Menu", false)
			.visibleWhen(() -> timeMode.is("Cycle")));
	public final BoolSetting lockMoonPhase = add(new BoolSetting("Lock Moon Phase", false)
			.visibleWhen(() -> !timeMode.is("Server")));
	public final NumberSetting moonPhase = add(new NumberSetting("Moon Phase", 0, 0, 7, 1)
			.visibleWhen(() -> !timeMode.is("Server") && lockMoonPhase.isEnabled()));
	public final ModeSetting weather = add(new ModeSetting("Weather", "Clear", "Server", "Clear", "Rain", "Thunder", "Snow"));
	public final NumberSetting intensity = add(new NumberSetting("Intensity", 100, 10, 100, 5, "%")
			.visibleWhen(() -> !weather.is("Server") && !weather.is("Clear")));
	public final NumberSetting thunderStrength = add(new NumberSetting("Thunder Strength", 100, 0, 100, 5, "%")
			.visibleWhen(() -> weather.is("Thunder")));
	public final BoolSetting forceDryBiomes = add(new BoolSetting("Force Dry Biomes", true)
			.visibleWhen(() -> weather.is("Rain") || weather.is("Thunder") || weather.is("Snow")));

	private long elapsed;

	public Atmosphere() {
		super("Atmosphere", "Client-side time of day and weather", Category.VISUALS);
	}

	@Override
	public void onTick() {
		if (pauseCycleInGui.isEnabled()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc != null && mc.gui != null && mc.gui.screen() != null) {
				return;
			}
		}
		elapsed++;
	}

	/** Resolves the fixed time of day taking preset overrides into account. */
	public long resolvedFixedTime() {
		return switch (timePreset.get()) {
			case "Dawn" -> 23000L;
			case "Noon" -> 6000L;
			case "Sunset" -> 12500L;
			case "Midnight" -> 18000L;
			default -> time.intValue();
		};
	}

	/** Mapped clock ticks, or {@code real} when the time is left to the server. */
	public long mapClock(long real) {
		long baseReal = lockMoonPhase.isEnabled() ? moonPhase.intValue() * AtmosphereMath.DAY : real;
		return switch (timeMode.get()) {
			case "Fixed" -> AtmosphereMath.fixedTime(baseReal, resolvedFixedTime());
			case "Cycle" -> {
				double spd = reverseCycle.isEnabled() ? -cycleSpeed.get() : cycleSpeed.get();
				yield AtmosphereMath.cycleTime(baseReal, time.intValue(), elapsed, spd);
			}
			default -> real;
		};
	}

	/** Rain level override, or a negative value to keep the server's. */
	public float rainLevel() {
		return switch (weather.get()) {
			case "Clear" -> 0f;
			case "Rain", "Thunder", "Snow" -> intensity.floatValue() / 100f;
			default -> -1f;
		};
	}

	/** Thunder level override (multiplied by rain level in vanilla), or negative to keep. */
	public float thunderLevel() {
		return switch (weather.get()) {
			case "Thunder" -> thunderStrength.floatValue() / 100f;
			case "Clear", "Rain", "Snow" -> 0f;
			default -> -1f;
		};
	}

	public Biome.Precipitation precipitation(Biome.Precipitation original) {
		if (!forceDryBiomes.isEnabled() && original == Biome.Precipitation.NONE) {
			return Biome.Precipitation.NONE;
		}
		return switch (weather.get()) {
			case "Rain", "Thunder" -> Biome.Precipitation.RAIN;
			case "Snow" -> Biome.Precipitation.SNOW;
			default -> original;
		};
	}

	@Override
	protected void onEnable() {
		elapsed = 0;
	}
}
