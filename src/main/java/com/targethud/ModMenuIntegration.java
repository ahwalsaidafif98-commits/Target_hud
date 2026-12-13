package com.targethud;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Tombol "Konfigurasi" di Mod Menu membuka layar pengaturan Target HUD. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return TargetHudScreen::new;
    }
}
