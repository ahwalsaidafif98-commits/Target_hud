package com.targethud;

public enum HudStyle {
    DEFAULT("Default"),
    CLASSIC("Classic (hitam)"),
    LIQUID_GLASS("Liquid Glass");

    public final String label;

    HudStyle(String label) { this.label = label; }

    public HudStyle next() {
        HudStyle[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
