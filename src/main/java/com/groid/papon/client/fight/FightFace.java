package com.groid.papon.client.fight;

import com.groid.papon.boss.BossState;
import com.groid.papon.boss.VoiceLines;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * His face through every cutscene of the fight, beat by beat (docs/FIGHT_CINEMATICS.md §2): not one look a scene but a thought at a time.
 * The bravado is the mask: it holds for most of a line, one tell lands on the word that touches the sore place (the hair, the empty
 * band stand, the scar), and it snaps back. The eyes go first, then the brows, then the mouth ({@link com.groid.papon.client.BossFace}
 * springs each at its own pace and draws it); he breathes in, brows up, before a line he means.
 */
public final class FightFace {
    private FightFace() {}

    /** Where he looks: into the lens, at whoever he is fighting, at the band, up (the salt, the moon, the throne), down (his hands). */
    public enum Gaze { LENS, YOU, BAND, UP, DOWN, AWAY }

    /** A look's channels. Lids 0 open .. 1 shut; brows and corners in px (+ up); tilt in degrees (+ a scowl, - worry); crook: the whole mouth
     *  slanted (degrees, + up on his left: a smirk); lift: the upper lip raised off the teeth (px); quiver and twitch 0..1. */
    public enum C { LID_R, LID_L, BROW_R, BROW_L, TILT, CORNER_R, CORNER_L, REST, WIDTH, LIFT, CROOK, TEETH, EYES, ASIDE, OPEN, LEAN, SWEAT, TEARS, QUIVER, TWITCH }

    public static final int CHANNELS = C.values().length;

    public static final class Look {
        public final float[] v = new float[CHANNELS];
        public Gaze gaze = Gaze.YOU;

        Look() {
            set(C.WIDTH, 1).set(C.EYES, 1).set(C.OPEN, 1);
        }

        Look set(C c, float x) { v[c.ordinal()] = x; return this; }
        public float get(C c) { return v[c.ordinal()]; }
        Look lids(float r, float l) { return set(C.LID_R, r).set(C.LID_L, l); }
        Look brows(float r, float l, float tilt) { return set(C.BROW_R, r).set(C.BROW_L, l).set(C.TILT, tilt); }
        Look smile(float r, float l) { return set(C.CORNER_R, r).set(C.CORNER_L, l); }
        /** The mouth when no word is in it: how open, how wide, teeth. */
        Look mouth(float rest, float width, float teeth) { return set(C.REST, rest).set(C.WIDTH, width).set(C.TEETH, teeth); }
        Look lip(float lift, float crook) { return set(C.LIFT, lift).set(C.CROOK, crook); }
        Look eyes(float size) { return set(C.EYES, size); }
        Look aside(float px) { return set(C.ASIDE, px); }
        Look talk(float open) { return set(C.OPEN, open); }
        Look lean(float deg) { return set(C.LEAN, deg); }
        Look sweat() { return set(C.SWEAT, 1); }
        Look tears() { return set(C.TEARS, 1); }
        Look quiver(float k) { return set(C.QUIVER, k); }
        Look twitch(float k) { return set(C.TWITCH, k); }
        Look at(Gaze g) { gaze = g; return this; }
    }

    private static final Map<String, Look> LOOKS = new HashMap<>();

    private static Look look(String name) {
        Look l = new Look();
        LOOKS.put(name, l);
        return l;
    }

    static {
        look("neutral");
        // ---- caught out: the disguise coming apart
        look("caught").brows(1.7F, 1.7F, -8).mouth(0.35F, 0.6F, 0).eyes(2.1F).sweat();
        look("shifty").lids(0.3F, 0.2F).brows(0.2F, 1.1F, 0).smile(-0.3F, 0.3F).mouth(0, 0.85F, 0).eyes(1.1F).aside(1).at(Gaze.AWAY).sweat();
        look("nervous").lids(0.05F, 0.15F).brows(1.6F, 0.9F, -16).smile(1.4F, 0.8F).mouth(0.7F, 1.2F, 1).eyes(1.6F).quiver(0.5F).sweat();
        look("cornered").lids(0.25F, 0.05F).brows(-0.4F, 0.8F, 6).smile(0.7F, -0.4F).mouth(0, 1.05F, 0).lip(0, -5).eyes(1.2F).twitch(1).sweat();
        look("defiant").brows(-0.6F, -0.2F, 20).smile(-0.8F, -0.8F).mouth(0.6F, 1.18F, 1).lip(0.5F, 0).eyes(1.2F).talk(1.3F);
        look("bare").lids(0.5F, 0.5F).brows(0.9F, 0.9F, -2).smile(0.9F, 0.9F).eyes(0.9F).lean(-3);                       // chin up: there. Look at it
        look("draught").lids(0, 0.1F).brows(1.4F, 0.2F, -4).smile(-0.2F, 0).mouth(0.2F, 0.7F, 0).eyes(1.5F).at(Gaze.UP);    // ...why is it cold up there?
        look("mortified").brows(2.0F, 2.0F, -22).smile(-0.9F, -0.9F).mouth(1.7F, 0.8F, 0).eyes(2.2F).quiver(0.7F).sweat();
        look("shame").lids(0.45F, 0.45F).brows(0.8F, 0.8F, -22).smile(-1.1F, -1.1F).mouth(0, 0.85F, 0).eyes(1.0F).at(Gaze.DOWN).quiver(0.8F);
        look("boil").lids(0.25F, 0.15F).brows(-0.8F, -0.8F, 24).smile(-1.1F, -0.9F).mouth(0.3F, 1.1F, 1).lip(0.5F, 3).eyes(0.8F).twitch(1);
        look("bellow").brows(-0.3F, -0.3F, 22).smile(-0.6F, -0.6F).mouth(2.4F, 1.25F, 1).lip(0.9F, 0).eyes(1.7F).talk(1.5F);
        // ---- the showman
        look("swig").lids(1, 1).brows(0.8F, 0.8F, -4).eyes(1).mouth(0, 0.6F, 0);
        look("burn").lids(0.8F, 0.95F).brows(-0.4F, -0.4F, 16).smile(-0.6F, 0.6F).mouth(0.8F, 1.2F, 1).lip(0.6F, 4);        // it goes down hot
        look("woozy").lids(0.6F, 0.3F).brows(0.3F, 1.2F, -4).smile(1.0F, 0.5F).mouth(0.3F, 1.05F, 0).lip(0, 4).lean(4);
        look("beaming").lids(0.05F, 0.05F).brows(1.3F, 1.3F, -6).smile(1.6F, 1.6F).mouth(1.1F, 1.2F, 1).eyes(1.25F).talk(1.35F);
        look("showman").lids(0.2F, 0.1F).brows(0.7F, 1.2F, -4).smile(1.3F, 1.3F).mouth(0.2F, 1.12F, 1).eyes(1.1F).talk(1.25F);
        look("basking").lids(0.9F, 0.9F).brows(1.0F, 1.0F, -8).smile(1.3F, 1.3F).mouth(0, 1.1F, 0).lean(-4);
        look("listening").lids(0.15F, 0).brows(0.8F, 1.7F, -4).smile(0.8F, 1.1F).mouth(0.3F, 0.95F, 0).eyes(1.3F).aside(0.8F).lean(6);
        look("smug").lids(0.5F, 0.35F).brows(0, 1.2F, 0).smile(0.2F, 1.3F).lip(0, 7).eyes(0.85F).lean(-4);
        look("sly").lids(0.45F, 0.4F).brows(0.1F, 0.8F, 6).smile(0.5F, 1.1F).lip(0, 5).eyes(0.8F).lean(3);
        look("smoulder").lids(0.55F, 0.4F).brows(0, 1.2F, 3).smile(0.1F, 1.0F).lip(0, 6).eyes(0.85F).at(Gaze.LENS).lean(-6);
        look("wink").lids(0.35F, 1).brows(0.9F, -0.3F, 0).smile(0.4F, 1.6F).lip(0, 8).at(Gaze.LENS).lean(6);
        look("gracious").lids(0.3F, 0.3F).brows(0.9F, 0.9F, -12).smile(0.9F, 0.9F).eyes(1.1F).lean(4);
        look("kiss").lids(1, 1).brows(1.1F, 1.1F, -6).smile(0.4F, 0.4F).mouth(0.3F, 0.55F, 0);
        // ---- hurt
        look("winded").lids(0.6F, 0.7F).brows(0.6F, 0.6F, -18).smile(-0.8F, -0.6F).mouth(0.9F, 0.95F, 0).eyes(0.9F).at(Gaze.DOWN).quiver(0.4F).sweat();
        look("disbelief").brows(1.8F, 1.4F, -10).smile(-0.3F, -0.5F).mouth(0.8F, 0.8F, 0).eyes(1.9F).at(Gaze.DOWN);          // that is blood. That is MY blood
        look("amused").lids(0.35F, 0.45F).brows(0.4F, 1.1F, -6).smile(0.3F, 1.2F).mouth(0.2F, 1.05F, 1).lip(0.2F, 6).eyes(0.9F);
        look("deadpan").lids(0.5F, 0.5F).brows(0, 0, 0).smile(-0.2F, -0.2F).eyes(0.9F);
        look("done").lids(0.2F, 0.2F).brows(-0.5F, -0.5F, 12).smile(-0.2F, 0.5F).lip(0.2F, 3).eyes(0.75F);                    // the smile goes; that is the danger
        look("grit").lids(0.6F, 0.75F).brows(-0.3F, 0.2F, 10).smile(-0.6F, -0.9F).mouth(0.5F, 1.2F, 1).lip(0.6F, -4).eyes(0.8F).quiver(0.6F).sweat();
        look("stung").lids(0.75F, 0.2F).brows(0.2F, 1.1F, -8).smile(-0.9F, -0.2F).mouth(0.3F, 1.0F, 1).lip(0.3F, -5).eyes(1);
        look("agony").lids(0.95F, 1).brows(-0.2F, 0.1F, 14).smile(-1.0F, -1.0F).mouth(1.9F, 1.2F, 1).lip(0.9F, 3).quiver(1).talk(1.45F).sweat();
        look("scream").lids(0.7F, 0.7F).brows(-0.4F, -0.4F, 22).smile(-0.5F, -0.5F).mouth(3.4F, 1.25F, 1).lip(1.2F, 0).quiver(0.5F).talk(1.6F).at(Gaze.UP);
        // ---- humiliated: they are asleep, and everybody is looking
        look("frozen").lids(0.05F, 0.05F).brows(1.2F, 1.2F, -4).smile(1.4F, 1.4F).mouth(0.8F, 1.18F, 1).eyes(1.35F).at(Gaze.BAND);  // the smile left up with nobody behind it
        look("drops").brows(1.6F, 0.6F, -8).smile(-0.4F, 0.1F).mouth(0.6F, 0.9F, 0).eyes(1.7F).at(Gaze.BAND);
        look("covering").lids(0, 0.1F).brows(1.7F, 1.0F, -18).smile(1.5F, 1.1F).mouth(0.6F, 1.25F, 1).eyes(1.5F).at(Gaze.LENS).twitch(1).quiver(0.3F).sweat();
        look("fuming").lids(0.2F, 0.2F).brows(-0.8F, -0.8F, 22).smile(-1.0F, -1.0F).mouth(0, 0.8F, 0).lip(0.2F, 0).eyes(0.75F).at(Gaze.BAND).twitch(0.6F);
        look("furious").brows(-0.5F, -0.5F, 20).smile(-0.7F, -0.7F).mouth(0.8F, 1.2F, 1).lip(0.7F, 0).eyes(1.4F).talk(1.4F).at(Gaze.BAND);
        look("hosting").lids(0.15F, 0.3F).brows(1.3F, 1.0F, -14).smile(1.3F, 1.3F).mouth(0.3F, 1.15F, 1).eyes(1.15F).sweat();   // everything is fine
        look("horrified").brows(2.0F, 1.7F, -8).smile(-0.6F, -0.6F).mouth(1.8F, 0.75F, 0).eyes(2.2F).at(Gaze.BAND);
        look("relief").lids(0.8F, 0.8F).brows(0.9F, 0.9F, -12).smile(0.8F, 0.8F).mouth(0.5F, 0.8F, 0);
        // ---- cold: insulted, and very still
        look("hears").lids(0.3F, 0.5F).brows(0.2F, 1.3F, 2).smile(-0.4F, -0.1F).mouth(0.2F, 0.85F, 0).eyes(1.1F).at(Gaze.BAND).lean(6);
        look("contempt").lids(0.4F, 0.2F).brows(-0.5F, 0.8F, 8).smile(-0.6F, 0.4F).lip(0.6F, 6).mouth(0, 1.05F, 1).eyes(0.75F).at(Gaze.BAND);
        look("insulted").lids(0.05F, 0.05F).brows(-0.7F, -0.5F, 22).smile(-1.0F, -0.7F).mouth(0.5F, 1.18F, 1).lip(0.7F, 3).eyes(1.3F).talk(1.35F).at(Gaze.BAND);
        look("cold").lids(0.35F, 0.35F).brows(-0.4F, -0.4F, 12).smile(-0.3F, -0.3F).eyes(0.65F).talk(0.9F);
        look("ache").lids(0.5F, 0.5F).brows(1.0F, 1.0F, -20).smile(0.2F, 0.2F).eyes(1.05F).at(Gaze.DOWN).lean(3).quiver(0.25F);   // when he still had hair
        look("croon").lids(0.6F, 0.6F).brows(1.2F, 1.2F, -14).smile(0.3F, 0.3F).eyes(0.95F).at(Gaze.UP).talk(1.35F).lean(3);
        look("spent").lids(0.95F, 0.95F).brows(0.8F, 0.8F, -12).smile(0.2F, 0.2F).mouth(0.3F, 0.95F, 0).at(Gaze.DOWN);
        // ---- power
        look("surge").brows(1.8F, 1.8F, -6).smile(-0.2F, -0.2F).mouth(1.3F, 0.85F, 0).eyes(2.2F).at(Gaze.DOWN);
        look("wonder").brows(1.6F, 1.6F, -10).smile(0.6F, 0.9F).mouth(0.7F, 0.95F, 0).eyes(1.8F).at(Gaze.DOWN);
        look("evil").lids(0.45F, 0.4F).brows(-0.9F, -0.7F, 20).smile(1.7F, 1.7F).mouth(0.4F, 1.25F, 1).lip(0.4F, 0).eyes(0.75F).lean(2);
        look("god").lids(0.35F, 0.35F).brows(-0.5F, -0.3F, 14).smile(0.3F, 0.7F).lip(0.2F, 3).eyes(0.8F).talk(1.1F).lean(-2);
        look("savour").lids(0.95F, 0.95F).brows(0.7F, 0.7F, -6).smile(0.8F, 1.1F).lip(0, 4).lean(-6);
        // ---- the last guardian: no jokes in it
        look("panting").lids(0.55F, 0.65F).brows(0.7F, 0.7F, -20).smile(-0.6F, -0.6F).mouth(1.1F, 0.9F, 0).eyes(0.95F).at(Gaze.UP).quiver(0.4F);
        look("finds").lids(0.1F, 0.1F).brows(1.2F, 1.5F, -10).smile(-0.4F, -0.2F).mouth(0.4F, 0.85F, 0).eyes(1.5F).at(Gaze.DOWN);
        look("rueful").lids(0.45F, 0.4F).brows(0.6F, 1.0F, -14).smile(0, 0.8F).lip(0, 5).eyes(0.95F).at(Gaze.DOWN);
        look("grave").lids(0.3F, 0.3F).brows(0, 0, 4).smile(-0.35F, -0.35F).eyes(0.9F).talk(1.05F);
        look("dry").lids(0.5F, 0.35F).brows(-0.1F, 1.1F, 0).smile(-0.1F, 0.6F).lip(0, 5).eyes(0.85F);
        look("far").lids(0.4F, 0.4F).brows(0.7F, 0.7F, -12).smile(-0.2F, -0.2F).eyes(1.0F).at(Gaze.AWAY).aside(0.4F);
        look("lonely").lids(0.5F, 0.5F).brows(0.9F, 0.9F, -20).smile(-0.6F, -0.4F).eyes(1.0F).at(Gaze.DOWN);
        look("reverent").lids(0.15F, 0.15F).brows(1.1F, 1.1F, -14).smile(0.2F, 0.2F).mouth(0.15F, 0.95F, 0).eyes(1.2F).at(Gaze.UP);
        look("grief").lids(0.65F, 0.6F).brows(0.8F, 0.8F, -26).smile(-1.0F, -1.0F).mouth(0.2F, 0.95F, 0).eyes(1.0F).at(Gaze.DOWN).tears().quiver(0.7F);
        look("resolute").lids(0.3F, 0.3F).brows(-0.6F, -0.6F, 13).smile(-0.35F, -0.35F).eyes(0.8F).talk(1.05F);
        look("awe").brows(1.7F, 1.7F, -16).smile(0.4F, 0.4F).mouth(0.6F, 0.9F, 0).eyes(1.75F).at(Gaze.UP).tears();
        look("tender").lids(0.3F, 0.3F).brows(1.0F, 1.0F, -16).smile(0.8F, 0.8F).eyes(1.1F).at(Gaze.UP).tears();
        look("prayer").lids(1, 1).brows(1.0F, 1.0F, -18).smile(-0.1F, -0.1F).eyes(1).talk(1.2F);
        look("cry").lids(0.1F, 0.1F).brows(1.3F, 1.3F, -12).smile(-0.2F, -0.2F).mouth(1.0F, 1.1F, 1).lip(0.3F, 0).eyes(1.5F).talk(1.45F).at(Gaze.UP);
        look("ecstasy").lids(0.85F, 0.85F).brows(1.6F, 1.6F, -14).smile(0.9F, 0.9F).mouth(1.3F, 1.12F, 1).talk(1.35F).at(Gaze.UP);
        look("majestic").lids(0.35F, 0.35F).brows(-0.3F, -0.3F, 9).smile(0.1F, 0.1F).eyes(0.9F).talk(1.1F).lean(-2);
        look("aiming").lids(0.95F, 0.25F).brows(-0.5F, 0.3F, 8).smile(-0.3F, 0.2F).lip(0.2F, 4).at(Gaze.UP).eyes(0.9F);
        look("thrilled").brows(1.5F, 1.8F, -4).smile(1.7F, 1.7F).mouth(1.5F, 1.25F, 1).eyes(1.6F).talk(1.4F);
        look("farewell").lids(0.35F, 0.35F).brows(1.0F, 1.0F, -20).smile(0.7F, 0.7F).eyes(1.1F).at(Gaze.BAND).quiver(0.35F).tears();
        look("searching").lids(0, 0.1F).brows(1.6F, 1.0F, 0).smile(0.6F, 0.8F).mouth(0.3F, 0.95F, 0).eyes(1.4F).aside(1).at(Gaze.AWAY);
        look("intense").lids(0.15F, 0.15F).brows(-0.6F, -0.6F, 16).smile(-0.1F, 0.4F).lip(0.4F, 2).eyes(0.9F).talk(1.25F);
        look("dares").brows(0.6F, -0.4F, 12).smile(1.2F, 1.5F).mouth(1.2F, 1.25F, 1).lip(0.6F, 0).eyes(1.6F).talk(1.5F);
        look("inhale").lids(0.1F, 0.1F).brows(1.3F, 1.3F, -4).mouth(0.7F, 0.8F, 0).eyes(1.25F);
    }

    public static Look named(String n) { return LOOKS.getOrDefault(n, LOOKS.get("neutral")); }

    // ------------------------------------------------------------------ when he feels what

    private static final Map<String, TreeMap<Integer, String>> TIMES = new HashMap<>();

    /** One state's looks in the order they come. */
    private static final class Score {
        final TreeMap<Integer, String> m = new TreeMap<>();
        Score at(double t, String look) { m.put((int) Math.round(t), look); return this; }
        /** Breathes in {@code before} the line at {@code t}, then says it with {@code look}. */
        Score say(int t, String look) { return at(t - 5, "inhale").at(t, look); }
    }

    private static Score score(String key) {
        Score s = new Score();
        TIMES.put(key, s.m);
        return s;
    }

    private static int b(String k, int or) { return VoiceLines.beat(k, or); }

    /** {@code f} of the way through a line said at {@code at}. */
    private static double in(int at, String line, double f) { return at + VoiceLines.ticks(line, 50) * f; }

    /** A state's score, or null when it has none (the fight: BossFace's moods). Beats are read when asked: the voice data loads late. */
    @Nullable
    public static Look at(String key, float t) {
        if (TIMES.isEmpty()) write();
        TreeMap<Integer, String> m = TIMES.get(key);
        if (m == null) return null;
        var e = m.floorEntry((int) t);
        return named((e == null ? m.firstEntry() : e).getValue());
    }

    /** Whether his thought changed within the last {@code n} ticks: he blinks on it. */
    public static float since(String key, float t) {
        TreeMap<Integer, String> m = TIMES.get(key);
        Integer k = m == null ? null : m.floorKey((int) t);
        return k == null ? 999 : t - k;
    }

    public static boolean scored(BossState s) {
        if (TIMES.isEmpty()) write();
        return TIMES.containsKey(s.name());
    }

    private static void write() {
        int a, c, d;
        // ---- the unmasking (TacoVendorEntity: his lines at 36, 18, 40, 34)
        score("V_INSPECTING").at(0, "hears").at(32, "gracious").at(52, "sly").at(84, "savour").at(100, "finds").at(114, "sly").at(158, "aiming").at(168, "finds").at(180, "beaming").at(198, "gracious")
                .at(in(200, "vendor_free", 0.5), "disbelief").at(in(200, "vendor_free", 0.95), "drops").at(270, "deadpan").at(288, "boil").at(300, "inhale");
        score("V_FRAUD").at(0, "inhale").at(7, "bellow").at(40, "furious").at(64, "frozen").at(84, "caught").at(94, "shifty").at(112, "covering").at(122, "deadpan").at(150, "shifty");
        score("V_EXPOSED").at(0, "caught").at(13, "shifty").at(37, "nervous").at(72, "cornered").at(82, "nervous");
        score("V_UNMASK").at(0, "cornered").at(13, "inhale").at(18, "defiant").at(40, "boil").at(46, "defiant").at(68, "bare").at(98, "draught");
        score("V_REALIZE").at(0, "draught").at(12, "mortified").at(36, "inhale").at(40, "mortified").at(74, "shame");
        score("V_RAGE").at(0, "shame").at(9, "boil").at(29, "inhale").at(33, "bellow");
        score("LEAP_OUT").at(0, "bellow").at(18, "defiant");
        score("CHUG").at(0, "sly").at(20, "beaming").at(25, "swig").at(74, "burn").at(88, "defiant").at(94, "woozy").at(100, "basking").at(118, "smug");
        score("ROAR").at(0, "inhale").at(5, "bellow").at(40, "defiant");
        // ---- on one knee
        score("P2_KNEEL").at(0, "winded").at(56, "disbelief").at(94, "winded").at(104, "grit");
        a = b("talk.bleed", 6);
        c = b("talk.apron", 70);
        d = b("talk.enough", 110);
        score("P2_TALK").at(0, "winded").at(a - 2, "amused").at(in(a, "bleed", 0.55), "stung").at(in(a, "bleed", 0.85), "amused").at(c - 8, "disbelief").at(c, "deadpan")
                .at(in(c, "apron", 1) + 4, "grit").say(d, "smug").at(in(d, "enough", 0.45), "done").at(b("talk.rip", 143) - 4, "boil").at(b("talk.rip", 143) + 12, "sly");
        a = b("season.golden", 84);
        score("P2_SEASON").at(0, "sly").at(4, "gracious").at(22, "reverent").at(34, "basking").at(a - 10, "savour").at(a, "thrilled").at(b("season.kiss", 118) - 3, "kiss").at(b("season.kiss", 118) + 6, "smug");
        score("P2_SCREAM").at(0, "inhale").at(13, "scream").at(58, "evil");
        // ---- El Coliseo Papa
        a = b("arrive.welcome", 46);
        c = b("arrive.listos", 105);
        d = b("arrive.musica", 161);
        score("P2_ARRIVE").at(0, "smug").say(a, "beaming").at(b("arrive.roar1", 89), "basking").say(c, "showman").at(b("arrive.roar2", 135), "listening").say(d, "beaming")
                .at(b("arrive.hush", 196), "frozen");
        a = b("notice.maestro", 20);
        c = b("notice.resting", 80);
        score("P2_NOTICE").at(0, "frozen").at(a - 6, "drops").at(in(a, "maestro", 0.45), "horrified").at(c - 12, "frozen").at(c, "covering").at(b("notice.fume", 130) - 6, "covering").at(b("notice.fume", 130), "fuming");
        score("P2_MARCH").at(0, "fuming").at(20, "furious");
        a = b("wake.line", 42);
        score("P2_WAKE").at(0, "boil").at(16, "smug").at(26, "fuming").say(a, "bellow").at(in(a, "despierten", 0.6), "furious").at(in(a, "despierten", 1) + 4, "hosting");
        a = b("wait.momentito", 22);
        c = b("wait.ay", 98);
        score("P2_WAIT").at(0, "deadpan").at(a - 4, "hosting").at(in(a, "momentito", 1), "covering").at(in(a, "momentito", 1) + 12, "fuming").at(c, "horrified")
                .at(1000, "fuming").at(1030, "hosting").at(1066, "deadpan").at(1110, "fuming").at(1160, "hosting").at(1210, "relief");
        a = b("kick.gordo", 2);
        score("P2_KICK").at(0, "horrified").at(a, "furious").at(b("kick.boot", 32) - 4, "grit").at(b("kick.boot", 32) + 2, "smug");
        score("P2_COUNT").at(0, "hosting").at(40, "listening").at(84, "beaming");
        score("P2_SHOWTIME").at(0, "thrilled").at(24, "basking");
        a = b("apology.line", 12);
        c = b("apology.aura", 134);
        d = b("apology.wink", 174);
        score("P2_APOLOGY").at(0, "hosting").at(a, "gracious").at(in(a, "apology", 0.35), "ache").at(in(a, "apology", 0.62), "gracious").at(in(a, "apology", 1) + 4, "sly").at(c, "smoulder").at(d, "wink").at(d + 15, "smoulder")
                .at(d + 60, "basking").at(d + 110, "smug");
        score("P2_RESUME").at(0, "sly").at(in(2, "resume", 0.9), "evil");
        score("P2_HYPE").at(0, "listening").at(44, "basking").at(76, "thrilled").at(118, "smug").at(144, "beaming");
        // ---- "Para Siempre"
        a = b("knock.hurt", 84);
        score("P3_KNOCKBACK").at(0, "agony").at(30, "winded").at(b("knock.fall", 54), "agony").at(b("knock.knee", 76), "grit").at(a, "stung").at(in(a, "p3_hurt", 0.5), "winded").at(b("knock.up", 142), "grit");
        a = b("glare.noise", 34);
        c = b("glare.notstyle", 158);
        d = b("glare.realplay", 240);
        score("P3_GLARE").at(0, "winded").at(20, "hears").at(in(a, "p3_noise", 1), "contempt").at(c - 6, "contempt").at(c, "insulted").at(in(c, "notstyle", 0.72), "ache").at(in(c, "notstyle", 0.95), "contempt")
                .at(d, "sly").at(in(d, "realplay", 0.7), "evil");
        score("P3_STALK").at(0, "cold");
        score("P3_SNATCH").at(0, "cold").at(b("snatch.gimme", 6), "insulted").at(b("snatch.grab", 34), "boil").at(b("snatch.grab", 34) + 12, "contempt");
        score("P3_RETURN").at(0, "smoulder").at(30, "ache");
        score("P3_BLACKOUT").at(0, "ache").at(26, "spent");
        a = b("ascend.groan1", 10);
        c = b("ascend.burst", 98);
        d = b("ascend.god", 162);
        score("P3_ASCEND").at(0, "ecstasy").at(b("ascend.hand", 12) + 4, "spent").at(b("ascend.hand", 12) + 16, "wonder").at(a - 14, "disbelief").at(a - 3, "grit").at(in(a, "groan1", 0.45), "agony").at(c - 4, "scream").at(d - 8, "evil").at(d, "god").at(in(d, "p3_god", 0.6), "evil");
        a = b("power.line", 22);
        score("P3_POWER").at(0, "surge").at(a, "surge").at(in(a, "p3_power", 0.5), "wonder").at(b("power.grin", 84), "evil");
        a = b("serenade.end", 384);
        score("P3_SERENADE").at(0, "spent").at(96, "ache").at(168, "lonely").at(214, "croon").at(a - 44, "ache").at(a - 16, "ecstasy");
        a = b("verdict.line", 10);
        score("P3_VERDICT").at(0, "evil").at(a, "savour").at(in(a, "mystyle", 0.5), "smug").at(in(a, "mystyle", 0.7), "contempt");
        score("P3_TOSS").at(0, "smug").at(b("toss.throw", 20), "deadpan");
        a = b("felt.line", 14);
        score("P3_FELT").at(0, "savour").at(a, "savour").at(in(a, "felt", 0.35), "god").at(b("felt.smile", 80) - 4, "evil");
        score("P3_TO_CAR").at(0, "god");
        a = b("crush.out", 77);
        score("P3_CRUSH").at(0, "ache").at(in(b("crush.upgrade", 6), "upgrade", 0.4), "sly").at(a, "god").at(b("crush.lifted", 87), "grit").at(b("crush.squeeze", 102), "boil").at(b("crush.reform", 136), "thrilled").at(b("crush.down", 150), "evil");
        score("P3_SHOWCAR").at(0, "evil").at(b("showcar.line", 128) - 3, "smug").at(b("showcar.roar", 157), "evil");
        score("P3_GO").at(0, "deadpan").say(b("go.line", 8), "bellow").at(in(b("go.line", 8), "go", 0.95), "furious");
        a = b("dance.line", 76);
        score("P3_DANCE").at(0, "listening").at(b("dance.drop", 42), "savour").at(a - 8, "cold").at(in(a, "dance", 0.6), "evil");
        // ---- the Final Guardian
        score("P4_FALL").at(0, "agony").at(24, "panting").at(b("p4.elbow", 66), "grit").at(b("p4.look", 86), "finds").at(b("p4.scar", 112), "rueful").at(in(b("p4.scar", 112), "p4_scar", 1) + 6, "lonely");
        a = b("p4.howgot", 92);
        score("P4_RISEUP").at(0, "grit").at(b("p4.cough", 52) - 4, "agony").at(b("p4.cough", 52) + 14, "panting").at(a - 8, "grave").at(in(a, "p4_howgot", 1), "dry");
        a = b("p4.ignis", 50);
        c = b("p4.met", 180);
        score("P4_IGNIS").at(0, "grave").at(b("p4.head_out", 26), "dry").at(a, "far").at(in(a, "p4_ignis", 0.4), "rueful").at(in(a, "p4_ignis", 0.72), "dry").at(b("p4.throw", 170) - 3, "contempt").at(c - 4, "dry").at(in(c, "p4_met", 1) + 6, "grave");
        a = b("p4.years", 10);
        d = b("p4.throne", 250);
        score("P4_PROPHECY").at(0, "grave").at(in(a, "p4_years", 0.5), "far").at(in(a, "p4_years", 1), "lonely")
                .at(b("p4.throne_look", 236), "reverent").at(in(d, "p4_throne", 0.6), "lonely").at(in(d, "p4_throne", 0.9), "tender").at(b("p4.carved", 370) - 6, "grave").at(b("p4.warrior", 480) - 4, "reverent")
                .at(in(b("p4.warrior", 480), "p4_warrior", 0.45), "resolute").at(in(b("p4.warrior", 480), "p4_warrior", 0.9), "far");
        a = b("p4.moctezuma", 18);
        c = b("p4.gates", 249);
        d = b("p4.mistake", 395);
        int m = b("p4.moon", 581), p = b("p4.prophecy", 747), l = b("p4.lunaknows", 842);
        score("P4_THRONE").at(0, "far").at(in(a, "p4_moctezuma", 0.4), "lonely").at(in(a, "p4_moctezuma", 0.75), "reverent").at(c - 8, "far").at(in(c, "p4_gates", 0.5), "grief").at(d - 14, "grief").at(d - 5, "resolute")
                .at(m, "resolute").at(m + 26, "finds").at(m + 40, "reverent").at(b("p4.moonlit", 701), "awe").at(p, "awe").at(l - 4, "tender").at(in(l, "p4_lunaknows", 1) + 6, "resolute");
        a = b("p4.brethren", 20);
        c = b("p4.grant", 138);
        score("P4_BRETHREN").at(0, "resolute").at(a - 6, "prayer").at(in(a, "p4_brethren", 0.55), "reverent").say(c, "cry").at(b("p4.turn", 185), "awe");
        a = b("p4.feel", 214);
        score("P4_SOULS").at(0, "awe").at(60, "prayer").at(140, "ecstasy").at(a, "ecstasy").at(in(a, "p4_feel", 0.4), "grief").at(in(a, "p4_feel", 0.7), "cry");
        a = b("p4.burst", 111);
        c = b("p4.guardian", 255);
        score("P4_HALFBAKED").at(0, "savour").at(14, "sly").at(a - 14, "grit").at(a - 4, "scream").at(b("p4.clear", 215), "god").at(c - 8, "majestic").at(in(c, "p4_guardian", 1) + 8, "evil");
        a = b("p4.bowline", 112);
        score("P4_BOW").at(0, "resolute").at(22, "aiming").at(66, "savour").at(78, "evil").say(a, "cry").at(in(a, "p4_bow", 0.5), "god");
        score("P4_SERPENTS").at(0, "reverent").at(80, "god").at(180, "thrilled");
        score("P4_TALKING").at(0, "inhale").at(b("p4.talking", 6), "thrilled").at(in(b("p4.talking", 6), "p4_talking", 1), "evil");
        score("P4_TOBAND").at(0, "smug").at(50, "tender").at(90, "farewell");
        a = b("p4.honor", 14);
        c = b("p4.truck", 14);
        score("P4_HONOR").at(0, "farewell").at(in(c, "p4_truck", 0.25), "lonely").at(in(c, "p4_truck", 0.38), "dry").at(in(c, "p4_truck", 0.52), "lonely").at(in(c, "p4_truck", 0.72), "tender").at(a - 6, "farewell").at(in(a, "p4_honor", 0.55), "tender").at(in(a, "p4_honor", 0.8), "farewell").at(b("p4.nod", 260), "relief").at(b("p4.song", 290), "savour").at(b("p4.song", 290) + 22, "thrilled");
        a = b("p4.muchachas", 4);
        score("P4_MUCHACHAS").at(0, "searching").at(b("p4.clap", 60), "showman").at(b("p4.rise", 70), "thrilled").at(b("p4.twirl", 122), "smoulder").at(b("p4.twirl_line", 136), "beaming").at(b("p4.dip", 180), "smoulder");
        a = b("p4.dance", 24);
        c = b("p4.goodtime", 124);
        score("P4_GOODTIME").at(0, "smoulder").at(12, "resolute").at(a, "intense").at(in(a, "p4_dance", 0.7), "god").say(c, "dares").at(b("p4.erupt", 163), "thrilled");
        a = b("p4r.burst2", 102);
        score("P4_RAGE").at(0, "agony").at(4, "boil").at(16, "furious").at(62, "intense").at(a - 10, "inhale").at(a - 3, "scream").at(a + 26, "dares");
        a = b("p4r.burst3", 108);
        score("P4_RAGE_END").at(0, "agony").at(8, "horrified").at(28, "grit").at(34, "ache").at(56, "boil").at(78, "furious").at(a - 8, "inhale").at(a - 3, "scream").at(a + 26, "boil");
        // the end: he looks up at you, and it is all right
        a = b("death.true", 128);
        c = b("death.throne", 174);
        d = b("death.them", 240);
        score("DEATH").at(0, "agony").at(b("death.up", 44) - 4, "grit").at(b("death.up", 44) + 24, "disbelief").at(b("death.knees", 96) - 4, "spent").at(a - 10, "finds").at(a, "rueful").at(c - 12, "reverent")
                .at(d - 14, "far").at(d - 4, "tender").at(in(d, "p4_death3", 1), "farewell").at(b("death.last", 306) + 8, "prayer");
    }
}
