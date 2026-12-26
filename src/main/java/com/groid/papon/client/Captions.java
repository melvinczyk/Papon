package com.groid.papon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.groid.papon.PaponMod;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** What the bottom bar has of a recorded line so far: what he has said of it, and nothing he is about to (voice/captions.json, tools/captions.py). */
public final class Captions {
    private record Piece(float from, float to, String text) {}

    private static Map<String, Piece[]> lines;

    private Captions() {}

    /** The words up {@code sec} into that line ("" between them), or null for one with no times of its own. */
    @Nullable
    public static String at(String line, double sec) {
        Piece[] l = lines().get(line);
        if (l == null) return null;
        for (Piece p : l) if (sec >= p.from && sec < p.to) return p.text;
        return "";
    }

    /** One thing up in the bar: from when, for how long (ticks), what. */
    public record Up(int from, int ticks, String text) {}

    /** All of a line's pieces in order, or the whole of it at once for one with no times of its own: what the finale's bar is given. */
    public static java.util.List<Up> ups(String line, String whole, int ticks) {
        Piece[] l = lines().get(line);
        if (l == null) return java.util.List.of(new Up(0, ticks, whole));
        java.util.List<Up> out = new java.util.ArrayList<>();
        for (Piece p : l) out.add(new Up(Math.round(p.from * 20), Math.round((Math.min(p.to, ticks / 20F) - p.from) * 20), p.text));
        return out;
    }

    private static Map<String, Piece[]> lines() {
        if (lines != null) return lines;
        lines = new HashMap<>();
        try (var in = Captions.class.getResourceAsStream("/assets/papon/voice/captions.json")) {
            if (in != null) for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
                JsonArray a = e.getValue().getAsJsonArray();
                Piece[] l = new Piece[a.size()];
                for (int i = 0; i < l.length; i++) l[i] = new Piece(a.get(i).getAsJsonArray().get(0).getAsFloat(), a.get(i).getAsJsonArray().get(1).getAsFloat(), a.get(i).getAsJsonArray().get(2).getAsString());
                lines.put(e.getKey(), l);
            }
        } catch (Exception e) {
            PaponMod.LOG.warn("[voice] no caption times", e);
        }
        return lines;
    }
}
