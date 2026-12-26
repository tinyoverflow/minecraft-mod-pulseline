package me.tinyoverflow.pulseline.mixin;

import me.tinyoverflow.pulseline.Fights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the name of a mob while its bar already shows it. Both would be at the same place. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void pulseline$name(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo info) {
        if (state.nameTag != null && Fights.INSTANCE.showsName(entity)) state.nameTag = null;
    }
}
