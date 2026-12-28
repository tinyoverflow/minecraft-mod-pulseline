package me.tinyoverflow.pulseline.gametest.film.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MouseHandler.class)
public interface MouseHandlerInvoker {
    @Invoker("onMove")
    void film$onMove(long window, double x, double y, double deltaX, double deltaY);
}
