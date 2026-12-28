package com.groid.papon.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Lines spoken at the Taco Truck. A line is a lang key (plus optional arguments), so all the
 * dialogue lives in en_us.json and can be rewritten without touching code. It is shown two ways:
 *
 *   bubble  the speaker's synced speech string, drawn over its head by the renderer while it lasts
 *   chat    "<Name> line" to every player within {@link #HEAR_RADIUS}; a key with a ".gloss"
 *           sibling (the Spanish lines) also prints that translation underneath in grey
 *
 * Chef Papon (the vendor and the boss) is voiced: each of his lines has a text-to-speech clip
 * (tools/gen_voice.py, sound "voice.<who>.<line>") played where he stands, and never goes to chat, so
 * the fight's chat stays clear; his bubble shows the line. Everyone else "babbles" a pitched blip per
 * syllable-ish (see {@link Voice}), Animal Crossing style.
 */
public final class Speech {
    public static final double HEAR_RADIUS = 40;
    private static final char SEP = '\u001f';

    private Speech() {}

    public interface Speaker {
        String getSpeech();

        void setSpeech(String encoded, int ticks);
    }

    /** A speaker whose recorded lines play at his own pitch (the band: one cloned voice, each member his own register). */
    public interface Pitched {
        float voicePitch();
    }

    /** Only the words, for {@code ticks}: a line of his that has no recording yet. */
    public static void caption(Entity speaker, String key, int ticks) { if (speaker instanceof Speaker s) s.setSpeech(key, ticks); }

    /** Says {@code key} as {@code speaker} for {@code ticks}: a bubble, and if {@code chat} a chat line too. */
    public static void say(Entity speaker, ChatFormatting nameColor, String key, boolean chat, boolean gloss, int ticks,
                           Object... args) {
        if (!(speaker.level() instanceof ServerLevel level)) return;
        StringBuilder enc = new StringBuilder(key);
        for (Object a : args) enc.append(SEP).append(a);
        if (speaker instanceof Speaker s) s.setSpeech(enc.toString(), ticks);
        ResourceLocation voice = voiceOf(key);
        if (voice != null) {
            // on the Voice/Speech slider (it was Hostile Creatures). Chef Papon at volume 3 (full level, heard 48 blocks off);
            // the band at 1, its reach set to 48 in sounds.json, so client/SoundMix can put it under the music
            boolean band = key.startsWith("speech.papon.band.");
            if (key.startsWith("speech.papon.boss2.")) {
                // to everybody in the place, wherever they stand (playSound reaches 48 blocks from him: at the far end of the bowl his line never came);
                // in a cutscene client/SoundMix plays it at the camera
                var packet = new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(SoundEvent.createVariableRangeEvent(voice)), SoundSource.VOICE,
                        speaker.getX(), speaker.getEyeY(), speaker.getZ(), speaker instanceof com.groid.papon.entity.npc.TacoVendorEntity v && v.isFriendly() ? 1.25F : 3.0F, speaker instanceof Pitched p ? p.voicePitch() : 1.0F, level.random.nextLong());
                for (ServerPlayer p : level.players()) if (p.distanceToSqr(speaker) < 160 * 160) p.connection.send(packet);
                return;
            }
            if (band) {
                // (the same for his band: from the middle of the dead's bowl their stage is 55 blocks off, and not one of their lines was sent; 2026-12-25, the user: "the mariachi doesnt have any sound
                // in a lot of acts". How far one is heard is still sounds.json's 48, from the camera)
                var packet = new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(SoundEvent.createFixedRangeEvent(voice, 48F)), SoundSource.VOICE,
                        speaker.getX(), speaker.getEyeY(), speaker.getZ(), 1.0F, speaker instanceof Pitched p ? p.voicePitch() : 1.0F, level.random.nextLong());
                for (ServerPlayer p : level.players()) if (p.distanceToSqr(speaker) < 160 * 160) p.connection.send(packet);
                return;
            }
            level.playSound(null, speaker.getX(), speaker.getEyeY(), speaker.getZ(), SoundEvent.createVariableRangeEvent(voice), SoundSource.VOICE, 3.0F, speaker instanceof Pitched p ? p.voicePitch() : 1.0F);
            return;
        }
        if (!chat) return;

        MutableComponent line = Component.literal("<").append(speaker.getDisplayName().copy().withStyle(nameColor))
                .append("> ").append(Component.translatable(key, args).withStyle(ChatFormatting.WHITE));
        Component translation = gloss
                ? Component.literal("    ").append(Component.translatable(key + ".gloss", args))
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                : null;
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(speaker) > HEAR_RADIUS * HEAR_RADIUS) continue;
            p.sendSystemMessage(line);
            if (translation != null) p.sendSystemMessage(translation);
        }
    }

    /** The recorded clip for a line of Chef Papon's or the band's, or null for anyone else's (who babble). */
    public static ResourceLocation voiceOf(String key) {
        // the band (2026-10-05): every line cloned from the singer's reference (tools/gen_band_voice.py, the count-in gen_singer_voice.py)
        for (String who : new String[] {"boss", "boss2", "vendor", "band"}) {
            String prefix = "speech.papon." + who + ".";
            if (key.startsWith(prefix)) return new ResourceLocation("papon", "voice." + who + "." + key.substring(prefix.length()));
        }
        return null;
    }

    /** Whether an encoded speech string is a voiced line (no babble over it). */
    public static boolean voiced(String encoded) {
        if (encoded == null || encoded.isEmpty()) return false;
        int sep = encoded.indexOf(SEP);
        return voiceOf(sep < 0 ? encoded : encoded.substring(0, sep)) != null;
    }

    /** The component an encoded speech string stands for, or null when nobody is talking. */
    public static Component decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) return null;
        String[] parts = encoded.split(String.valueOf(SEP));
        Object[] args = new Object[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);
        return Component.translatable(parts[0], args);
    }

    /** Client: how long the babble runs for this line, from its translated length. */
    public static int babbleLength(String encoded) {
        Component c = decode(encoded);
        return c == null ? 0 : Mth.clamp(c.getString().length(), 8, 70);
    }

    /** A character's talking sound: one blip every few ticks at a jittered pitch. */
    public record Voice(SoundEvent sound, float pitch, float volume, int every) {
        public Voice(SoundEvent sound, float pitch, float volume) { this(sound, pitch, volume, 6); }

        public void blip(Entity e, int ticksLeft) {
            if (ticksLeft % every != 0) return;
            float jitter = 0.88F + e.level().random.nextFloat() * 0.24F;
            e.level().playLocalSound(e.getX(), e.getEyeY(), e.getZ(), sound, SoundSource.NEUTRAL, volume,
                    pitch * jitter, false);
        }
    }
}
