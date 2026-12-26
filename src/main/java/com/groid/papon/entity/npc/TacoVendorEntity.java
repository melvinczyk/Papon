package com.groid.papon.entity.npc;

import com.groid.papon.PaponConfig;
import com.groid.papon.PaponMod;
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
 * After the fight ({@link #reform}) he is back at his window, friendly: no toque, no fake mustache, his
 * Norwood 7 out in the open (client/VendorRenderer). Whoever beat him is brought back to the truck once
 * Gerbin has given them their pillow ({@link #welcomeBack}: the screen fades, they are at the window, he
 * waves), and his menu (right-click him: client/TacoMenuScreen) is free, for good.
 */
public class TacoVendorEntity extends TacoNpc {
    private static final String ANIM = "animation.papon_npc.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(ANIM + "vendor_idle");
    private static final RawAnimation TAKE_ORDER = RawAnimation.begin().thenLoop(ANIM + "vendor_take_order");
    private static final RawAnimation COOK = RawAnimation.begin().thenLoop(ANIM + "vendor_cook");
    private static final RawAnimation SERVE = RawAnimation.begin().thenPlayAndHold(ANIM + "vendor_serve");
    private static final RawAnimation INSPECT = RawAnimation.begin().thenPlayAndHold(ANIM + "vendor_inspect");
    private static final RawAnimation WAVE = RawAnimation.begin().thenPlayAndHold(ANIM + "vendor_wave");
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_FRIENDLY =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TacoVendorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Ticks of cooking a free taco takes. */
    private static final int FREE_COOK = 50;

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
    /** Friendly: players being brought back to the window (ticks since), and those he has welcomed. */
    private final Map<UUID, Integer> invites = new HashMap<>();
    private final java.util.Set<UUID> greeted = new java.util.HashSet<>();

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
    }

    /** Beaten and back at work, all smiles: the free menu. */
    public boolean isFriendly() { return entityData.get(DATA_FRIENDLY); }

    /**
     * Chef Papon, beaten (PaponBossEntity's fall): back behind his counter at {@code at}, the same truck,
     * friendly from now on. Any other vendor at that window is sent home.
     */
    public static TacoVendorEntity reform(ServerLevel level, Vec3 at, TacoLine line) {
        for (TacoVendorEntity old : level.getEntitiesOfClass(TacoVendorEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(3))) {
            old.discard();
        }
        TacoVendorEntity v = com.groid.papon.registry.ModEntities.TACO_VENDOR.get().create(level);
        if (v == null) return null;
        float yaw = line.out().toYRot();
        v.moveTo(at.x, at.y, at.z, yaw, 0);
        v.setYHeadRot(yaw);
        v.setYBodyRot(yaw);
        v.line = line;
        v.entityData.set(DATA_FRIENDLY, true);
        v.setVendorState(VendorState.IDLE);
        level.addFreshEntity(v);
        TacoTruckScene.ensureGerbin(level, line);
        PaponMod.LOG.info("[boss] Chef Papon is back at his window at {}, friendly", v.blockPosition());
        return v;
    }

    /** After Gerbin's present: the friendly chef nearest {@code p} has them brought back to his window, {@code delay} ticks from now. */
    public static void welcomeBack(ServerLevel level, ServerPlayer p, int delay) {
        TacoVendorEntity v = level.getEntitiesOfClass(TacoVendorEntity.class, p.getBoundingBox().inflate(256), TacoVendorEntity::isFriendly)
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        if (v != null) v.invites.putIfAbsent(p.getUUID(), -Math.max(0, delay));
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
        Speech.say(this, ChatFormatting.GOLD, "speech.papon.vendor.order" + random.nextInt(3), false, true, 40);
    }

    /** Friendly: the menu's orders, the welcomes. */
    private void friendlyStep(ServerLevel level) {
        tickInvites(level);
        switch (getVendorState()) {
            case IDLE -> {
                if (stateTicks < 6 || opening) break;
                if (!orderBy.isEmpty()) {
                    cookingFor = orderBy.poll();
                    cookingTaco = orderTacos.poll()[0];
                    setVendorState(VendorState.COOKING);
                }
            }
            case COOKING -> {
                cookingEffects(level);
                if (stateTicks >= FREE_COOK) setVendorState(VendorState.SERVING);
            }
            case SERVING -> {
                if (stateTicks == 18) {
                    Player p = cookingFor == null ? null : level.getPlayerByUUID(cookingFor);
                    ItemStack taco = new ItemStack(com.groid.papon.registry.ModItems.TACOS.get(cookingTaco).get());
                    if (p != null && p.distanceToSqr(this) < 16 * 16) {
                        if (!p.getInventory().add(taco)) p.drop(taco, false);
                        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.2F);
                    } else {
                        Vec3 c = line.counter();
                        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, c.x, c.y + 0.4, c.z, taco));
                    }
                    Speech.say(this, ChatFormatting.GOLD, "speech.papon.vendor.serve" + random.nextInt(3), false, true, 36);
                }
                if (stateTicks >= Customer.SERVE) {
                    cookingFor = null;
                    setVendorState(VendorState.IDLE);
                }
            }
            case GREETING -> {
                if (stateTicks == 6) Speech.say(this, ChatFormatting.GOLD, "speech.papon.vendor.friend.greet", false, true, 60);
                if (stateTicks == 34) Speech.say(this, ChatFormatting.GOLD, "speech.papon.vendor.friend.free", false, true, 60);
                if (stateTicks >= VendorState.GREETING.duration) setVendorState(VendorState.IDLE);
            }
            default -> setVendorState(VendorState.IDLE);
        }
        if (tickCount % 200 == 7) TacoTruckScene.ensureGerbin(level, line);
        if (tickCount % 40 == 0) {
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(line.slot(0)) < 6 * 6) {
                    p.displayClientMessage(Component.translatable("status.papon.line.free").withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
    }

    /** The curtain on them: ticks since the picture began to go. */
    private int curtain;
    /** His ghost is opening the truck (BossState.P6_OPEN): he is that ghost until it is over, and not seen here. */
    private boolean opening;

    /**
     * The ones he is bringing back, once Gerbin owes nobody anything: the picture goes, all of them are stood at his window in the dark, and it comes back on scene 8
     * (boss/ShopScene: his ghost, open for business), or, for those who have seen it, on a wave and a welcome.
     */
    private void tickInvites(ServerLevel level) {
        if (opening) return;
        boolean ready = true;
        for (var e : invites.entrySet()) if (e.getValue() < 0) {
            e.setValue(e.getValue() + 1);
            ready = false;
        }
        invites.keySet().removeIf(id -> {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            return p == null || !p.isAlive() || p.level() != level;
        });
        if (invites.isEmpty() || curtain == 0 && (!ready || GerbinEntity.owing(level, position()))) {
            if (invites.isEmpty()) curtain = 0;
            return;
        }
        List<ServerPlayer> here = invites.keySet().stream().map(id -> level.getServer().getPlayerList().getPlayer(id)).toList();
        curtain++;
        if (curtain == 1) for (ServerPlayer p : here) PaponNetwork.fade(p, 14, 22, 24);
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
        boolean first = false;
        for (ServerPlayer p : here) first |= !greeted.contains(p.getUUID());
        if (first) open(level);
        else {
            if (curtain < 34) return;
            if (getVendorState() == VendorState.IDLE) setVendorState(VendorState.GREETING);
        }
        for (ServerPlayer p : here) greeted.add(p.getUUID());
        invites.clear();
        curtain = 0;
    }

    /** Scene 8, now (also /papon shop). */
    public void open(ServerLevel level) {
        if (opening || line == null) return;
        opening = com.groid.papon.boss.TacoBoss.openShop(level, line, () -> {
            opening = false;
            setInvisible(false);
            setVendorState(VendorState.IDLE);
        });
        setInvisible(opening);
    }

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
                if (stateTicks < 12 || head == null || !serving) break;
                if (head.position().distanceToSqr(line.slot(0)) > AT_WINDOW * AT_WINDOW) break;
                if (head instanceof TacoCustomerEntity c && c.isWaitingInLine()) {
                    setVendorState(VendorState.TAKING_ORDER);
                    c.beginOrder();
                } else if (head instanceof WanderingPaponEntity) {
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
                if (stateTicks == 18) { line(ChatFormatting.GOLD, "serve" + random.nextInt(3), false, true, 36); }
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
        }
        if (line != null && tickCount % 200 == 7 && !getVendorState().unmasking()) TacoTruckScene.ensureGerbin(level, line);

        assignSlots(members);
        if (tickCount % 20 == 0) statusToPlayers(level, members);
    }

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
            } else if (e instanceof WanderingPaponEntity w) { w.setLineSlot(getUUID(), line, i, served, total); }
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
        Component msg = serving
                ? Component.translatable(papon ? "status.papon.line.papon" : "status.papon.line.you", ahead)
                        .withStyle(ChatFormatting.GOLD)
                : Component.translatable("status.papon.line.join").withStyle(ChatFormatting.RED);
        Vec3 spot = playerSlot();
        for (ServerPlayer p : level.players()) { if (p.distanceToSqr(spot) < 48 * 48) p.displayClientMessage(msg, true); }
        if (!serving) { level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x, spot.y + 0.2, spot.z, 10, 0.45, 0.05, 0.45, 0); }
    }

    private void cookingEffects(ServerLevel level) {
        if (tickCount % 6 != 0) return;
        Vec3 g = position().add(-line.out().getStepX() * 2.6, 1.2, -line.out().getStepZ() * 2.6);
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
            if (level().isClientSide) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.groid.papon.client.ClientHooks.openTacoMenu(getId()));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide) {
            String key = getVendorState().unmasking() ? "message.papon.vendor_furious" : "message.papon.vendor_busy";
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
            case IDLE -> IDLE;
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
    }
}
