package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.PaponBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.Tickable;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Time stops in his death ({@link DeathScene#still}) for the game's own things too (2026-12-25, the user: "you dont stop the smoke and fire animations"): the flames and
 * the smoke over the braziers and the candles (particles) hang where they are, and what moves on a block (its texture) does not. Both are put out of reach while the
 * client ticks, and back before anything is drawn; none new comes.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
final class Stopped {
    private Stopped() {}

    private static Field particles, textures;
    private static final List<Field[]> WAS = new ArrayList<>();
    private static boolean on, broken;
    private static Map<Object, Queue<Particle>> held;
    private static List<Tickable> moving;

    private static boolean now() {
        PaponBossEntity b = DeathFx.boss();
        return b != null && DeathScene.still(b.getBossState(), b.ticksInState());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onTick(TickEvent.ClientTickEvent event) {
        if (broken) return;
        try {
            if (event.phase == TickEvent.Phase.START) take(); else back();
        } catch (Exception e) {
            broken = true;
            PaponMod.LOG.error("[stopped] the game's particles go on", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void take() throws IllegalAccessException {
        boolean still = now();
        if (!still) { on = false; return; }
        Minecraft mc = Minecraft.getInstance();
        if (particles == null) {
            particles = ObfuscationReflectionHelper.findField(ParticleEngine.class, "f_107289_");
            textures = ObfuscationReflectionHelper.findField(TextureManager.class, "f_118469_");
            for (String[] f : new String[][]{{"f_107209_", "f_107212_"}, {"f_107210_", "f_107213_"}, {"f_107211_", "f_107214_"}, {"f_107204_", "f_107231_"}})
                WAS.add(new Field[]{ObfuscationReflectionHelper.findField(Particle.class, f[0]), ObfuscationReflectionHelper.findField(Particle.class, f[1])});
        }
        var all = (Map<Object, Queue<Particle>>) particles.get(mc.particleEngine);
        var set = (Set<Tickable>) textures.get(mc.getTextureManager());
        if (!on) {
            // (drawn between where it was and where it is: the same place, or it would shiver)
            int n = 0;
            for (Queue<Particle> q : all.values()) for (Particle p : q) { n++; for (Field[] f : WAS) f[0].set(p, f[1].get(p)); }
            PaponMod.LOG.info("[stopped] {} particles", n);
            on = true;
        }
        held = new IdentityHashMap<>(all);
        moving = new ArrayList<>(set);
        all.clear();
        set.clear();
    }

    @SuppressWarnings("unchecked")
    private static void back() throws IllegalAccessException {
        if (held == null) return;
        Minecraft mc = Minecraft.getInstance();
        var all = (Map<Object, Queue<Particle>>) particles.get(mc.particleEngine);
        all.clear();                                            // (what came in the meantime)
        // (left the world in the middle of it: nothing of it comes along)
        if (mc.level != null) all.putAll(held);
        ((Set<Tickable>) textures.get(mc.getTextureManager())).addAll(moving);
        held = null;
        moving = null;
    }

    /** Nor does a brazier sigh. */
    @SubscribeEvent
    static void onSound(PlaySoundEvent event) { if (event.getSound() != null && event.getSound().getSource() == SoundSource.BLOCKS && now()) event.setSound(null); }
}
