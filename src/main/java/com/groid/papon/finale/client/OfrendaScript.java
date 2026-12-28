package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.CineFx;
import com.groid.cine.client.CineHud;
import com.groid.cine.client.CineSound;
import com.groid.cine.client.ClientScenes;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Storyboard;
import com.groid.cine.fx.Actor;
import com.groid.papon.PaponMod;
import com.groid.papon.client.dev.FinalePerf;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.finale.FinaleActorEntity;
import com.groid.papon.finale.FinaleSet;
import com.groid.papon.finale.OfrendaBlocking;
import com.groid.papon.finale.OfrendaFace;
import com.groid.papon.finale.OfrendaFx;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.registry.ModEntities;
import com.groid.papon.vehicle.CaravanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act I on the client: the camera (the takes of {@link OfrendaCamera}), the card and the black, the sound and his lines, and everything
 * on the set that moves: the altar's props, the falling ticket, the mourners, his ghost and the old van. The actors are client-only
 * copies drawn where the blocking ({@link OfrendaBlocking}) says, from the scene's clock: nothing joins the world, so what the camera
 * aims at is exactly what is drawn, on every screen. Checked and filmed offline first (src/test: OfrendaSimTest, tools/finale_animatic.py).
 */
public final class OfrendaScript {
    private OfrendaScript() {}

    private static final int GOLD = 0xF2C14E;
    private static final RandomSource RANDOM = RandomSource.create();
    /** The van's wheel radius (CaravanEntity.WHEEL_RADIUS): its wheels turn with how far it has rolled. */
    private static final double WHEEL = 6.5 / 16.0;
    /** The van's ghost: his blue, see-through, shining on its own (2026-12-17: summoned, not parked). */
    /** Where the mourners' lit candles' flames were drawn last frame (world space). */
    private static final List<Vec3> FLAMES = new java.util.ArrayList<>();
    private static final float[] VAN_TINT = com.groid.papon.finale.FinaleLook.VAN_TINT;

    public static void register() {
        ClientScenes.register(KEY, OfrendaScript::build);
    }

    // ------------------------------------------------------------------ the actors (client-only copies, made once a scene)

    @Nullable private static FinaleActorEntity ghost;
    private static final Map<Mourner, FinaleActorEntity> MOURNERS = new EnumMap<>(Mourner.class);
    @Nullable private static CaravanEntity van;
    // Act II's road: a vanilla pig (and its ghost, the same pig drawn blue and see-through), the porkchop it drops
    @Nullable private static net.minecraft.world.entity.animal.Pig pig;
    @Nullable private static net.minecraft.world.entity.item.ItemEntity chop;
    private static float walkedAt;
    @Nullable private static Object castIn;

    private static void cast() {
        var level = Minecraft.getInstance().level;
        if (level == null || castIn == level) return;
        castIn = level;
        MOURNERS.clear();
        ghost = ModEntities.FINALE_GHOST.get().create(level);
        for (Mourner m : Mourner.values()) {
            FinaleActorEntity a = ModEntities.FINALE_MOURNER.get().create(level);
            if (a == null) continue;
            a.look(m.hat, m.size);
            MOURNERS.put(m, a);
        }
        van = ModEntities.CARAVAN.get().create(level);
        if (van != null) van.setGhost(true);
        pig = net.minecraft.world.entity.EntityType.PIG.create(level);
        chop = new net.minecraft.world.entity.item.ItemEntity(level, 0, 0, 0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PORKCHOP));
    }

    /** The scene's time in this frame (stopped at the picture), -1 when it is not playing. */
    static float time(float partial) {
        SceneCtx c = ClientScenes.ctx();
        return c == null ? -1 : held(c.time(partial));
    }

    private static void uncast() {
        FinaleLight.end();
        Ahead.drop();
        LineCast.uncast();
        StillPicture.drop();
        castIn = null;
        ghost = null;
        van = null;
        pig = null;
        chop = null;
        MOURNERS.clear();
    }

    /**
     * Puts the blocking's clip and prop on an actor copy (a new clip, or the same one started again, plays from its start): {@code next}
     * is its pose {@link com.groid.papon.finale.Ofrenda#BLEND} later, so that the clip, blended into, starts on its tick.
     */
    private static void dress(FinaleActorEntity a, float time, OfrendaBlocking.Pose now, OfrendaBlocking.Pose next) {
        a.sceneTime = time;
        String clip = com.groid.papon.finale.Posing.clipKey(now, next);
        if (!clip.equals(a.getPersistentData().getString("clip"))) {
            a.getPersistentData().putString("clip", clip);
            a.clipFrom = com.groid.papon.finale.Posing.fromOf(now, next);
            a.play(com.groid.papon.finale.Posing.clipOf(now, next));
        }
        if (!now.hold().equals(a.holding()) && !a.isGhost()) a.hold(now.hold());
    }

    // ------------------------------------------------------------------ the voice

    /**
     * His line, from his mouth (2026-12-17, the user: "too loud and sudden... drowns out all the other sounds", "too dry and close"):
     * where he stands, fading with distance as the fight's lines do, mastered quieter (gen_boss_voice.finale_master); the rest of
     * the scene ducks under it ({@link com.groid.papon.finale.Ofrenda#duck}).
     */
    private static void say(String line, float t) {
        ResourceLocation id = PaponMod.id("voice.boss2." + line);
        Vec3 at = OfrendaBlocking.face(t);
        // (2026-12-18, the user: Act II's voices "still sound off": "NO NO NO, it was a JOKE!" was said 22 blocks off, a whisper) on
        // the road the camera is anywhere from his window to a hill away: his lines are the film's dialogue, heard as from the seat
        if (t < ROAD) heard(id.toString(), SoundSource.VOICE, at, t, VOICE, 1F);
        else Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id, SoundSource.VOICE, ROAD_VOICE, 1.0F, RANDOM, false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** Somebody else's line (Act III: the trumpeter, in the band's voice and at his own pitch): dialogue like his, his name in its colour. */
    private static void said(Said l) {
        ResourceLocation id = PaponMod.id(l.sound());
        var sounds = Minecraft.getInstance().getSoundManager();
        // the band at each one's own pitch; the bosses in their own recorded voices
        float pitch = l.cast() ? 1F : com.groid.papon.boss.MariachiEntity.voicePitch(com.groid.papon.boss.BandRole.byId(com.groid.papon.finale.Rope.who(l.who()).variant()));
        if (sounds.getSoundEvent(id) != null) sounds.play(new SimpleSoundInstance(id, SoundSource.VOICE, com.groid.papon.finale.FinaleLook.SAID_VOICE, pitch, RANDOM,
                false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** His voice's volume: heard 16 x VOICE blocks off (LINEAR), near full where the camera stands to film him. */
    private static final float VOICE = com.groid.papon.finale.FinaleLook.VOICE;
    /** On the road: not by distance, as near as his voice in Act I's close shots. */
    private static final float ROAD_VOICE = com.groid.papon.finale.FinaleLook.ROAD_VOICE;

    /**
     * A sound of the scene from {@code at}, as the shot it begins in hears it: how near and on which side are settled there and stay (2026-12-22, the user: "sound inconsistencies...
     * it cuts off and on"). As sounds in the world they were heard from wherever the camera had cut to since: a cheer begun beside it was gone in the next shot, and back in the one after.
     * From the road on as film sound (2026-12-18), never further than FILM blocks off.
     */
    private static void heard(String id, SoundSource kind, Vec3 at, float t, float volume, float pitch) {
        var shot = OfrendaCamera.shot(t);
        Vec3 d = at.subtract(shot.eye()), ahead = shot.lookAt().subtract(shot.eye()).normalize(), right = ahead.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(ahead);
        double far = d.length();
        float gain = Math.min(1, volume) * (float) Math.max(0, 1 - (t < ROAD ? far : Math.min(far, FILM)) / (16 * Math.max(1, volume)));
        if (gain < 0.005F) return;
        // half as far to the side as it is: nobody is only in one ear
        d = d.scale(1 / Math.max(1, far));
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(new ResourceLocation(id), kind, gain, pitch, RANDOM, false, 0, SoundInstance.Attenuation.NONE,
                d.dot(right) * 0.5, d.dot(up) * 0.5, -1, true));
    }

    private static final double FILM = com.groid.papon.finale.FinaleLook.FILM;

    private static Vec3 source(String who, float t) {
        return switch (who) {
            case "altar" -> FinaleSet.ALTAR.add(0, 1, 2.5);
            case "ghost" -> OfrendaBlocking.face(t);
            case "van" -> OfrendaBlocking.van(t).local(0, 1, 0);
            case "pig" -> com.groid.papon.finale.Road.pig(t).at().add(0, 0.5, 0);
            case "porkchop" -> com.groid.papon.finale.Road.porkchop(t).at();
            case "pigGhost" -> com.groid.papon.finale.Road.pigGhost(t).at().add(0, 0.5, 0);
            case "field" -> OfrendaBlocking.van(t).local(-14, 5, 6);
            case "radio" -> OfrendaBlocking.van(t).local(0, 1.3, 1.4);
            case "venue" -> FinaleSet.VENUE_DOORS.add(0, 2, 8);
            case "hand" -> com.groid.papon.finale.Road.hand(t).wrist();
            case "doors" -> com.groid.papon.finale.Rope.HINGE_W.lerp(com.groid.papon.finale.Rope.HINGE_E, 0.5).add(0, 2, 0);
            // the show's: over the front of the stage, and the street side window
            case "stage" -> new Vec3(13.5, FinaleSet.TOP + 4, 604);
            case "window" -> new Vec3(25, FinaleSet.TOP + 3, 565);
            case "bandonly" -> com.groid.papon.finale.Room.DOOR_BAND.add(0, 1.5, 1);
            default -> who.startsWith("wisp:") ? com.groid.papon.finale.Wisps.at(com.groid.papon.finale.Wisps.W.valueOf(who.substring(5)), t) : who.startsWith("player:") ? com.groid.papon.finale.Band.feet(com.groid.papon.finale.Band.P.valueOf(who.substring(7)), t).add(0, 1.6, 0)
                    : who.startsWith("rope:") ? LineCast.chest(who.substring(5), t) : OfrendaBlocking.chest(Mourner.valueOf(who), t);
        };
    }

    // ------------------------------------------------------------------ the board

    private static void ready(com.groid.cine.client.CinePreload p) {
        for (Line l : LINES) p.sound(PaponMod.id("voice.boss2." + l.id()).toString());
        for (Said l : SAID) p.sound(PaponMod.id(l.sound()).toString());
        for (Cue q : CUES) p.sound(q.sound());
        for (Bed b : BEDS) p.sound(b.sound());
        p.sounds("papon:caravan.start", "papon:caravan.drive", "papon:finale.night");
    }

    /** Whether anything of a held sound is still to come at {@code now}: one that is over would be held silent to the end. */
    private static boolean heardFrom(Bed b, int now) {
        for (int t = now; t <= END; t += 5) if (b.volume().at(t) > 0.01F) return true;
        return false;
    }

    /** The line that is up: the last one begun, whole, till a moment after its end or the next one (client/Captions, as in the fight). */
    private static void caption(net.minecraft.client.gui.GuiGraphics g, int w, int h, int bar, float t) {
        int at = Integer.MIN_VALUE, till = 0, color = 0;
        String who = "", key = "";
        for (Line l : LINES) if (l.at() <= t && l.at() > at) { at = l.at(); till = at + l.ticks(); who = "Papon"; color = com.groid.papon.client.Captions.PAPON; key = "speech.papon.boss2." + l.id(); }
        for (Said l : SAID) if (l.at() <= t && l.at() > at) { at = l.at(); till = at + l.ticks(); who = l.name(); color = l.color(); key = l.subtitle(); }
        for (com.groid.papon.finale.Texts.Say l : com.groid.papon.finale.Texts.ALL) if (!l.over() && l.at() <= t && l.at() > at) { at = l.at(); till = at + l.ticks(); who = l.name(); color = l.color(); key = l.key(); }
        if (t < till + 24) com.groid.papon.client.Captions.draw(g, w, h, bar, who, color, Component.translatable(key));
    }

    private static Storyboard build() {
        uncast();
        Storyboard sb = OfrendaCamera.board();
        for (Line l : LINES) sb.at(l.at(), (c, t) -> say(l.id(), t));
        for (Said l : SAID) sb.at(l.at(), (c, t) -> said(l));
        // the mourners' wailing, honking, gasping, screaming and fainting, from wherever each of them is
        for (Cue q : CUES) sb.at(q.at(), (c, t) -> heard(q.sound(), SoundSource.HOSTILE, source(q.who(), t), t, q.volume() * duck(t), q.pitch()));
        // the held sounds: the radio, the road, the gale, the venue's crowd. Whoever joins part way (or is moved on) hears them too, but for the music:
        // it would begin from its first bar, out of step with the band and the lips
        for (Bed b : BEDS) {
            Storyboard.Cue on = (c, t) -> { if (heardFrom(b, c.t())) CineSound.ramp(b.sound(), b.at() == null ? null : source(b.at(), t), b.volume()::at, b.pitch()::at); };
            if (b.sound().startsWith("papon:music.")) sb.at(b.from(), on);
            else sb.state(b.from(), on);
        }
        return sb
                // ---- sound
                .state(CRICKETS, (c, t) -> CineSound.ramp("papon:finale.night", null,
                        time -> Cam.ramp(time, CRICKETS, CRICKETS + 60) * 0.6F * (1F - Cam.ramp(time, ROOM - 12, ROOM)) * night(time) * bed(time),
                        time -> 1F))
                .at(POP, (c, t) -> CineFx.shake(FinaleSet.PHOTO, 16F, 0.4F, 14))
                .at(SCREAM_AT, (c, t) -> CineFx.shake(OfrendaBlocking.face(t), 16F, 0.5F, 26))
                .at(START, (c, t) -> heard("papon:caravan.start", SoundSource.HOSTILE, OfrendaBlocking.van(t).local(0, 1, 1.5), t, 1.0F, 1.0F))
                .at(DRIVE - 6, (c, t) -> CineSound.ramp("papon:caravan.drive", null,
                        // (Act II has its own engine by the van's speed and stall: Ofrenda.BEDS) handed over as the road begins
                        time -> 0.8F * (1F - Cam.ramp(time, ROAD - 6, ROAD + 4)),
                        time -> 0.8F + 0.5F * (float) (OfrendaBlocking.van(time).speed() / OfrendaBlocking.CRUISE)))
                // ---- smoke, souls and sparks (real particles, on top of OfrendaFx's light and paper)
                .during(0, END, (c, t) -> particles(t))
                // every line and sound decoded before its cue: the first playing of one was 16 to 410 ms late, and his lips with it
                .preload(OfrendaScript::ready)
                // ---- the black, the card, the set
                .hud(OfrendaScript::hud)
                .render(OfrendaScript::render)
                .onEnd((c, t) -> {
                    uncast();
                    // (home through a loading screen: none of it is seen, nor of the field before the truck's own black)
                    com.groid.papon.client.ScreenFade.hold(30, 10);
                });
    }

    /**
     * The particles, a tick at a time from the clock (2026-12-17, the user: "no smoke particles or other particles"): souls drifting off
     * the photo as it comes alive and off him while he is out, the blast of soul fire he comes out in, the dust of his landing, the
     * smoke off the blown candle, the soul fire where his hand goes through the small one's head, the van's exhaust.
     */
    private static void particles(int t) {
        var level = Minecraft.getInstance().level;
        if (level == null || com.groid.papon.finale.Show.photo(t)) return;
        RandomSource r = RANDOM;
        Vec3 photo = FinaleSet.PHOTO.add(0, 0.5, 0.1);
        // the photo coming alive: blue sparks drifting up off it
        if (t >= GLOW && t < POP && r.nextInt(t < RISE ? 4 : 2) == 0)
            add(ParticleTypes.SOUL_FIRE_FLAME, photo.add((r.nextDouble() - 0.5) * 0.6, (r.nextDouble() - 0.5) * 0.6, 0.05), 0, 0.01 + r.nextDouble() * 0.02, 0);
        // the blast out of it
        if (t == POP) {
            for (int i = 0; i < 60; i++) {
                Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.7 + 0.3, Math.abs(r.nextGaussian()) + 0.4).normalize().scale(0.12 + r.nextDouble() * 0.28);
                add(i % 3 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME, photo, d.x, d.y, d.z);
            }
            for (int i = 0; i < 24; i++) add(ParticleTypes.FIREWORK, photo, r.nextGaussian() * 0.18, r.nextGaussian() * 0.18 + 0.08, Math.abs(r.nextGaussian()) * 0.18);
            for (int i = 0; i < 12; i++) add(ParticleTypes.CLOUD, photo, r.nextGaussian() * 0.06, r.nextGaussian() * 0.04, 0.05 + r.nextDouble() * 0.08);
        }
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        // in flight, soul fire streaming off him
        if (OfrendaBlocking.flying(t)) {
            for (int i = 0; i < 2; i++) add(ParticleTypes.SOUL_FIRE_FLAME, g.at().add(r.nextGaussian() * 0.25, 0.4 + r.nextDouble() * 0.8, r.nextGaussian() * 0.25), 0, 0.005, 0);
        } else if (g.shown() && !OfrendaBlocking.inVan(t) && t > POP && t % 5 == 0) {
            // a ghost: now and then a soul rises off his wisps
            add(ParticleTypes.SOUL, g.at().add(r.nextGaussian() * 0.3, 0.15 + r.nextDouble() * 0.3, r.nextGaussian() * 0.3), 0, 0.02, 0);
        }
        // the landing: a ring of dust thrown out
        if (t == LAND) {
            for (int i = 0; i < 26; i++) {
                double w = i * Math.PI * 2 / 26;
                add(ParticleTypes.POOF, OfrendaBlocking.LAND_MARK.add(Math.cos(w) * 0.6, 0.1, Math.sin(w) * 0.6), Math.cos(w) * 0.16, 0.01, Math.sin(w) * 0.16);
            }
        }
        // his hand through the small one's head: a puff of soul fire each time
        if (t == PAT + 13 || t == PAT + 26) {
            Vec3 head = OfrendaBlocking.eyes(OfrendaBlocking.Mourner.SMALL, t).add(0, 0.2, 0);
            for (int i = 0; i < 8; i++) add(ParticleTypes.SOUL_FIRE_FLAME, head.add(r.nextGaussian() * 0.12, r.nextDouble() * 0.15, r.nextGaussian() * 0.12), 0, 0.02, 0);
        }
        // the mourners' candles, burning (2026-12-17, the user: "the candles the papons bring in should have some flame particle on them")
        for (Vec3 f : FLAMES) {
            if (r.nextInt(3) == 0) add(ParticleTypes.SMALL_FLAME, f, 0, 0.004, 0);
            if (r.nextInt(14) == 0) add(ParticleTypes.SMOKE, f.add(0, 0.08, 0), 0, 0.01, 0);
        }
        // the candle blown out: its smoke going up, thinning
        int d = t - BLOWN;
        if (d >= 0 && d < 70 && t < CFAINT + 4 && r.nextInt(1 + d / 14) == 0) {
            Vec3 wick = OfrendaBlocking.mourner(OfrendaBlocking.CANDLE_FAN, t).local(0.42, 0, 0.5);
            add(ParticleTypes.SMOKE, wick, (r.nextDouble() - 0.5) * 0.004, 0.025, (r.nextDouble() - 0.5) * 0.004);
            if (d < 6) add(ParticleTypes.CAMPFIRE_COSY_SMOKE, wick, 0, 0.012, 0);
        }
        // the van's ghost: soul fire drawn in to a ball where it stood, then it squashes up out of it in a burst of souls
        OfrendaBlocking.Van v = OfrendaBlocking.van(t);
        Vec3 heart = v.local(0, 0.9, 0);
        if (t >= SUMMON - 8 && t < SUMMON + FORM_T) {
            float form = v.form();
            for (int i = 0; i < 6; i++) {
                Vec3 from = heart.add(r.nextGaussian() * 1.6, r.nextGaussian() * 0.8, r.nextGaussian() * 2.4);
                Vec3 in = heart.subtract(from).scale(0.12);
                add(ParticleTypes.SOUL_FIRE_FLAME, from, in.x, in.y, in.z);
            }
            if (form > 0) for (int i = 0; i < 4; i++)
                add(ParticleTypes.SOUL, v.local((r.nextDouble() * 2 - 1) * 1.4 * form, 0.2 + r.nextDouble() * 1.6 * form, (r.nextDouble() * 2 - 1) * 2.8 * form), 0, 0.03, 0);
        }
        if (t >= SUMMON + FORM_T - 4 && t < SUMMON + FORM_T - 3) {
            for (int i = 0; i < 40; i++) add(ParticleTypes.SOUL_FIRE_FLAME, heart, r.nextGaussian() * 0.18, r.nextDouble() * 0.15, r.nextGaussian() * 0.25);
            for (int i = 0; i < 16; i++) add(ParticleTypes.SOUL, heart.add(r.nextGaussian(), 0, r.nextGaussian() * 1.8), 0, 0.05, 0);
            add(ParticleTypes.FLASH, heart, 0, 0, 0);
        }
        if (v.form() > 0 && t % 6 == 0) add(ParticleTypes.SOUL, v.local((r.nextDouble() * 2 - 1) * 1.1, 0.1, (r.nextDouble() * 2 - 1) * 2.6), 0, 0.02, 0);
        // a ghost's exhaust: a cough of soul fire as it turns over, then a thin trail of it
        Vec3 pipe = v.local(-0.55, 0.35, -CaravanEntity.HALF_LENGTH - 0.1);
        if (t >= START && t < START + 12) for (int i = 0; i < 3; i++) add(ParticleTypes.SOUL_FIRE_FLAME, pipe, r.nextGaussian() * 0.03, 0.03, -0.04 - r.nextDouble() * 0.05);
        else if (t >= START + 12 && t < ROOM && t % 2 == 0) add(t % 4 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME, pipe, r.nextGaussian() * 0.01, 0.02, -0.03);
    }

    private static void add(ParticleOptions type, Vec3 at, double vx, double vy, double vz) {
        var level = Minecraft.getInstance().level;
        if (level != null) level.addParticle(type, true, at.x, at.y, at.z, vx, vy, vz);
    }

    private static void hud(SceneCtx c, net.minecraft.client.gui.GuiGraphics g, int w, int h, float partial) {
        float time = c.time(partial), still = held(time);
        if (com.groid.papon.finale.Show.photo(time)) StillPicture.draw(g, w, h);
        else StillPicture.drop();
        float flash = OfrendaFx.flash(still);
        if (flash > 0.004F) g.fill(0, 0, w, h, ((int) (Math.min(1, flash) * 255) & 0xFF) << 24 | 0xC8EBFF);
        if (OfrendaCamera.mirrorShot(still) > 0) mirrorFrame(g, w, h);
        OfrendaCamera.Grading gr = OfrendaCamera.grade(still);
        com.groid.cine.client.Grade.wash(g, w, h, gr.wash(), gr.washColor());
        com.groid.cine.client.Grade.vignette(g, w, h, gr.vignette(), gr.vignetteColor());
        // (the grade is the picture's: the bars stay black)
        int bar = Math.round(h * 0.11F * com.groid.cine.client.CineCamera.bars(partial));
        if (bar > 0 && (gr.wash() > 0.004F || gr.vignette() > 0.004F)) { g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); }
        title(g, w, h, still);
        float white = com.groid.papon.finale.Show.flash(time);        // the Harbinger's flash
        if (white > 0.004F) g.fill(0, 0, w, h, (int) (Math.min(1, white) * 255) << 24 | 0xFFFFFF);
        logo(g, w, h, OfrendaCamera.logo(time));
        float black = OfrendaCamera.black(time);
        if (black > 0.002F) g.fill(0, 0, w, h, ((int) (black * 255) & 0xFF) << 24);
        caption(g, w, h, Math.max(bar, 26), time);
        words(g, w, h, "cine.papon.finale.days_later", OfrendaCamera.card(time));
        words(g, w, h, "cine.papon.finale.thanks", OfrendaCamera.thanks(time));
    }

    /** White words in the middle of the black, {@code k} of the way in; half as big again as the chat's, less if the window is too narrow for them. */
    private static void words(net.minecraft.client.gui.GuiGraphics g, int w, int h, String key, float k) {
        if (k <= 0.02F) return;
        var font = Minecraft.getInstance().font;
        String text = Component.translatable(key).getString();
        float big = Math.min(1.5F, w * 0.9F / font.width(text));
        g.pose().pushPose();
        g.pose().translate(w / 2F, h / 2F, 0);
        g.pose().scale(big, big, 1F);
        g.drawString(font, text, -font.width(text) / 2, -4, Math.max(4, (int) (k * 255)) << 24 | 0xFFFFFF, false);
        g.pose().popPose();
    }

    private static final ResourceLocation LOGO_ART = PaponMod.id("textures/gui/groid_pack_og.png");
    private static final int LOGO_W = 868, LOGO_H = 288;

    /** The pack's own title over the still picture (FinaleLook.LOGO of the window wide), the picture a little darker behind it. */
    private static void logo(net.minecraft.client.gui.GuiGraphics g, int w, int h, float k) {
        if (k <= 0.004F) return;
        g.fill(0, 0, w, h, (int) (k * com.groid.papon.finale.FinaleLook.LOGO_DIM * 255) << 24);
        int lw = (int) Math.min(w * com.groid.papon.finale.FinaleLook.LOGO, h * 0.8F * LOGO_W / LOGO_H), lh = lw * LOGO_H / LOGO_W;
        Minecraft.getInstance().getTextureManager().getTexture(LOGO_ART).setFilter(true, false);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1F, 1F, 1F, k);
        g.blit(LOGO_ART, (w - lw) / 2, (h - lh) / 2, lw, lh, 0F, 0F, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
        g.setColor(1F, 1F, 1F, 1F);
    }

    /** A player's name slammed on over the lower left as he comes on ({@link com.groid.papon.finale.Show#title}), his part over it. */
    private static void title(net.minecraft.client.gui.GuiGraphics g, int w, int h, float time) {
        var ti = com.groid.papon.finale.Show.title(time);
        if (ti == null || ti.alpha() < 0.02F) return;
        var font = Minecraft.getInstance().font;
        Component name = Component.literal(ti.name()).withStyle(net.minecraft.ChatFormatting.BOLD);
        float in = Math.max(0, 1 - ti.since() / 4F), big = h / 7.2F / 9F * (1 + 0.5F * in * in), small = h / 20F / 9F;
        int a = Math.max(4, (int) (ti.alpha() * 255)), y = (int) (h * 0.8F), half = h / 11, line = Math.max(1, h / 120);
        float x = w / 14F - w * 0.05F * Math.max(0, 1 - ti.since() / 5F);
        int right = (int) (x + font.width(name) * big + h / 16F);
        g.fill(0, y - half, right, y + half, (int) (150 * ti.alpha()) << 24 | 0x0A080E);
        g.fill(0, y + half, right, y + half + line, a << 24 | 0xFFC43C);
        g.pose().pushPose();
        g.pose().translate(x, y - 4F * big, 0);
        g.pose().scale(big, big, 1F);
        g.drawString(font, name, 0, 0, a << 24 | 0xFFFFFF, false);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(x, y - half - 10F * small, 0);
        g.pose().scale(small, small, 1F);
        g.drawString(font, ti.part(), 0, 0, a << 24 | 0xFFC43C, false);
        g.pose().popPose();
    }

    /** The rear-view mirror's frame round the picture: dark plastic, a wide window with round ends, a thin bright rim of glass. */
    static void mirrorFrame(net.minecraft.client.gui.GuiGraphics g, int w, int h) {
        int ww = (int) (w * 0.8), wh = (int) (h * 0.5), x0 = (w - ww) / 2, y0 = (h - wh) / 2, r = wh / 2;
        int body = 0xFF15181C, rim = 0x60C8E0FF;
        for (int y = 0; y < h; y++) {
            int dy = y - (y0 + r), half = y < y0 || y >= y0 + wh ? -1 : (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            if (half < 0) { g.fill(0, y, w, y + 1, body); continue; }
            int a = x0 + r - half, b = x0 + ww - r + half;
            g.fill(0, y, a, y + 1, body);
            g.fill(b, y, w, y + 1, body);
            g.fill(a, y, a + 1, y + 1, rim);
            g.fill(b - 1, y, b, y + 1, rim);
        }
    }

    // ------------------------------------------------------------------ the set

    private static void prop(PoseStack pose, MultiBufferSource buffers, Vec3 cam, String name, String skin, Vec3 at, float yaw, float pitch,
                             float roll, float scale, int light, float alpha) {
        if (!FinaleLight.sees(at, FinaleProps.reach(name) * scale)) return;
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (pitch != 0) pose.mulPose(Axis.XP.rotationDegrees(pitch));
        if (roll != 0) pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(scale, scale, scale);
        FinaleProps.draw(pose, buffers, name, skin, light, alpha);
        pose.popPose();
    }

    /** One of Act III's props (finale/Rope.props). */
    static void drawProp(PoseStack pose, MultiBufferSource buffers, Vec3 cam, String name, Vec3 at, float yaw, float pitch, float roll, float scale, int light) {
        prop(pose, buffers, cam, name, "", at, yaw, pitch, roll, scale, light, 1F);
    }

    /** Farther than this from the camera, squared, the ones at the altar are not drawn: they are out of the picture from the road on. */
    private static final double FAR = 160 * 160;

    private static void render(SceneCtx c, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        com.groid.papon.client.mesh.SkinnedMesh.scene = true;
        Quick.picture();
        var sorted = com.mojang.blaze3d.systems.RenderSystem.getVertexSorting();
        var projection = com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix();
        com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(projection, Quick.FAR_FIRST);
        Quick.Source quick = Quick.Source.ALL.of(buffers);
        try {
            all(c, pose, quick, cam, partial);
        } finally {
            quick.endBatch();
            com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(projection, sorted);
            com.groid.papon.client.mesh.SkinnedMesh.scene = false;
        }
    }

    private static void all(SceneCtx c, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        // from the flash on, the picture: everybody at that one instant
        float time = held(c.time(partial));
        FinalePerf.frame(OfrendaCamera.name(time) + " " + time);
        long clock = FinalePerf.now();
        FinaleLight.on = true;
        cast();
        Ahead.work(time);
        int lit = Actor.light(FinaleSet.ALTAR.add(0, 0, 1));
        prop(pose, buffers, cam, "altar", OfrendaFx.flames(time) > 0.5F ? "blue" : "", FinaleSet.ALTAR, 0, 0, 0, 1F, lit, 1F);
        if (time < COAST) for (com.groid.papon.finale.Rope.Prop k : com.groid.papon.finale.Rope.KEEPS) prop(pose, buffers, cam, k.mesh(), "", k.at(), k.yaw(), k.pitch(), k.roll(), k.scale(), lit, 1F);
        // the photo comes alive, glowing until he is out of it
        float glow = Cam.window(time, GLOW, RISE, POP, POP + 20);
        OfrendaBlocking.Photo ph = OfrendaBlocking.photo(time);
        int photoLight = glow > 0 ? LightTexture.pack(Math.max(LightTexture.block(lit), (int) (15 * glow)), LightTexture.sky(lit)) : lit;
        prop(pose, buffers, cam, "frame", ph.skin(), ph.at(), ph.yaw(), ph.pitch(), ph.roll(), 1F, photoLight, 1F);
        prop(pose, buffers, cam, "toque", "", FinaleSet.TOQUE, 18, 0, 0, 0.8F, lit, 1F);
        prop(pose, buffers, cam, "mustache", "", FinaleSet.MUSTACHE, -14, 0, 0, 1F, lit, 1F);
        if (time >= PLATE_DOWN) prop(pose, buffers, cam, "plate", "", FinaleSet.PLATE, 8, 0, 0, 0.8F, lit, 1F);
        if (time >= FLOWER_DOWN) prop(pose, buffers, cam, "flower", "", FinaleSet.FLOWER, 64, 90, 0, 1F, lit, 1F);
        // the ticket: falling like a leaf, then lying at the photo's foot (it stays there: he takes only its ghost)
        OfrendaBlocking.Ticket tk = OfrendaBlocking.ticket(time);
        if (tk.shown()) prop(pose, buffers, cam, "ticket", "", tk.at().add(0, 0.02, 0), tk.yaw(), tk.pitch(), tk.roll(), 0.6F,
                Math.max(lit, Actor.light(tk.at())), 1F);
        // the flag dropped in the grass when he came out
        if (OfrendaBlocking.flagDropped(time)) prop(pose, buffers, cam, "flag", "", OfrendaBlocking.DROPPED_FLAG, 30, 90, 0, 0.66F, lit, 1F);
        // the mourners, in his light as well as the candles'
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(time);
        float shine = g.shown() ? 10 * OfrendaFx.light(time) : 0;
        org.joml.Matrix4f toWorld = new org.joml.Matrix4f(pose.last().pose()).invert();
        FLAMES.clear();
        for (Map.Entry<Mourner, FinaleActorEntity> e : MOURNERS.entrySet()) {
            OfrendaBlocking.Pose p = OfrendaBlocking.mourner(e.getKey(), time);
            if (!p.shown() || p.at().distanceToSqr(cam) > FAR) continue;
            dress(e.getValue(), time, p, OfrendaBlocking.mourner(e.getKey(), time + BLEND));
            int from = Actor.light(p.at()), light = LightTexture.pack(Math.max(LightTexture.block(from),
                    Math.min(15, (int) (shine - 0.8 * p.at().distanceTo(g.at())))), LightTexture.sky(from));
            e.getValue().face = OfrendaFace.mourner(e.getKey(), time, cam);
            e.getValue().acting = com.groid.papon.finale.Acting.mourner(e.getKey(), time);
            Actor.draw(e.getValue(), p.at(), p.yaw(), 1F, time, light, 0F, pose, buffers, cam, null);
            org.joml.Vector3f f = e.getValue().flameView;
            if (f != null) {
                org.joml.Vector3f w = toWorld.transformPosition(new org.joml.Vector3f(f));
                FLAMES.add(cam.add(w.x, w.y, w.z));
            }
        }
        // the old van, a ghost like him, and him: both see-through, and see-through draws in order (each writes depth), so the farther
        // first; in the van he goes first, or its body hides him
        OfrendaBlocking.Van v = OfrendaBlocking.van(time);
        boolean ghostFirst = OfrendaBlocking.inVan(time) || g.at().distanceToSqr(cam) > v.at().add(0, 1, 0).distanceToSqr(cam);
        if (ghostFirst) drawGhost(g, time, pose, buffers, cam);
        boolean pigIn = time >= ROAD && time >= PIG_SIT - 14;
        int ticks = (int) Math.min(3, Math.max(0, Math.floor(time) - Math.floor(walkedAt)));
        walkedAt = time;
        if (pigIn) pigGhost(time, ticks, pose, buffers, cam);
        if (van != null && v.form() > 0 && FinaleLight.seesCar(v.at(), v.yaw(), v.scale(), cam)) {
            CaravanEntity car = van;
            // nose up a hill (Act II) or swinging from La Mano's grip: the whole van tipped round its feet (Actor's tilt: + is nose down)
            Actor.draw(car, v.at(), v.yaw(), v.scale(), time, LightTexture.FULL_BRIGHT, -v.pitch(), pose, buffers, cam, e -> {
                car.actorTint = VAN_TINT;
                car.setSquash(v.form());
                car.actorEngine(v.engine());
                car.actorDoor(OfrendaBlocking.doorOpen(time));
                car.engineTicks = (int) v.engineFor();
                car.wheelSpinO = car.wheelSpin = (float) (v.rolled() / WHEEL);
                car.bodyRollO = car.bodyRoll = v.roll();
            });
        }
        if (!ghostFirst) drawGhost(g, time, pose, buffers, cam);
        if (time >= ROAD) road(time, ticks, pose, buffers, cam);
        if (time >= ROAD && !pigIn) pigGhost(time, ticks, pose, buffers, cam);
        FinalePerf.part("altar, mourners, him, the van", clock);
        if (time >= COAST) LineCast.draw(time, pose, buffers, cam);
        clock = FinalePerf.now();
        FinaleFx.draw(time, pose, buffers, cam);
        FinalePerf.part("fx", clock);
        WispWords.draw(time, pose, buffers, cam);
    }

    /** The pig's ghost (2026-12-18, the user: "the pig never appears in the car"): see-through like him, so drawn before the van once
     *  it is inside it (the van's body wrote depth over it), after the van out on the road. */
    private static void pigGhost(float time, int ticks, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        var h = com.groid.papon.finale.Road.pigGhost(time);
        if (pig != null && h.shown()) {
            // the same pig, blue and see-through like him (FinaleActorRenderer's ghost tint), full bright
            pose.pushPose();
            pose.translate(h.at().x - cam.x, h.at().y - cam.y, h.at().z - cam.z);
            if (h.pitch() != 0) {
                // sat up about its rump, not its feet
                double ry = Math.toRadians(h.yaw());
                Vec3 rump = new Vec3(Math.sin(ry) * com.groid.papon.finale.Road.RUMP_BACK, com.groid.papon.finale.Road.RUMP_UP, -Math.cos(ry) * com.groid.papon.finale.Road.RUMP_BACK);
                pose.translate(rump.x, rump.y, rump.z);
                // (about its left-to-right axis a positive angle dips the nose: it lay face down in the seat)
                pose.mulPose(new org.joml.Quaternionf().fromAxisAngleDeg((float) Math.cos(ry), 0F, (float) Math.sin(ry), -h.pitch()));
                pose.translate(-rump.x, -rump.y, -rump.z);
            }
            pig.setPos(h.at());
            pig.setYRot(h.yaw());
            pig.yRotO = pig.yBodyRot = pig.yBodyRotO = h.yaw();
            // its head: level out of the windscreen, glancing about, turned to him (a mob's head yaw: + to its right, so less)
            pig.yHeadRot = pig.yHeadRotO = h.yaw() - h.headYaw();
            pig.setXRot(h.headPitch());
            pig.xRotO = h.headPitch();
            pig.tickCount = (int) time;
            // its legs paddle while it floats over to the van, still once it sits
            for (int i = 0; i < ticks; i++) pig.walkAnimation.update(time < PIG_SIT - 6 ? 0.45F : 0F, 0.3F);
            MultiBufferSource blue = type -> new Tinted(buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(ghostSkin())), 1F, 1F, 1F, 0.78F);
            try {
                Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(pig).render(pig, h.yaw(), time - (float) Math.floor(time), pose, blue, LightTexture.FULL_BRIGHT);
            } catch (Throwable ignored) {
                // no ghost pig rather than no scene
            } finally {
                pose.popPose();
            }
        }
    }

    /** Act II's animals, from {@link com.groid.papon.finale.Road}: the pig on the road, the porkchop, the pig's ghost. */
    private static void road(float time, int ticks, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        // (ticks: the legs step once a tick, as a mob's do; once a frame ran them three times too fast at 60 fps)
        var p = com.groid.papon.finale.Road.pig(time);
        if (pig != null && p.shown()) {
            // its legs go only as fast as it walks (it stands frozen in the lamps, trembling)
            for (int i = 0; i < ticks; i++) pig.walkAnimation.update(time < THROUGH ? (float) Math.min(1, com.groid.papon.finale.Road.pigPace(time) * 4) : 0F, 0.4F);
            // its head: snuffling at the verge as it wanders, then up into the lamps, trembling
            float look = time < PIG_SEEN - 36 ? 18F * (float) Math.sin(time * 0.15) : 4F * (float) Math.sin(time * 2.3);
            float nose = time < PIG_SEEN - 36 ? 20F + 10F * (float) Math.sin(time * 0.31) : -12F;
            Actor.draw(pig, p.at(), p.yaw(), 1F, time, Actor.light(p.at()), p.pitch(), pose, buffers, cam, e -> {
                pig.yHeadRot = pig.yHeadRotO = p.yaw() + look;
                pig.setXRot(nose);
                pig.xRotO = nose;
            });
        }
        var k = com.groid.papon.finale.Road.porkchop(time);
        if (chop != null && k.shown()) Actor.draw(chop, k.at(), k.yaw(), 0.9F, time, Actor.light(k.at()), 0F, pose, buffers, cam, null);
        LaMano.draw(com.groid.papon.finale.Road.hand(time), pose, buffers, cam);
    }

    private static final ResourceLocation PIG_SKIN = new ResourceLocation("textures/entity/pig/pig.png");
    private static ResourceLocation ghostSkin;

    /**
     * The pig's ghost's skin (2026-12-18, the user: "make the ghost pig blue instead of pink"): the pig's own texture as his ghost's
     * blue, made once from its brightness (a blue multiply over pink came out pink-purple). Its eyes and snout kept: the contrast
     * pulled up, as the animatic does it.
     */
    private static ResourceLocation ghostSkin() {
        if (ghostSkin != null) return ghostSkin;
        ghostSkin = PIG_SKIN;
        try (var in = Minecraft.getInstance().getResourceManager().open(PIG_SKIN)) {
            com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(in);
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int c = img.getPixelRGBA(x, y);                // ABGR
                    int a = c >>> 24, b = (c >> 16) & 255, g = (c >> 8) & 255, r = c & 255;
                    float lum = (0.299F * r + 0.587F * g + 0.114F * b) / 255F;
                    lum = net.minecraft.util.Mth.clamp((lum - 0.55F) * 2.2F + 0.62F, 0F, 1F);
                    int nr = (int) (255 * net.minecraft.util.Mth.clamp(lum * 0.6F + 0.06F, 0F, 1F));
                    int ng = (int) (255 * net.minecraft.util.Mth.clamp(lum * 0.86F + 0.06F, 0F, 1F));
                    int nb = (int) (255 * net.minecraft.util.Mth.clamp(lum * 1.2F + 0.06F, 0F, 1F));
                    img.setPixelRGBA(x, y, a << 24 | nb << 16 | ng << 8 | nr);
                }
            }
            ghostSkin = Minecraft.getInstance().getTextureManager().register("papon_ghost_pig", new net.minecraft.client.renderer.texture.DynamicTexture(img));
        } catch (Exception e) {
            com.groid.papon.PaponMod.LOG.warn("[finale] no ghost pig skin: {}", e.toString());
        }
        return ghostSkin;
    }

    /** Every vertex's colour multiplied (the models write colour through the one bulk call). */
    private record Tinted(com.mojang.blaze3d.vertex.VertexConsumer to, float r, float g, float b, float a) implements com.mojang.blaze3d.vertex.VertexConsumer {
        @Override public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            to.vertex(x, y, z, red * r, green * g, blue * b, alpha * a, u, v, overlay, light, nx, ny, nz);
        }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer vertex(double x, double y, double z) { to.vertex(x, y, z); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer color(int red, int green, int blue, int alpha) {
            to.color((int) (red * r), (int) (green * g), (int) (blue * b), (int) (alpha * a)); return this;
        }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer uv(float u, float v) { to.uv(u, v); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer overlayCoords(int u, int v) { to.overlayCoords(u, v); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer uv2(int u, int v) { to.uv2(u, v); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer normal(float x, float y, float z) { to.normal(x, y, z); return this; }
        @Override public void endVertex() { to.endVertex(); }
        @Override public void defaultColor(int red, int green, int blue, int alpha) { to.defaultColor(red, green, blue, alpha); }
        @Override public void unsetDefaultColor() { to.unsetDefaultColor(); }
    }

    private static void drawGhost(OfrendaBlocking.Pose g, float time, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        if (ghost != null && g.shown()) {
            dress(ghost, time, g, OfrendaBlocking.ghost(time + BLEND));
            ghost.face = OfrendaFace.ghost(time, cam);
            ghost.acting = com.groid.papon.finale.Acting.ghost(time);
            Actor.draw(ghost, g.at(), g.yaw(), OfrendaBlocking.GHOST_SCALE, time, LightTexture.FULL_BRIGHT, 0F, pose, buffers, cam, null);
        }
        // the ticket's ghost, hanging in the air in front of him
        OfrendaBlocking.Ticket k = OfrendaBlocking.ghostTicket(time);
        if (k.shown()) prop(pose, buffers, cam, "ticket", "", k.at(), k.yaw(), k.pitch(), k.roll(), OfrendaBlocking.GHOST_TICKET, LightTexture.FULL_BRIGHT, 0.85F);
    }
}
