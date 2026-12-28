package com.groid.papon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The names in his cutscenes, each with an entrance and an exit of its own: his truck's sign, slammed on letter by letter as he roars, and dropping off again; his coliseum's, up out of
 * a line of light; his song's, set on fire; the guardian's, stone until his wings open. Lettered by tools/title_cards.py; this is only where every piece is at a moment, drawn by
 * client/TitleCards and, with no game, by tools/title_preview.py.
 */
public final class TitleCard {
    private TitleCard() {}

    /** A piece of the sheet: where on it, and where it stands in the finished card (x 0: the middle, y 0: the top). */
    public record Piece(int u, int v, int w, int h, int x, int y) {}

    public record Sheet(List<String> letters, Map<String, Piece> pieces) {}

    /**
     * A piece now: moved, sized and turned (degrees) about its middle, or its upper left corner ({@code hung}); how solid; times a colour; {@code hot}: how much light it throws on top of
     * itself, 0 to 1 and over; the part of it to be seen (left, top, right, bottom, 0 to 1); {@code glow}: only light.
     */
    public record Q(String piece, float x, float y, float size, float turn, boolean hung, float alpha, float r, float g, float b, float hot, float l, float t, float rt, float bt, boolean glow) {
        Q(String piece, float x, float y, float size, float turn, float alpha, float hot) { this(piece, x, y, size, turn, false, alpha, 1, 1, 1, hot, 0, 0, 1, 1, false); }

        Q cut(float l, float t, float rt, float bt) { return new Q(piece, x, y, size, turn, hung, alpha, r, g, b, hot, l, t, rt, bt, glow); }

        Q tint(float r, float g, float b) { return new Q(piece, x, y, size, turn, hung, alpha, r, g, b, hot, l, t, rt, bt, glow); }

        Q light() { return new Q(piece, x, y, size, turn, hung, alpha, r, g, b, hot, l, t, rt, bt, true); }

        Q hang() { return new Q(piece, x, y, size, turn, true, alpha, r, g, b, hot, l, t, rt, bt, glow); }
    }

    /** How long each is up, and how tall. */
    public static final Map<String, Integer> LENGTH = Map.of("chef", 104, "coliseo", 74, "siempre", 108, "guardian", 188);
    private static final Map<String, Integer> HEIGHT = Map.of("chef", 78, "coliseo", 54, "siempre", 56, "guardian", 92);

    public static int height(String card) { return HEIGHT.get(card); }

    /** Pixels of the window a texel of it is: whole ones, two thirds of the picture across or so. */
    public static int scale(String card, int width) { return Math.max(1, Math.round(width * (card.equals("chef") ? 0.6F : 0.7F) / 330)); }

    /** How dark the foot of the picture is behind it, 0 to 1. */
    public static float shade(String card, float t) {
        int end = LENGTH.get(card);
        return (card.equals("chef") ? 0.35F : 0.62F) * ramp(t, 0, 8) * (1 - ramp(t, end - 10, end));
    }

    private static final Map<String, Sheet> SHEETS = new HashMap<>();

    public static Sheet sheet(String card) {
        if (SHEETS.isEmpty()) {
            try (var in = new InputStreamReader(TitleCard.class.getResourceAsStream("/assets/papon/titles.json"), StandardCharsets.UTF_8)) {
                for (var e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                    JsonObject o = e.getValue().getAsJsonObject();
                    List<String> letters = new ArrayList<>();
                    o.getAsJsonArray("letters").forEach(l -> letters.add(l.getAsString()));
                    Map<String, Piece> pieces = new LinkedHashMap<>();
                    for (var p : o.getAsJsonObject("pieces").entrySet()) {
                        JsonArray a = p.getValue().getAsJsonArray();
                        pieces.put(p.getKey(), new Piece(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(), a.get(5).getAsInt()));
                    }
                    SHEETS.put(e.getKey(), new Sheet(letters, pieces));
                }
            } catch (Exception e) {
                throw new IllegalStateException("titles.json", e);
            }
        }
        return SHEETS.get(card);
    }

    /** Every piece of a card, back to front, {@code t} ticks in. */
    public static List<Q> at(String card, float t) {
        List<Q> out = new ArrayList<>();
        Sheet s = sheet(card);
        int end = LENGTH.get(card);
        if (t < 0 || t >= end) return out;
        switch (card) {
            case "chef" -> chef(out, s, t, end);
            case "coliseo" -> coliseo(out, s, t, end);
            case "siempre" -> siempre(out, s, t, end);
            default -> guardian(out, s, t, end);
        }
        return out;
    }

    private static float ramp(float t, float a, float b) { return Mth.clamp((t - a) / (b - a), 0, 1); }

    private static float out(float k) { return 1 - (1 - k) * (1 - k) * (1 - k); }

    private static float rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** A soft light, {@code size} across, with its middle at x, y. */
    private static Q light(float x, float y, float size, float alpha, float r, float g, float b) { return new Q("light", x - 16, y - 16, size / 32, 0, alpha, 0).tint(r, g, b).light(); }

    private static float middle(Piece p) { return p.x + p.w / 2F; }

    // ------------------------------------------------------------------ CHEF PAPON

    /** One letter after another, thrown at the wall; all of it rattles with his roar; and it was never screwed on properly. */
    private static void chef(List<Q> out, Sheet s, float t, int end) {
        float jolt = 0;
        int n = s.letters.size();
        for (int i = 0; i < n; i++) if (t >= hit(i)) jolt += 1.7F * (float) Math.exp(-(t - hit(i)) * 0.9);
        float rattle = jolt + 0.7F * (1 - ramp(t, 20, 30));
        Piece r = s.pieces.get("ribbon");
        float open = out(ramp(t, 14, 19)), drop = Math.max(0, t - (end - 13));
        if (open > 0) out.add(new Q("ribbon", r.x + 5 * (float) Math.sin(drop * 0.7), r.y + 0.62F * drop * drop, 1, 4F * (float) Math.sin(drop * 0.55), 1, 0.6F * (1 - ramp(t, 17, 22))).cut(0.5F - open / 2, 0, 0.5F + open / 2, 1));
        for (int i = 0; i < n; i++) {
            Piece p = s.pieces.get(s.letters.get(i));
            float h = hit(i), near = ramp(t, h - 3.2F, h), since = t - h;
            if (near <= 0) continue;
            float size = since < 0 ? Mth.lerp(near * near, 2.1F, 1) : 1 - 0.1F * (float) (Math.exp(-since * 0.7) * Math.cos(since * 1.5));
            float turn = (rnd(i, 1) - 0.5F) * 5 + (1 - near) * (rnd(i, 2) - 0.5F) * 50;
            float x = p.x + rattle * (rnd(i + (int) (t * 2) * 31, 3) - 0.5F) * 2, y = p.y + rattle * (rnd(i + (int) (t * 2) * 31, 4) - 0.5F) * 2 + 30 * (1 - near);      // (from below: never across his face)
            // one corner lets go, it swings, and it is gone
            float f = t - (end - 21 + 11 * rnd(i, 5));
            if (f > 0) {
                float swing = 26 * (float) (1 - Math.exp(-f * 0.6) * Math.cos(f * 1.3)), fall = Math.max(0, f - 4);
                out.add(new Q(p(s, i), x, y + 1.15F * fall * fall, size, turn + swing + fall * (rnd(i, 6) * 14 - 2), 1, 0).hang());
            } else out.add(new Q(p(s, i), x, y, size, turn, Math.min(1, near * 1.6F), since < 0 ? 0 : 1.1F * (float) Math.exp(-since * 0.55)));
        }
    }

    private static float hit(int i) { return 3 + 1.25F * i; }

    private static String p(Sheet s, int i) { return s.letters.get(i); }

    // ------------------------------------------------------------------ EL COLISEO PAPA

    /** A line of light opens, the letters stand up out of it from the middle, a gleam goes along them once, and it all goes back in. */
    private static void coliseo(List<Q> out, Sheet s, float t, int end) {
        Piece line = s.pieces.get("line"), sub = s.pieces.get("sub");
        float open = out(ramp(t, 0, 7)) * (1 - ramp(t, end - 5, end)), down = ramp(t, end - 11, end - 4), sweep = Mth.lerp(ramp(t, 13, 27), line.x - 30, -line.x + 30);
        out.add(light(0, line.y, 300 * open, 0.34F * open, 1, 0.72F, 0.3F));
        int n = s.letters.size();
        for (int i = 0; i < n; i++) {
            Piece p = s.pieces.get(p(s, i));
            float mid = Math.abs(i - (n - 1) / 2F), up = out(ramp(t, 3 + 0.65F * mid, 12 + 0.65F * mid)) * (1 - down * down);
            if (up <= 0) continue;
            float y = Mth.lerp(up, line.y + 1, p.y), seen = Mth.clamp((line.y + 1 - y) / p.h, 0, 1), g = (middle(p) - sweep) / 15;
            out.add(new Q(p(s, i), p.x, y, 1, 0, 1, 0.9F * (float) Math.exp(-g * g) * ramp(t, 13, 14) + 0.7F * (1 - ramp(up, 0.3F, 1))).cut(0, 0, 1, seen));
        }
        out.add(new Q("line", line.x, line.y, 1, 0, 1, 0.8F * (1 - ramp(t, 4, 14))).cut(0.5F - open / 2, 0, 0.5F + open / 2, 1));
        float in = ramp(t, 11, 17) * (1 - ramp(t, end - 12, end - 7));
        if (in > 0) out.add(new Q("sub", sub.x, sub.y - 3 * (1 - out(ramp(t, 11, 18))), 1, 0, in, 0));
    }

    // ------------------------------------------------------------------ PARA SIEMPRE

    /** On the drop of his song, and gone before he says "let's dance" (it lay over his mouth): each comes up white hot and cools; a stroke under it; and it burns away from below. */
    private static void siempre(List<Q> out, Sheet s, float t, int end) {
        int n = s.letters.size();
        float burn = ramp(t, end - 14, end - 1), whole = ramp(t, 0, 7) * (1 - ramp(t, end - 8, end));
        out.add(light(-70, 20, 210, 0.42F * whole * (0.9F + 0.1F * Mth.sin(t * 0.9F)), 1, 0.13F, 0.1F));
        out.add(light(70, 20, 210, 0.42F * whole * (0.9F + 0.1F * Mth.sin(t * 0.9F + 2)), 1, 0.13F, 0.1F));
        Piece st = s.pieces.get("stroke"), sub = s.pieces.get("sub");
        float drawn = out(ramp(t, 6, 11));
        if (drawn > 0) out.add(new Q("stroke", st.x, st.y, 1, 0, 1 - ramp(t, end - 13, end - 8), 0.9F * (1 - ramp(t, 8, 16))).cut(0, 0, drawn, 1));
        for (int i = 0; i < n; i++) {
            Piece p = s.pieces.get(p(s, i));
            float at = 0.55F * i, up = ramp(t, at, at + 4), gone = Mth.clamp(burn * 1.5F - 0.5F * rnd(i, 7), 0, 1);
            if (up <= 0 || gone >= 1) continue;
            float hot = 1.3F * (1 - ramp(t, at + 2, at + 9)) + 0.1F * (rnd(i + (int) (t * 1.5F) * 17, 8)) + 0.9F * Math.min(1, gone * 3);
            out.add(new Q(p(s, i), p.x, p.y + 5 * (1 - out(up)), 1, 0, 1, hot).cut(0, 1 - up, 1, 1 - gone));
            if (gone > 0) out.add(light(middle(p), p.y + p.h * (1 - gone), 34, 0.8F, 1, 0.5F, 0.15F));
        }
        for (int i = 0; i < 46; i++) {
            Piece p = s.pieces.get(p(s, i % n));
            boolean last = i >= 16;
            float at = last ? end - 12 + 8 * rnd(i, 9) : 1 + 0.55F * (i % n) + 8 * rnd(i, 9), age = t - at, life = 9 + 8 * rnd(i, 10);
            if (age < 0 || age > life) continue;
            float k = age / life;
            out.add(new Q("ember", p.x + p.w * rnd(i, 11) + 5 * Mth.sin(age * 0.5F + i), p.y + p.h * (last ? 0.9F - 0.6F * ramp(at, end - 12, end - 3) : 0.4F) - age * (1.4F + rnd(i, 12) * 1.6F), 1.3F - 0.7F * k, 0, 1 - k * k, 1));
        }
        float in = ramp(t, 9, 12) * (1 - ramp(t, end - 14, end - 9));
        if (in > 0) out.add(new Q("sub", sub.x, sub.y, 1, 0, in, 0.8F * (1 - ramp(t, 10, 17))));
    }

    // ------------------------------------------------------------------ PAPON, THE FINAL GUARDIAN

    /** The tick of the card his wings open on. */
    public static final int WINGS = 24;

    /** How far out from the middle, and how high, each flower of the garland lies; which of them; how big a turn it has. */
    private static final float[][] GARLAND = {{110, 80, 1}, {120, 76, 0}, {132, 80, 2}, {142, 76, 1}, {152, 79, 0}, {164, 77, 2}, {172, 82, 1}, {114, 87, 2}, {126, 86, 0}, {139, 86, 1}, {149, 88, 2}, {161, 86, 1}};
    private static final float[][] CROWN = {{0, 0, 0}, {-12, 3, 1}, {12, 3, 1}, {-20, 11, 2}, {20, 11, 2}};

    private static float spring(float k) { return k <= 0 ? 0 : k >= 1 ? 1 : 1 + 2.2F * (k - 1) * (k - 1) * (k - 1) + 1.2F * (k - 1) * (k - 1); }

    /**
     * The Day of the Dead (2026-12-28, the user: "day of the dead, marigolds, skeletons"): the moon's skull comes up in the dark with its eyes lit, his letters stand up either side of it; his wings open
     * and everything is in flower at once, a garland either way out from under it, two of his dead band up behind it, playing, the skull laughing; petals come down on it as long as it is up;
     * and it all goes back to petals.
     */
    private static void guardian(List<Q> out, Sheet s, float t, int end) {
        float since = t - WINGS, blow = since < 0 ? 0 : (float) Math.exp(-since * 0.2), stone = 1 - ramp(t, end - 12, end - 3), shake = since < 0 ? 0 : 2.2F * (float) Math.exp(-since * 0.45);
        float beat = Mth.sin(t * Mth.PI / 9.4F), leave = t - (end - 26);
        if (since >= 0) {
            out.add(light(-60, 44, 300 + 60 * (1 - blow), (0.2F + 0.6F * blow) * stone, 1, 0.55F, 0.14F));
            out.add(light(60, 44, 300 + 60 * (1 - blow), (0.2F + 0.6F * blow) * stone, 1, 0.2F, 0.5F));
        }
        // the two of them, up from behind the flowers
        for (int side = -1; side <= 1; side += 2) {
            float up = spring(ramp(since, side < 0 ? 5 : 8, side < 0 ? 14 : 17)) * (1 - ramp(leave, 2, 10) * ramp(leave, 2, 10));
            if (up <= 0) continue;
            boolean other = (int) (t / 4.7F) % 2 == 1;
            Piece p = s.pieces.get((side < 0 ? "horn" : "strings") + (other ? 1 : 0));
            float y = 84 - (p.h + 11) * up - 1.2F * Math.abs(beat);
            out.add(new Q((side < 0 ? "horn" : "strings") + (other ? 1 : 0), side * 146 - p.w / 2F, y, 1, 0, 1, 0.6F * blow).cut(0, 0, 1, Mth.clamp((84 - y) / p.h, 0, 1)));
        }
        // his name
        int n = s.letters.size();
        for (int i = 0; i < n; i++) {
            String name = p(s, i);
            Piece p = s.pieces.get(name);
            boolean skull = name.equals("skull");
            float at = skull ? 0 : 7 + 2.6F * Math.abs(i - 3), come = ramp(t, at, at + 9), day = since >= 0 ? 1 : skull ? 0.55F : 0.42F;
            if (come <= 0 || stone <= 0) continue;
            float size = 1 + 0.1F * blow + (skull ? 0.012F * beat * ramp(since, 10, 20) : 0), rock = skull ? 0 : 1.2F * ramp(since, 12, 24) * Mth.sin(t * 0.17F + i * 1.3F);
            float x = p.x + shake * (rnd(i + (int) (t * 2) * 13, 1) - 0.5F) * 2 + middle(p) * 0.1F * blow, y = p.y + shake * (rnd(i + (int) (t * 2) * 13, 2) - 0.5F) * 2 + 16 * (1 - out(come));
            float fall = Math.max(0, leave - 6 - 3 * rnd(i, 4)), solid = Math.min(1, come * 1.5F) * stone;
            y += 0.16F * fall * fall;
            if (skull) {
                Piece jaw = s.pieces.get("jaw"), eyes = s.pieces.get("eyes"), in = s.pieces.get("mouth");
                float laugh = since < 0 ? 0 : 4.5F * blow + (since > 9 && leave < 0 ? 1.6F * Math.max(0, Mth.sin(t * 1.15F)) * Math.max(0, Mth.sin(t * 0.16F)) : 0), burn = ramp(t, 6, 14) * stone;
                if (laugh > 0.4F) out.add(new Q("mouth", x + in.x - p.x, y + in.y - p.y + laugh * 0.5F, size, 0, solid, 0));
                out.add(new Q("jaw", x + jaw.x - p.x, y + jaw.y - p.y + laugh, size, 0, solid, 0.9F * blow).tint(day, day, day));
                out.add(new Q("skull", x, y, size, 0, solid, 0.9F * blow).tint(day, day, day));
                out.add(new Q("eyes", x + eyes.x - p.x, y + eyes.y - p.y, size, 0, burn, 0.5F + 0.3F * Mth.sin(t * 0.7F) + blow));
                for (int e = -1; e <= 1; e += 2) out.add(light(middle(p) + e * 9, y + 24, 30, 0.55F * burn, 0.2F, 1, 0.75F));
            } else {
                out.add(new Q(name, x, y, size, rock, solid, 0.9F * blow).tint(day, day, day));
                float paint = ramp(t, WINGS - 6 + Math.abs(i - 3), WINGS + 2 + Math.abs(i - 3));
                if (paint > 0) out.add(new Q("lit" + name, x, y, size, rock, paint * solid, 0.5F * (1 - ramp(since, 2, 14)) + 0.7F * blow));
            }
        }
        // in flower: the skull's crown, then out along the garland
        for (int i = 0; i < CROWN.length; i++) flower(out, s, CROWN[i], middle(s.pieces.get("skull")), 2, since - 1 - 1.3F * i, leave - 1.5F * i, i);
        Piece sub = s.pieces.get("sub");
        float open = out(ramp(since, 1, 10)), shut = 1 - ramp(leave, 4, 16);
        if (open > 0 && shut > 0) out.add(new Q("sub", sub.x, sub.y, 1, 0, shut, 0.9F * (1 - ramp(since, 2, 14))).cut(0.5F - open / 2, 0, 0.5F + open / 2, 1));
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < GARLAND.length; i++) {
            float[] g = GARLAND[i];
            flower(out, s, new float[]{side * g[0], g[1], g[2]}, 0, 0, since - 3 - (g[0] - 108) * 0.14F, leave - 8 * rnd(i, side + 5), i + 20 * side);
        }
        // petals: a burst of them, and then they never stop coming down
        for (int i = 0; i < 40 && since >= 0; i++) {
            float age = since - 3 * rnd(i, 3), way = (i / 40F + 0.02F * rnd(i, 4)) * Mth.TWO_PI, far = (60 + 150 * rnd(i, 5)) * out(Math.min(1, Math.max(0, age) / 26));
            if (age < 0) continue;
            float x = Mth.cos(way) * far * 1.15F + 7 * Mth.sin(age * 0.16F + i * 2), y = 22 + Mth.sin(way) * far * 0.42F + 0.013F * age * age;
            if (y < 150) petal(out, i, x, y, age, stone, blow);
        }
        for (int i = 0; i < 34 && since > 14; i++) {
            float life = 74 + 30 * rnd(i, 15), age = (since - 14 - 60 * rnd(i, 16)) % life;
            if (since - 14 < 60 * rnd(i, 16)) continue;
            petal(out, i, -178 + 356 * rnd(i, 17) + 9 * Mth.sin(age * 0.09F + i * 2.1F), -46 + age * (1.5F + 0.5F * rnd(i, 18)), age, stone * ramp(age, 0, 10), 0);
        }
        for (int i = 0; i < 48 && leave > 0; i++) {
            float age = leave - 9 * rnd(i, 21);
            if (age < 0) continue;
            float[] g = GARLAND[i % GARLAND.length];
            petal(out, i, (i % 2 == 0 ? 1 : -1) * g[0] + (rnd(i, 22) - 0.5F) * 2.4F * age, g[1] - 1.7F * rnd(i, 23) * age + 0.1F * age * age, age, 1 - ramp(age, 10, 17), 0);
        }
    }

    private static void petal(List<Q> out, int i, float x, float y, float age, float solid, float hot) {
        out.add(new Q(i % 4 == 0 ? "petal2" : "petal", x, y, 1 + 0.6F * rnd(i, 6), age * (4 + 6 * rnd(i, 7)) * (i % 2 == 0 ? 1 : -1), solid * ramp(age, 0, 2), 0.2F * hot));
    }

    /** One marigold opening ({@code since} its bud), nodding, and gone to petals ({@code leave}). */
    private static void flower(List<Q> out, Sheet s, float[] g, float dx, float dy, float since, float leave, int i) {
        if (since <= 0 || leave > 6) return;
        String name = "flor" + (int) g[2];
        Piece p = s.pieces.get(name);
        float k = ramp(since, 0, 8), size = Math.max(0.05F, spring(k)) * (1 - 0.7F * ramp(leave, 0, 6));
        out.add(new Q(name, g[0] + dx - p.w / 2F, g[1] + dy - p.h / 2F, size, (1 - k) * 80 + 5 * Mth.sin(since * 0.12F + i), 1 - ramp(leave, 2, 6), 0.7F * (1 - k)));
    }
}
