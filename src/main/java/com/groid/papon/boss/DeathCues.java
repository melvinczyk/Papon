package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What is heard in scene 7 (BossState.P5_*, {@link DeathScene}) but its song: his lines, every sound; and what the band and the stands do through it. For the game
 *  (PaponBossEntity.endScene), the drawn clip and the critic. Made by tools/gen_end_sounds.py unless they were there. */
public final class DeathCues {
    private DeathCues() {}

    /** A line of his on a beat. */
    public record Said(BossState in, String beat, String line) {}

    public static final List<Said> LINES = List.of(new Said(BossState.P5_FALL, "scream", "death_scream"), new Said(BossState.P5_FALL, "notyet", "death_notyet"), new Said(BossState.P5_YOU, "you", "death_you"),
            new Said(BossState.P5_GOODBYE, "afraid", "death_afraid"), new Said(BossState.P5_GOODBYE, "gates", "death_gates"), new Said(BossState.P5_GOODBYE, "band", "death_band"),
            new Said(BossState.P5_GOODBYE, "quiet", "death_quiet"), new Said(BossState.P5_GOODBYE, "keys", "death_keys"), new Said(BossState.P5_GOODBYE, "scratch", "death_scratch"), new Said(BossState.P5_GOODBYE, "true", "p4_death"));

    public record Shake(BossState in, String beat, int after, float much, int ticks) {}

    public static final List<Shake> SHAKES = List.of(new Shake(BossState.P5_FALL, "land", 0, 0.7F, 12), new Shake(BossState.P5_LOOSE, "lurch", 0, 0.4F, 16), new Shake(BossState.P5_LOOSE, "steps", 0, 0.22F, 50),
            new Shake(BossState.P5_THRONE, "split", 0, 0.5F, 14), new Shake(BossState.P5_THRONE, "cross", 0, 0.35F, 12), new Shake(BossState.P5_THRONE, "break", 0, 0.7F, 24));

    // ------------------------------------------------------------------ who does what

    private static int at(String beat) { return DeathScene.at(beat); }

    public static BandState singer(BossState s, int t) {
        return switch (s) {
            case P5_FALL -> t < at("run") ? BandState.SHOCKED : t < at("stop") ? BandState.END_RUN : BandState.END_STOP;
            case P5_YOU, P5_GOODBYE -> BandState.END_STOP;
            case P5_LOOSE -> t < at("take") + 10 ? BandState.END_STOP : BandState.END_HOLD;
            case P5_THRONE -> BandState.END_HOLD;
            default -> BandState.END_PLAY;
        };
    }

    public static BandState band(BandRole r, BossState s, int t) {
        return switch (s) {
            case P5_FALL, P5_YOU -> BandState.SHOCKED;
            case P5_GOODBYE -> BandState.LISTEN;
            case P5_LOOSE -> t < at("lurch") ? BandState.LISTEN : BandState.SHOCKED;
            case P5_THRONE -> t < at("break") ? BandState.SHOCKED : BandState.AWED;
            // the strings go on with him; the horns and the coro have nothing to play, and take their hats off
            default -> t < at("nod") + 8 ? BandState.LISTEN : r.kind.equals("trumpet") || r.kind.equals("coro") ? t < at("hats") + r.ordinal() * 4 ? BandState.LISTEN : BandState.END_BARE : BandState.PLAY;
        };
    }

    /** What they look at, in the bowl; nothing: at him. */
    @Nullable
    public static Vec3 eyes(BandRole r, BossState s, int t) {
        if (s == BossState.P5_THRONE && t < at("faces") - 20 || s == BossState.P5_LOOSE && t > at("climb")) return DeathScene.SEAT;
        return s == BossState.P5_FAREWELL && t < at("nod") ? DeathScene.singer(s, t) : null;
    }

    public static CrowdMood mood(BossState s, int t) {
        return switch (s) {
            case P5_FALL -> t < 44 ? CrowdMood.GASP : CrowdMood.HUSH;
            case P5_LOOSE -> t >= at("lurch") && t < at("lurch") + 60 ? CrowdMood.GASP : CrowdMood.HUSH;
            case P5_THRONE -> t >= at("break") && t < at("faces") ? CrowdMood.GASP : CrowdMood.HUSH;
            case P5_FAREWELL -> t >= at("all") - 26 && t < at("hats") ? CrowdMood.CHANT : CrowdMood.HUSH;
            default -> CrowdMood.HUSH;
        };
    }

    // ------------------------------------------------------------------ sounds

    public static final Map<BossState, List<Cue>> CUES = cues();

    private static Map<BossState, List<Cue>> cues() {
        Map<BossState, List<Cue>> m = new EnumMap<>(BossState.class);
        Vec3 here = DeathScene.END, seat = DeathScene.SEAT, singer = new Vec3(-4.5, 0, -22.5);
        List<Cue> l = of(m, BossState.P5_FALL);
        // the last one; then nothing but a ringing
        far(l, "", 1, "papon:end.blow", 1.0F, 1.0F);
        far(l, "", 6, "papon:end.ringing", 0.9F, 1.0F);
        him(l, "land", 0, "papon:end.land", new Vec3(-2.4, 0, -12.8), 1.0F, 1.0F);
        him(l, "land", 4, "papon:tale.skid", new Vec3(-2.4, 0, -14), 0.7F, 0.7F);
        far(l, "slid", 6, "papon:tale.heart", 0.7F, 0.9F);
        far(l, "look", 2, "papon:tale.heart", 0.9F, 0.8F);
        far(l, "scream", -4, "papon:end.breath", 0.9F, 1.0F);
        far(l, "scream", 34, "papon:god.hush", 0.6F, 0.7F);
        for (String d : new String[]{"drag1", "drag2", "drag3"}) him(l, d, 2, "papon:end.drag", here, 0.9F, d.equals("drag2") ? 0.92F : 1.0F);
        him(l, "gave", 5, "papon:end.fall", here, 0.9F, 1.0F);
        for (int i = 0; i < 9; i++) add(l, "run", i * 5, "papon:god.step", DeathScene.singer(BossState.P5_FALL, at("run") + i * 5), 0.5F, 1.5F + 0.04F * (i % 3));
        add(l, "stop", 0, "papon:tale.skid", singer, 0.4F, 1.5F);
        far(l, "stop", 16, "papon:tale.heart", 0.7F, 0.8F);
        l = of(m, BossState.P5_YOU);
        // somebody walks up to him
        for (int i = 0; i < 2; i++) add(l, "", 1 + i * 11, "papon:god.step", here.add(0, 0, 4 - i), 0.8F, 0.85F);
        him(l, "over", 6, "papon:end.drag", here, 0.5F, 1.2F);
        far(l, "up", 8, "papon:tale.air", 0.4F, 0.8F);
        far(l, "flash", 0, "papon:end.drum", 1.0F, 1.0F);
        far(l, "wide", 10, "papon:tale.heart", 0.9F, 0.75F);
        far(l, "you", 26, "papon:god.hush", 0.5F, 0.9F);
        l = of(m, BossState.P5_GOODBYE);
        far(l, "", 4, "papon:tale.heart", 0.6F, 0.8F);
        far(l, "afraid", 46, "papon:tale.air", 0.4F, 0.7F);
        far(l, "gates", -16, "papon:tale.heart", 0.6F, 0.75F);
        far(l, "gates", 84, "papon:end.warm", 0.6F, 1.0F);
        him(l, "toband", 0, "papon:guardian.nod", here, 0.5F, 0.8F);
        add(l, "band", 46, "papon:guardian.nod", new Vec3(0, 2, -36), 0.6F, 0.9F);
        far(l, "tostands", 0, "papon:tale.air", 0.5F, 0.6F);
        far(l, "nobody", 10, "papon:end.nobody", 0.7F, 1.0F);
        far(l, "nobody", 46, "papon:tale.heart", 0.6F, 0.72F);
        him(l, "keyout", 10, "papon:end.key", here.add(1, 0, 0.8), 0.9F, 1.0F);
        him(l, "given", 0, "papon:end.give", here.add(1.2, 0, 0.8), 0.9F, 1.0F);
        him(l, "scratch", 24, "papon:end.key", here.add(1.2, 0, 0.8), 0.4F, 0.85F);
        him(l, "lift", 0, "papon:end.lift", here, 0.8F, 1.0F);
        far(l, "lift", 38, "papon:end.warm", 0.7F, 0.85F);
        far(l, "true", 66, "papon:tale.heart", 0.6F, 0.7F);
        far(l, "true", 118, "papon:tale.heart", 0.45F, 0.62F);
        far(l, "true", 140, "papon:tale.air", 0.4F, 0.55F);
        l = of(m, BossState.P5_LOOSE);
        // nobody is holding it
        far(l, "", 2, "papon:guardian.over", 0.6F, 0.8F);
        far(l, "lost", 0, "papon:guardian.roar1", 0.8F, 1.1F);
        far(l, "lost", 26, "papon:guardian.roar2", 0.8F, 1.15F);
        far(l, "lurch", 0, "papon:end.lurch", 1.0F, 1.0F);
        for (int i : new int[]{20, 34, 52, 66}) far(l, "lurch", i, "papon:end.flick", 0.7F, 0.9F + 0.004F * i);
        far(l, "snow", 0, "papon:end.wind", 0.9F, 1.0F);
        far(l, "steam", 0, "papon:end.cold", 0.8F, 1.0F);
        add(l, "take", 2, "papon:guardian.nod", singer, 0.6F, 0.8F);
        him(l, "take", 14, "papon:end.lift", here, 0.5F, 1.1F);
        for (int i = 0; i < DeathScene.STEPS; i += 2) add(l, "steps", (int) (i * 2.2F) + 10, "papon:end.step", DeathScene.step(i), 0.8F, 0.8F + 0.02F * i);
        for (int i = 0; i < 10; i++) add(l, "climb", 10 + i * 10, "papon:god.step", DeathScene.step(2 * i), 0.7F, 0.95F + 0.05F * (i % 2));
        for (int i : new int[]{0, 22, 38, 54, 70, 86}) far(l, "climb", i, "papon:end.flick", 0.7F, 1.0F + 0.004F * i);
        l = of(m, BossState.P5_THRONE);
        add(l, "turn", 6, "papon:god.step", seat, 0.6F, 0.9F);
        add(l, "sit", 4, "papon:end.sit", seat, 1.0F, 1.0F);
        far(l, "still", 0, "papon:end.still", 1.0F, 1.0F);
        far(l, "still", 26, "papon:tale.heart", 0.9F, 0.8F);
        far(l, "heads", 2, "papon:end.turn", 0.8F, 1.0F);
        far(l, "dive1", 0, "papon:guardian.roar1", 1.0F, 0.9F);
        far(l, "dive2", 0, "papon:guardian.roar2", 1.0F, 0.9F);
        far(l, "split", 0, "papon:end.split", 1.0F, 1.0F);
        far(l, "split", 28, "papon:end.flick", 0.6F, 0.8F);
        far(l, "both", 0, "papon:guardian.over", 0.8F, 1.2F);
        far(l, "cross", -6, "papon:guardian.over", 0.9F, 1.3F);
        far(l, "cross", 0, "papon:end.cross", 1.0F, 1.0F);
        far(l, "ring", 0, "papon:end.ring", 1.0F, 1.0F);
        for (int i : new int[]{30, 48}) far(l, "ring", i, "papon:end.flick", 0.5F, 1.1F + 0.01F * i);
        far(l, "eclipse", 0, "papon:end.eclipse", 1.0F, 1.0F);
        far(l, "break", 0, "papon:end.year", 1.0F, 1.0F);
        far(l, "break", 26, "papon:end.bloom", 0.8F, 1.0F);
        far(l, "faces", 0, "papon:end.faces", 0.8F, 1.0F);
        far(l, "faces", 22, "papon:god.hush", 0.5F, 1.1F);
        him(l, "his", 10, "papon:end.warm", here, 0.7F, 1.2F);
        far(l, "dawn", -8, "papon:end.morning", 0.8F, 1.0F);
        for (int i = 0; i < 2; i++) add(l, "asleep", 4 + 32 * i, "papon:end.asleep", seat, 0.8F - 0.2F * i, 1.0F - 0.06F * i);
        l = of(m, BossState.P5_FAREWELL);
        // the song has it; these are under it
        far(l, "", 40, "papon:end.morning", 0.35F, 1.0F);
        add(l, "ask", 0, "papon:guardian.nod", singer, 0.5F, 0.9F);
        him(l, "nod", 0, "papon:guardian.nod", here, 0.6F, 0.7F);
        add(l, "nod", 20, "papon:guardian.nod", singer, 0.5F, 1.0F);
        add(l, "name", 0, "papon:end.name", new Vec3(24, 9, -40), 1.0F, 1.0F);
        far(l, "all", -26, "papon:end.names", 1.0F, 1.0F);
        far(l, "hats", 4, "papon:end.hats", 0.8F, 1.0F);
        him(l, "hand", 2, "papon:end.lift", here, 0.35F, 1.3F);
        him(l, "scar", 6, "papon:end.out", here, 0.6F, 1.0F);
        him(l, "word", 26, "papon:end.fall", here, 0.35F, 1.3F);
        far(l, "word", 44, "papon:end.bloom", 0.8F, 1.0F);
        far(l, "gone", -30, "papon:end.away", 0.7F, 1.0F);
        him(l, "gone", 0, "papon:end.paper", here, 0.7F, 1.0F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { l.add(new Cue(beat.isEmpty() ? "" : "end." + beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 0.8, 0), volume, pitch); }

    /** The whole bowl of it: from over the middle of it all. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, -22), volume, pitch); }
}
