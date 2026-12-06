package dev.angelicleader.visual.gui;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;

import java.util.HashMap;
import java.util.Map;

/**
 * Interface language. Russian by default; English is selectable in the client settings. Every visible string goes
 * through here (tabs, module names, setting labels, captions, HUD headers), so the interface is in one language.
 */
public final class Lang {
	private static final Map<String, String> RU = new HashMap<>();

	static {
		String[][] pairs = {
				// chrome
				{"Search...", "Поиск..."}, {"Nothing found", "Ничего не найдено"}, {"Settings", "Настройки"},
				{"Client Settings", "Настройки клиента"}, {"Enabled", "Включён"}, {"Disabled", "Выключен"},
				{"Press a key...", "Нажмите клавишу..."}, {"None", "Нет"}, {"Config", "Конфиг"}, {"Saved", "Сохранён"},
				{"Hold ALT for free movement", "Удерживайте ALT для свободного перемещения"},
				{"Grid", "Сетка"}, {"Free", "Свободное"}, {"Module enabled", "Модуль включён"},
				{"Module disabled", "Модуль выключен"}, {"Settings of", "Настройки"},
				// HUD headers
				{"Potions", "Эффекты"}, {"Hotkeys", "Горячие клавиши"}, {"Cooldowns", "Перезарядка"},
				{"Inventory", "Инвентарь"}, {"Notifications", "Уведомления"}, {"Keystrokes", "Клавиши"},
				// setting labels
				{"Language", "Язык"}, {"UI Scale", "Масштаб интерфейса"}, {"Accent Color", "Акцентный цвет"},
				{"Client Color", "Цвет клиента"}, {"Menu Blur", "Размытие в меню"}, {"HUD Blur", "Размытие элементов"},
				{"Panel Opacity", "Непрозрачность"}, {"Toggle Notifications", "Уведомления о модулях"},
				{"Prefer Vulkan", "Предпочитать Vulkan"}, {"Scale", "Масштаб"}, {"Bind", "Клавиша"},
				{"Armor", "Броня"}, {"Linger", "Время показа"}, {"Hide Vanilla", "Скрыть ванильные"},
				{"Nickname", "Ник"}, {"Ping", "Пинг"}, {"FPS", "FPS"}, {"Nether Coords", "Координаты Незера"},
				{"Length", "Длина"}, {"Gap", "Зазор"}, {"Thickness", "Толщина"}, {"Dot", "Точка"}, {"Color", "Цвет"},
				{"Alias", "Псевдоним"}, {"Background Blur", "Размытие фона"}, {"Items & Armor", "Предметы и броня"},
				{"Use Progress", "Прогресс использования"}, {"Target Lifetime", "Время жизни таргета"},
				{"Mouse Buttons", "Кнопки мыши"}, {"CPS", "CPS"}, {"Space", "Пробел"}, {"Durability", "Прочность"},
				{"Show Head", "Показывать голову"}, {"Direction", "Направление"},
				// v0.2 visual modules
				{"Advancements", "Достижения"}, {"Animation Speed", "Скорость анимации"}, {"Bad Effects", "Плохие эффекты"}, {"Blue Fire", "Синий огонь"}, {"Chop", "Рубящий"}, {"Clear", "Ясно"}, {"Custom Color", "Свой цвет"}, {"Custom", "Свой"}, {"Cycle Speed", "Скорость цикла"}, {"Cycle", "Цикл"}, {"Distance", "Дальность"}, {"End", "Конец"}, {"Fill Color", "Цвет заливки"}, {"Fill Opacity", "Прозрачность заливки"}, {"Fill", "Заливка"}, {"Fire Offset", "Смещение огня"}, {"Fire Overlay", "Огонь на экране"}, {"First Color", "Первый цвет"}, {"First Person", "От первого лица"}, {"Fixed", "Фиксированное"}, {"Hand Bob", "Покачивание руки"}, {"Hand Inertia", "Инерция руки"}, {"Height", "Высота"}, {"Hide Chunk Edge", "Скрыть край чанков"}, {"Hide Overlay", "Скрыть оверлей"}, {"History", "История"}, {"Hurt Cam", "Тряска при уроне"}, {"In-Wall Overlay", "Оверлей в блоке"}, {"Intensity", "Интенсивность"}, {"Lava", "Лава"}, {"Line Width", "Толщина линии"}, {"Low", "Низкий"}, {"Lower Sensitivity", "Снижать чувствительность"}, {"Mirror Off Hand", "Зеркалить левую руку"}, {"Mode", "Режим"}, {"Off", "Выкл"}, {"Opacity", "Непрозрачность"}, {"Outline Color", "Цвет обводки"}, {"Outline", "Обводка"}, {"Powder Snow", "Рыхлый снег"}, {"Preset", "Пресет"}, {"Pumpkin", "Тыква"}, {"Radius", "Радиус"}, {"Rain", "Дождь"}, {"Ratio", "Соотношение"}, {"Recipes", "Рецепты"}, {"Scroll Adjust", "Колесо меняет зум"}, {"Second Color", "Второй цвет"}, {"Server", "Сервер"}, {"Smooth", "Плавный"}, {"Snow", "Снег"}, {"Speed", "Скорость"}, {"Spin", "Вращение"}, {"Start", "Начало"}, {"Strength", "Сила"}, {"Style", "Стиль"}, {"System", "Системные"}, {"Thunder", "Гроза"}, {"Time Format", "Формат времени"}, {"Time Mode", "Режим времени"}, {"Time", "Время"}, {"Timestamps", "Время сообщений"}, {"Totem Animation", "Анимация тотема"}, {"Tutorial", "Подсказки"}, {"Unfocused FPS", "FPS вне фокуса"}, {"Vanilla", "Ванильный"}, {"Vignette", "Виньетка"}, {"Visibility", "Видимость"}, {"Water Overlay", "Оверлей воды"}, {"Water", "Вода"}, {"Weather", "Погода"}, {"Zoom Key", "Клавиша зума"}, {"Free Look Key", "Клавиша обзора"}, {"Third Person", "Вид от третьего лица"}, {"Zoom", "Приближение"},
				// modes
				{"Russian", "Русский"}, {"You", "Вы"}, {"Player", "Игрок"}, {"Hidden", "Скрыт"},
		};
		for (String[] p : pairs) {
			RU.put(p[0], p[1]);
		}
	}

	private static final Map<String, String[]> CAPTIONS = Map.of(
			"UI Scale", new String[]{"Change the client interface scale.", "Измените масштаб интерфейса клиента."},
			"Accent Color", new String[]{"Pick the main accent colour of the interface.", "Выберите основной акцентный цвет интерфейса."},
			"Client Color", new String[]{"Pick the colour of client elements and visual effects.", "Выберите цвет элементов и визуальных эффектов клиента."},
			"HUD Blur", new String[]{"Blurs the frame under menu windows and HUD elements - each can be turned off separately.",
					"Размытие кадра под окнами меню и под элементами HUD - их можно выключить по отдельности."},
			"Panel Opacity", new String[]{"Background opacity of windows.", "Непрозрачность фона окон."}
	);

	private Lang() {
	}

	/** Grey caption under a setting, or null. */
	public static String caption(String settingName) {
		String[] c = CAPTIONS.get(settingName);
		return c == null ? null : russian() ? c[1] : c[0];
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

	public static String tab(Category c) {
		return russian() ? c.displayNameRu() : c.displayName();
	}

	/** Module name in the interface language. */
	public static String name(Module m) {
		return russian() && m.getNameRu() != null ? m.getNameRu() : m.getName();
	}

	/** Title of a module's settings popup. */
	public static String settingsTitle(Module m) {
		return russian() ? "Настройки: " + name(m) : m.getName() + " Settings";
	}

	public static String description(Module m) {
		return russian() && m.getDescriptionRu() != null ? m.getDescriptionRu() : m.getDescription();
	}

	/** Labels of mode values ("Русский" stays as it is: language names are shown in their own language). */
	public static String mode(String value) {
		return russian() ? RU.getOrDefault(value, value) : value;
	}
}
