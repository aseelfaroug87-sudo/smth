package dev.silenteclipse.client.audio;

import dev.silenteclipse.SilentEclipse;
import dev.silenteclipse.client.config.EclipseConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Owns the menu song and its playback clock (the clock drives the beat map). */
public final class MenuMusic {
    private static SimpleSoundInstance instance;
    private static long startMs = -1;
    private static long nextStartMs = 0;

    private MenuMusic() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!EclipseConfig.MUSIC.get()) {
            stop();
            return;
        }
        mc.getMusicManager().stopPlaying();
        SoundManager sm = mc.getSoundManager();
        long now = Util.getMillis();
        if (instance != null && now - startMs > 2000 && !sm.isActive(instance)) {
            instance = null;
            nextStartMs = now + 3000;
        }
        if (instance == null && now >= nextStartMs) {
            instance = new SimpleSoundInstance(SilentEclipse.id("menu_music"), SoundSource.MUSIC,
                    EclipseConfig.MUSIC_VOLUME.get().floatValue(), 1.0f, RandomSource.create(),
                    false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            sm.play(instance);
            startMs = now;
        }
    }

    /** Seconds since the song started, or -1 when it is not playing. */
    public static double position() {
        return instance == null ? -1.0 : (Util.getMillis() - startMs) / 1000.0;
    }

    public static void stop() {
        if (instance != null) {
            Minecraft.getInstance().getSoundManager().stop(instance);
            instance = null;
        }
        nextStartMs = Util.getMillis() + 500;
    }
}
