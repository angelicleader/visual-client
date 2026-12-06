package dev.angelicleader.visual.setting;

import com.google.gson.JsonElement;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A single configurable value of a module. Settings are plain Java (no Minecraft classes) so they can be unit-tested
 * and serialised to JSON by {@link dev.angelicleader.visual.config.ConfigManager}.
 */
public abstract class Setting<T> {
	private final String name;
	private final T defaultValue;
	protected T value;
	private BooleanSupplier visibility = () -> true;
	private Consumer<T> listener = v -> { };

	protected Setting(String name, T defaultValue) {
		this.name = Objects.requireNonNull(name, "name");
		this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
		this.value = defaultValue;
	}

	public String getName() {
		return name;
	}

	public T get() {
		return value;
	}

	public T getDefault() {
		return defaultValue;
	}

	public void set(T newValue) {
		T sanitized = sanitize(Objects.requireNonNull(newValue, "value"));
		if (!sanitized.equals(value)) {
			value = sanitized;
			listener.accept(sanitized);
		}
	}

	public void reset() {
		set(defaultValue);
	}

	/** Clamp/validate an incoming value. */
	protected T sanitize(T raw) {
		return raw;
	}

	public boolean isVisible() {
		return visibility.getAsBoolean();
	}

	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S visibleWhen(BooleanSupplier supplier) {
		this.visibility = Objects.requireNonNull(supplier);
		return (S) this;
	}

	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S onChange(Consumer<T> consumer) {
		this.listener = Objects.requireNonNull(consumer);
		return (S) this;
	}

	public abstract JsonElement toJson();

	/** Reads a value from JSON. Invalid input keeps the current value and returns false. */
	public abstract boolean fromJson(JsonElement element);
}
