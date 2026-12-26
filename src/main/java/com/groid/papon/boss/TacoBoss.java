package com.groid.papon.boss;

import com.groid.papon.PaponConfig;
import com.groid.papon.PaponMod;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.groid.papon.journey.TacoLine;
import com.groid.papon.journey.TacoTruckScene;
import com.groid.papon.registry.ModEntities;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where the boss fight starts. The Wandering Papon hands his Taco Coupon through the window, and there and then
 * {@link #startFight} swaps the taquero for {@link PaponBossEntity}, still in his disguise: he plays the unmasking himself
 * (BossState.TRUCK), then leaps out of the serving window over your head, with his van parked beside the truck.
 */
public final class TacoBoss {
    private TacoBoss() {}

    /** The coupon is in his hand: the taquero becomes the boss, in the same spot, and the unmasking begins. */
    public static void startFight(ServerLevel level, TacoVendorEntity vendor) {
        TacoLine line = vendor.getLine();
        CaravanEntity van = line != null ? TacoTruckScene.parkVan(level, line) : null;
        Vec3 from = vendor.position();
        Vec3 to = line != null
                ? line.slot(0).add(Vec3.atLowerCornerOf(line.out().getNormal()).scale(5.6)).subtract(Vec3.atLowerCornerOf(line.side().getNormal()).scale(1.2))
                : from.add(vendor.getLookAngle().multiply(6, 0, 6));
        PaponBossEntity boss = spawn(level, from, vendor.getYRot(), van);
        if (boss == null) return;
        boss.begin(from, to, van);
        if (line != null) boss.setTruck(line);
        vendor.discard();
        PaponMod.LOG.info("[boss] Chef Papon has the coupon at {} (van {})", boss.blockPosition(), van == null ? "none" : van.blockPosition());
    }

    /** Scene 8 (boss/ShopScene): his ghost at the window he has always had, once everyone he called back is standing at it; {@code then} when it is over. */
    public static boolean openShop(ServerLevel level, TacoLine line, Runnable then) {
        PaponBossEntity boss = spawn(level, line.slot(0), line.out().toYRot(), null);
        if (boss == null) return false;
        boss.setPersistenceRequired();
        boss.openShop(line, then);
        PaponMod.LOG.info("[boss] his ghost opens the truck at {}", boss.blockPosition());
        return true;
    }

    /** A boss right here, no truck needed (/papon boss). */
    @Nullable
    public static PaponBossEntity spawnHere(ServerLevel level, Vec3 at, float yaw, @Nullable CaravanEntity van) {
        PaponBossEntity boss = spawn(level, at, yaw, van);
        if (boss != null) boss.beginHere(van);
        return boss;
    }

    @Nullable
    private static PaponBossEntity spawn(ServerLevel level, Vec3 at, float yaw, @Nullable CaravanEntity van) {
        PaponBossEntity boss = ModEntities.PAPON_BOSS.get().create(level);
        if (boss == null) return null;
        var hp = boss.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(PaponConfig.BOSS_HEALTH.get());
        boss.setHealth(boss.getMaxHealth());
        boss.moveTo(at.x, at.y, at.z, yaw, 0);
        boss.setYHeadRot(yaw);
        boss.setYBodyRot(yaw);
        level.addFreshEntity(boss);
        return boss;
    }
}
