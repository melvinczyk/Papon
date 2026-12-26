package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.HostScene;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.ShopScene;
import com.groid.papon.boss.StallScene;
import com.groid.papon.entity.npc.GerbinEntity;
import com.groid.papon.entity.npc.GerbinState;
import com.groid.papon.entity.npc.TacoNpc;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.groid.papon.entity.npc.VendorState;
import com.groid.papon.registry.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Chef Papon at his window ever after: the friendly TacoVendorEntity, drawn as the ghost who opened it (scene 8). The vendor's own rig has a painted face; so a boss who is in no
 * level stands in for him, on the vendor's clock and with his lines, and BossRenderer draws that: the same face, eyes, lips and voice as in every cutscene (boss/HostScene: his work).
 * Before any of it, the taquero in his disguise, the same way (boss/StallScene, 2026-12-26).
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HostPapon {
    private HostPapon() {}

    private static final class Host {
        PaponBossEntity him;
        /** How far he has turned to whoever is at the counter (degrees, + his left); Gerbin's clock, beside him with a present (-1: he is not). */
        float turn;
        int gerbin = -1;
    }

    private static final Map<TacoVendorEntity, Host> HOSTS = new WeakHashMap<>();
    private static final Map<PaponBossEntity, Host> BY_HIM = new WeakHashMap<>();

    /** What he is at, in the boss's terms, and how far into it: {@code [state, ticks]}. */
    private static int[] at(TacoVendorEntity v) {
        VendorState s = v.getVendorState();
        int t = v.ticksInState();
        if (v.isFriendly()) return new int[]{state(s).ordinal(), t};
        BossState b = switch (s) {
            case TAKING_ORDER -> v.getSpeech().contains(".vendor_order") ? BossState.STALL_GOT : BossState.STALL_ORDER;
            case COOKING -> t < StallScene.PASS * (v.taco() - 1) ? BossState.STALL_COOK : BossState.STALL_PLATE;
            case SERVING -> BossState.STALL_SERVE;
            case CLOSED -> BossState.STALL_SHUT;
            case OPENING -> BossState.STALL_OPEN;
            default -> BossState.STALL_IDLE;
        };
        if (b == BossState.STALL_GOT) t = v.speechAge();
        if (s == VendorState.COOKING) t = b == BossState.STALL_PLATE ? t - StallScene.PASS * Math.max(0, v.taco() - 1) : t % StallScene.PASS;
        return new int[]{b.ordinal(), t};
    }

    static BossState state(VendorState s) {
        return switch (s) {
            case COOKING -> BossState.P6_COOK;
            case SERVING -> BossState.P6_SERVE;
            case GREETING -> BossState.P6_GREET;
            default -> BossState.P6_HOST;
        };
    }

    private static Host of(TacoVendorEntity v) {
        Host h = HOSTS.computeIfAbsent(v, k -> new Host());
        if (h.him == null) {
            h.him = ModEntities.PAPON_BOSS.get().create(v.level());
            if (h.him == null) return null;
            BY_HIM.put(h.him, h);
        }
        if (h.him.tickCount != v.tickCount) {
            GerbinEntity g = v.level().getEntitiesOfClass(GerbinEntity.class, v.getBoundingBox().inflate(3), e -> e.getGerbinState() == GerbinState.GIVE).stream().findFirst().orElse(null);
            h.gerbin = g == null ? -1 : g.ticksInState();
        }
        int[] at = at(v);
        h.him.host(BossState.byId(at[0]), at[1], v.tickCount, v.position(), v.getYRot(), v.getSpeech(), v.speechAge());
        return h;
    }

    static void render(TacoVendorEntity v, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Host h = v.isInvisible() ? null : of(v);
        if (h == null) return;
        Minecraft mc = Minecraft.getInstance();
        mc.getEntityRenderDispatcher().getRenderer(h.him).render(h.him, v.getYRot(), partial, pose, buffers, light);
        card(v, v, pose, buffers);
    }

    /** What one of them in there says, along the front of the counter before him: over their heads it is up in the roof of the truck, or behind his hat. */
    static void card(TacoNpc who, TacoVendorEntity cook, PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 out = Vec3.directionFromRotation(0, cook.getYRot());
        // (nearly in the middle: beside him, up close, it was off the edge of the picture)
        Vec3 beside = who.position().subtract(cook.position()).multiply(1, 0, 1);
        beside = beside.subtract(out.scale(beside.dot(out)));
        Vec3 at = cook.position().add(out.scale(2.2)).add(beside.scale(0.3)), d = at.subtract(who.position());
        // (as big as it reads from the end of the line, and no bigger from up close)
        double far = mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        float size = (float) Mth.clamp(far / 6, 0.4, 1);
        pose.pushPose();
        pose.translate(d.x, d.y + 0.45 - who.getBbHeight() * size, d.z);
        pose.scale(size, size, size);
        SpeechBubble.render(who, who.getSpeech(), 0, pose, buffers, LightTexture.FULL_BRIGHT, mc.getEntityRenderDispatcher());
        pose.popPose();
    }

    // ------------------------------------------------------------------ his face (BossFace)

    private static boolean heard(PaponBossEntity him) {
        Host h = BY_HIM.get(him);
        return h != null && h.gerbin >= HostScene.HEARD && h.gerbin < HostScene.LET_IT_GO;
    }

    /** The look on him: the smirk he keeps for whoever beat him; pleased with himself over a taco; and nothing in it at all for a dishwasher who says "don't tell the boss". */
    static String look(PaponBossEntity him, int t) {
        if (heard(him)) return "blank";
        return switch (him.getBossState()) {
            case P6_COOK -> t < HostScene.CATCH - 14 ? "aura" : "smirk";
            case P6_SERVE -> t < HostScene.GIVE ? "smirk" : "warm";
            case P6_GREET -> "thrill";
            // a simple man selling tacos: all smiles, all ears; the fire has all of him; pleased with himself; and one look too long at whoever is at the back of the line
            case STALL_IDLE -> {
                int w = him.ticksInState() % StallScene.IDLE;
                yield w < 44 ? "sweet" : w < 100 ? "smile" : w < 130 ? "smirk" : w < 176 ? "smug" : "smile";
            }
            case STALL_ORDER -> t % StallScene.ORDER < 40 ? "sweet" : "wonder";
            case STALL_GOT -> "thrill";
            case STALL_COOK, STALL_PLATE -> t < 12 ? "smile" : t < StallScene.TOSS - 6 ? "stare" : t < StallScene.CATCH ? "smug" : "proud";
            case STALL_SERVE -> "sweet";
            case STALL_SHUT -> t < StallScene.shutAt() - 8 ? "warm" : "charm";
            case STALL_OPEN -> t < 26 ? "adored" : "thrill";
            default -> "aura";
        };
    }

    /** Where his eyes are, if not on you: over his shoulder at the griddle; on Gerbin. */
    static float[] eyes(PaponBossEntity him) {
        if (heard(him)) return new float[]{-1, -0.35F};
        int t = him.ticksInState();
        switch (him.getBossState()) {
            // down the line, one after another; the counter as it is wiped; and you
            case STALL_IDLE -> {
                int w = him.ticksInState() % StallScene.IDLE;
                return w < 40 || w >= 176 ? new float[]{0, -0.15F} : w < 96 ? new float[]{0.7F * Mth.sin((w - 44) * 0.24F), -0.6F} : w < 112 ? new float[]{-1, 0} : w < 130 ? new float[]{1, 0} : null;
            }
            case STALL_ORDER -> { return t % StallScene.ORDER < 44 ? new float[]{0, -0.45F} : new float[]{0.6F, 0.5F}; }
            case STALL_GOT -> { return new float[]{0, -0.4F}; }
            case STALL_COOK -> { return new float[]{0, -0.6F}; }
            case STALL_PLATE -> { return t < StallScene.TOSS ? new float[]{0, -0.6F} : t < StallScene.CATCH ? new float[]{-0.6F, 0.6F} : new float[]{-0.7F, 0.1F}; }
            case STALL_SERVE -> { return new float[]{0, t < StallScene.GIVE + 4 ? -0.5F : -0.3F}; }
            default -> {}
        }
        return him.getBossState() == BossState.P6_COOK && t > 5 && t < 24 ? new float[]{-1, 0.1F} : null;
    }

    /** All of him turned a little to whoever is looking at him; round to his fire; to Gerbin (degrees, + his left). */
    static float turn(PaponBossEntity him, float dt) {
        Host h = BY_HIM.get(him);
        if (h == null) return 0;
        Vec3 d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(him.position());
        float yaw = him.getYRot() * Mth.DEG_TO_RAD;
        double ahead = -d.x * Mth.sin(yaw) + d.z * Mth.cos(yaw), left = d.x * Mth.cos(yaw) + d.z * Mth.sin(yaw);
        int t = him.ticksInState();
        float want = d.lengthSqr() > 12 * 12 || ahead < 0.5 ? 0 : Mth.clamp((float) Math.atan2(left, ahead) * Mth.RAD_TO_DEG * 0.6F, -24, 24);
        if (him.getBossState() == BossState.P6_COOK && t > 3 && t < 24) want = -34;
        // (in his disguise he is there for whoever is at the counter; only between two of them does he look round at you)
        if (him.getBossState().stall()) want = him.getBossState() == BossState.STALL_IDLE && him.ticksInState() % StallScene.IDLE >= 130 ? want * 0.6F : 0;
        if (heard(him)) want = -20;
        h.turn += (want - h.turn) * (1 - (float) Math.exp(-dt * 0.22F));
        return h.turn;
    }

    // ------------------------------------------------------------------ his fire, his taco

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (TacoVendorEntity v : mc.level.getEntitiesOfClass(TacoVendorEntity.class, mc.player.getBoundingBox().inflate(48), e -> !e.isInvisible())) {
            Host h = HOSTS.get(v);
            if (h == null || h.him == null) continue;
            float t = v.ticksInState() + event.getPartialTick();
            Vec3 hand = BossRenderer.bonePos(h.him, "hand_r");
            if (!v.isFriendly()) {
                stall(event, v, h, hand);
                continue;
            }
            var near = mc.level.getNearestPlayer(v, 8);
            ShopFx.draw(event, v.position(), v.getYRot(), (window, turn) -> {
                TaleFx.Frame f = new TaleFx.Frame();
                ShopFx.air(f, v.tickCount + event.getPartialTick(), 1, 1);
                Vec3 you = near == null ? ShopScene.YOU.add(0, 1.1, -0.6) : near.getPosition(event.getPartialTick()).add(0, 1.0, 0).subtract(window).yRot(-turn);
                double[] o = hand == null ? null : HostScene.taco(h.him.getBossState(), t, hand.subtract(window).yRot(-turn), you);
                if (o != null) ShopFx.thing(f, com.groid.papon.registry.ModItems.TACOS.get(Mth.clamp(v.taco(), 0, 3)).getId().getPath().replace("taco_", "end_taco_"), ShopFx.to(new double[]{o[0], o[1], o[2], o[3], 0, 0.72 * o[5]}).rotateZ((float) o[4] * Mth.DEG_TO_RAD));
                return f;
            });
            mc.renderBuffers().bufferSource().endBatch();
        }
    }

    /** The taquero's: the taco on the griddle, over his shoulder, in his hand, in theirs. */
    private static void stall(RenderLevelStageEvent event, TacoVendorEntity v, Host h, @org.jetbrains.annotations.Nullable Vec3 hand) {
        if (hand == null || v.shutter(event.getPartialTick()) > 0.95F) return;
        ShopFx.draw(event, v.position(), v.getYRot(), (window, turn) -> {
            TaleFx.Frame f = new TaleFx.Frame();
            double[] o = StallScene.taco(h.him.getBossState(), h.him.ticksInState() + event.getPartialTick(), hand.subtract(window).yRot(-turn));
            if (o != null) ShopFx.thing(f, "end_taco", ShopFx.to(new double[]{o[0], o[1], o[2], o[3], 0, 0.72 * o[5]}).rotateZ((float) o[4] * Mth.DEG_TO_RAD));
            return f;
        });
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }
}
