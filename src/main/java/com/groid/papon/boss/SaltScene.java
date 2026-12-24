package com.groid.papon.boss;

import net.minecraft.world.phys.Vec3;

/**
 * The knockdown (BossState.P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM) as a function of one clock that runs through all four, for the game's two sides, the drawn clip and
 * the critic. Three quarters of him gone: the blow, the knee, what is coming out of his mouth, his own hand. He likes it. Up; the apron, off; a snap of his fingers and
 * something the size of him comes down out of the sky; salted, baked, GOLDEN; and it goes out of his face, and he screams. It happens wherever the fight was: places are
 * blocks from where he stands, +z the way he faces (he does not turn: {@link PaponBossEntity}'s kneelYaw), and the ground is his feet's.
 */
public final class SaltScene {
    private SaltScene() {}

    /** A beat of the scene on its clock (tools/gen_boss_voice.py, salt.*); far off when there is no voice data. */
    public static int at(String beat) { return VoiceLines.beat("salt." + beat, 100000); }

    public static boolean on(BossState s) { return s == BossState.P2_KNEEL || s == BossState.P2_TALK || s == BossState.P2_SEASON || s == BossState.P2_SCREAM; }

    /** When a state of it begins. */
    public static int from(BossState s) { return s == BossState.P2_TALK ? at("kneel_end") : s == BossState.P2_SEASON ? at("talk_end") : s == BossState.P2_SCREAM ? at("season_end") : 0; }

    public static float clock(BossState s, float t) { return t + from(s); }

    /** The clock at which a state is over. */
    public static int end(BossState s) { return at(s == BossState.P2_KNEEL ? "kneel_end" : s == BossState.P2_TALK ? "talk_end" : s == BossState.P2_SEASON ? "season_end" : "scream_end"); }

    public static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    /** When his mouth lets a drop go (tools/gen_boss_anims.py COUGHS), and where from. */
    public static final int[] DROPS = {28, 40, 55};
    public static final Vec3 LIP = new Vec3(0.42, 0.62, 1.15);

    /** How baked he looks before he is (0..1): the light the salt puts in him. */
    public static float heat(float t) {
        int pour = at("pour"), bake = at("bake");
        if (t < pour) return 0;
        return t < bake ? 0.75F * ramp(t, pour, bake) : Math.max(0.2F, 1.5F - (t - bake) / 26F) * (1 - ramp(t, at("gone"), at("gone") + 14));
    }

    /** His form at this moment: 0 as he fought, 1 baked, 2 risen. */
    public static int form(float t) { return t >= at("scream") ? 2 : t >= at("bake") ? 1 : 0; }

    /** His eyes, not ours: the blood on the ground, his hand. */
    public static boolean pov(float t) { return t >= at("pov") && t < at("kneel_end"); }

    /** ...and his hand is up in front of them. */
    public static boolean hand(float t) { return pov(t) && t >= at("hand") - 2; }
}
