package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.CineFx;
import com.groid.cine.client.CineHud;
import com.groid.cine.client.CineScript;
import com.groid.cine.client.CineSound;
import com.groid.cine.client.ClientScenes;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Shot;
import com.groid.cine.client.Storyboard;
import com.groid.papon.PaponMod;
import com.groid.papon.finale.FinaleActorEntity;
import com.groid.papon.finale.FinaleSet;
import com.groid.papon.vehicle.CaravanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act I's camera, card, sound and altar (client; the director is finale/OfrendaScene, the clock finale/Ofrenda). The altar and
 * everything laid on it are 3dixel props ({@link FinaleProps}); the ticket's fall is drawn here, from the clock.
 *
 * <p>The scene's frame: anchor = the altar's back on the ground, front = south (toward the lot), right = west. So {@code c.at(f, r, u)}
 * is f blocks out in front of the altar, r to the west, u up.
 */
public final class OfrendaScript {
    private OfrendaScript() {}

    private static final int GOLD = 0xF2C14E;
    private static final Component PAPON = Component.literal("Papon");
    private static final RandomSource RANDOM = RandomSource.create();

    public static void register() {
        ClientScenes.register(KEY, OfrendaScript::build);
    }

    // ------------------------------------------------------------------ who is where

    @Nullable
    private static FinaleActorEntity ghost(SceneCtx c) {
        return c.subject() instanceof FinaleActorEntity a ? a : null;
    }

    @Nullable
    private static CaravanEntity van(SceneCtx c) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        var l = level.getEntitiesOfClass(CaravanEntity.class, new AABB(FinaleSet.PARKING, FinaleSet.PARKING).inflate(400), e -> true);
        return l.isEmpty() ? null : l.get(0);
    }

    private static Vec3 ghostAt(SceneCtx c, float partial) {
        FinaleActorEntity g = ghost(c);
        return g == null ? FinaleSet.ALTAR.add(0, 0.15, 1.9) : g.getPosition(partial);
    }

    /** His face (about 1.4 blocks up). */
    private static Vec3 face(SceneCtx c, float partial) { return ghostAt(c, partial).add(0, 1.4, 0); }

    /** A point by him: {@code f} out in front of the altar from where he floats, {@code r} west, {@code u} up. */
    private static Vec3 by(SceneCtx c, double f, double r, double u) {
        return ghostAt(c, 1F).add(c.front.scale(f)).add(c.right.scale(r)).add(0, u, 0);
    }

    /** Where the falling ticket is at scene time {@code time}: a leaf's fall, swinging side to side, onto the photo's foot. */
    private static Vec3 ticketAt(float time) {
        float k = Cam.k(time, TICKET_FALL, TICKET_LAND);
        double swing = Math.sin(k * Math.PI * 3.5) * (1 - k) * 1.1;
        double drift = Math.cos(k * Math.PI * 1.75) * (1 - k) * 0.5;
        double y = Mth.lerp(1 - (1 - k) * (1 - k), 4.5, 0.02);
        return FinaleSet.TICKET.add(swing, y, drift);
    }

    // ------------------------------------------------------------------ the voice

    private static void say(String line) {
        ResourceLocation id = PaponMod.id("voice.boss2." + line);
        for (int i = 0; i < 2; i++) {
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id, SoundSource.VOICE, 1.0F, 1.0F, RANDOM, false, 0,
                    SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
        CineHud.say(PAPON, GOLD, Component.translatable("speech.papon.boss2." + line),
                com.groid.papon.boss.VoiceLines.ticks(line, 50) + 16);
    }

    // ------------------------------------------------------------------ the board

    private static CineScript build() {
        return Storyboard.of()
                // ---- 1. the mourners: a wide, slow push in over the lot
                .shot(OPEN, LEAVE, "mourners", (c, k, time) -> Cam.handheld(Cam.dolly(c.at(8.4, -1.4, 2.9), c.at(6.0, -0.6, 2.2),
                        c.at(1.0, 0.1, 1.0), Cam.ramp(time, OPEN, LEAVE), 46F), 0.04F, time))
                // ---- 2. home, one by one: the candles stay
                .shot(LEAVE, TICKET_FALL, "home", (c, k, time) -> Cam.look(c.at(5.2, 3.6, 1.4).add(0, 0, 0),
                        c.at(1.5 + 3 * Cam.ramp(time, LEAVE, TICKET_FALL - 20), 0.4, 1.0), 50F))
                // ---- 3. a ticket drifts down like a leaf
                .shot(TICKET_FALL, INSERT, "leaf", (c, k, time) -> Cam.look(c.at(4.4, -0.7, 1.6),
                        ticketAt(time).add(0, 0.05, 0).lerp(FinaleSet.PHOTO.add(0, 0.4, 0), Cam.ramp(time, TICKET_LAND - 30, TICKET_LAND) * 0.5),
                        Mth.lerp(Cam.ramp(time, TICKET_FALL, TICKET_LAND), 46F, 34F)))
                // ---- 4. insert: FINALE
                .shot(INSERT, GLOW, "insert", (c, k, time) -> Cam.dolly(FinaleSet.TICKET.add(0, 1.05, 0.7), FinaleSet.TICKET.add(0, 0.85, 0.55),
                        FinaleSet.TICKET.add(0, 0.02, -0.1), k, 40F))
                // ---- 5. the photo glows and he pushes out through it (low, looking up)
                .shot(GLOW, READ, "rise", (c, k, time) -> Cam.dolly(c.at(5.6, 0.8, 0.5), c.at(5.0, 0.6, 0.6),
                        FinaleSet.PHOTO.add(0, 0.5, 0).lerp(face(c, 1F).add(0, -0.4, 0), Cam.ramp(time, RISE, RISE + 40)), k, 52F))
                // ---- 6. he reads it: "The ending credits?!"
                .shot(READ, SCREAM, "read", (c, k, time) -> Cam.handheld(Cam.dolly(by(c, 3.4, -1.4, 1.6), by(c, 2.9, -1.2, 1.55),
                        face(c, 1F).add(0, -0.2, 0), k, 42F), 0.04F, time))
                // ---- 7. "...WITHOUT ME?!": a push into his face, shaking
                .shot(SCREAM, LOOKUP, "scream", (c, k, time) -> Cam.handheld(Cam.dolly(by(c, 2.8, 0.4, 1.5), by(c, 2.0, 0.3, 1.5),
                        face(c, 1F), Cam.ramp(time, SCREAM, SCREAM + 18), Mth.lerp(Cam.ramp(time, WITHOUT, WITHOUT + 10), 40F, 34F)),
                        0.04F + 0.25F * Cam.window(time, WITHOUT, WITHOUT + 4, WITHOUT + 30, WITHOUT + 48), time))
                // ---- 8. low angle: he looks up for his moon...
                .shot(LOOKUP, MOON, "lookup", (c, k, time) -> Cam.look(by(c, 1.7, 0.9, 0.2),
                        face(c, 1F).add(0, 0.3 + 1.2 * Cam.ramp(time, LOOKUP, MOON), 0), 56F))
                // ...and it is just the moon
                .shot(MOON, FRET, "moon", (c, k, time) -> Cam.look(by(c, 0.9, 0, 1.1), by(c, 0.4, 0, 40),
                        Mth.lerp(k, 30F, 22F)))
                // ---- 9. "Ay, Dios mío... I am going to be late..."
                .shot(FRET, POCKETS, "late", (c, k, time) -> Cam.handheld(Cam.look(by(c, 3.3, 1.6, 1.3), face(c, 1F).add(0, -0.3, 0), 44F), 0.05F, time))
                // ---- 10. the pockets: "Where did I leave the keys...?"
                .shot(POCKETS, REMEMBER, "keys", (c, k, time) -> Cam.handheld(Cam.dolly(by(c, 2.6, -1.1, 0.9), by(c, 2.3, -1.0, 0.9),
                        ghostAt(c, 1F).add(0, 0.85, 0), k, 42F), 0.05F, time))
                // ---- 11. "...Ah. Right.": close on his face, a small smile
                .shot(REMEMBER, VAN_LOOK, "right", (c, k, time) -> Cam.dolly(by(c, 2.1, 0.35, 1.45), by(c, 1.8, 0.3, 1.45), face(c, 1F), k, 32F))
                // ---- 12. over his shoulder at the old see-through van
                .shot(VAN_LOOK, BOARD, "vanlook", (c, k, time) -> {
                    CaravanEntity v = van(c);
                    Vec3 g = ghostAt(c, 1F);
                    Vec3 target = v == null ? FinaleSet.PARKING : v.getPosition(1F).add(0, 1.0, 0);
                    Vec3 back = g.subtract(target).multiply(1, 0, 1).normalize();
                    return Cam.look(g.add(back.scale(1.6)).add(0, 1.75, 0).add(back.yRot(1.5708F).scale(0.7)), target, 50F);
                })
                // ---- 13. in the van, slumped: "...I should have given them a rental."
                .shot(BOARD, START, "rental", (c, k, time) -> {
                    CaravanEntity v = van(c);
                    if (v == null) return null;
                    return Cam.look(v.local(-0.4, 1.7, 3.4), v.local(0.45, 1.45, 0.2), 46F);
                })
                // ---- 14. the headlights come on and it drives off down the road
                .shot(START, END, "road", (c, k, time) -> {
                    CaravanEntity v = van(c);
                    Vec3 at = v == null ? FinaleSet.PARKING : v.getPosition(1F).add(0, 0.9, 0);
                    Vec3 eye = new Vec3(FinaleSet.ROAD_X - 4.5, FinaleSet.PARKING.y + 1.4, FinaleSet.PARKING.z + 22);
                    return Cam.look(eye, at, 50F);
                })
                // ---- sound
                .at(CRICKETS, (c, t) -> CineSound.ramp("papon:finale.night", null,
                        time -> Cam.ramp(time, CRICKETS, CRICKETS + 60) * 0.6F * (1F - Cam.ramp(time, FADE_OUT, FADE_OUT + FADE_T)), time -> 1F))
                .at(GLOW, (c, t) -> CineSound.at("minecraft:block.amethyst_block.resonate", FinaleSet.PHOTO, 1.2F, 0.6F))
                .at(RISE, (c, t) -> {
                    CineSound.at("minecraft:particle.soul_escape", FinaleSet.PHOTO, 2.0F, 0.8F);
                    CineSound.at("minecraft:block.beacon.activate", FinaleSet.PHOTO, 0.6F, 1.6F);
                    CineFx.flash(0xFFF0C8, 0.35F, 0.04F);
                })
                .at(PICKUP + TAKE, (c, t) -> CineSound.at("minecraft:item.book.page_turn", face(c, 0F), 1.0F, 1.2F))
                .at(CREDITS, (c, t) -> say("finale_credits"))
                .at(WITHOUT, (c, t) -> {
                    say("finale_without");
                    CineFx.shake(face(c, 0F), 16F, 0.5F, 26);
                })
                .at(LATE, (c, t) -> say("finale_late"))
                .at(KEYS, (c, t) -> say("finale_keys"))
                .at(RIGHT, (c, t) -> say("finale_right"))
                .at(RENTAL, (c, t) -> say("finale_rental"))
                // ---- the black, the card, the end
                .hud(OfrendaScript::hud)
                .render(OfrendaScript::render);
    }

    private static void hud(SceneCtx c, net.minecraft.client.gui.GuiGraphics g, int w, int h, float partial) {
        float time = c.time(partial);
        float black = Math.max(1F - Cam.ramp(time, OPEN, OPEN + FADE_UP), Cam.ramp(time, FADE_OUT, FADE_OUT + FADE_T));
        if (black > 0.002F) g.fill(0, 0, w, h, ((int) (black * 255) & 0xFF) << 24);
        float card = Cam.window(time, CARD_IN, CARD_IN + 18, CARD_OUT - 18, CARD_OUT);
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

    // ------------------------------------------------------------------ the altar

    private static int light(Vec3 p) {
        var level = Minecraft.getInstance().level;
        return level == null ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(level, BlockPos.containing(p.add(0, 0.3, 0)));
    }

    private static void prop(PoseStack pose, MultiBufferSource buffers, Vec3 cam, String name, Vec3 at, float yaw, float pitch,
                             float roll, float scale, int light, float alpha) {
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (pitch != 0) pose.mulPose(Axis.XP.rotationDegrees(pitch));
        if (roll != 0) pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(scale, scale, scale);
        FinaleProps.draw(pose, buffers, name, light, alpha);
        pose.popPose();
    }

    private static void render(SceneCtx c, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        float time = c.time(partial);
        int lit = light(FinaleSet.ALTAR.add(0, 0, 1));
        prop(pose, buffers, cam, "altar", FinaleSet.ALTAR, 0, 0, 0, 1F, lit, 1F);
        // the photo glows as he comes through it
        float glow = Cam.window(time, GLOW, RISE, RISE + 30, RISE + 70);
        int photoLight = glow > 0 ? LightTexture.pack(Math.max(LightTexture.block(lit), (int) (15 * glow)), LightTexture.sky(lit)) : lit;
        prop(pose, buffers, cam, "frame", FinaleSet.PHOTO, 0, -6, 0, 1F, photoLight, 1F);
        prop(pose, buffers, cam, "toque", FinaleSet.TOQUE, 18, 0, 0, 0.8F, lit, 1F);
        prop(pose, buffers, cam, "mustache", FinaleSet.MUSTACHE, -14, 0, 0, 1F, lit, 1F);
        if (time >= PLATE_DOWN) prop(pose, buffers, cam, "plate", FinaleSet.PLATE, 8, 0, 0, 0.8F, lit, 1F);
        if (time >= FLOWER_DOWN) prop(pose, buffers, cam, "flower", FinaleSet.FLOWER, 64, 90, 0, 1F, lit, 1F);
        // the ticket: falling like a leaf, then lying at the photo's foot (it stays there: he takes only its ghost)
        if (time >= TICKET_FALL) {
            boolean down = time >= TICKET_LAND;
            float k = Cam.k(time, TICKET_FALL, TICKET_LAND);
            Vec3 at = (down ? FinaleSet.TICKET : ticketAt(time)).add(0, 0.02, 0);
            float roll = down ? 0 : (float) (Math.sin(k * Math.PI * 3.5) * (1 - k) * 38);
            float yaw = down ? -12 : (float) (k * 220 - 12);
            prop(pose, buffers, cam, "ticket", at, yaw, -80F, roll, 0.6F, Math.max(lit, light(at)), 1F);
        }
    }
}
