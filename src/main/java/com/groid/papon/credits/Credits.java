package com.groid.papon.credits;

import java.util.List;

/**
 * The credits between his death and "3 Days Later" (docs/FIGHT_CUTSCENES_HANDOFF.md), as numbers: ticks from their first black. The song
 * is the second part of the user's record (tools/gen_credits.py): it fades under the singing as the last picture stands, gone
 * where a phrase ends (2026-12-25, the user: not the whole song, "a natural fade out"; 2026-12-27: "a little longer").
 */
public final class Credits {
    private Credits() {}

    public static final String KEY = "papon_credits";
    /** The card on the black: in, out; and how slowly it comes up (2026-12-28, the user: "instant and not long enough". It begins once his house is down: that hitch was the middle of the fade). */
    public static final int CARD = 30, CARD_END = 138, CARD_IN = 64;
    /** The first picture, how long each has, how many share the screen with one player, how long one takes to become the next. */
    public static final int PICTURES = 150, EACH = 88, PER_PLAYER = 4, CROSS = 18;
    /** The last picture, alone, begins to go; black; the end. */
    public static final int LAST_OUT = 1650, BLACK = 1714, END = 1730;

    /** The four, in the order the user named them, by the ids their files go by. */
    public static final List<String[]> PLAYERS = List.of(
            new String[]{"melvin0czyk", "02433a22-8588-4003-bae0-9deded0cde52"},
            new String[]{"mysteriousmex21", "1c7c89c8-3d83-456a-a3fe-6933ab1d2cd0"},
            new String[]{"Zerobarbecue117", "6694d52c-0985-4a24-9789-05df23c45059"},
            new String[]{"blindhustler", "8c3c2ce5-c48e-40e3-99fd-a6d83fba4d40"});

    /** The client's: the numbers the server sent for the credits running or about to. */
    public static volatile List<PlayerStats> shown = List.of();

    public static int from(int picture) { return PICTURES + picture * EACH; }
}
