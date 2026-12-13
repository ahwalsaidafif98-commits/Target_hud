package com.targethud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Layar pengaturan bertema oranye (dibuka dari Mod Menu atau /targethud).
 * GAYA, SUDUT, UKURAN, dan - khusus Classic - WARNA (preset + R/G/B + opasitas).
 * Kartu HUD bisa digeser dengan mouse.
 */
public class TargetHudScreen extends Screen {
    private static final int ORANGE = 0xFFFF8A1F;
    private static final int ORANGE_DARK = 0xFFC95F00;
    private static final int ORANGE_SOFT = 0xFFFFC27A;
    private static final int PANEL = 0xEE17120D;
    private static final int PANEL_BORDER = 0xFF4A3216;
    private static final int CHIP = 0xFF2A2118;
    private static final int TRACK = 0xFF3A2E22;
    private static final int TEXT = 0xFFF2E6D8;
    private static final int MUTED = 0xFF9C8B77;

    private static final int PW = 220, PAD = 12;
    private static final int MAX_RADIUS = 16;

    private static final int[] PRESETS = {
            0xF2000000, 0xF22B2B2B, 0xF20B1E3F, 0xF2400A0A, 0xF20A2E14, 0xF22A0F3F, 0xF2402000
    };

    private enum Drag { NONE, CARD, SLIDER }

    /** Slider generik: t di 0..1 membaca/menulis nilai config. */
    private static final class Slider {
        final String label;
        final Supplier<Float> get;
        final Consumer<Float> set;
        final Supplier<String> text;
        int y;
        Slider(String label, Supplier<Float> get, Consumer<Float> set, Supplier<String> text) {
            this.label = label; this.get = get; this.set = set; this.text = text;
        }
    }

    private final Screen parent;
    private final HudConfig cfg = HudConfig.get();
    private final List<Slider> sliders = new ArrayList<>();
    private Slider activeSlider;
    private Drag drag = Drag.NONE;
    private int grabDx, grabDy;

    // posisi hasil layout()
    private int px, py, ph;
    private int chipY, swatchY, btnY, hintY;
    private boolean classic;

    public TargetHudScreen(Screen parent) {
        super(Component.literal("Target HUD"));
        this.parent = parent;
        buildSliders();
    }

    private void buildSliders() {
        sliders.add(new Slider("SUDUT",
                () -> cfg.radius / (float) MAX_RADIUS,
                t -> cfg.radius = Math.round(t * MAX_RADIUS),
                () -> cfg.radius == 0 ? "Lancip" : (cfg.radius >= MAX_RADIUS ? "Bulat" : cfg.radius + " px")));
        sliders.add(new Slider("UKURAN",
                () -> (cfg.scale - 0.5f) / 1.5f,
                t -> cfg.scale = Math.round((0.5f + t * 1.5f) * 20f) / 20f,
                () -> Math.round(cfg.scale * 100) + "%"));
        sliders.add(channel("R", 16));
        sliders.add(channel("G", 8));
        sliders.add(channel("B", 0));
        sliders.add(new Slider("OPASITAS",
                () -> ((cfg.classicColor >>> 24) & 255) / 255f,
                t -> cfg.classicColor = (cfg.classicColor & 0x00FFFFFF) | (Math.round(t * 255) << 24),
                () -> Math.round(((cfg.classicColor >>> 24) & 255) / 2.55f) + "%"));
    }

    private Slider channel(String name, int shift) {
        return new Slider(name,
                () -> ((cfg.classicColor >> shift) & 255) / 255f,
                t -> cfg.classicColor = (cfg.classicColor & ~(255 << shift)) | (Math.round(t * 255) << shift),
                () -> String.valueOf((cfg.classicColor >> shift) & 255));
    }

    // ---------- layout ----------
    private boolean isColorSlider(Slider s) {
        int i = sliders.indexOf(s);
        return i >= 2;
    }

    private void layout() {
        classic = cfg.style == HudStyle.CLASSIC;
        ph = classic ? 290 : 186;
        px = (width - PW) / 2;
        py = Math.max(8, Math.min(height - ph - 8, height / 2 - ph / 2 + 20));
        int y = py + 34;
        chipY = y + 12;
        y = chipY + 20 + 10;                       // setelah chip
        sliders.get(0).y = y + 14; y += 32;        // SUDUT
        sliders.get(1).y = y + 14; y += 32;        // UKURAN
        if (classic) {
            swatchY = y + 12;
            y = swatchY + 16 + 8;
            for (int i = 2; i < sliders.size(); i++) { sliders.get(i).y = y + 3; y += 16; }
            y += 4;
        }
        hintY = y + 2;
        btnY = py + ph - PAD - 20;
    }

    private List<Slider> visibleSliders() {
        return classic ? sliders : sliders.subList(0, 2);
    }

    private int chipX(int i) { return px + PAD + i * (chipW() + 4); }
    private int chipW() { return (PW - 2 * PAD - 8) / 3; }
    private int swatchX(int i) { return px + PAD + i * (swatchW() + 4); }
    private int swatchW() { return (PW - 2 * PAD - 6 * 4) / 7; }
    private int trackX(Slider s) { return px + PAD + (isColorSlider(s) && sliders.indexOf(s) < 5 ? 14 : 0); }
    private int trackW(Slider s) { return PW - 2 * PAD - (trackX(s) - (px + PAD)); }
    private int resetX() { return px + PAD; }
    private int resetW() { return 86; }
    private int doneX() { return px + PAD + 94; }
    private int doneW() { return PW - 2 * PAD - 94; }

    private TargetHudRenderer.Rect cardRect() {
        return TargetHudRenderer.bounds(width, height,
                TargetHudRenderer.cardWidth(font, TargetHudRenderer.PREVIEW_NAME));
    }

    // ---------- render ----------
    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        layout();
        RoundRects.Painter p = g::fill;
        Font f = this.font;

        RoundRects.outlined(p, px, py, PW, ph, 8, PANEL_BORDER, r -> PANEL);
        RoundRects.fill(p, px + PAD, py + 8, 3, 12, 1, ORANGE);
        g.drawString(f, "Target HUD", px + PAD + 8, py + 10, ORANGE);
        String hint = "/targethud";
        g.drawString(f, hint, px + PW - PAD - f.width(hint), py + 10, MUTED);
        p.fill(px + PAD, py + 26, px + PW - PAD, py + 27, PANEL_BORDER);

        // GAYA
        g.drawString(f, "GAYA", px + PAD, py + 34, MUTED, false);
        HudStyle[] styles = HudStyle.values();
        String[] names = {"Default", "Classic", "Glass"};
        for (int i = 0; i < styles.length; i++) {
            boolean sel = cfg.style == styles[i];
            boolean hover = inside(mx, my, chipX(i), chipY, chipW(), 20);
            RoundRects.fill(p, chipX(i), chipY, chipW(), 20, 5, sel ? ORANGE : (hover ? 0xFF3A2C1C : CHIP));
            g.drawString(f, names[i], chipX(i) + (chipW() - f.width(names[i])) / 2, chipY + 6,
                    sel ? 0xFF1A1007 : TEXT, false);
        }

        // slider SUDUT & UKURAN
        for (int i = 0; i < 2; i++) {
            Slider s = sliders.get(i);
            g.drawString(f, s.label, px + PAD, s.y - 14, MUTED, false);
            String v = s.text.get();
            g.drawString(f, v, px + PW - PAD - f.width(v), s.y - 14, ORANGE_SOFT, false);
            drawSlider(p, s, s == activeSlider);
        }

        // WARNA (khusus Classic)
        if (classic) {
            g.drawString(f, "WARNA CLASSIC", px + PAD, swatchY - 12, MUTED, false);
            for (int i = 0; i < PRESETS.length; i++) {
                boolean sel = cfg.classicColor == PRESETS[i];
                int sx = swatchX(i), sw = swatchW();
                int solid = RoundRects.withAlpha(PRESETS[i], 255);
                if (sel) RoundRects.fill(p, sx - 2, swatchY - 2, sw + 4, 20, 5, ORANGE);
                RoundRects.fill(p, sx, swatchY, sw, 16, 4, 0xFF5A4A38);
                RoundRects.fill(p, sx + 1, swatchY + 1, sw - 2, 14, 3, solid);
            }
            for (int i = 2; i < sliders.size(); i++) {
                Slider s = sliders.get(i);
                if (i < 5) {
                    g.drawString(f, s.label, px + PAD, s.y - 1, MUTED, false);
                    String v = s.text.get();
                    g.drawString(f, v, px + PW - PAD - f.width(v), s.y - 1, ORANGE_SOFT, false);
                    // slider R/G/B digambar sedikit lebih pendek agar nilai tidak menimpa
                    drawSlider(p, s, s == activeSlider, -f.width("255") - 4);
                } else {
                    g.drawString(f, s.label, px + PAD, s.y - 1, MUTED, false);
                    String v = s.text.get();
                    g.drawString(f, v, px + PW - PAD - f.width(v), s.y - 1, ORANGE_SOFT, false);
                    drawSlider(p, s, s == activeSlider, -f.width("100%") - 4);
                }
            }
        }

        g.drawString(f, "Seret kartu HUD untuk memindahkan", px + PAD, hintY, MUTED, false);

        boolean hr = inside(mx, my, resetX(), btnY, resetW(), 20);
        RoundRects.outlined(p, resetX(), btnY, resetW(), 20, 5, hr ? ORANGE : ORANGE_DARK, r -> hr ? 0xFF2E2012 : CHIP);
        g.drawString(f, "Reset", resetX() + (resetW() - f.width("Reset")) / 2, btnY + 6, TEXT, false);
        boolean hd = inside(mx, my, doneX(), btnY, doneW(), 20);
        RoundRects.fill(p, doneX(), btnY, doneW(), 20, 5, hd ? ORANGE_SOFT : ORANGE);
        g.drawString(f, "Selesai", doneX() + (doneW() - f.width("Selesai")) / 2, btnY + 6, 0xFF1A1007, false);

        // pratinjau kartu
        TargetHudRenderer.Rect r = cardRect();
        if (drag == Drag.CARD && Math.abs(cfg.x - 0.5f) < 0.002f) {
            p.fill(width / 2, 0, width / 2 + 1, height, 0x55FF8A1F);
        }
        TargetHudRenderer.renderPreview(g);
        int outline = drag == Drag.CARD || r.contains(mx, my) ? ORANGE : 0x88FF8A1F;
        p.fill(r.x() - 2, r.y() - 2, r.x() + r.w() + 2, r.y() - 1, outline);
        p.fill(r.x() - 2, r.y() + r.h() + 1, r.x() + r.w() + 2, r.y() + r.h() + 2, outline);
        p.fill(r.x() - 2, r.y() - 1, r.x() - 1, r.y() + r.h() + 1, outline);
        p.fill(r.x() + r.w() + 1, r.y() - 1, r.x() + r.w() + 2, r.y() + r.h() + 1, outline);
    }

    /** Lebar track slider (R/G/B/Opasitas disisakan ruang untuk angka di kanan). */
    private int effW(Slider s) {
        int i = sliders.indexOf(s);
        if (i < 2) return trackW(s);
        return trackW(s) - (i == 5 ? font.width("100%") + 4 : font.width("255") + 4);
    }

    private int effX(Slider s) {
        int i = sliders.indexOf(s);
        if (i == 5) return px + PAD + font.width("OPASITAS") + 6;
        return trackX(s);
    }

    private void drawSlider(RoundRects.Painter p, Slider s, boolean active) { drawSlider(p, s, active, 0); }

    private void drawSlider(RoundRects.Painter p, Slider s, boolean active, int ignored) {
        float t = Math.max(0f, Math.min(1f, s.get.get()));
        int i = sliders.indexOf(s);
        int x = i == 5 ? effX(s) : trackX(s);
        int w = i >= 2 ? effW5(s) : trackW(s);
        RoundRects.fill(p, x, s.y, w, 6, 3, TRACK);
        int fw = Math.max(6, Math.round(w * t));
        RoundRects.fill(p, x, s.y, fw, 6, 3, active ? ORANGE_SOFT : ORANGE);
        int kx = x + Math.round((w - 10) * t);
        RoundRects.fill(p, kx, s.y - 3, 10, 12, 5, active ? 0xFFFFFFFF : 0xFFFFE2BF);
    }

    private int effW5(Slider s) {
        int i = sliders.indexOf(s);
        int x = i == 5 ? effX(s) : trackX(s);
        int right = px + PW - PAD - (i == 5 ? font.width("100%") + 6 : font.width("255") + 6);
        return Math.max(20, right - x);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int sliderX(Slider s) { return sliders.indexOf(s) == 5 ? effX(s) : trackX(s); }
    private int sliderW(Slider s) { return sliders.indexOf(s) >= 2 ? effW5(s) : trackW(s); }

    // ---------- input ----------
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        layout();

        for (int i = 0; i < HudStyle.values().length; i++) {
            if (inside(mx, my, chipX(i), chipY, chipW(), 20)) {
                cfg.style = HudStyle.values()[i];
                cfg.save();
                return true;
            }
        }
        for (Slider s : visibleSliders()) {
            if (inside(mx, my, sliderX(s) - 4, s.y - 5, sliderW(s) + 8, 16)) {
                drag = Drag.SLIDER; activeSlider = s; updateSlider(mx); return true;
            }
        }
        if (classic) {
            for (int i = 0; i < PRESETS.length; i++) {
                if (inside(mx, my, swatchX(i), swatchY, swatchW(), 16)) {
                    cfg.classicColor = PRESETS[i];
                    cfg.save();
                    return true;
                }
            }
        }
        if (inside(mx, my, resetX(), btnY, resetW(), 20)) { cfg.resetAll(); cfg.save(); return true; }
        if (inside(mx, my, doneX(), btnY, doneW(), 20)) { onClose(); return true; }

        TargetHudRenderer.Rect r = cardRect();
        if (r.contains(mx, my)) {
            drag = Drag.CARD;
            grabDx = (int) mx - r.x();
            grabDy = (int) my - r.y();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        double mx = event.x(), my = event.y();
        if (drag == Drag.SLIDER && activeSlider != null) { updateSlider(mx); return true; }
        if (drag == Drag.CARD) {
            TargetHudRenderer.Rect r = cardRect();
            int nx = (int) mx - grabDx, ny = (int) my - grabDy;
            float cx = (nx + r.w() / 2f) / width;
            float cy = ny / (float) height;
            if (Math.abs(cx - 0.5f) < 0.012f) cx = 0.5f; // tempel ke tengah
            cfg.x = Math.max(0f, Math.min(1f, cx));
            cfg.y = Math.max(0f, Math.min(1f, cy));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drag != Drag.NONE) {
            drag = Drag.NONE;
            activeSlider = null;
            cfg.sanitize();
            cfg.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void updateSlider(double mx) {
        Slider s = activeSlider;
        float t = (float) Math.max(0, Math.min(1, (mx - sliderX(s)) / sliderW(s)));
        s.set.accept(t);
    }

    @Override
    public void onClose() {
        cfg.sanitize();
        cfg.save();
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
