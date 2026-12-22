package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Rope.Prop;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Band.v;
import static com.groid.papon.finale.Ofrenda.*;

/**
 * The five who were there at the start and did not stay (the user, 2026-12-21: "include ghosts of DonMonk141414, Hey_Zeus77, FastboiOG, st_kip", "Slay_dat_box69 too"): their own skins, see-through,
 * on the four's rig ({@link Band}), before the stage. A card each, what each of them does under it, then the front row. Pure functions of scene time.
 */
public final class Ghosts {
    private Ghosts() {}

    public enum G {
        DON("donmonk", "DONMONK141414", "10 HOURS. 83 DEATHS."), ZEUS("zeus", "HEY_ZEUS77", "3 DEATHS. QUIT WHILE AHEAD."), FAST("fastboi", "FASTBOIOG", "2 HOURS. 55 DEATHS. FAST."),
        KIP("kip", "ST_KIP", "5 KILLS. STILL ON THE RESPAWN SCREEN."), SLAY("slay", "SLAY_DAT_BOX69", "8 DEATHS. NEVER CHANGED HIS SKIN.");
        final String skin, title, part;
        G(String skin, String title, String part) { this.skin = skin; this.title = title; this.part = part; }
    }

    private static final double Y = FinaleSet.TOP;
    private static final Map<G, Band.Rig> RIGS = new EnumMap<>(G.class);

    static {
        for (G g : G.values()) RIGS.put(g, Band.rig("player_" + g.skin, g.skin + "/", g == G.KIP || g == G.SLAY));
    }

    public static int card(G g) { return CARDS + g.ordinal() * CARD_T; }

    public static boolean shown(G g, float t) { return t >= GHOSTS4 - 2 && t < END; }

    /** Where each stands, facing the stage. */
    static Vec3 spot(G g) { return new Vec3(8.5 + 2.5 * g.ordinal(), Y, 596.9 + 0.3 * (g.ordinal() % 2)); }

    public static Vec3 feet(G g, float t) { return body(g, t).at; }

    public static Vec3 mid(G g, float t) { return feet(g, t).add(0, 1.25, 0); }

    private static double r(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static Band.B body(G g, float t) {
        Band.B b = new Band.B();
        int i = g.ordinal(), c = card(g);
        b.at = spot(g).add(0, 0.10 + 0.05 * Math.sin(t * 0.09 + i * 1.3), 0);
        b.yaw = 0;
        b.py = 12 + 0.12 * Math.sin(t * 0.08 + i);
        b.lean = 1.5 + 1.2 * Math.sin(t * 0.05 + i * 2);
        b.headYaw = 8 * Math.sin(t * 0.035 + i * 1.9);
        b.headPitch = -7;
        b.footR = v(-2.3, 0, 0.4);
        b.footL = v(2.4, 0, -0.4);
        b.handR = v(-6.6, 11.4, 1.2);
        b.handL = v(6.6, 11.4, 1.0);
        boolean mine = t >= c - 2 && t < c + CARD_T;
        double d = t - c;
        switch (g) {
            case DON -> {
                // eating a banana, all through it
                double bite = 0.5 + 0.5 * Math.sin(t * 0.34);
                b.handR = v(-3.2, 21.6 + 2.0 * bite, 6.4 - 1.2 * bite);
                b.headPitch = 2 + 5 * bite;
                b.lean = 3;
            }
            case ZEUS -> {
                // powering up: fists low, knees bent, all of him shaking; and nothing
                double p = t < c - 2 ? 0 : t < c + CARD_T ? r(t, c - 1, c + 4) * (1 - r(t, c + 24, c + 29)) : 0, q = p * Math.sin(t * 3.1) * 0.35;
                b.py -= 2.6 * p;
                b.px = q;
                b.lean += 9 * p;
                b.headPitch += -14 * p + 22 * (mine ? r(t, c + 25, c + 30) : 0);
                b.footR = v(-2.3 - 2.4 * p, 0, 0.6);
                b.footL = v(2.4 + 2.4 * p, 0, -0.4);
                b.handR = v(-6.6 - 2.2 * p + q, 11.4 + 1.2 * p, 1.2 + 4.0 * p);
                b.handL = v(6.6 + 2.2 * p + q, 11.4 + 1.2 * p, 1.0 + 4.0 * p);
            }
            case FAST -> {
                // through his own shot before the card is up; back in his place for the next
                if (mine) {
                    double u = Mth.clamp((d + 1) / 13, 0, 1), run = u * 22;
                    b.at = new Vec3(spot(g).x - 9 + run, Y + 0.05, spot(g).z);
                    b.yaw = -90;
                    b.lean = 24;
                    b.headPitch = -18;
                    double a = run * 1.7;
                    b.footR = v(-2, 1 + 3 * Math.max(0, Math.sin(a)), 7 * Math.cos(a));
                    b.footL = v(2, 1 + 3 * Math.max(0, -Math.sin(a)), -7 * Math.cos(a));
                    b.handR = v(-6, 13, -8);
                    b.handL = v(6, 13, -8);
                }
            }
            case KIP -> {
                // a button that is not there, pressed, and pressed again
                double press = Math.pow(Math.max(0, Math.sin(t * 0.42)), 3);
                b.handR = v(-2.2, 19.6, 6.4 + 4.0 * press);
                b.headPitch = 4;
                b.headYaw = 0;
                b.lean = 2 + 2 * press;
            }
            case SLAY -> { b.lean = 0; b.headYaw = mine ? 26 * Math.sin((t - c) * 0.16) : b.headYaw; }
        }
        // "You were here at the START?": they nod; "Then you are in the FRONT": they look at each other
        double nod = t >= ATSTART + 34 && t < INFRONT + 4 ? Math.sin((t - ATSTART - 34) * 0.62) * OfrendaBlocking.Cam01.window(t, ATSTART + 34, ATSTART + 38, INFRONT - 6, INFRONT + 4) : 0;
        if (t >= ATSTART - 2) {
            b.headPitch = -12 + 15 * nod;
            b.headYaw = 34 * (i % 2 == 0 ? -1 : 1) * OfrendaBlocking.Cam01.window(t, INFRONT + 30, INFRONT + 40, INFRONT + 70, INFRONT + 80);
        }
        // the front row: arms up, each when they feel like it
        if (t >= CHORUS3) {
            double up = OfrendaBlocking.Cam01.window(t, CHORUS3 + i * 9, CHORUS3 + i * 9 + 12, CHORUS3 + 60 + i * 17, CHORUS3 + 80 + i * 17) + OfrendaBlocking.Cam01.window(t, LASTHIT + i * 3, LASTHIT + 8 + i * 3, SQUEEZE - 4, SQUEEZE - 2);
            if (g != G.DON) b.handR = b.handR.lerp(v(-8, 32, 3), up);
            b.handL = b.handL.lerp(v(8, 32, 3), up * (i % 2));
        }
        if (t >= SQUEEZE - 2) {
            // the picture: turned round to it, crouched before the stage
            b.at = new Vec3(8.9 + 2.3 * i, Y + 0.05, 597.2);
            b.yaw = 180;
            b.headPitch = 4;
            b.headYaw = 0;
            b.py = 10.4;
            b.footR = v(-3, 0, 2);
            b.footL = v(3, 0, -1);
            if (g == G.ZEUS) { b.handR = v(-8, 30, 3); b.handL = v(8, 30, 3); }
        }
        return b;
    }

    static void draw(float t, List<Drawn> out) {
        float s = Math.min(t, FLASH4);
        for (G g : G.values()) if (shown(g, t)) out.add(Band.drawn("ghost:" + g, RIGS.get(g), null, body(g, s), Math.max(0.72F, Show.level(mid(g, s), s)), 0xCDE6FF, 0.66F));
    }

    static void props(float t, List<Prop> out) {
        float s = Math.min(t, FLASH4);
        if (!shown(G.DON, t)) return;
        Band.B b = body(G.DON, s);
        Vec3 h = b.handR.scale(Band.K);
        double a = Math.toRadians(-b.yaw);
        out.add(new Prop("banana", b.at.add(h.x * Math.cos(a) + h.z * Math.sin(a), h.y + 0.1, -h.x * Math.sin(a) + h.z * Math.cos(a)), b.yaw, -20F, 0F, 1.3F));
    }
}
