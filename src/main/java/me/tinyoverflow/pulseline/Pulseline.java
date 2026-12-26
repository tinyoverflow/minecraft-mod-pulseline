package me.tinyoverflow.pulseline;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public final class Pulseline implements ClientModInitializer {
    public static final String ID = "pulseline";

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(Fights.INSTANCE::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath(ID, "bars"), Fights.INSTANCE::draw);
    }
}
