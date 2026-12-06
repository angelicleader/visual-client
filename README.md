# Visual Client (Fabric, Minecraft 26.3)

Visual-only client mod: ClickGUI on **Right Shift**, draggable HUD (Target HUD, Potions, Hotkeys, Watermark,
Notifications, ArrayList, Coordinates, FPS, Armor HUD), a custom crosshair, and its own UI shaders (SDF rounded
rectangles, outlines, soft shadows) that run on Minecraft's **Vulkan** backend and on OpenGL.
No combat features (no KillAura / aim / velocity and the like), no shader packs.

| | |
|---|---|
| Minecraft | 26.3 (release 2026-09-15, unobfuscated, Mojang names) |
| Fabric | Loader 0.20.1 · Fabric API 0.169.0+26.3 · Loom 1.19 · Gradle 9.8.2 |
| Java | 25 |
| Rendering | vanilla RenderPipeline / GpuDevice API ("renderpearl"): the same pipeline is compiled by ShaderC for Vulkan or OpenGL |

## Use

* `./gradlew build` → `build/libs/visual-client-<version>.jar`, drop it into `mods/` next to Fabric API.
* On first start the mod switches *Video Settings → Graphics API* from *Default* to *Prefer Vulkan* once
  (vanilla still falls back to OpenGL if Vulkan fails; your later choice wins). Turn it off with *Prefer Vulkan* in
  the client settings.
* **Right Shift** opens the ClickGUI (rebindable in Controls). Left click a card toggles a module, `…` or right
  click opens its settings, the gear opens client settings, the dock under the window has Modules / HUD editor /
  save config / theme.
* Config: `config/visualclient/config.json` (saved when the GUI closes and on exit).

## Develop

```bash
./gradlew test                          # JUnit: settings, modules, config, animations, notifications
./gradlew runClient -Pgfx=vulkan        # force a backend (vanilla --graphicsBackend); -Pgfx=opengl
./gradlew runClientGameTest -Pgfx=vulkan  # in-game test: world, zombie target, effects, ClickGUI, editor, screenshots
./gradlew runClientGameTest -Pgfx=vulkan -PvkValidation   # with Mojang's Vulkan validation (needs the Khronos layer)
```

Headless (no GPU): run under `Xvfb :99 -screen 0 1920x1080x24` with Mesa (`mesa-vulkan-drivers` gives lavapipe for
Vulkan, llvmpipe for OpenGL). Screenshots land in `build/run/clientGameTest/screenshots/`.

## Layout

```
src/main/java/dev/angelicleader/visual/
  VisualClient.java        entry point: modules, config, Right Shift key, HUD layer, events
  setting/                 Bool / Number / Mode / Color / Bind settings (pure Java, JSON)
  module/                  Module, Category, ModuleManager
  config/                  ConfigManager (JSON), BootstrapPrefs (one-time Prefer Vulkan)
  render/                  VcPipelines (custom pipeline + vertex format), RoundedRectRenderState, Render2D, Fonts, Ui
  gui/                     ClickGuiScreen, SettingsPanel, HudEditorScreen, Theme, Icons, Lang
  hud/                     HudModule (draggable base), HudRenderer, TargetTracker
  modules/                 hud/*, visuals/Crosshair, client/ClientSettings + NameProtect
src/main/resources/assets/visualclient/
  shaders/core/rounded_rect.{vsh,fsh}   SDF rounded rect (fill / outline / shadow), GLSL -> SPIR-V via ShaderC
  font/                                 Inter (OFL) as a TTF font definition, Cyrillic included
src/gametest/                            Fabric client gametest
```

Font: [Inter](https://github.com/rsms/inter) by Rasmus Andersson, SIL Open Font License 1.1
(`assets/visualclient/font/inter_ofl_license.txt`).
