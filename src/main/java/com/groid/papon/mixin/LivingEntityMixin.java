package com.groid.papon.mixin;

import com.groid.papon.fight.Fight;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blades that bring whoever holds them back to life do it where a totem would, without one: in the fight they are charms like any other (Fight.saved). Last of all the mixins here: it hears their answers too. */
@Mixin(value = LivingEntity.class, priority = 2000)
public abstract class LivingEntityMixin {
    @Inject(method = {"m_21262_(Lnet/minecraft/world/damagesource/DamageSource;)Z", "checkTotemDeathProtection(Lnet/minecraft/world/damagesource/DamageSource;)Z"}, at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void papon$saved(DamageSource source, CallbackInfoReturnable<Boolean> answer) {
        if (answer.getReturnValueZ() && (Object) this instanceof ServerPlayer p && !Fight.saved(p)) answer.setReturnValue(false);
    }
}
