package com.groid.papon.entity.npc;

import com.groid.papon.PaponConfig;
import com.groid.papon.PaponMod;
import com.groid.papon.boss.HostScene;
import com.groid.papon.boss.StallScene;
import com.groid.papon.boss.TacoBoss;
import com.groid.papon.entity.Speech;
import com.groid.papon.entity.WanderingPaponEntity;
import com.groid.papon.journey.TacoLine;
import com.groid.papon.journey.TacoTruckScene;
import com.groid.papon.network.PaponNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Papon who works the Taco Truck window, and the boss to come. He runs the line: takes the
 * order of whoever is at the front, cooks, hands the taco over, and calls the next one up, but
 * only while a player is standing in line ({@link #isServing}). The Wandering Papon is in that line
 * too; when he reaches the window he hands over his Taco Coupon, and {@link TacoBoss#startFight} takes it from there.
 *
 * The queue is a list of entity UUIDs in line order (customers, then the Wandering Papon). It is
 * the authority on who stands where: every tick each member is told its slot.
 *
 * After the fight ({@link #reform}) he is back at his window as his own ghost (boss/HostScene: his work; client/HostPapon draws him with the boss's rig, face and voice). Whoever
 * beat him is brought to it out of the finale's black, his opening plays (scene 8), Gerbin comes up to the counter with their pillow, and his menu (right-click him:
 * client/TacoMenuScreen) is free, for good. Anybody who was not there for it has all of that the first time they come by.
 */
public class TacoVendorEntity extends TacoNpc {
    private static final String ANIM = "animation.papon_npc.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(ANIM + "vendor_idle");
    private static final RawAnimation TAKE_ORDER = RawAnimation.begin().thenLoop(ANIM + "vendor_take_order");
    private static final RawAnimation COOK = RawAnimation.begin().thenLoop(ANIM + "vendor_cook");
    private static final RawAnimation SERVE = RawAnimation.begin().thenPlayAndHold(ANIM + "vendor_serve");
    private static final RawAnimation INSPECT = RawAnimation.begin().thenPlayAndHold(ANIM + "vendor_inspect");
    private static final RawAnimation WAVE = RawAnimation.begin().thenPlayAndHold(ANIM + "vendor_wave");
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_TACO =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TacoVendorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_FRIENDLY =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TacoVendorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

    /** A queued entity not seen for this long (unloaded for good, or removed) leaves the line. */
    private static final int MISSING_LIMIT = 400;
    /** How close the one at the front must be to the ordering spot to be served. */
    private static final double AT_WINDOW = 0.75;

    @Nullable private TacoLine line;
    private final List<UUID> queue = new ArrayList<>();
    private final Map<UUID, Integer> missing = new HashMap<>();
    private int served;
    private int total;
    private boolean serving;
    /** Friendly: the orders off his menu (player, taco) still to make; the one on the grill. */
    private final java.util.ArrayDeque<int[]> orderTacos = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<UUID> orderBy = new java.util.ArrayDeque<>();
    @Nullable private UUID cookingFor;
    private int cookingTaco;
    /** Friendly: those who beat him and have not been back since (saved); until when he has them brought, wherever they are; and those his opening has been played to. */
    private final java.util.Set<UUID> awaited = new java.util.LinkedHashSet<>();
    private long callUntil;
    private final java.util.Set<UUID> greeted = new java.util.HashSet<>();
    /** Friendly: who has found his menu (no more hints for them); when each was last at the window. */
    private final java.util.Set<UUID> regulars = new java.util.HashSet<>();
    private final Map<UUID, Long> seen = new HashMap<>();

    public TacoVendorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(false);
    }

    @Override
    protected Speech.Voice voice() { return new Speech.Voice(SoundEvents.WANDERING_TRADER_AMBIENT, 0.9F, 0.55F, 4); }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FRIENDLY, false);
        entityData.define(DATA_TACO, 0);
    }

    /** Friendly: which of the four he is at. In his disguise: how many passes at the griddle this order takes. (Synced: client/HostPapon draws it.) */
    public int taco() { return entityData.get(DATA_TACO); }

    /** Beaten and back at work, all smiles: the free menu. */
    public boolean isFriendly() { return entityData.get(DATA_FRIENDLY); }

    /**
     * Chef Papon, beaten: back behind his counter at {@code at}, the same truck, friendly from now on, and {@code winners} are brought to him. Any other vendor at that window is sent
     * home. (They may have been a finale away: the truck is not loaded yet, and Gerbin with it. He is looked for once it is: {@link #friendlyStep}.)
     */
    public static TacoVendorEntity reform(ServerLevel level, Vec3 at, TacoLine line, java.util.Collection<ServerPlayer> winners) {
        net.minecraft.core.BlockPos spot = net.minecraft.core.BlockPos.containing(at);
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(spot), 3, spot);
        level.getChunkAt(spot);
        for (TacoVendorEntity old : level.getEntitiesOfClass(TacoVendorEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(3))) old.discard();
        TacoVendorEntity v = com.groid.papon.registry.ModEntities.TACO_VENDOR.get().create(level);
        if (v == null) return null;
        float yaw = line.out().toYRot();
        v.moveTo(at.x, at.y, at.z, yaw, 0);
        v.setYHeadRot(yaw);
        v.setYBodyRot(yaw);
        v.line = line;
        v.entityData.set(DATA_FRIENDLY, true);
        v.setVendorState(VendorState.IDLE);
        for (ServerPlayer p : winners) {
            v.awaited.add(p.getUUID());
            // dark until he has them at the window: no look at the field they fell asleep in
            PaponNetwork.fade(p, 1, 120, 10);
        }
        v.callUntil = level.getGameTime() + 1200;
        level.addFreshEntity(v);
        PaponMod.LOG.info("[boss] Chef Papon is back at his window at {}, friendly, waiting for {}", v.blockPosition(), v.awaited.size());
        return v;
    }

    /** From his menu (PaponNetwork.OrderTaco): {@code p} would like taco {@code taco}. On the house. */
    public void order(ServerPlayer p, int taco) {
        if (!isFriendly() || taco < 0 || taco >= com.groid.papon.registry.ModItems.TACOS.size() || p.distanceToSqr(this) > 10 * 10) return;
        if (p.getUUID().equals(cookingFor) || orderBy.contains(p.getUUID()) || orderBy.size() >= 6) {
            p.displayClientMessage(Component.translatable("message.papon.vendor.wait").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        orderBy.add(p.getUUID());
        orderTacos.add(new int[]{taco});
        if (regulars.add(p.getUUID())) p.displayClientMessage(Component.empty(), true);
        line(ChatFormatting.GOLD, "vendor_order" + random.nextInt(3));
    }

    /** One of his recorded lines, nothing in the chat. */
    private void line(ChatFormatting color, String id) {
        com.groid.papon.boss.VoiceLines.Line v = com.groid.papon.boss.VoiceLines.line(id);
        Speech.say(this, color, "speech.papon.boss2." + id, false, false, v == null ? 40 : v.ticks() + 12);
    }

    /** Friendly: the menu's orders, and whoever comes by. */
    private void friendlyStep(ServerLevel level) {
        bringBack(level);
        if (isOpening()) return;
        switch (getVendorState()) {
            case IDLE -> {
                if (stateTicks < 6) break;
                if (!orderBy.isEmpty() && !gerbinHere(level)) {
                    cookingFor = orderBy.poll();
                    cookingTaco = orderTacos.poll()[0];
                    entityData.set(DATA_TACO, cookingTaco);
                    setVendorState(VendorState.COOKING);
                } else if (tickCount % 10 == 0) welcome(level);
            }
            case COOKING -> {
                sizzle(level);
                if (stateTicks == HostScene.TOSS) level.playSound(null, getX(), getY() + 1.6, getZ(), sound("finale.pop"), SoundSource.NEUTRAL, 0.6F, 0.95F);
                if (stateTicks == HostScene.CATCH) level.playSound(null, getX(), getY() + 1.6, getZ(), sound("finale.pop"), SoundSource.NEUTRAL, 0.8F, 1.1F);
                if (stateTicks >= HostScene.COOK) setVendorState(VendorState.SERVING);
            }
            case SERVING -> {
                if (stateTicks == HostScene.GIVE) line(ChatFormatting.GOLD, "vendor_serve" + random.nextInt(3));
                if (stateTicks == HostScene.GIVE + 7) {
                    Player p = cookingFor == null ? null : level.getPlayerByUUID(cookingFor);
                    ItemStack taco = new ItemStack(com.groid.papon.registry.ModItems.TACOS.get(cookingTaco).get());
                    if (p != null && p.distanceToSqr(this) < 16 * 16) {
                        if (!p.getInventory().add(taco)) p.drop(taco, false);
                        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.2F);
                    } else {
                        Vec3 c = line.counter();
                        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, c.x, c.y + 0.4, c.z, taco));
                    }
                }
                if (stateTicks >= HostScene.SERVE) {
                    cookingFor = null;
                    setVendorState(VendorState.IDLE);
                }
            }
            case GREETING -> { if (stateTicks >= HostScene.GREET) setVendorState(VendorState.IDLE); }
            default -> setVendorState(VendorState.IDLE);
        }
        if (tickCount % 200 == 7) TacoTruckScene.ensureGerbin(level, line);
        if (tickCount % 40 == 0 && !gerbinHere(level)) {
            for (ServerPlayer p : level.players()) {
                if (!level.getEntitiesOfClass(GerbinEntity.class, getBoundingBox().inflate(8), g -> g.owes(p)).isEmpty()) continue;
                if (!regulars.contains(p.getUUID()) && p.distanceToSqr(line.slot(0)) < 4 * 4) {
                    p.displayClientMessage(Component.translatable("status.papon.line.free").withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
    }

    /** Somebody at the window who has not been for a while: his arms go up, and for whoever beat him, a word. */
    private void welcome(ServerLevel level) {
        long now = level.getGameTime();
        boolean anyone = false, champion = false;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(line.slot(0)) > 7 * 7) continue;
            Long was = seen.put(p.getUUID(), now);
            if (was != null && now - was < 2400) continue;
            anyone = true;
            champion |= greeted.contains(p.getUUID());
        }
        if (!anyone) return;
        setVendorState(VendorState.GREETING);
        if (champion) line(ChatFormatting.GOLD, "open_late");
    }

    /** Gerbin is up at the counter with somebody's present: his arm stays in. */
    private boolean gerbinHere(ServerLevel level) {
        return !level.getEntitiesOfClass(GerbinEntity.class, getBoundingBox().inflate(4), GerbinEntity::atCounter).isEmpty();
    }

    private static net.minecraft.sounds.SoundEvent sound(String name) { return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(PaponMod.id(name)); }

    /** The griddle, while there is something on it. */
    private void sizzle(ServerLevel level) {
        if (stateTicks % 9 == 1 && stateTicks < HostScene.TOSS) {
            Vec3 g = position().add(-line.out().getStepX() * 3.4, 0.6, -line.out().getStepZ() * 3.4);
            level.playSound(null, g.x, g.y, g.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.NEUTRAL, 1.2F, 1.0F + 0.05F * (stateTicks % 4));
        }
    }

    /** The curtain on them: ticks since the picture went. */
    private int curtain;
    /** His ghost is opening the truck (BossState.P6_OPEN): he is that ghost until it is over, and not seen here. */
    private boolean opening;

    public boolean isOpening() { return opening || curtain > 0; }

    /** (the game puts everybody's back to what their potions say, on their first tick and at every new one: he stood in the window inside his own ghost, 2026-12-27) */
    @Override
    protected void updateInvisibilityStatus() {
        super.updateInvisibilityStatus();
        if (opening) setInvisible(true);
    }

    /**
     * Whoever he is waiting for, once they are here (just out of the finale: from wherever they were left; later: come to the window by themselves): the picture goes, all of them
     * are stood at his window in the dark, and it comes back on scene 8 (boss/ShopScene). After it Gerbin owes each of them a pillow.
     */
    private void bringBack(ServerLevel level) {
        if (opening || awaited.isEmpty()) return;
        double reach = level.getGameTime() < callUntil ? 256 : 8;
        List<ServerPlayer> here = new ArrayList<>();
        for (UUID id : awaited) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.isAlive() && !p.isSpectator() && p.level() == level && p.distanceToSqr(line.slot(0)) < reach * reach) here.add(p);
        }
        if (here.isEmpty()) {
            curtain = 0;
            return;
        }
        curtain++;
        boolean dark = level.getGameTime() < callUntil;
        if (curtain == 1) for (ServerPlayer p : here) PaponNetwork.fade(p, dark ? 1 : 14, dark ? 35 : 22, 24);
        if (curtain == 15) {
            float yaw = line.out().getOpposite().toYRot();
            for (int i = 0; i < here.size(); i++) {
                ServerPlayer p = here.get(i);
                Vec3 at = line.slot(0).add(Vec3.atLowerCornerOf(line.out().getNormal()).scale(1.5 * i));
                if (p.isPassenger()) p.stopRiding();
                p.teleportTo(level, at.x, at.y, at.z, yaw, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.fallDistance = 0;
            }
        }
        if (curtain < 26) return;
        curtain = 0;
        List<UUID> who = here.stream().map(ServerPlayer::getUUID).toList();
        open(level, who);
    }

    private void open(ServerLevel level, List<UUID> who) {
        if (opening || line == null) return;
        opening = com.groid.papon.boss.TacoBoss.openShop(level, line, () -> after(level, who));
        setInvisible(opening);
        if (!opening) after(level, who);
    }

    /** The scene is over: he is himself, and Gerbin has something for them. */
    private void after(ServerLevel level, List<UUID> who) {
        opening = false;
        setInvisible(false);
        setVendorState(VendorState.IDLE);
        for (UUID id : who) {
            greeted.add(id);
            seen.put(id, level.getGameTime());
        }
        // still dark: a step back from the counter, looking up at him, not at the paint under it
        int i = 0;
        for (UUID id : who) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null || p.level() != level || p.distanceToSqr(line.slot(0)) > 16 * 16) continue;
            Vec3 at = line.slot(0).add(Vec3.atLowerCornerOf(line.out().getNormal()).scale(1 + 1.5 * i++));
            p.teleportTo(level, at.x, at.y, at.z, line.out().getOpposite().toYRot(), i == 1 ? -20 : -12);
        }
        List<UUID> winners = who.stream().filter(awaited::remove).toList();
        if (!winners.isEmpty()) GerbinEntity.owe(level, line, winners);
    }

    /** Scene 8, now (also /papon shop). */
    public void open(ServerLevel level) { open(level, level.players().stream().filter(p -> p.distanceToSqr(this) < 32 * 32).map(ServerPlayer::getUUID).toList()); }

    public VendorState getVendorState() { return VendorState.byId(stateId()); }

    private void setVendorState(VendorState s) {
        if (WanderingPaponEntity.debugEscort && s != getVendorState()) {
            PaponMod.LOG.info("[debug] vendor {} {} -> {} (queue {}, served {}/{})", getUUID().toString().substring(0, 8),
                    getVendorState(), s, queue.size(), served, total);
        }
        setStateId(s.ordinal());
    }

    @Nullable
    public TacoLine getLine() { return line; }

    /** Opens for business at a truck, with these customers already in line, front first. */
    public void open(TacoLine line, List<? extends Entity> customers) {
        this.line = line;
        queue.clear();
        for (Entity e : customers) queue.add(e.getUUID());
        total = queue.size();
        served = 0;
        setVendorState(VendorState.IDLE);
    }

    /** Puts someone at the back of the line. */
    public void join(Entity e) {
        if (!queue.contains(e.getUUID())) {
            queue.add(e.getUUID());
            total++;
        }
    }

    public boolean acceptsCustomers() {
        VendorState s = getVendorState();
        return line != null && !isFriendly() && !s.unmasking() && s != VendorState.INSPECTING;
    }

    /** Line position of someone, or -1. */
    public int positionOf(UUID id) { return queue.indexOf(id); }

    public int queueSize() { return queue.size(); }

    public int servedCount() { return served; }

    public int totalCount() { return total; }

    /** True while a player is in line, so the line is moving. */
    public boolean isServing() { return serving; }

    // ------------------------------------------------------------------ the line

    @Override
    protected void serverStep(ServerLevel level) {
        getNavigation().stop();
        if (line == null) return;
        if (tickCount % 20 == 3 && alreadyRun(level)) return;
        setYRot(line.out().toYRot());
        yBodyRot = getYRot();
        if (getVendorState() != VendorState.COOKING) yHeadRot = getYRot();
        if (isFriendly()) {
            friendlyStep(level);
            return;
        }

        List<Entity> members = resolveQueue(level);
        serving = playerInLine(level);
        Entity head = members.isEmpty() ? null : members.get(0);

        switch (getVendorState()) {
            case IDLE -> {
                if (stateTicks >= 12 && closingTime(level)) setVendorState(VendorState.CLOSED);
                if (stateTicks < 12 || head == null || !serving) break;
                if (head.position().distanceToSqr(line.slot(0)) > AT_WINDOW * AT_WINDOW) break;
                if (head instanceof TacoCustomerEntity c && c.isWaitingInLine()) {
                    setVendorState(VendorState.TAKING_ORDER);
                    c.beginOrder();
                } else if (head instanceof WanderingPaponEntity w && w.getPaponState() == com.groid.papon.entity.PaponState.QUEUED) {
                    setVendorState(VendorState.INSPECTING);
                }
            }
            case TAKING_ORDER -> {
                if (!(head instanceof TacoCustomerEntity c)) {
                    setVendorState(VendorState.IDLE);
                    break;
                }
                if (stateTicks == c.kind().orderTicks - 22) { line(ChatFormatting.GOLD, "order" + random.nextInt(3), false, true, 40); }
                if (stateTicks >= c.kind().orderTicks) {
                    entityData.set(DATA_TACO, c.kind().cookCycles);
                    setVendorState(VendorState.COOKING);
                    c.waitForFood();
                }
            }
            case COOKING -> {
                cookingEffects(level);
                if (!(head instanceof TacoCustomerEntity c)) {
                    setVendorState(VendorState.IDLE);
                    break;
                }
                if (stateTicks >= Customer.COOK * c.kind().cookCycles) {
                    setVendorState(VendorState.SERVING);
                    c.receive();
                }
            }
            case SERVING -> {
                if (stateTicks == StallScene.GIVE - 3) { line(ChatFormatting.GOLD, "serve" + random.nextInt(3), false, true, 36); }
                if (stateTicks == StallScene.BELL) level.playSound(null, line.counter().x, line.counter().y, line.counter().z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.7F, 1.78F);
                if (stateTicks >= Customer.SERVE) {
                    if (head instanceof TacoCustomerEntity c) {
                        c.leave();
                        queue.remove(c.getUUID());
                        served++;
                    }
                    setVendorState(VendorState.IDLE);
                }
            }
            case INSPECTING -> {
                if (!(head instanceof WanderingPaponEntity)) {
                    setVendorState(VendorState.IDLE);
                    break;
                }
                // from here he is the boss: the little one gives him the coupon in the scene itself (BossState.TRUCK)
                if (stateTicks >= VendorState.INSPECTING.duration) {
                    TacoBoss.startFight(level, this);
                    return;
                }
            }
            // saves from when the unmasking was his own: straight to it
            case FRAUD, FURIOUS, EXPOSED, UNMASK, REALIZE, RAGE -> {
                TacoBoss.startFight(level, this);
                return;
            }
            case GREETING -> setVendorState(VendorState.IDLE);
            case CLOSED -> {
                if (stateTicks == 4) line(ChatFormatting.GOLD, "closed", false, true, 50);
                if (stateTicks == StallScene.shutAt()) level.playSound(null, shutter().x, shutter().y, shutter().z, sound("boss.shutter_down"), SoundSource.NEUTRAL, 1.0F, 1.0F);
                if (stateTicks > StallScene.shutAt() + 40 && !closingTime(level)) setVendorState(VendorState.OPENING);
            }
            case OPENING -> {
                if (stateTicks == 4) level.playSound(null, shutter().x, shutter().y, shutter().z, sound("boss.shutter_up"), SoundSource.NEUTRAL, 1.0F, 1.0F);
                if (stateTicks == 26) line(ChatFormatting.GOLD, "dawn", false, true, 50);
                if (stateTicks >= VendorState.OPENING.duration) setVendorState(VendorState.IDLE);
            }
        }
        if (line != null && tickCount % 200 == 7 && !getVendorState().unmasking()) TacoTruckScene.ensureGerbin(level, line);

        assignSlots(members);
        if (tickCount % 20 == 0) statusToPlayers(level, members);
    }

    /** How long the shutter takes to come down (from StallScene.shutAt). */
    private static final int SHUT = 17;

    /**
     * One window, one Papon (2026-12-26, the user: "there are 2 Papons in the truck and it closes twice": a truck had been set down where one stood already, and both crews worked it).
     * The one who has been beaten stays before anybody; then whoever has the Wandering Papon in his line; then whoever came last. The other goes, and his line with him.
     */
    private boolean alreadyRun(ServerLevel level) {
        for (TacoVendorEntity o : level.getEntitiesOfClass(TacoVendorEntity.class, getBoundingBox().inflate(3), e -> e != this && e.isAlive())) {
            int mine = (isFriendly() ? 2 : 0) + (hasPapon(level) ? 1 : 0), theirs = (o.isFriendly() ? 2 : 0) + (o.hasPapon(level) ? 1 : 0);
            if (mine > theirs || mine == theirs && (tickCount < o.tickCount || tickCount == o.tickCount && getId() > o.getId())) o.sendHome(level);
            else {
                sendHome(level);
                return true;
            }
        }
        return false;
    }

    private boolean hasPapon(ServerLevel level) {
        for (UUID id : queue) { if (level.getEntity(id) instanceof WanderingPaponEntity) return true; }
        return false;
    }

    /** Him and everybody waiting for him (never the Wandering Papon: whoever has the window calls him over). */
    private void sendHome(ServerLevel level) {
        for (UUID id : queue) { if (level.getEntity(id) instanceof TacoCustomerEntity c) c.discard(); }
        PaponMod.LOG.info("[truck] a second crew at the same window at {}: gone", blockPosition().toShortString());
        discard();
    }

    /** Sundown to sunup by the world's clock. Where there is neither, he never closes. */
    private static boolean closingTime(ServerLevel level) {
        if (level.dimensionType().hasFixedTime()) return false;
        long t = Math.floorMod(level.getDayTime(), 24000L);
        return t >= 12000 && t < 23800;
    }

    /** Shut for the night, or about to be. */
    public boolean isClosed() { return getVendorState() == VendorState.CLOSED; }

    private Vec3 shutter() { return line.counter().add(0, 1, 0); }

    /** (Drawn: client/VendorRenderer.) How far down the shutter is, 0 .. 1: it drops, and bounces once on the counter. Down already for whoever has only just come. */
    public float shutter(float partial) {
        float t = ticksInState() + partial;
        if (getVendorState() == VendorState.OPENING) {
            float u = net.minecraft.util.Mth.clamp((t - 4) / 24, 0, 1);
            return 1 - u * u * (3 - 2 * u);
        }
        if (!isClosed()) return 0;
        if (tickCount - ticksInState() < 4) return 1;
        float u = (t - StallScene.shutAt()) / SHUT;
        return u <= 0 ? 0 : u < 1 ? (float) Math.pow(u, 1.7) : 1 - 0.035F * Math.max(0, net.minecraft.util.Mth.sin(Math.min(1, (u - 1) * 3.4F) * net.minecraft.util.Mth.PI));
    }

    /** (The shutter is five blocks wide.) */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() { return super.getBoundingBoxForCulling().inflate(3, 1, 3); }

    /** The queue as live entities, dropping anyone gone for good. */
    private List<Entity> resolveQueue(ServerLevel level) {
        List<Entity> out = new ArrayList<>();
        for (UUID id : new ArrayList<>(queue)) {
            Entity e = level.getEntity(id);
            if (e == null || !e.isAlive()) {
                int m = missing.merge(id, 1, Integer::sum);
                if (m > MISSING_LIMIT || (e != null && !e.isAlive())) {
                    queue.remove(id);
                    missing.remove(id);
                }
                continue;
            }
            missing.remove(id);
            out.add(e);
        }
        return out;
    }

    private void assignSlots(List<Entity> members) {
        int wanderAt = -1;
        for (int i = 0; i < members.size(); i++) { if (members.get(i) instanceof WanderingPaponEntity) wanderAt = i; }
        for (int i = 0; i < members.size(); i++) {
            Entity e = members.get(i);
            if (e instanceof TacoCustomerEntity c) {
                c.setLineSlot(getUUID(), line, i);
            } else if (e instanceof WanderingPaponEntity w) { w.setLineSlot(getUUID(), line, i, served, total, isClosed()); }
        }
    }

    /** Where the player should stand: right behind the last one in line. */
    public Vec3 playerSlot() { return line == null ? position() : line.slot(queue.size()); }

    private boolean playerInLine(ServerLevel level) {
        if (WanderingPaponEntity.debugEscort) return true;
        Vec3 spot = playerSlot();
        double r = PaponConfig.LINE_SLACK.get();
        for (Player p : level.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            if (!PaponConfig.REQUIRE_PLAYER_IN_LINE.get()) {
                if (p.distanceToSqr(line.slot(0)) < 32 * 32) return true;
                continue;
            }
            double dx = p.getX() - spot.x;
            double dz = p.getZ() - spot.z;
            // anywhere from your spot back down the lane counts as being in line
            double along = line.along(p.position()) - line.along(spot);
            double lateral = Math.abs(dx * line.side().getStepX() + dz * line.side().getStepZ());
            if (Math.abs(p.getY() - spot.y) < 4 && lateral <= r && along >= -r && along <= r + 6) return true;
        }
        return false;
    }

    /** Action bar for everyone near the truck, plus a marker on the spot while nobody is in line. */
    private void statusToPlayers(ServerLevel level, List<Entity> members) {
        VendorState s = getVendorState();
        if (s.unmasking() || s == VendorState.INSPECTING) return;
        int ahead = members.size();
        boolean papon = false;
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i) instanceof WanderingPaponEntity) {
                ahead = i;
                papon = true;
            }
        }
        Component msg = s == VendorState.CLOSED || s == VendorState.OPENING ? Component.translatable("status.papon.line.closed").withStyle(ChatFormatting.LIGHT_PURPLE) : serving
                ? Component.translatable(papon ? "status.papon.line.papon" : "status.papon.line.you", ahead)
                        .withStyle(ChatFormatting.GOLD)
                : Component.translatable("status.papon.line.join").withStyle(ChatFormatting.RED);
        Vec3 spot = playerSlot();
        for (ServerPlayer p : level.players()) { if (p.distanceToSqr(spot) < 48 * 48) p.displayClientMessage(msg, true); }
        if (!serving && !isClosed()) { level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x, spot.y + 0.2, spot.z, 10, 0.45, 0.05, 0.45, 0); }
    }

    private void cookingEffects(ServerLevel level) {
        int pass = stateTicks % StallScene.PASS;
        Vec3 g = position().add(-line.out().getStepX() * 3.4, 0.7, -line.out().getStepZ() * 3.4);
        // it is laid on, turned over, and off (and, the last time, into his hand)
        if (pass == 6 || pass == StallScene.FLIP + 11 || pass == StallScene.TOSS + 11 && stateTicks < StallScene.PASS * (taco() - 1)) level.playSound(null, g.x, g.y, g.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.NEUTRAL, 0.22F, 1.7F);
        if (pass == StallScene.FLIP || pass == StallScene.TOSS) level.playSound(null, g.x, g.y, g.z, sound("finale.pop"), SoundSource.NEUTRAL, 0.5F, 0.95F);
        if (pass == StallScene.CATCH && stateTicks > StallScene.PASS * (taco() - 1)) level.playSound(null, getX(), getY() + 1.6, getZ(), sound("finale.pop"), SoundSource.NEUTRAL, 0.7F, 1.1F);
        if (tickCount % 6 != 0) return;
        level.sendParticles(ParticleTypes.SMOKE, g.x, g.y, g.z, 3, 0.25, 0.05, 0.25, 0.01);
        if (random.nextInt(3) == 0) { level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, g.x, g.y + 0.3, g.z, 1, 0.1, 0.05, 0.1, 0.01); }
    }

    /**
     * A line of his, in his own recorded English voice when this build has it (gen_boss_voice.py, said as
     * speech.papon.boss2.vendor_*), else the old Spanish line.
     */
    private void line(ChatFormatting color, String id, boolean chat, boolean gloss, int ticks) {
        com.groid.papon.boss.VoiceLines.Line v = com.groid.papon.boss.VoiceLines.line("vendor_" + id);
        if (v != null) Speech.say(this, color, "speech.papon.boss2.vendor_" + id, chat, false, Math.max(ticks, v.ticks() + 12));
        else Speech.say(this, color, "speech.papon.vendor." + id, chat, gloss, ticks);
    }

    /** Admin skip (/papon reveal): the coupon is in his hand. */
    public void skipToFraud(ServerLevel level) { TacoBoss.startFight(level, this); }

    /** Admin skip (/papon serve): finish whatever is happening at the window right now. */
    public void hurryUp() {
        switch (getVendorState()) {
            case TAKING_ORDER, COOKING -> stateTicks = 10_000;
            case IDLE -> stateTicks = Math.max(stateTicks, 12);
            default -> {}
        }
    }

    /** Admin skip (/papon fraud): everyone ahead of the Wandering Papon gets fed instantly and leaves. */
    public void skipToPapon(ServerLevel level) {
        if (getVendorState().unmasking()) return;
        for (Entity e : resolveQueue(level)) {
            if (e instanceof WanderingPaponEntity) break;
            if (e instanceof TacoCustomerEntity c) {
                c.leaveWithoutTalking();
                queue.remove(c.getUUID());
                served++;
            }
        }
        setVendorState(VendorState.IDLE);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isFriendly()) {
            // his menu, on the house
            if (!level().isClientSide && regulars.add(player.getUUID())) player.displayClientMessage(Component.empty(), true);
            if (level().isClientSide) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.groid.papon.client.ClientHooks.openTacoMenu(getId()));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide) {
            String key = getVendorState().unmasking() ? "message.papon.vendor_furious" : isClosed() ? "status.papon.line.closed" : "message.papon.vendor_busy";
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::animate)
                .setSoundKeyframeHandler(this::onSoundCue));
    }

    private PlayState animate(AnimationState<TacoVendorEntity> event) {
        RawAnimation current = event.getController().getCurrentRawAnimation();
        RawAnimation next = switch (getVendorState()) {
            case IDLE, CLOSED, OPENING -> IDLE;
            case TAKING_ORDER -> TAKE_ORDER;
            case COOKING -> COOK;
            case SERVING -> SERVE;
            case INSPECTING -> INSPECT;
            case FRAUD, FURIOUS, EXPOSED, UNMASK, REALIZE, RAGE -> INSPECT;
            case GREETING -> WAVE;
        };
        return event.setAndContinue(next);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("VendorState", getVendorState().name());
        if (line != null) tag.put("Line", line.save());
        ListTag q = new ListTag();
        for (UUID id : queue) q.add(NbtUtils.createUUID(id));
        tag.put("Queue", q);
        tag.putInt("Served", served);
        tag.putInt("Total", total);
        tag.putBoolean("Friendly", isFriendly());
        ListTag g = new ListTag();
        for (UUID id : greeted) g.add(NbtUtils.createUUID(id));
        tag.put("Greeted", g);
        ListTag w = new ListTag(), r = new ListTag();
        for (UUID id : awaited) w.add(NbtUtils.createUUID(id));
        for (UUID id : regulars) r.add(NbtUtils.createUUID(id));
        tag.put("Awaited", w);
        tag.put("Regulars", r);
        tag.putLong("CallUntil", callUntil);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int keep = stateTicks;
        try {
            setVendorState(VendorState.valueOf(tag.getString("VendorState")));
        } catch (IllegalArgumentException ignored) {
            setVendorState(VendorState.IDLE);
        }
        stateTicks = keep;
        line = tag.contains("Line") ? TacoLine.load(tag.getCompound("Line")) : null;
        queue.clear();
        for (Tag t : tag.getList("Queue", Tag.TAG_INT_ARRAY)) queue.add(NbtUtils.loadUUID(t));
        served = tag.getInt("Served");
        total = tag.getInt("Total");
        entityData.set(DATA_FRIENDLY, tag.getBoolean("Friendly"));
        greeted.clear();
        for (Tag t : tag.getList("Greeted", Tag.TAG_INT_ARRAY)) greeted.add(NbtUtils.loadUUID(t));
        awaited.clear();
        for (Tag t : tag.getList("Awaited", Tag.TAG_INT_ARRAY)) awaited.add(NbtUtils.loadUUID(t));
        regulars.clear();
        for (Tag t : tag.getList("Regulars", Tag.TAG_INT_ARRAY)) regulars.add(NbtUtils.loadUUID(t));
        callUntil = tag.getLong("CallUntil");
    }
}
