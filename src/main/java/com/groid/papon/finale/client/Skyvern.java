package com.groid.papon.finale.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Opposing Force's Skyvern is a head; its body and tail are twenty-odd entities that follow it about a server's world. A finale mob is one entity
 * drawn where it is told, so its body is drawn here with it, by its own mod's renderer, hung on the way it is flying: whenever a Skyvern of ours
 * (one with a clip on it) is drawn, in game and in the recording. All by reflection: the mod may not be there.
 */
@Mod.EventBusSubscriber(modid = com.groid.papon.PaponMod.MOD_ID, value = Dist.CLIENT)
public final class Skyvern {
    private Skyvern() {}

    static final String ID = "opposing_force:skyvern";
    /** Its links before the tail, how far apart they hang, and how high the middle of each is over where it stands. */
    private static final int LINKS = 13;
    private static final float GAP = 0.8F, MIDDLE = 0.41F;

    private record Now(String clip, float into) {}

    private static final Map<Entity, Now> NOW = new WeakHashMap<>();
    private static final Map<Entity, List<Entity>> BODY = new WeakHashMap<>();

    static void now(Entity e, String id, String clip, float into) { if (id.equals(ID)) NOW.put(e, new Now(clip, into)); }

    /** The way behind its head: {@code s} blocks back along it, from the middle of the head. */
    private static Vec3 way(String clip, float t, float s) {
        float k = Mth.clamp(s / 3.5F, 0, 1), len = clip.equals("glide") || clip.equals("idle") ? 80 : clip.equals("party") ? 64 : 40;
        k = k * k * (3 - 2 * k);
        float a = (t / len - s / 9.5F) * Mth.TWO_PI;
        return switch (clip) {
            case "glide" -> new Vec3(0.35 * k * Mth.sin(a), 0.22 * k * Mth.sin(a * 0.5F + (float) (t / len * Math.PI)), -s * 0.98);
            case "idle" -> new Vec3(0.8 * k * Mth.sin(a), 0.35 * k * Mth.sin(a + 1.4F), -s * 0.93);
            case "party" -> new Vec3(1.15 * k * Mth.sin(a), 1.15 * k * Mth.cos(a), -s * 0.80);
            // reared at the lens: its body up behind it and over, the tail curling away
            case "photo" -> {
                float u = ease(t / 12), w = s / 4.2F;
                yield new Vec3(u * 1.9 * (1 - Mth.cos(w)) * 0.8, u * 1.6 * Mth.sin(w * 0.9F), -s + u * (s - 3.2 * Mth.sin(s / 6.5F)));
            }
            default -> new Vec3(0.75 * k * Mth.sin(a), 0.6 * k * Mth.sin(a + 1.2F), -s * 0.93);
        };
    }

    private static float ease(float u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    @SubscribeEvent
    public static void onDrawn(RenderLivingEvent.Post<?, ?> ev) {
        Now n = NOW.get(ev.getEntity());
        if (n == null) return;
        List<Entity> body = BODY.computeIfAbsent(ev.getEntity(), Skyvern::grow);
        for (int i = 0; i < body.size(); i++) draw(body.get(i), n, i, ev.getEntity().tickCount, ev.getPartialTick(), ev.getPoseStack(), ev.getMultiBufferSource(), ev.getPackedLight());
    }

    private static List<Entity> grow(Entity head) {
        List<Entity> all = new ArrayList<>();
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("opposing_force", "skyvern_segment"));
        Entity back = Minecraft.getInstance().player;
        try {
            for (int i = 0; type != null && i <= LINKS; i++) {
                Entity e = type.create(head.level());
                if (e == null) continue;
                // arms on every fourth; whatever is behind it is somebody (the last has nobody: the tail)
                if (i % 4 == 1 && i < LINKS - 2) e.getClass().getMethod("setHasArms", boolean.class).invoke(e, true);
                if (i % 8 == 5) e.getClass().getMethod("setHasOffsetArms", boolean.class).invoke(e, true);
                if (i < LINKS && back != null) {
                    var f = MobRig.field(e.getClass(), "BACK_ENTITY_ID");
                    @SuppressWarnings("unchecked") var key = (net.minecraft.network.syncher.EntityDataAccessor<Integer>) f.get(null);
                    e.getEntityData().set(key, back.getId());
                }
                // each a little after the one ahead of it
                e.tickCount = head.tickCount + 3 * i - 400;
                e.getClass().getMethod("setupAnimationStates").invoke(e);
                all.add(e);
            }
        } catch (ReflectiveOperationException | RuntimeException x) {
            com.groid.papon.PaponMod.LOG.warn("[finale] the Skyvern has no body: {}", x.toString());
        }
        return all;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(Entity e, Now n, int i, int tick, float partial, PoseStack pose, MultiBufferSource to, int light) {
        float s = 0.55F + GAP * (i + 0.5F);
        Vec3 at = way(n.clip, n.into, s), d = way(n.clip, n.into, s - 0.3F).subtract(way(n.clip, n.into, s + 0.3F)).normalize();
        float yaw = (float) -Math.toDegrees(Math.atan2(d.x, d.z)), pitch = (float) -Math.toDegrees(Math.asin(d.y));
        e.tickCount = tick;
        e.setYRot(yaw);
        e.yRotO = yaw;
        e.setXRot(pitch);
        e.xRotO = pitch;
        // its renderer turns it about a point a block up, its middle hangs under that
        double r = Math.toRadians(pitch), y = Math.toRadians(yaw), hang = 1 - MIDDLE, over = -hang * Math.sin(r);
        pose.pushPose();
        pose.translate(at.x - Math.sin(y) * -over, at.y + MIDDLE - 1 + hang * Math.cos(r), at.z + Math.cos(y) * -over);
        ((EntityRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e)).render(e, yaw, partial, pose, to, light);
        pose.popPose();
    }
}
