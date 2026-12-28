package com.groid.papon.fight;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.fx.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Summoner Scrolls in his fight (2026-12-28, the user: no summons in it): a scroll does nothing in the hands of anybody who is in it (nothing is spent), and whatever was summoned already, or comes out of a
 * summoner's arrow, goes up in smoke. By name: the mod is not needed. Its own mobs are of its namespace; everybody else's mobs it calls up it marks with a tag.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID)
public final class Scrolls {
    private Scrolls() {}

    private static final String MOD = "summonerscrolls", SUMMONED = "summonerscrolls.summon";

    static boolean summoned(Entity e) { return e.getTags().contains(SUMMONED) || EntityType.getKey(e.getType()).getNamespace().equals(MOD); }

    static void sweep(ServerLevel level, PaponBossEntity boss, double far) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, boss.getBoundingBox().inflate(far, 64, far), Scrolls::summoned)) {
            Fx.smoke(level, e.position().add(0, e.getBbHeight() * 0.5, 0), 5, 0.4, 0.8F, 0xEDE6DA);
            e.ejectPassengers();
            e.discard();
        }
    }

    private static boolean refused(Player p, ItemStack held) {
        var id = ForgeRegistries.ITEMS.getKey(held.getItem());
        return id != null && id.getNamespace().equals(MOD) && (Fight.of(p) != null || Fight.charmless(p));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!refused(event.getEntity(), event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseOn(PlayerInteractEvent.RightClickBlock event) {
        if (!refused(event.getEntity(), event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }
}
