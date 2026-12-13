package com.targethud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.world.entity.LivingEntity;

/** Menggambar kartu Target HUD sesuai gaya, sudut, skala dan posisi di konfigurasi. */
public final class TargetHudRenderer {
    public static final int HEIGHT = 34;
    private static final int ICON = 22;
    private static final int MIN_WIDTH = 130;
    public static final String PREVIEW_NAME = "TargetPlayer";

    private TargetHudRenderer() {}

    public record Rect(int x, int y, int w, int h) {
        public boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public static int cardWidth(Font font, String name) {
        return Math.max(MIN_WIDTH, 34 + font.width(name) + 10);
    }

    /** Posisi kartu di layar (sudah termasuk skala). */
    public static Rect bounds(int sw, int sh, int cardW) {
        HudConfig c = HudConfig.get();
        int w = Math.round(cardW * c.scale);
        int h = Math.round(HEIGHT * c.scale);
        int px = Math.round(c.x * sw - w / 2f);
        int py = Math.round(c.y * sh);
        px = Math.max(0, Math.min(sw - w, px));
        py = Math.max(0, Math.min(sh - h, py));
        return new Rect(px, py, w, h);
    }

    public static void renderLive(GuiGraphics g) {
        LivingEntity t = TargetTracker.target();
        if (t == null) return;
        draw(g, t.getName().getString(), TargetTracker.shown(), TargetTracker.after(), t);
    }

    public static void renderPreview(GuiGraphics g) {
        draw(g, PREVIEW_NAME, 0.72f, 0.85f, null);
    }

    private static void draw(GuiGraphics g, String name, float ratio, float afterRatio, LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        HudConfig cfg = HudConfig.get();
        int cw = cardWidth(font, name);
        Rect r = bounds(g.guiWidth(), g.guiHeight(), cw);

        g.pose().pushMatrix();
        g.pose().translate((float) r.x(), (float) r.y());
        g.pose().scale(cfg.scale, cfg.scale);

        RoundRects.Painter p = g::fill;
        int rad = cfg.radius;
        drawBackground(p, cw, rad, cfg.style);

        int textColor = 0xFFFFFFFF;
        // ikon
        int ix = 6, iy = (HEIGHT - ICON) / 2;
        if (entity instanceof AbstractClientPlayer ap) {
            PlayerFaceRenderer.draw(g, ap.getSkin(), ix, iy, ICON);
        } else {
            RoundRects.fill(p, ix, iy, ICON, ICON, Math.min(rad, ICON / 2), 0x66000000);
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            g.drawString(font, initial, ix + (ICON - font.width(initial)) / 2, iy + (ICON - 8) / 2, textColor);
        }

        // nama + bar + persen
        int tx = 34;
        g.drawString(font, name, tx, 6, textColor);
        int barW = cw - tx - 8;
        int barH = 5;
        int barY = 18;
        int barR = Math.min(rad, barH / 2 + 1);
        RoundRects.fill(p, tx, barY, barW, barH, barR, 0x66000000);
        int afterW = Math.round(barW * afterRatio);
        if (afterW > 0) RoundRects.fill(p, tx, barY, afterW, barH, barR, 0xAAFFFFFF);
        int hpW = Math.round(barW * ratio);
        if (hpW > 0) RoundRects.fill(p, tx, barY, hpW, barH, barR, healthColor(ratio));
        g.drawString(font, Math.round(ratio * 100) + "%", tx, 25, 0xFFDDDDDD);

        g.pose().popMatrix();
    }

    private static int healthColor(float ratio) {
        int red = 0xFFE5483C, yellow = 0xFFF2C230, green = 0xFF4CD964;
        return ratio < 0.5f
                ? RoundRects.lerpColor(red, yellow, ratio * 2f)
                : RoundRects.lerpColor(yellow, green, (ratio - 0.5f) * 2f);
    }

    private static void drawBackground(RoundRects.Painter p, int w, int rad, HudStyle style) {
        int h = HEIGHT;
        switch (style) {
            case CLASSIC -> {
                // warna bisa diatur (default hitam), tepi sedikit lebih terang
                int bg = HudConfig.get().classicColor;
                int border = RoundRects.lerpColor(RoundRects.withAlpha(bg, 255), 0xFFFFFFFF, 0.3f);
                RoundRects.outlined(p, 0, 0, w, h, rad, border, row -> bg);
            }
            case LIQUID_GLASS -> {
                // bayangan lembut
                for (int i = 3; i >= 1; i--) {
                    RoundRects.fill(p, -i, -i + 1, w + 2 * i, h + 2 * i, rad + i, 0x0A000000);
                }
                // isi bening: lebih terang di atas, lebih redup di bawah
                RoundRects.outlined(p, 0, 0, w, h, rad, 0x88FFFFFF,
                        row -> RoundRects.lerpColor(0x40FFFFFF, 0x14FFFFFF, row / (float) (h - 1)));
                // kilau tipis di bagian atas
                int ins = Math.max(rad, 3);
                if (w - 2 * ins > 0) p.fill(ins, 1, w - ins, 2, 0x55FFFFFF);
            }
            default -> RoundRects.fill(p, 0, 0, w, h, rad, 0x54000000);
        }
    }
}
