package com.groid.papon.finale;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * The show's song as numbers (song/impression.json, tools/gen_show_song.py: every drum hit, strum, bass note, horn note and mouth shape
 * read out of the recording), so that everyone on the stage plays what is heard. Times are seconds into the record.
 */
public final class Beat {
    private Beat() {}

    /** Where the power goes: the record is in two files, cut here. */
    public static final double SPLIT, LENGTH;
    private static final double[] BEATS;
    private static final int PHASE;
    /** Onsets: times and strengths (and the bass's notes). */
    public static final double[] KICK, SNARE, HAT, CRASH, STRUM, BASS, HORN;
    private static final double[] MOUTH_AT, NOTE;
    private static final char[] MOUTH;
    private static final float[] VOICE, HORNS, GUITAR;
    private static final double RATE;

    static {
        try (var in = Beat.class.getResourceAsStream("/assets/papon/song/impression.json")) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            SPLIT = o.get("split").getAsDouble();
            LENGTH = o.get("length").getAsDouble();
            PHASE = o.get("phase").getAsInt();
            RATE = o.get("rate").getAsDouble();
            BEATS = plain(o.getAsJsonArray("beats"));
            KICK = column(o, "kick", 0);
            SNARE = column(o, "snare", 0);
            HAT = column(o, "hat", 0);
            CRASH = column(o, "crash", 0);
            STRUM = column(o, "strum", 0);
            BASS = column(o, "bass", 0);
            NOTE = column(o, "bass", 2);
            HORN = column(o, "horn", 0);
            MOUTH_AT = column(o, "mouth", 0);
            JsonArray m = o.getAsJsonArray("mouth");
            MOUTH = new char[m.size()];
            for (int i = 0; i < MOUTH.length; i++) MOUTH[i] = m.get(i).getAsJsonArray().get(1).getAsString().charAt(0);
            VOICE = floats(o.getAsJsonArray("voice"));
            HORNS = floats(o.getAsJsonArray("horns"));
            GUITAR = floats(o.getAsJsonArray("guitar"));
        } catch (Exception e) {
            throw new IllegalStateException("song/impression.json", e);
        }
    }

    private static double[] plain(JsonArray a) {
        double[] d = new double[a.size()];
        for (int i = 0; i < d.length; i++) d[i] = a.get(i).getAsDouble();
        return d;
    }

    private static float[] floats(JsonArray a) {
        float[] d = new float[a.size()];
        for (int i = 0; i < d.length; i++) d[i] = a.get(i).getAsFloat();
        return d;
    }

    private static double[] column(JsonObject o, String key, int k) {
        JsonArray a = o.getAsJsonArray(key);
        double[] d = new double[a.size()];
        for (int i = 0; i < d.length; i++) d[i] = a.get(i).getAsJsonArray().get(k).getAsDouble();
        return d;
    }

    /** The last of them at or before {@code s}, or -1. */
    public static int last(double[] at, double s) {
        int i = Arrays.binarySearch(at, s);
        return i >= 0 ? i : -i - 2;
    }

    /** Beats since the start, whole and part: the foot-tapping beat (two of the detector's), 0 at a bar's first. */
    public static double count(double s) {
        int i = Mth.clamp(last(BEATS, s), 0, BEATS.length - 2);
        double u = Mth.clamp((s - BEATS[i]) / (BEATS[i + 1] - BEATS[i]), 0, 1);
        return (i - PHASE + u) / 2.0;
    }

    /** The nearest foot-tap to {@code s} (where the picture is cut). */
    public static double snap(double s) {
        double best = s, d = 1e9;
        for (int i = PHASE; i < BEATS.length; i += 2) if (Math.abs(BEATS[i] - s) < d) { d = Math.abs(BEATS[i] - s); best = BEATS[i]; }
        return best;
    }

    /** 1 on the foot-tap, falling away before the next. */
    public static float pulse(double s) {
        double u = count(s);
        u -= Math.floor(u);
        return (float) ((1 - u) * (1 - u));
    }

    /** A hit's ring: 1 as it lands, gone in {@code len} seconds. */
    public static float ring(double[] at, double s, double len) {
        int i = last(at, s);
        if (i < 0) return 0;
        double u = (s - at[i]) / len;
        return u >= 1 ? 0 : (float) ((1 - u) * (1 - u));
    }

    private static float curve(float[] c, double s) {
        double x = Mth.clamp(s * RATE, 0, c.length - 1.001);
        int i = (int) x;
        return Mth.lerp((float) (x - i), c[i], c[i + 1]);
    }

    public static float voice(double s) { return curve(VOICE, s); }

    public static float horns(double s) { return curve(HORNS, s); }

    public static float guitar(double s) { return curve(GUITAR, s); }

    /** How open the singer's mouth is (Rhubarb's shapes), 0..1, eased between them. */
    public static float mouth(double s) {
        int i = last(MOUTH_AT, s);
        if (i < 0) return 0;
        float was = open(i > 0 ? MOUTH[i - 1] : 'X'), now = open(MOUTH[i]);
        return Mth.lerp((float) Mth.clamp((s - MOUTH_AT[i]) / 0.06, 0, 1), was, now) * Mth.clamp(voice(s) * 5F, 0F, 1F);
    }

    private static float open(char c) {
        return switch (c) { case 'D' -> 1F; case 'C' -> 0.7F; case 'E' -> 0.65F; case 'F' -> 0.35F; case 'B', 'G' -> 0.3F; case 'H' -> 0.55F; default -> 0F; };
    }

    /** The bass's note at a time, as how far up its neck (0 the nut, 1 the body). */
    public static float fret(double s) {
        int i = last(BASS, s);
        return i < 0 ? 0.3F : (float) Mth.clamp((NOTE[i] - 26) / 26.0, 0, 1);
    }
}
