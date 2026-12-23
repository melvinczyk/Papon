package com.groid.papon.finale;

/**
 * The finale's look and sound numbers that the client draws with and the animatic copies (tools/finale_animatic.py reads them from the
 * timeline the simulator writes, "look"): kept here, pure, so the two can never drift apart.
 */
public final class FinaleLook {
    private FinaleLook() {}

    /** His ghost: see-through by this much (client/FinaleActorRenderer). */
    public static final float GHOST_ALPHA = 0.86F;
    /** The van's ghost: his blue (r, g, b, alpha; client/OfrendaScript, CaravanRenderer's actorTint). */
    public static final float[] VAN_TINT = {0.62F, 0.88F, 1.0F, 0.62F};
    /** His voice's volume: heard 16 x VOICE blocks off (LINEAR), near full where the camera stands to film him. */
    public static final float VOICE = 1.6F;
    /** On the road and after: not by distance, as near as his voice in Act I's close shots. */
    public static final float ROAD_VOICE = 0.9F;
    /** From Act II on, cues are film sound: never further than this from the camera, toward where they are made. */
    public static final double FILM = 3.5;
    /** The others' lines (Act III's Creeper and trumpeter): as his. */
    public static final float SAID_VOICE = 0.9F;
    /** The pack's title over the last picture: how much of the window's width, and how much darker the picture goes behind it. */
    public static final float LOGO = 0.62F, LOGO_DIM = 0.35F;
}
