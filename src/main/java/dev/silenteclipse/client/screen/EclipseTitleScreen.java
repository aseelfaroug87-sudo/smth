package dev.silenteclipse.client.screen;

import com.mojang.math.Axis;
import dev.silenteclipse.SilentEclipse;
import dev.silenteclipse.client.audio.BeatMap;
import dev.silenteclipse.client.audio.MenuMusic;
import dev.silenteclipse.client.config.EclipseConfig;
import dev.silenteclipse.client.render.Palette;
import dev.silenteclipse.client.state.MenuState;
import dev.silenteclipse.client.state.MoodController;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Text-first main menu: eclipse scene, state-driven colour, music-reactive motion. */
public class EclipseTitleScreen extends Screen {
    private static final ResourceLocation BG = SilentEclipse.id("textures/gui/background.png");
    private static final ResourceLocation LOGO = SilentEclipse.id("textures/gui/logo.png");
    private static final Style DISPLAY = Style.EMPTY.withFont(SilentEclipse.id("display"));
    private static final Style SANS = Style.EMPTY.withFont(SilentEclipse.id("sans"));
    private static final int BG_W = 2560, BG_H = 1440, LOGO_W = 2400, LOGO_H = 1150;
    private static final float WIPE_MS = 350.0f, WIPE_IN_MS = 300.0f, WIPE_SWAP = 0.55f;
    private static final long OPEN_MS = Util.getMillis();

    private enum Act { PLAY, SINGLE, MULTI, LOAD, SETTINGS, CREDITS, QUIT }

    private static final class Item {
        final Act act;
        final String label;
        final String sub;
        final boolean child;
        float scale;
        int x, y, w, h;

        Item(Act act, String label, String sub, boolean child) {
            this.act = act;
            this.label = label;
            this.sub = sub;
            this.child = child;
        }
    }

    private static final class Mote {
        float x, y, vx, vy, a;
        int size;
        boolean petal;
    }

    private final List<Item> items = new ArrayList<>();
    private final float[] hover = new float[Act.values().length];
    private final List<Mote> motes = new ArrayList<>();
    private final MoodController mood = new MoodController();
    private final Random rng = new Random(7);
    private static final float[] LILY_X = {0.50f, 0.56f, 0.62f, 0.69f, 0.76f, 0.83f, 0.90f, 0.96f, 0.72f, 0.59f};

    private MenuState state = MenuState.IDLE;
    private boolean playOpen, creditsOpen;
    private int focus = -1;
    private int lastMx = -1, lastMy = -1;
    private long lastNanos = System.nanoTime();
    private float split, bassEnv, rmsEnv, tier;
    private int flash;
    private long glitchCooldown;
    private Act clickedAct;
    private long clickedAt;
    private long wipeStart = -1, wipeInStart = -1;
    private Runnable pending;
    private boolean returning;

    public EclipseTitleScreen() {
        super(Component.literal("Silent Eclipse"));
    }

    @Override
    protected void init() {
        rebuild();
        if (motes.isEmpty()) {
            for (int i = 0; i < 120; i++) {
                Mote m = new Mote();
                respawn(m, true);
                motes.add(m);
            }
        }
        if (returning) {
            returning = false;
            wipeInStart = Util.getMillis();
        }
        wipeStart = -1;
        clickedAct = null;
        pending = null;
        MenuMusic.tick();
    }

    private void respawn(Mote m, boolean anywhere) {
        m.x = rng.nextFloat() * Math.max(width, 320);
        m.y = anywhere ? rng.nextFloat() * Math.max(height, 180) : -4.0f;
        m.vx = -2.0f - rng.nextFloat() * 5.0f;
        m.vy = 4.0f + rng.nextFloat() * 10.0f;
        m.size = rng.nextInt(5) == 0 ? 2 : 1;
        m.a = 0.2f + rng.nextFloat() * 0.5f;
        m.petal = rng.nextInt(9) == 0;
    }

    private void rebuild() {
        items.clear();
        items.add(new Item(Act.PLAY, "PLAY", "SINGLEPLAYER / MULTIPLAYER", false));
        if (playOpen) {
            items.add(new Item(Act.SINGLE, "Singleplayer", "", true));
            items.add(new Item(Act.MULTI, "Multiplayer", "", true));
        }
        items.add(new Item(Act.LOAD, "LOAD", "CONTINUE A WORLD", false));
        items.add(new Item(Act.SETTINGS, "SETTINGS", "OPTIONS", false));
        items.add(new Item(Act.CREDITS, "CREDITS", "THE PEOPLE BEHIND IT", false));
        items.add(new Item(Act.QUIT, "QUIT", "LEAVE", false));
        layout();
    }

    private float unit() {
        return height / 540.0f;
    }

    private void layout() {
        float u = unit();
        int baseX = (int) (width * 0.06f);
        int y = (int) (height * 0.385f);
        for (Item it : items) {
            it.scale = it.child ? 1.05f * u : 1.6f * u;
            it.w = (int) (font.width(Component.literal(it.label).withStyle(DISPLAY)) * it.scale);
            it.h = (int) (font.lineHeight * it.scale) + (it.child ? 0 : (int) (9 * u));
            it.x = baseX + (it.child ? (int) (26 * u) : 0);
            it.y = y;
            y += it.child ? (int) (height * 0.056f) : (int) (height * 0.082f);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // we draw our own background in render()
    }

    @Override
    public void tick() {
        long now = Util.getMillis();
        if (clickedAct != null && wipeStart < 0 && now - clickedAt >= 160) {
            wipeStart = now;
            pending = actionFor(clickedAct);
        }
        if (wipeStart >= 0 && pending != null && (now - wipeStart) / WIPE_MS >= WIPE_SWAP) {
            Runnable r = pending;
            pending = null;
            returning = true;
            r.run();
        }
    }

    private Runnable actionFor(Act act) {
        Minecraft mc = Minecraft.getInstance();
        return switch (act) {
            case SINGLE, LOAD -> () -> mc.setScreen(new SelectWorldScreen(this));
            case MULTI -> () -> mc.setScreen(mc.options.skipMultiplayerWarning
                    ? new JoinMultiplayerScreen(this) : new SafetyScreen(this));
            case SETTINGS -> () -> mc.setScreen(new OptionsScreen(this, mc.options));
            case QUIT -> mc::stop;
            default -> () -> { };
        };
    }

    // ------------------------------------------------------------------ input

    private boolean busy() {
        return clickedAct != null || wipeStart >= 0;
    }

    private Item itemAt(double mx, double my) {
        int pad = (int) (6 * unit());
        for (Item it : items) {
            if (mx >= it.x - pad && mx <= it.x + it.w + pad && my >= it.y - pad && my <= it.y + it.h + pad) {
                return it;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) {
            return super.mouseClicked(mx, my, button);
        }
        if (busy()) {
            return true;
        }
        if (creditsOpen) {
            if (!panelContains(mx, my)) {
                creditsOpen = false;
            }
            return true;
        }
        Item it = itemAt(mx, my);
        if (it != null) {
            activate(it);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (busy()) {
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (creditsOpen) {
                creditsOpen = false;
            } else if (playOpen) {
                playOpen = false;
                rebuild();
            }
            return true;
        }
        if (creditsOpen) {
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
            int n = items.size();
            int next = focus < 0 ? (key == GLFW.GLFW_KEY_DOWN ? 0 : n - 1)
                    : Math.floorMod(focus + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), n);
            setFocus(next);
            return true;
        }
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && focus >= 0 && focus < items.size()) {
            activate(items.get(focus));
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void setFocus(int index) {
        if (index == focus) {
            return;
        }
        focus = index;
        if (index >= 0) {
            split = EclipseConfig.REDUCE_FLASHING.get() ? 0.0f : 2.2f;
            Minecraft.getInstance().getSoundManager()
                    .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.5f, 0.15f));
        }
    }

    private void activate(Item it) {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.35f, 0.6f));
        flash = EclipseConfig.REDUCE_FLASHING.get() ? 8 : 2;
        switch (it.act) {
            case PLAY -> {
                playOpen = !playOpen;
                rebuild();
            }
            case CREDITS -> creditsOpen = true;
            default -> {
                clickedAct = it.act;
                clickedAt = Util.getMillis();
            }
        }
    }

    private boolean panelContains(double mx, double my) {
        return mx >= width * 0.36 && mx <= width * 0.92 && my >= height * 0.12 && my <= height * 0.88;
    }

    // ----------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long nowMs = Util.getMillis();
        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, (nowNs - lastNanos) / 1.0e9f);
        lastNanos = nowNs;
        float time = (nowMs - OPEN_MS) / 1000.0f;
        boolean calm = EclipseConfig.REDUCE_MOTION.get();
        boolean soft = EclipseConfig.REDUCE_FLASHING.get();
        boolean fancy = EclipseConfig.FANCY_EFFECTS.get();

        // hover from mouse
        if (mx != lastMx || my != lastMy) {
            Item h = creditsOpen || busy() ? null : itemAt(mx, my);
            if (h != null) {
                setFocus(items.indexOf(h));
            } else if (focus >= 0 && !creditsOpen) {
                focus = -1;
            }
            lastMx = mx;
            lastMy = my;
        }

        // state
        Item focused = focus >= 0 && focus < items.size() ? items.get(focus) : null;
        if (wipeStart >= 0 || wipeInStart >= 0) {
            state = MenuState.TRANSITION;
        } else if (clickedAct != null) {
            state = MenuState.ACTIVE;
        } else if (creditsOpen) {
            state = MenuState.SUBMENU;
        } else if (focused != null) {
            state = focused.act == Act.QUIT ? MenuState.WARNING : MenuState.HOVER;
        } else {
            state = MenuState.IDLE;
        }
        mood.target = state.moodTarget;
        mood.update(dt);
        float m = mood.mood;

        // music-reactive signals
        double t = MenuMusic.position();
        BeatMap bm = BeatMap.get();
        float bassT = t >= 0 ? Math.max(bm.band(BeatMap.BASS, t), bm.band(BeatMap.SUB, t)) : 0.0f;
        float rmsT = t >= 0 ? bm.band(BeatMap.RMS, t) : 0.0f;
        bassEnv += (bassT - bassEnv) * (1.0f - (float) Math.exp(-dt * (bassT > bassEnv ? 25.0f : 3.0f)));
        rmsEnv += (rmsT - rmsEnv) * (1.0f - (float) Math.exp(-dt * 4.0f));
        float tierT = t >= 0 ? Mth.clamp((bm.energy(t) - 0.2f) / 0.6f, 0.0f, 1.0f) : 0.15f;
        tier += (tierT - tier) * (1.0f - (float) Math.exp(-dt * 0.35f));
        split *= (float) Math.exp(-dt * 9.0f);
        if (t >= 0 && !soft && m > 0.3f && nowMs > glitchCooldown && bm.band(BeatMap.FLUX, t) > 0.85f) {
            split = Math.max(split, 1.6f * m);
            glitchCooldown = nowMs + 400;
        }

        // --- scene -------------------------------------------------------
        g.fill(0, 0, width, height, Palette.INK);
        float zoom = 1.06f + (calm ? 0.0f : 0.012f * bassEnv);
        float px = calm ? 0.0f : (mx - width / 2.0f) / width * -10.0f;
        float py = calm ? 0.0f : (my - height / 2.0f) / height * -6.0f;
        float drift = calm ? 0.2f : 1.0f;
        px += Mth.sin(time * 0.05f) * 6.0f * drift * (0.5f + tier);
        py += Mth.cos(time * 0.04f) * 3.0f * drift;
        int coverW = (int) Math.max(width, height * 16.0f / 9.0f);
        int coverH = coverW * 9 / 16;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(width / 2.0f + px, height / 2.0f + py, 0.0f);
        pose.scale(zoom, zoom, 1.0f);
        g.blit(BG, -coverW / 2, -coverH / 2, coverW, coverH, 0.0f, 0.0f, BG_W, BG_H, BG_W, BG_H);
        pose.popPose();

        // eclipse glow and mood wash
        g.fill(0, 0, width, height, Palette.alpha(Palette.AMBER, 0.05f * bassEnv));
        g.fill(0, 0, width, height, Palette.alpha(Palette.DEEP, m * 0.32f));
        g.fill(0, 0, width, height, Palette.alpha(Palette.SLATE, 0.10f * (1.0f - m)));

        drawLilies(g, time, calm, tier);
        drawMotes(g, dt, tier, calm);

        // --- ui ----------------------------------------------------------
        float u = unit();
        int logoW = (int) (width * 0.34f);
        int logoH = logoW * LOGO_H / LOGO_W;
        g.blit(LOGO, (int) (width * 0.03f), (int) (height * 0.035f), logoW, logoH, 0.0f, 0.0f, LOGO_W, LOGO_H, LOGO_W, LOGO_H);

        layout();
        int accent = Palette.accent(m);
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            int k = it.act.ordinal();
            boolean on = i == focus && !creditsOpen;
            hover[k] += ((on ? 1.0f : 0.0f) - hover[k]) * (1.0f - (float) Math.exp(-dt * (on ? 16.0f : 7.0f)));
            float hv = hover[k];
            int col = Palette.lerp(Palette.alpha(Palette.FOG, 0.72f), Palette.PAPER, hv);
            Component label = Component.literal(it.label).withStyle(DISPLAY);
            if (split > 0.05f && on) {
                int a = (int) (170 * Math.min(1.0f, split / 2.0f));
                text(g, label, it.x - split, it.y, it.scale, a << 24 | 0xFF2A3A);
                text(g, label, it.x + split, it.y, it.scale, a << 24 | 0x2AD0FF);
            }
            text(g, label, it.x, it.y, it.scale, col);
            int uy = it.y + (int) (font.lineHeight * it.scale) + (int) (2 * u);
            if (!it.child) {
                text(g, Component.literal(it.sub).withStyle(SANS), it.x, uy + (int) (6 * u), 0.62f * u,
                        Palette.alpha(Palette.FOG, 0.45f + 0.4f * hv));
            }
            int uw = (int) (it.w * (1.0f - (1.0f - hv) * (1.0f - hv)));
            if (uw > 0) {
                g.fill(it.x, uy, it.x + uw, uy + Math.max(1, Math.round(u * 0.6f)), accent);
            }
            if (clickedAct == it.act) {
                float p = Mth.clamp((nowMs - clickedAt) / 450.0f, 0.0f, 1.0f);
                for (int c = 0; c < it.w; c += 2) {
                    float len = hash(c * 31 + 7, it.y) * 20.0f * u * p;
                    g.fill(it.x + c, uy, it.x + c + 1, uy + (int) len, Palette.alpha(Palette.CRIMSON, 0.85f));
                }
            }
        }
        text(g, Component.literal("SILENT ECLIPSE MENU  1.0.0").withStyle(SANS), width * 0.06f, height - 14 * u, 0.55f * u,
                Palette.alpha(Palette.FOG, 0.4f));

        if (creditsOpen) {
            drawCredits(g, u);
        }

        // --- post --------------------------------------------------------
        if (fancy) {
            float breathe = 0.55f + 0.06f * Mth.sin(time * 0.94f) + 0.12f * rmsEnv + 0.12f * m;
            drawVignette(g, breathe);
            Random gr = new Random(nowMs / 42);
            int n = 260;
            for (int i = 0; i < n; i++) {
                int x = gr.nextInt(Math.max(1, width));
                int y = gr.nextInt(Math.max(1, height));
                g.fill(x, y, x + 1, y + 1, gr.nextBoolean() ? 0x0DFFFFFF : 0x14000000);
            }
        }
        if (flash > 0) {
            if (soft) {
                g.fill(0, 0, width, height, Palette.alpha(Palette.CRIMSON, flash / 8.0f * 0.3f));
            } else {
                g.fill(0, 0, width, height, flash == 2 ? Palette.alpha(Palette.INK, 0.85f) : Palette.alpha(Palette.CRIMSON, 0.6f));
            }
            flash--;
        }
        if (wipeStart >= 0) {
            drawWipe(g, Mth.clamp((nowMs - wipeStart) / WIPE_MS, 0.0f, 1.0f));
        } else if (wipeInStart >= 0) {
            float p = 1.0f - (nowMs - wipeInStart) / WIPE_IN_MS;
            if (p <= 0.0f) {
                wipeInStart = -1;
            } else {
                drawWipe(g, p);
            }
        }
    }

    private void text(GuiGraphics g, Component c, float x, float y, float scale, int color) {
        var p = g.pose();
        p.pushPose();
        p.translate(x, y, 0.0f);
        p.scale(scale, scale, 1.0f);
        g.drawString(font, c, 0, 0, color, false);
        p.popPose();
    }

    private static float hash(int x, int y) {
        return (((x * 73856093) ^ (y * 19349663)) & 0xFFFF) / 65535.0f;
    }

    private void drawWipe(GuiGraphics g, float p) {
        int cell = Math.max(4, (int) (7 * unit()));
        float th = p * 1.1f;
        for (int cy = 0; cy * cell < height; cy++) {
            for (int cx = 0; cx * cell < width; cx++) {
                float n = 0.6f * hash(cx, cy) + 0.4f * hash(cx / 4, cy / 4);
                int x = cx * cell, y = cy * cell;
                if (n < th) {
                    g.fill(x, y, x + cell, y + cell, Palette.INK);
                } else if (n < th + 0.05f) {
                    g.fill(x, y, x + cell, y + cell, Palette.CRIMSON);
                }
            }
        }
    }

    private void drawVignette(GuiGraphics g, float strength) {
        int a = (int) (255 * Mth.clamp(strength * 0.55f, 0.0f, 1.0f));
        int band = (int) (height * 0.28f);
        g.fillGradient(0, 0, width, band, a << 24, 0);
        g.fillGradient(0, height - band, width, height, 0, a << 24);
        int strips = 28;
        int span = (int) (width * 0.20f);
        for (int i = 0; i < strips; i++) {
            float k = 1.0f - i / (float) strips;
            int aa = (int) (a * k * k);
            int x1 = (int) (span * i / (float) strips);
            int x2 = (int) (span * (i + 1) / (float) strips);
            if (aa <= 0 || x2 <= x1) {
                continue;
            }
            g.fill(x1, 0, x2, height, aa << 24);
            g.fill(width - x2, 0, width - x1, height, aa << 24);
        }
    }

    private void drawMotes(GuiGraphics g, float dt, float tier, boolean calm) {
        int active = (int) (motes.size() * (0.35f + 0.65f * tier));
        float speed = calm ? 0.25f : 1.0f;
        for (int i = 0; i < motes.size(); i++) {
            Mote m = motes.get(i);
            m.x += m.vx * dt * speed;
            m.y += m.vy * dt * speed;
            if (m.y > height + 4 || m.x < -4) {
                respawn(m, false);
                if (m.x < 0) {
                    m.x = width;
                }
            }
            if (i >= active) {
                continue;
            }
            int col = m.petal ? Palette.alpha(Palette.CRIMSON, m.a) : Palette.alpha(Palette.FOG, m.a * 0.8f);
            g.fill((int) m.x, (int) m.y, (int) m.x + m.size, (int) m.y + m.size, col);
        }
    }

    private void drawLilies(GuiGraphics g, float time, boolean calm, float tier) {
        float u = unit();
        float vis = 0.25f + 0.75f * tier;
        for (int i = 0; i < LILY_X.length; i++) {
            float sway = calm ? 0.0f : Mth.sin(time * 0.7f + i * 1.7f) * 2.5f;
            float s = u * (0.8f + 0.5f * hash(i, 3));
            int col = Palette.alpha(Palette.CRIMSON, 0.28f * vis);
            lily(g, width * LILY_X[i], height + 2 * u, s, sway, col);
        }
    }

    private void lily(GuiGraphics g, float x, float y, float s, float sway, int col) {
        var p = g.pose();
        p.pushPose();
        p.translate(x, y, 0.0f);
        p.mulPose(Axis.ZP.rotationDegrees(sway));
        int stem = (int) (60 * s);
        g.fill(0, -stem, Math.max(1, (int) s), 0, col);
        p.translate(0.0f, -stem, 0.0f);
        for (int k = 0; k < 7; k++) {
            p.pushPose();
            p.mulPose(Axis.ZP.rotationDegrees(-100.0f + k * 33.0f));
            for (int j = 0; j < 7; j++) {
                int xx = (int) (j * 3 * s);
                int yy = (int) (-j * j * 0.5f * s);
                g.fill(xx, yy, xx + Math.max(1, (int) (2 * s)), yy + Math.max(1, (int) s), col);
            }
            p.popPose();
        }
        p.popPose();
    }

    private void drawCredits(GuiGraphics g, float u) {
        int x1 = (int) (width * 0.36f), x2 = (int) (width * 0.92f);
        int y1 = (int) (height * 0.12f), y2 = (int) (height * 0.88f);
        g.fill(0, 0, width, height, Palette.alpha(Palette.INK, 0.45f));
        g.fill(x1, y1, x2, y2, 0xB0080A12);
        int line = 0x55 << 24 | (Palette.FOG & 0xFFFFFF);
        g.fill(x1, y1, x2, y1 + 1, line);
        g.fill(x1, y2 - 1, x2, y2, line);
        g.fill(x1, y1, x1 + 1, y2, line);
        g.fill(x2 - 1, y1, x2, y2, line);
        for (int y = y1; y < y2; y += 3) {
            g.fill(x1, y, x2, y + 1, 0x0C000000);
        }
        text(g, Component.literal("CREDITS").withStyle(DISPLAY), x1 + 24 * u, y1 + 22 * u, 1.9f * u, Palette.PAPER);
        g.fill(x1 + (int) (24 * u), y1 + (int) (58 * u), x1 + (int) (120 * u), y1 + (int) (59 * u), Palette.accent(mood.mood));
        String[][] rows = {
                {"MENU CONCEPT", "Silent Eclipse"},
                {"CODE AND ART", "Made with Claude"},
                {"MUSIC", "unravel by TK from Ling tosite sigure"},
                {"FONTS", "Cardo and Fira Sans (SIL Open Font License)"},
        };
        float y = y1 + 84 * u;
        for (String[] r : rows) {
            text(g, Component.literal(r[0]).withStyle(SANS), x1 + 24 * u, y, 0.65f * u, Palette.alpha(Palette.FOG, 0.65f));
            text(g, Component.literal(r[1]).withStyle(DISPLAY), x1 + 24 * u, y + 11 * u, 1.15f * u, Palette.PAPER);
            y += 46 * u;
        }
        text(g, Component.literal("CLICK OUTSIDE OR PRESS ESC TO CLOSE").withStyle(SANS), x1 + 24 * u, y2 - 22 * u, 0.55f * u,
                Palette.alpha(Palette.FOG, 0.5f));
    }
}
