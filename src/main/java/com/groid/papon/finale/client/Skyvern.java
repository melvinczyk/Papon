package com.groid.papon.finale.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;

/**
 * Opposing Force's Skyvern is a head; its body and tail are entities of their own that follow it about a server's world. In the finale each is one of the cast ({@code sky0..}), put on
 * the way the head has flown (finale/Sky), as its mod does it (2026-12-22, the user: "it doesnt look like the way it does when it flies in game"); here each is told which piece it is: a
 * clip's name. All by reflection: the mod may not be there.
 */
public final class Skyvern {
    private Skyvern() {}

    public static final String ID = "opposing_force:skyvern", SEGMENT = "opposing_force:skyvern_segment";

    /** {@code doing}: "body", "arms", "arms2" (the other way round), "tail", then @ and since when. */
    static void dress(Entity e, String doing) throws ReflectiveOperationException {
        String part = doing.substring(0, doing.indexOf('@'));
        Entity back = Minecraft.getInstance().player;
        e.setPose(net.minecraft.world.entity.Pose.STANDING);
        e.getClass().getMethod("setHasArms", boolean.class).invoke(e, part.startsWith("arms"));
        e.getClass().getMethod("setHasOffsetArms", boolean.class).invoke(e, part.equals("arms2"));
        // whatever has somebody behind it is a piece of the body; the last has nobody: the tail
        @SuppressWarnings("unchecked") var key = (EntityDataAccessor<Integer>) MobRig.field(e.getClass(), "BACK_ENTITY_ID").get(null);
        e.getEntityData().set(key, part.equals("tail") || back == null ? -1 : back.getId());
        e.getClass().getMethod("setupAnimationStates").invoke(e);
    }
}
