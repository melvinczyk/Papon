package com.groid.papon.client.dev;

import com.groid.papon.PaponMod;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.io.File;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * The game's own picture as it runs, HUD and all, into run/film/game.mp4 (ffmpeg), {@link #FPS} a second by the wall clock (a slow frame is held). Its sound is written by the game's own
 * OpenAL at the same time (build.gradle -Pautoshot=play: run/film/game.wav); run/film/start.txt says when the first frame was. tools/game_film.py puts the two together.
 */
final class Film {
    static final int W = 1280, H = 720, FPS = 24;
    private static final ByteBuffer END = ByteBuffer.allocate(0);

    private record Picture(ByteBuffer pixels, long frame) {}

    private static final ArrayBlockingQueue<Picture> QUEUE = new ArrayBlockingQueue<>(12), FREE = new ArrayBlockingQueue<>(12);
    private static TextureTarget small;
    private static long began = -1, last;
    private static Thread writer;
    private static int dropped;

    private Film() {}

    static boolean on() { return began >= 0; }

    static void start() {
        if (on()) return;
        try {
            File dir = new File(Minecraft.getInstance().gameDirectory, "film");
            dir.mkdirs();
            String ffmpeg = new File("/opt/homebrew/bin/ffmpeg").exists() ? "/opt/homebrew/bin/ffmpeg" : "ffmpeg";
            Process p = new ProcessBuilder(ffmpeg, "-nostdin", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", W + "x" + H, "-r", "" + FPS, "-i", "pipe:0", "-vf", "vflip", "-c:v", "libx264",
                    "-preset", "veryfast", "-crf", "19", "-pix_fmt", "yuv420p", new File(dir, "game.mp4").getAbsolutePath())
                    .redirectError(new File(dir, "ffmpeg.log")).start();
            for (int i = 0; i < 12; i++) FREE.add(new Picture(MemoryUtil.memAlloc(W * H * 4), 0));
            writer = new Thread(() -> write(p), "papon-film");
            writer.start();
            began = System.nanoTime();
            last = -1;
            java.nio.file.Files.writeString(new File(dir, "start.txt").toPath(), String.format(java.util.Locale.ROOT, "%.3f", System.currentTimeMillis() / 1000.0));
            PaponMod.LOG.info("[film] rolling");
        } catch (Exception e) {
            PaponMod.LOG.error("[film] will not roll", e);
        }
    }

    /** What part of the picture this is, by its second in the film (run/film/marks.txt). */
    static void mark(String what) {
        if (!on()) return;
        try {
            java.nio.file.Files.writeString(new File(Minecraft.getInstance().gameDirectory, "film/marks.txt").toPath(), String.format(java.util.Locale.ROOT, "%.2f %s%n", (System.nanoTime() - began) / 1e9, what),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception e) { PaponMod.LOG.error("[film] mark", e); }
    }

    /** The end of a frame, everything on it. */
    static void frame() {
        if (!on() || writer == null) return;
        long n = (System.nanoTime() - began) * FPS / 1_000_000_000L;
        if (n <= last) return;
        Picture to = FREE.poll();
        if (to == null) { if (dropped++ % 50 == 0) PaponMod.LOG.warn("[film] behind: {} frames held", dropped); return; }
        last = n;
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (small == null) small = new TextureTarget(W, H, false, Minecraft.ON_OSX);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, small.frameBufferId);
        GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, W, H, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, small.frameBufferId);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
        to.pixels.clear();
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, to.pixels);
        main.bindWrite(true);
        QUEUE.offer(new Picture(to.pixels, n));
    }

    static void stop() {
        if (!on() || writer == null) return;
        PaponMod.LOG.info("[film] cut: {} frames, {} held", last, dropped);
        try {
            QUEUE.offer(new Picture(END, 0), 10, TimeUnit.SECONDS);
            writer.join(60000);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        writer = null;
    }

    private static void write(Process p) {
        long at = 0;
        try (OutputStream raw = p.getOutputStream(); WritableByteChannel out = Channels.newChannel(raw)) {
            while (true) {
                Picture q = QUEUE.take();
                if (q.pixels == END) break;
                do {
                    q.pixels.rewind();
                    while (q.pixels.hasRemaining()) out.write(q.pixels);
                } while (++at <= q.frame);
                FREE.offer(q);
            }
        } catch (Exception e) {
            PaponMod.LOG.error("[film] stopped", e);
        }
        try { p.waitFor(60, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
