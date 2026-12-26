package me.tinyoverflow.pulseline.mixin;

import me.tinyoverflow.pulseline.Fights;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server only tells about a critical hit with the particles for it. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "handleAnimate", at = @At("TAIL"))
    private void pulseline$critical(ClientboundAnimatePacket packet, CallbackInfo info) {
        if (packet.getAction() == ClientboundAnimatePacket.CRITICAL_HIT) Fights.INSTANCE.critical(packet.getId());
    }
}
