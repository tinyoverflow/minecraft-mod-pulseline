package me.tinyoverflow.pulseline.mixin;

import me.tinyoverflow.pulseline.Fights;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server tells who was hurt and by whom, before it sends the new life. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "handleDamageEvent", at = @At("HEAD"))
    private void pulseline$hurt(DamageSource source, CallbackInfo info) {
        if ((Object) this instanceof Mob mob && mob.level().isClientSide()) Fights.INSTANCE.hurt(mob, source);
    }
}
