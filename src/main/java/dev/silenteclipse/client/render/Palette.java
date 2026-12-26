package dev.silenteclipse.client.render;

import net.minecraft.util.Mth;

public final class Palette {
    public static final int INK = 0xFF0B0C10;
    public static final int SLATE = 0xFF2B3138;
    public static final int FOG = 0xFF8D97A0;
    public static final int CYAN = 0xFF5F8A9C;
    public static final int CRIMSON = 0xFF9E1B2A;
    public static final int DEEP = 0xFF5A0C16;
    public static final int AMBER = 0xFFE0A23A;
    public static final int PAPER = 0xFFD9D4C7;

    private Palette() {}

    public static int lerp(int a, int b, float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        int aa = (int) Mth.lerp(t, (float) (a >>> 24), (float) (b >>> 24));
        int rr = (int) Mth.lerp(t, (float) (a >> 16 & 255), (float) (b >> 16 & 255));
        int gg = (int) Mth.lerp(t, (float) (a >> 8 & 255), (float) (b >> 8 & 255));
        int bb = (int) Mth.lerp(t, (float) (a & 255), (float) (b & 255));
        return aa << 24 | rr << 16 | gg << 8 | bb;
    }

    public static int alpha(int color, float a) {
        return ((int) (Mth.clamp(a, 0.0f, 1.0f) * 255.0f) << 24) | (color & 0xFFFFFF);
    }

    /** Cold cyan at rest, crimson on focus, eclipse amber at the top end. */
    public static int accent(float mood) {
        return mood < 0.6f ? lerp(CYAN, CRIMSON, mood / 0.6f) : lerp(CRIMSON, AMBER, (mood - 0.6f) / 0.4f);
    }
}
