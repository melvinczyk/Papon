package com.groid.papon.fight;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModEffects;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One fight with Chef Papon, from his roar to his fall: everybody in it is the same (2026-12-26, the user: "players fighting are all at the same stats and attributes so that
 * its easy to balance"; the pack's players do a hundred thousand a second and wear thousands of armour). Groid World's Far Pressure, taken all the way:
 * <ul>
 * <li><b>their stats</b>: every attribute of theirs is brought to the same number by a transient modifier, up or down, twice a second; their gear is never touched and it all comes off when it is over;</li>
 * <li><b>what they do to him</b>: a full swing is worth the same from anybody, whatever is on the weapon, and nobody gets past a second's worth in a second, whatever goes off beside it;</li>
 * <li><b>what he does to them</b>: what his blows are written as, after every armour, enchantment, resistance and charm has had its say;</li>
 * <li><b>healing</b>: no lifesteal; the rest shares one trickle;</li>
 * <li><b>dying</b>: a totem saves you as ever. Without one you are out: up in the air over the fight for half a minute, and back in. Nobody left standing, and he starts the phase again, with the last line of its scene and none of the rest.</li>
 * </ul>
 * The numbers are FightRules (config/papon-fight.json), the sums FightMath. The boss ticks it.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID)
public final class Fight {
    private static final UUID EVEN = UUID.fromString("6f0f6d6b-3a1f-4b0e-9d6d-2d5a1b7c9e10");
    private static final UUID LIFT = UUID.fromString("b8a4d1de-52c7-4a35-8f0a-7e1c94d3a6f2");
    /** On everybody in a fight, worth nothing: how their own game knows it too (attributes are sent to it). */
    private static final UUID MARK = UUID.fromString("c1f2a7de-0b52-4c9d-9a36-3b7d5f0e8a41");
    private static final UUID SPRINT = UUID.fromString("662A6B8D-DA3E-4C1C-8813-96EA6097278D");
    private static final ResourceLocation MAX_HEALTH = new ResourceLocation("minecraft:generic.max_health"), DAMAGE = new ResourceLocation("minecraft:generic.attack_damage"),
            SPEED = new ResourceLocation("minecraft:generic.attack_speed");
    /** Where a player who is out was taken from (their own data: a crash or a quit in the air must not leave them a spectator). */
    private static final String OUT_TAG = "PaponOut";
    private static final double JOIN = 48, LEAVE = 110, BOWL = 170;
    /** A second and a half: what lands together. */
    private static final int MOMENT = 30;
    /** Nobody is touched for this long after coming back. */
    private static final int GRACE = 50;
    /** Nor for this long after one of his scenes. */
    private static final int SEE = 30;
    /** What anybody knocked flat has, once they can move again, before anything of his counts. */
    private static final int UP = 14;
    /** This long after a swing at him, whatever else of theirs goes off is part of it. */
    private static final int BESIDE = 30;
    /** A charm that will not let them die is good once in this long (a totem is used up: as many as they carry). */
    private static final int CHARM = 1200;

    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();
    private static final Map<UUID, Fight> OF_PLAYER = new HashMap<>();

    private PaponBossEntity boss;
    private final Map<UUID, Challenger> in = new LinkedHashMap<>();
    /** What is from somebody who is not in it (an operator in creative): next to nothing. */
    private final FightMath.Bucket others = new FightMath.Bucket(0);
    private int now, lastTick;
    /** One of his long scenes was on, the last tick. */
    private boolean story;
    /** Left while they were out: until when they have to wait all the same. */
    private final Map<UUID, Integer> waiting = new HashMap<>();

    /** One of them. */
    private static final class Challenger {
        final UUID id;
        final FightMath.Bucket damage, heal, other;
        /** Their swing under way: when, how far wound up, a crit. */
        int swingAt = -1, swungAt = -1000, charmedAt = -CHARM, totemAt = -1;
        double swing;
        boolean crit;
        int rammedAt = -100;
        /** A blow of his on its way through everything that would soften it, and the yellow hearts there were before it. */
        float raw = -1, yellow;
        /** What they lost in the last moment: when, how much. */
        final ArrayDeque<double[]> lost = new ArrayDeque<>();
        float health;
        double healed;
        /** The yellow hearts they have been let have. */
        float gold;
        /** Up in the air until then; -1 on their feet. */
        int outUntil = -1;
        boolean changed;
        /** Stood where they would be standing, for the scene that is on. */
        boolean seated;
        /** Could fly before it (theirs again after). */
        boolean flew;
        int safeUntil, far;
        /** Flat on the ground (Stunned), as of the last tick. */
        boolean floored;
        /** What they have done to him (who he goes for). */
        double dealt;
        /** The seconds of him they have had, and how often the others have been sent at them. */
        double had, hunted;
        /** Where they were a tick ago (null: nowhere it would be any use to know). */
        @Nullable Vec3 was;

        Challenger(UUID id, FightRules r) {
            this.id = id;
            damage = new FightMath.Bucket(r.damagePerSecond * 2);
            heal = new FightMath.Bucket(r.healAtOnce);
            other = new FightMath.Bucket(r.damagePerSecond * r.other);
        }

        boolean out() { return outUntil >= 0; }
    }

    private Fight(PaponBossEntity boss) { this.boss = boss; }

    /** His fight (the same one when he comes back from an unloaded chunk). */
    public static Fight of(PaponBossEntity boss) {
        Fight f = FIGHTS.computeIfAbsent(boss.getUUID(), k -> new Fight(boss));
        f.boss = boss;
        return f;
    }

    @Nullable public static Fight of(Player p) { return OF_PLAYER.get(p.getUUID()); }

    /** In his fight, and one of his scenes is on. */
    public static boolean watching(Player p) {
        Fight f = of(p);
        return f != null && f.boss.isAlive() && p.level() == f.boss.level() && (f.boss.getBossState().cutscene() || f.boss.getBossState().intro());
    }

    /** On the ground or only just up (or only just back): his blows go by them. */
    public static boolean spared(LivingEntity e) {
        Fight f = e instanceof ServerPlayer p ? of(p) : null;
        Challenger c = f == null ? null : f.in.get(e.getUUID());
        return c != null && f.now < c.safeUntil;
    }

    // ------------------------------------------------------------------ who is in it

    /** From the boss, every tick. */
    public void tick(ServerLevel level) {
        now++;
        lastTick = level.getServer().getTickCount();
        BossState s = boss.getBossState();
        if (!boss.isAlive() || s == BossState.DEATH || s.theEnd() || s.shop()) {
            if (!in.isEmpty()) end();
            return;
        }
        FightRules r = FightRules.get();
        if (now % 5 == 0) Scrolls.sweep(level, boss, boss.inColiseum() ? BOWL : JOIN + 16);
        others.fill(r.damagePerSecond * 0.1 / 20, r.damagePerSecond * 0.1);
        if (s.intro()) return;
        // out of a scene and into the fight: a moment to see where you are
        if (story && !s.story()) for (Challenger c : in.values()) if (!c.out()) c.safeUntil = Math.max(c.safeUntil, now + SEE);
        story = s.story();
        if (now % 5 == 0) {
            for (ServerPlayer p : level.players()) if (!in.containsKey(p.getUUID()) && fit(p) && !taken(level, p) && near(p, boss.inColiseum() ? BOWL : JOIN)) join(p, r);
        }
        for (Challenger c : new ArrayList<>(in.values())) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(c.id);
            if (p == null) continue;
            c.damage.fill(r.damagePerSecond * r.crit / 20, r.damagePerSecond * 2);
            c.heal.fill(r.healPerSecond / 20, r.healAtOnce);
            c.other.fill(r.damagePerSecond * r.other / 20, r.damagePerSecond * r.other);
            while (!c.lost.isEmpty() && c.lost.peekFirst()[0] < now - MOMENT) c.lost.pollFirst();
            if (c.out()) {
                watch(level, p, c);
                continue;
            }
            // (the game never lets a player's speed run down on its own side: every throw stayed in it for the next one to add to, and by the third a swipe sent them thirty blocks.
            // It is what they are really doing, from one tick to the next)
            if (!p.hurtMarked) {
                Vec3 did = c.was == null ? Vec3.ZERO : p.position().subtract(c.was);
                p.setDeltaMovement(did.lengthSqr() > 4 ? Vec3.ZERO : did);
            }
            c.was = p.position();
            // knocked flat, they have paid for it: nothing more of his till they are on their feet and have had a moment to look (his van came round again every 0.8 s, and they lay there for three)
            var flat = p.getEffect(ModEffects.STUNNED.get());
            if (flat != null && !c.floored) c.safeUntil = Math.max(c.safeUntil, now + flat.getDuration() + UP);
            c.floored = flat != null;
            // gone: another world, a long way off, or taken out of it by somebody with the right to
            boolean away = p.level() != level || !near(p, boss.inColiseum() ? BOWL : LEAVE);
            c.far = away ? c.far + 1 : 0;
            if (c.far > 200 || !fit(p) && p.isAlive()) {
                leave(p);
                continue;
            }
            // (on their own two feet, like everybody: his van, his serpents and his skulls are the only things ridden here)
            if (p.isPassenger() && !ours(p.getVehicle())) p.stopRiding();
            if (now % 10 == 0) even(p, r);
        }
    }

    /** In the fight of another of him, going on right now: two of them near each other took everybody from one another every few ticks. (A blow at this one still changes sides.) */
    private boolean taken(ServerLevel level, ServerPlayer p) {
        Fight f = OF_PLAYER.get(p.getUUID());
        return f != null && f != this && f.boss.isAlive() && !f.boss.isRemoved() && level.getServer().getTickCount() - f.lastTick < 20;
    }

    /** Somebody he can fight. */
    private static boolean fit(ServerPlayer p) { return p.isAlive() && (p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL || p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE); }

    private boolean near(ServerPlayer p, double d) {
        double x = p.getX() - boss.getX(), z = p.getZ() - boss.getZ();
        return x * x + z * z < d * d && Math.abs(p.getY() - boss.getY()) < 96;
    }

    private Challenger join(ServerPlayer p, FightRules r) {
        Challenger c = in.get(p.getUUID());
        if (c != null) return c;
        Fight old = OF_PLAYER.get(p.getUUID());
        if (old != null && old != this) old.leave(p);
        c = new Challenger(p.getUUID(), r);
        in.put(p.getUUID(), c);
        level(c);
        OF_PLAYER.put(p.getUUID(), this);
        even(p, r);
        c.gold = p.getAbsorptionAmount();
        Integer wait = waiting.remove(p.getUUID());
        if (wait != null && wait > now) {
            out(p, wait - now);
            return c;
        }
        PaponMod.LOG.info("[fight] {} is in it: {} health, {} a swing at {} a second ({} of them)", p.getGameProfile().getName(), p.getMaxHealth(),
                String.format(java.util.Locale.ROOT, "%.1f", p.getAttributeValue(Attributes.ATTACK_DAMAGE)), String.format(java.util.Locale.ROOT, "%.2f", p.getAttributeValue(Attributes.ATTACK_SPEED)), in.size());
        return c;
    }

    /** Out of it for good: everything of their own back. */
    private void leave(ServerPlayer p) {
        Challenger c = in.remove(p.getUUID());
        OF_PLAYER.remove(p.getUUID());
        if (c != null && c.out()) ground(p, spot(p));
        uneven(p);
        if (c != null && c.flew && !p.getAbilities().mayfly) {
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        }
    }

    /** Over: he is dead, or gone. */
    public void end() {
        var server = boss.level().getServer();
        for (UUID id : new ArrayList<>(in.keySet())) {
            ServerPlayer p = server == null ? null : server.getPlayerList().getPlayer(id);
            if (p != null) leave(p);
            in.remove(id);
            OF_PLAYER.remove(id);
        }
        FIGHTS.remove(boss.getUUID());
    }

    public int size() { return in.size(); }

    /** How many are on their feet: he is only as tough as there are of them to hit him (whoever is out was making it harder for the ones left). */
    public int up() { return (int) in.values().stream().filter(c -> !c.out()).count(); }

    /** Everybody in it, up or not. */
    public Set<UUID> all() { return new HashSet<>(in.keySet()); }

    /** In it, on their feet or not. */
    public boolean has(Player p) { return in.containsKey(p.getUUID()); }

    /** In it, and up in the air for now. */
    public boolean out(Player p) {
        Challenger c = in.get(p.getUUID());
        return c != null && c.out();
    }

    /** On their feet in it. */
    public boolean standing(Player p) {
        Challenger c = in.get(p.getUUID());
        return c != null && !c.out() && p.isAlive();
    }

    /** Every tick he is at them (or on his way to them): that much of him they have had. */
    public void attends(LivingEntity e) {
        Challenger c = in.get(e.getUUID());
        if (c != null) c.had += 0.05;
    }

    /** How much of him they have had, in seconds. */
    public double had(Player p) { return in.containsKey(p.getUUID()) ? in.get(p.getUUID()).had : 0; }

    /** Whose turn it is among {@code of} (FightMath.turn): everybody gets as much of him as anybody else, whatever they do and wherever they stand. */
    @Nullable public ServerPlayer next(java.util.List<ServerPlayer> of, @Nullable LivingEntity now) {
        double least = of.stream().mapToDouble(this::had).min().orElse(0);
        return of.stream().min(java.util.Comparator.comparingDouble(p -> {
            Challenger c = in.get(p.getUUID());
            return FightMath.turn(had(p), least, p.distanceTo(boss), c == null ? 0 : c.dealt / Math.max(1, FightRules.get().damagePerSecond), p == now)
                    + (spared(p) ? 2 : 0);          // (only just back on their feet: in a moment)
        })).orElse(null);
    }

    /** Whoever the rest of them (El Gigante, the serpents) are to go for while he is at {@code his}: the one they have been at the least, and somebody else than his if there is anybody. */
    @Nullable public ServerPlayer prey(java.util.List<ServerPlayer> of, @Nullable LivingEntity his) {
        ServerPlayer p = of.stream().min(java.util.Comparator.comparingDouble(q -> (in.containsKey(q.getUUID()) ? in.get(q.getUUID()).hunted : 0) + (q == his ? 1.5 : 0))).orElse(null);
        Challenger c = p == null ? null : in.get(p.getUUID());
        if (c != null) c.hunted++;
        return p;
    }

    /** Somebody new, or back: they start level with the rest, neither owed all of it nor left out. */
    private void level(Challenger c) {
        var rest = in.values().stream().filter(o -> o != c && !o.out()).toList();
        c.had = rest.stream().mapToDouble(o -> o.had).average().orElse(0);
        c.hunted = rest.stream().mapToDouble(o -> o.hunted).average().orElse(0);
    }

    /** He has turned to somebody else: what they did to him before is forgotten by half. */
    public void turned() { for (Challenger c : in.values()) c.dealt *= 0.5; }

    // ------------------------------------------------------------------ the same for everybody

    private static final Map<Attribute, Double> BARE = new HashMap<>();

    /** What a player with nothing on has of it. */
    private static double bare(Attribute a) {
        return BARE.computeIfAbsent(a, k -> {
            AttributeSupplier s = DefaultAttributes.getSupplier(EntityType.PLAYER);
            return s.hasAttribute(k) ? s.getBaseValue(k) : k.getDefaultValue();
        });
    }

    /** Every attribute of theirs to its number: gear, potions, charms and skill trees worked out of it, his own slows and their own sprint left on top. */
    private void even(ServerPlayer p, FightRules r) {
        p.removeEffect(MobEffects.JUMP);
        Set<UUID> kept = new HashSet<>();
        kept.add(SPRINT);
        for (MobEffectInstance e : p.getActiveEffects()) {
            if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL) for (AttributeModifier m : e.getEffect().getAttributeModifiers().values()) kept.add(m.getId());
        }
        float share = p.getHealth() / Math.max(1, p.getMaxHealth());
        boolean first = true;
        AttributeInstance speed = p.getAttribute(Attributes.ATTACK_SPEED);
        double swings = speed == null ? 1.6 : Math.max(r.slowest, Math.min(r.fastest, plain(speed, kept)[0]));
        for (Attribute a : ForgeRegistries.ATTRIBUTES) {
            ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(a);
            if (id == null || r.leave.contains(id) || !p.getAttributes().hasAttribute(a)) continue;
            AttributeInstance at = p.getAttribute(a);
            if (at == null) continue;
            if (id.equals(MAX_HEALTH)) first = at.getModifier(EVEN) == null && at.getModifier(LIFT) == null;
            Double want = r.stats.get(id);
            set(at, id.equals(SPEED) ? swings : id.equals(DAMAGE) ? r.damagePerSecond / swings : want != null ? want : bare(a), kept);
        }
        // the same share of the new number, the first time; after that never more than there is
        if (first) p.setHealth(Math.max(1, share * p.getMaxHealth()));
        else if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        if (p.getAbsorptionAmount() > r.absorption) p.setAbsorptionAmount((float) r.absorption);
        AttributeInstance mark = p.getAttribute(Attributes.MAX_HEALTH);
        if (!r.charms && mark.getModifier(MARK) == null) mark.addTransientModifier(new AttributeModifier(MARK, "papon's fight", 0, AttributeModifier.Operation.ADDITION));
        Challenger c = in.get(p.getUUID());
        if (c != null && first) c.health = p.getHealth();
    }

    /** In his fight (on either side), where nobody's charms do anything (mixin/CuriosMixin). */
    public static boolean charmless(@Nullable LivingEntity e) {
        if (!(e instanceof Player p) || p.getAttributes() == null) return false;
        AttributeInstance at = p.getAttribute(Attributes.MAX_HEALTH);
        return at != null && at.getModifier(MARK) != null;
    }

    /** Worth without ours and without what is kept on top: the value, the multiply-bases, the multiply-totals. */
    private static double[] plain(AttributeInstance at, Set<UUID> kept) {
        double add = 0, base = 0, total = 1;
        for (AttributeModifier m : at.getModifiers()) {
            if (m.getId().equals(EVEN) || m.getId().equals(LIFT)) continue;
            switch (m.getOperation()) {
                case ADDITION -> add += m.getAmount();
                case MULTIPLY_BASE -> base += m.getAmount();
                case MULTIPLY_TOTAL -> { if (!kept.contains(m.getId())) total *= 1 + m.getAmount(); }
            }
        }
        return new double[]{FightMath.value(at.getBaseValue(), add, base, total), base, total};
    }

    private static void set(AttributeInstance at, double want, Set<UUID> kept) {
        double[] v = plain(at, kept);
        double lift = FightMath.lift(v[0], want, v[1], v[2]);
        modify(at, LIFT, lift, AttributeModifier.Operation.ADDITION);
        modify(at, EVEN, lift != 0 ? 0 : FightMath.scale(v[0], want), AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void modify(AttributeInstance at, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeModifier had = at.getModifier(id);
        if (had == null ? amount == 0 : Math.abs(had.getAmount() - amount) < 1e-7) return;
        if (had != null) at.removeModifier(id);
        if (amount != 0) at.addTransientModifier(new AttributeModifier(id, "papon's fight", amount, op));
    }

    private static void uneven(ServerPlayer p) {
        float share = p.getHealth() / Math.max(1, p.getMaxHealth());
        boolean had = false;
        for (Attribute a : ForgeRegistries.ATTRIBUTES) {
            AttributeInstance at = p.getAttributes().hasAttribute(a) ? p.getAttribute(a) : null;
            if (at == null) continue;
            had |= at.getModifier(EVEN) != null || at.getModifier(LIFT) != null;
            at.removeModifier(EVEN);
            at.removeModifier(LIFT);
            at.removeModifier(MARK);
        }
        if (had && p.isAlive()) p.setHealth(Math.max(1, share * p.getMaxHealth()));
    }

    // ------------------------------------------------------------------ what they do to him

    /**
     * Somebody hit him: a swing, a shot, his own van. Not what goes off beside one or by itself (Simply Swords' Tempest and its whirlwind, auras, burning, spells that just tick): that costs him what it
     * costs him (toHim), but it is nothing he guards, steps out of the way of or bursts at.
     */
    public boolean blow(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct == boss) return false;
        if (!(source.getEntity() instanceof ServerPlayer p) || direct instanceof CaravanEntity || direct instanceof Projectile) return true;
        Challenger c = in.get(p.getUUID());
        return direct == p && c != null && c.swingAt == now;
    }

    /** The player whose blow it is, or null: nothing else in the world can hurt him (no mob, pet or summon, no lava, no machine). */
    @Nullable
    public static ServerPlayer hand(DamageSource source) { return source.getEntity() instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer) ? p : null; }

    /** What a blow is really worth, in his health: 0 and it does nothing. */
    public float toHim(DamageSource source, float amount) {
        FightRules r = FightRules.get();
        Entity direct = source.getDirectEntity();
        ServerPlayer p = hand(source);
        if (p == null) return 0;
        if (!fit(p)) return (float) others.take(Math.min(amount, r.damagePerSecond * 0.1));
        Challenger c = join(p, r);
        if (c.out()) return 0;
        double want;
        if (direct instanceof CaravanEntity) {
            // run over with his own van: worth three seconds of anybody's work, not oftener than every other second
            if (now - c.rammedAt < 40) return 0;
            c.rammedAt = now;
            double ram = r.damagePerSecond * 3 * FightMath.party(up(), r.extraPlayer);
            c.dealt += ram;
            return (float) ram;
        }
        if (direct == p && c.swingAt == now) {
            want = FightMath.swing(r.damagePerSecond, Math.max(r.slowest, Math.min(r.fastest, p.getAttributeValue(Attributes.ATTACK_SPEED))), c.swing, c.crit, r.crit);
            c.swingAt = -1;                         // the rest of what the same swing sets off is what goes off beside it
        } else if (direct instanceof Projectile shot) want = r.damagePerSecond * r.shot * Math.max(0.2, Math.min(1, shot.getDeltaMovement().length() / 2.5));
        else want = now - c.swungAt < BESIDE ? 0 : c.other.take(Math.min(amount, r.damagePerSecond * 0.5));
        double got = c.damage.take(want) * FightMath.party(up(), r.extraPlayer);
        c.dealt += got;
        return (float) got;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSwing(AttackEntityEvent event) {
        Fight f = event.getTarget() instanceof PaponBossEntity b && !b.level().isClientSide ? of(b) : null;
        if (f == null || !(event.getEntity() instanceof ServerPlayer p) || !fit(p)) return;
        if (f.boss.getBossState().intro()) return;
        Challenger c = f.join(p, FightRules.get());
        c.swingAt = c.swungAt = f.now;
        c.swing = p.getAttackStrengthScale(0.5F);
        c.crit = false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCrit(CriticalHitEvent event) {
        Fight f = of(event.getEntity());
        Challenger c = f == null || event.getTarget() != f.boss ? null : f.in.get(event.getEntity().getUUID());
        if (c != null && c.swingAt == f.now) c.crit = event.getResult() == Event.Result.ALLOW || event.getResult() == Event.Result.DEFAULT && event.isVanillaCritical();
    }

    // ------------------------------------------------------------------ what he does to them

    /** Anything of his: his own hands, what he threw, what he left on the floor. */
    private static boolean his(DamageSource s) {
        return s.typeHolder().unwrapKey().map(k -> k.location().getNamespace().equals(PaponMod.MOD_ID)).orElse(false) || ours(s.getEntity()) || ours(s.getDirectEntity());
    }

    private static boolean ours(@Nullable Entity e) {
        ResourceLocation id = e == null ? null : ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return id != null && id.getNamespace().equals(PaponMod.MOD_ID);
    }

    @Nullable
    private static Challenger challenger(LivingEntity e) {
        Fight f = e instanceof ServerPlayer p ? of(p) : null;
        return f == null ? null : f.in.get(e.getUUID());
    }

    /** His blow, and it would be on its way to them if something they wear had not said no: charms, evasion, parries that need no hand. Being out of its way is the only way out of it (and a shield, held up). */
    public static boolean lands(LivingEntity e, DamageSource s) {
        Challenger c = challenger(e);
        return c != null && !c.out() && e.isAlive() && his(s) && !spared(e) && !watching((Player) e);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onAttack(LivingAttackEvent event) {
        if (event.isCanceled() && lands(event.getEntity(), event.getSource())) event.setCanceled(false);
    }

    /** He is dying, right here: the fight is over and its rules with it. */
    private static boolean atHisEnd(ServerPlayer p) { return !p.level().getEntitiesOfClass(PaponBossEntity.class, p.getBoundingBox().inflate(BOWL), b -> b.getBossState().theEnd()).isEmpty(); }

    /** ...and what it left burning, falling or flying hurts nobody while they watch (2026-12-27). */
    @SubscribeEvent
    public static void onAttackAtHisEnd(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && of(p) == null && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && atHisEnd(p)) event.setCanceled(true);
    }

    /** The same a step later. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onSoftened(LivingHurtEvent event) {
        Challenger c = challenger(event.getEntity());
        if (c == null || c.raw <= 0 || !event.isCanceled() && event.getAmount() > 0 || !lands(event.getEntity(), event.getSource())) return;
        event.setCanceled(false);
        event.setAmount(c.raw);
    }

    /** Weapons' own (Simply Swords) that carry you along at three times anybody's speed, whatever the attribute says. */
    private static final Set<ResourceLocation> CARRIED = Set.of(new ResourceLocation("simplyswords", "magislam"), new ResourceLocation("simplyswords", "fatal_flicker"));

    /** Nobody jumps higher than anybody else, or is carried along faster. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (challenger(event.getEntity()) == null) return;
        var e = event.getEffectInstance().getEffect();
        if (e == MobEffects.JUMP || CARRIED.contains(ForgeRegistries.MOB_EFFECTS.getKey(e))) event.setResult(Event.Result.DENY);
    }

    /** Something about them has changed (a potion, another weapon, a piece of armour): on their numbers again before the tick is out, not half a second later. */
    private static void changed(LivingEntity e) {
        Challenger c = challenger(e);
        if (c != null) c.changed = true;
    }

    @SubscribeEvent public static void onAdded(MobEffectEvent.Added event) { changed(event.getEntity()); }
    @SubscribeEvent public static void onRemoved(MobEffectEvent.Remove event) { changed(event.getEntity()); }
    @SubscribeEvent public static void onExpired(MobEffectEvent.Expired event) { changed(event.getEntity()); }
    @SubscribeEvent public static void onWorn(net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent event) { changed(event.getEntity()); }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        Challenger c = challenger(event.getEntity());
        if (c == null) return;
        c.raw = his(event.getSource()) ? event.getAmount() : -1;
        c.yellow = event.getEntity().getAbsorptionAmount();
    }

    /** After everything that softens or doubles a blow: what it was written as. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof PaponBossEntity b && !b.level().isClientSide) {
            if (b.worth() >= 0) event.setAmount(b.worth());
            return;
        }
        Challenger c = challenger(event.getEntity());
        if (c == null) return;
        if (event.isCanceled()) {
            if (c.raw <= 0 || !lands(event.getEntity(), event.getSource())) return;
            event.setCanceled(false);
        }
        Fight f = of((Player) event.getEntity());
        LivingEntity e = event.getEntity();
        FightRules r = FightRules.get();
        double blow = event.getAmount();
        if (c.raw >= 0) {
            blow = c.raw * (e.hasEffect(ModEffects.BRITTLE.get()) ? 1.3 : 1);
            c.raw = -1;
            if (f.now < c.safeUntil) blow = 0;
            double lately = 0;
            for (double[] l : c.lost) lately += l[1];
            blow = FightMath.fair(FightMath.eased(Math.min(blow, e.getMaxHealth() * r.mostABlow), r.easedBy), lately, e.getMaxHealth(), r.mostAtOnce);
            double soaked = Math.min(c.yellow, blow);
            e.setAbsorptionAmount((float) (c.yellow - soaked));
            c.gold = e.getAbsorptionAmount();
            blow -= soaked;
            event.setAmount((float) blow);
        }
        // he is about to turn: they have won this one, and nobody falls between that and its scene
        if (f.boss.turning() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            double left = Math.max(0, Math.min(blow, e.getHealth() - 1));
            if (left < blow) event.setAmount((float) (blow = left));
        }
        if (blow > 0) c.lost.addLast(new double[]{f.now, blow});
    }

    /**
     * One of his scenes begins: whoever is up is on their own two feet for it and whole. A breath from death with the fire still on them, they sat through two minutes of him and went down to the
     * first thing he did after; somebody who had died got up from the same scene with all their health.
     */
    public void curtain(ServerLevel level) {
        for (Challenger c : in.values()) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(c.id);
            if (p == null || c.out() || !p.isAlive()) continue;
            if (p.isPassenger() && !(p.getVehicle() instanceof CaravanEntity)) p.stopRiding();
            for (MobEffectInstance e : new ArrayList<>(p.getActiveEffects())) if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(e.getEffect());
            p.clearFire();
            p.fallDistance = 0;
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
            c.lost.clear();
            c.floored = false;
            whole(p);
        }
    }

    // ------------------------------------------------------------------ healing

    /** Whole again, whatever the rules say. */
    public void whole(ServerPlayer p) {
        Challenger c = in.get(p.getUUID());
        p.setHealth(p.getMaxHealth());
        if (c == null) return;
        c.health = p.getHealth();
        c.healed = 0;
    }


    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        Challenger c = challenger(event.getEntity());
        if (c == null || c.out()) return;
        double got = c.heal.take(Math.min(event.getAmount(), event.getEntity().getMaxHealth() - event.getEntity().getHealth()));
        if (got <= 0) {
            event.setCanceled(true);
            return;
        }
        event.setAmount((float) got);
        c.healed += got;
    }

    /** Health that came from nowhere (mods that set it outright) pays out of the same trickle. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !p.isAlive()) return;
        Challenger c = challenger(p);
        if (c == null || c.out()) return;
        if (c.changed) {
            c.changed = false;
            of(p).even(p, FightRules.get());
        }
        // (everybody on the ground: whatever lets them fly is let go of, wings too: the floor is where he fights)
        if ((p.getAbilities().flying || p.getAbilities().mayfly) && !p.isCreative() && !p.isSpectator()) {
            c.flew |= p.getAbilities().mayfly;
            p.getAbilities().flying = p.getAbilities().mayfly = false;
            p.onUpdateAbilities();
        }
        if (p.isFallFlying()) p.stopFallFlying();
        // (a necklace that makes the moment after a blow three times as long)
        if (p.invulnerableTime > 20) p.invulnerableTime = 20;
        // yellow hearts are healing like any other: some of the pack's gear puts them back as fast as they go
        float gold = p.getAbsorptionAmount();
        if (gold > c.gold + 0.01F) p.setAbsorptionAmount(gold = (float) Math.min(FightRules.get().absorption, c.gold + c.heal.take(gold - c.gold)));
        c.gold = gold;
        double up = p.getHealth() - c.health - c.healed;
        if (up > 0.01) {
            double allowed = c.heal.take(up);
            if (allowed < up) p.setHealth((float) Math.max(1, p.getHealth() - (up - allowed)));          // (never to nothing: whoever has just been saved is alive)
        }
        c.health = p.getHealth();
        c.healed = 0;
    }

    // ------------------------------------------------------------------ dying, and coming back

    /** After every totem and charm has had its chance: nobody dies of this fight, they are out of it for a while. */
    /** A totem is used up: they have earned it. */
    @SubscribeEvent
    public static void onTotem(LivingUseTotemEvent event) {
        Challenger c = challenger(event.getEntity());
        if (c != null) c.totemAt = of((Player) event.getEntity()).now;
    }

    /** Something has just kept them alive (from LivingEntityMixin): a totem always may, anything else once in a while. */
    public static boolean saved(ServerPlayer p) {
        Challenger c = challenger(p);
        if (c == null || c.out()) return true;
        int now = of(p).now;
        boolean may = c.totemAt == now || now - c.charmedAt >= CHARM;
        if (may && c.totemAt != now) c.charmedAt = now;
        if (may) c.health = 0;          // (with what a breath of healing gives, and no more)
        return may;
    }

    /** Whatever saves them from here on, they have what one breath of healing gives and no more. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDying(LivingDeathEvent event) {
        Challenger c = challenger(event.getEntity());
        if (c != null) c.health = 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Fight f = of(p);
        if (event.isCanceled()) {
            // a charm of theirs: once in a while it may
            Challenger c = f == null ? null : f.in.get(p.getUUID());
            if (c == null || c.out() || f.now - c.charmedAt >= CHARM) {
                if (c != null) c.charmedAt = f.now;
                return;
            }
            event.setCanceled(false);
        }
        if (f == null) {
            // (his last scene has no fight any more: nobody is taken out of the end of it but by an operator)
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && atHisEnd(p)) {
                event.setCanceled(true);
                p.setHealth(1);
            }
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !f.boss.isAlive() || p.level() != f.boss.level() || f.boss.getBossState().theEnd()) {
            f.leave(p);
            return;
        }
        event.setCanceled(true);
        // (already out: a second death up there wrote the spectator down as their own way of being in the world, and they stayed one)
        if (f.out(p)) {
            p.setHealth(p.getMaxHealth());
            return;
        }
        // (killed outright by something that asks nobody, as he turns or while a scene of his is on: it does not count)
        if (f.boss.turning() || f.boss.getBossState().story()) {
            p.setHealth(1);
            return;
        }
        Component how = p.getCombatTracker().getDeathMessage();
        p.awardStat(Stats.DEATHS);
        p.server.getPlayerList().broadcastSystemMessage(how, false);
        f.out(p, 20 * FightRules.get().returnSeconds);
    }

    private void out(ServerPlayer p, int ticks) {
        Challenger c = in.get(p.getUUID());
        boss.letGo(p);
        p.stopRiding();
        CompoundTag was = new CompoundTag();
        was.putInt("Mode", (p.isSpectator() ? GameType.SURVIVAL : p.gameMode.getGameModeForPlayer()).getId());
        was.putString("World", p.level().dimension().location().toString());
        Vec3 home = spot(p);
        was.putDouble("X", home.x);
        was.putDouble("Y", home.y);
        was.putDouble("Z", home.z);
        p.getPersistentData().put(OUT_TAG, was);
        p.removeAllEffects();
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        p.getCombatTracker().recheckStatus();
        c.lost.clear();
        c.dealt = 0;
        c.outUntil = now + ticks;
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 0.5F);
        com.groid.papon.fx.Fx.smoke(level, p.position().add(0, 1, 0), 6, 0.4, 0.9F, 0xEDE6DA);
        p.setGameMode(GameType.SPECTATOR);
        boolean last = in.values().stream().allMatch(Challenger::out);
        PaponMod.LOG.info("[fight] {} is out{}", p.getGameProfile().getName(), last ? ": nobody left standing" : " for " + ticks / 20 + " s");
        PaponNetwork.out(p, boss.getId(), last ? -1 : ticks);
        if (last) {
            for (Challenger o : in.values()) {
                o.outUntil = Integer.MAX_VALUE;
                ServerPlayer q = level.getServer().getPlayerList().getPlayer(o.id);
                if (q != null && q != p) PaponNetwork.out(q, boss.getId(), -1);
            }
            boss.allDown();
        } else boss.oneDown(p);
    }

    /** In the air: kept near him (the client's camera is its own: client/OutView), and back when the time is up, never into the middle of a scene. */
    private void watch(ServerLevel level, ServerPlayer p, Challenger c) {
        if (boss.getBossState().cutscene()) {
            // a scene is the same for everybody: they are where they would be if they were up (some of its shots are from your own eyes, or of you), not hanging over his head
            if (!c.seated || p.level() != level || p.distanceToSqr(boss) > 90 * 90) {
                Vec3 at = boss.inColiseum() ? boss.startSpot(new ArrayList<>(in.keySet()).indexOf(c.id), in.size()) : spot(p);
                p.teleportTo(level, at.x, at.y, at.z, p.getYRot(), p.getXRot());
                c.seated = true;
            }
            return;
        }
        c.seated = false;
        if (now % 10 == 0 && (p.level() != level || p.distanceToSqr(boss) > 20 * 20)) p.teleportTo(level, boss.getX(), boss.getY() + 8, boss.getZ(), p.getYRot(), p.getXRot());
        if (now >= c.outUntil) back(p, c, spot(p));
    }

    /** Where they come back in: across the floor from him, or beside where the fight is on open ground. */
    private Vec3 spot(ServerPlayer p) { return boss.wayIn(p); }

    private void back(ServerPlayer p, Challenger c, Vec3 at) {
        ground(p, at);
        c.outUntil = -1;
        level(c);
        c.far = 0;
        c.safeUntil = now + GRACE;
        c.lost.clear();
        even(p, FightRules.get());
        p.setHealth(p.getMaxHealth());
        c.health = p.getHealth();
        c.healed = 0;
        PaponNetwork.out(p, boss.getId(), 0);
        ServerLevel level = p.serverLevel();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.6F);
        com.groid.papon.fx.Fx.shock(level, at, 2.2F, 0xFFE7A8);
        PaponMod.LOG.info("[fight] {} is back in", p.getGameProfile().getName());
    }

    /** He starts the phase again: everybody back on their feet, in a row in front of him. */
    public void everybodyBack(ServerLevel level) {
        int i = 0;
        for (Challenger c : new ArrayList<>(in.values())) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(c.id);
            if (p == null) continue;
            Vec3 at = boss.startSpot(i++, in.size());
            back(p, c, at);
            p.connection.teleport(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(boss.getZ() - at.z, boss.getX() - at.x)) - 90F, 0F);
            c.damage.fill(1e9, FightRules.get().damagePerSecond * 2);
            c.heal.fill(1e9, FightRules.get().healAtOnce);
        }
    }

    /** Their own feet, their own way of being in the world. */
    private static void ground(ServerPlayer p, Vec3 at) {
        CompoundTag was = p.getPersistentData().getCompound(OUT_TAG);
        p.setGameMode(was.contains("Mode") ? GameType.byId(was.getInt("Mode")) : GameType.SURVIVAL);
        p.getPersistentData().remove(OUT_TAG);
        p.teleportTo(p.serverLevel(), at.x, at.y, at.z, p.getYRot(), 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        PaponNetwork.out(p, -1, 0);
    }

    // ------------------------------------------------------------------ people coming and going

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Fight f = of(p);
        Challenger c = challenger(p);
        if (c != null && c.out() && c.outUntil != Integer.MAX_VALUE) f.waiting.put(c.id, c.outUntil);
        if (f != null) f.leave(p);
        if (f != null && !f.in.isEmpty() && f.in.values().stream().allMatch(Challenger::out)) f.boss.allDown();
    }

    /** The server went down while they were in the air. */
    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.getPersistentData().contains(OUT_TAG)) return;
        CompoundTag was = p.getPersistentData().getCompound(OUT_TAG);
        ground(p, new Vec3(was.getDouble("X"), was.getDouble("Y"), was.getDouble("Z")));
    }

    /** A fight whose boss is not ticking any more (killed by a command, his chunks gone): everybody has their own back. */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || FIGHTS.isEmpty()) return;
        for (Fight f : new ArrayList<>(FIGHTS.values())) if (event.getServer().getTickCount() - f.lastTick > 60 && !f.in.isEmpty() || f.boss.isRemoved() && f.boss.getRemovalReason() != null && f.boss.getRemovalReason().shouldDestroy()) f.end();
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppingEvent event) {
        for (Fight f : new ArrayList<>(FIGHTS.values())) f.end();
        FIGHTS.clear();
        OF_PLAYER.clear();
    }

    /** What nothing of the pack's has a say in: Auto Leveling's health, damage and armour on him come off. */
    public static void plainBoss(PaponBossEntity b) {
        b.getPersistentData().remove("LEVEL");
        float share = b.getHealth() / Math.max(1, b.getMaxHealth());
        boolean changed = false;
        for (Attribute a : List.of(Attributes.MAX_HEALTH, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.ATTACK_DAMAGE)) {
            AttributeInstance at = b.getAttribute(a);
            if (at == null) continue;
            Collection<AttributeModifier> on = new ArrayList<>(at.getModifiers());
            for (AttributeModifier m : on) at.removeModifier(m.getId());
            changed |= !on.isEmpty();
        }
        if (changed) b.drop(share * b.getMaxHealth());
    }
}
