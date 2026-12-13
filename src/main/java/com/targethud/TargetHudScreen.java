package com.targethud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Layar pengaturan bertema oranye. Semua kontrol digambar sendiri:
 * GAYA (3 pilihan), SUDUT (lancip..bulat), UKURAN, dan kartu HUD bisa digeser dengan mouse.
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

    private static final int PW = 220, PH = 180, PAD = 12;
    private static final int MAX_RADIUS = 16;

    private enum Drag { NONE, CARD, RADIUS, SCALE }

    private final Screen parent;
    private final HudConfig cfg = HudConfig.get();
    private Drag drag = Drag.NONE;
    private int grabDx, grabDy;

    public TargetHudScreen(Screen parent) {
        super(Component.literal("Target HUD"));
        this.parent = parent;
    }

    // ---------- layout ----------
    private int px() { return (width - PW) / 2; }
    private int py() { return height / 2 - PH / 2 + 24; }
    private int innerW() { return PW - 2 * PAD; }

    private int chipX(int i) {
        int gap = 4, w = (innerW() - 2 * gap) / 3;
        return px() + PAD + i * (w + gap);
    }
    private int chipW() { return (innerW() - 8) / 3; }
    private int chipY() { return py() + 46; }

    private int radiusTrackY() { return py() + 88; }
    private int scaleTrackY() { return py() + 120; }
    private int trackX() { return px() + PAD; }
    private int trackW() { return innerW(); }

    private int btnY() { return py() + PH - PAD - 20; }
    private int resetX() { return px() + PAD; }
    private int resetW() { return 86; }
    private int doneX() { return px() + PAD + 86 + 8; }
    private int doneW() { return innerW() - 86 - 8; }

    private TargetHudRenderer.Rect cardRect() {
        return TargetHudRenderer.bounds(width, height,
                TargetHudRenderer.cardWidth(font, TargetHudRenderer.PREVIEW_NAME));
    }

    // ---------- render ----------
    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        RoundRects.Painter p = g::fill;
        Font f = this.font;
        int x = px(), y = py();

        // panel
        RoundRects.outlined(p, x, y, PW, PH, 8, PANEL_BORDER, r -> PANEL);
        // aksen oranye di atas panel
        RoundRects.fill(p, x + PAD, y + 8, 3, 12, 1, ORANGE);
        g.drawString(f, "Target HUD", x + PAD + 8, y + 10, ORANGE);
        String hint = "/targethud";
        g.drawString(f, hint, x + PW - PAD - f.width(hint), y + 10, MUTED);
        p.fill(x + PAD, y + 26, x + PW - PAD, y + 27, PANEL_BORDER);

        // GAYA
        section(g, "GAYA", x + PAD, y + 34);
        HudStyle[] styles = HudStyle.values();
        String[] names = {"Default", "Classic", "Glass"};
        for (int i = 0; i < styles.length; i++) {
            boolean sel = cfg.style == styles[i];
            boolean hover = inside(mx, my, chipX(i), chipY(), chipW(), 20);
            int bg = sel ? ORANGE : (hover ? 0xFF3A2C1C : CHIP);
            RoundRects.fill(p, chipX(i), chipY(), chipW(), 20, 5, bg);
            int col = sel ? 0xFF1A1007 : TEXT;
            g.drawString(f, names[i], chipX(i) + (chipW() - f.width(names[i])) / 2, chipY() + 6, col, false);
        }

        // SUDUT
        section(g, "SUDUT", x + PAD, y + 74);
        String rv = cfg.radius == 0 ? "Lancip" : (cfg.radius >= MAX_RADIUS ? "Bulat" : cfg.radius + " px");
        g.drawString(f, rv, x + PW - PAD - f.width(rv), y + 74, ORANGE_SOFT);
        slider(p, radiusTrackY(), cfg.radius / (float) MAX_RADIUS, drag == Drag.RADIUS);

        // UKURAN
        section(g, "UKURAN", x + PAD, y + 106);
        String sv = Math.round(cfg.scale * 100) + "%";
        g.drawString(f, sv, x + PW - PAD - f.width(sv), y + 106, ORANGE_SOFT);
        slider(p, scaleTrackY(), (cfg.scale - 0.5f) / 1.5f, drag == Drag.SCALE);

        g.drawString(f, "Seret kartu HUD untuk memindahkan", x + PAD, y + 138, MUTED);

        // tombol
        boolean hr = inside(mx, my, resetX(), btnY(), resetW(), 20);
        RoundRects.outlined(p, resetX(), btnY(), resetW(), 20, 5, hr ? ORANGE : ORANGE_DARK, r -> hr ? 0xFF2E2012 : CHIP);
        g.drawString(f, "Reset", resetX() + (resetW() - f.width("Reset")) / 2, btnY() + 6, TEXT, false);
        boolean hd = inside(mx, my, doneX(), btnY(), doneW(), 20);
        RoundRects.fill(p, doneX(), btnY(), doneW(), 20, 5, hd ? ORANGE_SOFT : ORANGE);
        g.drawString(f, "Selesai", doneX() + (doneW() - f.width("Selesai")) / 2, btnY() + 6, 0xFF1A1007, false);

        // pratinjau kartu HUD (di atas segalanya) + garis bantu saat digeser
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

    private void section(GuiGraphics g, String label, int x, int y) {
        g.drawString(this.font, label, x, y, MUTED, false);
    }

    private void slider(RoundRects.Painter p, int ty, float t, boolean active) {
        t = Math.max(0f, Math.min(1f, t));
        int x = trackX(), w = trackW();
        RoundRects.fill(p, x, ty, w, 6, 3, TRACK);
        int fw = Math.max(6, Math.round(w * t));
        RoundRects.fill(p, x, ty, fw, 6, 3, active ? ORANGE_SOFT : ORANGE);
        int kx = x + Math.round((w - 10) * t);
        RoundRects.fill(p, kx, ty - 3, 10, 12, 5, active ? 0xFFFFFFFF : 0xFFFFE2BF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- input ----------
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);

        for (int i = 0; i < HudStyle.values().length; i++) {
            if (inside(mx, my, chipX(i), chipY(), chipW(), 20)) {
                cfg.style = HudStyle.values()[i];
                cfg.save();
                return true;
            }
        }
        if (inside(mx, my, trackX() - 4, radiusTrackY() - 5, trackW() + 8, 16)) {
            drag = Drag.RADIUS; updateSlider(mx); return true;
        }
        if (inside(mx, my, trackX() - 4, scaleTrackY() - 5, trackW() + 8, 16)) {
            drag = Drag.SCALE; updateSlider(mx); return true;
        }
        if (inside(mx, my, resetX(), btnY(), resetW(), 20)) {
            cfg.resetAll(); cfg.save(); return true;
        }
        if (inside(mx, my, doneX(), btnY(), doneW(), 20)) {
            onClose(); return true;
        }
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
        switch (drag) {
            case RADIUS, SCALE -> { updateSlider(mx); return true; }
            case CARD -> {
                TargetHudRenderer.Rect r = cardRect();
                int nx = (int) mx - grabDx, ny = (int) my - grabDy;
                float cx = (nx + r.w() / 2f) / width;
                float cy = ny / (float) height;
                if (Math.abs(cx - 0.5f) < 0.012f) cx = 0.5f; // tempel ke tengah
                cfg.x = Math.max(0f, Math.min(1f, cx));
                cfg.y = Math.max(0f, Math.min(1f, cy));
                return true;
            }
            default -> { return super.mouseDragged(event, dx, dy); }
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drag != Drag.NONE) {
            drag = Drag.NONE;
            cfg.sanitize();
            cfg.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void updateSlider(double mx) {
        float t = (float) Math.max(0, Math.min(1, (mx - trackX()) / trackW()));
        if (drag == Drag.RADIUS) {
            cfg.radius = Math.round(t * MAX_RADIUS);
        } else if (drag == Drag.SCALE) {
            cfg.scale = Math.round((0.5f + t * 1.5f) * 20f) / 20f; // kelipatan 5%
        }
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
