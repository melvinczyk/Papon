package com.groid.papon.finale;

import com.groid.papon.boss.VoiceLines;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.finale.OfrendaBlocking.Pose;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Act I's faces (2026-12-17, the user: "you never did anything with his facial expressions or make his lips move", "make the facial
 * expressions for the other papons good too"): his (the Ascended rig's face, gen_vendor.face_rig) and every mourner's
 * (tools/gen_finale_mourner.py: the same rig plus tear streams and fountain tears), worked out from the clock alone, like the blocking.
 * Pure: the client sets the bones from it (client/FinaleFace), the simulator exports it (OfrendaSimTest), the animatic draws it.
 *
 * <p>His lips follow his line's Rhubarb mouth shapes (voice/boss2.json), opened as wide as he is loud, his brows jump on the stressed
 * syllables; between the lines his face keeps acting (a mood per beat: beaming at his "public", a raised brow at the faint, a wink to
 * us, the eyes reading the ticket line by line, outrage...). The mourners' faces come from what they are doing (their clip): weeping
 * with streaming tears, howling eyes shut with fountains, jaws on the floor, chattering with fear, eyes rolled back out cold. Eyes look
 * at something (the camera, the ticket, him, the moon, the van) and blink, each on its own rhythm.
 *
 * <p>Channels are in the animation files' convention (rotation in degrees with X and Y as written there, position in px with X as
 * written there, scale): client/FinaleFace converts them as GeckoLib loads keyframes.
 */
public final class OfrendaFace {
    private OfrendaFace() {}

    /** One bone: rotation (deg), position (px), scale, as an animation keyframe would give them. */
    public record Channel(float rx, float ry, float rz, float px, float py, float pz, float sx, float sy, float sz) {
        static Channel pos(float x, float y, float z) { return new Channel(0, 0, 0, x, y, z, 1, 1, 1); }
        static Channel scale(float x, float y, float z) { return new Channel(0, 0, 0, 0, 0, 0, x, y, z); }
    }

    /** A face: every face bone of the rig, set. */
    public record Face(Map<String, Channel> bones) {}

    /**
     * A look: eyelids (0 open .. 1 shut) right/left; brows lifted (px) right/left and tilted (deg: + a scowl, - worry); the mouth's
     * corners (px, + up) right/left; the mouth at rest (px open) and how wide; the eyes' size (1 as painted, 2 like plates) and where
     * they look up (+) or down (px) besides their target; tears (0 dry .. 1 to the chin); fountains; teeth shown; sweat.
     */
    record Look(float lidR, float lidL, float browR, float browL, float tilt, float cornerR, float cornerL, float rest, float width,
                float eyes, float up, float tears, boolean gush, float teeth, float sweat) {
        static Look of(float lids, float brows, float tilt, float corners, float rest, float width, float eyes, float up) {
            return new Look(lids, lids, brows, brows, tilt, corners, corners, rest, width, eyes, up, 0, false, 0, 0);
        }
        Look tears(float v, boolean gush) { return new Look(lidR, lidL, browR, browL, tilt, cornerR, cornerL, rest, width, eyes, up, v, gush, teeth, sweat); }
        Look teeth(float v) { return new Look(lidR, lidL, browR, browL, tilt, cornerR, cornerL, rest, width, eyes, up, tears, gush, v, sweat); }
        Look sweat(float v) { return new Look(lidR, lidL, browR, browL, tilt, cornerR, cornerL, rest, width, eyes, up, tears, gush, teeth, v); }
        Look sides(float lidR, float lidL, float browR, float browL, float cornerR, float cornerL) {
            return new Look(lidR, lidL, browR, browL, tilt, cornerR, cornerL, rest, width, eyes, up, tears, gush, teeth, sweat);
        }
        /**
         * His, played as large as in the fight (2026-12-25: blue on blue, half of his looks came out as the same half a smile): the corners of his mouth and his brows go further, the
         * small ones most of all, and nothing past where his face still holds together.
         */
        Look played() {
            return new Look(lidR, lidL, brow(browR), brow(browL), Mth.clamp(tilt * 1.45F, -26, 26), far(cornerR), far(cornerL), rest, width, eyes, up, tears, gush, teeth, sweat);
        }
        private static float brow(float v) { return Mth.clamp(v * 1.4F, -0.8F, 2.3F); }
        private static float far(float v) { return Math.signum(v) * Math.min(2.1F, 1.7F * (float) Math.pow(Math.abs(v), 0.8)); }
        Look lerp(Look o, float k) {
            return new Look(Mth.lerp(k, lidR, o.lidR), Mth.lerp(k, lidL, o.lidL), Mth.lerp(k, browR, o.browR), Mth.lerp(k, browL, o.browL),
                    Mth.lerp(k, tilt, o.tilt), Mth.lerp(k, cornerR, o.cornerR), Mth.lerp(k, cornerL, o.cornerL), Mth.lerp(k, rest, o.rest),
                    Mth.lerp(k, width, o.width), Mth.lerp(k, eyes, o.eyes), Mth.lerp(k, up, o.up), Mth.lerp(k, tears, o.tears),
                    k < 0.5F ? gush : o.gush, Mth.lerp(k, teeth, o.teeth), Mth.lerp(k, sweat, o.sweat));
        }
    }

    // ------------------------------------------------------------------ his looks

    private static final Map<String, Look> HIS = new HashMap<>();

    static {
        HIS.put("strain", Look.of(0.85F, -0.3F, 16, -0.4F, 0, 0.8F, 0.7F, 0));                       // squeezing through the frame
        HIS.put("heave", Look.of(0.7F, -0.6F, 20, -0.9F, 0.9F, 1.2F, 0.8F, 0).teeth(1).sweat(1));           // with everything he has
        HIS.put("startled", Look.of(0, 1.5F, -4, -0.3F, 1.8F, 0.9F, 2.0F, 0));                       // POP!
        HIS.put("beaming", Look.of(0.1F, 1.1F, -4, 1.4F, 1.1F, 1.18F, 1.2F, 0).teeth(1));            // ta-da: his public!
        HIS.put("flattered", Look.of(0.38F, 0.9F, -10, 1.1F, 0, 1.06F, 1.0F, 0.1F));                 // oh, stop it
        HIS.put("showman", Look.of(0.22F, 0.7F, -6, 1.2F, 0, 1.08F, 1.05F, 0));
        HIS.put("bliss", Look.of(1.0F, 0.6F, -6, 1.0F, 0, 1.04F, 1.0F, 0));                          // eyes shut, bowing
        HIS.put("puzzled", Look.of(0.2F, 1.4F, 0, 0, 0.3F, 1.0F, 1.15F, -0.3F).sides(0.25F, 0, 1.5F, -0.3F, -0.3F, 0.4F));
        HIS.put("smug", Look.of(0.42F, 0.6F, 0, 0.9F, 0, 1.04F, 0.85F, 0).sides(0.48F, 0.32F, 0.1F, 1.1F, 1.1F, 0.2F));
        HIS.put("curious", Look.of(0, 1.1F, -2, 0.3F, 0.3F, 0.95F, 1.35F, 0));
        HIS.put("delighted", Look.of(0.15F, 1.2F, -8, 1.4F, 0.6F, 1.12F, 1.25F, 0).teeth(1));
        HIS.put("disbelief", Look.of(0, 1.7F, -8, -0.5F, 1.0F, 0.9F, 2.05F, 0));
        HIS.put("outrage", Look.of(0, -0.7F, 18, -1.1F, 0.6F, 1.2F, 1.85F, 0).teeth(1));
        HIS.put("pleading", Look.of(0.08F, 1.35F, -14, 1.1F, 0.4F, 1.15F, 1.35F, 0).teeth(1));    // come back! (still selling it)
        HIS.put("sad", Look.of(0.5F, 0.5F, -16, -0.8F, 0, 0.95F, 0.9F, -0.6F));
        HIS.put("wistful", Look.of(0.3F, 0.65F, -10, -0.2F, 0, 1.0F, 1.0F, 0.6F));
        HIS.put("panic", Look.of(0, 1.45F, -18, -0.6F, 0.4F, 1.05F, 1.7F, 0).sweat(1));
        HIS.put("realize", Look.of(0, 1.6F, -2, 0, 0.5F, 0.85F, 1.4F, 0));
        HIS.put("sheepish", Look.of(0.3F, 0.8F, -10, 0.5F, 0, 1.0F, 1.0F, -0.2F).sides(0.3F, 0.3F, 0.9F, 0.5F, 0.7F, -0.1F));
        HIS.put("deadpan", Look.of(0.55F, 0.0F, 0, -0.15F, 0, 1.0F, 0.9F, 0));
        HIS.put("sulky", Look.of(0.45F, -0.3F, 10, -0.6F, 0, 1.08F, 0.9F, 0.15F));
        HIS.put("disappointed", Look.of(0.5F, 0.3F, -8, -0.75F, 0, 0.96F, 0.9F, -0.3F));
        // (2026-12-17) the redo's beats
        HIS.put("awkward", Look.of(0.05F, 1.2F, -12, 0.9F, 0.4F, 1.1F, 1.2F, 0).teeth(1).sides(0.05F, 0.2F, 1.6F, 0.7F, 1.0F, 0.5F));  // stuck, still selling it
        HIS.put("expectant", Look.of(0, 1.5F, -6, 1.1F, 0.7F, 1.15F, 1.5F, 0).teeth(1));            // ...anyone?
        HIS.put("tender", Look.of(0.25F, 0.9F, -14, 0.7F, 0, 1.0F, 1.1F, -0.3F));                    // there, there
        HIS.put("pondering", Look.of(0.1F, 1.3F, 4, -0.2F, 0.2F, 0.85F, 1.3F, -0.2F).sides(0.35F, 0, 0.1F, 1.7F, -0.4F, 0.1F));
        HIS.put("vain", Look.of(0.5F, 1.0F, -4, 1.3F, 0.2F, 1.12F, 0.95F, 0.15F).teeth(1).sides(0.55F, 0.4F, 0.6F, 1.4F, 1.5F, 1.0F));
        HIS.put("touched", Look.of(0, 1.6F, -18, 0.8F, 0.4F, 1.0F, 1.7F, 0));                         // a candle? for ME?
        HIS.put("wish", Look.of(1.0F, 0.9F, -8, 0.9F, 0, 0.9F, 1.0F, 0));
        HIS.put("blow", Look.of(0.45F, 1.2F, 8, 0, 1.0F, 0.5F, 1.1F, 0));
        HIS.put("proud", Look.of(0.45F, 0.9F, -4, 1.3F, 0, 1.1F, 0.95F, 0));
        HIS.put("reading", Look.of(0.28F, 0.4F, 0, 0.1F, 0, 1.0F, 0.95F, -0.45F));
        HIS.put("adoring", Look.of(0.12F, 1.3F, -14, 1.5F, 0.6F, 1.15F, 1.55F, 0).teeth(1));          // a TRUE fan
        HIS.put("dawning", Look.of(0, 0.9F, -4, -0.2F, 0.4F, 0.9F, 1.2F, 0).sides(0.1F, 0, 0.2F, 1.5F, -0.3F, 0));
        HIS.put("blank", Look.of(0, 0.2F, 0, -0.05F, 0.35F, 0.85F, 1.25F, 0));                        // nobody home
        HIS.put("frantic", Look.of(0, 1.9F, -22, -0.9F, 0.9F, 1.15F, 2.1F, 0).sweat(1).teeth(1));
        HIS.put("grand", Look.of(0.3F, 1.0F, -6, 1.0F, 0, 1.08F, 1.0F, 0.2F));                        // I was too generous
        HIS.put("regret", Look.of(0.45F, 0.7F, -18, -0.7F, 0, 0.95F, 1.0F, -0.35F));
        // (2026-12-22, the user on the card: "his facial expressions when reading it arent good") it reads his way until it does not
        HIS.put("mynight", Look.of(0.34F, 1.0F, -4, 1.5F, 1.35F, 1.2F, 1.0F, 0).teeth(1).sides(0.4F, 0.28F, 0.7F, 1.4F, 1.5F, 1.4F));     // beaming at his own name
        HIS.put("stuck", Look.of(0, 0.7F, 0, 1.45F, 1.3F, 1.2F, 1.15F, 0).teeth(1));                 // the smile still there; nobody behind it
        HIS.put("onebrow", Look.of(0, 0.8F, 0, 0.8F, 0.75F, 1.05F, 1.35F, 0).teeth(0.6F).sides(0.12F, 0, -0.2F, 2.0F, 0.2F, 1.1F));
        HIS.put("widening", Look.of(0, 1.5F, -4, 0, 0.3F, 0.72F, 1.8F, 0));
        HIS.put("tiny", Look.of(0, 1.8F, -8, -0.3F, 0.9F, 0.46F, 2.15F, 0));                         // all eyes, no mouth
        HIS.put("squint", Look.of(0.5F, -0.1F, 8, -0.4F, 0, 0.7F, 1.0F, 0).sides(0.6F, 0.2F, -0.3F, 1.3F, -0.5F, -0.2F));   // the back of it
        HIS.put("lost", Look.of(0, 1.5F, -20, -0.8F, 0.35F, 0.62F, 1.7F, 0));
        HIS.put("shakeout", Look.of(0, -0.2F, 14, -0.7F, 1.3F, 1.15F, 1.6F, 0).teeth(1));
        HIS.put("manic", Look.of(0, 2.0F, -10, 1.7F, 2.5F, 1.26F, 2.2F, 0).teeth(1).sweat(1));        // the laugh is only in the mouth
        HIS.put("cracks", Look.of(0, 1.4F, -20, 0.9F, 1.2F, 1.15F, 1.9F, 0).teeth(1).sweat(1));       // the grin left up after it
        HIS.put("lettinggo", Look.of(0.55F, 0.6F, -16, -0.3F, 0.15F, 0.92F, 0.95F, -0.4F));
        HIS.put("theirs", Look.of(0.2F, 1.0F, -14, 0.85F, 0, 1.02F, 1.12F, 0));                       // soft, and true
        HIS.put("deflated", Look.of(0.62F, 0.2F, -10, -0.6F, 0, 0.95F, 0.85F, -0.4F));
    }

    /** His mood by time: Keys of look names, eased over EASE ticks into each. */
    private static final OfrendaBlocking.Keys<String> MOOD = new OfrendaBlocking.Keys<>();
    private static final float EASE = 5F;

    static {
        MOOD.put(0, "strain").put(Ofrenda.STUCK_LINE - 2, "awkward").put(Ofrenda.HEAVE1, "heave").put(Ofrenda.POP, "startled").put(Ofrenda.POP + 14, "delighted").put(Ofrenda.LAND - 6, "beaming")
                .put(Ofrenda.HUSH + 26, "expectant").put(Ofrenda.TADA2 - 2, "beaming").put(Ofrenda.SHOCK + 2, "startled").put(Ofrenda.SHOCK + 12, "delighted")
                .put(Ofrenda.PREEN, "flattered").put(Ofrenda.APPLAUSE, "showman").put(Ofrenda.BOW + 8, "bliss").put(Ofrenda.FAINT + 10, "puzzled")
                .put(Ofrenda.SWOOP1 + 4, "tender").put(Ofrenda.PAT + 16, "puzzled").put(Ofrenda.PAT + 30, "pondering").put(Ofrenda.FANTASTIC - 4, "vain")
                .put(Ofrenda.SWOOP2 + 6, "curious").put(Ofrenda.CANDLE, "touched").put(Ofrenda.CANDLE + 52, "delighted").put(Ofrenda.WISH, "wish")
                .put(Ofrenda.BLOW - 3, "blow").put(Ofrenda.BLOWN + 6, "proud").put(Ofrenda.CFAINT + 12, "puzzled").put(Ofrenda.EFFECT, "smug")
                .put(Ofrenda.SPOT, "curious").put(Ofrenda.TICKET_LINE + 14, "delighted").put(Ofrenda.READ, "reading").put(Ofrenda.WITHOUT - 10, "disbelief")
                .put(Ofrenda.SCREAM_AT - 4, "outrage").put(Ofrenda.CHASE, "pleading").put(Ofrenda.ALONE + 18, "sad").put(Ofrenda.PERK, "curious")
                .put(Ofrenda.SWOOP3 + 12, "adoring").put(Ofrenda.FFAINT - 6, "expectant").put(Ofrenda.FFAINT_LANDS, "puzzled").put(Ofrenda.TIME - 4, "dawning")
                .put(Ofrenda.LOOKUP, "wistful").put(Ofrenda.BLANK, "blank").put(Ofrenda.LATE - 3, "frantic").put(Ofrenda.KEYS, "panic")
                .put(Ofrenda.REMEMBER, "realize").put(Ofrenda.RIGHT, "sheepish").put(Ofrenda.GENEROUS, "grand").put(Ofrenda.GENEROUS + 32, "regret").put(Ofrenda.CORNER, "deadpan")
                .put(Ofrenda.VAN_LOOK, "disappointed").put(Ofrenda.SUMMON - 10, "showman").put(Ofrenda.SUMMON + Ofrenda.FORM_T, "smug").put(Ofrenda.CLIMB, "blank").put(Ofrenda.BOARD, "regret").put(Ofrenda.START - 6, "deflated");
        // Act II (2026-12-18, the user: "keep him extra and expressive"; his face had sat on "deflated" the whole road)
        MOOD.put(Ofrenda.ROAD + 16, "delighted").put(Ofrenda.SINGALONG - 4, "bliss")
                .put(Ofrenda.PIG_SEEN, "startled").put(Ofrenda.HONK_PIG, "frantic").put(Ofrenda.STOP, "disbelief").put(Ofrenda.SORRY - 4, "sad")
                .put(Ofrenda.YOUNG, "regret").put(Ofrenda.DELICIOUS - 2, "pondering").put(Ofrenda.PIG_RISE + 10, "startled").put(Ofrenda.PIG_SIT, "puzzled")
                .put(Ofrenda.GO, "deadpan").put(Ofrenda.MIRROR, "vain").put(Ofrenda.HONESTLY - 2, "expectant").put(Ofrenda.OINK + 4, "flattered")
                .put(Ofrenda.IKNOW - 2, "smug").put(Ofrenda.IKNOW + 40, "delighted").put(Ofrenda.HILL, "showman").put(Ofrenda.ECTO - 2, "sheepish")
                .put(Ofrenda.STALL, "panic").put(Ofrenda.COMEON - 2, "pleading").put(Ofrenda.RIDE - 4, "deflated").put(Ofrenda.RUMBLE, "puzzled")
                .put(Ofrenda.GIGANTE - 2, "realize").put(Ofrenda.HAND, "startled").put(Ofrenda.JOKE - 2, "frantic").put(Ofrenda.GRAB + 10, "panic")
                .put(Ofrenda.SET - 10, "blank").put(Ofrenda.FLING, "frantic").put(Ofrenda.STOP2, "blank").put(Ofrenda.GRACIAS - 4, "deadpan")
                .put(Ofrenda.REVEAL + 6, "adoring").put(Ofrenda.VENUE - 2, "beaming");
        // Act III, the line (Rope)
        MOOD.put(Ofrenda.OUT, "deadpan").put(Ofrenda.LOOKS, "wistful").put(Ofrenda.PAT_ROOF, "tender").put(Ofrenda.CHEER, "startled").put(Ofrenda.CHEER + 16, "vain")
                .put(Ofrenda.THUMP, "showman").put(Ofrenda.ARRIVE - 10, "expectant").put(Ofrenda.UPROAR + 2, "startled").put(Ofrenda.UPROAR + 30, "adoring").put(Ofrenda.AUTOGRAPH - 2, "beaming")
                .put(Ofrenda.TICKET, "proud").put(Ofrenda.GULL, "startled").put(Ofrenda.NONO - 1, "outrage").put(Ofrenda.WAIL - 3, "disbelief").put(Ofrenda.GENTLEMEN - 24, "deadpan")
                .put(Ofrenda.GENTLEMEN - 2, "grand").put(Ofrenda.LOOKAT + 10, "expectant").put(Ofrenda.NEXT + 2, "touched").put(Ofrenda.PALM - 1, "blank").put(Ofrenda.HOGGO + 9, "startled")
                .put(Ofrenda.JAM - 2, "puzzled").put(Ofrenda.FIT - 3, "outrage").put(Ofrenda.UNJAM, "startled").put(Ofrenda.UNJAM + 14, "deadpan").put(Ofrenda.BACK_LOOK + 8, "disbelief").put(Ofrenda.FINALBOSS - 2, "outrage")
                .put(Ofrenda.SCRUFF + 4, "deflated").put(Ofrenda.DROP + 6, "deadpan").put(Ofrenda.WAIT_LINE - 2, "sulky").put(Ofrenda.SIDLE, "sheepish")
                .put(Ofrenda.SIDLE2 + 14, "deadpan").put(Ofrenda.SPLIT, "startled").put(Ofrenda.PERFECTO - 2, "deadpan").put(Ofrenda.TINY + 18, "puzzled").put(Ofrenda.TINY + 30, "proud").put(Ofrenda.DOUBLE + 12, "curious")
                .put(Ofrenda.JEFE + 10, "delighted").put(Ofrenda.BACKUP + 6, "showman").put(Ofrenda.GULL_LOOK - 6, "deadpan").put(Ofrenda.TOLD - 4, "smug")
                .put(Ofrenda.ENTER, "beaming").put(Ofrenda.CLOSEIT - 4, "disbelief").put(Ofrenda.CLOSEIT + 60, "smug").put(Ofrenda.PREP, "strain").put(Ofrenda.PREP + 26, "wish").put(Ofrenda.PREP + 40, "manic");
        // Act IV, the show (Room)
        MOOD.put(Ofrenda.ROOM - 2, "delighted").put(Ofrenda.MISSME - 4, "adoring").put(Ofrenda.LOVE, "bliss").put(Ofrenda.ROADIE, "puzzled").put(Ofrenda.ROADIE + 26, "deflated")
                .put(Ofrenda.MAESTRO + 32, "curious").put(Ofrenda.MAESTRO + 52, "disbelief").put(Ofrenda.MAESTRO + 74, "touched").put(Ofrenda.MAESTRO + 92, "tender").put(Ofrenda.WISPS, "curious")
                .put(Ofrenda.SUN - 4, "beaming").put(Ofrenda.GREET3 - 6, "showman").put(Ofrenda.GREET3 + 30, "puzzled").put(Ofrenda.GREET3 + 66, "beaming")
                .put(Ofrenda.MICCALL + 6, "startled").put(Ofrenda.MICCALL + 30, "dawning").put(Ofrenda.HAPPY, "bliss").put(Ofrenda.WIDE4, "proud")
                .put(Ofrenda.ANN_ONE - 6, "vain")
                // the card (g_card at +2, _near at +50, _over at +82, _huh at +112): the smile stays a beat too long
                .put(Ofrenda.CARD4 + 2, "mynight").put(Ofrenda.CARD4 + 46, "stuck").put(Ofrenda.CARD4 + 60, "onebrow").put(Ofrenda.CARD4 + 70, "widening").put(Ofrenda.CARD4 + 80, "tiny")
                .put(Ofrenda.CARD4 + 90, "squint").put(Ofrenda.ANN_NOT - 3, "disbelief").put(Ofrenda.ANN_NOT + 26, "lost")
                .put(Ofrenda.CRAZY - 2, "shakeout").put(Ofrenda.CRAZY + 27, "manic").put(Ofrenda.CRAZY + 54, "cracks").put(Ofrenda.SOFT + 2, "lettinggo").put(Ofrenda.SOFT + 18, "theirs")
               .put(Ofrenda.GROIDS - 8, "showman")
                .put(Ofrenda.GROIDS + 40, "grand").put(Ofrenda.NAMED - 2, "bliss").put(Ofrenda.DIM, "grand")
                .put(Ofrenda.ANN_MEX - 4, "showman").put(Ofrenda.ANN_ZERO - 4, "grand").put(Ofrenda.ANN_BLIND - 4, "showman").put(Ofrenda.ANN_MELVIN - 4, "proud").put(Ofrenda.BACK4 + 6, "startled").put(Ofrenda.BACK4 + 30, "touched").put(Ofrenda.GETUP - 6, "showman").put(Ofrenda.UP4, "beaming").put(Ofrenda.ANN_GO - 4, "bliss")
                .put(Ofrenda.HOLA - 22, "vain").put(Ofrenda.HOLA - 4, "showman").put(Ofrenda.HOLA + 30, "vain")
                .put(Ofrenda.PAT_HAND, "puzzled").put(Ofrenda.TAKEN, "disbelief").put(Ofrenda.TAKEN + 20, "sad").put(Ofrenda.SLUMP, "deflated").put(Ofrenda.CLAP, "startled")
                .put(Ofrenda.TWO, "puzzled").put(Ofrenda.DRINKS, "expectant").put(Ofrenda.THROUGH4, "disappointed").put(Ofrenda.SOULFIRE, "dawning").put(Ofrenda.LIFT, "touched")
                .put(Ofrenda.WHYSTART - 2, "smug").put(Ofrenda.NOTABLE - 24, "wistful").put(Ofrenda.NOTABLE, "tender").put(Ofrenda.LAUGH, "delighted").put(Ofrenda.CLINK, "bliss")
                .put(Ofrenda.CLINK + 30, "beaming").put(Ofrenda.HOLDDRINK - 2, "showman").put(Ofrenda.GOES, "proud").put(Ofrenda.AIR4 - 2, "bliss")
                .put(Ofrenda.DARK4 + 4, "startled").put(Ofrenda.LANTERNS + 10, "tender")
                .put(Ofrenda.TAP - 8, "wistful").put(Ofrenda.TAP + 4, "puzzled").put(Ofrenda.TAP + 11, "disbelief").put(Ofrenda.FORME, "touched")
                .put(Ofrenda.FORME + 24, "bliss").put(Ofrenda.LASTHIT, "beaming").put(Ofrenda.LENS - 2, "showman");
    }

    // ------------------------------------------------------------------ theirs

    private static final Map<String, Look> THEIRS = new HashMap<>();

    static {
        Look weep = Look.of(0.45F, 0.75F, -16, -0.8F, 0.3F, 0.95F, 0.9F, -0.45F).tears(0.65F, false);
        THEIRS.put("weep", weep);
        THEIRS.put("vigil", Look.of(0.6F, 0.55F, -12, -0.5F, 0, 0.95F, 0.85F, -0.6F).tears(0.45F, false));
        THEIRS.put("sob", Look.of(0.55F, 0.9F, -18, -0.9F, 0.8F, 0.95F, 0.9F, -0.3F).tears(0.85F, false));
        THEIRS.put("howl", Look.of(1.0F, 1.3F, -20, -1.0F, 2.3F, 1.15F, 1.0F, 0.4F).tears(1.0F, true).teeth(0.6F));
        THEIRS.put("honk", Look.of(1.0F, 0.9F, -10, -0.4F, 0, 0.9F, 1.0F, 0).tears(0.7F, false));
        THEIRS.put("eat", Look.of(0.5F, 0.8F, -16, -0.7F, 0.6F, 1.0F, 0.9F, -0.4F).tears(0.85F, false));
        THEIRS.put("freeze", Look.of(0, 1.0F, -6, -0.4F, 1.6F, 1.0F, 1.25F, 0.6F).tears(1.0F, false));
        THEIRS.put("track", Look.of(0, 0.9F, -4, -0.3F, 1.1F, 0.95F, 1.35F, 0).tears(0.9F, false));
        THEIRS.put("lean", Look.of(0, 1.2F, -4, -0.2F, 0.6F, 0.9F, 1.55F, 0).tears(0.6F, false));
        THEIRS.put("shock", Look.of(0, 1.9F, -2, -0.4F, 2.6F, 0.95F, 2.2F, 0).teeth(1));
        THEIRS.put("quake", Look.of(0, 1.5F, -14, -1.0F, 1.0F, 1.1F, 1.9F, 0).teeth(1));
        THEIRS.put("held", Look.of(0, 1.7F, -8, -0.3F, 1.0F, 0.6F, 2.0F, 0));
        THEIRS.put("faint", Look.of(0.5F, 0.2F, 0, -0.3F, 1.6F, 0.95F, 1.0F, 0.6F));
        THEIRS.put("plop", Look.of(0.2F, 1.2F, -6, -0.6F, 0.8F, 0.8F, 1.5F, 0));
        THEIRS.put("flee", Look.of(0, 1.6F, -16, -0.5F, 2.6F, 1.1F, 2.0F, 0).teeth(1));
        THEIRS.put("cower", Look.of(0.1F, 1.5F, -16, -0.6F, 0.7F, 0.95F, 1.5F, 0.2F).tears(0.5F, false).teeth(0.6F));
        THEIRS.put("blown", Look.of(0.9F, 0.4F, 10, -0.6F, 1.6F, 1.1F, 1.0F, 0).teeth(1));          // eyes screwed shut in the blast
        THEIRS.put("gawk", Look.of(0, 1.3F, -2, -0.2F, 2.0F, 0.85F, 1.7F, 0));                        // jaws hanging
        THEIRS.put("patted", Look.of(0, 1.9F, -14, -0.8F, 0.4F, 0.7F, 2.1F, 0.3F));
        THEIRS.put("peer", Look.of(0, 1.4F, -4, -0.4F, 0.9F, 0.8F, 1.6F, 0));
        THEIRS.put("meet", Look.of(0.1F, 0.8F, -2, -0.1F, 0.5F, 0.9F, 1.3F, 0));
        THEIRS.put("dazed", Look.of(0.7F, 0.2F, -4, -0.2F, 0.5F, 1.0F, 1.0F, 0));
    }

    /** The Papons at the party (Act IV: the roadie, the bartender, the muchachas): glad, dry-eyed. */
    private static final Map<String, Look> GUESTS = Map.of(
            "party", Look.of(0, 0.7F, 2, 1.0F, 0.5F, 1.1F, 1.1F, 0),
            "bow", Look.of(0.3F, 1.0F, -4, 1.0F, 0.9F, 1.1F, 1.0F, 0).teeth(1),
            "tend", Look.of(0.35F, 0.2F, 2, 0.5F, 0, 1.0F, 1.0F, 0),
            "perch", Look.of(0.25F, 0.8F, 0, 1.0F, 0, 1.0F, 1.1F, 0),
            "pity", Look.of(0.2F, 1.2F, -14, 0.5F, 0.3F, 0.9F, 1.15F, 0),
            "conga", Look.of(0.1F, 1.3F, 0, 1.0F, 1.6F, 1.15F, 1.15F, 0).teeth(1));

    private static String guestMood(String clip) {
        return switch (clip) {
            case "m_bow" -> "bow";
            case "m_tend" -> "tend";
            case "m_perch" -> "perch";
            case "m_pity" -> "pity";
            case "m_conga" -> "conga";
            default -> "party";
        };
    }

    /** A party Papon's face, from its clip: eased in from rest, the eyes on him when he is near, no tears. */
    public static Face guest(String name, Rope.Act a, float t) {
        float in = Mth.clamp((t - a.since()) / 5F, 0, 1);
        String mood = guestMood(a.anim());
        Look look = GUESTS.get(name.startsWith("girl") ? "perch" : "party").lerp(GUESTS.get(mood), in);
        int seed = Math.floorMod(name.hashCode(), 97);
        float open = look.rest;
        if (mood.equals("conga")) open += 0.6F * Math.max(0, Mth.sin((t + seed) * 0.63F));      // singing along
        float[] e = {0, 0};
        Vec3 him = OfrendaBlocking.face(t), eye = a.at().add(0, 1.2, 0);
        if (!mood.equals("conga") && him.distanceTo(eye) < 6) e = aim(eye, a.yaw(), him);
        float blink = blink(t, seed);
        Map<String, Channel> b = new LinkedHashMap<>();
        lids(b, Math.max(look.lidR, blink), Math.max(look.lidL, blink));
        eyes(b, e[0], e[1], look.eyes);
        brows(b, look.browR, look.browL, look.tilt);
        mouth(b, Math.min(open, MAX_OPEN), look.width, look.teeth, 0, look.cornerR, look.cornerL);
        for (String side : new String[]{"r", "l"}) {
            b.put("tear_" + side, Channel.scale(0, 0, 0));
            b.put("gush_" + side, Channel.scale(0, 0, 0));
        }
        return new Face(b);
    }

    /** What a mourner's face does, from what it is doing. */
    private static String theirMood(String clip) {
        if (clip.endsWith("_c")) clip = clip.substring(0, clip.length() - 2);
        return switch (clip) {
            case "m_walk", "m_place", "m_weep" -> "weep";
            case "m_procession", "m_vigil" -> "vigil";
            case "m_flagsob", "m_dab", "m_rock" -> "sob";
            case "m_howl", "m_kneelhowl", "m_drape", "m_flail" -> "howl";
            case "m_honk" -> "honk";
            case "m_snack" -> "eat";
            case "m_freeze" -> "freeze";
            case "m_track" -> "track";
            case "m_lean" -> "lean";
            case "m_jump", "m_leap" -> "shock";
            case "m_quake", "m_quake2", "m_quake3", "m_hold" -> "quake";
            case "m_held" -> "held";
            case "m_faint" -> "faint";
            case "m_plop" -> "plop";
            case "m_flee" -> "flee";
            case "m_cower" -> "cower";
            case "m_blown" -> "blown";
            case "m_gawk" -> "gawk";
            case "m_patted" -> "patted";
            case "m_peer" -> "peer";
            case "m_situp" -> "meet";
            case "m_refaint" -> "faint";
            case "m_wake" -> "dazed";
            default -> "weep";
        };
    }

    // ------------------------------------------------------------------ the mouth: Rhubarb's shapes (open px, width, teeth, tongue)

    record Shape(float open, float width, float teeth, float tongue) {}

    private static final Map<Character, Shape> SHAPES = new HashMap<>();

    static {
        SHAPES.put('X', new Shape(0F, 1.0F, 0, 0));
        SHAPES.put('A', new Shape(0F, 0.88F, 0, 0));          // m b p: lips together
        SHAPES.put('B', new Shape(0.9F, 1.08F, 1, 0));        // k s t
        SHAPES.put('C', new Shape(1.6F, 1.05F, 1, 0));        // e
        SHAPES.put('D', new Shape(2.4F, 1.12F, 1, 0.4F));     // a
        SHAPES.put('E', new Shape(1.7F, 0.78F, 0, 0));        // o
        SHAPES.put('F', new Shape(1.1F, 0.6F, 0, 0));         // oo w
        SHAPES.put('G', new Shape(0.8F, 1.0F, 1, 0));         // f v
        SHAPES.put('H', new Shape(1.6F, 0.95F, 1, 1));        // l
    }

    static Shape shape(char c) { return SHAPES.getOrDefault(c, SHAPES.get('X')); }

    /** The rig never opens wider than this (past it the lower lip sinks behind the body). */
    private static final float MAX_OPEN = 2.6F;

    // ------------------------------------------------------------------ his face

    /** His face at {@code t}, his eyes on {@code camera} when he plays to us. */
    public static Face ghost(float t, Vec3 camera) {
        Look look = eased(MOOD, HIS, t).played();
        Pose g = OfrendaBlocking.ghost(t);
        Vec3 eye = OfrendaBlocking.face(t);
        // the mouth: his line's shapes, as loud as he is; between lines the look's rest
        float open = look.rest, width = look.width, teeth = look.teeth, tongue = 0, accent = 0;
        Ofrenda.Line line = Ofrenda.saying(t);
        VoiceLines.Line v = line == null ? null : VoiceLines.line(line.id());
        if (v != null) {
            double lt = (t - line.at()) / 20.0;
            Shape sh = SHAPES.getOrDefault(v.mouthAt(lt), SHAPES.get('X'));
            Shape was = SHAPES.getOrDefault(v.mouthBefore(lt), SHAPES.get('X'));
            float e = (float) Mth.clamp(v.mouthSince(lt) / 0.06, 0, 1);
            e = e * e * (3 - 2 * e);
            float loud = v.envAt(lt);
            float o = Mth.lerp(e, was.open, sh.open) * (0.55F + 0.75F * loud);
            if (loud < 0.04F) o *= loud / 0.04F;
            // a grin talks with its corners up and the mouth a little wider; outrage opens wider still
            open = Math.max(o, look.rest * 0.35F);
            width = Mth.lerp(e, was.width, sh.width) * (0.85F + 0.15F * look.width / 1.0F) + (look.cornerR + look.cornerL) * 0.03F;
            teeth = Math.max(look.teeth * 0.5F, Mth.lerp(e, was.teeth, sh.teeth));
            tongue = Mth.lerp(e, was.tongue, sh.tongue);
            accent = v.accentAt(lt);
        } else if (t >= Ofrenda.SINGALONG && t < Ofrenda.PIG_SEEN + 6) {
            // singing along with the radio: the singer's own mouth shapes, from the song's lip sync (Song: Rhubarb on its vocal stem)
            com.groid.papon.boss.Song song = com.groid.papon.boss.Song.get();
            com.groid.papon.boss.Song.Segment seg = song == null ? null : song.byId("verse1");
            if (seg != null) {
                double st = seg.start() - seg.pre() + (t - Ofrenda.SINGALONG) / 20.0;
                Shape sh = SHAPES.getOrDefault(song.mouthAt(st), SHAPES.get('X'));
                Shape was = SHAPES.getOrDefault(song.mouthBefore(st), SHAPES.get('X'));
                float e = (float) Mth.clamp(song.mouthSince(st) / 0.06, 0, 1);
                e = e * e * (3 - 2 * e);
                open = Mth.lerp(e, was.open, sh.open) * 1.15F;
                width = Mth.lerp(e, was.width, sh.width);
                teeth = Mth.lerp(e, was.teeth, sh.teeth);
                tongue = Mth.lerp(e, was.tongue, sh.tongue);
                accent = 0.6F * song.voiceAt(st);
            }
        } else if (t >= Ofrenda.RISE && t < Ofrenda.POP) {
            // stuck: the cheeks puffed, lips pressed, a strained grunt-shape on each heave
            open = 0.3F * Math.max(0, Mth.sin((t - Ofrenda.RISE) * 0.55F));
        }
        // the eyes: on what he looks at
        Vec3 target = hisTarget(t, camera);
        float[] e = aim(eye, g.yaw(), target);
        if (OfrendaBlocking.flip(t) > 0.5) e = new float[]{-e[0], -e[1]};      // hanging upside down
        float ex = e[0], ey = e[1] + look.up * 0.6F;
        if (t >= Ofrenda.FLICK + 8 && t < Ofrenda.WITHOUT - 12) {
            // reading: left to right along a line, snap back, the next line down
            float r = (t - Ofrenda.FLICK - 8) / 11F;
            float u = r - (float) Math.floor(r);
            ex = Mth.lerp(u < 0.8F ? u / 0.8F : 1 - (u - 0.8F) / 0.2F, -0.9F, 0.9F);
            ey = -0.25F - 0.15F * ((int) r % 3);
        }
        if (t >= Ofrenda.HUSH + 8 && t < Ofrenda.TADA2 - 2) {
            // the silence: only his eyes move, one way along them, then the other
            float u = t - Ofrenda.HUSH;
            ex = u < 16 ? 0 : u < 34 ? -0.95F : 0.95F;
            ey = 0;
        }
        if (t >= Ofrenda.CARD4 + 20 && t < Ofrenda.CARD4 + 82) {
            // the card, on his right: along a line, back, along the next... and at +44 they stop where they are; then once more along it, slowly
            float u = t < Ofrenda.CARD4 + 44 ? (t - Ofrenda.CARD4 - 20) / 11F : 1.8F;
            u -= (float) Math.floor(u);
            float along = u < 0.8F ? u / 0.8F : 1 - (u - 0.8F) / 0.2F;
            if (t >= Ofrenda.CARD4 + 64) along = Math.abs(1 - (t - Ofrenda.CARD4 - 64) / 9F);
            ex = Mth.lerp(Math.min(1, along), 1, 0.1F) * Math.signum(ex);
        }
        if (t >= Ofrenda.KEYS && t < Ofrenda.REMEMBER) {
            // the keys: the eyes darting about
            int k = (int) ((t - Ofrenda.KEYS) / 5);
            ex = ((k * 7) % 3 - 1) * 0.9F;
            ey = ((k * 5) % 3 - 1) * 0.35F;
        }
        // brows: the look's, up on the stressed syllables; a waggle on the ta-da
        float lift = accent * 0.7F;
        if (t >= Ofrenda.HUSH + 44 && t < Ofrenda.TADA2 - 2) lift += 0.9F * Math.abs(Mth.sin((t - Ofrenda.HUSH - 44) * 0.6F));
        // never a blink in the blank stare but the one slow one, or while the camera crashes in
        boolean stare = t >= Ofrenda.BLANK && t < Ofrenda.LATE, card = t >= Ofrenda.CARD4 + 40 && t < Ofrenda.CARD4 + 92 || t >= Ofrenda.CRAZY + 24 && t < Ofrenda.SOFT;
        float blink = stare ? window(t, Ofrenda.BLANK + 5, Ofrenda.BLANK + 7, Ofrenda.BLANK + 8, Ofrenda.BLANK + 11)
                : card ? window(t, Ofrenda.CARD4 + 55, Ofrenda.CARD4 + 57, Ofrenda.CARD4 + 58, Ofrenda.CARD4 + 60) : blink(t, 3);
        // the wink: to us, at the end of "I have that effect on people"
        int winkAt = Ofrenda.WINK_AT;
        float wink = window(t, winkAt, winkAt + 3, winkAt + 10, winkAt + 14);
        Map<String, Channel> b = new LinkedHashMap<>();
        lids(b, Math.max(look.lidR, blink), Math.max(look.lidL, Math.max(blink, wink)));
        eyes(b, ex, ey, look.eyes * (1 + 0.2F * accent));
        brows(b, look.browR + lift, look.browL + lift, look.tilt);
        mouth(b, Math.min(open, MAX_OPEN), width, teeth, tongue, look.cornerR, look.cornerL);
        b.put("tears", Channel.scale(0, 0, 0));
        b.put("sweat", Channel.scale(look.sweat > 0.5F ? 1 : 0, look.sweat > 0.5F ? 1 : 0, look.sweat > 0.5F ? 1 : 0));
        b.put("blush", Channel.scale(0, 0, 0));
        return new Face(b);
    }

    /** What he looks at. */
    private static Vec3 hisTarget(float t, Vec3 camera) {
        if (t < Ofrenda.POP) return camera;
        if (t < Ofrenda.PREEN && t >= Ofrenda.SHOCK) return OfrendaBlocking.chest(Mourner.CANDLE1, t);
        if (t >= Ofrenda.FAINT + 10 && t < Ofrenda.SWOOP1) return OfrendaBlocking.chest(Mourner.BIG, t);
        if (t >= Ofrenda.SWOOP1 && t < Ofrenda.PAT + 32) return OfrendaBlocking.eyes(Mourner.SMALL, t);
        if (t >= Ofrenda.PAT + 32 && t < Ofrenda.DEAD + 26) return OfrendaBlocking.ghost(t).local(1.0, 0.35, 0.95);      // his hand
        if (t >= Ofrenda.SWOOP2 && t < Ofrenda.CFAINT_LANDS) return OfrendaBlocking.eyes(OfrendaBlocking.CANDLE_FAN, t);
        if (t >= Ofrenda.CFAINT_LANDS && t < Ofrenda.EFFECT + 6) return OfrendaBlocking.chest(OfrendaBlocking.CANDLE_FAN, t);
        if (t >= Ofrenda.SPOT && t < Ofrenda.TAKE) return FinaleSet.TICKET;
        if (t >= Ofrenda.TAKE && t < Ofrenda.SCREAM_AT) return OfrendaBlocking.ghostTicket(t).at();
        if (t >= Ofrenda.CHASE && t < Ofrenda.PERK) return new Vec3(4.6, 64.6, 30);
        if (t >= Ofrenda.PERK && t < Ofrenda.UPRIGHT) return OfrendaBlocking.eyes(Mourner.BIG, t);
        if (t >= Ofrenda.TIME && t < Ofrenda.LOOKUP) return OfrendaBlocking.ghost(t).local(0.9, -0.5, 0.8);             // his bare wrist
        if (t >= Ofrenda.LOOKUP && t < Ofrenda.BLANK) return OfrendaBlocking.face(t).add(0, 40, 6);
        if (t >= Ofrenda.VAN_LOOK && t < Ofrenda.BOARD) return OfrendaBlocking.van(t).local(0, 1.2, 0);
        if (t >= Ofrenda.CARD4 && t < Ofrenda.SOFT - 6) {
            // whipped out at the room; read; "...It's not ME?" out at the room, and back; the laugh at all of them
            Rope.Prop card = Card.at(t);
            boolean room = t < Ofrenda.CARD4 + 18 || t >= Ofrenda.CARD4 + 116 && t < Ofrenda.CARD4 + 134 || t >= Ofrenda.CRAZY + 27;
            return room || card == null ? new Vec3(13.2, FinaleSet.TOP + 3.6, 592) : card.at();
        }
        if (t >= Ofrenda.ROOM) return Room.eyes(t, camera);
        if (t >= Ofrenda.ROAD) {
            // on the road: his eyes on the road, but where the story is: the pig behind, the mirror, the pig's ghost, the hand, the venue
            OfrendaBlocking.Van v = Road.van(t);
            if (t >= Ofrenda.SORRY - 4 && t < Ofrenda.DELICIOUS) return v.local(0.6, 1.4, -8);
            if (t >= Ofrenda.PIG_RISE + 10 && t < Ofrenda.GO) return Road.pigGhost(t).at().add(0, 0.7, 0);
            if (t >= Ofrenda.MIRROR && t < Ofrenda.HONESTLY - 4) return v.local(0, 1.72, 1.55);
            if (t >= Ofrenda.HONESTLY - 4 && t < Ofrenda.IKNOW + 36) return Road.pigGhost(t).at().add(0, 0.7, 0);
            if (t >= Ofrenda.HAND && t < Ofrenda.STOP2) return Road.hand(t).wrist();
            if (t >= Ofrenda.REVEAL) return FinaleSet.VENUE_DOORS.add(0, 6, 0);
            if (t >= Ofrenda.SINGALONG && t < Ofrenda.PIG_SEEN) return v.local(0, 8, 10);
            return v.local(0, 1.3, 14);
        }
        return camera;
    }

    // ------------------------------------------------------------------ theirs

    /** A mourner's face at {@code t}. */
    public static Face mourner(Mourner m, float t, Vec3 camera) {
        Pose p = OfrendaBlocking.mourner(m, t);
        String clip = p.clip().endsWith("_c") ? p.clip().substring(0, p.clip().length() - 2) : p.clip();
        Look look = THEIRS.get(theirMood(clip)).played();
        // eased in from the last clip's look over a few ticks
        float since = t - p.clipFrom();
        if (since < 4) {
            Pose before = OfrendaBlocking.mourner(m, p.clipFrom() - 0.5F);
            look = THEIRS.get(theirMood(before.clip())).played().lerp(look, since / 4F);
        }
        int seed = m.ordinal() * 37 + 11;
        float open = look.rest, width = look.width, teeth = look.teeth, tongue = 0;
        float ph = t + seed;
        switch (theirMood(clip)) {
            case "sob" -> open = 0.4F + 0.9F * Math.max(0, Mth.sin(ph * 0.9F)) * (Mth.sin(ph * 0.23F) > -0.2F ? 1 : 0.2F);
            case "howl" -> open = 2.0F + 0.45F * Mth.sin(ph * 0.31F) + 0.15F * Mth.sin(ph * 1.7F);
            case "eat" -> open = 0.25F + 0.95F * Math.max(0, Mth.sin(ph * 1.25F));
            case "quake" -> {
                open = 1.0F + 0.35F * Mth.sin(ph * 2.9F);
                teeth = 1;
            }
            case "freeze" -> open = Mth.lerp(Mth.clamp(since / 40F, 0, 1), 2.2F, 1.2F);       // stopped mid-wail, mouth still open
            case "cower" -> open = 0.7F + 0.25F * Mth.sin(ph * 2.3F);
            case "gawk" -> open = Mth.lerp(Mth.clamp(since / 8F, 0, 1), 1.2F, 2.2F);
            case "peer" -> open = Mth.lerp(Mth.clamp((since - 12) / 10F, 0, 1), 0.3F, 1.3F);
            case "meet" -> {
                // it comes round... and finds him hanging in front of its nose
                float met = Ofrenda.SWOOP3 + 20;
                if (t >= met) {
                    look = THEIRS.get("meet").lerp(THEIRS.get("shock"), Mth.clamp((t - met) / 4F, 0, 1));
                    open = 1.4F + 0.2F * Mth.sin(ph * 2.2F);
                }
            }
            case "faint" -> {
                open = Mth.lerp(Mth.clamp(since / 12F, 0, 1), 1.0F, 1.7F);
                tongue = Mth.clamp((since - 10) / 6F, 0, 1);
            }
            case "flee" -> open = 2.3F + 0.3F * Mth.sin(ph * 0.8F);
            case "dazed" -> {
                // dazed... sees the van... jaw drops... out again
                float seen = Ofrenda.FAINT_AGAIN - 24;
                if (t >= seen) {
                    look = THEIRS.get("dazed").lerp(THEIRS.get("shock"), Mth.clamp((t - seen) / 4F, 0, 1));
                    open = 2.6F;
                }
                if (t >= Ofrenda.FAINT_AGAIN - 4) {
                    look = THEIRS.get("faint");
                    open = 1.7F;
                    tongue = 1;
                }
            }
            case "vigil" -> open = 0.15F + 0.15F * Math.max(0, Mth.sin(ph * 0.4F));
            default -> { }
        }
        // the eyes
        Vec3 eye = OfrendaBlocking.eyes(m, t);
        Vec3 target = theirTarget(m, clip, t, camera);
        float[] e = target == null ? new float[]{0, 0} : aim(eye, p.yaw(), target);
        float ex = e[0], ey = e[1] + look.up * 0.6F;
        if (clip.equals("m_faint") || clip.equals("m_refaint") || (clip.equals("m_wake") && t >= Ofrenda.FAINT_AGAIN - 4)) {
            ex = 0;
            ey = 0.6F;                                       // rolled back
        } else if (clip.equals("m_wake") && t < Ofrenda.FAINT_AGAIN - 24) {
            ex = 0.6F * Mth.sin(t * 0.3F);                   // seeing stars
        }
        float blink = look.lidR > 0.9F ? 0 : blink(t, seed);
        // a shiver in the brows when they quake; the howl's brows strain up and down
        float shiver = clip.startsWith("m_quake") || clip.equals("m_hold") ? 0.25F * Mth.sin(ph * 3.1F) : 0;
        if (theirMood(clip).equals("howl")) shiver = 0.2F * Mth.sin(ph * 0.31F);
        Map<String, Channel> b = new LinkedHashMap<>();
        lids(b, Math.max(look.lidR, blink), Math.max(look.lidL, blink));
        eyes(b, ex, ey, look.eyes);
        brows(b, look.browR + shiver, look.browL + shiver, look.tilt);
        mouth(b, Math.min(open, MAX_OPEN), width, teeth, tongue, look.cornerR, look.cornerL);
        // tears: down the cheeks as far as the look says, never gone at once (they dry, slowly)
        float tears = look.tears;
        if (tears < 0.5F && t > Ofrenda.SHOCK && t < Ofrenda.SHOCK + 60) tears = Mth.lerp((t - Ofrenda.SHOCK) / 60F, 0.9F, tears);
        for (String side : new String[]{"r", "l"}) {
            float drip = tears <= 0.02F ? 0 : tears * (0.92F + 0.08F * Mth.sin(ph * 0.7F + (side.equals("r") ? 0 : 2)));
            b.put("tear_" + side, Channel.scale(drip > 0 ? 1 : 0, Math.max(0.001F, drip), drip > 0 ? 1 : 0));
            float g = look.gush ? 1 : 0;
            float wob = 6 * Mth.sin(ph * 0.9F + (side.equals("r") ? 0 : 1.7F));
            b.put("gush_" + side, new Channel(0, 0, side.equals("r") ? -wob : wob, 0, 0, 0, g, g * (0.9F + 0.1F * Mth.sin(ph * 1.3F)), g));
        }
        return new Face(b);
    }

    private static Vec3 theirTarget(Mourner m, String clip, float t, Vec3 camera) {
        if (clip.endsWith("_c")) clip = clip.substring(0, clip.length() - 2);
        return switch (clip) {
            case "m_freeze", "m_track" -> OfrendaBlocking.ticket(t).at();
            case "m_lean", "m_cower" -> FinaleSet.PHOTO.add(0, 0.5, 0);
            case "m_peer" -> t < Ofrenda.BLOWN + 18 ? OfrendaBlocking.mourner(m, t).local(0.5, 0, 1.3) : OfrendaBlocking.face(t);
            case "m_situp" -> t < Ofrenda.SWOOP3 + 14 ? null : OfrendaBlocking.face(t);
            case "m_gawk", "m_patted", "m_jump", "m_leap", "m_quake", "m_quake2", "m_quake3", "m_hold", "m_held", "m_plop" -> OfrendaBlocking.face(t);
            case "m_wake" -> OfrendaBlocking.van(t).local(0, 1.2, 0);
            case "m_place", "m_drape" -> FinaleSet.PHOTO;
            default -> null;      // the look's own way: down in grief, shut in a howl, ahead running
        };
    }

    // ------------------------------------------------------------------ the bones

    private static void lids(Map<String, Channel> b, float r, float l) {
        b.put("lid_r", lid(r));
        b.put("lid_l", lid(l));
    }

    private static Channel lid(float amount) {
        // the lid hinges 1 px over the eye: 1/3 of its height reaches the top of the eye, 2/3 covers it
        float s = amount <= 0.001F ? 0 : 0.2F + 0.47F * Mth.clamp(amount, 0, 1);
        return Channel.scale(s > 0 ? 1 : 0, s, s > 0 ? 1 : 0);
    }

    /** Eyes moved {@code x} px toward the face's left (+, the rig's +x), {@code y} up, sized {@code size}. */
    private static void eyes(Map<String, Channel> b, float x, float y, float size) {
        x = Mth.clamp(x, -1, 1);
        y = Mth.clamp(y, -0.6F, 0.6F);
        float sy = Mth.clamp(size, 0.4F, 2.3F), sx = size > 1.4F ? 1.12F : 1F;
        // the files' position X is GeckoLib's mirrored: the rig's +x is -x in a keyframe
        b.put("eye_r", new Channel(0, 0, 0, -x, y, 0, sx, sy, 1));
        b.put("eye_l", new Channel(0, 0, 0, -x, y, 0, sx, sy, 1));
    }

    private static void brows(Map<String, Channel> b, float liftR, float liftL, float tilt) {
        // a scowl brings the inner end down onto the eye: lifted as much (BossFace's rule)
        float guard = 3F * (float) Math.sin(Math.abs(tilt) * Mth.DEG_TO_RAD);
        b.put("brow_r", new Channel(0, 0, tilt, 0, Math.max(-0.3F, liftR) + guard, 0, 1, 1, 1));
        b.put("brow_l", new Channel(0, 0, -tilt, 0, Math.max(-0.3F, liftL) + guard, 0, 1, 1, 1));
    }

    private static void mouth(Map<String, Channel> b, float open, float width, float teeth, float tongue, float cornerR, float cornerL) {
        open = Math.max(0, open);
        b.put("lip_low", Channel.pos(0, -open, 0));
        b.put("mouth_in", Channel.scale(1, Math.max(0.001F, open - 0.2F), 1));
        float tt = teeth * Mth.clamp(open, 0, 1), tg = tongue * Mth.clamp(open - 0.5F, 0, 1);
        b.put("teeth", Channel.scale(tt, tt, tt));
        b.put("tongue", Channel.scale(tg, tg, tg));
        b.put("mouth", Channel.scale(width, 1, 1));
        b.put("mouth_corner_r", corner(cornerR, open, -1));
        b.put("mouth_corner_l", corner(cornerL, open, 1));
    }

    private static Channel corner(float up, float open, float side) {
        float y = up > 0 ? up * (1 - 0.25F * Math.min(open, 2F)) : up * (1 + 0.3F * Math.min(open, 2F));
        float x = side * Math.max(0, up) * 0.4F;
        return new Channel(0, 0, -side * up * 22F, -x, y, 0, 1, 1, 1);
    }

    // ------------------------------------------------------------------ helpers

    /** Where on its face an eye looks at {@code target} from {@code eye} on a body facing {@code yaw}: px left (+) and up (+). */
    private static float[] aim(Vec3 eye, float yaw, Vec3 target) {
        Vec3 fw = Vec3.directionFromRotation(0, yaw);
        Vec3 d = target.subtract(eye);
        double fwd = d.x * fw.x + d.z * fw.z;
        double right = -d.x * fw.z + d.z * fw.x;
        float tx = (float) Mth.clamp(Math.atan2(-right, Math.max(0.3, fwd)) / 0.9, -1, 1);
        float ty = (float) Mth.clamp(Math.atan2(d.y, Math.max(0.5, Math.hypot(fwd, right))) / 0.8, -0.6, 0.6);
        if (fwd < 0) tx *= 0.3F;
        return new float[]{tx, ty};
    }

    /** 0..1: a blink every few seconds, each actor on its own rhythm (a quick close, a slower open). */
    private static float blink(float t, int seed) {
        int period = 62 + Math.floorMod(seed * 37, 44);
        float ph = (t + Math.floorMod(seed * 13, period)) % period;
        if (ph < 1.5F) return ph / 1.5F;
        if (ph < 4.5F) return 1 - (ph - 1.5F) / 3F;
        return 0;
    }

    private static float window(float t, float a, float b, float c, float d) {
        if (t <= a || t >= d) return 0;
        if (t < b) return (t - a) / (b - a);
        if (t <= c) return 1;
        return (d - t) / (d - c);
    }

    /** The look at {@code t} from a mood timeline, eased in from the last. */
    private static Look eased(OfrendaBlocking.Keys<String> keys, Map<String, Look> looks, float t) {
        String now = keys.at(t);
        float since = t - keys.since(t);
        Look look = looks.get(now);
        if (since < EASE && keys.since(t) > 0) {
            Look was = looks.get(keys.at(keys.since(t) - 0.01F));
            if (was != null) look = was.lerp(look, since / EASE);
        }
        return look;
    }
}
