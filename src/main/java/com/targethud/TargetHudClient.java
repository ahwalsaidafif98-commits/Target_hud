package com.targethud;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TargetHudClient implements ClientModInitializer {
    public static final String MOD_ID = "targethud";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static boolean openSettings;

    @Override
    public void onInitializeClient() {
        HudConfig.get();

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity le) TargetTracker.set(le);
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            TargetTracker.tick();
            if (openSettings) {
                openSettings = false;
                mc.setScreen(new TargetHudScreen(mc.screen));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> TargetTracker.clear());

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath(MOD_ID, "target_hud"),
                (g, delta) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.screen instanceof TargetHudScreen) return; // pratinjau digambar layar pengaturan
                    TargetHudRenderer.renderLive(g);
                });

        // /targethud membuka pengaturan (dibuka di tick berikutnya agar chat tidak menutupnya)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(ClientCommandManager.literal("targethud").executes(ctx -> {
                    openSettings = true;
                    return Command.SINGLE_SUCCESS;
                })));
    }
}
