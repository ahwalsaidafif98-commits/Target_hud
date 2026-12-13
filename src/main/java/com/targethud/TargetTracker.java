package com.targethud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** Menyimpan target terakhir yang diserang dan nyawanya (dengan animasi halus). */
public final class TargetTracker {
    private static final long TIMEOUT_MS = 4000L;

    private static LivingEntity target;
    private static long lastHitMs;
    private static float shown = 1f;
    private static float after = 1f;

    private TargetTracker() {}

    public static LivingEntity target() { return target; }
    public static float shown() { return shown; }
    public static float after() { return after; }

    public static void set(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        if (e == null || e == mc.player) return;
        if (e != target) {
            target = e;
            shown = ratio(e);
            after = shown;
        }
        lastHitMs = System.currentTimeMillis();
    }

    public static void clear() { target = null; }

    public static float ratio(LivingEntity e) {
        float max = Math.max(1f, e.getMaxHealth());
        return Math.max(0f, Math.min(1f, e.getHealth() / max));
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { clear(); return; }
        LivingEntity t = target;
        if (t == null) return;
        if (t.isRemoved() || System.currentTimeMillis() - lastHitMs > TIMEOUT_MS) { clear(); return; }
        float r = ratio(t);
        shown += (r - shown) * 0.35f;
        if (Math.abs(r - shown) < 0.002f) shown = r;
        if (after > shown) after += (shown - after) * 0.08f; else after = shown;
    }
}
