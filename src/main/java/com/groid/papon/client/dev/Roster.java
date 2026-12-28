package com.groid.papon.client.dev;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Mechanics;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.fight.FightRules;
import com.groid.papon.registry.ModDamage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * The server's own players in the fight, in the whole pack (tools/roster.py starts it: {@code -Dpapon.autoshot=roster -Dpapon.roster=<folder of name.dat>}). Each one's file is read onto the test player, gear,
 * charms, skill tree and all; {@code [roster] PASS/FAIL}: every attribute on its number, what their weapons do in a second, no killing him at a stroke, his blows landing whole, how much they heal, how fast they run
 * and how high they jump, what it takes to put them out, and everything of their own back at the end.
 */
final class Roster {
    static final boolean ON = System.getProperty("papon.autoshot", "").equals("roster");
    private static final double X = 7000.5, Z = 7000.5, Y = 200;
    private static File[] files;
    private static int who, k = -1, bad, kills;
    private static String name = "";
    private static final Map<String, Double> OWN = new TreeMap<>();
    private static List<Integer> weapons = List.of();
    private static double before, from, top;
    private static float hp;

    /** What became of each of those blows on its way in (a: asked, h: hurt, d: done; x: called off). */
    private static final StringBuilder TRAIL = new StringBuilder();
    private static boolean watch;

    private Roster() {}

    private static void check(String what, boolean ok, Object... values) {
        if (!ok) bad++;
        StringBuilder s = new StringBuilder();
        for (Object v : values) s.append(' ').append(v instanceof Number n ? String.format(Locale.ROOT, "%.3f", n.doubleValue()) : v);
        PaponMod.LOG.info("[roster] {} {}, {}:{}", ok ? "PASS" : "FAIL", name, what, s);
    }

    private static void there(Minecraft mc, Consumer<ServerPlayer> with) {
        var srv = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        srv.execute(() -> {
            try { with.accept(srv.getPlayerList().getPlayer(id)); }
            catch (Exception e) {
                bad++;
                PaponMod.LOG.error("[roster] FAIL " + name, e);
            }
        });
    }

    private static PaponBossEntity him(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(PaponBossEntity.class, p.getBoundingBox().inflate(120)).stream().findFirst().orElse(null); }

    private static double bare(Attribute a) {
        var s = DefaultAttributes.getSupplier(EntityType.PLAYER);
        return s.hasAttribute(a) ? s.getBaseValue(a) : a.getDefaultValue();
    }

    /** Every attribute that is not on its number. */
    private static List<String> off(ServerPlayer p, FightRules r) {
        List<String> off = new ArrayList<>();
        double speed = p.getAttributeValue(Attributes.ATTACK_SPEED);
        for (Attribute a : ForgeRegistries.ATTRIBUTES) {
            ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(a);
            if (r.leave.contains(id) || !p.getAttributes().hasAttribute(a) || a == Attributes.ATTACK_SPEED) continue;
            if (a == Attributes.MOVEMENT_SPEED && p.isSprinting()) continue;
            double want = a == Attributes.ATTACK_DAMAGE ? r.damagePerSecond / speed : r.stats.getOrDefault(id, bare(a)), v = p.getAttributeValue(a);
            if (Math.abs(v - want) > 0.01 * Math.max(1, Math.abs(want))) off.add(id + "=" + v + " not " + want + p.getAttribute(a).getModifiers());
        }
        return off;
    }

    /** Simply Swords' Tempest (their own if they carry one), and every potion there is on top. */
    private static final int LONG = 330;
    private static int u;
    private static boolean mine;

    private static net.minecraft.world.effect.MobEffect effect(String id) { return ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation(id)); }

    private static double lost(ServerPlayer p, double secs) { return (before - him(p).getHealth()) * FightRules.get().bossHealth / him(p).getMaxHealth() / secs; }

    private static void tempest(Minecraft mc, LocalPlayer me) {
        FightRules r = FightRules.get();
        there(mc, p -> { for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(48), m -> !(m instanceof PaponBossEntity) && !m.getTags().contains("fodder"))) e.discard(); });
        if (u == 0) there(mc, p -> {
            var inv = p.getInventory();
            int at = -1;
            for (int i = 0; i < 9; i++) if (String.valueOf(ForgeRegistries.ITEMS.getKey(inv.getItem(i).getItem())).equals("simplyswords:tempest")) at = i;
            mine = at >= 0;
            if (at < 0) inv.setItem(at = 0, new net.minecraft.world.item.ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("simplyswords:tempest"))));
            inv.selected = at;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(at));
            p.inventoryMenu.sendAllDataToRemote();
            PaponBossEntity b = him(p);
            b.drop(b.getMaxHealth());
            b.setBossState(BossState.IDLE);
            b.moveTo(X, Y + 1, 7003.5, 180, 0);
            put(p, 7001.5);
        });
        if (u > 0 && u < 130) there(mc, p -> {
            PaponBossEntity b = him(p);
            if (b.getBossState() != BossState.IDLE) b.setBossState(BossState.IDLE);
            b.moveTo(X, Y + 1, 7003.5, 180, 0);
        });
        // swinging it, and its ability whenever it will go
        if (u == 24) there(mc, p -> before = him(p).getHealth());
        if (u > 24 && u <= 124) {
            if (me.getAttackStrengthScale(0) >= 1) mc.level.getEntitiesOfClass(PaponBossEntity.class, me.getBoundingBox().inflate(8)).stream().findFirst().ifPresent(b -> {
                mc.gameMode.attack(me, b);
                me.swing(InteractionHand.MAIN_HAND);
            });
            if (u % 20 == 10) mc.gameMode.useItem(me, InteractionHand.MAIN_HAND);
        }
        if (u == 125) there(mc, p -> {
            double did = lost(p, 5);
            check("a second of " + (mine ? "their own " : "a new ") + p.getMainHandItem().getHoverName().getString() + " and its ability", did > r.damagePerSecond * 0.5 && did < r.damagePerSecond * r.crit * 1.1, did);
            check("none of its marks on him", him(p).getActiveEffects().isEmpty(), him(p).getActiveEffects());
            put(p, 7020.5);
        });
        if (u == 130) there(mc, p -> before = him(p).getHealth());
        if (u == 190) there(mc, p -> check("nothing goes on hurting him by itself", lost(p, 3) < 0.1, lost(p, 3)));
        // its whirlwind, charged on somebody else: at his back, his guard up
        if (u == 192) there(mc, p -> {
            p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
            var z = EntityType.HUSK.create(p.serverLevel());
            z.setNoAi(true);
            z.addTag("fodder");
            z.moveTo(X, Y + 1, 7022.5, 0, 0);
            p.serverLevel().addFreshEntity(z);
            for (String e : new String[]{"simplyswords:fire_vortex", "simplyswords:frost_vortex"}) z.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect(e), 200, 10));
        });
        if (u == 196) there(mc, p -> {
            var item = p.getMainHandItem().getItem();
            try {
                var m = item.getClass().getDeclaredMethod("consumeTempestMarks", net.minecraft.server.level.ServerLevel.class, net.minecraft.world.entity.LivingEntity.class);
                m.setAccessible(true);
                m.invoke(item, p.serverLevel(), p);
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            PaponMod.LOG.info("[roster] {} in a whirlwind: {}", name, p.getActiveEffects().stream().filter(e -> e.getDescriptionId().contains("vortex")).toList());
            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(20)).forEach(net.minecraft.world.entity.Entity::discard);
            PaponBossEntity b = him(p);
            b.moveTo(X, Y + 1, 7003.5, 0, 0);
            b.yBodyRot = 0;
            b.setBossState(BossState.GUARD);
            put(p, 7002.3);
        });
        if (u > 196 && u < 226) there(mc, p -> { him(p).setYRot(0); him(p).yBodyRot = 0; });
        if (u == 226) there(mc, p -> {
            check("its whirlwind does not break his guard", p.getActiveEffects().stream().anyMatch(e -> e.getDescriptionId().contains("vortex")) && him(p).getBossState() == BossState.GUARD, him(p).getBossState());
            him(p).setBossState(BossState.IDLE);
            before = him(p).getHealth();
        });
        if (u == 266) there(mc, p -> check("a second of the whirlwind alone", lost(p, 2) <= r.damagePerSecond * r.other * 1.55 && him(p).getBossState() == BossState.IDLE, lost(p, 2), him(p).getBossState()));
        // every potion, as strong as they come
        if (u == 270) there(mc, p -> {
            put(p, 7020.5);
            for (var e : ForgeRegistries.MOB_EFFECTS) {
                var id = ForgeRegistries.MOB_EFFECTS.getKey(e);
                if (e.isBeneficial() && !e.isInstantenous() && (id.getNamespace().equals("minecraft") || id.getNamespace().equals("attributeslib") || id.getNamespace().equals("simplyswords"))) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(e, 60, 4));
            }
        });
        if (u == 273) there(mc, p -> check("two ticks after the potions", off(p, r).isEmpty() && p.getMaxHealth() <= r.health() + 0.01, off(p, r), p.getMaxHealth()));
        if (u == 300) there(mc, p -> {
            List<String> off = off(p, r);
            check("every potion at once, and still on their numbers", off.isEmpty() && p.getMaxHealth() <= r.health() + 0.01 && p.getAbsorptionAmount() <= r.absorption + 0.01, off, p.getMaxHealth(), p.getAbsorptionAmount(), p.getActiveEffects().size());
        });
        if (u >= 268) there(mc, p -> PaponMod.LOG.info("[roster-at] {} {}: {} going {} health {}/{} in it {} mode {} ground {}", name, u, p.position(), p.getDeltaMovement(), p.getHealth(), p.getMaxHealth(),
                com.groid.papon.fight.Fight.of(p) != null, p.gameMode.getGameModeForPlayer(), p.onGround()));
        if (u == 303) there(mc, p -> check("nothing carries them along", Math.abs(p.getZ() - 7020.5) < 1, p.getZ()));
        if (u == 304) there(mc, p -> {
            put(p, 7020.5);
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            him(p).setBossState(BossState.IDLE);
        });
    }

    static void tick(Minecraft mc, int t) {
        if (files == null) {
            files = new File(System.getProperty("papon.roster", ".")).listFiles((d, n) -> n.endsWith(".dat"));
            Arrays.sort(files);
        }
        if (mc.player.isDeadOrDying() && t % 20 == 0) mc.player.respawn();
        if (t % 20 == 0 && mc.screen != null) mc.setScreen(null);
        if (t == 40) AutoShot.run("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule keepInventory true", "difficulty hard", "time set 5000", "gamemode creative", "tp @s " + X + " 201 " + Z + " 0 0");
        if (t == 80) AutoShot.run("kill @e[type=papon:papon_boss]", "fill 6990 200 6990 7010 200 7060 minecraft:smooth_stone", "fill 6990 201 6990 7010 210 7060 minecraft:air");
        if (t == 100) {
            var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
            var last = net.minecraftforge.eventbus.api.EventPriority.LOWEST;
            bus.addListener(last, true, net.minecraftforge.event.entity.living.LivingAttackEvent.class, e -> { if (watch && e.getEntity() instanceof ServerPlayer) TRAIL.append(" a").append(e.isCanceled() ? "x" : e.getAmount()); });
            bus.addListener(last, true, net.minecraftforge.event.entity.living.LivingAttackEvent.class, e -> { if (e.getEntity() instanceof PaponBossEntity b && !b.level().isClientSide && k < 300) PaponMod.LOG.info("[roster-him] {} {} from {} by {}", k, e.getAmount(), e.getSource().type().msgId(), e.getSource().getDirectEntity()); });
            bus.addListener(last, true, net.minecraftforge.event.entity.living.LivingHurtEvent.class, e -> { if (!watch && e.getEntity() instanceof ServerPlayer) PaponMod.LOG.info("[roster-you] {} {} from {} by {}", k, e.getAmount(), e.getSource().type().msgId(), e.getSource().getEntity()); });
            bus.addListener(last, true, net.minecraftforge.event.entity.living.LivingHurtEvent.class, e -> { if (watch && e.getEntity() instanceof ServerPlayer) TRAIL.append(" h").append(e.isCanceled() ? "x" : e.getAmount()); });
            bus.addListener(last, true, net.minecraftforge.event.entity.living.LivingDamageEvent.class, e -> { if (watch && e.getEntity() instanceof ServerPlayer) TRAIL.append(" d").append(e.isCanceled() ? "x" : e.getAmount()); });
        }
        if (t < 110) return;
        if (k == 516 && u < LONG) {
            tempest(mc, mc.player);
            u++;
            return;
        }
        k++;
        one(mc, mc.player);
    }

    private static void put(ServerPlayer p, double z) { p.connection.teleport(X, Y + 1, z, 0, 0); }

    private static void one(Minecraft mc, LocalPlayer me) {
        FightRules r = FightRules.get();
        if (k == 0) {
            name = files[who].getName().replace(".dat", "");
            there(mc, p -> {
                CompoundTag tag;
                try { tag = NbtIo.readCompressed(files[who]); }
                catch (java.io.IOException e) { throw new RuntimeException(e); }
                for (String s : new String[]{"Pos", "Motion", "Rotation", "Dimension", "UUID", "RootVehicle", "abilities", "playerGameType", "previousPlayerGameType"}) tag.remove(s);
                p.load(tag);
                // (in the middle of another boss's fight when the file was written: it kills whoever is found outside of it)
                p.getActiveEffects().stream().map(e -> e.getEffect()).filter(e -> ForgeRegistries.MOB_EFFECTS.getKey(e).getNamespace().equals("fdbosses")).toList().forEach(p::removeEffect);
                p.setGameMode(GameType.SURVIVAL);
                p.setHealth(p.getMaxHealth());
                p.inventoryMenu.sendAllDataToRemote();
                p.onUpdateAbilities();
                put(p, 7001.5);
                List<Integer> w = new ArrayList<>();
                for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE)) w.add(i);
                weapons = w;
                if (!w.isEmpty()) {
                    p.getInventory().selected = w.get(0);
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(w.get(0)));
                }
            });
        }
        if (k == 40) there(mc, p -> {
            OWN.clear();
            StringBuilder s = new StringBuilder();
            for (Attribute a : ForgeRegistries.ATTRIBUTES) if (p.getAttributes().hasAttribute(a)) {
                double v = p.getAttributeValue(a);
                String id = ForgeRegistries.ATTRIBUTES.getKey(a).toString();
                OWN.put(id, v);
                if (Math.abs(v - bare(a)) > 1e-4) s.append(' ').append(id.replace("minecraft:generic.", "")).append('=').append(String.format(Locale.ROOT, "%.3g", v));
            }
            PaponMod.LOG.info("[roster] {} on their own:{} effects {}", name, s, p.getActiveEffects().stream().map(e -> e.getDescriptionId().replaceAll(".*\\.", "") + e.getAmplifier()).toList());
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "execute at @s rotated 0 0 run papon boss");
        });
        if (k == 44) there(mc, p -> {
            PaponBossEntity b = him(p);
            b.setBossState(BossState.IDLE);
            PaponBossEntity.devFrozen = true;
        });
        if (k > 40) there(mc, p -> {
            // (nobody else's blows in the numbers: whatever walks up is taken off the test plot)
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(48), m -> !(m instanceof PaponBossEntity))) {
                PaponMod.LOG.info("[roster] {} {}: taken off the plot: {}", name, k, e);
                e.discard();
            }
        });
        if (k > 46 && k < 300) there(mc, p -> {
            for (var e : p.serverLevel().getAllEntities()) if (e instanceof PaponBossEntity b && (e.distanceTo(p) > 30 || k % 40 == 0)) PaponMod.LOG.info("[roster] {} {}: he is at {}, {} alive {} riding {}, you {}", name, k, b.position(), b.getBossState(), b.isAlive(), b.getVehicle(), p.position());
        });
        if (k > 46) there(mc, p -> {
            PaponBossEntity b = him(p);
            if (b != null && b.getBossState() != BossState.IDLE && b.getBossState() != BossState.REMATCH) b.setBossState(BossState.IDLE);
            if (b != null && k < 300) b.moveTo(X, Y + 1, 7003.5, 180, 0);
            if (b != null && k >= 300 && k < 520) b.moveTo(X, Y + 1, 6992.5, 0, 0);
        });
        if (k == 75) there(mc, p -> {
            put(p, 7001.5);
            List<String> off = off(p, r);
            check("every attribute on its number", off.isEmpty(), off);
            check("health", Math.abs(p.getMaxHealth() - r.health()) < 0.01 && p.getHealth() <= r.health(), p.getHealth(), p.getMaxHealth(), p.getAbsorptionAmount());
        });
        // four seconds of each of two weapons
        for (int n = 0; n < Math.min(2, weapons.size()); n++) {
            int s = 80 + n * 100, slot = weapons.get(n);
            if (k == s) {
                me.getInventory().selected = slot;
                there(mc, p -> put(p, 7001.5));
            }
            if (k == s + 16) there(mc, p -> before = him(p).getHealth());
            if (k > s + 16 && k <= s + 96 && me.getAttackStrengthScale(0) >= 1) {
                var b = mc.level.getEntitiesOfClass(PaponBossEntity.class, me.getBoundingBox().inflate(8)).stream().findFirst().orElse(null);
                if (b != null) {
                    mc.gameMode.attack(me, b);
                    me.swing(InteractionHand.MAIN_HAND);
                }
            }
            if (k == s + 98) there(mc, p -> {
                double did = (before - him(p).getHealth()) * r.bossHealth / him(p).getMaxHealth() / 4;
                check("a second of " + p.getInventory().getItem(slot).getHoverName().getString(), did > r.damagePerSecond * 0.6 && did < r.damagePerSecond * r.crit * 1.1, did, p.getAttributeValue(Attributes.ATTACK_SPEED));
            });
        }
        // nearly dead, one good swing: he is not to be put out of his misery
        if (k == 282) there(mc, p -> {
            put(p, 7001.5);
            him(p).drop(him(p).getMaxHealth() * 0.02F);
        });
        if (k > 284 && k < 296 && me.getAttackStrengthScale(0) >= 1) mc.level.getEntitiesOfClass(PaponBossEntity.class, me.getBoundingBox().inflate(8)).stream().findFirst().ifPresent(b -> mc.gameMode.attack(me, b));
        if (k == 298) there(mc, p -> {
            PaponBossEntity b = him(p);
            check("nobody executes him", b != null && b.isAlive() && b.getHealth() > 0, b == null ? -1 : b.getHealth());
            // (another of him: that one is about to turn, and nobody dies while he is)
            if (b != null) b.discard();
            put(p, 7006.5);
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "execute positioned 7000.5 201 6993 rotated 0 0 run papon boss");
        });
        // on foot
        if (k == 320) {
            from = me.getZ();
            top = me.getY();
        }
        if (k > 305 && k < 360) {
            me.setYRot(0);
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
        }
        if (k == 350 || k == 382 || k == 78 || k == 120 || k == 200) PaponMod.LOG.info("[roster] {} at {} ({}) speed {} ground {} swimming {} effects {}", name, me.position(), k, me.getDeltaMovement(), me.onGround(), me.isSwimming(), me.getActiveEffects().stream().map(e -> e.getDescriptionId()).toList());
        if (k == 350) check("running, blocks a second", (me.getZ() - from) / 1.5 > 5 && (me.getZ() - from) / 1.5 < 7.6, (me.getZ() - from) / 1.5);
        if (k == 360) {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
        }
        if (k == 372) top = me.getY();
        if (k == 374) mc.options.keyJump.setDown(true);
        if (k == 376) mc.options.keyJump.setDown(false);
        if (k > 374 && k < 390) hp = Math.max(k == 375 ? 0 : hp, (float) (me.getY() - top));
        if (k == 390) check("a jump", hp > 0.9 && hp < 1.4, hp);
        // twenty blows of one, both kinds
        if (k == 395) there(mc, p -> {
            p.stopUsingItem();
            p.setHealth(p.getMaxHealth());
            watch = true;
            for (int kind = 0; kind < 2; kind++) {
                int short_ = 0;
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    p.invulnerableTime = 0;
                    float was = p.getHealth() + p.getAbsorptionAmount();
                    if (kind == 0) p.hurt(ModDamage.of(p.serverLevel(), ModDamage.SPATULA, him(p), him(p)), 1F);
                    else Mechanics.trueHit(p, 1F / p.getMaxHealth(), him(p), true);
                    float lost = was - p.getHealth() - p.getAbsorptionAmount();
                    if (Math.abs(lost - 1) > 0.02) {
                        short_++;
                        s.append(String.format(Locale.ROOT, " %.2f", lost));
                    }
                }
                check(kind == 0 ? "ten blows of one" : "ten true hits of one", short_ == 0, short_, s, short_ == 0 ? "" : TRAIL);
                TRAIL.setLength(0);
            }
            watch = false;
        });
        if (k == 394) there(mc, p -> com.groid.papon.fight.Fight.of(him(p)).whole(p));
        if (k == 430) there(mc, p -> {
            p.setAbsorptionAmount(0);
            p.setHealth(10);
        });
        if (k == 432) there(mc, p -> before = p.getHealth() + p.getAbsorptionAmount());
        if (k == 512) there(mc, p -> {
            double up = p.getHealth() + p.getAbsorptionAmount() - before;
            check("four seconds of all the healing they have", up <= r.healAtOnce + 4 * r.healPerSecond + 0.3, up);
            kills = 0;
        });
        // how many times they have to be killed
        if (k >= 520 && k < 880 && k % 36 == 16) there(mc, p -> {
            if (p.isSpectator() || him(p) == null || him(p).getBossState() == BossState.REMATCH) return;
            kills++;
            PaponMod.LOG.info("[roster] {} killed again: totems {}", name, p.getInventory().countItem(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            p.setAbsorptionAmount(0);
            p.setHealth(1);
            p.invulnerableTime = 0;
            p.hurt(ModDamage.of(p.serverLevel(), ModDamage.SPATULA, him(p), him(p)), 28F);
        });
        if (k == 885) there(mc, p -> {
            boolean out = p.isSpectator() || him(p) != null && him(p).getBossState() == BossState.REMATCH;
            PaponMod.LOG.info("[roster] {}: killed {} times, out {}, health {}", name, kills, out, p.getHealth());
            check("they can be put out", out && kills <= 4, kills);
            PaponBossEntity b = him(p);
            if (b != null) b.discard();
        });
        if (k == 960) {
            there(mc, p -> {
                List<String> off = new ArrayList<>();
                for (Attribute a : ForgeRegistries.ATTRIBUTES) if (p.getAttributes().hasAttribute(a)) {
                    var at = p.getAttribute(a);
                    if (at != null) for (var m : at.getModifiers()) if (m.getName().equals("papon's fight")) off.add(ForgeRegistries.ATTRIBUTES.getKey(a).toString());
                }
                check("their own again", off.isEmpty() && !p.isSpectator() && p.getMaxHealth() > r.health(), off, p.getMaxHealth(), OWN.get("minecraft:generic.max_health"));
            });
        }
        if (k == 970) {
            k = -1;
            u = 0;
            if (++who >= files.length) {
                PaponMod.LOG.info("[roster] {}", bad == 0 ? "ALL PASS" : bad + " FAILED");
                PaponBossEntity.devFrozen = false;
                mc.stop();
                who = 0;
                k = 100000;
            }
        }
    }
}
