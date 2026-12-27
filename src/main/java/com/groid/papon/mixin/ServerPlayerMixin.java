package com.groid.papon.mixin;

import com.groid.papon.fight.Fight;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A blow of his in the fight goes in before any blade has its say (2026-12-27: Simply Swords turns blows aside right at the top of this method, where no event ever hears of it; one player in four blows, another
 * in nine out of ten). First of all the mixins here, hence the priority.
 */
@Mixin(value = ServerPlayer.class, priority = 1)
public abstract class ServerPlayerMixin extends Player {
    private ServerPlayerMixin(Level level, BlockPos at, float yaw, GameProfile who) { super(level, at, yaw, who); }

    @Inject(method = {"m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z", "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void papon$lands(DamageSource source, float amount, CallbackInfoReturnable<Boolean> answer) {
        if (Fight.lands((ServerPlayer) (Object) this, source) && !isInvulnerableTo(source)) answer.setReturnValue(super.hurt(source, amount));
    }
}
