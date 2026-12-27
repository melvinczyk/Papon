package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.PaponBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * The fight's mix, so his voice always reads (the order: VoiceDuck): every one-shot sound played near Chef Papon (his
 * attacks, blocks breaking, hits; anything but the voices, the music and the interface) is brought down a little, and a
 * lot further while he is talking; the band's recorded lines are put under the music ({@link #BAND}) and a little under
 * him. The crowd ducks itself.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class SoundMix {
    /** How loud the fight's sound effects are next to him (they were drowning him out). */
    private static final float FIGHT = 0.5F;
    /** The band's voices: under the music (played at volume 1 with a 48-block reach: sounds.json attenuation_distance). */
    private static final float BAND = 0.62F;
    private static final double NEAR = 56;

    private SoundMix() {}

    @SubscribeEvent
    public static void onPlay(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        // no music under a cutscene but his own and his band's (the user, 2026-12-24)
        if (s != null && Cinematic.isActive() && (s.getSource() == SoundSource.MUSIC || s.getSource() == SoundSource.RECORDS)
                && !PaponMod.MOD_ID.equals(s.getLocation().getNamespace())) {
            event.setSound(null);
            return;
        }
        if (s == null || s instanceof TickableSoundInstance || s.isRelative()) return;
        SoundSource src = s.getSource();
        // his lines in a cutscene: all of them, wherever the camera is (2026-12-24, the user: "we cannot hear Papon in some scenes"; it faded with every cut away from him)
        if (Cinematic.isActive() && PaponMod.MOD_ID.equals(s.getLocation().getNamespace()) && s.getLocation().getPath().startsWith("voice.boss2.")) {
            event.setSound(new Near(s));
            return;
        }
        ResourceLocation id = s.getLocation();
        // the serpents coming out of the moon: as loud as they are made, and down under his lines for as long as those last (GuardianCues; played AMBIENT, so before what lets that go by)
        if (PaponMod.MOD_ID.equals(id.getNamespace()) && (id.getPath().startsWith("boss.cine_serpent_") || id.getPath().startsWith("boss.cine_moonlit") || id.getPath().startsWith("boss.cine_torn"))) {
            // (at your ear, not down on the sand a hundred and seventy blocks under the camera; 2026-12-25, the user: "the serpent roars are very quiet")
            event.setSound(new Loud(s));
            return;
        }
        boolean bandVoice = PaponMod.MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith("voice.band.");
        if (!bandVoice && (src == SoundSource.MASTER || src == SoundSource.MUSIC || src == SoundSource.RECORDS || src == SoundSource.VOICE
                || src == SoundSource.AMBIENT)) return;
        if (bandVoice && !id.getPath().equals("voice.band.count")) {
            // (the count-in is the music's own start: as loud as the singer can)
            PaponBossEntity him = Cinematic.isActive() ? MuertosSky.boss() : null;
            if (him != null && com.groid.papon.boss.GuardianBand.heard(him.getBossState())) {
                // (never ask a sound how loud it is here: its file is not chosen yet, it throws, and the line was never heard, in all of his scenes)
                event.setSound(new Near(new Scaled(s, VoiceDuck.band())));
                return;
            }
            event.setSound(new Scaled(s, BAND * VoiceDuck.band()));
            return;
        }
        // (his eye beams too: the user wanted them louder, and they are mastered to sit over the fight; El Gigante's lasers and its
        // attack cues likewise: "boss.laser_giant_*", "boss.giant_tell_*")
        if (PaponMod.MOD_ID.equals(id.getNamespace()) && (id.getPath().startsWith("voice.") || id.getPath().startsWith("boss.cine_")
                || id.getPath().startsWith("boss.laser_") || id.getPath().startsWith("boss.tell") || id.getPath().startsWith("boss.giant_"))) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var near = mc.level.getEntitiesOfClass(PaponBossEntity.class, new AABB(s.getX(), s.getY(), s.getZ(), s.getX(), s.getY(), s.getZ()).inflate(NEAR), e -> true);
        if (near.isEmpty()) return;
        // his arrival and his apology: the stands go down under him however long ago they started shouting (the user: "the crowd is too loud and we can't hear papon")
        if (PaponMod.MOD_ID.equals(id.getNamespace()) && stands(id.getPath())
                && near.stream().anyMatch(b -> com.groid.papon.boss.WakeScene.on(b.getBossState()) || com.groid.papon.boss.AuraScene.on(b.getBossState()) || com.groid.papon.boss.GuardianScene.party(b.getBossState()))) {
            event.setSound(new Stands(s, FIGHT));
            return;
        }
        float k = FIGHT * Math.min(1F, VoiceDuck.get() + 0.15F);
        event.setSound(new Scaled(s, k));
    }

    /** The stands' own voices (tools/fight_sound.py has the same list). */
    private static boolean stands(String path) { return path.equals("aura.roar") || path.equals("aura.swoon") || path.equals("aura.chant") || path.startsWith("crowd."); }

    /** A roar of theirs, following VoiceDuck for as long as it rings: under him while he talks, and up again. */
    private static final class Stands implements TickableSoundInstance {
        private final SoundInstance s;

        private final float k;

        private Stands(SoundInstance s, float k) {
            this.s = s;
            this.k = k;
        }

        @Override public boolean isStopped() { return false; }
        @Override public void tick() {}
        @Override public ResourceLocation getLocation() { return s.getLocation(); }
        @Override @Nullable public WeighedSoundEvents resolve(SoundManager m) { return s.resolve(m); }
        @Override public Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return s.isLooping(); }
        @Override public boolean isRelative() { return s.isRelative(); }
        @Override public int getDelay() { return s.getDelay(); }
        @Override public float getVolume() { return s.getVolume() * k * VoiceDuck.get(); }
        @Override public float getPitch() { return s.getPitch(); }
        @Override public double getX() { return s.getX(); }
        @Override public double getY() { return s.getY(); }
        @Override public double getZ() { return s.getZ(); }
        @Override public Attenuation getAttenuation() { return s.getAttenuation(); }
        @Override public boolean canStartSilent() { return true; }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }

    /** One of the gods, or the moon: nowhere near and all round you, and under him while he talks, but never gone. */
    private static final class Loud implements TickableSoundInstance {
        private final SoundInstance s;

        private Loud(SoundInstance s) { this.s = s; }

        @Override public boolean isStopped() { return false; }
        @Override public void tick() {}
        @Override public ResourceLocation getLocation() { return s.getLocation(); }
        @Override @Nullable public WeighedSoundEvents resolve(SoundManager m) { return s.resolve(m); }
        @Override public Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return false; }
        @Override public boolean isRelative() { return true; }
        @Override public int getDelay() { return 0; }
        @Override public float getVolume() { return s.getVolume() * (0.4F + 0.6F * VoiceDuck.get()); }
        @Override public float getPitch() { return s.getPitch(); }
        @Override public double getX() { return 0; }
        @Override public double getY() { return 0; }
        @Override public double getZ() { return 0; }
        @Override public Attenuation getAttenuation() { return Attenuation.NONE; }
        @Override public boolean canStartSilent() { return true; }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }

    /** A voice at your ear: no distance to it, no side. */
    private record Near(SoundInstance s) implements SoundInstance {
        @Override public ResourceLocation getLocation() { return s.getLocation(); }
        @Override @Nullable public WeighedSoundEvents resolve(SoundManager m) { return s.resolve(m); }
        @Override public Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return false; }
        @Override public boolean isRelative() { return true; }
        @Override public int getDelay() { return 0; }
        @Override public float getVolume() { return s.getVolume(); }
        @Override public float getPitch() { return s.getPitch(); }
        @Override public double getX() { return 0; }
        @Override public double getY() { return 0; }
        @Override public double getZ() { return 0; }
        @Override public Attenuation getAttenuation() { return Attenuation.NONE; }
        @Override public boolean canStartSilent() { return true; }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }

    /** A sound played as it was, only quieter. */
    private record Scaled(SoundInstance s, float k) implements SoundInstance {
        @Override public ResourceLocation getLocation() { return s.getLocation(); }
        @Override @Nullable public WeighedSoundEvents resolve(SoundManager m) { return s.resolve(m); }
        @Override public Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return s.isLooping(); }
        @Override public boolean isRelative() { return s.isRelative(); }
        @Override public int getDelay() { return s.getDelay(); }
        @Override public float getVolume() { return s.getVolume() * k; }
        @Override public float getPitch() { return s.getPitch(); }
        @Override public double getX() { return s.getX(); }
        @Override public double getY() { return s.getY(); }
        @Override public double getZ() { return s.getZ(); }
        @Override public Attenuation getAttenuation() { return s.getAttenuation(); }
        @Override public boolean canStartSilent() { return s.canStartSilent(); }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }
}
