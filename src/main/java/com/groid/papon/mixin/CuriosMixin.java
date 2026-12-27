package com.groid.papon.mixin;

import com.groid.papon.fight.Fight;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Charms sleep in his fight (2026-12-27). The pack has some hundreds of them (they dodge, stop the world, stand a copy in for you, dash, jump three blocks), each with its own way of doing it; every one of
 * them asks Curios what is being worn, and while the fight is on the answer is nothing. They stay where they are: nothing is taken off, moved or saved differently.
 */
@Pseudo
@Mixin(targets = "top.theillusivec4.curios.mixin.CuriosImplMixinHooks", remap = false)
public abstract class CuriosMixin {
    @Inject(method = "getCuriosInventory", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void papon$asleep(LivingEntity wearer, CallbackInfoReturnable<LazyOptional<?>> answer) {
        if (Fight.charmless(wearer)) answer.setReturnValue(LazyOptional.empty());
    }
}
