package com.groid.papon.client;

import java.util.ArrayList;
import java.util.List;

/**
 * The moon of the dead with its mouth open (2026-12-24, the user: "he shoots the moon, it opens its skull mouth and then the serpents come out of it"): the picture of it cut along its teeth and
 * under its cheeks, the top of it up a little, the jaw down a long way with what holds it stretched after it, and a throat between them (tools/gen_sky.py: dead_throat). In the picture's
 * own pixels (256 a side, y down), for the game (MuertosSky.drawMoon) and the drawn clip.
 */
public final class MoonFace {
    private MoonFace() {}

    /** Where it goes, and what of the picture ({@code throat}: of the throat's) goes there. */
    public record Piece(boolean throat, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {}

    /** How far its jaw comes down, and the rest of it goes up. */
    public static final float DOWN = 54, UP = 8;
    /** Under its cheeks, between its teeth; where its back teeth end on either side. */
    private static final float CHEEK = 152, TEETH = 187, LEFT = 84, RIGHT = 172;

    /** From the back to the front, {@code open} 0..1. */
    public static List<Piece> of(float open) {
        List<Piece> l = new ArrayList<>();
        float d = DOWN * open, u = -UP * open;
        l.add(new Piece(true, 66, 150 + u, 190, 200 + d, 0, 0, 1, 1));
        l.add(at(0, CHEEK, LEFT, TEETH, CHEEK + u, TEETH + d));
        l.add(at(RIGHT, CHEEK, 256, TEETH, CHEEK + u, TEETH + d));
        l.add(at(0, TEETH, 256, 256, TEETH + d, 256 + d));
        l.add(at(LEFT, CHEEK, RIGHT, TEETH, CHEEK + u, TEETH + u));
        l.add(at(0, 0, 256, CHEEK, u, CHEEK + u));
        return l;
    }

    private static Piece at(float x0, float y0, float x1, float y1, float to0, float to1) { return new Piece(false, x0, to0, x1, to1, x0 / 256, y0 / 256, x1 / 256, y1 / 256); }
}
