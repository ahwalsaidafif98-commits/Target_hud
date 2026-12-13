package com.targethud.mixin;

import com.targethud.TargetTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menangkap kerusakan dari panah/proyektil milik pemain sebagai target. */
@Mixin(ClientPacketListener.class)
public abstract class DamageEventMixin {
    @Shadow private ClientLevel level;

    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void targethud$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (this.level == null || mc.player == null) return;
        if (packet.sourceCauseId() != mc.player.getId()) return;
        Entity victim = this.level.getEntity(packet.entityId());
        if (victim instanceof LivingEntity le && victim != mc.player) TargetTracker.set(le);
    }
}
