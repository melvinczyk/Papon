package com.groid.papon.finale.client;

import com.groid.cine.client.Shot;
import com.groid.papon.finale.Bubbles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Act IV's text bubbles ({@link Bubbles}): drawn on the picture over whoever says them, kept inside it, one size wherever they stand (they are to be read), with a tail down to
 * them. A Wisp's is dark in its own colour, everyone else's the truck line's pale card, a name tag a black strip. tools/finale_animatic.py draws the same ({@code bubbles}).
 */
final class FinaleBubbles {
    private FinaleBubbles() {}

    /** The longest a line may be, of the picture's width. */
    private static final double WRAP = 0.34;

    /** Where a point is in the picture, {x, y} from -1 to 1 (y up); null behind the lens. */
    private static double[] project(Shot s, Vec3 at, double aspect) {
        Vec3 f = s.lookAt().subtract(s.eye()).normalize(), r = new Vec3(-f.z, 0, f.x).normalize(), u = r.cross(f), d = at.subtract(s.eye());
        double z = d.dot(f), tan = Math.tan(Math.toRadians(s.fov() / 2));
        return z < 0.05 ? null : new double[]{d.dot(r) / (z * tan * aspect), d.dot(u) / (z * tan)};
    }

    static void draw(GuiGraphics g, int w, int h, float t) {
        List<Bubbles.Say> now = Bubbles.now(t);
        if (now.isEmpty()) return;
        Shot s = OfrendaCamera.shot(t);
        Font font = Minecraft.getInstance().font;
        for (Bubbles.Say q : now) {
            double[] p = project(s, Bubbles.anchor(q, t), w / (double) h);
            if (p == null || Math.abs(p[0]) > 1.15 || p[1] < -1.1 || p[1] > 1.7) continue;
            float size = h / (q.tag() ? 27F : 24F) / 9F * Bubbles.pop(q, t), alpha = Bubbles.alpha(q, t);
            List<FormattedCharSequence> rows = font.split(Component.translatable(q.key()), q.tag() ? 10000 : (int) (w * WRAP / size));
            int wide = rows.stream().mapToInt(font::width).max().orElse(0), pad = q.tag() ? 2 : 5, tall = rows.size() * 10 - 1;
            double bw = (wide + 2 * pad) * size, bh = (tall + 2 * pad) * size, tail = q.tag() ? 0 : 5 * size;
            double x = (p[0] + 1) / 2 * w, y = (1 - p[1]) / 2 * h, m = h * 0.03;
            double left = Math.max(m, Math.min(w - m - bw, x - bw / 2)), top = Math.max(h * 0.11, Math.min(h * 0.86 - bh, y - bh - tail));
            int[] c = q.colors();
            int fill = (int) (alpha * (q.tag() ? 110 : q.wisp() ? 225 : 238)) << 24 | c[1], rim = (int) (alpha * 255) << 24 | c[0], text = Math.max(5, (int) (alpha * 255)) << 24 | c[2];
            g.pose().pushPose();
            g.pose().translate(left, top, 0);
            g.pose().scale(size, size, 1);
            int bx = wide + 2 * pad, by = tall + 2 * pad;
            if (!q.tag()) {
                g.fill(1, -1, bx - 1, 0, rim);
                g.fill(1, by, bx - 1, by + 1, rim);
                g.fill(-1, 1, 0, by - 1, rim);
                g.fill(bx, 1, bx + 1, by - 1, rim);
                int tx = (int) Math.max(6, Math.min(bx - 6, (x - left) / size));
                for (int i = 0; i < 4; i++) g.fill(tx - 3 + i, by + 1 + i, tx + 4 - i, by + 2 + i, rim);
            }
            g.fill(0, 0, bx, by, fill);
            for (int i = 0; i < rows.size(); i++) g.drawString(font, rows.get(i), (bx - font.width(rows.get(i))) / 2, pad + i * 10, text, false);
            g.pose().popPose();
        }
    }
}
