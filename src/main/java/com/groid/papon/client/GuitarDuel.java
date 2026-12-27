package com.groid.papon.client;

import com.groid.papon.boss.Song;
import com.groid.papon.network.PaponNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Duelo de Guitarras (phase three): the challenger's screen becomes a guitar-hero fretboard while Ascended Papon shreds
 * in front of them. Four lanes on D F J K; the gems are charted on the beat of the song the band is playing (the song's
 * own beat grid, cut into triplets: it is in 6/8), with the melody's notes, streams, trills and chords, getting denser as
 * it goes; they fall in 0.82 s, 0.72 s, 0.62 s, a verse of each; some are held; and twice he turns the sun into your eyes. A hit is within 75 ms of its note (36 ms: perfect). The rock meter climbs on hits and drops
 * on misses; empty, and it is over. Survive the chart with 85% of the notes hit and you win. Timed on the real clock
 * from the moment it starts, lined up with the song where it was then (SongPlayer), so it plays to the music.
 */
final class GuitarDuel {
    static final int[] KEYS = {GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_K};
    private static final String[] NAMES = {"D", "F", "J", "K"};
    /** The lanes: the flag, and gold. */
    private static final int[] COLORS = {0xFF3CA054, 0xFFFFFFFA, 0xFFE2423A, 0xFFECB030};
    /** Seconds of countdown before the first gem can reach the line. */
    private static final double LEAD = 2.2;
    // (2026-10-04, a touch easier: the gems fall a little slower, the windows a little wider, the bar to pass a little lower; 2026-12-26, "make them harder": half of that taken back)
    /** ...and it is faster every verse (2026-12-26): three of them. */
    private static final double[] FALLS = {0.82, 0.72, 0.62};
    private static final double GOOD = 0.075, PERFECT = 0.036;
    private static final float PASS = 0.85F;

    /** hold: how long after it the string has to be kept down (s; 0: a plain one). */
    private record Note(double t, int lane, double hold) {}

    /** The one being held in each lane (-1: none), and the two times he turns the sun into your eyes: the top of the neck goes white for as long as it lasts. */
    private final int[] holding = {-1, -1, -1, -1};
    private final double[] glare = new double[2];
    private static final double GLARE = 1.7;

    private final int bossId;
    private final List<Note> notes = new ArrayList<>();
    private final boolean[] hit;
    private final boolean[] held = new boolean[4];
    private final float[] flash = new float[4];
    private final long startNanos;
    private final double length;
    private int next;                 // first note not yet hit or missed
    private int hits, perfects, misses, combo, best;
    private float meter = 0.6F;
    private boolean over, sent;
    private float shake;
    private String judge = "";
    private float judgeTime = 99;

    GuitarDuel(int bossId, int seed, int lengthTicks, int songId) {
        this.bossId = bossId;
        this.startNanos = System.nanoTime();
        this.length = lengthTicks / 20.0;
        chart(seed, songId);
        hit = new boolean[notes.size()];
    }

    private double fall(double t) { return FALLS[Mth.clamp((int) ((t - LEAD) / Math.max(1, length - LEAD) * 3), 0, 2)]; }

    /** 0..1: how much of the sun is in your eyes. */
    private float glare(double t) {
        float k = 0;
        for (double g : glare) k = Math.max(k, (float) Math.min(Mth.clamp((t - g) / 0.35, 0, 1), Mth.clamp((g + GLARE - t) / 0.3, 0, 1)));
        return k;
    }

    /** Seconds since the duel started (the real clock: input is judged against it, not the game's ticks). */
    private double now() { return (System.nanoTime() - startNanos) / 1e9; }

    /**
     * The chart: the band's beats from LEAD to the end, in 6/8 three to a beat; the first stretch on the beats and the
     * odd off-beat, then every triplet, then bursts; chords on the bars' downbeats; the lanes a walk that runs in streams
     * and trills, never the same lane three times running.
     */
    private void chart(int seed, int songId) {
        RandomSource r = RandomSource.create(seed);
        Song song = Song.get(songId);
        double songAt = SongPlayer.isActive() ? SongPlayer.songTime(0) : Double.NaN;
        List<Double> beats = new ArrayList<>();
        if (song != null && !Double.isNaN(songAt) && song.beats.length > 4) {
            for (double b : song.beats) {
                double t = b - songAt;
                if (t >= LEAD && t < length - 1.0) beats.add(t);
            }
        }
        if (beats.size() < 8) {
            beats.clear();
            for (double t = LEAD; t < length - 1.0; t += 0.58) beats.add(t);
        }
        int lane = r.nextInt(4), run = 0, dir = r.nextBoolean() ? 1 : -1;
        double span = beats.get(beats.size() - 1) - beats.get(0);
        for (int i = 0; i < beats.size(); i++) {
            double b0 = beats.get(i);
            double b1 = i + 1 < beats.size() ? beats.get(i + 1) : b0 + 0.58;
            double k = span <= 0 ? 0 : (b0 - beats.get(0)) / span;          // 0..1 through the chart
            for (int sub = 0; sub < 3; sub++) {
                // how many of the triplets get a gem: the beat always; the others more often as it goes on
                boolean on = sub == 0 || r.nextFloat() < (k < 0.25 ? 0.3F : k < 0.6 ? 0.75F : 0.95F);
                if (!on) continue;
                double t = b0 + (b1 - b0) * sub / 3.0;
                // the lane: streams (a step each note), trills (back and forth), the odd jump
                float p = r.nextFloat();
                if (p < 0.45F) lane += dir;
                else if (p < 0.7F) lane += (run % 2 == 0 ? dir : -dir);
                else lane = r.nextInt(4);
                if (lane < 0 || lane > 3) {
                    dir = -dir;
                    lane = Mth.clamp(lane, 0, 3);
                }
                if (!notes.isEmpty() && notes.get(notes.size() - 1).lane == lane && run >= 1) lane = (lane + 1 + r.nextInt(3)) % 4;
                run = !notes.isEmpty() && notes.get(notes.size() - 1).lane == lane ? run + 1 : 0;
                notes.add(new Note(t, lane, 0));
                // chords on the bar's downbeat (every third beat in 6/8), more of them late
                if (sub == 0 && i % 3 == 0 && r.nextFloat() < 0.35F + 0.4F * k) notes.add(new Note(t, (lane + 2) % 4, 0));
            }
        }
        // in the last stretch a burst of 16ths between some beats: the shred-off
        for (int i = (int) (beats.size() * 0.75); i < beats.size() - 1; i += 3) {
            double b0 = beats.get(i), b1 = beats.get(i + 1);
            for (int sub = 1; sub < 4; sub++) {
                double t = b0 + (b1 - b0) * sub / 4.0;
                boolean clash = false;
                for (Note n : notes) clash |= Math.abs(n.t - t) < 0.06;
                if (!clash) notes.add(new Note(t, (sub + i) % 4, 0));
            }
        }
        // the long ones: a string kept down for a beat or two while the other hand plays on; nothing else in its lane meanwhile
        for (int i = 4; i < beats.size() - 3; i += i > beats.size() / 2 ? 4 : 6) {
            double b0 = beats.get(i), b1 = beats.get(i + (i > beats.size() / 2 ? 2 : 1));
            for (int k = 0; k < notes.size(); k++) {
                Note n = notes.get(k);
                if (Math.abs(n.t - b0) > 1e-6) continue;
                notes.removeIf(o -> o != n && o.lane == n.lane && o.t > b0 && o.t < b1 + 0.12);
                notes.set(notes.indexOf(n), new Note(n.t, n.lane, b1 - b0 - 0.08));
                break;
            }
        }
        glare[0] = LEAD + (length - LEAD) * (0.36 + 0.1 * r.nextFloat());
        glare[1] = LEAD + (length - LEAD) * (0.70 + 0.1 * r.nextFloat());
        notes.sort((a, b) -> Double.compare(a.t, b.t));
    }

    boolean over() { return over; }

    /** The rock meter, 0..1 (the server hears how it is going: client/QteClient). */
    float meter() { return Mth.clamp(meter, 0F, 1F); }

    /** Every client tick: notes that went past the line unhit are misses; the meter, the end. */
    void tick() {
        if (over) return;
        double t = now();
        while (next < notes.size() && (hit[next] || notes.get(next).t < t - GOOD)) {
            if (!hit[next]) miss();
            next++;
        }
        for (int i = 0; i < 4; i++) {
            if (holding[i] < 0) continue;
            Note n = notes.get(holding[i]);
            if (t >= n.t + n.hold) holding[i] = -1;
            else {
                flash[i] = Math.max(flash[i], 0.5F);
                meter = Math.min(1F, meter + 0.0025F);
            }
        }
        for (int i = 0; i < 4; i++) flash[i] = Math.max(0, flash[i] - 0.15F);
        shake = Math.max(0, shake - 0.1F);
        if (meter <= 0) finish(false);
        else if (t > length - 0.4 || next >= notes.size() && t > notes.get(notes.size() - 1).t + 0.5) finish(accuracy() >= PASS);
    }

    float accuracy() {
        int judged = hits + misses;
        return judged == 0 ? 1F : hits / (float) judged;
    }

    private void miss() {
        misses++;
        combo = 0;
        meter -= 0.07F;
        shake = 1F;
        judge = "miss";
        judgeTime = 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.get(), 0.5F, 0.9F));
    }

    private void finish(boolean won) {
        over = true;
        if (sent) return;
        sent = true;
        // everything still to come counts as missed for the score
        int left = 0;
        for (int i = next; i < notes.size(); i++) if (!hit[i]) left++;
        int score = Math.round(100F * hits / Math.max(1, hits + misses + left));
        PaponNetwork.qteResult(bossId, 6, won, score);
    }

    /** A fret pressed: the nearest unhit note in its lane inside the window is hit, or it is a bum note. */
    void press(int key) {
        int lane = -1;
        for (int i = 0; i < 4; i++) if (KEYS[i] == key) lane = i;
        if (lane < 0 || over) return;
        held[lane] = true;
        double t = now();
        // still counting in: what you were pressing before it started is not a note (nor a bum one)
        if (t < LEAD - 0.35) return;
        int best = -1;
        double bestD = GOOD;
        for (int i = next; i < notes.size() && notes.get(i).t < t + GOOD; i++) {
            if (hit[i] || notes.get(i).lane != lane) continue;
            double d = Math.abs(notes.get(i).t - t);
            if (d <= bestD) {
                bestD = d;
                best = i;
            }
        }
        if (best < 0) {
            // nothing there: a bum note, and the meter knows it
            meter -= 0.02F;
            combo = 0;
            shake = 0.5F;
            judge = "bum";
            judgeTime = 0;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_DIDGERIDOO.get(), 0.6F, 0.5F));
            return;
        }
        hit[best] = true;
        if (notes.get(best).hold > 0) holding[lane] = best;
        hits++;
        QtePlayerPose.strum();
        combo++;
        this.best = Math.max(this.best, combo);
        boolean perfect = bestD <= PERFECT;
        if (perfect) perfects++;
        meter = Math.min(1F, meter + (perfect ? 0.035F : 0.025F));
        flash[lane] = 1F;
        judge = perfect ? "perfect" : "good";
        judgeTime = 0;
        float pitch = new float[]{0.84F, 1.0F, 1.12F, 1.26F}[lane] * (perfect ? 1.0F : 0.94F);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_GUITAR.get(), pitch, 0.7F));
    }

    void release(int key) {
        for (int i = 0; i < 4; i++) {
            if (KEYS[i] != key) continue;
            held[i] = false;
            if (holding[i] < 0) continue;
            // let go of too soon: it is a miss, whatever it was when you hit it
            Note n = notes.get(holding[i]);
            holding[i] = -1;
            if (!over && now() < n.t + n.hold - 0.12) miss();
        }
    }

    private int multiplier() { return combo >= 30 ? 4 : combo >= 20 ? 3 : combo >= 10 ? 2 : 1; }

    /** The fretboard: a highway narrowing into the distance, four lanes, gems coming down to the frets. */
    void render(GuiGraphics g, int w, int h, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        judgeTime += mc.getDeltaFrameTime();
        double t = now();
        int cx = w / 2 + (shake > 0 ? (int) ((mc.level.random.nextFloat() - 0.5F) * 6 * shake) : 0);
        int lineY = h - 46;
        int topY = Math.max(92, h - 220);
        int halfBottom = 92, halfTop = 40;
        // the highway
        for (int y = topY; y < lineY + 18; y += 2) {
            float k = (y - topY) / (float) (lineY - topY);
            int half = (int) Mth.lerp(Math.min(1F, k), halfTop, halfBottom);
            int a = (int) (110 + 90 * Math.min(1F, k));
            g.fill(cx - half - 2, y, cx + half + 2, y + 2, a << 24 | ((y / 26) % 2 == 0 ? 0x5A2C18 : 0x4E2414));
            for (int l = 1; l < 4; l++) {
                int x = cx - half + half * 2 * l / 4;
                g.fill(x, y, x + 1, y + 2, 0x90FFE8B0);
            }
        }
        g.fill(cx - halfBottom - 2, lineY - 1, cx + halfBottom + 2, lineY + 1, 0xFFF6B02C);
        // the frets on the line, lit while held, flashing on a hit
        for (int l = 0; l < 4; l++) {
            int x = cx - halfBottom + halfBottom * 2 * l / 4 + halfBottom / 4;
            // (a tile of talavera each, its flower's colour under it)
            g.fill(x - 21, lineY + 15, x + 21, lineY + 18, COLORS[l]);
            QteGame.key(g, x, lineY, flash[l] > 0.2F ? QteGame.RIGHT : held[l] ? QteGame.NEXT : QteGame.REST, NAMES[l], 1.5F + 0.2F * flash[l], false);
        }
        // the gems
        for (int i = Math.max(0, next - 24); i < notes.size(); i++) {
            Note n = notes.get(i);
            double dt = n.t - t;
            double FALL = fall(n.t);
            if (dt > FALLS[0]) break;
            if (n.hold > 0 && (holding[n.lane] == i || !hit[i] && dt < FALL && dt > -0.15)) tail(g, n, t, cx, topY, lineY, halfTop, halfBottom, holding[n.lane] == i);
            if (dt > FALL || hit[i] || dt < -0.15) continue;
            float k = (float) (1 - dt / FALL);                       // 0 at the top, 1 on the line
            float kk = k * k * 0.35F + k * 0.65F;                    // a touch of perspective: faster near the line
            int y = (int) Mth.lerp(kk, topY, lineY);
            int half = (int) Mth.lerp(kk, halfTop, halfBottom);
            int x = cx - half + half * 2 * n.lane / 4 + half / 4;
            QteGame.sprite(g, x, y, 64 + 16 * n.lane, 128, 16, 16, Mth.lerp(kk, 0.8F, 2F), (float) t * 90, 1);
        }
        // the sun in your eyes: the gems come out from under it with a third of the way to go
        float sun = glare(t);
        if (sun > 0) {
            int low = (int) Mth.lerp(0.62F, topY, lineY);
            for (int y = topY - 4; y < low + 16; y += 2) {
                float k = (y - topY) / (float) (lineY - topY), soft = Mth.clamp((low + 16 - y) / 26F, 0, 1);
                int half = (int) Mth.lerp(Mth.clamp(k, 0, 1), halfTop, halfBottom) + 6;
                g.fill(cx - half, y, cx + half, y + 2, (int) (250 * sun * soft) << 24 | ((y / 6) % 2 == 0 ? 0xFFE9A0 : 0xFFF3C8));
            }
        }
        // the countdown
        if (t < LEAD) {
            int n = (int) Math.ceil(LEAD - 0.4 - t);
            Component c = n > 0 ? Component.literal(String.valueOf(n)) : Component.translatable("qte.papon.duel.go");
            g.pose().pushPose();
            g.pose().translate(cx, topY + 40, 0);
            float s = 3.5F + (float) ((LEAD - t) % 1.0);
            g.pose().scale(s, s, 1);
            g.drawString(font, c.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), -font.width(c) / 2, -4, 0xFFFFFF, true);
            g.pose().popPose();
        }
        // the rock meter: his own bar, yours to keep up
        QteGame.bar(g, cx, 64, Mth.clamp(meter, 0, 1), 0.7F, meter < 0.3F);
        // combo, multiplier, accuracy, the judgement
        // over the top of the highway, where nothing is cut off whatever the GUI scale
        Component combo = Component.translatable("qte.papon.duel.combo", this.combo, multiplier());
        g.drawString(font, combo, cx - halfBottom - 24 - font.width(combo), lineY - 60, 0xFFFFD27A, true);
        Component acc = Component.translatable("qte.papon.duel.accuracy", Math.round(accuracy() * 100), Math.round(PASS * 100));
        g.drawString(font, acc, cx - halfBottom - 24 - font.width(acc), lineY - 48, accuracy() >= PASS ? 0xFF8CFF8C : 0xFFFF8C8C, true);
        if (judgeTime < 14 && !judge.isEmpty()) {
            Component j = Component.translatable("qte.papon.duel." + judge);
            int col = judge.equals("perfect") ? 0xFFFFE27A : judge.equals("good") ? 0xFF9CF07A : 0xFFFF5A4A;
            g.pose().pushPose();
            g.pose().translate(cx, lineY - 60, 0);
            float s = 1.6F + Math.max(0, (4 - judgeTime) * 0.12F);
            g.pose().scale(s, s, 1);
            g.drawString(font, j, -font.width(j) / 2, -4, col, true);
            g.pose().popPose();
        }
        // the time left
        float left = (float) Mth.clamp(1 - t / length, 0, 1);
        g.fill(cx - halfTop, topY - 8, cx + halfTop, topY - 5, 0xA0000000);
        g.fill(cx - halfTop, topY - 8, cx - halfTop + (int) (halfTop * 2 * left), topY - 5, 0xFFFFD27A);
    }

    /** The string of a long one, from its head (or the line, once it is held) up to its end. */
    private void tail(GuiGraphics g, Note n, double t, int cx, int topY, int lineY, int halfTop, int halfBottom, boolean on) {
        double f = fall(n.t);
        float from = (float) Mth.clamp(1 - (n.t - t) / f, 0, 1), to = (float) Mth.clamp(1 - (n.t + n.hold - t) / f, 0, 1);
        int y1 = (int) Mth.lerp(from * from * 0.35F + from * 0.65F, topY, lineY), y0 = (int) Mth.lerp(to * to * 0.35F + to * 0.65F, topY, lineY);
        for (int y = y0; y < y1; y += 2) {
            float k = (y - topY) / (float) (lineY - topY);
            int half = (int) Mth.lerp(k, halfTop, halfBottom), x = cx - half + half * 2 * n.lane / 4 + half / 4, w = on ? 5 : 3;
            g.fill(x - w, y, x + w, y + 2, (on ? 0xF0000000 : 0xA0000000) | COLORS[n.lane] & 0xFFFFFF);
        }
    }

    /** Dev (AutoShot): play the next note perfectly when it is due. */
    void devPlay() {
        if (over) return;
        double t = now();
        for (int i = next; i < notes.size() && notes.get(i).t < t + 0.03; i++) {
            if (!hit[i] && notes.get(i).t > t - 0.03) {
                press(KEYS[notes.get(i).lane]);
                if (holding[notes.get(i).lane] < 0) release(KEYS[notes.get(i).lane]);
            }
        }
    }
}
