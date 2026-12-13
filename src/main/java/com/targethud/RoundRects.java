package com.targethud;

import java.util.function.IntUnaryOperator;

/**
 * Persegi dengan sudut bisa diatur (0 = lancip, besar = bulat/pil), digambar per baris.
 * Tidak bergantung pada API Minecraft apa pun supaya mudah dipakai di semua versi.
 */
public final class RoundRects {
    private RoundRects() {}

    /** Menerima persegi isi (x2/y2 eksklusif), sama seperti GuiGraphics.fill. */
    public interface Painter {
        void fill(int x1, int y1, int x2, int y2, int argb);
    }

    /** Berapa piksel baris ke-row harus dipotong dari tepi kiri/kanan karena sudut. */
    public static int inset(int radius, int row, int h) {
        int r = Math.min(radius, h / 2);
        if (r <= 0) return 0;
        int i = row < h - 1 - row ? row : h - 1 - row; // jarak ke tepi atas/bawah terdekat
        if (i >= r) return 0;
        double dy = r - i - 0.5;
        double dx = Math.sqrt(r * (double) r - dy * dy);
        return (int) Math.round(r - dx);
    }

    public static void fill(Painter p, int x, int y, int w, int h, int radius, int argb) {
        fillRows(p, x, y, w, h, radius, row -> argb);
    }

    public static void fillRows(Painter p, int x, int y, int w, int h, int radius, IntUnaryOperator rowColor) {
        for (int row = 0; row < h; row++) {
            int ins = inset(radius, row, h);
            p.fill(x + ins, y + row, x + w - ins, y + row + 1, rowColor.applyAsInt(row));
        }
    }

    /** Isi + garis tepi 1 piksel tanpa tumpang tindih (aman untuk warna transparan). */
    public static void outlined(Painter p, int x, int y, int w, int h, int radius,
                                int border, IntUnaryOperator rowFill) {
        if (w < 3 || h < 3) { fillRows(p, x, y, w, h, radius, rowFill); return; }
        int ih = h - 2;
        int ir = Math.max(0, Math.min(radius, h / 2) - 1);
        for (int row = 0; row < h; row++) {
            int outer = inset(radius, row, h);
            if (row == 0 || row == h - 1) {
                p.fill(x + outer, y + row, x + w - outer, y + row + 1, border);
                continue;
            }
            int inner = 1 + inset(ir, row - 1, ih);
            if (inner < outer + 1) inner = outer + 1;
            p.fill(x + outer, y + row, x + inner, y + row + 1, border);
            p.fill(x + w - inner, y + row, x + w - outer, y + row + 1, border);
            if (rowFill != null) {
                p.fill(x + inner, y + row, x + w - inner, y + row + 1, rowFill.applyAsInt(row));
            }
        }
    }

    public static int argb(int a, int r, int g, int b) {
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
    }

    public static int withAlpha(int argb, int a) {
        return (a & 255) << 24 | (argb & 0xFFFFFF);
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 255) + (((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t);
        int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return argb(a, r, g, b);
    }
}
