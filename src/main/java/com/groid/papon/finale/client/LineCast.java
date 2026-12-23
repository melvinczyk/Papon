package com.groid.papon.finale.client;

import com.groid.cine.fx.Actor;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.finale.Room;
import com.groid.papon.finale.Rope;
import com.groid.papon.registry.ModEntities;
import com.groid.papon.vehicle.CaravanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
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
import java.util.HashMap;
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
    /** Ignis is Cataclysm's own (his rig's picture is there). */
    private static boolean rigged;

    static void cast() {
        Level level = Minecraft.getInstance().level;
        if (level == null || castIn == level) return;
        castIn = level;
        CAST.clear();
        for (Rope.Who w : Rope.CAST) {
            Entity e = w.id().equals("papon:mariachi") ? MariachiEntity.actor(level, BandRole.byId(w.variant()), BandState.READY) : create(level, w.id());
            // Act IV's Papons (the roadie, the bartender, the girls): the mourners' rig, hat and size from the variant
            if (e instanceof com.groid.papon.finale.FinaleActorEntity f) f.look(w.variant() / 1000, w.variant() % 1000);
            if (e == null && !w.fallback().isEmpty()) e = create(level, w.fallback());
            if (e == null) continue;
            if (e instanceof Slime s) s.setSize(Math.max(1, w.variant()), false);
            if (e instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            CAST.put(w.name(), e);
            com.groid.papon.PaponMod.LOG.info("[finale] cast {} as {} ({} x {})", w.name(), EntityType.getKey(e.getType()), e.getBbWidth(), e.getBbHeight());
        }
        rigged = CAST.get("ignis") != null && EntityType.getKey(CAST.get("ignis").getType()).getNamespace().equals("cataclysm");
        skyline = ModEntities.CARAVAN.get().create(level);
        if (skyline != null) skyline.setSkyline(true);
    }

    static void uncast() {
        castIn = null;
        CAST.clear();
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
        cast();
        int ticks = (int) Math.min(3, Math.max(0, Math.floor(time) - Math.floor(last)));
        last = time;
        if (skyline != null && time >= com.groid.papon.finale.Ofrenda.COAST) {
            Actor.draw(skyline, Rope.SKYLINE, 0F, 1F, time, Actor.light(Rope.SKYLINE.add(0, 1, 0)), 0F, pose, buffers, cam, null);
        }
        for (Rope.Prop p : Rope.props(time)) {
            lit(p.mesh().equals("banner") ? null : p.at(), time, buffers);
            OfrendaScript.drawProp(pose, buffers, cam, p.mesh(), p.at(), p.yaw(), p.pitch(), p.roll(), p.scale(), Actor.light(p.at().add(0, 0.5, 0)));
        }
        for (Rope.Who w : Rope.CAST) {
            Entity e = CAST.get(w.name());
            Rope.Act a = w.act(time);
            if (e == null || !a.shown()) continue;
            // at the bar he is our own rig, posed by the show (finale/Show.ignisBone); without Cataclysm his stand-in is all there is
            if (w.name().equals("ignis") && rigged && com.groid.papon.finale.Show.ignisRig(time)) continue;
            // the horn section is ours too (finale/Horns)
            if (a.anim().equals("horn")) continue;
            lit(com.groid.papon.finale.Show.own(w.name(), time) ? null : a.at(), time, buffers);
            boolean pack = pack(e);
            String clip = a.anim().isEmpty() ? "idle" : a.anim();
            float into = Math.max(0, time - a.since());
            if (pack) {
                MobActs.act(e, w.id(), clip, clip + a.since());
                for (int i = 0; i < ticks; i++) { MobActs.tick(e); MobActs.hold(e, w.id(), clip, (int) into); }
            }
            Actor.draw(e, a.at(), a.yaw(), w.scale() * a.size(), time, Actor.light(Room.litFrom(a.at())), a.pitch(), pose, pack ? MobActs.bent(buffers, e, w.id(), clip, into) : buffers, cam, x -> act(x, w, a, time, ticks));
            if (pack) MobActs.straighten(e);
        }
        lit(null, time, buffers);
        PuppetRenderer.draw(time, pose, buffers, cam);
    }

    /** One of the pack's (or vanilla's) mobs, that lives and acts by {@link MobActs}: not ours, and not one acted here through its mod's fields. */
    private static boolean pack(Entity e) {
        String id = EntityType.getKey(e.getType()).toString();
        return !id.startsWith("papon:") && !(e instanceof Slime) && !id.equals("alexsmobs:seagull");
    }

    private static final float[] PLAIN = {1, 1, 1};
    private static float[] tone = PLAIN;

    /** The show's light on what is drawn next at {@code at} (null: none), over its ordinary light: the shader's colour, changed between batches. */
    private static void lit(@Nullable Vec3 at, float time, MultiBufferSource.BufferSource buffers) {
        float[] c = PLAIN;
        if (at != null && (time >= com.groid.papon.finale.Ofrenda.WISPS || at.z < com.groid.papon.finale.FinaleSet.VENUE_Z0)) {
            Vec3 chest = at.add(0, 1, 0);
            float[] l = com.groid.papon.finale.Show.light(chest, time), g = com.groid.papon.finale.Show.glow(chest, time);
            c = new float[3];
            // in steps of a 32nd: neighbours under one lamp share a batch
            for (int i = 0; i < 3; i++) c[i] = Math.round(net.minecraft.util.Mth.clamp(l[i] + g[i], 0.03F, at.z < com.groid.papon.finale.FinaleSet.VENUE_Z0 ? 3F : 1.3F) * 32) / 32F;
        }
        if (java.util.Arrays.equals(c, tone)) return;
        buffers.endBatch();
        tone = c;
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(c[0], c[1], c[2], 1F);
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
