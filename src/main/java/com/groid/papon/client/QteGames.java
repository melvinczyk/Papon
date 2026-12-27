package com.groid.papon.client;

import com.groid.papon.boss.Song;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The five of them, by kind (PaponBossEntity.startQte), each dressed for its phase (QteGame.look: 1 the taco stand, 2 the potato, 3 Mexico) and harder by it:
 * <ul>
 * <li>0 La Última Cena (his cleaver), El Machacador (a masher), La Piñata (you are it): it comes at you from a side; block that side as it reaches the ring. Faster and faster, and some change their mind on the way. Two through and he has you.
 * <li>1 Last Call (hot sauce), El Tequilazo: he pours, you keep your mouth out from under it (A, D). He comes after you with the bottle, each time quicker.
 * <li>2 La Papa Suplex: your weight against his: SPACE with the needle in the gold. He is lifting you the whole time, and a slip lifts you more.
 * <li>3 ¡Orden Lista!, ¡Papas Calientes!, ¡Papel Picado!: keys come up anywhere, any key, one after the other and sometimes two: each before its ring has closed on it. A wrong one counts against you; three and he has you.
 * <li>4 El Tango del Papa: his steps come to the ring on the band's beat; three wrong and he drops you.
 * </ul>
 */
final class QteGames {
    private QteGames() {}

    @Nullable
    static QteGame of(int bossId, int kind, int seed, int songId) {
        return switch (kind) {
            case 0 -> new Chops(bossId, seed);
            case 1 -> new Pour(bossId, seed);
            case 2 -> new Weight(bossId, seed);
            case 3 -> new Keys(bossId, seed);
            case 4 -> new Tango(bossId, seed, songId);
            default -> null;
        };
    }

    /** Up, left, down, right; W A S D or the arrows. */
    private static final int[] WASD = {GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D}, ARROWS = {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT};
    private static final String[] LETTERS = {"W", "A", "S", "D"}, SIGNS = {"\u2191", "\u2190", "\u2193", "\u2192"};
    private static final int[] DX = {0, -1, 0, 1}, DY = {-1, 0, 1, 0};

    private static int way(int key) {
        for (int i = 0; i < 4; i++) if (WASD[i] == key || ARROWS[i] == key) return i;
        return -1;
    }

    // ------------------------------------------------------------------ La Última Cena

    static final class Chops extends QteGame {
        /** By phase: how near is near enough; how long before it lands a feint shows its hand; how many; the first gap and the last. */
        private static final double[] NEAR = {0, 0.14, 0.125, 0.11}, HAND = {0, 0.42, 0.38, 0.35}, FROM = {0, 0.88, 0.8, 0.74}, TO = {0, 0.52, 0.46, 0.42};
        private static final int[] MANY = {0, 8, 10, 11};
        private static final double EARLY = 0.36;
        private final double good = NEAR[Math.min(3, look)], turnAt = HAND[Math.min(3, look)];

        /** When it is on you, from where, and where it seemed to come from. */
        private record Chop(double at, double travel, int from, int seems) {}

        private final List<Chop> chops = new ArrayList<>();
        private int next, through;
        private boolean swung;
        /** The last one: which side, blocked, when. */
        private int lastWay = -1;
        private boolean lastGood;
        private double lastAt = -9;

        Chops(int bossId, int seed) {
            super(bossId, 0, seed);
            double at = 1.15;
            int was = -1;
            int n = MANY[Math.min(3, look)];
            for (int i = 0; i < n; i++) {
                double k = i / (n - 1.0);
                if (i > 0) at += Mth.lerp(k, FROM[Math.min(3, look)], TO[Math.min(3, look)]);
                int from = random.nextInt(4);
                if (from == was) from = (from + 1 + random.nextInt(3)) % 4;
                was = from;
                // (never the first two; then more and more of them, and they always have time to be seen)
                boolean feint = i > 1 && random.nextFloat() < 0.2F + 0.12F * look;
                chops.add(new Chop(at, Mth.lerp(k, 0.9, 0.66), from, feint ? (from + 1 + random.nextInt(3)) % 4 : from));
            }
        }

        @Override
        void go(double dt) {
            if (next >= chops.size()) {
                if (t > lastAt + 0.25) through();
                return;
            }
            Chop c = chops.get(next);
            if (!swung && t > c.at - 0.3) {
                swung = true;
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F + 0.05F * next, 0.7F);
            }
            if (t > c.at + good) judge(c, false);
        }

        private void judge(Chop c, boolean ok) {
            lastWay = c.from;
            lastGood = ok;
            lastAt = t;
            swung = false;
            if (ok) {
                good(next);
                sound(SoundEvents.SHIELD_BLOCK, 1.0F + 0.06F * next, 1);
            } else {
                bad(next);
                if (++through >= 2) {
                    next++;
                    lost();
                    return;
                }
            }
            next++;
        }

        @Override
        void press(int key) {
            int w = way(key);
            if (w < 0 || next >= chops.size()) return;
            Chop c = chops.get(next);
            double in = c.at - t;
            if (in > EARLY) return;                          // (nothing there yet)
            judge(c, w == c.from && Math.abs(in) <= good);
        }

        @Override
        void play() { if (next < chops.size() && t >= chops.get(next).at - 0.03) press(WASD[chops.get(next).from]); }

        @Override
        float meter() { return next / (float) chops.size(); }

        /** The cleaver's blow (0 up, 1 down), its side, your guard (which, how much). */
        @Override
        float[] act() {
            float blow = 0, side = 0;
            if (next < chops.size()) {
                Chop c = chops.get(next);
                blow = (float) Mth.clamp(1 - (c.at - t) / 0.16, 0, 1);
                side = DX[c.from];
            }
            float back = (float) Mth.clamp(1 - (t - lastAt) / 0.22, 0, 1);
            if (back > blow) {
                blow = back;
                side = lastWay < 0 ? 0 : DX[lastWay];
            }
            return new float[]{blow, side, lastWay, lastGood ? back : 0};
        }

        @Override
        void draw(GuiGraphics g, int cx, int cy, float pt) {
            you(g, cx, cy, 4.2F, hurt * 20);
            ring(g, cx, cy, 1.25F + 0.14F * kick);
            Chop c = next < chops.size() ? chops.get(next) : null;
            double in = c == null ? 9 : c.at - t;
            int shown = c == null || in > c.travel ? -1 : in > turnAt ? c.seems : c.from;
            for (int i = 0; i < 4; i++) {
                int look = t - lastAt < 0.2 && lastWay == i ? (lastGood ? RIGHT : WRONG) : shown == i ? NEXT : OFF;
                key(g, cx + DX[i] * 62, cy + DY[i] * 56, look, LETTERS[i], look == OFF ? 0.8F : 1.0F, false);
            }
            if (c != null && shown >= 0) {
                // it hangs where it seems to come from, flicks round, and comes in
                double k = 1 - in / c.travel, a = angle(c.seems), b = angle(c.from), r = Mth.lerp(k * k, 122, 40);
                double turn = c.seems == c.from ? 1 : Mth.clamp((turnAt - in) / 0.12, 0, 1);
                a += Mth.wrapDegrees((float) (b - a)) * turn;
                float x = cx + (float) (Math.cos(Math.toRadians(a)) * r), y = cy + (float) (Math.sin(Math.toRadians(a)) * r);
                float s = 1.0F + 0.35F * (float) (k * k);
                sprite(g, x, y, 144, 32, 48, 48, s, (float) a + (float) (50 * (1 - k)), 1);
                if (Math.abs(in) < good) close(g, cx, cy, 1.25F);
            }
            for (int i = 0; i < 2; i++) life(g, cx - 96 - 22 * i, cy + 58, i < 2 - through);
        }

        private static double angle(int w) { return w == 0 ? -90 : w == 1 ? 180 : w == 2 ? 90 : 0; }
    }

    // ------------------------------------------------------------------ Last Call

    static final class Pour extends QteGame {
        private static final double AIM = 0.52, DROP = 0.31, FLOW = 1.05, ROUND = AIM + DROP + FLOW, MOUTH = 0.155;
        private static final int ROUNDS = 5;
        /** Salsa, butter, tequila. */
        private static final int[] DARK = {0, 0xE0A81C22, 0xE0D69024, 0xD8D8982C, 0xE022A8B4}, LIT = {0, 0xF0F0604A, 0xF0FFE88C, 0xF0FFE6A0, 0xF0DEFFF4};
        private double x, v, bottle = 0.6, belly;
        private int round;
        private double at;
        private boolean wet, gulped;
        private int run;

        Pour(int bossId, int seed) { super(bossId, 1, seed); }

        private boolean flowing() { return at >= AIM + DROP; }

        @Override
        void go(double dt) {
            if (t < 0.6) return;
            at += dt;
            int way = (held(GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_RIGHT) ? 1 : 0) - (held(GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_LEFT) ? 1 : 0);
            v += Mth.clamp(way * 1.7 - v, -11 * dt, 11 * dt);
            x += v * dt;
            if (Math.abs(x) > 1) {
                x = Math.signum(x);
                v = 0;
            }
            // over you; there he tips it; then after you with it, slower than you are
            double want = x + v * 0.12;
            if (at < AIM) bottle += Mth.clamp(want - bottle, -2.6 * dt, 2.6 * dt);
            else if (flowing()) bottle += Mth.clamp(x - bottle, -(0.76 + 0.06 * look + 0.11 * round) * dt, (0.76 + 0.06 * look + 0.11 * round) * dt);
            wet = flowing() && Math.abs(x - bottle) < MOUTH;
            if (wet) {
                belly += 0.72 * dt;
                hurt = Math.max(hurt, 0.35F);
                if (!gulped) {
                    gulped = true;
                    sound(SoundEvents.GENERIC_DRINK, 0.8F, 0.8F);
                }
            } else gulped = false;
            if (belly >= 1) {
                bad(round);
                lost();
                return;
            }
            if (at < ROUND) return;
            at = 0;
            good(round);
            if (++round >= ROUNDS) through();
        }

        private boolean held(int a, int b) { return down.contains(a) || down.contains(b); }

        @Override
        void press(int key) {}

        @Override
        void play() {
            down.clear();
            double off = x - bottle;
            // to the middle while he looks for you; then away from it, and back across under it with a wall behind
            if (at < AIM) run = Math.abs(x) < 0.2 ? 0 : x > 0 ? -1 : 1;
            else {
                if (run == 0 || at < AIM + 0.06) run = off >= 0 && x < 0.6 || x < -0.6 ? 1 : -1;
                if (Math.abs(x) > 0.9 && Math.abs(off) < 0.42) run = x > 0 ? -1 : 1;
            }
            if (run != 0) down.add(run > 0 ? GLFW.GLFW_KEY_D : GLFW.GLFW_KEY_A);
        }

        @Override
        float meter() { return Mth.clamp((round + (float) (at / ROUND)) / ROUNDS, 0, 1); }

        /** How far he has tipped it, where he has it, where you are, wet. */
        @Override
        float[] act() { return new float[]{(float) Mth.clamp((at - AIM) / DROP, 0, 1), (float) bottle, (float) x, wet ? 1 : 0}; }

        @Override
        void draw(GuiGraphics g, int cx, int cy, float pt) {
            int wide = 96, top = cy - 52, mouth = cy + 26;
            float bx = cx + (float) bottle * wide, yx = cx + (float) x * wide;
            float tip = (float) Mth.clamp((at - AIM) / DROP, 0, 1);
            // where it is going to come down
            if (tip > 0 && !flowing()) g.fill((int) bx - 1, top + 22, (int) bx + 1, mouth, LIT[look] & 0x70FFFFFF);
            if (flowing()) {
                int end = wet ? mouth : mouth + 34;
                for (int y = top + 22; y < end; y += 3) {
                    float w = 6 + 1.8F * Mth.sin((float) (y * 0.35 - t * 26));
                    g.fill((int) (bx - w), y, (int) (bx + w), y + 3, DARK[look]);
                    g.fill((int) (bx - w * 0.5F), y, (int) (bx + w * 0.2F), y + 3, LIT[look]);
                }
                for (int i = 0; i < 7; i++) {
                    int px = (int) (bx + (random.nextFloat() - 0.5F) * 38), py = end - random.nextInt(9);
                    g.fill(px, py, px + 2, py + 2, LIT[look]);
                }
            }
            you(g, yx, mouth + 12, 3.8F, (float) v * 14 + (wet ? 10 * Mth.sin((float) t * 30) : 0));
            sprite(g, bx, top, 192, 32, 48, 48, 1.15F, 25 + 155 * tip, 1);
            key(g, cx - wide - 38, mouth + 12, v < -0.1 ? NEXT : REST, "A", 1.15F, false);
            key(g, cx + wide + 38, mouth + 12, v > 0.1 ? NEXT : REST, "D", 1.15F, false);
            // how much of it is in you
            bar(g, cx, mouth + 50, (float) belly, 0.8F, belly > 0.7);
            for (int i = 0; i < ROUNDS; i++) life(g, cx + (i - (ROUNDS - 1) / 2F) * 22, cy - 92, i >= round);
        }
    }

    // ------------------------------------------------------------------ La Papa Suplex

    static final class Weight extends QteGame {
        private static final double[] SPEED = {1.0, 1.25, 1.45, 1.6, 1.75}, WIDTH = {0.23, 0.2, 0.18, 0.165, 0.155};
        private static final int LOCKS = SPEED.length;
        private double lift, phase, zone;
        private int locks;
        private double hold;

        Weight(int bossId, int seed) {
            super(bossId, 2, seed);
            zone = 0.35 + random.nextDouble() * 0.45;
        }

        /** 0..1 along the bar. */
        private double needle() {
            double p = phase % 2;
            return p < 1 ? p : 2 - p;
        }

        /** (the last two will not stand still) */
        private double gold() { return locks >= 3 ? zone + 0.1 * Math.sin(t * 2.4) : zone; }

        @Override
        void go(double dt) {
            if (t < 0.5) return;
            lift += dt / 8.0;
            if (t > hold && locks < LOCKS) phase += SPEED[locks] * dt;
            if (lift >= 1) lost();
        }

        @Override
        void press(int key) {
            if (key != GLFW.GLFW_KEY_SPACE || locks >= LOCKS || t < hold || t < 0.5) return;
            hold = t + 0.16;
            if (Math.abs(needle() - gold()) <= WIDTH[locks] / 2) {
                good(locks);
                sound(SoundEvents.ANVIL_PLACE, 1.0F + 0.15F * locks, 0.6F);
                lift = Math.max(0, lift - 0.1);
                if (++locks >= LOCKS) {
                    through();
                    return;
                }
                double n = needle();
                do { zone = 0.16 + random.nextDouble() * 0.68; } while (Math.abs(zone - n) < 0.25);
            } else {
                hurt = 1;
                lift += 0.17;
                sound(SoundEvents.LEASH_KNOT_BREAK, 0.6F, 1);
            }
        }

        @Override
        void play() { if (locks < LOCKS && Math.abs(needle() - gold()) < 0.05) press(GLFW.GLFW_KEY_SPACE); }

        @Override
        float meter() { return locks / (float) LOCKS; }

        /** How high he has you, how you pull him down. */
        @Override
        float[] act() { return new float[]{(float) lift, kick}; }

        @Override
        void draw(GuiGraphics g, int cx, int cy, float pt) {
            // (as wide as the bar of his own life: this one is all in the needle)
            bar(g, cx, cy - 6, 0, 1.15F, false);
            float half = 102 * 1.15F, mid = cx + 0F;
            int z = (int) (mid - half + 2 * half * gold()), hw = (int) (half * WIDTH[Math.min(LOCKS - 1, locks)]);
            boolean in = Math.abs(needle() - gold()) <= WIDTH[Math.min(LOCKS - 1, locks)] / 2;
            g.fill(z - hw, cy - 12, z + hw, cy, 0xFFE8A92C);
            g.fill(z - hw, cy - 12, z + hw, cy - 8, 0xFFFFE27A);
            g.fill(z - hw, cy - 2, z + hw, cy, 0xFFB46C1C);
            sprite(g, (float) (mid - half + 2 * half * needle()), cy - 6, 154, 0, 9, 24, t < hold ? 2.1F : 1.7F, hurt > 0.3F ? 24 * Mth.sin((float) t * 40) : 0, 1);
            key(g, cx, cy + 36, kick > 0.3 ? RIGHT : hurt > 0.3 ? WRONG : in ? NEXT : REST, "SPACE", kick > 0.3 ? 1.05F : 1.2F, true);
            for (int i = 0; i < LOCKS; i++) life(g, cx + (i - (LOCKS - 1) / 2F) * 22, cy + 64, i < locks);
            // up you go
            int x = cx + 156, y0 = cy + 62, y1 = cy - 72;
            g.fill(x - 4, y1 - 2, x + 4, y0 + 2, 0xD0241410);
            int top = (int) Mth.lerp(Mth.clamp((float) lift, 0, 1), y0, y1);
            g.fill(x - 2, top, x + 2, y0, lift > 0.7 ? 0xFFE0482E : 0xFFE0A030);
            you(g, x, top, 3F, (float) (180 * Mth.clamp(lift, 0, 1)));
        }
    }

    // ------------------------------------------------------------------ ¡Orden Lista!

    static final class Keys extends QteGame {
        /** By phase: how many; how long each stays up, the first and the last; how many times two come up together. */
        private static final int[] MANY = {0, 10, 12, 14, 16}, PAIRS = {0, 1, 3, 4, 5};
        private static final double[] FROM = {0, 1.05, 1.0, 0.95, 0.9}, TO = {0, 0.78, 0.7, 0.64, 0.6};
        /** Phase one: round the hand that is on W A S D already. Then the whole keyboard. */
        private static final String NEAR = "QWERASDFZXC", ALL = "QWERTYUIOPASDFGHJKLZXCVBNM";
        private static final int WRONG_ONES = 3;
        private static final double PAIR = 0.4;

        /** A key: when it came up, how long it stays, where. */
        private record Up(char key, double from, double stays, int x, int y) {}

        /** What became of one: when, where, whether it was hit. */
        private record Gone(char key, double at, int x, int y, boolean hit) {}

        private final List<Up> up = new ArrayList<>();
        private final List<Gone> gone = new ArrayList<>();
        private final int many = MANY[look];
        private final java.util.Set<Integer> pairs = new java.util.HashSet<>();
        private int shown, hits, missed;
        private double nextAt = 0.5;

        Keys(int bossId, int seed) {
            super(bossId, 3, seed);
            while (pairs.size() < PAIRS[look]) pairs.add(3 + random.nextInt(many - 4));
        }

        @Override
        void go(double dt) {
            for (int i = up.size() - 1; i >= 0; i--) {
                Up k = up.get(i);
                if (t < k.from + k.stays) continue;
                up.remove(i);
                gone.add(new Gone(k.key, t, k.x, k.y, false));
                if (miss()) return;
            }
            gone.removeIf(k -> t - k.at > 0.3);
            if (!up.isEmpty()) return;
            if (shown >= many) {
                through();
                return;
            }
            if (nextAt < 0) nextAt = t + 0.12;
            if (t < nextAt) return;
            nextAt = -1;
            boolean two = pairs.contains(shown) && shown + 1 < many;
            put(two ? PAIR : 0);
            if (two) put(PAIR);
        }

        private void put(double more) {
            double stays = Mth.lerp(shown / (many - 1.0), FROM[look], TO[look]) + more;
            String of = look == 1 ? NEAR : ALL;
            char key;
            do key = of.charAt(random.nextInt(of.length())); while (busy(key));
            int x, y, tries = 0;
            do {
                x = random.nextInt(231) - 115;
                y = random.nextInt(91) - 50;
            } while (tries++ < 40 && close(x, y));
            up.add(new Up(key, t, stays, x, y));
            shown++;
            sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.2F, 0.7F);
        }

        /** Up now, or the one just gone. */
        private boolean busy(char key) {
            for (Up k : up) if (k.key == key) return true;
            for (Gone k : gone) if (k.key == key) return true;
            return false;
        }

        private boolean close(int x, int y) {
            for (Up k : up) if (Math.hypot(k.x - x, k.y - y) < 74) return true;
            for (Gone k : gone) if (Math.hypot(k.x - x, k.y - y) < 60) return true;
            return false;
        }

        private boolean miss() {
            bad(++missed);
            sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 1);
            if (missed < WRONG_ONES) return false;
            lost();
            return true;
        }

        @Override
        void press(int key) {
            if (up.isEmpty() || key < GLFW.GLFW_KEY_A || key > GLFW.GLFW_KEY_Z) return;
            for (Up k : up) {
                if (k.key != key) continue;
                up.remove(k);
                gone.add(new Gone(k.key, t, k.x, k.y, true));
                good(++hits);
                sound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F + 0.8F * hits / many, 0.9F);
                return;
            }
            miss();
        }

        @Override
        void play() {
            for (Up k : new ArrayList<>(up)) {
                if (t < k.from + 0.42) continue;
                press(k.key);
                return;
            }
        }

        @Override
        float meter() { return hits / (float) many; }

        /** He bears down on you as they go by; every one you hit jerks him. */
        @Override
        float[] act() { return new float[]{Mth.clamp(missed / (float) WRONG_ONES + (up.isEmpty() ? 0 : 0.3F * (float) ((t - up.get(0).from) / up.get(0).stays)), 0, 1), kick}; }

        @Override
        void draw(GuiGraphics g, int cx, int cy, float pt) {
            for (Gone k : gone) {
                float a = (float) ((t - k.at) / 0.3);
                key(g, cx + k.x, cy + k.y + (k.hit ? -14 * a : 26 * a * a), k.hit ? RIGHT : WRONG, String.valueOf(k.key), k.hit ? 1.9F * (1 - a * a) + 0.01F : 1.6F * (1 - 0.6F * a), false);
            }
            for (Up k : up) {
                float in = (float) Mth.clamp((t - k.from) / 0.08, 0, 1), left = (float) Mth.clamp(1 - (t - k.from) / k.stays, 0, 1);
                boolean late = left < 0.3F;
                ring(g, cx + k.x, cy + k.y, 0.88F * in);
                close(g, cx + k.x, cy + k.y, 0.88F + 1.3F * left);
                key(g, cx + k.x, cy + k.y, late && (int) (t * 16) % 2 == 0 ? WRONG : NEXT, String.valueOf(k.key), 1.65F + 0.5F * (1 - in), false);
            }
            bar(g, cx, cy + 82, hits / (float) many, 0.8F, false);
            for (int i = 0; i < WRONG_ONES; i++) life(g, cx + (i - (WRONG_ONES - 1) / 2F) * 22, cy - 92, i < WRONG_ONES - missed);
        }
    }

    // ------------------------------------------------------------------ El Tango del Papa

    static final class Tango extends QteGame {
        private static final double GOOD = 0.12, PERFECT = 0.055, COMING = 1.3;
        private static final int BEATS = 13, WRONG_ONES = 3;

        private record Step(double at, int way) {}

        private final int songId;
        private final List<Step> steps = new ArrayList<>();
        private int next, missed, inRow;
        private int stepWay = -1;
        private double stepAt = -9, judgedAt = -9;
        private String judged = "";
        private double beat = 0.5;

        Tango(int bossId, int seed, int songId) {
            super(bossId, 4, seed);
            this.songId = songId;
        }

        /** On the beats of what the band is playing, from where it is now; the half beats between them later on. */
        private void chart() {
            Song song = Song.get(songId);
            double at = SongPlayer.isActive() ? SongPlayer.songTime(0) : Double.NaN;
            List<Double> beats = new ArrayList<>();
            if (song != null && !Double.isNaN(at)) for (double b : song.beats) if (b - at > 1.1 && beats.size() < BEATS + 1) beats.add(b - at + t);
            if (beats.size() < BEATS + 1) {
                beats.clear();
                for (int i = 0; i <= BEATS; i++) beats.add(t + 1.2 + i * 0.5);
            }
            beat = (beats.get(BEATS) - beats.get(0)) / BEATS;
            int was = -1;
            for (int i = 0; i < BEATS; i++) {
                was = other(was);
                steps.add(new Step(beats.get(i), was));
                // (quick, quick)
                if (beat > 0.4 && (i == 3 || i == 5 || i == 6 || i > 7 && i < 12)) steps.add(new Step((beats.get(i) + beats.get(i + 1)) / 2, was = other(was)));
            }
        }

        private int other(int was) {
            int w = random.nextInt(4);
            return w == was ? (w + 1 + random.nextInt(3)) % 4 : w;
        }

        @Override
        void go(double dt) {
            if (steps.isEmpty()) chart();
            if (next >= steps.size()) {
                if (t > stepAt + 0.3) through();
                return;
            }
            if (t > steps.get(next).at + GOOD) judge(false, 9);
        }

        private void judge(boolean ok, double off) {
            if (ok) {
                inRow++;
                good(next);
                judged = off <= PERFECT ? "perfect" : "good";
                sound(SoundEvents.NOTE_BLOCK_SNARE.get(), 1.2F, 0.7F);
                stepWay = steps.get(next).way;
            } else {
                missed++;
                inRow = 0;
                bad(next);
                judged = "miss";
                stepWay = -1;
            }
            stepAt = judgedAt = t;
            next++;
            if (missed >= WRONG_ONES) lost();
        }

        @Override
        void press(int key) {
            int w = way(key);
            if (w < 0 || next >= steps.size()) return;
            double off = Math.abs(steps.get(next).at - t);
            if (off > 0.24) return;
            judge(w == steps.get(next).way && off <= GOOD, off);
        }

        @Override
        void play() { if (next < steps.size() && t >= steps.get(next).at - 0.02) press(ARROWS[steps.get(next).way]); }

        @Override
        float meter() { return steps.isEmpty() ? 0 : next / (float) steps.size(); }

        /** The step you are both on (which, how far through it), and the beat. */
        @Override
        float[] act() { return new float[]{stepWay, (float) Mth.clamp((t - stepAt) / 0.36, 0, 1), beat <= 0 || steps.isEmpty() ? 0 : (float) (((t - steps.get(0).at) / beat % 1 + 1) % 1)}; }

        @Override
        void draw(GuiGraphics g, int cx, int cy, float pt) {
            int left = cx - 104, right = cx + 136;
            bar(g, cx + 14, cy, 0, 1.25F, false);
            float pulse = steps.isEmpty() ? 0 : (float) Math.pow(1 - act()[2], 3);
            ring(g, left, cy, 0.85F + 0.08F * pulse + 0.12F * kick);
            for (int i = steps.size() - 1; i >= next; i--) {
                double in = steps.get(i).at - t;
                if (in > COMING) continue;
                key(g, left + (float) (in / COMING * (right - left)), cy, i == next ? NEXT : REST, SIGNS[steps.get(i).way], i == next ? 1.35F : 1.15F, false);
            }
            if (t - judgedAt < 0.35) {
                int c = judged.equals("miss") ? 0xFFFF6A4A : judged.equals("perfect") ? 0xFFFFE27A : 0xFF9CF07A;
                text(g, net.minecraft.network.chat.Component.translatable("qte.papon.tango." + judged), left, cy - 44, 1.4F + 0.5F * kick, c);
            }
            if (inRow >= 4) text(g, net.minecraft.network.chat.Component.literal("x" + inRow), left, cy + 42, 1.3F + 0.4F * kick, 0xFFFFD27A);
            for (int i = 0; i < WRONG_ONES; i++) life(g, cx - 8 + 24 * i, cy + 44, i < WRONG_ONES - missed);
        }
    }
}
