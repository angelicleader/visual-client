package dev.angelicleader.visual.modules.client;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.ModeSetting;

/** Hides your real nickname in the client's own HUD (handy for recording). */
public class NameProtect extends Module {
	public final ModeSetting alias = add(new ModeSetting("Alias", "You", "You", "Player", "Hidden"));

	public NameProtect() {
		super("Name Protect", "Hides your nickname in the client HUD", Category.UTILITIES);
		setDescriptionRu("Скрывает ваш ник в HUD клиента");
		setNameRu("Скрытие ника");
	}

	public String apply(String name) {
		return isEnabled() ? alias.get() : name;
	}
}
