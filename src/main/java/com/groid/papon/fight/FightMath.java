package com.groid.papon.fight;

/**
 * The arithmetic of an even fight (Fight), no Minecraft: unit tested. The idea is Groid World's Far Pressure and Memory Duel (a transient modifier on the player's own
 * attributes, gear untouched), one step further: not a ceiling but the same number for everybody, and the same for what a blow is worth.
 */
public final class FightMath {
    private FightMath() {}

    /** An attribute's value as Minecraft works it out: (base + additions) x (1 + the multiply-bases) x every multiply-total. */
    public static double value(double base, double add, double multBase, double multTotal) {
        return (base + add) * (1 + multBase) * multTotal;
    }

    /** The MULTIPLY_TOTAL amount that turns {@code value} into {@code target}; 0 when it is there already, or when nothing times zero could get there. */
    public static double scale(double value, double target) {
        if (value == 0 || Math.abs(target - value) < 1e-9) return 0;
        return target / value - 1;
    }

    /** The ADDITION that gets {@code target} out of an attribute that is worth nothing. */
    public static double lift(double value, double target, double multBase, double multTotal) {
        double k = (1 + multBase) * multTotal;
        return value != 0 || target == 0 || Math.abs(k) < 1e-9 ? 0 : target / k;
    }

    /** One swing: a second's worth of damage shared over the swings of a second, less when it was not wound up (vanilla's curve), a little more on a jumping crit. */
    public static double swing(double perSecond, double speed, double strength, boolean crit, double critBonus) {
        double s = Math.max(0, Math.min(1, strength));
        return perSecond / Math.max(0.1, speed) * (0.2 + 0.8 * s * s) * (crit ? critBonus : 1);
    }

    /** How much of each blow counts with {@code n} of them in it: the fight is longer for more of them, but never as much longer as there are more of them. */
    public static double party(int n, double extra) {
        return 1 / (1 + Math.max(0, extra) * Math.max(0, n - 1));
    }

    /**
     * How much it is somebody's turn (the least of them is next): the seconds he has given them over whoever has had the fewest, the way to them (no more than three seconds' worth, so nobody hides at the far end),
     * what they have done to him lately (a second at most: whoever is at him is answered, never only them), and a little against staying with the one he is on.
     */
    public static double turn(double had, double least, double distance, double dealtSeconds, boolean now) {
        return had - least + Math.min(3, distance / 10) - Math.min(1, dealtSeconds / 6) + (now ? 1.5 : 0);
    }

    /** What is left of a blow of {@code damage} for somebody who has already lost {@code lately} of {@code health} in the last moment and may lose no more than {@code most} of it in one. */
    public static double fair(double damage, double lately, double health, double most) {
        return Math.max(0, Math.min(damage, health * most - lately));
    }

    /** So much a second and no more, with room for a moment's worth: what one player can do to him, and what one player can heal. */
    public static final class Bucket {
        private double level;

        public Bucket(double level) { this.level = level; }

        public void fill(double perTick, double room) { level = Math.min(room, level + perTick); }

        /** As much of {@code want} as there is. */
        public double take(double want) {
            double got = Math.max(0, Math.min(want, level));
            level -= got;
            return got;
        }

        public double level() { return level; }
    }

    /** A blow of his with {@code by} taken off it; a small one keeps 1 of what it was (it is still a hit). */
    public static double eased(double blow, double by) { return Math.max(blow - by, Math.min(blow, 1)); }
}
