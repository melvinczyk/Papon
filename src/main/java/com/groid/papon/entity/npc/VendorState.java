package com.groid.papon.entity.npc;

/**
 * The Taco Truck vendor. Synced as its ordinal; durations of one-shot states equal their
 * animations' lengths in papon_npc.animation.json (0 = until something moves it on).
 *
 * <pre>
 * IDLE --> TAKING_ORDER --> COOKING --> SERVING --> IDLE ...      (each customer)
 *  |
 *  +--> INSPECTING --> the boss (boss/BossState.TRUCK)            (the Wandering Papon's coupon)
 *
 * Beaten, he is back at the window, friendly (TacoVendorEntity#reform): IDLE --> COOKING --> SERVING
 * for every taco ordered off his menu (free), and GREETING whoever he welcomes back.
 * </pre>
 * By night, and only before he has been beaten: IDLE --> CLOSED --> (dawn) OPENING --> IDLE.
 * FRAUD to RAGE: the unmasking when it was the vendor's own (before 2026-12-23), only read from old saves.
 * Append new states at the end: the ordinal is synced and the name is saved.
 */
public enum VendorState {
    IDLE(0),
    TAKING_ORDER(0),
    COOKING(0),
    SERVING(30),
    INSPECTING(2),
    FRAUD(60),
    FURIOUS(0),
    EXPOSED(60),
    UNMASK(100),
    REALIZE(60),
    RAGE(70),
    /** Reformed: a big wave and a welcome for the one who beat him. */
    GREETING(50),
    /** Night: his word, the shutter down, and nobody gets anything till the morning (2026-12-26, the user: the fight is to begin by day). */
    CLOSED(0),
    /** Morning: the shutter up. */
    OPENING(100);

    public final int duration;

    VendorState(int duration) { this.duration = duration; }

    /** From the fraud until he turns into the boss. */
    public boolean unmasking() { return this == FRAUD || this == FURIOUS || this == EXPOSED || this == UNMASK || this == REALIZE || this == RAGE; }

    public static VendorState byId(int id) {
        VendorState[] all = values();
        return id >= 0 && id < all.length ? all[id] : IDLE;
    }
}
