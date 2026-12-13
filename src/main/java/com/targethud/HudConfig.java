package com.targethud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static HudConfig instance;

    public HudStyle style = HudStyle.DEFAULT;
    /** 0 = lancip, makin besar makin bulat. */
    public int radius = 4;
    public float scale = 1.0f;
    /** Posisi tengah kartu (0..1 dari lebar layar). */
    public float x = 0.5f;
    /** Posisi atas kartu (0..1 dari tinggi layar). */
    public float y = 0.05f;
    /** Warna latar gaya Classic (ARGB). Default hitam. */
    public int classicColor = 0xF2000000;

    public static HudConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("target-hud.json");
    }

    private static HudConfig load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                HudConfig c = GSON.fromJson(Files.readString(p), HudConfig.class);
                if (c != null) { c.sanitize(); return c; }
            }
        } catch (Exception e) {
            TargetHudClient.LOGGER.warn("Gagal membaca target-hud.json, memakai default", e);
        }
        return new HudConfig();
    }

    public void sanitize() {
        if (style == null) style = HudStyle.DEFAULT;
        radius = Math.max(0, Math.min(16, radius));
        scale = Math.max(0.5f, Math.min(2.0f, scale));
        x = Math.max(0f, Math.min(1f, x));
        y = Math.max(0f, Math.min(1f, y));
    }

    public void resetAll() {
        HudConfig d = new HudConfig();
        style = d.style; radius = d.radius; scale = d.scale; x = d.x; y = d.y; classicColor = d.classicColor;
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException e) {
            TargetHudClient.LOGGER.warn("Gagal menyimpan target-hud.json", e);
        }
    }
}
