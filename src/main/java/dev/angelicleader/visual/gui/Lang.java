package dev.angelicleader.visual.gui;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;

import java.util.Map;

/** Interface language (Russian by default, English available in Client settings). */
public final class Lang {
	private static final Map<String, String> RU = Map.ofEntries(
			Map.entry("Visuals", "Визуал"),
			Map.entry("HUD", "HUD"),
			Map.entry("Utilities", "Настройки"),
			Map.entry("Search...", "Поиск..."),
			Map.entry("Nothing found", "Ничего не найдено"),
			Map.entry("Settings", "Настройки"),
			Map.entry("Client Settings", "Настройки клиента"),
			Map.entry("Enabled", "Включён"),
			Map.entry("Disabled", "Выключен"),
			Map.entry("Potions", "Эффекты"),
			Map.entry("Hotkeys", "Горячие клавиши"),
			Map.entry("Press a key...", "Нажмите клавишу..."),
			Map.entry("None", "Нет"),
			Map.entry("Config", "Конфиг"),
			Map.entry("Saved", "Сохранён"),
			Map.entry("Drag to move  •  Right click: settings  •  Alt: no snap  •  Esc: back",
					"Перетаскивайте  •  ПКМ: настройки  •  Alt: без привязки  •  Esc: назад"),
			// setting labels
			Map.entry("Accent Color", "Accent Color"),
			Map.entry("UI Scale", "UI Scale"),
			Map.entry("Menu Blur", "Размытие в меню"),
			Map.entry("Panel Opacity", "Непрозрачность"),
			Map.entry("Toggle Notifications", "Уведомления о модулях"),
			Map.entry("Language", "Language"),
			Map.entry("Prefer Vulkan", "Предпочитать Vulkan"),
			Map.entry("Scale", "Масштаб"),
			Map.entry("Bind", "Клавиша"),
			Map.entry("Armor", "Броня"),
			Map.entry("Damage Trail", "След урона"),
			Map.entry("Linger", "Время показа"),
			Map.entry("Hide Vanilla", "Скрыть ванильные"),
			Map.entry("Nickname", "Ник"),
			Map.entry("Ping", "Пинг"),
			Map.entry("Nether Coords", "Координаты Незера"),
			Map.entry("Length", "Длина"),
			Map.entry("Gap", "Зазор"),
			Map.entry("Thickness", "Толщина"),
			Map.entry("Dot", "Точка"),
			Map.entry("Color", "Цвет"),
			Map.entry("Alias", "Псевдоним"),
			Map.entry("Show Empty", "Показывать пустой"),
			Map.entry("Client Color", "Client Color"),
			Map.entry("Items & Armor", "Предметы и броня"),
			Map.entry("Use Progress", "Прогресс использования"),
			Map.entry("Target Lifetime", "Время жизни таргета"),
			Map.entry("Hide Empty", "Скрывать пустой")
	);

	private static final Map<String, String[]> CAPTIONS = Map.of(
			"UI Scale", new String[]{"Change the client interface scale.", "Измените масштаб интерфейса клиента."},
			"Panel Opacity", new String[]{"Background opacity of windows.", "Непрозрачность фона окон."}
	);

	/** Grey caption under a slider, or null. */
	public static String caption(String settingName) {
		String[] c = CAPTIONS.get(settingName);
		return c == null ? null : russian() ? c[1] : c[0];
	}

	private Lang() {
	}

	public static boolean russian() {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return true;
		}
		ClientSettings cs = vc.modules().get(ClientSettings.class);
		return cs == null || cs.language.is("Русский");
	}

	public static String t(String english) {
		if (!russian()) {
			return english;
		}
		return RU.getOrDefault(english, english);
	}

	/** Tab names stay in English, exactly as in the reference ClickGUI. */
	public static String tab(Category c) {
		return c.displayName();
	}

	/** Module names stay as in the reference (English); descriptions are translated. */
	public static String description(Module m) {
		return russian() && m.getDescriptionRu() != null ? m.getDescriptionRu() : m.getDescription();
	}
}
