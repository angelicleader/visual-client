package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.world.level.biome.Biome;

/** Client-side time of day and weather look. Only what you see changes; the server's time and weather stay. */
public class Atmosphere extends Module {
	public final ModeSetting timeMode = add(new ModeSetting("Time Mode", "Fixed", "Server", "Fixed", "Cycle"));
	public final NumberSetting time = add(new NumberSetting("Time", 6000, 0, 23900, 100).visibleWhen(() -> !timeMode.is("Server")));
	public final NumberSetting cycleSpeed = add(new NumberSetting("Cycle Speed", 10, 1, 100, 1, "x").visibleWhen(() -> timeMode.is("Cycle")));
	public final ModeSetting weather = add(new ModeSetting("Weather", "Clear", "Server", "Clear", "Rain", "Thunder", "Snow"));
	public final NumberSetting intensity = add(new NumberSetting("Intensity", 100, 10, 100, 5, "%")
			.visibleWhen(() -> !weather.is("Server") && !weather.is("Clear")));

	private long elapsed;

	public Atmosphere() {
		super("Atmosphere", "Client-side time of day and weather", Category.VISUALS);
		setDescriptionRu("Время суток и погода только на вашей стороне");
		setNameRu("Атмосфера");
	}

	@Override
	public void onTick() {
		elapsed++;
	}

	/** Mapped clock ticks, or {@code real} when the time is left to the server. */
	public long mapClock(long real) {
		return switch (timeMode.get()) {
			case "Fixed" -> AtmosphereMath.fixedTime(real, time.intValue());
			case "Cycle" -> AtmosphereMath.cycleTime(real, time.intValue(), elapsed, cycleSpeed.get());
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
			case "Thunder" -> intensity.floatValue() / 100f;
			case "Clear", "Rain", "Snow" -> 0f;
			default -> -1f;
		};
	}

	public Biome.Precipitation precipitation(Biome.Precipitation original) {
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
