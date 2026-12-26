package dev.silenteclipse.client.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class EclipseConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue REDUCE_MOTION = B
            .comment("Turns off the zoom pulse and parallax, and slows the drift.")
            .define("reduceMotion", false);
    public static final ModConfigSpec.BooleanValue REDUCE_FLASHING = B
            .comment("Replaces hard-cut flashes and glitch pulses with soft fades.")
            .define("reduceFlashing", false);
    public static final ModConfigSpec.BooleanValue FANCY_EFFECTS = B
            .comment("Film grain, scanlines and the breathing vignette. Turn off for a cheaper menu.")
            .define("fancyEffects", true);
    public static final ModConfigSpec.BooleanValue MUSIC = B
            .comment("Play the menu song and drive the menu from it.")
            .define("music", true);
    public static final ModConfigSpec.DoubleValue MUSIC_VOLUME = B
            .comment("Menu song volume (also scaled by the Music slider in Sound options).")
            .defineInRange("musicVolume", 0.8, 0.0, 1.0);

    public static final ModConfigSpec SPEC = B.build();

    private EclipseConfig() {}
}
