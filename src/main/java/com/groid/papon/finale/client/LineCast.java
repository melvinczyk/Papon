package com.groid.papon.finale.client;

import com.groid.cine.fx.Actor;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.MariachiEntity;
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
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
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
 * reflection (a mod updated out from under it only loses the act, never the scene): the Mutant Zombies' slam and throw (the carry is
 * the throw held overhead), the Nehemoth's roar, the seagull's flight. Also the Skyline parked beside the van, and the forecourt's props.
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
        for (Rope.Who w : Rope.CAST) {
            Entity e = w.id().equals("papon:mariachi") ? MariachiEntity.actor(level, BandRole.byId(w.variant()), BandState.READY) : create(level, w.id());
            if (e == null && !w.fallback().isEmpty()) e = create(level, w.fallback());
            if (e == null) continue;
            if (e instanceof Slime s) s.setSize(Math.max(1, w.variant()), false);
            if (e instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            CAST.put(w.name(), e);
        }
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
            OfrendaScript.drawProp(pose, buffers, cam, p.mesh(), p.at(), p.yaw(), p.pitch(), p.roll(), p.scale(), Actor.light(p.at().add(0, 0.5, 0)));
        }
        for (Rope.Who w : Rope.CAST) {
            Entity e = CAST.get(w.name());
            Rope.Act a = w.act(time);
            if (e == null || !a.shown()) continue;
            Actor.draw(e, a.at(), a.yaw(), w.scale() * a.size(), time, Actor.light(a.at().add(0, 0.5, 0)), a.pitch(), pose, buffers, cam, x -> act(x, w, a, time, ticks));
        }
    }

    /** Its head, legs and act for this frame. */
    private static void act(Entity e, Rope.Who w, Rope.Act a, float time, int ticks) {
        if (e instanceof LivingEntity l) {
            l.yHeadRot = l.yHeadRotO = a.yaw() - a.headYaw();
            l.setXRot(a.headPitch());
            l.xRotO = a.headPitch();
            for (int i = 0; i < ticks; i++) l.walkAnimation.update(a.walk() > 0.02F ? Math.min(1F, a.walk() * 4F) : 0F, 0.4F);
        }
        float into = time - a.since();
        try {
            if (e instanceof Creeper c) swell(c, a.k());
            else if (e instanceof Slime s) {
                s.oSquish = s.squish;
                s.squish = a.k() * 0.5F;
            } else if (e instanceof MariachiEntity m) {
                BandState want = switch (a.anim()) {
                    case "startle" -> BandState.STARTLE;
                    case "hyped" -> BandState.HYPED;
                    default -> BandState.READY;
                };
                if (m.getBandState() != want) m.setBandState(want);
            } else {
                String id = w.id();
                if (id.equals("mutantmonsters:mutant_zombie")) mutantZombie(e, a.anim(), into);
                else if (id.equals("fromtheshadows:nehemoth")) {
                    Object roar = staticOf(e.getClass(), "ROAR_ATTACK");
                    setInt(e, "attackID", a.anim().equals("roar") && roar instanceof Number n ? n.intValue() : 0);
                    setInt(e, "attacktick", (int) into);
                }
                else if (id.equals("alexsmobs:seagull")) seagull(e, a);
            }
        } catch (Throwable ignored) {
            // the mob draws without its act
        }
    }

    // ------------------------------------------------------------------ the mods' own acts, by reflection

    private static Field swellF, oldSwellF;

    private static void swell(Creeper c, float k) throws Exception {
        if (swellF == null) {
            swellF = ObfuscationReflectionHelper.findField(Creeper.class, "f_32270_");
            oldSwellF = ObfuscationReflectionHelper.findField(Creeper.class, "f_32269_");
        }
        // the white flashes come from getSwelling: maxSwell (30) ticks of swell
        int v = (int) (k * 28);
        oldSwellF.setInt(c, v);
        swellF.setInt(c, v);
    }

    private static final Map<String, Object> STATICS = new HashMap<>();

    /** The Mutant Zombie's own animations: "slam" its ground slam, "grab" its throw held at the top (him overhead), "drop" the throw
     *  let go; idle otherwise. */
    private static void mutantZombie(Entity e, String anim, float into) throws Exception {
        Class<?> c = e.getClass();
        String which = switch (anim) {
            case "slam" -> "SLAM_GROUND_ANIMATION";
            case "grab", "drop" -> "THROW_ANIMATION";
            default -> null;
        };
        Method set = c.getMethod("setAnimation", Class.forName("fuzs.mutantmonsters.animation.Animation"));
        Method tick = c.getMethod("setAnimationTick", int.class);
        if (which == null) {
            set.invoke(e, staticOf(Class.forName("fuzs.mutantmonsters.animation.Animation"), "NONE"));
            tick.invoke(e, 0);
            return;
        }
        set.invoke(e, staticOf(c, which));
        int t = (int) into;
        if (anim.equals("grab")) {
            // held overhead: the throw stopped at the top (its hit never comes)
            tick.invoke(e, Math.min(t, 15));
            setInt(e, "throwHitTick", -1);
        } else if (anim.equals("drop")) {
            tick.invoke(e, 15 + Math.min(t, 10));
            setInt(e, "throwHitTick", Math.min(t, 5));
        } else tick.invoke(e, Math.min(t, 24));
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

    /** The seagull: flying (wings out, flapping) on its way, perched with its ticket after. */
    private static void seagull(Entity e, Rope.Act a) throws Exception {
        boolean flying = a.anim().equals("fly");
        Class<?> c = e.getClass();
        float fly = flying ? 5F : 0F;
        for (String f : new String[]{"flyProgress", "prevFlyProgress"}) {
            Field x = c.getField(f);
            x.setFloat(e, fly);
        }
        try {
            c.getMethod("setFlying", boolean.class).invoke(e, flying);
        } catch (NoSuchMethodException ignored) {
            // older seagull
        }
    }
}
