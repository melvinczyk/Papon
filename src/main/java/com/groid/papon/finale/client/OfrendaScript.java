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
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumMap;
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
    /** The old van shines a little too, as he does. */
    private static final int VAN_LIGHT = 11;

    public static void register() {
        ClientScenes.register(KEY, OfrendaScript::build);
    }

    // ------------------------------------------------------------------ the actors (client-only copies, made once a scene)

    @Nullable private static FinaleActorEntity ghost;
    private static final Map<Mourner, FinaleActorEntity> MOURNERS = new EnumMap<>(Mourner.class);
    @Nullable private static CaravanEntity van;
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
    }

    private static void uncast() {
        castIn = null;
        ghost = null;
        van = null;
        MOURNERS.clear();
    }

    /**
     * Puts the blocking's clip and prop on an actor copy (a new clip, or the same one started again, plays from its start): {@code next}
     * is its pose {@link com.groid.papon.finale.Ofrenda#BLEND} later, so that the clip, blended into, starts on its tick.
     */
    private static void dress(FinaleActorEntity a, OfrendaBlocking.Pose now, OfrendaBlocking.Pose next) {
        OfrendaBlocking.Pose p = next.shown() ? next : now;
        String clip = p.clip() + "@" + (int) p.clipFrom();
        if (!clip.equals(a.getPersistentData().getString("clip"))) {
            a.getPersistentData().putString("clip", clip);
            a.play(p.clip());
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
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id, SoundSource.VOICE, VOICE, 1.0F, RANDOM, false, 0,
                SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false));
        CineHud.say(Component.literal("Papon"), GOLD, Component.translatable("speech.papon.boss2." + line), VoiceLines.ticks(line, 50) + 16);
    }

    /** His voice's volume: heard 16 x VOICE blocks off (LINEAR), near full where the camera stands to film him. */
    private static final float VOICE = 1.6F;

    /** Where a cue's sound comes from. */
    private static Vec3 source(String who, float t) {
        return switch (who) {
            case "altar" -> FinaleSet.ALTAR.add(0, 1, 2.5);
            case "ghost" -> OfrendaBlocking.face(t);
            case "van" -> OfrendaBlocking.van(t).local(0, 1, 0);
            default -> OfrendaBlocking.chest(Mourner.valueOf(who), t);
        };
    }

    // ------------------------------------------------------------------ the board

    private static Storyboard build() {
        uncast();
        Storyboard sb = OfrendaCamera.board();
        for (Line l : LINES) sb.at(l.at(), (c, t) -> say(l.id(), t));
        // the mourners' wailing, honking, gasping, screaming and fainting, from wherever each of them is
        for (Cue q : CUES) sb.at(q.at(), (c, t) -> CineSound.at(q.sound(), source(q.who(), t), q.volume() * duck(t), q.pitch()));
        return sb
                // ---- sound
                .at(CRICKETS, (c, t) -> CineSound.ramp("papon:finale.night", null,
                        time -> Cam.ramp(time, CRICKETS, CRICKETS + 60) * 0.6F * (1F - Cam.ramp(time, FADE_OUT, FADE_OUT + FADE_T)) * night(time) * duck(time),
                        time -> 1F))
                .at(POP, (c, t) -> CineFx.shake(FinaleSet.PHOTO, 16F, 0.4F, 14))
                .at(SCREAM_AT, (c, t) -> CineFx.shake(OfrendaBlocking.face(t), 16F, 0.5F, 26))
                .at(BOARD + 6, (c, t) -> CineSound.at("papon:caravan.door_close", OfrendaBlocking.van(t).local(1, 1, 0.6), 0.8F, 1.0F))
                .at(START, (c, t) -> CineSound.at("papon:caravan.start", OfrendaBlocking.van(t).local(0, 1, 1.5), 1.0F, 1.0F))
                .at(DRIVE - 6, (c, t) -> CineSound.ramp("papon:caravan.drive", null,
                        time -> 0.8F * (1F - Cam.ramp(time, FADE_OUT - 20, FADE_OUT + FADE_T)),
                        time -> 0.8F + 0.5F * (float) (OfrendaBlocking.van(time).speed() / OfrendaBlocking.CRUISE)))
                // ---- the black, the card, the set
                .hud(OfrendaScript::hud)
                .render(OfrendaScript::render)
                .onEnd((c, t) -> uncast());
    }

    private static void hud(SceneCtx c, net.minecraft.client.gui.GuiGraphics g, int w, int h, float partial) {
        float time = c.time(partial);
        float flash = OfrendaFx.flash(time);
        if (flash > 0.004F) g.fill(0, 0, w, h, ((int) (Math.min(1, flash) * 255) & 0xFF) << 24 | 0xC8EBFF);
        float black = OfrendaCamera.black(time);
        if (black > 0.002F) g.fill(0, 0, w, h, ((int) (black * 255) & 0xFF) << 24);
        float card = OfrendaCamera.card(time);
        if (card > 0.02F) {
            var font = Minecraft.getInstance().font;
            String text = Component.translatable("cine.papon.finale.days_later").getString();
            g.pose().pushPose();
            g.pose().translate(w / 2F, h / 2F, 0);
            g.pose().scale(1.5F, 1.5F, 1F);
            int a = Math.max(4, (int) (card * 255));
            g.drawString(font, text, -font.width(text) / 2, -4, (a << 24) | 0xFFFFFF, false);
            g.pose().popPose();
        }
    }

    // ------------------------------------------------------------------ the set

    private static void prop(PoseStack pose, MultiBufferSource buffers, Vec3 cam, String name, String skin, Vec3 at, float yaw, float pitch,
                             float roll, float scale, int light, float alpha) {
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (pitch != 0) pose.mulPose(Axis.XP.rotationDegrees(pitch));
        if (roll != 0) pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(scale, scale, scale);
        FinaleProps.draw(pose, buffers, name, skin, light, alpha);
        pose.popPose();
    }

    private static void render(SceneCtx c, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        float time = c.time(partial);
        cast();
        int lit = Actor.light(FinaleSet.ALTAR.add(0, 0, 1));
        prop(pose, buffers, cam, "altar", OfrendaFx.flames(time) > 0.5F ? "blue" : "", FinaleSet.ALTAR, 0, 0, 0, 1F, lit, 1F);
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
        for (Map.Entry<Mourner, FinaleActorEntity> e : MOURNERS.entrySet()) {
            OfrendaBlocking.Pose p = OfrendaBlocking.mourner(e.getKey(), time);
            if (!p.shown()) continue;
            dress(e.getValue(), p, OfrendaBlocking.mourner(e.getKey(), time + BLEND));
            int from = Actor.light(p.at()), light = LightTexture.pack(Math.max(LightTexture.block(from),
                    Math.min(15, (int) (shine - 0.8 * p.at().distanceTo(g.at())))), LightTexture.sky(from));
            e.getValue().face = OfrendaFace.mourner(e.getKey(), time, cam);
            Actor.draw(e.getValue(), p.at(), p.yaw(), 1F, time, light, 0F, pose, buffers, cam, null);
        }
        // the old van, a ghost like him, and him: both see-through, and see-through draws in order (each writes depth), so the farther
        // first; in the van he goes first, or its body hides him
        OfrendaBlocking.Van v = OfrendaBlocking.van(time);
        boolean ghostFirst = OfrendaBlocking.inVan(time) || g.at().distanceToSqr(cam) > v.at().add(0, 1, 0).distanceToSqr(cam);
        if (ghostFirst) drawGhost(g, time, pose, buffers, cam);
        if (van != null) {
            CaravanEntity car = van;
            Actor.draw(car, v.at(), v.yaw(), 1F, time, LightTexture.pack(VAN_LIGHT, 0), 0F, pose, buffers, cam, e -> {
                car.actorEngine(v.engine());
                car.engineTicks = (int) v.engineFor();
                car.wheelSpinO = car.wheelSpin = (float) (v.rolled() / WHEEL);
            });
        }
        if (!ghostFirst) drawGhost(g, time, pose, buffers, cam);
        FinaleFx.draw(time, pose, buffers, cam);
    }

    private static void drawGhost(OfrendaBlocking.Pose g, float time, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        if (ghost != null && g.shown()) {
            dress(ghost, g, OfrendaBlocking.ghost(time + BLEND));
            ghost.face = OfrendaFace.ghost(time, cam);
            Actor.draw(ghost, g.at(), g.yaw(), OfrendaBlocking.GHOST_SCALE, time, LightTexture.FULL_BRIGHT, 0F, pose, buffers, cam, null);
        }
        // the ticket's ghost, hanging in the air in front of him
        OfrendaBlocking.Ticket k = OfrendaBlocking.ghostTicket(time);
        if (k.shown()) prop(pose, buffers, cam, "ticket", "", k.at(), k.yaw(), k.pitch(), k.roll(), OfrendaBlocking.GHOST_TICKET, LightTexture.FULL_BRIGHT, 0.85F);
    }
}
