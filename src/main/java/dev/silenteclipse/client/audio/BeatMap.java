package dev.silenteclipse.client.audio;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.silenteclipse.SilentEclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;

import java.io.BufferedReader;

/** Pre-computed band energies at 30 fps, so no live audio analysis is needed. */
public final class BeatMap {
    public static final int SUB = 0, BASS = 1, MID = 2, HIGH = 3, RMS = 4, FLUX = 5;
    private static final int CH = 6;
    private static BeatMap instance;

    private final byte[] data;
    private final int frames;
    private final double fps;

    private BeatMap(byte[] data, int frames, double fps) {
        this.data = data;
        this.frames = frames;
        this.fps = fps;
    }

    public static BeatMap get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static BeatMap load() {
        try {
            var res = Minecraft.getInstance().getResourceManager()
                    .getResource(SilentEclipse.id("beatmap/unravel_menu_beatmap.json"));
            if (res.isPresent()) {
                Resource r = res.get();
                try (BufferedReader reader = r.openAsReader()) {
                    JsonObject o = JsonParser.parseReader(reader).getAsJsonObject();
                    JsonArray d = o.getAsJsonArray("data");
                    byte[] bytes = new byte[d.size() * CH];
                    for (int i = 0; i < d.size(); i++) {
                        JsonArray row = d.get(i).getAsJsonArray();
                        for (int c = 0; c < CH; c++) {
                            bytes[i * CH + c] = (byte) row.get(c).getAsInt();
                        }
                    }
                    double fps = o.has("fps") ? o.get("fps").getAsDouble() : 30.0;
                    return new BeatMap(bytes, d.size(), fps);
                }
            }
        } catch (Exception ignored) {
            // fall through to an empty map; the menu simply stays calm
        }
        return new BeatMap(new byte[0], 0, 30.0);
    }

    private float at(int frame, int ch) {
        if (frame < 0 || frame >= frames) {
            return 0.0f;
        }
        return (data[frame * CH + ch] & 0xFF) / 255.0f;
    }

    /** Band value 0..1 at the given song time (seconds), linearly interpolated. */
    public float band(int ch, double t) {
        if (frames == 0 || t < 0) {
            return 0.0f;
        }
        double f = t * fps;
        int i = (int) f;
        float k = (float) (f - i);
        return at(i, ch) * (1.0f - k) + at(i + 1, ch) * k;
    }

    /** Loudness averaged over about three seconds; used to pick the calm / rising / full tier. */
    public float energy(double t) {
        if (frames == 0 || t < 0) {
            return 0.0f;
        }
        float sum = 0.0f;
        for (int k = -3; k <= 3; k++) {
            sum += band(RMS, t + k * 0.5);
        }
        return sum / 7.0f;
    }
}
