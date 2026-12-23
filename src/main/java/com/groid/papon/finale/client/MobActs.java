package com.groid.papon.finale.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.RenderUtils;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the pack's mobs do at the party (2026-12-21, the user: the mobs "are static"): the same code acts them in the game ({@link LineCast})
 * and records them for the animatic (client/dev/MobCapture), so what is approved is what plays. A mob is ticked as if it lived (NoAI: most
 * mods start their idle there), and does a {@link Clip}: one of its mod's own named animations (GeckoLib's by name, vanilla's by the
 * AnimationState field), or its ordinary idle with some of its bones turned by us ({@link Bend}).
 */
public final class MobActs {
    private MobActs() {}

    /** A bone's turn by the ticks into the clip, degrees, on top of what its own animation gives it. */
    public record Bend(String bone, float rx, float ry, float rz, Curve k) {}

    @FunctionalInterface
    public interface Curve { float at(float ticks); }

    /**
     * {@code geo}: a GeckoLib animation's name; {@code state}: an AnimationState field; both null: its own idle. {@code length} ticks (0: the
     * animation's own); played round and round, or once and held.
     */
    public record Clip(@Nullable String geo, @Nullable String state, List<Bend> bends, int length, boolean loop, float walk, @Nullable Pose pose) {
        public Clip(@Nullable String geo, @Nullable String state, List<Bend> bends, int length, boolean loop, float walk) { this(geo, state, bends, length, loop, walk, null); }

        /** The same, posed over it. */
        public Clip with(Pose p) { return new Clip(geo, state, bends, length, loop, walk, p); }
    }

    /** A whole body posed on its skeleton (MobRig) by the ticks into the clip, over its own animation. */
    @FunctionalInterface
    public interface Pose { void at(MobRig r, float ticks); }

    /** What each does besides "idle" and "walk": by its id, by the clip's name in the blocking. */
    public static final Map<String, Map<String, Clip>> CLIPS = new HashMap<>();

    // ------------------------------------------------------------------ who does what (docs/FINALE_ACT4.md)

    /** There by {@code a}..{@code b}, eased, and stays. */
    private static Curve to(float a, float b) { return t -> { float u = Mth.clamp((t - a) / (b - a), 0, 1); return u * u * (3 - 2 * u); }; }

    /** There by {@code b}, back between {@code c} and {@code d}. */
    private static Curve there(float a, float b, float c, float d) { Curve in = to(a, b), out = to(c, d); return t -> in.at(t) * (1 - out.at(t)); }

    /** Round and round, {@code n} whole times in {@code len} ticks: -1 .. 1. */
    private static Curve wave(float len, int n, float phase) { return t -> Mth.sin((t / len * n + phase) * Mth.TWO_PI); }

    /** The same, only its upper half: nods, taps, laughs. */
    private static Curve taps(float len, int n) { return t -> Math.max(0, Mth.sin(t / len * n * Mth.TWO_PI)); }

    private static final Curve ON = t -> 1;

    private static Bend b(String bone, double rx, double ry, double rz, Curve k) { return new Bend(bone, (float) rx, (float) ry, (float) rz, k); }

    /** Its own idle with bones turned by us: round and round. */
    private static Clip loop(int len, Bend... b) { return new Clip(null, null, List.of(b), len, true, 0); }

    /** The same, once, and held. */
    private static Clip once(int len, Bend... b) { return new Clip(null, null, List.of(b), len, false, 0); }

    /** One of Mutant More's own ({@link MutantMore}), once. */
    static Clip own(String state, int len) { return new Clip(null, state, List.of(), len, false, 0); }

    /** One of its mod's own animations: round and round, or once and held. */
    private static Clip geo(String name, int len, boolean loop) { return new Clip(name, null, List.of(), len, loop, 0); }

    private static void put(String id, Object... c) {
        Map<String, Clip> m = new LinkedHashMap<>();
        for (int i = 0; i < c.length; i += 2) m.put((String) c[i], (Clip) c[i + 1]);
        CLIPS.put(id, m);
    }

    static {
        // vanilla bones: rx - swings an arm forward and up, rx + drops a head; the right arm's rz + is out to its side, the left's -
        put("hadean_breathe:hadean_enforcer",
                // on a chair, his head in what happened to him; and a hand on somebody's back
                "sad", once(24, b("right_leg", -84, 9, 0, ON), b("left_leg", -84, -9, 0, ON), b("head", 34, 0, 0, to(4, 18)), b("body", 9, 0, 0, to(2, 20)), b("right_arm", -10, 0, 0, to(4, 20)), b("left_arm", -10, 0, 0, to(4, 20))),
                "wrestle", loop(40, b("right_arm", -64, -22, 0, ON), b("left_arm", -24, 0, -10, ON), b("body", 14, 0, 0, ON), b("body", 0, 0, 3, wave(40, 4, 0)), b("head", 4, 0, 5, wave(40, 3, 0.2F))),
                "sitpat", loop(40, b("right_leg", -84, 9, 0, ON), b("left_leg", -84, -9, 0, ON), b("right_arm", -78, 34, 0, ON), b("right_arm", 10, 0, 0, taps(40, 3)), b("left_arm", -30, 0, 0, ON), b("head", 10, 24, 0, ON), b("body", 6, 8, 0, ON)),
                // down on one knee before his king, a fist to his chest, his head bowed; and up at him
                "kneel", loop(80, b("right_leg", 64, 0, 0, ON), b("left_leg", -72, 0, 0, ON), b("body", 8, 0, 0, ON), b("head", 28, 0, 0, ON), b("head", 3, 0, 0, wave(80, 1, 0)), b("right_arm", -62, -46, 0, ON), b("left_arm", -34, 0, -4, ON)),
                "kneelglad", once(60, b("right_leg", 64, 0, 0, ON), b("left_leg", -72, 0, 0, ON), b("body", 8, 0, 0, ON), b("head", 28, 0, 0, t -> 1 - to(4, 20).at(t)), b("head", -26, 0, 5, to(4, 20)), b("right_arm", -62, -46, 0, ON), b("left_arm", -34, 0, -4, ON)),
                // his fist to his chest, and down, before his king
                "bow", once(50, b("head", 32, 0, 0, to(6, 24)), b("body", 20, 0, 0, to(4, 28)), b("right_arm", -62, -46, 0, to(0, 16)), b("left_arm", -8, 0, -4, to(4, 20))),
                // and up again to look at him
                "glad", once(60, b("head", 32, 0, 0, t -> 1 - to(2, 24).at(t)), b("head", -10, 0, 6, to(8, 28)), b("body", 20, 0, 0, t -> 1 - to(0, 24).at(t)), b("right_arm", -62, -46, 0, ON), b("right_arm", 6, 0, 0, wave(60, 2, 0))),
                "pat", loop(40, b("right_arm", -70, -12, 0, ON), b("right_arm", 12, 0, 0, taps(40, 4)), b("head", 12, -10, 0, ON)));
        // (2026-12-22) Orion: weary and easy; his sword up to somebody
        put("legendary_monsters:posessed_paladin",
                // on a chair, knees bent; talking there
                "sit", loop(80, b("rightLeg", -86, 10, 0, ON), b("leftLeg", -86, -10, 0, ON), b("middleright", 84, 0, 0, ON), b("middle", 84, 0, 0, ON), b("head", 4, 0, 5, ON), b("head", 0, 5, 0, wave(80, 1, 0)), b("leftArm", -34, 0, 0, ON)),
                "sittalk", loop(60, b("rightLeg", -86, 10, 0, ON), b("leftLeg", -86, -10, 0, ON), b("middleright", 84, 0, 0, ON), b("middle", 84, 0, 0, ON), b("head", 5, 0, 0, taps(60, 4)), b("head", 0, 6, 5, ON), b("leftArm", -52, 0, -10, ON), b("leftArm", 10, 0, 0, wave(60, 2, 0))),
                "talk", loop(60, b("head", 5, 0, 0, taps(60, 4)), b("head", 0, 6, 5, ON), b("leftArm", -28, 0, -14, ON), b("leftArm", 10, 0, 0, wave(60, 2, 0))),
                "listen", loop(80, b("head", 4, 0, 7, ON), b("head", 0, 4, 0, wave(80, 1, 0))),
                "raise", once(60, b("leftArm", -118, 0, -12, to(2, 14)), b("head", -8, 0, 0, to(4, 14)), b("leftArm", 5, 0, 0, wave(60, 2, 0))));
        put("minecraft:wither",
                "talk", loop(60, b("center_head", 7, 0, 0, taps(60, 5)), b("right_head", 6, 24, 0, ON), b("left_head", 6, -24, 0, ON), b("right_head", 3, 0, 0, wave(60, 2, 0))),
                "sad", once(30, b("center_head", 34, 0, 0, to(8, 24)), b("right_head", 38, 0, 0, to(2, 18)), b("left_head", 38, 0, 0, to(5, 21)), b("ribcage", 6, 0, 0, to(4, 26))),
                "up", once(14, b("center_head", -16, 0, 0, to(6, 12)), b("right_head", -12, 0, 0, to(0, 6)), b("left_head", -12, 0, 0, to(3, 9))),
                "hug", loop(80, b("center_head", 20, 0, 6, ON), b("right_head", 20, -34, 14, ON), b("left_head", 20, 34, -14, ON), b("center_head", 0, 0, 4, wave(80, 1, 0))));
        put("legendary_monsters:cloud_golem",
                "sad", once(30, b("head", 32, 0, 0, to(6, 24)), b("body", 10, 0, 0, to(4, 26))),
                "yeah", once(30, b("head", 32, 0, 0, ON), b("body", 10, 0, 0, ON), b("head", 12, 0, 0, there(2, 7, 9, 15))),
                "hug", loop(80, b("right_arm", -58, -30, 0, ON), b("left_arm", -58, 30, 0, ON), b("head", 14, 0, 9, ON), b("body", 0, 0, 3, wave(80, 1, 0))));
        put("twilightforest:minoshroom",
                "sad", once(30, b("head", 34, 0, 0, to(6, 22)), b("hat", 34, 0, 0, to(6, 22)), b("rightArm", -26, 0, 0, to(4, 22)), b("leftArm", -26, 0, 0, to(4, 22))),
                "yeah", once(30, b("head", 34, 0, 0, ON), b("head", 12, 0, 0, there(2, 7, 9, 15)), b("rightArm", -26, 0, 0, ON), b("leftArm", -26, 0, 0, ON)),
                "look", once(30, b("head", 4, 54, 0, there(0, 8, 22, 30))),
                "hug", loop(80, b("rightArm", -78, -26, 0, ON), b("leftArm", -78, 26, 0, ON), b("head", 16, 0, -10, ON), b("head", 0, 0, 3, wave(80, 1, 0.3F))));
        put("minecraft:zombie",
                "stand", loop(80, b("rightArm", 78, 0, 4, ON), b("leftArm", 78, 0, -4, ON), b("rightArm", 3, 0, 0, wave(80, 1, 0)), b("head", 0, 9, 0, wave(80, 1, 0))),
                // off with the hand across the chest and down
                "bow", once(50, b("rightArm", 40, -30, 0, there(2, 10, 36, 48)), b("leftArm", 96, 0, -26, there(2, 10, 36, 48)), b("rightArm", 78, 0, 4, t -> 1 - to(2, 10).at(t) + to(36, 48).at(t)),
                        b("leftArm", 78, 0, -4, t -> 1 - to(2, 10).at(t) + to(36, 48).at(t)), b("head", 26, 0, 0, there(6, 14, 34, 46))));
        put("cataclysm:netherite_monstrosity",
                // down at himself; up again, at nobody
                "lookdown", once(44, b("head", 40, 0, 0, there(2, 12, 30, 38)), b("leftarmjoint", -26, 0, -6, there(4, 14, 30, 40)), b("rightarmjoint", -26, 0, 6, there(4, 14, 30, 40)), b("jaw", 14, 0, 0, there(16, 20, 60, 70))),
                "sneak", loop(40, b("head", -6, 30, 0, wave(40, 1, 0)), b("rightarmjoint", -20, 0, 10, ON), b("leftarmjoint", -20, 0, -10, ON)));
        put("twilightforest:lich",
                "talk", loop(60, b("rightArm", -76, -8, 0, ON), b("rightArm", 9, 0, 0, taps(60, 4)), b("head", 0, 9, 0, wave(60, 3, 0)), b("hat", 0, 9, 0, wave(60, 3, 0)), b("collar", 0, 0, 0, ON)),
                "wait", loop(80, b("rightArm", -44, -36, 0, ON), b("leftArm", -44, 36, 0, ON), b("head", 3, 14, 0, wave(80, 1, 0)), b("hat", 3, 14, 0, wave(80, 1, 0))));
        put("twilightforest:snow_queen",
                "wait", loop(80, b("rightArm", -44, -36, 0, ON), b("leftArm", -44, 36, 0, ON), b("head", -6, 12, 6, wave(80, 1, 0.2F))),
                // the cork: thumbs on the bottle; gone; a hand to her mouth
                "cork", once(50, b("rightArm", -62, -26, 0, t -> 1 - 0.3F * to(26, 34).at(t)), b("leftArm", -62, 26, 0, t -> 1 - to(26, 34).at(t)), b("leftArm", -126, 30, 0, to(28, 38)), b("head", 14, 0, 0, t -> 1 - to(22, 26).at(t)), b("head", -10, 0, 0, to(24, 28))));
        put("twilightforest:alpha_yeti", "wait", loop(80, b("head", 4, 16, 0, wave(80, 1, 0)), b("rightArm", 6, 0, 5, wave(80, 1, 0.2F)), b("leftArm", 6, 0, -5, wave(80, 1, 0.6F))));
        put("twilightforest:kobold",
                "wave", loop(40, b("rightArm", -160, 0, 10, ON), b("rightArm", 0, 0, 22, wave(40, 3, 0)), b("head", -10, 0, 8, ON), b("jaw", 18, 0, 0, taps(40, 2))),
                "stand", loop(80, b("head", 0, 16, 0, wave(80, 1, 0)), b("rightArm", 6, 0, 3, wave(80, 2, 0)), b("jaw", 6, 0, 0, taps(80, 3))),
                "cheer", loop(40, b("rightArm", -158, 0, 14, ON), b("leftArm", -158, 0, -14, ON), b("rightArm", 16, 0, 0, wave(40, 3, 0)), b("leftArm", 16, 0, 0, wave(40, 3, 0.5F)), b("jaw", 24, 0, 0, ON)),
                "scream", loop(20, b("rightArm", -150, 0, 26, ON), b("leftArm", -150, 0, -26, ON), b("jaw", 40, 0, 0, ON), b("head", -14, 0, 0, ON), b("head", 0, 7, 0, wave(20, 4, 0))),
                // the hands to its hips, chin away
                "offended", once(40, b("rightArm", -18, 0, 34, to(6, 14)), b("leftArm", -18, 0, -34, to(6, 14)), b("head", -12, 44, 0, to(8, 18)), b("jaw", 20, 0, 0, there(0, 4, 8, 14))),
                // holding a drink up over its head
                "hold", loop(60, b("rightArm", -148, -10, 0, ON), b("leftArm", -148, 10, 0, ON), b("head", -34, 0, 0, ON), b("rightArm", 3, 0, 0, wave(60, 1, 0)), b("leftArm", 3, 0, 0, wave(60, 1, 0))));
        put("cataclysm:scylla",
                // a finger up to the lips, slowly, the eyes on the thing asleep
                "stroke", loop(80, b("r_arm", -52, -10, 0, ON), b("r_arm", 9, 9, 0, wave(80, 2, 0)), b("r_arm2", -20, 0, 0, ON), b("head", 20, 0, 5, ON)),
                "shh", once(60, b("r_arm", -92, -34, 0, to(6, 20)), b("r_arm2", -62, 0, 0, to(6, 20)), b("head", 6, -12, 0, to(10, 26))));
        put("cataclysm:maledictus",
                // alone in the pit, very slowly
                "headbang", loop(80, b("head", 34, 0, 0, t -> 0.5F - 0.5F * Mth.cos(t / 80 * 2 * Mth.TWO_PI)), b("body", 9, 0, 0, t -> 0.5F - 0.5F * Mth.cos((t / 80 * 2 - 0.06F) * Mth.TWO_PI))),
                "drink", loop(80, b("head", -8, 14, 0, wave(80, 1, 0))),
                "nod", loop(80, b("head", 0, -18, 0, ON), b("head", 12, 0, 0, taps(80, 3))));
        put("cataclysm:the_harbinger",
                // the head from side to side of him, and back up; taken aback
                "scan", loop(80, b("main_head", 6, 0, 0, ON), b("main_head", 0, 22, 0, wave(80, 1, 0)), b("righthead", 0, 16, 0, wave(80, 2, 0)), b("lefthead", 0, 16, 0, wave(80, 2, 0.5F))),
                "hugged", loop(80, b("main_head", 10, 0, 16, ON), b("main_head", 0, 0, 4, wave(80, 2, 0)), b("righthead", 14, -14, 0, ON), b("lefthead", 14, 14, 0, ON)),
                "laugh", loop(40, b("main_head", -12, 0, 0, ON), b("main_head", 7, 0, 0, wave(40, 6, 0)), b("jaw", 22, 0, 0, t -> 0.5F + 0.5F * Mth.sin(t / 40 * 6 * Mth.TWO_PI)), b("righthead", 8, -12, 0, wave(40, 3, 0)), b("lefthead", 8, 12, 0, wave(40, 3, 0.5F))));
        put("mutantmonsters:mutant_zombie", "laugh", loop(40, b("head", -16, 0, 0, ON), b("head", 8, 0, 0, wave(40, 6, 0)), b("waist", 4, 0, 0, wave(40, 6, 0.1F)), b("arm1", -30, 0, 0, ON)));
        put("minecraft:warden",
                "listen", loop(80, b("head", 6, 24, 8, wave(80, 1, 0)), b("body", 0, 4, 0, wave(80, 1, 0))),
                // the coat over one arm
                "leave", new Clip(null, null, List.of(b("right_arm", -52, -12, 0, ON), b("head", 16, 0, 0, ON)), 40, true, 0.4716F));
        put("alexscaves:tremorzilla",
                // his tail keeps time all by itself
                "tail", loop(26, b("tail1", 0, 20, 0, wave(26, 1, 0)), b("tail2", 0, 26, 0, wave(26, 1, -0.12F)), b("tail3", 0, 28, 0, wave(26, 1, -0.24F)), b("tail4", 0, 30, 0, wave(26, 1, -0.36F)), b("neck", 16, 0, 0, ON), b("head", 8, 0, 0, ON)),
                "peek", loop(80, b("neck", 14, 0, 0, ON), b("head", 0, 3, 3, wave(80, 1, 0)), b("jaw", 4, 0, 0, wave(80, 1, 0.3F))),
                // dancing: all of him, side to side
                "dance", loop(52, b("tail1", 0, 26, 0, wave(52, 2, 0)), b("tail2", 0, 24, 0, wave(52, 2, -0.12F)), b("tail3", 0, 26, 0, wave(52, 2, -0.24F)), b("tail4", 0, 28, 0, wave(52, 2, -0.36F)), b("neck", 6, 0, 10, wave(52, 2, 0.25F)),
                        b("head", 9, 0, 0, taps(52, 4)), b("head", 0, 0, 9, wave(52, 2, 0.3F)), b("chest", 0, 5, 5, wave(52, 2, 0.25F)), b("leftArm", -34, 0, -12, ON), b("rightArm", -34, 0, 12, ON), b("leftArm", 16, 0, 0, wave(52, 2, 0)), b("rightArm", 16, 0, 0, wave(52, 2, 0.5F))),
                // what was that? Stock still, the head round over his shoulder
                "caught", once(50, b("neck", 0, 34, 0, to(10, 24)), b("head", 4, 36, 0, to(12, 26)), b("jaw", 16, 0, 0, to(2, 8)), b("leftArm", -40, 0, -6, to(0, 8)), b("rightArm", -40, 0, 6, to(0, 8))),
                // putting it back
                "push", loop(60, b("leftArm", -82, 0, 6, ON), b("rightArm", -82, 0, -6, ON), b("chest", 12, 0, 0, ON), b("neck", 22, 0, 0, ON), b("head", 12, 0, 0, ON), b("chest", 3, 0, 0, wave(60, 2, 0)), b("tail1", 0, 6, 0, wave(60, 1, 0)), b("tail2", 0, 8, 0, wave(60, 1, -0.1F))),
                // his father has seen it
                "shame", once(60, b("neck", 40, 0, 0, to(4, 30)), b("head", 36, 0, 0, to(8, 34)), b("chest", 10, 0, 0, to(2, 30)), b("leftArm", -20, 0, 14, to(6, 30)), b("rightArm", -20, 0, -14, to(6, 30)), b("tail1", 0, 16, 0, to(6, 40)), b("tail2", 0, 26, 0, to(8, 42)), b("tail3", 0, 30, 0, to(10, 44)), b("tail4", 0, 32, 0, to(12, 46))));
        // the Drowned Father (Ben's Titans; he never speaks): looks down at him; and a hand on his head
        put("benstitans:dagonzilla",
                "stern", loop(80, b("neck", 26, 0, 0, ON), b("head", 26, 0, 0, ON), b("head", 0, 3, 0, wave(80, 1, 0)), b("jaw", 5, 0, 0, wave(80, 1, 0.3F))),
                "sigh", once(60, b("neck", 26, 0, 0, ON), b("head", 26, 0, 0, ON), b("chest", -5, 0, 0, there(2, 16, 22, 40)), b("jaw", 20, 0, 0, there(16, 24, 34, 46)), b("head", 0, 16, 0, wave(60, 2, 0))),
                "pat", loop(40, b("neck", 22, 0, 0, ON), b("head", 24, 0, 6, ON), b("rightArm", -72, 0, 0, ON), b("rightArm", 10, 0, 0, wave(40, 2, 0))));
        put("legendary_monsters:the_obliterator",
                "shy", once(40, b("head", 20, 0, 0, to(2, 14)), b("right_arm", -14, 0, 0, to(4, 16)), b("left_arm", -14, 0, 0, to(4, 16))),
                "open", once(40, b("right_arm", -48, 0, 44, to(0, 16)), b("left_arm", -48, 0, -44, to(0, 16)), b("body", 0, 0, 0, ON)),
                "hug", loop(80, b("right_arm", -76, -30, 6, ON), b("left_arm", -76, 30, -6, ON), b("body", 5, 0, 0, ON), b("body", 0, 0, 3, wave(80, 2, 0))),
                "peek", once(30, b("head", 24, 0, 0, to(2, 12))), "scream", loop(20, b("head", -20, 0, 0, ON), b("head", 0, 8, 0, wave(20, 4, 0)), b("right_arm", -140, 0, 26, ON), b("left_arm", -140, 0, -26, ON)));
        // GeckoLib's: the animations their own mods gave them
        put("roaring:roaring_knight", "play", geo("animation.roaring_knight.swing", 40, true), "aura", geo("animation.roaring_knight.aura_farm", 140, false), "point", geo("animation.roaring_knight.point", 140, false));
        put("enemyexpansion:troll", "bowl", geo("attack", 10, false), "roar", geo("roar", 20, true));
        put("skarrier_mobs:bowlder", "spin", geo("attack_spin", 41, true));
        put("skarrier_mobs:gorger", "eat", geo("attack", 30, false));
        put("enemyexpansion:meature", "bobble", geo("bobble", 20, true));
        put("netherman:azazel", "wheel", geo("wheel", 90, true), "shocked", geo("defence_stun", 100, true));
        put("groidcinematics:paimon", "dust", geo("ash_form", 100, false), "rise", geo("dust_rise", 60, false), "guard", geo("guard", 20, false), "talk", geo("idle", 80, true));
        put("fromtheshadows:nehemoth", "growl", geo("animation.nehemoth.growl", 60, true));
    }

    /** How hard its legs go in a recorded walk: a stroll (0.12 blocks a tick, by vanilla's rule and {@link LineCast}'s), two whole rounds in 40 ticks. */
    static final float STROLL = (float) (4 * Math.PI / 40 / 0.6662);

    private static final Clip IDLE = new Clip(null, null, List.of(), 80, true, 0), WALK = new Clip(null, null, List.of(), 40, true, STROLL);

    static { MobMoves.fill(CLIPS); }

    public static Clip clip(String id, String name) {
        Map<String, Clip> its = CLIPS.getOrDefault(id, Map.of());
        Clip c = its.get(name);
        // (another of its dances, another way of standing about: the first, if it has no other)
        if (c == null && (name.startsWith("party") || name.startsWith("idle"))) c = its.get(name.startsWith("party") ? "party" : "idle");
        return c != null ? c : name.equals("walk") ? WALK : IDLE;
    }

    /** The clips to record of a mob. */
    public static Map<String, Clip> all(String id) {
        Map<String, Clip> m = new LinkedHashMap<>();
        m.put("idle", clip(id, "idle"));
        m.put("walk", clip(id, "walk"));
        m.putAll(CLIPS.getOrDefault(id, Map.of()));
        return m;
    }

    // ------------------------------------------------------------------ living

    private static final Set<String> DEAD = new HashSet<>();
    private static final Map<net.minecraft.world.entity.EntityType<?>, String> TYPES = new java.util.IdentityHashMap<>();

    /** What it is, by its id. */
    static String type(Entity e) { return TYPES.computeIfAbsent(e.getType(), t -> net.minecraft.world.entity.EntityType.getKey(t).toString()); }

    /** One tick of its life where it stands: its own tick, then back where it was, unmoved, unhurt. */
    public static void tick(Entity e) {
        String type = type(e);
        Vec3 at = e.position();
        float yaw = e.getYRot(), pitch = e.getXRot();
        // (the Sun Spirit looks at every block round it for water, every tick: as much time as sixty of the crowd. Its flames now and then are all of that that shows)
        if (DEAD.contains(type) || type.equals("aether:sun_spirit") && e.tickCount % 6 != 0) { e.tickCount++; return; }
        int was = e.tickCount;
        try {
            if (e instanceof Mob m) m.setNoAi(true);
            e.setNoGravity(true);
            e.setSilent(true);
            e.tick();
        } catch (Throwable x) {
            // it cannot live outside a level: its clock runs all the same
            DEAD.add(type);
            com.groid.papon.PaponMod.LOG.warn("[finale] {} cannot tick: {}", type, x.toString());
        }
        dress(e, type);
        e.tickCount = was + 1;
        e.setPos(at);
        e.setDeltaMovement(Vec3.ZERO);
        e.setYRot(yaw);
        e.setXRot(pitch);
        if (e instanceof LivingEntity l) l.yBodyRot = yaw;
    }

    /** What the game's own spawning gives some of them, which a mob made by us never gets: the Knight Phantom's armour (he is only seen while
     *  he charges), the Gorger's skin (it starts as the one it burrows in). */
    private static void dress(Entity e, String type) {
        try {
            if (type.equals("twilightforest:knight_phantom") && e instanceof LivingEntity l) {
                Method m = e.getClass().getDeclaredMethod("setChargingAtPlayer", boolean.class);
                m.setAccessible(true);
                m.invoke(e, true);
                if (l.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                    String[] on = {"phantom_helmet", "phantom_chestplate", "knightmetal_sword"};
                    EquipmentSlot[] slot = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.MAINHAND};
                    for (int i = 0; i < 3; i++) l.setItemSlot(slot[i], new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("twilightforest", on[i]))));
                }
            }
            // asleep until somebody hits it or comes near: on its belly, slumped (2026-12-23, the user: "its supposed to be standing up")
            else if (type.equals("cataclysm:netherite_monstrosity")) awake(e, "getIsAwaken", "setIsAwaken");
            else if (type.equals("eeeabsmobs:realm_warden")) awake(e, "isActive", "setActive");
            else if (type.equals("skarrier_mobs:gorger")) e.getClass().getMethod("setTexture", String.class).invoke(e, "gorger");
            // two sticks, while it plays
            else if (type.equals("twilightforest:kobold") && e instanceof LivingEntity l) {
                boolean plays = DOING.getOrDefault(e, "").startsWith("mallets@");
                for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) if (l.getItemBySlot(s).is(net.minecraft.world.item.Items.STICK) != plays) l.setItemSlot(s, plays ? new ItemStack(net.minecraft.world.item.Items.STICK) : ItemStack.EMPTY);
            }
            // it roars and rolls when it likes: not here
            else if (type.equals(Skyvern.SEGMENT)) Skyvern.dress(e, DOING.getOrDefault(e, "@"));
            else if (type.equals(Skyvern.ID)) {
                e.setPose(net.minecraft.world.entity.Pose.STANDING);
                for (String n : new String[]{"roarTicks", "rollTicks"}) { Field f = field(e.getClass(), n); if (f != null) f.setInt(e, 0); }
            }
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(type, x);
        }
    }

    private static void awake(Entity e, String is, String set) throws ReflectiveOperationException {
        if (!(boolean) e.getClass().getMethod(is).invoke(e)) e.getClass().getMethod(set, boolean.class).invoke(e, true);
    }

    // ------------------------------------------------------------------ doing

    private static final Map<Entity, String> DOING = new java.util.WeakHashMap<>();

    /** Starts (or keeps on with) a clip of its own; {@code key} changes when it is to begin again. */
    public static void act(Entity e, String id, String name, String key) {
        Clip c = clip(id, name);
        String now = name + "@" + key;
        if (now.equals(DOING.get(e))) return;
        boolean first = !DOING.containsKey(e);
        DOING.put(e, now);
        if (e instanceof GeoEntity g) {
            if (c.geo == null && first) return;
            AnimationController<?> k = controller(g);
            if (k == null) return;
            if (c.geo == null) { stop(k); return; }
            stop(k);
            k.triggerableAnim(now, c.loop ? RawAnimation.begin().thenLoop(c.geo) : RawAnimation.begin().thenPlayAndHold(c.geo));
            k.tryTriggerAnimation(now);
            return;
        }
        if (fd(e)) { FdAnims.play(e, c.geo, c.loop); return; }
        String state = state(e, c);
        for (Map.Entry<String, AnimationState> s : states(e).entrySet()) {
            if (s.getKey().equals(state)) { if (c.state != null || !s.getValue().isStarted()) s.getValue().start(e.tickCount); }
            else if (state != null) s.getValue().stop();
        }
    }

    /** The AnimationState a clip runs on: its own; else its mob's idle, which some only start once they are awake. */
    @Nullable
    private static String state(Entity e, Clip c) {
        if (c.state != null) return c.state;
        Map<String, AnimationState> all = states(e);
        return all.containsKey("idleAnimationState") ? "idleAnimationState" : null;
    }

    private static boolean fd(Entity e) { return e.getClass().getName().startsWith("com.finderfeed."); }

    /** An AnimationState its own tick keeps stopping or starting over ours: put back after every tick. */
    public static void hold(Entity e, String id, String name, int into) {
        Clip c = clip(id, name);
        if (e instanceof GeoEntity || fd(e)) return;
        if (MutantMore.has(e)) { MutantMore.play(e, c, into); return; }
        String state = state(e, c);
        if (state == null) return;
        for (Map.Entry<String, AnimationState> s : states(e).entrySet()) {
            if (s.getKey().equals(state)) { if (!s.getValue().isStarted()) s.getValue().start(e.tickCount - into); }
            else s.getValue().stop();
        }
    }

    private static void stop(AnimationController<?> k) {
        try {
            Field f = AnimationController.class.getDeclaredField("triggeredAnimation");
            f.setAccessible(true);
            f.set(k, null);
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(x);
        }
        k.forceAnimationReset();
    }

    /**
     * Mutant More moves its Wither Skeleton by animations of its own that only a server starts: on a copy that lives nowhere none ever ran, and it stood in its bind pose, its ribs
     * spread like wings (2026-12-22, the user: "you are using the T-pose version"). Here its clocks are set by hand after every tick: its idle or its walk round and round, its legs set
     * apart, and over them one of its own by name ({@code state}: intro, attack_left, block, wither_breath ...), once.
     */
    private static final class MutantMore {
        private static final String AT = "com.alexander.mutantmore.advanced_animation_utils.animation_utils.animation_trackers.";
        private static Field looping, loopTime, length, time, amount, amountO, before, transition, animations;
        private static Method tracker, update;
        private static Class<?> with;

        static boolean has(Entity e) {
            if (!e.getClass().getName().equals("com.alexander.mutantmore.entities.MutantWitherSkeleton")) return false;
            if (with == null) try {
                Class<?> a = Class.forName(AT + "AbstractAdvancedAnimation");
                looping = field(a, "looping"); loopTime = field(a, "loopTime"); length = field(a, "animationLength"); time = field(a, "animationTime");
                amount = field(a, "amount"); amountO = field(a, "amountO"); before = field(a, "progressO"); transition = field(a, "transitionTicks");
                animations = field(Class.forName(AT + "AdvancedAnimationTracker"), "animations");
                tracker = e.getClass().getMethod("getAnimationTracker");
                update = a.getMethod("clientUpdate");
                with = a;
            } catch (ReflectiveOperationException x) {
                throw new IllegalStateException(x);
            }
            return true;
        }

        static void play(Entity e, Clip c, int into) {
            boolean walks = c.walk > 0;
            e.setOnGround(true);
            try {
                for (Map.Entry<?, ?> a : ((Map<?, ?>) animations.get(tracker.invoke(e))).entrySet()) {
                    Object k = a.getValue();
                    boolean own = a.getKey().equals(c.state), on = own || a.getKey().equals("offset_legs") || a.getKey().equals(walks ? "walk" : "idle");
                    float all = c.length / 20F, at = own && !c.loop ? Math.min(into / 20F, all - 0.001F) : e.tickCount;
                    looping.setBoolean(k, on && !(own && !c.loop));
                    loopTime.setFloat(k, at);
                    length.setFloat(k, own && !c.loop ? all : 0);
                    time.setFloat(k, own && !c.loop ? all - at : 0);
                    before.setFloat(k, at);
                    transition.setInt(k, 0);
                    // (in over three ticks, out over the last four)
                    float w = !on ? 0 : own && !c.loop ? Mth.clamp(Math.min(into / 3F, (c.length - into) / 4F), 0, 1) : 1;
                    amount.setFloat(k, w);
                    amountO.setFloat(k, w);
                    if (on) update.invoke(k);
                }
            } catch (ReflectiveOperationException x) {
                throw new IllegalStateException(x);
            }
        }
    }

    /** Qliphoth Awakening's bosses are moved by a library of its own (fdlib): an animation of theirs by its name (BossAnims' field, small letters), by reflection. */
    private static final class FdAnims {
        private static final String AT = "com.finderfeed.fdlib.systems.bedrock.animations.";
        private static final Map<String, Object> ALL = new java.util.TreeMap<>();

        private static Map<String, Object> all() {
            if (ALL.isEmpty()) try {
                for (Field f : Class.forName("com.finderfeed.fdbosses.init.BossAnims").getDeclaredFields()) {
                    if (!Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    if (f.get(null) instanceof java.util.function.Supplier<?> s && Class.forName(AT + "Animation").isInstance(s.get())) ALL.put(f.getName().toLowerCase(java.util.Locale.ROOT), s.get());
                }
            } catch (ReflectiveOperationException x) {
                throw new IllegalStateException(x);
            }
            return ALL;
        }

        static Map<String, Double> lengths() {
            Map<String, Double> m = new java.util.TreeMap<>();
            all().forEach((n, a) -> { try { m.put(n, ((Number) a.getClass().getMethod("getAnimTime").invoke(a)).doubleValue()); } catch (ReflectiveOperationException x) { throw new IllegalStateException(x); } });
            return m;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        static void play(Entity e, @Nullable String name, boolean loop) {
            try {
                Object system = e.getClass().getMethod("getAnimationSystem").invoke(e);
                Class<?> ticker = Class.forName(AT + "animation_system.AnimationTicker"), mode = Class.forName(AT + "Animation$LoopMode"), animation = Class.forName(AT + "Animation");
                ((Map<?, ?>) system.getClass().getMethod("getTickers").invoke(system)).clear();
                if (name == null || !all().containsKey(name)) return;
                Object b = ticker.getMethod("builder", animation).invoke(null, all().get(name));
                b.getClass().getMethod("setLoopMode", mode).invoke(b, Enum.valueOf((Class) mode, loop ? "LOOP" : "HOLD_ON_LAST_FRAME"));
                system.getClass().getMethod("startAnimation", String.class, ticker).invoke(system, "MAIN", b.getClass().getMethod("build").invoke(b));
            } catch (ReflectiveOperationException x) {
                throw new IllegalStateException(x);
            }
        }
    }

    /** The last of its controllers: what it plays is laid over the others'. */
    @Nullable
    private static AnimationController<?> controller(GeoEntity g) {
        AnimationController<?> k = null;
        for (AnimationController<?> c : g.getAnimatableInstanceCache().getManagerForId(((Entity) g).getId()).getAnimationControllers().values()) k = c;
        return k;
    }

    /** Kept: looked for afresh, twice a tick for every body, it was most of what they cost to keep alive. */
    private static final Map<Entity, Map<String, AnimationState>> STATES = new java.util.WeakHashMap<>();

    public static Map<String, AnimationState> states(Entity e) { return STATES.computeIfAbsent(e, MobActs::find); }

    private static Map<String, AnimationState> find(Entity e) {
        Map<String, AnimationState> m = new LinkedHashMap<>();
        for (Class<?> c = e.getClass(); c != null && c != Entity.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() != AnimationState.class || Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    if (f.get(e) instanceof AnimationState s) m.putIfAbsent(f.getName(), s);
                } catch (ReflectiveOperationException ignored) {
                    // not to be had
                }
            }
        return m;
    }

    /** The GeckoLib animations it has, by name, with their lengths in ticks. */
    public static Map<String, Double> animations(Entity e) {
        Map<String, Double> m = new java.util.TreeMap<>();
        if (fd(e)) return FdAnims.lengths();
        if (!(e instanceof GeoEntity g)) return m;
        ResourceLocation at;
        try {
            var model = RenderUtils.getGeoModelForEntity(e);
            if (model == null) return m;
            @SuppressWarnings({"unchecked", "rawtypes"}) ResourceLocation r = ((software.bernie.geckolib.model.GeoModel) model).getAnimationResource(g);
            at = r;
        } catch (RuntimeException x) {
            return m;        // (one that only knows its files while it draws: the Kraken's tentacle)
        }
        var baked = GeckoLibCache.getBakedAnimations().get(at);
        // (Block Factory's Bosses keeps its own in a cache of its own)
        if (baked == null && e.getClass().getName().startsWith("net.unusual.")) try {
            baked = (software.bernie.geckolib.loading.object.BakedAnimations) ((Map<?, ?>) Class.forName("net.unusual.block_factorys_bosses.geckolib.util.BossesRiseAnimationCache").getMethod("getBakedAnimations").invoke(null)).get(at);
        } catch (ReflectiveOperationException x) { return m; }
        if (baked != null) for (Map.Entry<String, Animation> a : baked.animations().entrySet()) m.put(a.getKey(), a.getValue().length());
        return m;
    }

    // ------------------------------------------------------------------ its bones

    /** A bone of a model that is not GeckoLib's: vanilla's ModelPart, or Citadel's and LionfishAPI's boxes (rotateAngleX). */
    private interface Joint {
        float get(int axis);

        void set(int axis, float v);
    }

    private record Vanilla(ModelPart p) implements Joint {
        @Override public float get(int a) { return a == 0 ? p.xRot : a == 1 ? p.yRot : p.zRot; }

        @Override public void set(int a, float v) { if (a == 0) p.xRot = v; else if (a == 1) p.yRot = v; else p.zRot = v; }
    }

    private record Boxed(Object o, Field[] f) implements Joint {
        @Override public float get(int a) { try { return f[a].getFloat(o); } catch (IllegalAccessException x) { return 0; } }

        @Override public void set(int a, float v) { try { f[a].setFloat(o, v); } catch (IllegalAccessException ignored) { /* stays */ } }
    }

    private static final Map<Object, Map<String, Joint>> JOINTS = new java.util.WeakHashMap<>();

    /** Every bone of its model by name (none for a GeckoLib mob). */
    public static Map<String, ?> joints(Entity e) { return of(e); }

    private static Map<String, Joint> of(Entity e) {
        EntityRenderer<?> r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        if (!(r instanceof LivingEntityRenderer<?, ?> l)) return Map.of();
        return JOINTS.computeIfAbsent(l.getModel(), m -> {
            Map<String, Joint> out = new LinkedHashMap<>();
            for (Class<?> c = m.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                    try {
                        f.setAccessible(true);
                        Object v = f.get(m);
                        if (v instanceof ModelPart p) { out.putIfAbsent(f.getName(), new Vanilla(p)); children(p, out); }
                        else if (v instanceof ModelPart[] ps) for (int i = 0; i < ps.length; i++) out.putIfAbsent(f.getName() + i, new Vanilla(ps[i]));
                        else if (v != null && field(v.getClass(), "rotateAngleX") != null) out.putIfAbsent(f.getName(), new Boxed(v, new Field[]{field(v.getClass(), "rotateAngleX"), field(v.getClass(), "rotateAngleY"), field(v.getClass(), "rotateAngleZ")}));
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                        // not to be had
                    }
                }
            return out;
        });
    }

    private static void children(ModelPart p, Map<String, Joint> out) {
        Map<String, ModelPart> kids = ObfuscationReflectionHelper.getPrivateValue(ModelPart.class, p, "f_104213_");
        if (kids != null) kids.forEach((n, k) -> { out.putIfAbsent(n, new Vanilla(k)); children(k, out); });
    }

    @Nullable
    private static Field field(Class<?> c, String n) {
        for (; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(n);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // look further up
            }
        }
        return null;
    }

    /**
     * Turns its bones on their way to being drawn: a renderer poses its model, then asks for the buffer it draws into. Every layer that asks
     * finds them turned once, however often it asks; {@link #straighten} puts them back.
     */
    public static MultiBufferSource.BufferSource bent(MultiBufferSource to, Entity e, String id, String name, float into) { return bent(to, e, id, name, into, null, 0, 1); }

    /** Whether it can go undrawn for a while and be as it should when it is seen again: not in the middle of one of its mod's own animations, which only run as they are drawn. */
    static boolean steady(String id, String name) { Clip c = clip(id, name); return c.loop || c.geo == null && c.state == null; }

    /** {@code was}: what it did before, {@code wasInto} ticks in, blended out of as {@code in} goes from 0 to 1. */
    public static MultiBufferSource.BufferSource bent(MultiBufferSource to, Entity e, String id, String name, float into, @Nullable String was, float wasInto, float in) {
        Clip clip = clip(id, name), old = was == null ? null : clip(id, was);
        float k = old == null ? 1 : in * in * (3 - 2 * in);
        List<Bend> bends = clip.bends;
        if (old != null && !(e instanceof GeoEntity) && !(clip.bends.isEmpty() && old.bends.isEmpty())) {
            // both of them, each by its share (the old one's as they were, whatever the clock of the new one says)
            bends = new ArrayList<>();
            for (Bend b : clip.bends) bends.add(new Bend(b.bone, b.rx * k, b.ry * k, b.rz * k, b.k));
            for (Bend b : old.bends) bends.add(new Bend(b.bone, b.rx * (1 - k), b.ry * (1 - k), b.rz * (1 - k), t -> b.k.at(wasInto)));
        }
        Runnable turned = bends.isEmpty() || e instanceof GeoEntity ? () -> {} : bends(e, bends, into);
        if (clip.pose != null || old != null && old.pose != null) {
            Pose now = clip.pose, then = old == null ? null : old.pose;
            return posed(to, e, id, old == null ? now : (r, t) -> r.between(then == null ? null : () -> then.at(r, wasInto), now == null ? null : () -> now.at(r, t), k), into, turned);
        }
        if (bends.isEmpty() || e instanceof GeoEntity) return to instanceof MultiBufferSource.BufferSource b ? b : new Turning(to, () -> {});
        return new Turning(to, turned);
    }

    /** Its bones turned, once for each run of its own animation. */
    private static Runnable bends(Entity e, List<Bend> bends, float into) {
        Map<String, Joint> joints = of(e);
        Map<String, float[]> left = new HashMap<>();
        LEFT.put(e, left);
        return () -> {
            // all the turns of a bone together: some have two (a pose, and what moves in it)
            Map<String, float[]> sum = new LinkedHashMap<>();
            for (Bend b : bends) {
                float k = b.k.at(into) * Mth.DEG_TO_RAD;
                float[] a = sum.computeIfAbsent(b.bone, n -> new float[3]);
                a[0] += b.rx * k;
                a[1] += b.ry * k;
                a[2] += b.rz * k;
            }
            sum.forEach((bone, add) -> {
                Joint j = joints.get(bone);
                if (j == null) return;
                float[] was = left.get(bone);
                if (was != null && was[0] == j.get(0) && was[1] == j.get(1) && was[2] == j.get(2)) return;
                for (int a = 0; a < 3; a++) j.set(a, j.get(a) + add[a]);
                left.put(bone, new float[]{j.get(0), j.get(1), j.get(2), add[0], add[1], add[2]});
            });
        };
    }

    /** Posed on its skeleton: vanilla's kind when it asks for its buffer, GeckoLib's when its bones are about to be walked; once per run of its own animation. */
    private static MultiBufferSource.BufferSource posed(MultiBufferSource to, Entity e, String id, Pose pose, float into, Runnable turned) {
        MultiBufferSource.BufferSource plain = to instanceof MultiBufferSource.BufferSource b ? b : new Turning(to, () -> {});
        MobRig r = MobRig.of(e, id);
        if (r == null) return plain;
        boolean[] on = {false};
        Runnable now = () -> {
            if (on[0] && r.ours()) return;
            on[0] = true;
            turned.run();
            r.read();
            pose.at(r, into);
            r.write();
            hands = r.hands();
            seat = r.seat("ghostArmRoot", "upper_body", "fist", "fist7");
        };
        POSED.put(e, r);
        if (e instanceof GeoEntity g) {
            MobRig.Tops t = MobRig.hooked(g);
            if (t != null) t.first = now;
            return plain;
        }
        return new Turning(to, now);
    }

    /** Where the hands of the one posed last are (MobRig.hands): for the recording. */
    @Nullable public static float[] hands;
    /** And the neck and fists of the one without a head (MobRig.seat; tools/finale_neck.py makes finale/NeckAt of them). */
    @Nullable public static float[] seat;

    private static final Map<Entity, MobRig> POSED = new java.util.WeakHashMap<>();

    /** A buffer source that does something before anything is drawn into it. */
    private static final class Turning extends MultiBufferSource.BufferSource {
        /** Never drawn into: one for all (a builder's memory is never given back). */
        private static final BufferBuilder NONE = new BufferBuilder(256);
        private final MultiBufferSource to;
        private final Runnable first;

        Turning(MultiBufferSource to, Runnable first) {
            super(NONE, Map.of());
            this.to = to;
            this.first = first;
        }

        @Override public VertexConsumer getBuffer(RenderType type) { first.run(); return to.getBuffer(type); }

        @Override public void endLastBatch() { if (to instanceof MultiBufferSource.BufferSource b) b.endLastBatch(); }

        @Override public void endBatch() { if (to instanceof MultiBufferSource.BufferSource b) b.endBatch(); }

        @Override public void endBatch(RenderType type) { if (to instanceof MultiBufferSource.BufferSource b) b.endBatch(type); }
    }

    private static final Map<Entity, Map<String, float[]>> LEFT = new java.util.WeakHashMap<>();

    public static void straighten(Entity e) {
        MobRig r = POSED.remove(e);
        if (r != null) {
            if (e instanceof GeoEntity g) { MobRig.Tops t = MobRig.hooked(g); if (t != null) t.first = null; }
            r.undo();
        }
        Map<String, float[]> left = LEFT.remove(e);
        if (left == null) return;
        Map<String, Joint> joints = of(e);
        left.forEach((n, v) -> { for (int a = 0; a < 3; a++) if (joints.get(n).get(a) == v[a]) joints.get(n).set(a, v[a] - v[3 + a]); });
    }

    /** What a mob can be asked for, for the capture's report. */
    public static String describe(Entity e) {
        List<String> l = new ArrayList<>();
        l.add(e instanceof GeoEntity ? "geckolib" : "model");
        animations(e).forEach((n, t) -> l.add(n + ":" + Math.round(t)));
        if (!(e instanceof GeoEntity)) { l.add("states " + states(e).keySet()); l.add("bones " + of(e).keySet()); }
        return String.join(" ", l);
    }
}
