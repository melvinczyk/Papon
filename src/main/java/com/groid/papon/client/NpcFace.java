package com.groid.papon.client;

import com.groid.papon.entity.PaponState;
import com.groid.papon.entity.WanderingPaponEntity;
import com.groid.papon.entity.npc.Customer;
import com.groid.papon.entity.npc.CustomerState;
import com.groid.papon.entity.npc.GerbinEntity;
import com.groid.papon.entity.npc.TacoCustomerEntity;
import com.groid.papon.entity.npc.TacoNpc;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.groid.papon.entity.npc.VendorState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The faces of everybody at the truck but its cook (2026-12-26, the user: "make sure Papon's eyes and mouth and everything is animated even in this stage"): the Papons in line and the
 * Wandering one on the boss's own face (gen_vendor.face_rig), Don Pollo, Reviewbrah and Gerbin on smaller ones (tools/npc_face.py). They look at whoever talks, at you, at the
 * window, at each other; blink, the more so as their eyes jump; talk in syllables; chew what they are given; are appalled when the shutter comes down and nod off on
 * their feet till it goes up. Set every frame, after the clip; what a clip keys itself (a brow, `eyelids`) is added to.
 */
final class NpcFace {
    private NpcFace() {}

    /** How much of it there is to move: pixels the jaw drops at most, how far a brow goes of a Papon's, a grin that never shuts, pupils on whites (else whole eyes), the bone that nods. */
    private record Build(float jaw, float brow, boolean grin, boolean pupils, String nods) {}

    private static final Build PAPON = new Build(2.4F, 1, false, false, "body"), POLLO = new Build(1.7F, 0.55F, true, true, "head"), BRAH = new Build(1.4F, 0.5F, false, true, "head"), DEVIL = new Build(1, 0, false, true, "head");

    /** What a face is doing: brows (px up; tilt in degrees, + a scowl, - worry), corners of the mouth (px), lids (0..1 shut), eyes (1 as painted), mouth (px open), and where it looks. */
    private static final class Mood {
        float brow, tilt, smile, lid, eyes = 1, ajar, chew, nod;
        /** The eyes held there ({@code NaN}: wherever they please), px, + his left, + up. */
        float x = Float.NaN, y;
        /** Whom it would rather look at, and how it goes about it: glances at others now and then, or none. */
        @Nullable Vec3 at;
        boolean fixed;

        Mood of(double brow, double tilt, double smile, double lid, double eyes, double ajar) {
            this.brow = (float) brow;
            this.tilt = (float) tilt;
            this.smile = (float) smile;
            this.lid = (float) lid;
            this.eyes = (float) eyes;
            this.ajar = (float) ajar;
            return this;
        }

        Mood look(double x, double y) {
            this.x = (float) x;
            this.y = (float) y;
            return this;
        }

        Mood on(@Nullable Vec3 at, boolean fixed) {
            this.at = at;
            this.fixed = fixed;
            return this;
        }
    }

    private static final class Face {
        final Mood is = new Mood();
        double last = Double.NaN;
        float gx, gy, mouth, blinkAt = -99, pop;
        /** Whom he has picked to look at (0 the window, 1 a player, 2 / 3 his neighbours, 4 his feet, 5 whoever is talking), and until when. */
        int on, until, asked = -99;
        @Nullable Vec3 talker;
        @Nullable TacoVendorEntity cook;
    }

    private static final Map<LivingEntity, Face> FACES = new WeakHashMap<>();
    /** What was last added to a bone the clips move too, and what it was left at: {@link #add}. The bones are the model's, whoever wears them. */
    private static final Map<CoreGeoBone, float[]> ADDED = new java.util.IdentityHashMap<>();

    // ------------------------------------------------------------------ who

    static void customer(AnimationProcessor<?> anim, TacoNpc npc, float partial) {
        Face f = FACES.computeIfAbsent(npc, k -> new Face());
        if (npc instanceof GerbinEntity g) apply(anim, npc, f, DEVIL, gerbin(g, f, partial), null, npc.isBabbling(), partial);
        else if (npc instanceof TacoCustomerEntity c) apply(anim, npc, f, c.kind() == Customer.DON_POLLO ? POLLO : c.kind() == Customer.REVIEWBRAH ? BRAH : PAPON, inLine(c, f, partial), null, npc.isBabbling(), partial);
    }

    static void papon(AnimationProcessor<?> anim, WanderingPaponEntity p, @Nullable BossFace.Lips lips, float partial) {
        Face f = FACES.computeIfAbsent(p, k -> new Face());
        apply(anim, p, f, PAPON, wandering(p, f, partial), lips, p.isBabbling(), partial);
    }

    /**
     * The two with real faces (EDP445, Badlands Chugs: client/mesh, their eyeballs on bones by tools/mesh_eyes.py): their eyes go where everybody's do, their lids come down with
     * their mood. Jaw and blinks: CrowdModel.
     */
    static void balls(AnimationProcessor<?> anim, TacoCustomerEntity c, float partial) {
        CoreGeoBone r = anim.getBone("ball_r"), l = anim.getBone("ball_l");
        if (r == null || l == null) return;
        Face f = FACES.computeIfAbsent(c, k -> new Face());
        Mood want = inLine(c, f, partial);
        float now = c.tickCount + partial, dt = Double.isNaN(f.last) ? 20 : (float) Mth.clamp(now - f.last, 0, 20);
        f.last = now;
        float[] g = gaze(c, f, want, true, partial);
        float glide = 1 - (float) Math.exp(-dt * (Math.abs(g[0] - f.gx) > 0.4F ? 1.1F : 0.35F));
        f.gx += (g[0] - f.gx) * glide;
        f.gy += (g[1] - f.gy) * glide;
        f.is.lid += (want.lid - f.is.lid) * (1 - (float) Math.exp(-dt * 0.38F));
        for (CoreGeoBone b : new CoreGeoBone[]{r, l}) {
            b.setRotY(f.gx * 26 * Mth.DEG_TO_RAD);
            b.setRotX(f.gy * 24 * Mth.DEG_TO_RAD);
        }
        for (String n : new String[]{"lid_r", "lid_l"}) {
            CoreGeoBone lid = anim.getBone(n);
            if (lid != null) add(lid, 2, f.is.lid * 30 * Mth.DEG_TO_RAD);
        }
    }

    // ------------------------------------------------------------------ how they feel

    /** He of the taco truck they are all here for, if there is one about; looked for twice a second. */
    @Nullable
    private static TacoVendorEntity cook(LivingEntity e, Face f) {
        if (e.tickCount - f.asked < 10 && e.tickCount >= f.asked) return f.cook;
        f.asked = e.tickCount;
        f.cook = null;
        f.talker = null;
        double best = 20 * 20, near = 9 * 9;
        for (LivingEntity o : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(16), o -> o != e && (o instanceof TacoNpc || o instanceof WanderingPaponEntity))) {
            double d = o.distanceToSqr(e);
            if (o instanceof TacoVendorEntity v && d < best) {
                best = d;
                f.cook = v;
            }
            boolean talks = o instanceof TacoNpc n ? n.isBabbling() : ((WanderingPaponEntity) o).isBabbling() || ((WanderingPaponEntity) o).talking() != null && ((WanderingPaponEntity) o).talkTime(0) < 4;
            if (talks && d < near) {
                near = d;
                f.talker = o.getEyePosition();
            }
        }
        return f.cook;
    }

    /** By night, with the shutter down: appalled, then asleep on his feet, starting up now and then. Null while it is open. */
    @Nullable
    private static Mood shut(LivingEntity e, Face f, @Nullable TacoVendorEntity cook, float partial) {
        if (cook == null) return null;
        float t = cook.ticksInState() + partial;
        if (cook.getVendorState() == VendorState.OPENING) return t < 6 + e.getId() % 9 ? new Mood().of(-0.2, 0, 0, 1, 1, 0.2) : new Mood().of(1.4, -4, 1.1, 0, 1.35, t < 50 ? 1.0 : 0.3).on(cook.getEyePosition(), true);
        if (!cook.isClosed()) return null;
        t -= Math.floorMod(e.getId() * 7, 14);
        if (t < 24) return new Mood().of(0.5, 0, -0.1, 0, 1.1, 0).on(cook.getEyePosition(), true);
        if (t < 110) return new Mood().of(1.7, -16, -1.2, 0, 1.4, t < 70 ? 1.7 : 0.7).on(cook.getEyePosition(), true);
        if (t < 200) return new Mood().of(0.2, -12, -1.0, 0.3, 1, 0).look(0, -0.6);
        // (asleep on his feet: each at his own pace)
        int lap = 260 + Math.floorMod(e.getId() * 53, 160);
        float u = (t + Math.floorMod(e.getId() * 97, lap)) % lap;
        if (t < 330) return new Mood().of(0, -8, -0.5, 0.45 + 0.2 * Mth.sin(t * 0.09F), 1, 0).look(0, -0.5);
        if (u < 10) return new Mood().of(1.5, -8, -0.3, 0, 1.5, 0.8).look(0, 0);
        if (u < 40) return new Mood().of(0.6, -4, -0.2, 0.1, 1.1, 0).look(u < 25 ? -0.8 : 0.8, 0);
        Mood m = new Mood().of(-0.2, -3, 0, Math.min(1, 0.35 + (u - 40) / 45), 1, 0.35 + 0.35 * Mth.sin(t * 0.11F)).look(0, -0.5);
        m.nod = 9 * Math.min(1, (u - 40) / 90) + 1.5F * Mth.sin(t * 0.11F);
        return m;
    }

    private static Mood inLine(TacoCustomerEntity c, Face f, float partial) {
        CustomerState s = c.getCustomerState();
        TacoVendorEntity cook = cook(c, f);
        Mood night = s == CustomerState.QUEUED ? shut(c, f, cook, partial) : null;
        if (night != null) return night;
        Vec3 window = cook == null ? null : cook.getEyePosition();
        float t = c.ticksInState() + partial;
        Player you = c.level().getNearestPlayer(c, 12);
        Vec3 at = you == null ? null : you.getEyePosition();
        boolean brah = c.kind() == Customer.REVIEWBRAH, pollo = c.kind() == Customer.DON_POLLO;
        return switch (s) {
            case QUEUED -> new Mood().of(brah ? 0.2 : 0, 0, pollo ? 0.5 : brah ? -0.1 : 0.1, 0, 1, 0).on(null, false);
            case ORDERING -> new Mood().of(0.8, -3, 0.4, 0, 1.1, 0).on(window, true);
            // what is on the fire, and what it smells like
            case WAITING_FOOD -> new Mood().of(0.5 + 0.4 * Mth.sin(t * 0.07F), -4, 0.5, Math.max(0, 0.45 * Mth.sin(t * 0.045F - 1)), 1.1, 0).on(window, false);
            case RECEIVING -> t < 16 ? new Mood().of(1.2, -5, 0.9, 0, 1.4, 0.7).on(window, true) : new Mood().of(1.3, -4, 1.3, 0, 1.3, 0.9).look(-0.8, -0.6);
            case LEAVING -> new Mood().of(0.6, -2, brah ? 0.3 : 1.0, 0, 1.1, 0.1).on(at, false);
            case TALKING -> tasting(c, t, at);
            case EXITING -> new Mood().of(0.3, -3, 0.9, 0.25, 1, 0).on(null, false);
            case FLEEING -> new Mood().of(2.0, -15, -1.1, 0, 1.6, 1.9 + 0.3 * Mth.sin(t * 1.3F)).look(0.9 * Mth.sin(t * 0.5F), 0.2);
        };
    }

    /** The bite (the clips: his hand is at his mouth from 0.3 to 0.95 s), the chewing, the verdict. */
    private static Mood tasting(TacoCustomerEntity c, float t, @Nullable Vec3 you) {
        if (t < 6) return new Mood().of(0.8, -3, 0.4, 0, 1.2, 1.9).look(-0.6, -0.6);
        if (t < 20) return new Mood().of(0.3, 0, 0.1, 0.5, 1, 0.6).look(-0.5, -0.5);
        if (t < 46) {
            Mood m = new Mood().of(0.9, -7, 0.5, 0.75, 1, 0);
            m.chew = 1;
            return m.look(0, 0.2);
        }
        if (c.kind() == Customer.REVIEWBRAH) return new Mood().of(0.5 + 0.5 * Mth.sin(t * 0.06F), 3, 0, 0.2, 1, 0).on(you, false);
        return new Mood().of(1.1, -4, 1.2, 0, 1.2, 0.2).on(you, false);
    }

    private static Mood gerbin(GerbinEntity g, Face f, float partial) {
        cook(g, f);
        float t = g.ticksInState() + partial;
        Player you = g.level().getNearestPlayer(g, 12);
        Vec3 at = you == null ? null : you.getEyePosition();
        return switch (g.getGerbinState()) {
            case CHOP, WASH -> t % 110 < 84 ? new Mood().of(0, 0, 0, 0.25, 1, 0).look(0.25 * Mth.sin(t * 0.13F), -1) : new Mood().of(0, 0, 0, 0, 1.1, 0).on(at, false);
            case LOOK -> new Mood().of(0, 0, 0, 0, 1.2, 0).look(Mth.sin(t * 0.21F), 0);
            case SHOCKED -> new Mood().of(0, 0, 0, 0, 1.5, 1).on(f.cook == null ? at : f.cook.getEyePosition(), true);
            case COWER -> new Mood().of(0, 0, 0, t % 70 < 52 ? 1 : 0, 1.3, 0.35 + 0.3 * Mth.sin(t * 2.6F)).look(Mth.sin(t * 0.4F), 0);
            case DELIVER, GIVE -> new Mood().of(0, 0, 0, 0, 1.15, 0).on(at, true);
            default -> new Mood().of(0, 0, 0, 0.1, 1, 0).on(null, false);
        };
    }

    private static Mood wandering(WanderingPaponEntity p, Face f, float partial) {
        PaponState s = p.getPaponState();
        TacoVendorEntity cook = s.atTruck() ? cook(p, f) : null;
        Vec3 window = cook == null ? null : cook.getEyePosition();
        Mood night = s == PaponState.QUEUED ? shut(p, f, cook, partial) : null;
        if (night != null) return night;
        float t = p.tickCount + partial;
        Player you = p.level().getNearestPlayer(p, 16);
        Vec3 at = you == null ? null : you.getEyePosition();
        return switch (s) {
            case RECEIVING -> new Mood().of(1.3, -6, 0.9, 0, 1.4, 0.5).on(at, true);
            case WALKING, OFF_DUTY -> p.speedFactor() > 1 || p.isBoosted() ? new Mood().of(1.2, 0, 1.2, 0, 1.45, 0.9).on(null, false) : new Mood().of(0.1, 0, 0.35, 0, 1, 0).on(null, false);
            case SITTING_DOWN, PACKING_UP -> new Mood().of(0, 0, 0.1, 0.1, 1, 0).look(0.3 * Mth.sin(t * 0.1F), -0.6);
            case GRILLING, RESTING -> t % 150 < 105 ? new Mood().of(0.2, -3, 0.5, 0.2, 1, 0).look(0.5 * Mth.sin(t * 0.06F), -0.6) : new Mood().of(0.3, -2, 0.6, 0, 1, 0).on(at, false);
            case ARRIVED -> new Mood().of(1.4, -5, 1.4, 0, 1.4, 1.1).on(window, true);
            case RAFT_BOARDING, RAFT_LANDING, RAFTING, RAFT_IDLE -> new Mood().of(0.4, -2, 0.5, 0, 1.05, 0).on(null, false);
            case DRINKING -> new Mood().of(0.5, -4, 0.3, 0.6, 1, 0.5).look(0, 0.4);
            case SMASHING -> new Mood().of(-0.2, 15, -1.0, 0, 1.1, 1.5).look(0, -0.5);
            case TIRED -> new Mood().of(0.2, -9, -0.5, 0.5, 1, 0.8 + 0.4 * Mth.sin(t * 0.45F)).look(0, -0.3);
            case SLEEP_SETUP, WAKING -> new Mood().of(0, -3, 0, 0.35, 1, 0).look(0, -0.3);
            case SLEEPING, SLEEP_FLINCH -> new Mood().of(0, -2, 0.1, 0, 1, 0.45 + 0.45 * Mth.sin(t * 0.09F)).look(0, 0);
            case ANGRY_WAKE -> new Mood().of(-0.2, 17, -1.2, 0, 1.2, 1.3).on(at, true);
            case QUEUED, WAITING -> new Mood().of(0.2, -2, 0.5, 0, 1.05, 0).on(null, false);
            case PRESENTING -> new Mood().of(1.0, -4, 1.2, 0, 1.2, 0.2).on(window, true);
            case BUSTED -> new Mood().of(0, -6, -0.9, 0, 1.4, 0.8).on(window, false);
            // (the two scenes at the window: his clips have his brows)
            case TRUCK, SHOP -> new Mood().of(0, 0, s == PaponState.SHOP ? 0.6 : 0, 0, 1, 0).on(window, false);
        };
    }

    // ------------------------------------------------------------------ the bones

    private static void apply(AnimationProcessor<?> anim, LivingEntity e, Face f, Build b, Mood want, @Nullable BossFace.Lips lips, boolean babbles, float partial) {
        float now = e.tickCount + partial;
        float dt = Double.isNaN(f.last) ? 20 : (float) Mth.clamp(now - f.last, 0, 20);
        f.last = now;
        Mood is = f.is;
        float k = 1 - (float) Math.exp(-dt * 0.38F);
        is.brow += (want.brow - is.brow) * k;
        is.tilt += (want.tilt - is.tilt) * k;
        is.smile += (want.smile - is.smile) * k;
        is.lid += (want.lid - is.lid) * k;
        is.eyes += (want.eyes - is.eyes) * k;
        is.chew += (want.chew - is.chew) * k;
        is.nod += (want.nod - is.nod) * (want.nod < is.nod ? k : k * 0.3F);

        // ---- where he looks
        boolean human = b.nods.equals("head");
        float[] g = gaze(e, f, want, human, partial);
        if (Math.hypot(g[0] - f.gx, g[1] - f.gy) > 0.75 && now - f.blinkAt > 14) {
            // his eyes jump: a blink on the way, his brows a hair up for whatever it is
            if (Math.floorMod(e.tickCount * 7 + e.getId(), 3) != 0) f.blinkAt = now;
            f.pop = 0.5F;
        }
        float glide = 1 - (float) Math.exp(-dt * (Math.abs(g[0] - f.gx) > 0.4F ? 1.1F : 0.35F));
        f.gx += (g[0] - f.gx) * glide;
        f.gy += (g[1] - f.gy) * glide;
        f.pop *= (float) Math.exp(-dt * 0.12F);
        float wide = Mth.clamp(is.eyes, 0.6F, b.pupils ? 1 : 1.9F);
        for (int side = -1; side <= 1; side += 2) {
            CoreGeoBone eye = anim.getBone(side < 0 ? "eye_r" : "eye_l");
            if (eye == null) continue;
            // (a pupil is painted at the inner end of its white)
            eye.setPosX(b.pupils ? Mth.clamp(side * 0.4F + 0.5F * f.gx, Math.min(0, side), Math.max(0, side)) : Mth.clamp(f.gx, -1, 1));
            eye.setPosY(b.pupils ? 0.12F * f.gy : Mth.clamp(f.gy, -0.6F, 0.6F));
            eye.setScaleY(wide);
            // (small with fright)
            eye.setScaleX(b.pupils ? Mth.clamp(2 - is.eyes, 0.7F, 1) : wide > 1.4F ? 1.1F : 1);
        }

        // ---- lids: the mood's, the clip's own (`eyelids`), a blink
        int period = 58 + Math.floorMod(e.getId() * 37, 46);
        float at = (now + Math.floorMod(e.getId() * 13, period)) % period, blink = Math.max(closing(at), closing(now - f.blinkAt));
        CoreGeoBone clip = anim.getBone("eyelids");
        float shut = Math.max(Math.max(is.lid, blink), clip == null ? 0 : clip.getScaleY());
        for (String n : new String[]{"lid_r", "lid_l"}) {
            CoreGeoBone lid = anim.getBone(n);
            if (b == PAPON) BossFace.lid(lid, shut);
            else if (lid != null) {
                lid.setScaleX(shut > 0.01F ? 1 : 0);
                lid.setScaleY(Mth.clamp(shut, 0, 1));
                lid.setScaleZ(shut > 0.01F ? 1 : 0);
            }
        }

        // ---- the mouth
        float open, width = 1, teeth = 1, tongue = 0.4F;
        if (lips != null) {
            open = lips.open();
            width = lips.width();
            teeth = lips.teeth();
            tongue = lips.tongue();
        } else if (babbles) {
            float[] y = syllable(e.getId(), now);
            open = y[0];
            width = y[1];
            teeth = y[2];
            tongue = y[3];
        } else if (is.chew > 0.05F) {
            // round and round, shut
            open = is.chew * 0.35F * Math.max(0, Mth.sin(now * 0.9F));
            width = 1 - 0.12F * is.chew * (0.5F + 0.5F * Mth.cos(now * 0.9F));
        } else open = 0;
        boolean says = lips != null || babbles;
        open = Math.min(Math.max(open, says ? 0 : want.ajar), 2.4F) * b.jaw / 2.4F;
        f.mouth += (open - f.mouth) * (open > f.mouth ? 1 - (float) Math.exp(-dt * 2.2F) : 1 - (float) Math.exp(-dt * 1.3F));
        mouth(anim, b, f.mouth, width, teeth, tongue);
        float smile = is.smile * (b == PAPON ? 1 : 0.55F);
        BossFace.corner(anim.getBone("mouth_corner_r"), b.grin ? Math.max(0, smile) : smile, f.mouth, -1);
        BossFace.corner(anim.getBone("mouth_corner_l"), b.grin ? Math.max(0, smile) : smile, f.mouth, 1);
        CoreGeoBone jaw = anim.getBone("jaw");
        if (jaw != null) jaw.setRotX(-f.mouth * 26 * Mth.DEG_TO_RAD);

        // ---- brows, up on his stresses; and the nod that goes with them
        float stress = says ? Mth.clamp((f.mouth / b.jaw - 0.55F) * 1.6F, 0, 1) : 0;
        if (b.brow > 0) {
            float lift = is.brow + f.pop + 0.6F * stress, guard = 3 * (float) Math.sin(Math.abs(is.tilt) * Mth.DEG_TO_RAD);
            for (int side = -1; side <= 1; side += 2) {
                CoreGeoBone brow = anim.getBone(side < 0 ? "brow_r" : "brow_l");
                if (brow == null) continue;
                add(brow, 0, (Math.max(-0.3F, lift) + guard) * b.brow);
                add(brow, 1, -side * is.tilt * Mth.DEG_TO_RAD * (b == PAPON ? 1 : 0.7F));
            }
        }
        CoreGeoBone body = anim.getBone(b.nods);
        if (body != null) add(body, 2, -(is.nod + 2.5F * stress) * Mth.DEG_TO_RAD);
    }

    private static float closing(float t) { return t < 0 || t > 4.5F ? 0 : t < 1.5F ? t / 1.5F : 1 - (t - 1.5F) / 3; }

    /** BossFace.mouth on this face; a grin's upper teeth never go. */
    private static void mouth(AnimationProcessor<?> anim, Build b, float open, float width, float teeth, float tongue) {
        if (anim.getBone("lip_low") == null) return;
        BossFace.mouth(anim, open, b.grin ? 1 : width, teeth, tongue);
        if (!b.grin) return;
        BossFace.scale(anim.getBone("teeth"), 1);
        CoreGeoBone in = anim.getBone("mouth_in");
        if (in != null) in.setScaleY(Math.max(0.001F, open));
    }

    /** What nobody has recorded: a syllable every four or five ticks, none like the last ({@code open, width, teeth, tongue}). */
    private static float[] syllable(int id, float t) {
        float len = 4.4F, at = t / len;
        int i = Mth.floor(at);
        float u = at - i, r = dice(id, i), q = dice(id + 91, i);
        // (now and then he breathes)
        float open = r < 0.13F ? 0 : (0.8F + 1.5F * q) * Mth.sin(Mth.PI * Math.min(1, u * 1.15F));
        return new float[]{open, r > 0.72F ? 0.74F : r > 0.4F ? 1.08F : 0.96F, r > 0.72F ? 0 : 1, r > 0.55F && r < 0.72F ? 1 : 0};
    }

    private static float dice(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xffff) / 65536F;
    }

    // ------------------------------------------------------------------ their eyes

    private static float[] gaze(LivingEntity e, Face f, Mood m, boolean head, float partial) {
        if (!Float.isNaN(m.x)) return new float[]{m.x, m.y};
        if (m.fixed) return m.at == null ? new float[]{0, 0} : toward(e, m.at, head, partial);
        int now = e.tickCount;
        if (now >= f.until || now < f.until - 200) {
            float r = dice(e.getId() * 3 + 5, now), len = dice(e.getId() + 17, now);
            f.on = r < 0.40F ? 0 : r < 0.68F ? 1 : r < 0.78F ? 2 : r < 0.88F ? 3 : 4;
            f.until = now + (f.on < 2 ? 26 + (int) (60 * len) : 10 + (int) (24 * len));
            if (f.talker != null && r > 0.25F) f.on = 5;
        }
        Vec3 at = switch (f.on) {
            case 1 -> {
                Player p = e.level().getNearestPlayer(e, 10);
                yield p == null ? m.at : p.getEyePosition(partial);
            }
            case 5 -> f.talker;
            default -> f.on == 0 ? m.at : null;
        };
        if (at != null) return toward(e, at, head, partial);
        return switch (f.on) {
            case 2 -> new float[]{-0.95F, 0.1F};
            case 3 -> new float[]{0.95F, 0.1F};
            case 4 -> new float[]{0.2F, -0.6F};
            default -> new float[]{0, 0.1F};
        };
    }

    /** That, from his face (px, + his left, + up); as far round as his eyes go. */
    private static float[] toward(LivingEntity e, Vec3 at, boolean head, float partial) {
        float yaw = (head ? Mth.rotLerp(partial, e.yHeadRotO, e.yHeadRot) : Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)) * Mth.DEG_TO_RAD;
        Vec3 from = e.getEyePosition(partial);
        double dx = at.x - from.x, dz = at.z - from.z, fwd = -dx * Mth.sin(yaw) + dz * Mth.cos(yaw), left = dx * Mth.cos(yaw) + dz * Mth.sin(yaw);
        // (behind him: out of the corner of his eye)
        double x = fwd < 0 ? Math.signum(left) : Math.atan2(left, Math.max(0.3, fwd)) / 0.8;
        return new float[]{(float) Mth.clamp(x, -1, 1), (float) Mth.clamp(Math.atan2(at.y - from.y, Math.max(0.6, Math.hypot(dx, dz))) / 0.9, -0.6, 0.6)};
    }

    /** Onto what the clip has a bone at (0 up, 1 round its Z, 2 round its X). One no clip keys keeps what it was left at, whoever of this model was drawn last: that comes off first. */
    private static void add(CoreGeoBone b, int ch, float amount) {
        float[] was = ADDED.computeIfAbsent(b, x -> new float[]{Float.NaN, 0, Float.NaN, 0, Float.NaN, 0});
        float cur = ch == 0 ? b.getPosY() : ch == 1 ? b.getRotZ() : b.getRotX();
        float v = (Math.abs(cur - was[2 * ch]) < 1e-5F ? cur - was[2 * ch + 1] : cur) + amount;
        if (ch == 0) b.setPosY(v);
        else if (ch == 1) b.setRotZ(v);
        else b.setRotX(v);
        was[2 * ch] = v;
        was[2 * ch + 1] = amount;
    }
}
