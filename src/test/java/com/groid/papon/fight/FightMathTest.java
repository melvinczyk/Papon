package com.groid.papon.fight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FightMathTest {
    private static final double E = 1e-6;

    /** Whatever somebody comes in with, up or down, they end on the number. */
    @Test
    void everybodyLandsOnTheSameNumber() {
        double[][] gear = {{20, 0, 0, 1}, {20, 4200, 1.8, 3.5}, {20, 11, 0, 0.5}, {1, 99999, 12, 40}};
        for (double[] g : gear) {
            double v = FightMath.value(g[0], g[1], g[2], g[3]);
            assertEquals(40, FightMath.value(g[0], g[1], g[2], g[3] * (1 + FightMath.scale(v, 40))), 1e-4);
        }
    }

    /** Armour off entirely: nothing to multiply, so it is added, through whatever multiplies it. */
    @Test
    void nothingIsLiftedToTheNumber() {
        double add = FightMath.lift(0, 20, 0.5, 2);
        assertEquals(20, FightMath.value(0, add, 0.5, 2), E);
        assertEquals(0, FightMath.lift(5, 20, 0, 1), E);
        assertEquals(0, FightMath.lift(0, 0, 0, 1), E);
        assertEquals(0, FightMath.value(5, 0, 0, 1 + FightMath.scale(5, 0)), E);
    }

    /** A dagger and a hammer do the same in a second; mashing a swing that is not wound up does not pay. */
    @Test
    void everyWeaponIsWorthTheSame() {
        for (double speed : new double[]{0.7, 1.0, 1.6, 2.4}) assertEquals(22, FightMath.swing(22, speed, 1, false, 1.25) * speed, E);
        assertEquals(22 * 1.25, FightMath.swing(22, 1.6, 1, true, 1.25) * 1.6, E);
        double half = FightMath.swing(22, 1.6, 0.5, false, 1.25);
        assertTrue(2 * half < FightMath.swing(22, 1.6, 1, false, 1.25), "twice as fast at half strength must do less");
    }

    /** A hundred thousand a second comes out as what everybody does, and a pause is not saved up for one great blow. */
    @Test
    void nobodyDoesMoreThanTheirShare() {
        double rate = 22 * 1.25 / 20, room = 22 * 2;
        FightMath.Bucket b = new FightMath.Bucket(room);
        double done = 0;
        for (int t = 0; t < 20 * 60; t++) {
            b.fill(rate, room);
            done += b.take(100_000);
        }
        assertEquals(22 * 1.25 * 60, done, room + 1);
        for (int t = 0; t < 20 * 600; t++) b.fill(rate, room);
        assertEquals(room, b.take(1e9), E);
        assertEquals(0, b.take(1), E);
    }

    /** More of them: each does less, together they do more. */
    @Test
    void aPartyIsQuickerButNotByAsMuch() {
        assertEquals(1, FightMath.party(1, 0.7), E);
        double before = 1;
        for (int n = 2; n <= 6; n++) {
            double all = n * FightMath.party(n, 0.7);
            assertTrue(all > before && all < n, "party of " + n + ": " + all);
            before = all;
        }
    }

    /** As it is set: two of them together do 1.33 times what one alone does, four 1.6 times. */
    @Test
    void everyExtraPlayerMakesItQuicker() {
        double extra = new FightRules().extraPlayer;
        assertEquals(1, FightMath.party(1, extra), E);
        assertEquals(4 / 3.0, 2 * FightMath.party(2, extra), E);
        assertEquals(1.6, 4 * FightMath.party(4, extra), E);
    }

    @Test
    void noComboKillsFromFull() {
        double lost = 0;
        for (double hit : new double[]{10, 12, 14, 16}) lost += FightMath.fair(hit, lost, 40, 0.7);
        assertEquals(28, lost, E);
        assertEquals(10, FightMath.fair(10, 0, 40, 0.7), E);
        assertEquals(0, FightMath.fair(10, 30, 40, 0.7), E);
    }

    /** One at his feet, one at the far end, one doing all the work: everybody gets as much of him as anybody else, and he does not stay with anybody long. */
    @Test
    void everybodyGetsTheirTurn() {
        double[] far = {3, 60, 18, 30}, dealt = {30, 0, 4, 0}, had = new double[4];
        int now = 0, switches = 0, moves = 400;
        for (int m = 0; m < moves; m++) {
            double least = java.util.Arrays.stream(had).min().orElse(0), best = 1e9;
            int next = 0;
            for (int i = 0; i < 4; i++) {
                double v = FightMath.turn(had[i], least, far[i], dealt[i], i == now);
                if (v < best) {
                    best = v;
                    next = i;
                }
            }
            if (next != now) switches++;
            now = next;
            had[now] += 2 + m % 4;
        }
        double most = java.util.Arrays.stream(had).max().orElse(0), least = java.util.Arrays.stream(had).min().orElse(0);
        assertTrue(most - least < 12, "shared out within a move or two: " + java.util.Arrays.toString(had));
        assertTrue(switches > moves * 0.6, "he moves on: " + switches);
    }

    @Test
    void everyBlowIsTwoLess() {
        assertEquals(16, FightMath.eased(18, 2), 1e-9);
        assertEquals(1, FightMath.eased(2.5, 2), 1e-9);
        assertEquals(0.5, FightMath.eased(0.5, 2), 1e-9);
        assertEquals(0, FightMath.eased(0, 2), 1e-9);
    }
}
