package com.groid.papon.client.fight;

import java.util.ArrayList;
import java.util.List;

/**
 * A long line in the bottom bar, a page at a time: broken where he takes a breath (the ends of its sentences, else a comma), each page up for its share of the
 * recording. Whole, Moctezuma's story ran off the bar and was read before he had told it. tools/fight_draw.py pages() does the same sums.
 */
public final class Subtitles {
    static final int PAGE = 84;

    private Subtitles() {}

    public static List<String> pages(String text) {
        List<String> out = new ArrayList<>();
        if (text.length() <= PAGE) {
            out.add(text);
            return out;
        }
        for (String s : text.split("(?<=[.!?]) ")) {
            while (s.length() > PAGE) {
                int cut = s.lastIndexOf(", ", PAGE);
                if (cut < 0) break;
                add(out, s.substring(0, cut + 1));
                s = s.substring(cut + 2);
            }
            add(out, s);
        }
        return out;
    }

    private static void add(List<String> out, String s) {
        int last = out.size() - 1;
        if (last >= 0 && out.get(last).length() + 1 + s.length() <= PAGE) out.set(last, out.get(last) + " " + s);
        else out.add(s);
    }

    /** The page up once {@code share} (0..1) of the line has been said. */
    public static String page(String text, float share) {
        List<String> p = pages(text);
        float all = 0, at = 0;
        for (String s : p) all += s.length();
        for (String s : p) if ((at += s.length()) > share * all) return s;
        return p.get(p.size() - 1);
    }
}
