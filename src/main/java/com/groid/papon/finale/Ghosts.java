package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Band.v;
import static com.groid.papon.finale.Ofrenda.*;

/**
 * The five who were there at the start (the user, 2026-12-21: "include ghosts of DonMonk141414, Hey_Zeus77, FastboiOG, st_kip", "Slay_dat_box69 too"; 2026-12-22: "Just have them in the front and
 * be like 'We missed you guys' ... and have them come on stage too"): their own skins, see-through, their names over them, on the four's rig ({@link Band}); in the front row for the
 * first chorus and again when the four talk to them, and up on the stage with them for the last. Pure functions of scene time.
 */
public final class Ghosts {
    private Ghosts() {}

    public enum G {
        DON("donmonk"), ZEUS("zeus"), FAST("fastboi"), KIP("kip"), SLAY("slay");
        final String skin;
        G(String skin) { this.skin = skin; }
    }

    private static final double Y = FinaleSet.TOP;
    private static final Map<G, Band.Rig> RIGS = new EnumMap<>(G.class);

    static {
        for (G g : G.values()) RIGS.put(g, Band.rig("player_" + g.skin, g.skin + "/", g == G.KIP || g == G.SLAY));
    }

    public static boolean shown(G g, float t) { return t >= BACK4 - 2 && t < CHICKEN4 + 2 || t >= GHOSTS4 - 2 && t < END; }

    /** Their places on the stage, between the four. */
    private static final double[] UP_X = {3.6, 6.1, 11.0, 16.3, 22.2};

    /** Where each stands, facing the stage. */
    static Vec3 spot(G g) { return new Vec3(8.5 + 2.5 * g.ordinal(), Y, 596.9 + 0.3 * (g.ordinal() % 2)); }

    public static Vec3 feet(G g, float t) { return body(g, t).at; }

    public static Vec3 mid(G g, float t) { return feet(g, t).add(0, 1.25, 0); }

    private static double r(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static Band.B body(G g, float t) {
        Band.B b = new Band.B();
        int i = g.ordinal();
        // up they go, one after the other: a crouch, a leap, down on the stage, and round to face the room
        double go = r(t, UP4 + i * 7, UP4 + i * 7 + 16), at = go * go * (3 - 2 * go), dip = OfrendaBlocking.Cam01.window(t, UP4 + i * 7 - 7, UP4 + i * 7 - 1, UP4 + i * 7, UP4 + i * 7 + 5) + OfrendaBlocking.Cam01.window(t, UP4 + i * 7 + 14, UP4 + i * 7 + 17, UP4 + i * 7 + 18, UP4 + i * 7 + 28);
        double round = OfrendaBlocking.Cam01.ramp(t, UP4 + i * 7 + 20, UP4 + i * 7 + 34);
        Vec3 stage = new Vec3(UP_X[i], Y + 2, 601.3 + 0.35 * (i % 2));
        b.at = spot(g).lerp(stage, at).add(0, 0.05 + 0.03 * Math.sin(t * 0.09 + i * 1.3) + 1.5 * 4 * go * (1 - go) * 0.5, 0);
        b.yaw = (float) (180 * round * round * (3 - 2 * round));
        b.py = 12 + 0.12 * Math.sin(t * 0.08 + i) - 2.4 * dip;
        b.lean = 1.5 + 1.2 * Math.sin(t * 0.05 + i * 2) + 12 * dip;
        b.headYaw = 8 * Math.sin(t * 0.035 + i * 1.9);
        b.headPitch = go < 1 ? -9 : 0;
        b.footR = v(-2.3, 0, 0.4 - 5 * Math.sin(Math.PI * go));
        b.footL = v(2.4, 0, -0.4 + 4 * Math.sin(Math.PI * go));
        b.handR = v(-6.6, 11.4, 1.2);
        b.handL = v(6.6, 11.4, 1.0);
        if (go > 0 && go < 1) { double u = Math.sin(Math.PI * go); b.handR = b.handR.lerp(v(-7, 26, 8), u); b.handL = b.handL.lerp(v(7, 26, 8), u); }
        // back among them: a wave, each in their own time
        double wave = OfrendaBlocking.Cam01.window(t, BACK4 + 6 + i * 6, BACK4 + 14 + i * 6, BACK4 + 58 + i * 5, BACK4 + 68 + i * 5);
        b.handR = b.handR.lerp(v(-8 + 2.6 * Math.sin(t * 0.55 + i), 31, 3), wave);
        // "We missed you guys.": they listen to whoever talks; they look at each other; they nod
        if (t >= GHOSTS4 - 2 && t < UP4 - 8) {
            double nod = Math.max(0, Math.sin((t - GHOSTS4) * 0.34 + i * 1.7)) * OfrendaBlocking.Cam01.window(t, MISSED + 20, MISSED + 30, GETUP - 6, GETUP + 4);
            Band.P who = t < MISSED + MISS_T ? Band.P.MELVIN : t < MISSED + 2 * MISS_T ? Band.P.ZERO : Band.P.BLIND;
            Vec3 to = t >= GETUP - 4 ? OfrendaBlocking.ghost(t).at() : Band.feet(who, t);
            b.headYaw = Mth.clamp(Math.toDegrees(Math.atan2(to.x - spot(g).x, to.z - spot(g).z)), -50, 50);
            b.headPitch = -14 + 9 * nod;
        }
        // up there for the last chorus: arms up, each when they feel like it
        if (t >= CHORUS3 - 6) {
            double n = (t - CHORUS3) / 34.0 + i * 0.37, up = 0.5 + 0.5 * Math.sin(n * Math.PI), sway = Math.sin(t * 0.11 + i * 1.1);
            up = Math.max(up * up * (3 - 2 * up), OfrendaBlocking.Cam01.window(t, LASTHIT + i * 3, LASTHIT + 8 + i * 3, SQUEEZE - 4, SQUEEZE - 2)) * OfrendaBlocking.Cam01.ramp(t, CHORUS3 - 6, CHORUS3 + 8);
            b.handR = b.handR.lerp(v(-8 + sway, 31, 3), up);
            b.handL = b.handL.lerp(v(8 + sway, 31, 3), i % 2 == 0 ? up : up * 0.25);
            b.px = 1.1 * sway;
            b.tip = 3 * sway;
            b.headYaw = 24 * Math.sin(t * 0.045 + i * 2.1);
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
}
