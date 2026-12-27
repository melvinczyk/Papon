package com.groid.papon.boss;

import com.groid.papon.PaponMod;
import com.groid.papon.entity.npc.GerbinEntity;
import com.groid.papon.item.RequintoItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Whoever beat him and has not had their due. Between his fall and Gerbin's pillow are his death, the credits and the finale, a quarter of an hour: somebody whose game went down in it came back to nothing,
 * and with the server it was all of them. They are written down as he falls and crossed out as it is given; whoever is not there for it has it as they come back.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID)
public final class Winners extends SavedData {
    private static final String NAME = "papon_winners";
    /** Theirs is on its way (the credits, the finale): not at the door as well. */
    private static final Set<UUID> SOON = new HashSet<>();

    private final Set<UUID> owed = new HashSet<>();

    private static Winners get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(t -> {
            Winners w = new Winners();
            for (Tag id : t.getList("Owed", Tag.TAG_INT_ARRAY)) w.owed.add(NbtUtils.loadUUID(id));
            return w;
        }, Winners::new, NAME);
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        for (UUID id : owed) l.add(NbtUtils.createUUID(id));
        t.put("Owed", l);
        return t;
    }

    /** He has fallen, and they were there. */
    public static void fell(MinecraftServer server, Collection<UUID> who) {
        Winners w = get(server);
        if (w.owed.addAll(who)) w.setDirty();
        SOON.addAll(who);
    }

    /** It is being given now: those of them who are here, as they are now (not as they were before they died or came back). The rest have it when they come back. */
    public static List<ServerPlayer> here(MinecraftServer server, Collection<UUID> who) {
        Winners w = get(server);
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID id : who) {
            SOON.remove(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            l.add(p);
            w.owed.remove(id);
        }
        w.setDirty();
        return l;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || SOON.contains(p.getUUID())) return;
        Winners w = get(p.server);
        if (!w.owed.remove(p.getUUID())) return;
        w.setDirty();
        GerbinEntity.post(p);
        RequintoItem.give(p);
        PaponMod.LOG.info("[boss] {} beat him and was not there for the end of it: has it now", p.getGameProfile().getName());
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppedEvent event) { SOON.clear(); }
}
