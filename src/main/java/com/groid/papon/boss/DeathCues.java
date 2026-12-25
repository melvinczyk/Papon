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

    public static final List<Said> LINES = List.of(new Said(BossState.P5_FALL, "notyet", "death_notyet"), new Said(BossState.P5_YOU, "itsyou", "death_itsyou"), new Said(BossState.P5_YOU, "done", "death_over"),
            new Said(BossState.P5_GOODBYE, "scratch", "death_scratch"), new Said(BossState.P5_LOOSE, "go", "death_go"), new Said(BossState.P5_FAREWELL, "fine", "death_fine"), new Said(BossState.P5_FAREWELL, "warm", "death_warm"), new Said(BossState.P5_FAREWELL, "amigo", "death_amigo"));

    /** His singer's, who gets to him (voice/band.json). */
    public static final List<Said> HIS = List.of(new Said(BossState.P5_FALL, "jefe", "p5_jefe"), new Said(BossState.P5_FALL, "no", "p5_no"));

    public record Shake(BossState in, String beat, int after, float much, int ticks) {}

    public static final List<Shake> SHAKES = List.of(new Shake(BossState.P5_FALL, "land", 0, 0.6F, 12), new Shake(BossState.P5_LOOSE, "roar", 0, 0.45F, 26), new Shake(BossState.P5_LOOSE, "steps", 0, 0.3F, 44), new Shake(BossState.P5_THRONE, "stop", 0, 0.4F, 12));

    // ------------------------------------------------------------------ who does what

    private static int at(String beat) { return DeathScene.at(beat); }

    public static BandState singer(BossState s, int t) {
        return switch (s) {
            case P5_FALL -> t < at("slides") ? BandState.SHOCKED : t < at("catch") ? BandState.END_RUN : BandState.END_STOP;
            case P5_THRONE -> t >= at("still") && t < at("rise") ? BandState.END_STILL : BandState.END_HOLD;
            case P5_FAREWELL -> BandState.END_PLAY;
            default -> BandState.END_HOLD;
        };
    }

    public static BandState band(BandRole r, BossState s, int t) {
        return switch (s) {
            case P5_FALL -> BandState.SHOCKED;
            case P5_YOU -> t < at("goes") ? BandState.SHOCKED : BandState.LISTEN;
            // to the edge of it, and down, one after another; and they stay down
            case P5_GOODBYE -> t < at("bow") + r.ordinal() * 5 % 13 * 3 ? BandState.LISTEN : BandState.END_BOW;
            case P5_LOOSE -> t < at("roar") + 8 ? BandState.END_BOW : BandState.DREAD;
            case P5_THRONE -> t < at("sit") ? BandState.DREAD : t < at("dawn") + 60 ? BandState.END_CAUGHT : BandState.LISTEN;
            // the strings go on with him; the horns and the choir have nothing left to play, and take their hats off
            default -> t < at("listen") ? BandState.LISTEN : r.kind.equals("trumpet") || r.kind.equals("coro") ? t < at("bandhats") - 22 + r.ordinal() * 5 % 13 * 2 ? BandState.LISTEN : BandState.END_BARE : BandState.PLAY;
        };
    }

    /** What they look at, in the bowl; nothing: at him. */
    @Nullable
    public static Vec3 eyes(BandRole r, BossState s, int t) {
        if (s == BossState.P5_THRONE || s == BossState.P5_LOOSE && t > at("climb")) return DeathScene.SEAT.add(0, 0, 24);          // (at their feet: it is over them)
        return s == BossState.P5_FAREWELL && t < at("listen") ? DeathScene.singer(s, t) : null;
    }

    /** Whether they are crying (client/Wounds): from who you are on. */
    public static boolean weeping(BandRole r, BossState s, int t) { return s.theEnd() && (s != BossState.P5_FALL || r.singer() && t >= at("catch")); }

    public static CrowdMood mood(BossState s, int t) { return s == BossState.P5_FALL && t < 40 ? CrowdMood.GASP : CrowdMood.HUSH; }

    // ------------------------------------------------------------------ sounds

    public static final Map<BossState, List<Cue>> CUES = cues();

    private static Map<BossState, List<Cue>> cues() {
        Map<BossState, List<Cue>> m = new EnumMap<>(BossState.class);
        Vec3 here = DeathScene.END, seat = DeathScene.SEAT, CAUGHT = new Vec3(-2.6, 0, -22.1);
        // (as GuardianCues: what happens is heard, once, and his voice has the rest. For most of his fall there is nothing to hear but him.)
        List<Cue> l = of(m, BossState.P5_FALL);
        far(l, "", 1, "papon:end.blow", 1.0F, 1.0F);
        far(l, "", 6, "papon:end.ringing", 0.8F, 1.0F);
        him(l, "land", 0, "papon:end.land", new Vec3(-2.4, 0, -11.8), 1.0F, 1.0F);
        add(l, "", DeathScene.HAND_LANDS, "papon:end.wet", new Vec3(-4.4, 0, -14.2), 0.8F, 1.0F);
        // the one sound in the whole house
        add(l, "slip", 12, "papon:end.horn", new Vec3(-3, 1, -37), 1.0F, 1.0F);
        far(l, "face", -8, "papon:end.breath", 0.9F, 1.0F);
        far(l, "knows", -14, "papon:end.breath", 0.9F, 0.86F);
        add(l, "knows", 14, "papon:end.wet", new Vec3(-4.4, 0, -14.2), 0.4F, 1.25F);
        far(l, "above", 0, "papon:tale.heart", 0.8F, 0.8F);
        for (String d : new String[]{"drag1", "drag2", "drag3"}) him(l, d, 1, "papon:end.drag", new Vec3(-2.4, 0, -17.6), 0.9F, d.equals("drag2") ? 0.92F : 1.0F);
        for (String d : new String[]{"wrist1", "slides", "wrist2"}) him(l, d, 0, "papon:end.wet", new Vec3(-1.1, 0, -19.4), 0.8F, d.equals("slides") ? 0.8F : 1.1F);
        // out of his eyes: his own heart, and nothing else gets in
        far(l, "pov", 0, "papon:end.under", 1.0F, 1.0F);
        far(l, "pov", 10, "papon:tale.heart", 1.0F, 0.8F);
        far(l, "tip", -2, "papon:tale.heart", 1.0F, 0.7F);
        far(l, "tip", 30, "papon:tale.heart", 0.9F, 0.6F);
        him(l, "catch", 0, "papon:end.fall", CAUGHT, 0.9F, 1.0F);
        him(l, "hands", 6, "papon:end.sniff", CAUGHT, 1.0F, 1.0F);
        him(l, "sniff", 0, "papon:end.sniff", CAUGHT, 1.0F, 0.93F);
        l = of(m, BossState.P5_YOU);
        // somebody walks up to him
        for (int i = 0; i < 2; i++) add(l, "over", i * 11, "papon:god.step", here.add(0, 0, 4 - i), 0.8F, 0.85F);
        far(l, "see", -6, "papon:end.breath", 0.7F, 0.92F);
        far(l, "flash", 0, "papon:end.drum", 1.0F, 1.0F);
        for (String d : new String[]{"flash2", "flash4"}) far(l, d, 0, "papon:end.drum", 0.75F, d.equals("flash2") ? 1.06F : 1.12F);
        him(l, "itsyou", -6, "papon:end.drag", here, 0.7F, 1.15F);
        him(l, "you_end", -18, "papon:end.sniff", CAUGHT, 0.8F, 1.0F);
        l = of(m, BossState.P5_GOODBYE);
        him(l, "keyout", 8, "papon:end.key", here.add(1, 0, 0.8), 0.9F, 1.0F);
        him(l, "given", 0, "papon:end.give", here.add(1.2, 0, 0.8), 0.9F, 1.0F);
        him(l, "nod", 4, "papon:end.key", here.add(1.2, 0, 1.2), 0.5F, 1.12F);
        far(l, "bow", 0, "papon:end.warm", 0.55F, 1.0F);
        far(l, "weep", -6, "papon:end.weep", 0.9F, 1.0F);
        l = of(m, BossState.P5_LOOSE);
        far(l, "roar", 0, "papon:guardian.roar1", 1.0F, 1.0F);
        far(l, "locked", -10, "papon:end.lurch", 0.9F, 1.0F);
        far(l, "day", 26, "papon:end.storm", 0.9F, 1.0F);
        far(l, "fear", 6, "papon:end.wind", 0.8F, 1.0F);
        far(l, "frost", 0, "papon:end.cold", 0.9F, 1.0F);
        for (int i = 0; i < DeathScene.STEPS; i += 2) add(l, "steps", (int) (i * 1.7F) + 7, "papon:end.step", DeathScene.step(i), 0.9F, 0.8F + 0.02F * i);
        for (int i = 0; i < 9; i++) add(l, "climb", 5 + i * 10, "papon:god.step", DeathScene.step(2 * i), 0.7F, 0.95F + 0.05F * (i % 2));
        far(l, "low", -4, "papon:guardian.roar1", 0.9F, 0.86F);
        l = of(m, BossState.P5_THRONE);
        add(l, "sit", 4, "papon:end.sit", seat, 1.0F, 1.0F);
        far(l, "still", 0, "papon:end.still", 1.0F, 1.0F);
        far(l, "tears", 16, "papon:tale.heart", 0.4F, 0.6F);
        far(l, "his", 0, "papon:tale.heart", 0.55F, 0.6F);
        far(l, "heads", 2, "papon:end.turn", 0.9F, 1.0F);
        far(l, "rise", 0, "papon:end.ring", 1.0F, 0.86F);
        far(l, "stop", 0, "papon:end.eclipse", 0.9F, 1.0F);
        far(l, "dawn", 0, "papon:end.morning", 0.8F, 1.0F);
        add(l, "guard", 6, "papon:end.asleep", seat, 0.7F, 1.0F);
        l = of(m, BossState.P5_FAREWELL);
        // the song has it; these are under it
        add(l, "name", 4, "papon:end.name", new Vec3(-32, 9, -24), 1.0F, 1.0F);
        far(l, "all", 0, "papon:end.names", 1.0F, 1.0F);
        far(l, "shrug", 10, "papon:end.laugh", 0.8F, 1.0F);
        far(l, "hats", 2, "papon:end.hats", 0.8F, 1.0F);
        him(l, "amigo", 16, "papon:finale.ting", here, 0.4F, 1.0F);
        far(l, "word", 6, "papon:end.bloom", 0.8F, 1.0F);
        far(l, "faces", 30, "papon:end.away", 0.7F, 1.0F);
        him(l, "coupon", 4, "papon:end.paper", here, 0.7F, 1.0F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { l.add(new Cue(beat.isEmpty() ? "" : "end." + beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 0.8, 0), volume, pitch); }

    /** The whole bowl of it: from over the middle of it all. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, -22), volume, pitch); }
}
