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

    public static final List<Said> LINES = List.of(new Said(BossState.P5_FALL, "notyet", "death_notyet"), new Said(BossState.P5_YOU, "itsyou", "death_itsyou"), new Said(BossState.P5_YOU, "warrior", "death_warrior"),
            new Said(BossState.P5_GOODBYE, "waited", "death_waited"), new Said(BossState.P5_GOODBYE, "time", "death_time"), new Said(BossState.P5_GOODBYE, "guardian", "death_guardian"),
            new Said(BossState.P5_LOOSE, "begun", "death_begun"), new Said(BossState.P5_LOOSE, "hurry", "death_hurry"), new Said(BossState.P5_LOOSE, "take", "death_take"), new Said(BossState.P5_LOOSE, "go", "death_go"),
            new Said(BossState.P5_FAREWELL, "suits", "death_suits"), new Said(BossState.P5_FAREWELL, "play", "death_play"), new Said(BossState.P5_FAREWELL, "one", "death_one"), new Said(BossState.P5_FAREWELL, "fine", "death_fine"),
            new Said(BossState.P5_FAREWELL, "warm", "death_warm"), new Said(BossState.P5_FAREWELL, "amigo", "death_amigo"));

    /** His singer's (voice/band.json): from the far end of it as he runs, and then in his ear. */
    public static final List<Said> HIS = List.of(new Said(BossState.P5_FALL, "run1", "p5_jefe_a"), new Said(BossState.P5_FALL, "tip", "p5_jefe_b"), new Said(BossState.P5_FALL, "no", "p5_no"),
            new Said(BossState.P5_YOU, "what", "p5_what"), new Said(BossState.P5_LOOSE, "happening", "p5_happening"), new Said(BossState.P5_LOOSE, "beside", "p5_look"),
            new Said(BossState.P5_FAREWELL, "which", "p5_song"), new Said(BossState.P5_FAREWELL, "cant", "p5_cant"), new Said(BossState.P5_FAREWELL, "men", "p5_men"), new Said(BossState.P5_FAREWELL, "count", "p5_count"));

    public record Shake(BossState in, String beat, int after, float much, int ticks) {}

    public static final List<Shake> SHAKES = List.of(new Shake(BossState.P5_FALL, "land", 0, 0.6F, 12), new Shake(BossState.P5_LOOSE, "day", 0, 1.0F, 22), new Shake(BossState.P5_LOOSE, "dark", 0, 0.8F, 18), new Shake(BossState.P5_LOOSE, "quake", 0, 1.2F, 26), new Shake(BossState.P5_THRONE, "pulse", 0, 1.1F, 22), new Shake(BossState.P5_THRONE, "dawn", 0, 0.9F, 20));

    // ------------------------------------------------------------------ who does what

    private static int at(String beat) { return DeathScene.at(beat); }

    public static BandState singer(BossState s, int t) {
        return switch (s) {
            case P5_FALL -> t < at("pov") + 12 ? BandState.SHOCKED : t < at("catch") ? BandState.END_RUN : BandState.END_STOP;
            case P5_FAREWELL -> t < at("round_") ? BandState.END_HOLD : t < at("stands_up") ? BandState.END_FRONT : t < at("leaves") ? BandState.END_TELLS : BandState.END_PLAY;
            default -> BandState.END_HOLD;
        };
    }

    public static BandState band(BandRole r, BossState s, int t) {
        int n = r.ordinal() * 5 % 13;
        return switch (s) {
            case P5_FALL -> BandState.SHOCKED;
            case P5_YOU -> t < at("goes") + n ? BandState.SHOCKED : BandState.LISTEN;
            case P5_GOODBYE -> BandState.LISTEN;
            // out of their minds, each his own way; then somebody goes up those steps, and one after another they go down, and stay down
            case P5_LOOSE -> t < at("day") + 5 + n / 2 ? BandState.LISTEN : t < at("quake") + 8 + n ? BandState.SHOCKED : t < at("climb2") + 5 * n ? n % 3 == 1 ? BandState.SCARED : BandState.DREAD : BandState.END_BOW;
            case P5_THRONE -> t < at("dawn") + 44 + 4 * n ? BandState.END_BOW : BandState.LISTEN;
            // he says he cannot, and none of them can; till he tells them who they are: their hats off, all of them, and they play for him with their heads bare
            default -> t < at("breaks") + 8 + 2 * n ? BandState.LISTEN : t < at("bandhats") + 6 + 2 * n ? BandState.END_CRY : t < at("song") - 14 || r.coro() ? BandState.END_BARE : BandState.PLAY;
        };
    }

    /** The singer has gone from his microphone, and it does not come with him. */
    public static boolean leftIt(BossState s, int t) { return s.theEnd() && (s != BossState.P5_FALL || t >= at("pov")); }

    /** Whether his hat lies on the stage beside him (client/MariachiModel): from when he plays again. */
    public static boolean bareheaded(BandRole r, BossState s, int t) { return s == BossState.P5_FAREWELL && !r.singer() && band(r, s, t) == BandState.PLAY; }

    /** What they look at, in the bowl; nothing: at him. */
    @Nullable
    public static Vec3 eyes(BandRole r, BossState s, int t) {
        if (s == BossState.P5_LOOSE && t < at("climb")) return t < at("quake") ? null : new Vec3(r.ordinal() % 2 == 0 ? -24 : 24, 20, -10);
        if (s == BossState.P5_THRONE && t < at("back") || s == BossState.P5_LOOSE) return DeathScene.SEAT.add(0, 0, 24);          // (at their feet: it is over them)
        return s == BossState.P5_FAREWELL && t > at("stands_up") && t < at("listen") ? DeathScene.singer(s, t) : null;
    }

    /** Whether they are crying (client/Wounds): from who you are on. */
    public static boolean weeping(BandRole r, BossState s, int t) { return s.theEnd() && (s != BossState.P5_FALL || r.singer() && t >= at("catch")); }

    public static CrowdMood mood(BossState s, int t) { return s == BossState.P5_FALL && t < 40 ? CrowdMood.GASP : CrowdMood.HUSH; }

    // ------------------------------------------------------------------ sounds

    public static final Map<BossState, List<Cue>> CUES = cues();

    private static Map<BossState, List<Cue>> cues() {
        Map<BossState, List<Cue>> m = new EnumMap<>(BossState.class);
        Vec3 here = DeathScene.END, seat = DeathScene.SEAT, caught = new Vec3(-2.6, 0, -22.1);
        // (as GuardianCues: what happens is heard, once, and his voice has the rest.) All through his fall it is out of his ears: the ringing, and his own heart, slower
        List<Cue> l = of(m, BossState.P5_FALL);
        far(l, "", 1, "papon:end.blow", 1.0F, 1.0F);
        far(l, "", 6, "papon:end.inside", 1.0F, 1.0F);
        him(l, "land", 0, "papon:end.land", new Vec3(-2.4, 0, -11.8), 1.0F, 1.0F);
        him(l, "land", 4, "papon:end.drag", new Vec3(-2.4, 0, -14), 0.9F, 0.72F);
        add(l, "", DeathScene.HAND_LANDS, "papon:end.wet", new Vec3(-4.4, 0, -14.2), 0.8F, 1.0F);
        // the one sound in the whole house
        add(l, "slip", 12, "papon:end.horn", new Vec3(-3, 1, -37), 1.0F, 1.0F);
        far(l, "face", 10, "papon:end.breath", 0.9F, 1.0F);
        far(l, "knows", -14, "papon:end.breath", 0.9F, 0.86F);
        add(l, "knows", 14, "papon:end.wet", new Vec3(-4.4, 0, -14.2), 0.4F, 1.25F);
        him(l, "roll", 10, "papon:end.drag", new Vec3(-2.4, 0, -16.4), 0.8F, 0.9F);
        for (String d : new String[]{"drag1", "drag2", "drag3"}) him(l, d, 1, "papon:end.drag", new Vec3(-2.4, 0, -17.6), 0.9F, d.equals("drag2") ? 0.92F : 1.0F);
        for (String d : new String[]{"wrist1", "slides"}) him(l, d, 0, "papon:end.wet", new Vec3(-1.1, 0, -19.4), 0.8F, d.equals("slides") ? 0.8F : 1.1F);
        // and down on his face, all of him
        him(l, "flat", -1, "papon:end.fall", new Vec3(-2.4, 0, -21), 1.0F, 0.82F);
        him(l, "flat", 1, "papon:end.wet", new Vec3(-2.4, 0, -21.8), 1.0F, 0.72F);
        far(l, "flat", 40, "papon:end.breath", 0.9F, 0.74F);
        far(l, "pov", 0, "papon:end.under", 1.0F, 1.0F);
        him(l, "catch", 0, "papon:end.fall", caught, 0.9F, 1.0F);
        far(l, "catch", 22, "papon:end.breath", 0.8F, 0.9F);
        him(l, "hands", 6, "papon:end.sniff", caught, 1.0F, 1.0F);
        him(l, "sniff", 0, "papon:end.sniff", caught, 1.0F, 0.93F);
        far(l, "sniff", 34, "papon:end.breath", 0.8F, 0.86F);
        l = of(m, BossState.P5_YOU);
        // somebody walks up to him
        for (int i = 1; i <= 3; i++) add(l, "step" + i, 0, "papon:god.step", here.add(1.4, 0, 7 - i), 0.8F, 0.85F);
        far(l, "up", 12, "papon:end.breath", 0.8F, 0.92F);
        // (and he knows, before he does)
        for (int i = 0; i < 3; i++) far(l, "see", 4 + 21 * i, "papon:tale.heart", 0.7F + 0.12F * i, 1.0F + 0.05F * i);
        // two of them to each picture; the last one is you
        for (int i = 0; i <= 6; i++) far(l, "flash", 18 * i, "papon:end.drum", 1.0F, 1.0F);
        him(l, "lookyou", 4, "papon:end.sniff", caught, 0.7F, 0.94F);
        him(l, "you_end", -24, "papon:end.sniff", caught, 0.8F, 1.0F);
        l = of(m, BossState.P5_GOODBYE);
        far(l, "weep", 0, "papon:end.warm", 0.55F, 1.0F);
        far(l, "nods", -4, "papon:end.weep", 0.9F, 1.0F);
        l = of(m, BossState.P5_LOOSE);
        // something the sky hangs on; and it holds; and it does not
        // (by the camera of each: at the middle of the bowl the end of the world was a third as loud as his voice)
        add(l, "day", 0, "papon:end.tear", new Vec3(5, 3, 0), 1.0F, 1.0F);
        add(l, "dark", 0, "papon:end.shut", new Vec3(20, 15, 38), 1.0F, 1.0F);
        him(l, "dark", 16, "papon:end.omen", here, 1.0F, 1.0F);
        add(l, "quake", 0, "papon:end.breaks", new Vec3(-6, 3, 10), 1.0F, 1.0F);
        add(l, "quake", -4, "papon:end.quake", new Vec3(0, 5, 0), 1.0F, 1.0F);
        for (DeathScene.Bolt b : DeathScene.BOLTS) if (!b.beat().equals("begun")) add(l, b.beat(), b.after(), "papon:end.bolt", new Vec3(b.x() * 0.5, 16, b.z() * 0.5), 0.9F, 0.92F + 0.02F * (b.after() % 9));
        far(l, "quake", 8, "papon:guardian.roar1", 1.0F, 1.0F);
        far(l, "fear", 0, "papon:end.panic", 1.0F, 1.0F);
        far(l, "rake", -20, "papon:guardian.roar2", 0.9F, 1.0F);
        // everything they go through, where they go through it
        for (DeathScene.Strike k : DeathScene.strikes()) l.add(new Cue("", (int) k.when(), k.floor() ? k.out() ? "papon:end.burst" : "papon:end.smash" : k.falls() ? "papon:end.crumble" : "papon:end.rake", k.at().x, k.at().y + 0.3, k.at().z, 1.0F, k.at().x > 0 ? 1.0F : 0.93F));
        far(l, "frost", 0, "papon:end.cold", 0.9F, 1.0F);
        far(l, "wild", -4, "papon:guardian.roar1", 1.0F, 0.94F);
        far(l, "ruin", 2, "papon:end.panic", 0.9F, 0.94F);
        for (int i = 0; i < DeathScene.STEPS; i += 2) add(l, "steps", (int) (i * 2.4F) + 9, "papon:end.step", DeathScene.step(i), 0.9F, 0.8F + 0.02F * i);
        // and all of that goes out from under it: a slow drum, and everybody there has ever been on one long note, until you sit
        far(l, "climb", -2, "papon:end.ascent", 1.0F, 1.0F);
        for (int i = 0; i < 10; i++) add(l, "climb", 10 + i * 45, "papon:god.step", DeathScene.step(2 * i), 0.8F, 0.62F);
        // three goes at it, the two of them
        for (int i = 1; i <= 3; i++) him(l, "heave" + i, 6, "papon:end.drag", here, 0.7F, 0.84F + 0.06F * i);
        l = of(m, BossState.P5_THRONE);
        add(l, "sit", 0, "papon:end.sit", seat, 1.0F, 1.0F);
        far(l, "pulse", 0, "papon:end.pulse", 1.0F, 1.0F);
        far(l, "heads", 0, "papon:end.turn", 1.0F, 1.0F);
        far(l, "rise", -8, "papon:guardian.roar1", 1.0F, 1.0F);
        far(l, "rise", 0, "papon:end.ring", 0.9F, 1.0F);
        far(l, "tight", -6, "papon:guardian.roar2", 1.0F, 1.04F);
        far(l, "storm", 4, "papon:guardian.roar1", 0.9F, 1.08F);
        far(l, "eye", 14, "papon:guardian.roar2", 1.0F, 0.94F);
        far(l, "stop", 0, "papon:end.dive", 1.0F, 1.0F);
        far(l, "dawn", 0, "papon:end.impact", 1.0F, 1.0F);
        far(l, "back", -10, "papon:end.morning", 0.8F, 1.0F);
        // they breathe, all of them, and look at their hands, and at each other (till one of them cannot, down there)
        far(l, "himback", -14, "papon:end.murmur", 0.8F, 1.0F);
        // and his serpents, down out of it, and round the posts
        for (int i = 0; i < 10; i++) add(l, "sky", 8 + 4 * i, "papon:end.step", DeathScene.step(19 - 2 * i), 0.6F, 1.0F - 0.03F * i);
        add(l, "sky", 2, "papon:end.glide", seat.add(0, 6, 8), 1.0F, 1.0F);
        add(l, "guard", 8, "papon:end.coil", seat, 1.0F, 1.0F);
        add(l, "guard", 58, "papon:end.asleep", seat, 0.8F, 1.0F);
        l = of(m, BossState.P5_FAREWELL);
        // round in front of him; and it gets out of him before he does
        him(l, "round_", 14, "papon:end.sniff", here.add(1.6, 0, -1.6), 1.0F, 1.0F);
        him(l, "round_", 50, "papon:end.sniff", DeathScene.BEFORE_HIM, 0.9F, 0.94F);
        him(l, "breaks", 2, "papon:end.sob", DeathScene.BEFORE_HIM, 1.0F, 1.0F);
        // one of them; the ones about him; and the house
        add(l, "name", DeathScene.CALLS, "papon:end.name", DeathScene.CALLER.add(0, 1, 0), 1.0F, 1.0F);
        add(l, "few", DeathScene.CALLS - 4, "papon:end.few", DeathScene.CALLER.add(0, 1, 0), 1.0F, 1.0F);
        far(l, "all", 0, "papon:end.names", 1.0F, 1.0F);
        // the twelve of them
        add(l, "stands_up", -6, "papon:end.sobs", new Vec3(-1, 2, -38), 1.0F, 1.0F);
        him(l, "sings", -14, "papon:end.sniff", DeathScene.TELLS, 0.7F, 0.9F);
        add(l, "bandhats", 4, "papon:end.hats", new Vec3(-1, 2, -38), 0.6F, 1.1F);
        // (he walks)
        for (int i = 0; i < 5; i++) add(l, "stands_up", 14 + 10 * i, "papon:god.step", DeathScene.BEFORE_HIM.lerp(DeathScene.TELLS, i / 4.0), 0.35F, 1.35F);
        // and from the first of it, only that
        far(l, "turns", 6, "papon:end.bloom", 0.8F, 1.0F);
        far(l, "faces", 30, "papon:end.away", 0.7F, 1.0F);
        far(l, "pile", 6, "papon:end.away", 0.6F, 1.1F);
        him(l, "coupon", -22, "papon:end.key", here, 0.5F, 1.0F);
        far(l, "gust", -8, "papon:end.away", 0.6F, 1.25F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { l.add(new Cue(beat.isEmpty() ? "" : "end." + beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 0.8, 0), volume, pitch); }

    /** The whole bowl of it: from over the middle of it all. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, -22), volume, pitch); }
}
