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
 * be like 'We missed you guys' ... and have them come on stage too"; later: "walk into the bar right before the song", and on the stage all night): their own skins, see-through, their names over
 * them, on the four's rig ({@link Band}). In through the doors (BACK4), up through the middle of the room, up onto the stage (UP4), and there they stay. Pure functions of scene time.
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

    public static boolean shown(G g, float t) { return t >= BACK4 - 2 && t < END; }

    /** Their places on the stage: at its two sides and behind the four, out of the way of whoever is playing. */
    private static final double[][] UP_AT = {{-0.4, 604.2}, {10.1, 605.7}, {17.0, 605.6}, {22.7, 603.8}, {24.5, 602.4}};
    /** In the picture: at the back, all five on the Hydra, waving over everybody (the user: not "the main focus" of it). */
    private static final double[][] PIC = {{4.2, 607.2}, {5.0, 606.7}, {5.8, 607.2}, {6.6, 606.7}, {7.4, 607.2}};
    /** In at the doors together until {@link #CUT5}; then up to the stage. */
    public static final int CUT5 = BACK4 + 42;

    /** Where each stands, facing the stage. */
    static Vec3 spot(G g) { return new Vec3(8.5 + 2.5 * g.ordinal(), Y, 596.9 + 0.3 * (g.ordinal() % 2)); }

    /** On their way through the room: a loose bunch, no two in step. */
    private static Vec3 way(G g, float t) {
        int i = g.ordinal();
        double side = (i - 2) * 0.95, back = new double[]{0.9, 0, -0.7, 0.2, 1.3}[i];
        if (t < CUT5) return new Vec3(13.6 + side * 0.8, Y, 564.6 - back + 0.17 * Math.max(0, t - BACK4 - 4));
        double u = r(t, CUT5, BACK4 + WALK5), e = u < 0.75 ? u * 1.14 : 0.855 + 0.145 * (1 - Math.pow(1 - (u - 0.75) / 0.25, 2));
        return new Vec3(13.6 + side, Y, 583.0 - back).lerp(spot(g), e);
    }

    public static Vec3 feet(G g, float t) { return body(g, t).at; }

    public static Vec3 mid(G g, float t) { return feet(g, t).add(0, 1.25, 0); }

    private static double r(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static Band.B body(G g, float t) {
        Band.B b = new Band.B();
        int i = g.ordinal();
        // up they go, one after the other: a crouch, a leap, down on the stage, and round to face the room
        double go = r(t, UP4 + i * 7, UP4 + i * 7 + 16), at = go * go * (3 - 2 * go), dip = OfrendaBlocking.Cam01.window(t, UP4 + i * 7 - 7, UP4 + i * 7 - 1, UP4 + i * 7, UP4 + i * 7 + 5) + OfrendaBlocking.Cam01.window(t, UP4 + i * 7 + 14, UP4 + i * 7 + 17, UP4 + i * 7 + 18, UP4 + i * 7 + 28);
        double round = OfrendaBlocking.Cam01.ramp(t, UP4 + i * 7 + 20, UP4 + i * 7 + 34);
        Vec3 stage = new Vec3(UP_AT[i][0], Y + 2, UP_AT[i][1]);
        Vec3 way = way(g, t);
        b.at = way.lerp(stage, at).add(0, 0.05 + 0.03 * Math.sin(t * 0.09 + i * 1.3) + 1.5 * 4 * go * (1 - go) * 0.5, 0);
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
        // in through the room: walking, looking about at who else is here
        float a0 = t >= CUT5 ? Math.max(CUT5, t - 1) : t - 1, a1 = t < CUT5 ? Math.min(CUT5 - 0.01F, t + 1) : t + 1;
        double pace = Math.min(1, way(g, a1).distanceTo(way(g, a0)) / (a1 - a0) / 0.15);
        if (pace > 0.03 && go <= 0) {
            double a = t * 0.42 + i * 1.7;
            b.footR = b.footR.add(0, 2.4 * pace * Math.max(0, Math.sin(a)), 4.4 * pace * Math.cos(a));
            b.footL = b.footL.add(0, 2.4 * pace * Math.max(0, -Math.sin(a)), -4.4 * pace * Math.cos(a));
            b.handR = b.handR.add(0, 0, -3.6 * pace * Math.cos(a));
            b.handL = b.handL.add(0, 0, 3.6 * pace * Math.cos(a));
            b.py -= 0.5 * pace * Math.abs(Math.sin(a));
            b.headYaw = 26 * Math.sin(t * 0.06 + i * 1.9);
        }
        // a wave, each in their own time
        double wave = OfrendaBlocking.Cam01.window(t, CUT5 + 6 + i * 6, CUT5 + 14 + i * 6, CUT5 + 40 + i * 4, CUT5 + 50 + i * 4) * (i % 2 == 0 ? 1 : 0);
        b.handR = b.handR.lerp(v(-8 + 2.6 * Math.sin(t * 0.55 + i), 31, 3), wave);
        // him at the stage's edge: up at him, and at the hand held down
        double up5 = OfrendaBlocking.Cam01.window(t, GETUP - 4, GETUP + 8, UP4 + i * 7, UP4 + i * 7 + 10);
        if (up5 > 0) {
            Vec3 to = OfrendaBlocking.ghost(t).at();
            b.headYaw = Mth.lerp(up5, b.headYaw, Mth.clamp(Math.toDegrees(Math.atan2(to.x - b.at.x, to.z - b.at.z)), -50, 50));
            b.headPitch = Mth.lerp(up5, b.headPitch, -14);
        }
        // the whole song up there, each their own way: swaying, an arm up when they feel like it, watching whoever is playing hardest
        if (t >= SONG - 20) {
            double in = r(t, SONG - 20, SONG + 20), n = (t - SONG) / (58.0 + 9 * i) + i * 0.37, arm = 0.5 + 0.5 * Math.sin(n * Math.PI), sway = Math.sin(t * 0.075 + i * 1.1), hard = Band.heat(Show.sec(t));
            arm = Math.max(arm * arm * (3 - 2 * arm) * Mth.clamp(hard * 1.6 - 0.35, 0, 1), OfrendaBlocking.Cam01.window(t, LASTHIT + i * 3, LASTHIT + 8 + i * 3, SQUEEZE - 4, SQUEEZE - 2)) * in;
            b.handR = b.handR.lerp(v(-8 + sway, 31, 3), arm);
            b.handL = b.handL.lerp(v(8 + sway, 31, 3), i % 2 == 0 ? arm : arm * 0.25);
            b.px = 1.1 * sway * in;
            b.tip = 3 * sway * in;
            b.headYaw = Mth.lerp(in, b.headYaw, 34 * Math.sin(t * 0.031 + i * 2.1) + (stage.x < 13.5 ? -22 : 22));
        }
        if (t >= LENS) {
            // the picture: in from either side, in front of everybody but the four
            double u = OfrendaBlocking.Cam01.ramp(t, LENS + 1 + i * 2, LENS + 17 + i * 2), e = u * u * (3 - 2 * u);
            boolean knee = false;
            b = new Band.B();
            b.at = new Vec3(PIC[i][0] + Math.signum(PIC[i][0] - 13.5) * 2.2 * (1 - e), Y + 5.5, PIC[i][1]);
            b.yaw = 180;
            b.py = knee ? 6.6 : 12;
            b.footR = knee ? v(-3, 0.4, -5.5) : v(-3, 0, 1);
            b.footL = knee ? v(3.2, 0, 3.5) : v(3, 0, -1);
            b.handR = v(-6.6, 11.4, 1.2).lerp(new Vec3[]{v(-9, 31, 3), v(-9, 33, 2), v(-5, 14, 5), v(-7, 24, 7), v(-9, 24, 4)}[i], e);
            b.handL = v(6.6, 11.4, 1.0).lerp(new Vec3[]{v(6, 14, 4), v(9, 33, 2), v(9, 32, 3), v(9, 31, 3), v(9, 24, 4)}[i], e);
            b.tip = new double[]{-5, 0, 0, 5, 0}[i] * e;
            b.headRoll = new double[]{-6, 0, 5, 7, 0}[i] * e;
        }
        return b;
    }

    static void draw(float t, List<Drawn> out) {
        for (G g : G.values()) if (shown(g, t)) out.add(Band.drawn("ghost:" + g, RIGS.get(g), null, body(g, t), Math.max(0.72F, Show.level(mid(g, t), t)), 0xCDE6FF, 0.66F));
    }
}
