package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.DeathScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.List;

/**
 * You, in his last scene (boss/DeathScene.you): everyone who is there sees themselves, on the one mark and in the one pose, their own skin and what they are wearing, a
 * weapon let down in the right hand where the scene has one. Drawn as QtePlayerPose draws a held player: the vanilla model, posed between its setupAnim and its draw.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class EndPose {
    private EndPose() {}

    private static Field layers;
    private static boolean broken;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (broken || event.isCanceled() || !(event.getEntity() instanceof AbstractClientPlayer p) || p != Minecraft.getInstance().player) return;
        DeathScene.You y = Cinematic.you();
        Vec3 mark = y == null ? null : Cinematic.yourMark();
        if (mark == null) return;
        try {
            draw(event, p, y, mark.subtract(p.getPosition(event.getPartialTick())));
            event.setCanceled(true);
            Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(false);         // (it would lie where you really stand: ClientEvents.shadow)
        } catch (Throwable e) {
            broken = true;
            PaponMod.LOG.warn("[papon] your pose in the last scene off: {}", e.toString());
        }
    }

    @SuppressWarnings("unchecked")
    private static void draw(RenderPlayerEvent.Pre event, AbstractClientPlayer p, DeathScene.You y, Vec3 off) throws IllegalAccessException {
        var renderer = event.getRenderer();
        var pose = event.getPoseStack();
        var buffers = event.getMultiBufferSource();
        float partial = event.getPartialTick(), age = p.tickCount + partial;
        // (lit where you are seen, not where you really stand: from a dark corner you were a black shape in every shot)
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(p.level(), net.minecraft.core.BlockPos.containing(p.getPosition(partial).add(off).add(0, 1.62, 0)));
        if (NightLight.night(partial) > 0.3F) light = net.minecraft.client.renderer.LightTexture.pack(Math.max(7, net.minecraft.client.renderer.LightTexture.block(light)), net.minecraft.client.renderer.LightTexture.sky(light));          // (and no less than the drawing gives you: tools/fight_draw.py yourself)
        PlayerModel<AbstractClientPlayer> m = renderer.getModel();
        pose.pushPose();
        pose.translate(off.x, off.y - y.drop(), off.z);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180F - y.yaw() - Cinematic.turned()));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-y.lean()));
        pose.scale(-1, -1, 1);
        pose.scale(0.9375F, 0.9375F, 0.9375F);
        pose.translate(0, -1.501F, 0);
        m.setAllVisible(true);
        m.crouching = false;
        m.riding = false;
        m.young = false;
        m.attackTime = 0;
        m.leftArmPose = m.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        m.prepareMobModel(p, 0, 0, partial);
        m.setupAnim(p, 0, 0, age, y.head(), y.pitch());
        arm(m.rightArm, y.right());
        arm(m.leftArm, y.left());
        m.rightLeg.xRot = y.legR() * Mth.DEG_TO_RAD;
        m.leftLeg.xRot = y.legL() * Mth.DEG_TO_RAD;
        if (y.legR() < -60 && y.legL() < -60) {                // sat down: knees a little apart
            m.rightLeg.yRot = 0.16F;
            m.leftLeg.yRot = -0.16F;
        }
        m.hat.copyFrom(m.head);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.jacket.copyFrom(m.body);
        // (what he sees where you stand is a shape: you, and no light on you: boss/DeathScene.warrior)
        boolean smoke = Cinematic.warrior();
        if (smoke && buffers instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource all) { all.endBatch(); com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.07F, 0.07F, 0.075F, 1); }
        boolean lamp = KeyLight.on(buffers);
        m.renderToBuffer(pose, buffers.getBuffer(m.renderType(renderer.getTextureLocation(p))), light, LivingEntityRenderer.getOverlayCoords(p, 0F), 1F, 1F, 1F, 1F);
        if (layers == null) layers = ObfuscationReflectionHelper.findField(LivingEntityRenderer.class, "f_115291_");
        for (RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> layer : (List<RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>>) layers.get(renderer)) {
            // (what you had in your hand stuck out of the taco)
            if (Cinematic.atShop() && layer instanceof net.minecraft.client.renderer.entity.layers.ItemInHandLayer) continue;
            layer.render(pose, buffers, light, p, 0, 0, partial, age, y.head(), y.pitch());
        }
        pose.popPose();
        if (lamp) KeyLight.off(buffers);
        if (smoke && buffers instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource all) { all.endBatch(); com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1); }
    }

    private static void arm(ModelPart a, float[] turn) {
        a.xRot = turn[0] * Mth.DEG_TO_RAD;
        a.yRot = turn[1] * Mth.DEG_TO_RAD;
        a.zRot = turn[2] * Mth.DEG_TO_RAD;
    }
}
