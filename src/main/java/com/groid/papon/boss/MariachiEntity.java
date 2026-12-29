package com.groid.papon.boss;

import com.groid.papon.entity.Speech;
import com.groid.papon.entity.npc.TacoNpc;
import com.groid.papon.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/**
 * One of Chef Papon's mariachis, on the band stand of his coliseum. Scenery with a job, like the
 * Taco Truck's cast (nothing hurts, pushes or moves them; only the coliseum's teardown removes
 * them). He never leaves his place on the stage.
 *
 * The band sleeps until the boss comes over and brings his spatula down on the singer's head
 * ({@link #whack}): the singer goes up in the air off the floor and, back on his feet, dresses
 * under protest; the bang wakes the rest ({@link #wake}), and each, at his own pace, gets up, puts
 * his jacket and sombrero on (the singer his aviators too), picks his instrument up and waits (the
 * guitarron sits straight back down and sleeps until his chair is kicked, {@link #kick}).
 * The singer counts them in ({@link #count}) and they all play: the song itself is the client's
 * (SongPlayer), started from {@link #songStart()}, the server tick of its first downbeat.
 *
 * The third of the coro is the lamplighter: when night falls while they play (or day breaks), he
 * steps down off the riser to the floodlight at the stage's back corner, gives its chain a tug, and
 * both lights come on (or go off) as he walks back ({@link #tickLamp}).
 */
public class MariachiEntity extends TacoNpc implements Speech.Pitched {
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(MariachiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SONG_START =
            SynchedEntityData.defineId(MariachiEntity.class, EntityDataSerializers.INT);
    /** Which song they play (Song.CANCION, Song.PARA_SIEMPRE). */
    private static final EntityDataAccessor<Integer> DATA_SONG =
            SynchedEntityData.defineId(MariachiEntity.class, EntityDataSerializers.INT);
    /** The singer, his requinto in the boss's hands (it is not drawn on him). */
    private static final EntityDataAccessor<Boolean> DATA_ROBBED =
            SynchedEntityData.defineId(MariachiEntity.class, EntityDataSerializers.BOOLEAN);

    /** Phase four: turned to his bones by the moon's ray (the calavera texture; livelier on the stage). */
    private static final EntityDataAccessor<Boolean> DATA_DEAD =
            SynchedEntityData.defineId(MariachiEntity.class, EntityDataSerializers.BOOLEAN);

    /** The singer: his glasses went off his nose at the scar (AGAPE) and he never picks them up again. */
    private static final EntityDataAccessor<Boolean> DATA_BARE =
            SynchedEntityData.defineId(MariachiEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable private Vec3 home;
    private float homeYaw;
    /** Extra ticks he lies there stunned before getting up (everyone at his own pace). */
    private int delay;
    private boolean kicked;
    private boolean woken;
    /** The stage's floodlights (the lamplighter's; the first is the one he walks to). */
    private final java.util.List<net.minecraft.core.BlockPos> lamps = new java.util.ArrayList<>();
    /** Lamp: the spot in front of the floodlight he walks to, and how far along the way he is (0..1). */
    @Nullable private Vec3 lampStand;
    private double lampAlong;
    private boolean lampOn;
    private int lampCooldown;

    public MariachiEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(false);
    }

    /** A client-side copy for a cutscene (the finale's trumpeter: finale/client/LineCast), never added to the level. */
    public static MariachiEntity actor(net.minecraft.world.level.Level level, BandRole role, BandState state) {
        MariachiEntity m = new MariachiEntity(com.groid.papon.registry.ModEntities.MARIACHI.get(), level);
        m.entityData.set(DATA_ROLE, role.ordinal());
        m.setBandState(state);
        m.actor = true;
        // (his shades have been off since the scar)
        m.entityData.set(DATA_BARE, true);
        return m;
    }

    private boolean actor;
    /** How long one of the finale's has been crying, in ticks; below zero: he is not (finale/client/LineCast). */
    public float sob = -1F;

    /** One of the finale's (they are as they were: no hands and no eyes of client/BandHands' and MariachiModel.gaze's). */
    public boolean actor() { return actor; }

    /** Who he has his eyes on, off the way he is turned: {degrees to his left, degrees up}. */
    public float[] glance(@Nullable PaponBossEntity him, float partial) {
        if (him == null) return new float[]{0, 0};
        if (GuardianBand.on(him.getBossState())) return GuardianBand.glance(getRole(), him.getBossState(), him.ticksInState() + partial);
        return GuardianBand.glance(him.getEyePosition(partial).subtract(getEyePosition(partial)), net.minecraft.util.Mth.rotLerp(partial, yBodyRotO, yBodyRot));
    }

    /** A band member at his place, asleep sitting on the stage floor (Gordo, the guitarron: in his chair). */
    public static MariachiEntity spawn(ServerLevel level, BandRole role, Vec3 at, float yaw, java.util.List<net.minecraft.core.BlockPos> lamps) {
        MariachiEntity m = new MariachiEntity(com.groid.papon.registry.ModEntities.MARIACHI.get(), level);
        m.entityData.set(DATA_ROLE, role.ordinal());
        if (role.lamplighter()) m.lamps.addAll(lamps);
        m.home = at;
        m.homeYaw = yaw;
        m.entityData.set(DATA_HOME_YAW, yaw);
        m.moveTo(at.x, at.y, at.z, yaw, 0);
        m.setYHeadRot(yaw);
        m.yBodyRot = yaw;
        level.addFreshEntity(m);
        return m;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_ROLE, 0);
        entityData.define(DATA_SONG_START, 0);
        entityData.define(DATA_SONG, 0);
        entityData.define(DATA_ROBBED, false);
        entityData.define(DATA_DEAD, false);
        entityData.define(DATA_BARE, false);
        entityData.define(DATA_HOME_YAW, 0F);
    }

    /** Which way his place on the stage faces (synced: the cutscenes frame the stage by it, whichever way he is turned). */
    private static final EntityDataAccessor<Float> DATA_HOME_YAW =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MariachiEntity.class, net.minecraft.network.syncher.EntityDataSerializers.FLOAT);

    public float stageYaw() { return entityData.get(DATA_HOME_YAW); }

    /** Someone he turns to look at for a while (the farewell before the last song), or null: his place's way. */
    @Nullable private Vec3 turnAt;
    private int lookTicks, lookDelay;

    /** Turns to look at {@code at} for {@code ticks} ({@code delay} ticks from now), then back to the front. Null: back now. */
    public void turnTo(@Nullable Vec3 at, int ticks, int delay) {
        turnAt = at;
        lookTicks = at == null ? 0 : ticks;
        lookDelay = delay;
    }

    public boolean isDead() { return entityData.get(DATA_DEAD); }

    public void setDead(boolean dead) {
        entityData.set(DATA_DEAD, dead);
        if (dead) entityData.set(DATA_BARE, true);
    }

    /** No glasses on him: they are on the boards (while he is dropping them the clip has them). */
    public boolean bare() { return entityData.get(DATA_BARE) && getBandState() != BandState.AGAPE; }

    /** A new place on a new stage (El Coliseo de los Muertos): where he stands and faces, and the lamps there. */
    public void home(Vec3 at, float yaw, java.util.List<net.minecraft.core.BlockPos> stageLamps) {
        home = at;
        homeYaw = yaw;
        entityData.set(DATA_HOME_YAW, yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
        if (getRole().lamplighter()) {
            lamps.clear();
            lamps.addAll(stageLamps);
        }
        lampStand = null;
    }

    /** The song they play: Song.CANCION through phase two, Song.PARA_SIEMPRE from phase three. */
    public int songId() { return entityData.get(DATA_SONG); }

    public boolean robbed() { return entityData.get(DATA_ROBBED); }

    public BandRole getRole() { return BandRole.byId(entityData.get(DATA_ROLE)); }

    protected void setRole(BandRole role) { entityData.set(DATA_ROLE, role.ordinal()); }

    /** One of El Requinto's band (HiredMariachiEntity), not the coliseum's: the boss, his cutscenes and the stage leave him alone. */
    public boolean hired() { return false; }

    /** The hired band: the song stops (the singer's downbeat cleared, SongPlayer lets go of it). */
    protected void clearSong() { entityData.set(DATA_SONG_START, 0); }

    public BandState getBandState() { return BandState.byId(stateId()); }

    /** The server tick (game time, low 31 bits) the song's first downbeat falls on; 0 before the count. */
    public int songStart() { return entityData.get(DATA_SONG_START); }

    public void setBandState(BandState s) {
        setStateId(s.ordinal());
        if (s == BandState.AGAPE) entityData.set(DATA_BARE, true);
    }

    // ------------------------------------------------------------------ what the boss does to them

    /** The clang: everyone asleep jolts awake and starts getting ready. */
    public void wake(int delay) {
        if (!getBandState().asleep()) return;
        this.delay = delay;
        woken = true;
        setBandState(BandState.STARTLE);
        if (getRole().dozer() && !kicked) say("sleepy", 40);
    }

    /** The singer, asleep in the front row: the boss's spatula on his head. Up he goes. */
    public void whack() {
        if (!getBandState().asleep()) return;
        woken = true;
        setBandState(BandState.WHACKED);
    }

    /** His chair kicked out from under him: up he gets, for good this time. */
    public void kick() {
        kicked = true;
        delay = 0;
        setBandState(BandState.STARTLE);
        say("kicked", 50);
    }

    /** Back asleep after the clang (the guitarron): his chair needs kicking. */
    public boolean dozing() { return woken && !kicked && getBandState() == BandState.SLEEP && stateTicks > 10; }

    /** The singer counts the band in; the first downbeat falls {@link BandState#COUNT} ticks from now. */
    public void count(int songStartTick) {
        entityData.set(DATA_SONG_START, songStartTick);
        if (getRole().singer()) setBandState(BandState.COUNT);
    }

    /** Everyone plays (the song started at {@code songStartTick}). */
    public void play(int songStartTick) {
        entityData.set(DATA_SONG_START, songStartTick);
        dueState = null;
        if (!getBandState().lamp()) setBandState(BandState.PLAY);      // off at the lamp: back to it when he is home
    }

    /** ...a given song: phase three's starts at its pickup, the singer alone, at {@code songStartTick}. */
    public void play(int songStartTick, int song) {
        entityData.set(DATA_SONG, song);
        play(songStartTick);
    }

    // ------------------------------------------------------------------ phase three

    /** The boss knocked down: the music stops dead, instruments still in hand. */
    public void stop() { if (getBandState() == BandState.PLAY || getBandState() == BandState.COUNT) setBandState(BandState.READY); }

    /** The boss over them, the requinto torn away: everyone cowers ({@code delay} ticks late, each his own way). */
    public void scare(int delay) {
        if (getRole().singer()) return;
        this.delay = delay;
        scareDue = true;
        dueState = null;
    }

    /** The singer: his requinto out of his hands. */
    public void rob() {
        entityData.set(DATA_ROBBED, true);
        setBandState(BandState.ROBBED);
        say("hey", 30);
    }

    /** The spotlight on the boss: they forget to be scared and watch. */
    public void awe() { if (getBandState() == BandState.SCARED || getBandState() == BandState.READY) setBandState(BandState.AWED); }

    /** The singer: the requinto back at him through the air (it lands in his hands now). */
    public void catchGuitar() {
        entityData.set(DATA_ROBBED, false);
        setBandState(BandState.CATCH);
    }

    /** Nobody dares start: they look at each other (the singer once he has the requinto in his hands). */
    public void nervous() {
        if (getBandState() == BandState.CATCH) nervousDue = true;
        else setBandState(BandState.NERVOUS);
    }

    private boolean nervousDue;

    /** He has turned on them ({@code delay} ticks late, each at his own moment): the singer, whose fault it is, on his feet and shaking; the rest of them down behind their arms. */
    public void quail(int delay) { nervousDue = false; due(getRole().singer() ? BandState.QUAKE : BandState.SCARED, delay); }

    /** "What are you waiting for?!": instruments up. */
    public void ready() {
        nervousDue = false;
        if (getBandState() != BandState.CATCH) setBandState(BandState.READY);
    }

    /** "GO!!!": all of them at once getting themselves together ({@code delay} ticks late, each into the next one's way). */
    public void scramble(int delay) {
        nervousDue = false;
        due(BandState.SCRAMBLE, delay);
    }

    // ------------------------------------------------------------------ phase four

    /** The scar has opened again: the music stops and every jaw drops ({@code delay} ticks late, each his own way). */
    public void shock(int delay) {
        stop();
        due(BandState.SHOCKED, delay);
    }

    /** The singer cannot believe it: his jaw, and then his shades go down his nose and off it. */
    public void agape() { due(BandState.AGAPE, 0); }

    /** He has risen and the stage is theirs: up on their toes, hyping each other up ({@code delay} ticks late, so nobody moves in step). */
    public void hype(int delay) { due(BandState.HYPED, delay); }

    /**
     * His story (2026-10-06, the user: "the band is animated singing while papon monologues... they should be listening intently"):
     * still, leaning in, mouths shut, eyes on him ({@code delay} ticks late, each in his own time).
     */
    public void listen(int delay) { due(BandState.LISTEN, delay); }

    /** Eyes on {@code who} while he listens (called every half second or so: he turns there and stays). */
    public void watch(Vec3 who) { if (getBandState() == BandState.LISTEN) turnTo(who, 50, 0); }

    /**
     * The souls rising out of the stands (P4_SOULS): the hype gone out of them, still, gazing up, hands clasped (2026-10-06,
     * the user: "the band looks like it's playing music at the soul harvesting: they shouldn't be"). Nobody plays.
     */
    public void rapt(int delay) { due(BandState.AWED, delay); }

    /** The last soul of them: his, and he knows it (gen_band_anims give()). */
    public void give() { due(BandState.GIVE, 0); }

    /** He has asked for their souls ({@code delay} ticks late); and here is this one's (boss/GuardianScene.LEAD before it goes). */
    public void dread(int delay) { due(BandState.DREAD, delay); }

    public void taken() { due(BandState.TAKEN, 0); }

    /** Where he is and what he is doing, tick by tick, through the last scene (PaponBossEntity.endScene). */
    public void led(@Nullable Vec3 at, float yaw, BandState s) {
        dueState = null;
        if (getBandState() != s) setBandState(s);
        if (at == null) return;
        acting = 3;                             // (or serverStep puts him back on his own place: he never got to his jefe in the game)
        setPos(at.x, at.y, at.z);
        setDeltaMovement(Vec3.ZERO);
        face(yaw);
    }

    /** The arrival (boss/WakeScene): what he is doing is written down for him; nothing here moves on by itself for as long as he is told every tick. */
    public void script(BandState s) {
        scripted = 3;
        dueState = null;
        woken |= s != BandState.SLEEP;
        kicked |= s == BandState.READY;
        if (getBandState() != s) setBandState(s);
    }

    private int scripted;

    /** The last song (boss/GuardianBand): the same, and how far he is off his own place, and which way round on it. */
    public void act(GuardianBand.Act a) {
        script(a.state());
        acting = 3;
        Vec3 p = (home != null ? home : position()).add(a.off());
        setPos(p.x, home != null ? Math.max(getY(), home.y - 0.5) : p.y, p.z);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        face(GuardianBand.yaw(homeYaw, a));
    }

    private int acting;

    /** "One last song": they settle, instruments up, waiting on the singer's nod. */
    public void settle() {
        dueState = null;
        BandState s = getBandState();
        if (s == BandState.HYPED || s == BandState.SHOCKED || s == BandState.AGAPE || s == BandState.AWED || s == BandState.LISTEN || s == BandState.GIVE || s.last() || s == BandState.DREAD || s == BandState.TAKEN) setBandState(BandState.READY);
    }

    /** A state he goes into in {@code delay} ticks (the scare's, the shock's, the hype's: everyone at his own moment). */
    @Nullable private BandState dueState;
    private int dueIn;

    private void due(BandState s, int delay) {
        if (!getBandState().ready() && !getBandState().lamp()) return;       // still asleep or dressing: he has not seen a thing
        scareDue = false;
        dueState = s;
        dueIn = delay;
    }

    private boolean scareDue;
    /** Ticks until a snatched instrument is back in his hands (the boss's guitar duel). */
    private int giveBackIn;

    /** A player of the band robbed of his instrument mid-song (phase three's guitar duel): he cowers without it. */
    public void snatch() {
        entityData.set(DATA_ROBBED, true);
        setBandState(BandState.SCARED);
        say("hey", 30);
    }

    /** ...and in {@code delay} ticks it is back in his hands (thrown back, or a spare): on with the song. */
    public void giveBack(int delay) { giveBackIn = Math.max(1, delay); }

    public void bow() {
        if (getBandState().lamp()) {
            lampStand = null;
            if (home != null) setPos(home.x, home.y, home.z);
        }
        if (getBandState() == BandState.PLAY || getBandState().ready() || getBandState().lamp()) setBandState(BandState.BOW);
    }

    protected void say(String line, int ticks) {
        Speech.say(this, ChatFormatting.GOLD, "speech.papon.band." + line, false, false, Math.max(ticks, (int) Math.ceil(lineTicks(line) / voicePitch()) + 4));
    }

    /** How long each recorded line of the band's runs, in ticks at pitch 1 (voice/band.json, tools/gen_band_voice.py). */
    @Nullable private static java.util.Map<String, Integer> lineTicks;

    static int lineTicks(String line) {
        if (lineTicks == null) {
            java.util.Map<String, Integer> m = new java.util.HashMap<>();
            try (java.io.InputStream in = MariachiEntity.class.getResourceAsStream("/assets/papon/voice/band.json")) {
                if (in != null) {
                    com.google.gson.JsonObject j = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                    float rate = j.get("rate").getAsFloat();
                    for (var e : j.getAsJsonObject("lines").entrySet()) m.put(e.getKey(), (int) Math.ceil(e.getValue().getAsJsonArray().size() / rate * 20));
                }
            } catch (Exception ignored) {}
            lineTicks = m;
        }
        return lineTicks.getOrDefault(line, 0);
    }

    /** A line of his own in a bubble (phase three's cutscene: the band's scared asides). */
    public void blurt(String line, int ticks) { say(line, ticks); }

    // ------------------------------------------------------------------ ticking

    @Override
    protected void serverStep(ServerLevel level) {
        getNavigation().stop();
        if (acting > 0) {
            acting--;
            return;
        }
        if (getBandState().lamp() && home != null && lampStand != null) {
            tickLamp(level);
            return;
        }
        if (home != null) {
            setPos(home.x, Math.max(getY(), home.y - 0.5), home.z);
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        // his place's way, or (for a while) round to whoever he is looking at, turning there and back unhurried
        float want = homeYaw;
        if (lookDelay > 0) lookDelay--;
        else if (lookTicks > 0 && turnAt != null) {
            lookTicks--;
            want = (float) (Mth.atan2(turnAt.z - getZ(), turnAt.x - getX()) * Mth.RAD_TO_DEG) - 90F;
        }
        float yaw = Mth.approachDegrees(getYRot(), want, 9F);
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
        BandState s = getBandState();
        if (s.lamp()) setBandState(BandState.PLAY);                    // lost his way (a reload): back to playing
        if (lampCooldown > 0) lampCooldown--;
        if (s == BandState.PLAY && !lamps.isEmpty() && lampCooldown == 0 && home != null && tickCount % 20 == 0) {
            boolean night = isNight(level);
            if (night != lit(level)) {
                lampOn = night;
                Vec3 lamp = Vec3.atBottomCenterOf(lamps.get(0));
                Vec3 away = new Vec3(home.x - lamp.x, 0, home.z - lamp.z).normalize();
                lampStand = new Vec3(lamp.x + away.x * 1.0, lamp.y, lamp.z + away.z * 1.0);
                lampAlong = 0;
                setBandState(BandState.LAMP_GO);
                return;
            }
        }
        int t = stateTicks;
        BandRole role = getRole();
        if (dueState != null && dueIn-- <= 0) {
            setBandState(dueState);
            dueState = null;
        }
        if (scareDue && delay-- <= 0) {
            scareDue = false;
            setBandState(BandState.SCARED);
            if (random.nextInt(3) == 0) say("ay_dios", 30);
        }
        if (scripted > 0 && --scripted >= 0 && s != BandState.COUNT) return;
        switch (s) {
            case ROBBED -> {
                if (t >= s.duration) setBandState(BandState.SCARED);
            }
            case CATCH -> {
                if (t == 20) say("got_it", 26);
                if (t >= s.duration) setBandState(nervousDue ? BandState.NERVOUS : BandState.READY);
                if (t >= s.duration) nervousDue = false;
            }
            case STARTLE -> {
                if (t >= s.duration + delay) setBandState(BandState.GETUP);
            }
            case WHACKED -> {
                if (t == 4) say("ouch", 26);
                if (t == 32) say("ya_voy", 40);
                if (t >= s.duration) setBandState(BandState.JACKET_SLOW);
            }
            case JACKET_SLOW -> {
                if (t == 40) say("sigh", 34);
                if (t >= s.duration) setBandState(BandState.HAT_SLOW);
            }
            case HAT_SLOW -> {
                if (t >= s.duration) setBandState(BandState.SHADES);
            }
            case GETUP -> {
                if (t == 22 && random.nextInt(3) == 0) say("yawn", 30);
                if (t >= s.duration) setBandState(role.dozer() && !kicked ? BandState.RESLEEP : BandState.JACKET);
            }
            case RESLEEP -> {
                if (t >= s.duration) setBandState(BandState.SLEEP);
            }
            case JACKET -> {
                if (t >= s.duration) setBandState(BandState.HAT);
            }
            case HAT -> {
                if (t >= s.duration) setBandState(role.singer() ? BandState.SHADES : BandState.GRAB);
            }
            case SHADES -> {
                if (t >= s.duration) setBandState(BandState.GRAB);
            }
            case GRAB -> {
                if (t >= s.duration) setBandState(BandState.READY);
            }
            case COUNT -> {
                // (2026-10-05) "¡Un, dos, tres, cuatro!" in his own voice (sound voice.band.count, the user's reference): the
                // clip starts 1.7 s in, its four words at half time, every other beat, "cuatro" over before the downbeat
                // (tools/gen_singer_voice.py)
                if (t == 34) say("count", 74);
            }
            default -> {}
        }
    }

    /** From the stage's point of view: dark enough for the lights. The hour is the fight's, not the world's (Dusk). */
    private boolean isNight(ServerLevel level) {
        return level.getEntitiesOfClass(PaponBossEntity.class, getBoundingBox().inflate(80)).stream().anyMatch(b -> Dusk.at(b.getBossState(), b.ticksInState(), b.isPhaseThree() || b.isMuertos()) > 0);
    }

    private boolean lit(ServerLevel level) {
        net.minecraft.world.level.block.state.BlockState b = level.getBlockState(lamps.get(0));
        return b.hasProperty(com.groid.papon.block.StageLampBlock.LIT) && b.getValue(com.groid.papon.block.StageLampBlock.LIT);
    }

    /**
     * The walk to the floodlight and back: a straight line to the spot in front of it (stepping down
     * off the riser on the way), the tug on its chain (both lights switch at SWITCH_TICK, the far one
     * a moment later), then home again and on with the song.
     */
    private void tickLamp(ServerLevel level) {
        BandState s = getBandState();
        double len = Math.max(0.5, home.distanceTo(lampStand));
        if (s == BandState.LAMP_GO || s == BandState.LAMP_BACK) {
            lampAlong = Mth.clamp(lampAlong + (s == BandState.LAMP_GO ? 1 : -1) * 0.085 / len, 0, 1);
            double k = lampAlong;
            // level along the riser, then a step down to the stage floor near the end
            double drop = Mth.clamp((k - 0.55) / 0.2, 0, 1);
            double y = Mth.lerp(drop, home.y, lampStand.y);
            setPos(Mth.lerp(k, home.x, lampStand.x), y, Mth.lerp(k, home.z, lampStand.z));
            Vec3 dir = s == BandState.LAMP_GO ? lampStand.subtract(home) : home.subtract(lampStand);
            face((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90F);
            if (s == BandState.LAMP_GO && k >= 1) setBandState(BandState.LAMP_SWITCH);
            if (s == BandState.LAMP_BACK && k <= 0) {
                setPos(home.x, home.y, home.z);
                face(homeYaw);
                lampStand = null;
                lampCooldown = 200;
                setBandState(BandState.PLAY);
            }
        } else if (s == BandState.LAMP_SWITCH) {
            setPos(lampStand.x, lampStand.y, lampStand.z);
            Vec3 lamp = Vec3.atBottomCenterOf(lamps.get(0));
            face((float) (Mth.atan2(lamp.z - lampStand.z, lamp.x - lampStand.x) * Mth.RAD_TO_DEG) - 90F);
            if (stateTicks == SWITCH_TICK) switchLamp(level, 0);
            if (stateTicks == SWITCH_TICK + 7 && lamps.size() > 1) switchLamp(level, 1);
            if (stateTicks == SWITCH_TICK + 2) say(lampOn ? "lamp_on" : "lamp_off", 40);
            if (stateTicks >= s.duration) setBandState(BandState.LAMP_BACK);
        }
        setDeltaMovement(Vec3.ZERO);
    }

    private static final int SWITCH_TICK = 16;

    private void switchLamp(ServerLevel level, int i) {
        net.minecraft.core.BlockPos p = lamps.get(i);
        net.minecraft.world.level.block.state.BlockState b = level.getBlockState(p);
        if (!b.hasProperty(com.groid.papon.block.StageLampBlock.LIT)) return;
        level.setBlock(p, b.setValue(com.groid.papon.block.StageLampBlock.LIT, lampOn), net.minecraft.world.level.block.Block.UPDATE_ALL);
        level.playSound(null, p, SoundEvents.LEVER_CLICK, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, lampOn ? 1.2F : 0.8F);
        level.playSound(null, p, lampOn ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 0.35F, 1.8F);
        if (lampOn) level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1.7, p.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
    }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && giveBackIn > 0 && --giveBackIn == 0) {
            entityData.set(DATA_ROBBED, false);
            if (getBandState() == BandState.SCARED && songStart() != 0) play(songStart(), songId());
        }
        if (level().isClientSide && getBandState().asleep() && tickCount % 30 == 0) {
            // the Z's: a snooze bubble drifting up off whoever is sleeping
            level().addParticle(ModParticles.SNOOZE.get(), getX(), getY() + getBbHeight() * 1.05, getZ(), 0, 0.02, 0);
        }
    }

    /** Every line of his is recorded (Speech.voiceOf): no babble (it was the villagers' "hmm"). */
    @Override
    protected Speech.Voice voice() { return new Speech.Voice(SoundEvents.EMPTY, 1.0F, 0.0F, 4); }

    /**
     * The band's lines are all one cloned voice (the singer's, tools/gen_band_voice.py): each member says them in his own
     * register, the rounder ones lower, the slim ones higher; the singer as recorded.
     */
    @Override
    public float voicePitch() { return voicePitch(getRole()); }

    /** A member's voice, told apart from the rest by pitch (the finale's trumpeter too: finale/client/OfrendaScript.said). */
    public static float voicePitch(BandRole r) {
        if (r.singer()) return 1.0F;
        return Mth.clamp(1.0F + (1.08F - r.width) * 0.55F + (r.ordinal() % 2 == 0 ? 0.03F : -0.03F), 0.84F, 1.14F);
    }

    /** Vocal cues the band never makes: their recorded Spanish lines say it (no villager or animal grunts, yawns, sighs). */
    private static final java.util.Set<String> MUTE = java.util.Set.of("grumble", "yelp", "sigh", "yawn", "grunt", "gulp", "hmm", "hype", "cheer");

    /** Trying their instruments as they pick them up: only when they first wake (2026-12-25, the user: "when Papon walks to them they have the tuning up sound which we dont want"). */
    private static final java.util.Set<String> TUNING = java.util.Set.of("toot", "violin_tune", "strum", "maraca");

    /** The animations' cues, the band's way: the gasp in his own voice, nothing that isn't a recorded voice or foley. */
    @Override
    protected <T extends TacoNpc> void onSoundCue(software.bernie.geckolib.core.keyframe.event.SoundKeyframeEvent<T> event) {
        String cue = event.getKeyframeData().getSound();
        if (MUTE.contains(cue) || isDead() && TUNING.contains(cue)) return;
        if (cue.equals("gasp")) {
            level().playLocalSound(getX(), getEyeY(), getZ(), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(com.groid.papon.PaponMod.id("voice.band.gasp")),
                    net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, voicePitch() * (0.96F + random.nextFloat() * 0.08F), false);
            return;
        }
        super.onSoundCue(event);
    }

    // ------------------------------------------------------------------ animation

    private static final RawAnimation[] SLEEPS = {RawAnimation.begin().thenLoop("animation.mariachi.sleep_a"),
            RawAnimation.begin().thenLoop("animation.mariachi.sleep_b"), RawAnimation.begin().thenLoop("animation.mariachi.sleep_c")};

    private static final java.util.Map<String, RawAnimation> ANIMS = new java.util.concurrent.ConcurrentHashMap<>();

    private static RawAnimation once(String name) {
        return ANIMS.computeIfAbsent(name, n -> RawAnimation.begin().thenPlayAndHold("animation.mariachi." + n));
    }

    private static RawAnimation loop(String name) {
        return ANIMS.computeIfAbsent(name, n -> RawAnimation.begin().thenLoop("animation.mariachi." + n));
    }

    private static final RawAnimation RESLEEP = once("resleep"), HAT = once("hat"), SHADES = once("shades"), COUNT = once("count"),
            BOW = once("bow"), HAT_SLOW = once("hat_slow"),
            SCARED = loop("scared"), ROBBED = once("robbed"), AWED = loop("awed"), CATCH = once("catch");

    /** The jaw drop, then held: half of them limp-armed, the rest with their hands on their heads. */
    private static final RawAnimation[] SHOCKED = {RawAnimation.begin().thenPlay("animation.mariachi.jaw_drop").thenLoop("animation.mariachi.shocked_a"),
            RawAnimation.begin().thenPlay("animation.mariachi.jaw_drop").thenLoop("animation.mariachi.shocked_b")};

    /** Gordo has the only chair; everyone else sleeps (and wakes, and dresses) sitting on the stage floor. */
    private String chair(String name) { return getRole().dozer() && !hired() ? name : name + "_floor"; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::animate).setSoundKeyframeHandler(this::onSoundCue));
    }

    /** What a clip's clock is behind the entity's by (client/DeathFx.lag, on the client: slow, and stopped, in scene 7). */
    public static java.util.function.ToDoubleFunction<MariachiEntity> behind = m -> 0;

    @Override
    public double getTick(Object o) { return tickCount - (level().isClientSide ? behind.applyAsDouble(this) : 0); }

    private PlayState animate(AnimationState<MariachiEntity> event) {
        BandRole role = getRole();
        String kind = role.animKind();
        RawAnimation next = switch (getBandState()) {
            case SLEEP -> role.dozer() && !hired() ? SLEEPS[1] : loop(chair("sleep_" + "abc".charAt(role.ordinal() % 3)));
            case STARTLE -> once(chair("startle"));
            case GETUP -> once(chair("getup"));
            case RESLEEP -> RESLEEP;
            case JACKET -> once(chair("jacket"));
            case HAT -> HAT;
            case SHADES -> SHADES;
            case GRAB -> once("grab_" + kind);
            case READY -> loop("ready_" + kind);
            case COUNT -> COUNT;
            case PLAY -> loop("play_" + (role.singer() ? "singer" : kind));
            case BOW -> BOW;
            case LAMP_GO, LAMP_BACK -> loop("lamp_walk");
            case LAMP_SWITCH -> once("lamp_switch");
            case WHACKED -> once(chair("whacked"));
            case JACKET_SLOW -> once(chair("jacket_slow"));
            case HAT_SLOW -> HAT_SLOW;
            case SCARED -> SCARED;
            case ROBBED -> ROBBED;
            case AWED -> AWED;
            case CATCH -> CATCH;
            case NERVOUS -> loop(role.ordinal() % 2 == 0 ? "nervous_a" : "nervous_b");
            case SHOCKED -> SHOCKED[role.ordinal() % 3 == 1 ? 1 : 0];
            case HYPED -> loop("hype_" + kind);
            case LISTEN -> loop("listen_" + "abc".charAt(role.ordinal() % 3));
            case FOLLOW -> loop("march_" + kind);
            case FIN_MOP -> once("fin_mop");
            case FIN_DOUBLE -> once("fin_double");
            case FIN_WAVE -> loop("fin_wave");
            case FIN_MAESTRO -> once("fin_maestro");
            case GIVE -> once("give");
            case QUAKE -> once("quake");
            case SCRAMBLE -> once("scramble_" + (role.singer() ? "singer" : kind));
            case AGAPE -> once("agape");
            case DREAD -> loop("dread_" + "ab".charAt(role.ordinal() % 2));
            case TAKEN -> once("taken_" + "ab".charAt(role.ordinal() % 2));
            case END_RUN -> loop("end_run");
            case END_STOP -> once("end_stop");
            case END_HOLD -> loop("end_hold");
            case END_PLAY -> once("end_play");
            case END_BARE -> once("end_bare");
            case END_BOW -> once("end_bow");
            case END_CAUGHT -> once("end_caught");
            case END_STILL -> once("end_still");
            case END_FRONT -> once("end_front");
            case END_TELLS -> once("end_tells");
            case END_CRY -> loop("end_cry_" + "abc".charAt(role.ordinal() % 3));
            case GAZE, STOIC, SOLO, TIP, GATHER, HUG, PUMP -> GuardianBand.loops(role, getBandState()) ? loop(GuardianBand.clip(role, getBandState())) : once(GuardianBand.clip(role, getBandState()));
        };
        return event.setAndContinue(next);
    }

    // ------------------------------------------------------------------ saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", entityData.get(DATA_ROLE));
        tag.putInt("Band", stateId());
        tag.putInt("SongStart", songStart());
        tag.putInt("Song", songId());
        tag.putBoolean("Robbed", robbed());
        tag.putBoolean("Kicked", kicked);
        tag.putBoolean("Woken", woken);
        tag.putBoolean("Dead", isDead());
        tag.putBoolean("Bare", entityData.get(DATA_BARE));
        if (home != null) {
            tag.putDouble("HX", home.x);
            tag.putDouble("HY", home.y);
            tag.putDouble("HZ", home.z);
        }
        tag.putFloat("HYaw", homeYaw);
        long[] l = new long[lamps.size()];
        for (int i = 0; i < l.length; i++) l[i] = lamps.get(i).asLong();
        tag.putLongArray("Lamps", l);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_ROLE, tag.getInt("Role"));
        setStateId(tag.getInt("Band"));
        entityData.set(DATA_SONG_START, tag.getInt("SongStart"));
        entityData.set(DATA_SONG, tag.getInt("Song"));
        entityData.set(DATA_ROBBED, tag.getBoolean("Robbed"));
        kicked = tag.getBoolean("Kicked");
        woken = tag.getBoolean("Woken");
        entityData.set(DATA_BARE, tag.getBoolean("Bare"));
        setDead(tag.getBoolean("Dead"));
        if (tag.contains("HX")) home = new Vec3(tag.getDouble("HX"), tag.getDouble("HY"), tag.getDouble("HZ"));
        homeYaw = tag.getFloat("HYaw");
        entityData.set(DATA_HOME_YAW, homeYaw);
        lamps.clear();
        for (long l : tag.getLongArray("Lamps")) lamps.add(net.minecraft.core.BlockPos.of(l));
    }
}
