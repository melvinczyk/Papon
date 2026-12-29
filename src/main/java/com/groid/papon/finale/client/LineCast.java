package com.groid.papon.finale.client;

import com.groid.papon.client.dev.FinalePerf;
import com.groid.cine.fx.Actor;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.finale.Puppet;
import com.groid.papon.finale.Room;
import com.groid.papon.finale.Rope;
import com.groid.papon.finale.Show;
import com.groid.papon.registry.ModEntities;
import com.groid.papon.vehicle.CaravanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Act III's line in the game (finale/Rope, docs/FINALE.md §7): every one of {@link Rope#CAST} a client-side copy of the pack's own mob by
 * its id (the vanilla stand-in, {@link Rope.Who#fallback}, when its mod is not loaded), never added to the level; placed, turned, sized
 * and acted from the blocking each frame. The mods' own animations are driven through their public state where they have one, by
 * reflection (a mod updated out from under it only loses the act, never the scene): the Mutant Zombies' slam (and their legs as they
 * walk), the Nehemoth's roar, the seagull's wings and peck, the trumpeter's clips and lip sync. Also the Skyline parked beside the van, and the forecourt's props.
 */
public final class LineCast {
    private LineCast() {}

    private static final Map<String, Entity> CAST = new HashMap<>();
    @Nullable private static CaravanEntity skyline;
    @Nullable private static Object castIn;
    private static float last;

    static void cast() {
        Level level = Minecraft.getInstance().level;
        if (level == null || castIn == level) return;
        castIn = level;
        CAST.clear();
        if (skyline == null) skyline = ModEntities.CARAVAN.get().create(level);
        if (skyline != null) skyline.setSkyline(true);
    }

    /** Its body, made the first time it is asked for (client/Ahead asks for all of them while Act I plays), or null: neither its mod nor a stand-in. */
    @Nullable
    static Entity of(Rope.Who w) {
        cast();
        Level level = Minecraft.getInstance().level;
        if (level == null || CAST.containsKey(w.name())) return CAST.get(w.name());
            Entity e = w.id().equals("papon:mariachi") ? MariachiEntity.actor(level, BandRole.byId(w.variant()), BandState.READY) : create(level, w.id());
            // Act IV's Papons (the roadie, the bartender, the girls): the mourners' rig, hat and size from the variant
            if (e instanceof com.groid.papon.finale.FinaleActorEntity f) f.look(w.variant() / 1000, w.variant() % 1000);
            if (e == null && !w.fallback().isEmpty()) e = create(level, w.fallback());
            if (e == null) { CAST.put(w.name(), null); return null; }
            if (e instanceof Slime s) s.setSize(Math.max(1, w.variant()), false);
            if (e instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            CAST.put(w.name(), e);
            if (!w.name().startsWith("crowd")) com.groid.papon.PaponMod.LOG.debug("[finale] cast {} as {} ({} x {})", w.name(), EntityType.getKey(e.getType()), e.getBbWidth(), e.getBbHeight());
            return e;
    }

    /** The Skyline the same. */
    static void rehearseCar(MultiBufferSource.BufferSource nowhere) {
        cast();
        if (skyline != null) Actor.draw(skyline, Vec3.ZERO, 0F, 1F, 0F, LightTexture.FULL_BRIGHT, 0F, new PoseStack(), nowhere, Vec3.ZERO, null);
    }

    /** Drawn once to nowhere: its model, its skeleton and its pictures are there when it comes on. */
    static void rehearse(Rope.Who w, MultiBufferSource.BufferSource nowhere) {
        Entity e = of(w);
        if (e == null) return;
        boolean pack = pack(e);
        if (pack) { live(e); MobActs.hold(e, w.id(), "idle", 0); }
        for (String clip : pack ? new String[]{"idle", "party"} : new String[]{"idle"}) {
            Actor.draw(e, Vec3.ZERO, 0F, 1F, 0F, LightTexture.FULL_BRIGHT, 0F, new PoseStack(), pack ? MobActs.bent(nowhere, e, w.id(), clip, 0) : nowhere, Vec3.ZERO, null);
            if (pack) MobActs.straighten(e);
        }
    }

    static void uncast() {
        castIn = null;
        CAST.clear();
        PLACE.clear();
        FAR.clear();
        LIVED.clear();
        DID.clear();
        skyline = null;
    }

    @Nullable
    private static Entity create(Level level, String id) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
        if (type == null || !ForgeRegistries.ENTITY_TYPES.containsKey(new ResourceLocation(id))) return null;
        try {
            return type.create(level);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Where one of the line's sounds comes from: its chest. */
    static Vec3 chest(String name, float t) {
        Rope.Who w = Rope.who(name);
        Rope.Act a = w.act(t);
        return a.at().add(0, w.h() * w.scale() * a.size() * 0.7, 0);
    }

    static void draw(float time, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        long clock = FinalePerf.now();
        cast();
        FinalePerf.part("cast", clock);
        clock = FinalePerf.now();
        int ticks = (int) Math.min(3, Math.max(0, Math.floor(time) - Math.floor(last)));
        last = time;
        List<Puppet.Drawn> puppets = PuppetRenderer.shown(time);
        java.util.Set<String> posed = new java.util.HashSet<>();
        for (Puppet.Drawn d : puppets) posed.add(d.who());
        FinalePerf.part("puppets posed", clock);
        clock = FinalePerf.now();
        // everybody's light first (each has a texel of the light map: FinaleLight), then everybody
        FinaleLight.people(time);
        List<Rope.Prop> props = Rope.props(time);
        int[] by = new int[props.size()];
        for (int i = 0; i < by.length; i++) { Vec3 at = props.get(i).at(); by[i] = props.get(i).mesh().equals("banner") ? LightTexture.FULL_BRIGHT : FinaleLight.light(at, at.add(0, 0.5, 0), true); }
        List<Shown> shown = new ArrayList<>();
        for (Rope.Who w : Rope.CAST) {
            // the crowd stand where they stand: out of the picture, nothing of theirs is worked out
            boolean extra = w.name().startsWith("crowd");
            if (extra) {
                Vec3 place = PLACE.computeIfAbsent(w.name(), k -> w.at().apply(-1F).at());
                if (!FinaleLight.sees(place, Math.max(w.hx(), w.hz()), w.h()) || time >= com.groid.papon.finale.Ofrenda.SHUT && !FinaleLight.seesIn(place, Math.max(w.hx(), w.hz()), w.h(), cam)) continue;
            }
            Entity e = of(w);
            // posed by the show itself (the four, Ignis, Orion, Helvar... and the horn section): never the mob as well. (2026-12-22, the user: "all the bosses have their real mob inside of them
            // with their AI": only Ignis was left out here, the preview leaves out all of them)
            if (e == null || posed.contains(w.name())) continue;
            Rope.Act a = w.act(time);
            if (!a.shown() || a.anim().equals("horn")) continue;
            // nor is anybody else drawn who is not in it (but one that is in the middle of its mod's own animation: that has to have run)
            if (!extra && (!pack(e) || MobActs.steady(w.id(), a.anim().isEmpty() ? "idle" : a.anim())) && !(FinaleLight.sees(a.at(), Math.max(w.hx(), w.hz()) * w.scale() * a.size() * 1.6, w.h() * w.scale() * a.size())
                    && FinaleLight.seesIn(a.at(), Math.max(w.hx(), w.hz()) * w.scale() * a.size() * 1.6, w.h() * w.scale() * a.size(), cam))) continue;
            shown.add(new Shown(w, e, a, Show.own(w.name(), time) ? LightTexture.FULL_BRIGHT : FinaleLight.light(a.at(), Room.litFrom(a.at()), true)));
        }
        int parked = FinaleLight.light(Rope.SKYLINE, Rope.SKYLINE.add(0, 1, 0), true);
        FinalePerf.part("blocking and light", clock);
        clock = FinalePerf.now();
        buffers.endBatch();
        FinaleLight.lit();
        if (skyline != null && time >= com.groid.papon.finale.Ofrenda.COAST && FinaleLight.seesCar(Rope.SKYLINE, 0F, 1, cam)) Actor.draw(skyline, Rope.SKYLINE, 0F, 1F, time, parked, 0F, pose, buffers, cam, null);
        Far.picture();
        int one = 0;
        Batch all = Batch.ALL.with(buffers);
        for (int i = 0; i < by.length; i++) {
            Rope.Prop p = props.get(i);
            OfrendaScript.drawProp(pose, all, cam, p.mesh(), p.at(), p.yaw(), p.pitch(), p.roll(), p.scale(), by[i]);
        }
        FinalePerf.part("props", clock);
        for (Shown s : shown) {
            clock = FinalePerf.now();
            long all0 = clock;
            Entity e = s.e;
            Rope.Who w = s.w;
            Rope.Act a = s.a;
            boolean pack = pack(e);
            String clip = a.anim().isEmpty() ? "idle" : a.anim();
            float into = Math.max(0, time - a.since());
            // (the back of the hall, where the machine is slow: as it was a picture or two ago)
            boolean extra = w.name().startsWith("crowd");
            int keeps = extra ? Far.keeps(a.at().distanceTo(cam)) : 1;
            Far far = keeps == 1 ? null : FAR.computeIfAbsent(w.name(), k -> new Far());
            if (far != null && far.never()) far = null;
            if (far != null && (Far.picture + one++) % keeps != 0 && far.good(keeps + 1, a.at(), time)) {
                far.again(all, pose, cam, s.light);
                FinalePerf.part("crowd again", clock);
                continue;
            }
            MultiBufferSource.BufferSource to = far == null ? all : far.record(all, a.at(), s.light, time);
            Did did = pack ? did(w.name(), clip, a.since(), time) : null;
            float in = did == null || did.was == null ? 1 : Math.min(1, (time - did.at) / BLEND);
            // (each of the crowd a part of a tick ahead of the next: they all lived in the one picture where the tick turned over, and that one was late)
            float own = extra ? time + Math.floorMod(w.name().hashCode() * 31, 16) / 16F : time;
            int steps = ticks;
            if (extra) {
                Integer lived = LIVED.put(w.name(), (int) Math.floor(own));
                steps = lived != null && lived == (int) Math.floor(own) ? 0 : 1;
            }
            int lives = steps;
            if (pack) {
                MobActs.act(e, w.id(), clip, clip + a.since());
                // (one tick a frame for the crowd: a slow frame made up for by three of everybody's was slower still)
                for (int i = 0; i < lives; i++) { live(e); MobActs.hold(e, w.id(), clip, (int) into); }
                FinalePerf.part("mobs live", clock);
                clock = FinalePerf.now();
            }
            Actor.draw(e, a.at(), a.yaw(), w.scale() * a.size(), own, s.light, a.pitch(), pose, pack ? MobActs.bent(to, e, w.id(), clip, into, in < 1 ? did.was : null, in < 1 ? Math.max(0, time - did.wasSince) : 0, in) : to, cam, x -> act(x, w, a, time, lives));
            if (pack) MobActs.straighten(e);
            if (far != null) {
                far.keep(pose, cam);
                far.again(all, pose, cam, s.light);
            }
            FinalePerf.part(w.name().startsWith("crowd") ? "crowd drawn" : "cast drawn", clock);
            FinalePerf.who(w.id(), all0);
        }
        clock = FinalePerf.now();
        PuppetRenderer.draw(puppets, pose, all, cam);
        FinalePerf.part("puppets drawn", clock);
        clock = FinalePerf.now();
        all.flush();
        FinalePerf.part("sent", clock);
        clock = FinalePerf.now();
        buffers.endBatch();
        FinaleLight.unlit();
        FinalePerf.part("flush", clock);
        practice(time);
    }

    /** From this long before the hall is seen. */
    private static final int PRACTICE = 600;
    private static int practised;

    /**
     * Those in the hall, drawn a few a picture and thrown away while the line outside is played (2026-12-23): hundreds of them at once for the first time, by code that had never run, was half a
     * second of stutter before the doors. By then all of it has run hundreds of times.
     */
    private static void practice(float time) {
        if (!Ahead.done() || time < com.groid.papon.finale.Ofrenda.SHUT - PRACTICE || time >= com.groid.papon.finale.Ofrenda.SHUT) return;
        long clock = FinalePerf.now(), from = System.nanoTime();
        Batch all = Batch.ALL.with(Ahead.NOWHERE);
        PoseStack pose = new PoseStack();
        for (int i = 0; i < Rope.CAST.size() && System.nanoTime() - from < 1_500_000; i++) {
            Rope.Who w = Rope.CAST.get(practised++ % Rope.CAST.size());
            Entity e = of(w);
            if (e == null || !pack(e) || w.act(time).shown()) continue;
            Rope.Act a = w.act(com.groid.papon.finale.Ofrenda.SHUT + 1);
            if (!a.shown()) continue;
            String clip = a.anim().isEmpty() ? "idle" : a.anim();
            boolean extra = w.name().startsWith("crowd");
            if (extra) { live(e); MobActs.hold(e, w.id(), clip, 0); }
            Far far = extra ? FAR.computeIfAbsent(w.name(), k -> new Far()) : null;
            if (far != null && far.never()) far = null;
            Actor.draw(e, a.at(), a.yaw(), w.scale() * a.size(), time, LightTexture.FULL_BRIGHT, a.pitch(), pose, MobActs.bent(far == null ? all : far.record(all, a.at(), LightTexture.FULL_BRIGHT, time), e, w.id(), clip, time - (int) time), a.at(), null);
            MobActs.straighten(e);
            if (far != null) {
                far.keep(pose, a.at());
                far.again(all, pose, a.at(), LightTexture.FULL_BRIGHT);
                far.forget();
            }
        }
        all.drop();
        FinalePerf.part("practice", clock);
    }

    private static final Map<String, Vec3> PLACE = new HashMap<>();
    private static final Map<String, Far> FAR = new HashMap<>();
    /** The tick each of the crowd last lived. */
    private static final Map<String, Integer> LIVED = new HashMap<>();

    /** From one act into the next in this many ticks, so nobody snaps (2026-12-22, the user: "more consistent in animation"); across a cut it is simply the next. */
    private static final float BLEND = 5;

    /** What one is doing, and what it was doing before that, until it is blended out. */
    private static final class Did { String clip; float since, at, last; @Nullable String was; float wasSince; }

    private static final Map<String, Did> DID = new HashMap<>();

    private static Did did(String name, String clip, float since, float time) {
        Did d = DID.computeIfAbsent(name, k -> new Did());
        if (d.clip == null || !d.clip.equals(clip) || d.since != since) {
            // (seen doing the other a moment ago, in this same shot)
            boolean on = d.clip != null && time >= d.last && time - d.last < 4 && OfrendaCamera.index(time) == OfrendaCamera.index(d.last);
            d.was = on ? d.clip : null;
            d.wasSince = d.since;
            d.at = time;
            d.clip = clip;
            d.since = since;
        }
        d.last = time;
        return d;
    }

    private record Shown(Rope.Who w, Entity e, Rope.Act a, int light) {}

    /** One of the copies is living a tick: whatever its mod would do to the world by it (a sound, another mob, a boss's bar) is stopped (client/FinaleEvents). */
    static boolean living;

    private static void live(Entity e) {
        living = true;
        try {
            MobActs.tick(e);
        } finally {
            living = false;
        }
        if (MobActs.type(e).startsWith("roaring:")) unbar(e);
    }

    /** The Roaring Knight's own bar, which its mod puts up for any knight that lives. */
    private static void unbar(Entity e) {
        try {
            Class.forName("net.mcreator.roaring.client.boss.RoaringKnightBossBar").getMethod("remove", java.util.UUID.class).invoke(null, e.getUUID());
        } catch (Throwable x) {
            if (FAILED.add("bar")) com.groid.papon.PaponMod.LOG.warn("[finale] the knight's bar stays: {}", x.toString());
        }
    }

    /** One of the pack's (or vanilla's) mobs, that lives and acts by {@link MobActs}: not ours, and not one acted here through its mod's fields. */
    private static boolean pack(Entity e) {
        String id = MobActs.type(e);
        return !id.startsWith("papon:") && !(e instanceof Slime) && !id.equals("alexsmobs:seagull");
    }

    /** Its head, legs and act for this frame. */
    private static void act(Entity e, Rope.Who w, Rope.Act a, float time, int ticks) {
        if (e instanceof LivingEntity l) {
            l.yHeadRot = l.yHeadRotO = a.yaw() - a.headYaw();
            l.setXRot(a.headPitch());
            l.xRotO = a.headPitch();
            // its legs by how fast it goes (vanilla's rule: four times its speed, capped), stepped once a tick of scene time
            float legs = Math.min(1F, a.walk() * 4F);
            for (int i = 0; i < ticks; i++) l.walkAnimation.update(legs, 0.4F);
        }
        float into = time - a.since();
        try {
            if (e instanceof com.groid.papon.finale.FinaleActorEntity f) {
                // its clip from the blocking (a new one, or the same one begun again, plays from its start)
                f.sceneTime = time;
                f.face = com.groid.papon.finale.OfrendaFace.guest(w.name(), a, time);
                String key = a.anim() + "@" + a.since();
                if (!a.anim().isEmpty() && !key.equals(f.getPersistentData().getString("clip"))) {
                    f.getPersistentData().putString("clip", key);
                    f.clipFrom = a.since();
                    f.play(a.anim());
                }
            } else if (e instanceof Slime s) {
                s.oSquish = s.squish;
                s.squish = a.k() * 0.5F;
            } else if (e instanceof MariachiEntity m) {
                BandState want = switch (a.anim()) {
                    case "out", "in" -> BandState.FOLLOW;
                    case "mop" -> BandState.FIN_MOP;
                    case "double" -> BandState.FIN_DOUBLE;
                    case "wave" -> BandState.FIN_WAVE;
                    case "hyped" -> BandState.HYPED;
                    case "maestro" -> BandState.FIN_MAESTRO;
                    default -> BandState.READY;
                };
                if (m.getBandState() != want) m.setBandState(want);
                // his line: the model's lip sync reads the key and how far in he is (scaled back by his pitch: MariachiModel.talk)
                String said = "";
                int age = 0;
                for (com.groid.papon.finale.Ofrenda.Said l : com.groid.papon.finale.Ofrenda.SAID) {
                    if (l.who().equals(w.name()) && time >= l.at() && time < l.at() + l.ticks() + 4) {
                        said = "speech.papon.band." + l.id();
                        age = (int) (time - l.at());
                    }
                }
                m.actorSpeech(said, age);
                // (he has had hold of nothing, and looked up: from there on he cries)
                m.sob = w.name().equals("maestro") && time >= com.groid.papon.finale.Ofrenda.MAESTRO + 88 ? time - (com.groid.papon.finale.Ofrenda.MAESTRO + 88) : -1F;
            } else {
                String id = w.id();
                if (id.equals("mutantmonsters:mutant_zombie")) mutantZombie(e, a.anim(), into);
                else if (id.equals("fromtheshadows:nehemoth")) {
                    Object roar = staticOf(e.getClass(), "ROAR_ATTACK");
                    setInt(e, "attackID", a.anim().equals("roar") && roar instanceof Number n ? n.intValue() : 0);
                    setInt(e, "attacktick", (int) into);
                }
                else if (id.equals("alexsmobs:seagull")) seagull(e, a, time);
            }
        } catch (Throwable x) {
            // the mob draws without its act; said once
            if (FAILED.add(w.id())) com.groid.papon.PaponMod.LOG.warn("[finale] {} cannot act: {}", w.id(), x.toString());
        }
    }

    private static final java.util.Set<String> FAILED = new java.util.HashSet<>();

    // ------------------------------------------------------------------ the mods' own acts, by reflection

    private static final Map<String, Object> STATICS = new HashMap<>();

    /** The Mutant Zombie's own animations: "slam" its ground slam (the Skyvern swatted); none otherwise, so its legs walk by its speed (any
     *  of its animations holds its legs). */
    private static void mutantZombie(Entity e, String anim, float into) throws Exception {
        Class<?> c = e.getClass(), animation = Class.forName("fuzs.mutantmonsters.animation.Animation");
        Method set = c.getMethod("setAnimation", animation);
        Method tick = c.getMethod("setAnimationTick", int.class);
        if (!anim.equals("slam")) {
            set.invoke(e, staticOf(animation, "NONE"));
            tick.invoke(e, 0);
            return;
        }
        set.invoke(e, staticOf(c, "SLAM_GROUND_ANIMATION"));
        tick.invoke(e, Math.min((int) into, 24));
    }

    @Nullable
    private static Object staticOf(Class<?> c, String name) {
        return STATICS.computeIfAbsent(c.getName() + "." + name, k -> {
            for (Class<?> k2 = c; k2 != null; k2 = k2.getSuperclass()) {
                try {
                    Field f = k2.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.get(null);
                } catch (Exception ignored) {
                    // look further up
                }
            }
            return null;
        });
    }

    private static void setInt(Entity e, String name, int v) throws Exception {
        for (Class<?> k = e.getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                f.setInt(e, v);
                return;
            } catch (NoSuchFieldException ignored) {
                // look further up
            }
        }
    }

    /** The seagull: wings out and beating on its way (flyProgress 0..5, flapAmount 0..1: what its model reads), sat and pecking after
     *  (attackProgress, its peck). */
    private static void seagull(Entity e, Rope.Act a, float time) throws Exception {
        boolean flying = a.anim().equals("fly");
        Class<?> c = e.getClass();
        float fly = 5F * a.k(), flap = flying ? 1F : 0F;
        float peck = flying ? 0F : 5F * (float) Math.max(0, Math.sin(time * 0.6));
        float peckWas = flying ? 0F : 5F * (float) Math.max(0, Math.sin((time - 1) * 0.6));
        c.getField("flyProgress").setFloat(e, fly);
        c.getField("prevFlyProgress").setFloat(e, fly);
        c.getField("flapAmount").setFloat(e, flap);
        c.getField("prevFlapAmount").setFloat(e, flap);
        c.getField("attackProgress").setFloat(e, peck);
        c.getField("prevAttackProgress").setFloat(e, peckWas);
        c.getMethod("setFlying", boolean.class).invoke(e, flying);
    }
}
