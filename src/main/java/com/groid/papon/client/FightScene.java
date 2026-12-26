package com.groid.papon.client;

import com.groid.cine.client.CineScript;
import com.groid.cine.client.ClientScenes;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Shot;
import com.groid.cine.net.CineNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;

/**
 * The fight's cutscenes on the Cinematic Engine (2026-12-23, the user: the original shots, exactly, only on the engine). {@link Cinematic} works out
 * every shot as it always has and moves its marker by its own easing; this scene, run by the client itself while a cutscene is on, has the engine's
 * camera stand exactly where that marker is, every frame. Not for the QTEs, the duel, the dance and El Gigante's fist: those are played, not watched.
 * Only touched with an engine that has the hooks it needs ({@link Cinematic#ENGINE}).
 */
public final class FightScene implements CineScript {
    public static final String KEY = "papon_fight";
    /** Below 0: never a server scene's. */
    private static final int ID = -7401;
    private static final double AHEAD = 8;

    static void register() { ClientScenes.register(KEY, FightScene::new); }

    static boolean running() { return ClientScenes.running(KEY); }

    /** Another mod's scene is on: it has the screen. */
    static boolean taken() { return ClientScenes.running() && !running(); }

    static void start(Vec3 at, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        ClientScenes.start(new CineNet.Start(ID, KEY, -1, at, yaw, mc.level.getGameTime(), Integer.MAX_VALUE / 2, 0, 0, false));
    }

    static void stop() { ClientScenes.stop(ID); }

    /** The picture an entity at {@code eye} turned {@code yaw}, {@code pitch} sees, for the engine to stand at as it is. */
    static Shot seen(Vec3 eye, float yaw, float pitch, float fov, float roll) {
        // straight down has no heading of its own: a thousandth of a degree short of it keeps the one it has
        double y = Math.toRadians(yaw), p = Math.toRadians(Mth.clamp(pitch, -89.999F, 89.999F));
        Vec3 d = new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
        return new Shot(eye, eye.add(d.scale(AHEAD)), fov, roll, false, true, true);
    }

    @Override
    public Shot shot(SceneCtx c) { return frameShot(c, 1); }

    @Override
    public Shot frameShot(SceneCtx c, float partial) {
        Marker m = Cinematic.marker();
        if (m == null) return null;
        // as the game draws any entity it looks through (Camera.setup)
        return seen(new Vec3(Mth.lerp(partial, m.xo, m.getX()), Mth.lerp(partial, m.yo, m.getY()), Mth.lerp(partial, m.zo, m.getZ())),
                m.getViewYRot(partial), m.getViewXRot(partial), Cinematic.fov(partial), Cinematic.roll(partial));
    }

    @Override
    public boolean untouched(SceneCtx c) { return true; }

    /** The band is on the stage: its song plays through. */
    @Override
    public boolean keepsMusic(SceneCtx c) { return true; }

    @Override
    public boolean skippable(SceneCtx c) { return false; }

    /** Whatever else lives round here is not in the picture: something of another mod's hung in front of his face through his last line (2026-12-26). */
    @Override
    public boolean hides(SceneCtx c, net.minecraft.world.entity.Entity e) {
        return !(e instanceof net.minecraft.world.entity.player.Player) && !com.groid.papon.PaponMod.MOD_ID.equals(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).getNamespace());
    }

    /** Through his eyes you are what he sees; at the truck you are in the line. */
    @Override
    public boolean showSelf(SceneCtx c) { return Cinematic.showsYou(); }

    /** Over the engine's letterbox: the line, when there is no bubble in shot. */
    @Override
    public void hud(SceneCtx c, GuiGraphics g, int w, int h, float partial) { ClientEvents.povLine(g, w, h, partial); }

    @Override
    public String shotName(SceneCtx c) { return Cinematic.shotName(); }
}
