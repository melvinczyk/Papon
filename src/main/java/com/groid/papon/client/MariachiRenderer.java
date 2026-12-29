package com.groid.papon.client;

import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.MariachiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The band: each member at his own build (BandRole: wider, taller), holding only his own
 * instrument (the rig has all of them; the rest are hidden per entity, every frame, because the
 * baked model is shared): the singer's requinto, the coro's maraca and hand mic. The singer alone has
 * the microphone and the aviators; Gordo, the guitarron, alone has a chair (everyone else sleeps on
 * the floor). Speech bubbles for the count and the grumbling.
 */
public class MariachiRenderer extends GeoEntityRenderer<MariachiEntity> {
    private static final float SCALE = 1.12F;
    private static final String[] INSTRUMENTS = {"guitar", "vihuela", "guitarron", "trumpet", "violin", "requinto", "maraca", "hand_mic"};

    public MariachiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MariachiModel());
        this.shadowRadius = 0.6F;
        MariachiEntity.behind = MariachiModel::behind;
    }

    @Override
    public void preRender(PoseStack pose, MariachiEntity m, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer,
                          boolean reRender, float partialTick, int light, int overlay, float r, float g, float b, float a) {
        BandRole role = m.getRole();
        this.scaleWidth = SCALE * role.width;
        this.scaleHeight = SCALE * role.height;
        for (String inst : INSTRUMENTS) {
            boolean mine = (inst.equals(role.instrument) || role.coro() && inst.equals("hand_mic"))
                    && !m.isActor()              // the finale's: his trumpet hung in the air by his hand (2026-12-21, the user: "it's just floating")
                    && !(m.robbed() && inst.equals(m.getRole().instrument));                    // phase three: it is in the boss's hands
            model.getBone(inst).ifPresent(bone -> bone.setHidden(!mine));
            model.getBone(inst + "_floor").ifPresent(bone -> bone.setHidden(!mine));
        }
        com.groid.papon.boss.PaponBossEntity dying = m.isActor() || m.hired() ? null : DeathFx.boss();
        red = dying != null && role.singer() && com.groid.papon.boss.DeathScene.red(dying.getBossState(), dying.ticksInState());
        weeps = dying != null && com.groid.papon.boss.DeathCues.weeping(role, dying.getBossState(), dying.ticksInState());
        cried = m.tickCount + partialTick - MariachiModel.behind(m);
        tearful = role.ordinal();
        if (m.sob >= 0) { weeps = true; cried = m.sob; }
        boolean violin = role.instrument.equals("violin");
        model.getBone("bow").ifPresent(bone -> bone.setHidden(!violin));
        // El Requinto's band walks: no mic stand or chair carried about (Gordo naps on the ground)
        model.getBone("mic_stand").ifPresent(bone -> bone.setHidden(!role.singer() || m.hired() || m.isActor() || dying != null && com.groid.papon.boss.DeathCues.leftIt(dying.getBossState(), dying.ticksInState())));
        model.getBone("shades").ifPresent(bone -> bone.setHidden(!role.singer() || m.bare()));
        // only Gordo (the guitarron, the one who dozes off again) has a chair
        model.getBone("chair").ifPresent(bone -> bone.setHidden(!role.dozer() || m.hired()));
        super.preRender(pose, m, model, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }

    /** His blood on them; and that they are crying (boss/DeathScene). */
    private boolean red, weeps;
    /** His own clock, and his dice (client/Tears). */
    private float cried;
    private int tearful;

    @Override
    public void renderCubesOfBone(PoseStack pose, software.bernie.geckolib.cache.object.GeoBone bone, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        if (!Boxes.draw(pose, bone, buffer, light, overlay, r, g, b, a)) super.renderCubesOfBone(pose, bone, buffer, light, overlay, r, g, b, a);
        if (bone.isHidden()) return;
        if (red) Wounds.draw(pose, "red", bone.getName(), buffer, light, overlay, r, g, b, a);
        if (weeps && bone.getName().equals("body")) Wounds.tears(pose, cried, tearful, buffer, light, overlay, r, g, b, a);
    }

    /** In a cutscene always, seen or not: they are never caught starting (see BossRenderer.shouldRender). */
    @Override
    public boolean shouldRender(MariachiEntity m, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return Cinematic.isActive() && !m.hired() || super.shouldRender(m, frustum, x, y, z);
    }

    @Override
    public void render(MariachiEntity m, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // phase three's dark: the spill of the boss's spotlight (and the stage lamps) keeps the band in view
        float night = NightLight.night(partialTick);
        if (night > 0.3F) light = net.minecraft.client.renderer.LightTexture.pack(Math.max(GuardianFx.lit() ? 15 : Cinematic.isActive() ? 14 : 11, net.minecraft.client.renderer.LightTexture.block(light)),
                net.minecraft.client.renderer.LightTexture.sky(light));
        boolean lamp = !m.isActor() && !m.hired() && KeyLight.on(buffers);
        super.render(m, yaw, partialTick, pose, buffers, light);
        if (lamp) KeyLight.off(buffers);
        if (!m.isActor()) SpeechBubble.render(m, m.getSpeech(), 0.6F, pose, buffers, light, entityRenderDispatcher);
    }
}
