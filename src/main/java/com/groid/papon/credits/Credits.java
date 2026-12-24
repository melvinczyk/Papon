package com.groid.papon.credits;

import java.util.List;

/**
 * The credits between his death and "3 Days Later" (docs/FIGHT_CUTSCENES_HANDOFF.md), as numbers: ticks from their first black. The song
 * is the second part of the user's record (tools/gen_credits.py): it sings to 2346, the last picture goes out with it.
 */
public final class Credits {
    private Credits() {}

    public static final String KEY = "papon_credits";
    /** The card on the black: in, out. */
    public static final int CARD = 16, CARD_END = 176;
    /** The first picture, how long each has, how many share the screen with one player, how long one takes to become the next. */
    public static final int PICTURES = 190, EACH = 105, PER_PLAYER = 4, CROSS = 18;
    /** The last picture, alone, begins to go; black; the end. */
    public static final int LAST_OUT = 2306, BLACK = 2378, END = 2400;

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
