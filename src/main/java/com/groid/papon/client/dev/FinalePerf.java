package com.groid.papon.client.dev;

import com.groid.papon.PaponMod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the finale costs a player's machine (-Pautoshot=finaleperf:FROM-TO,FROM-TO..., AutoShot): every frame's time and what of it went on what, a line of the log per stretch, and
 * every frame that took long enough to be seen as a freeze. Does nothing the rest of the time.
 */
public final class FinalePerf {
    private FinalePerf() {}

    /** Being measured (set by AutoShot). */
    public static boolean on;
    /** A frame longer than this is a freeze, milliseconds. */
    private static final double FREEZE = 50;
    private static final Map<String, long[]> PARTS = new HashMap<>(), ALL = new HashMap<>();
    private static final List<Float> FRAMES = new ArrayList<>();
    private static long last;
    private static String where = "";

    /** The clock before a part of the frame; {@link #part} after it. */
    public static long now() { return on ? System.nanoTime() : 0; }

    public static void part(String name, long since) { if (on) PARTS.computeIfAbsent(name, k -> new long[1])[0] += System.nanoTime() - since; }

    /** Every take's frames: all their time, how many, the longest. */
    private static final Map<String, float[]> TAKES = new java.util.LinkedHashMap<>();
    private static long[] collected = {0, 0};

    /** The collector's time so far, milliseconds, and what this thread has made, bytes. */
    private static long[] memory() {
        long ms = 0;
        for (var g : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) ms += Math.max(0, g.getCollectionTime());
        return new long[]{ms, java.lang.management.ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean t ? t.getThreadAllocatedBytes(Thread.currentThread().getId()) : 0};
    }

    private static final Map<String, long[]> WHO = new HashMap<>();

    /** Which bodies it went on, by kind. */
    public static void who(String id, long since) { if (on) WHO.computeIfAbsent(id, k -> new long[1])[0] += System.nanoTime() - since; }

    /** A frame begins. */
    public static void frame(String at) {
        if (!on) return;
        long now = System.nanoTime();
        if (last == 0) collected = memory();
        if (last != 0) {
            float ms = (now - last) / 1e6F;
            FRAMES.add(ms);
            float[] take = TAKES.computeIfAbsent(where.substring(0, where.indexOf(' ')), k -> new float[3]);
            take[0] += ms;
            take[1]++;
            take[2] = Math.max(take[2], ms);
            if (ms > FREEZE) PaponMod.LOG.info("[perf] freeze {} ms at {}: {}", Math.round(ms), where, top(PARTS, 1, 5));
            PARTS.forEach((k, v) -> ALL.computeIfAbsent(k, n -> new long[1])[0] += v[0]);
        }
        PARTS.clear();
        last = now;
        where = at;
    }

    private static String top(Map<String, long[]> m, int over, int most) {
        StringBuilder b = new StringBuilder();
        m.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue()[0], x.getValue()[0])).limit(most).forEach(e -> b.append(e.getKey()).append(' ').append(String.format(java.util.Locale.ROOT, "%.2f", e.getValue()[0] / 1e6 / over)).append(", "));
        return b.toString();
    }

    /** The end of a stretch: what it came to. */
    public static void report(String name) {
        if (FRAMES.isEmpty()) return;
        List<Float> f = new ArrayList<>(FRAMES);
        f.sort(null);
        double sum = 0;
        for (float v : f) sum += v;
        int n = f.size();
        PaponMod.LOG.info(String.format(java.util.Locale.ROOT, "[perf] %s: %d frames, mean %.1f ms (%.0f fps), 95%% %.1f, 99%% %.1f, worst %.0f ms, freezes %d | %s", name, n, sum / n, 1000 * n / sum, f.get(n * 95 / 100), f.get(n * 99 / 100), f.get(n - 1),
                f.stream().filter(v -> v > FREEZE).count(), top(ALL, n, 24)));
        PaponMod.LOG.info("[perf] {} bodies: {}", name, top(WHO, n, 16));
        long[] m = memory();
        PaponMod.LOG.info(String.format(java.util.Locale.ROOT, "[perf] %s memory: %.1f MB a frame, %d ms collecting", name, (m[1] - collected[1]) / 1e6 / n, m[0] - collected[0]));
        TAKES.entrySet().stream().sorted((x, y) -> Float.compare(y.getValue()[0] / y.getValue()[1], x.getValue()[0] / x.getValue()[1])).limit(40)
                .forEach(e -> PaponMod.LOG.info(String.format(java.util.Locale.ROOT, "[perf] take %-14s %5.1f ms (%3.0f fps), worst %.0f", e.getKey(), e.getValue()[0] / e.getValue()[1], 1000 * e.getValue()[1] / e.getValue()[0], e.getValue()[2])));
        TAKES.clear();
        WHO.clear();
        FRAMES.clear();
        ALL.clear();
        PARTS.clear();
        last = 0;
    }
}
