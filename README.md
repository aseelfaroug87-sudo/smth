# Silent Eclipse Menu (NeoForge 1.21.1, client-only)

Replaces the title screen with a text-first eclipse menu. Colour follows state (cold slate and cyan at rest, crimson on hover, amber on activation, deep red on QUIT), the song drives zoom, vignette, particles and glitch pulses, and screens change through an ink-dissolve wipe.

## Get the jar

**Option A: GitHub (no setup).** Create a repo, upload this whole folder (keep `.github`), open the Actions tab, run "Build jar", then download the `silent_eclipse_menu` artifact. The jar is inside.

**Option B: your PC.** Install JDK 21 and Gradle 8.10+ (or open the folder in IntelliJ), then:

    gradle build

The jar appears in `build/libs/silent_eclipse_menu-1.0.0.jar`. Drop it in the `mods` folder of a NeoForge 1.21.1 profile.

## Not built or tested yet
This project was written without a compiler or Minecraft available, so the first build may show a small error. Most likely spots, all in `EclipseTitleScreen.java`:
- `OptionsScreen` import: if it is not found, try `net.minecraft.client.gui.screens.OptionsScreen`.
- `skipMultiplayerWarning` or `SafetyScreen`: replace the multiplayer line with `new JoinMultiplayerScreen(this)`.
- Plugin or NeoForge version: bump `net.neoforged.moddev` in `build.gradle` or `neo_version` in `gradle.properties` to a newer 1.21.1 release.
Send me the error text and I will fix it.

## Options
Config file `config/silent_eclipse-client.toml`: `reduceMotion`, `reduceFlashing`, `fancyEffects`, `music`, `musicVolume`.

## Controls
Mouse, or Up/Down + Enter. Esc closes Credits or the Play submenu.

## Rights
The song 'unravel' is copyrighted. Keep this for personal use, or delete `assets/silent_eclipse/sounds/unravel_menu.ogg` (and set `music=false`) before sharing publicly. Fonts Cardo and Fira Sans are under the SIL Open Font License.
