package com.groid.papon.client.dev;

import com.groid.papon.PaponMod;
import com.groid.papon.client.BossRenderer;
import com.groid.papon.client.Cinematic;
import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.fight.Fight;
import com.groid.papon.fight.FightRules;
import com.groid.papon.registry.ModDamage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The fight tested in the game, by the numbers (client/dev/AutoShot sends it the ticks):
 * <ul>
 * <li>{@code -Pautoshot=even}: somebody with absurd stats walks in; are they the same as anybody, do they do and take what the file says, do they heal no more than it lets them, are they out in the
 * air and back in, and does the phase start again with its last line when nobody is left. {@code [even] PASS/FAIL} each; pictures papon_even_*.</li>
 * <li>{@code -Pautoshot=views[:one,knockdown,...]}: is every scene seen, by whoever is out of it too? The last line of each phase after nobody is left, and phase two's and four's own scenes watched from the air: how much of
 * each state the camera was on, and he in the picture ({@code [views]}); pictures papon_views_*.</li>
 * <li>{@code -Pautoshot=edge}: a breath from death as he turns, everybody down as he turns, killed outright in his scene, back into the middle of the serpent, far off in the dead's bowl as he falls:
 * {@code [even] PASS/FAIL} each.</li>
 * <li>{@code -Pautoshot=closed}: a truck as the sun goes down: shut, everybody waiting, Papon asleep beside his place, and open again in the morning ({@code [even]}; pictures papon_closed_*).</li>
 * <li>{@code -Pautoshot=moves:TROMPO,ORDEN[:every]}: those moves of phase one, twice each: from where you stand, and from outside with you in it; a picture every so many ticks (4), what each does to somebody
 * standing still ({@code [moves]}); pictures papon_mv_*.</li>
 * <li>{@code -Pautoshot=bot[:seconds[:skill]]}: somebody plays it. Skill 0 stands in front of him and swings; 1 walks about, sees a blow coming seven ticks late and steps out of it; 2 also knows what the bell, the salsa and the spit's slabs want of it. At the end a line for every
 * attack: how often he did it, how often it hit, for how much, and what the phase took.</li>
 * </ul>
 */
final class FightBot {
    private static final String MODE = System.getProperty("papon.autoshot", "");
    static final boolean EVEN = MODE.equals("even") || MODE.equals("even:reset"), BOT = MODE.equals("bot") || MODE.startsWith("bot:") || MODE.startsWith("bot2:") || MODE.startsWith("bot3:") || MODE.startsWith("bot4:"), VIEWS = MODE.equals("views") || MODE.startsWith("views:"), SHUT = MODE.equals("closed"), EDGE = MODE.equals("edge"), GAMES = MODE.equals("qte") || MODE.startsWith("qte:"), FACES = MODE.equals("line") || MODE.startsWith("line:"), MOVES = MODE.startsWith("moves:") || MODE.startsWith("moves2:") || MODE.startsWith("moves3:") || MODE.startsWith("moves4:"), DRILL = MODE.startsWith("drill:") || MODE.startsWith("drill2:") || MODE.startsWith("drill3:") || MODE.startsWith("drill4:"), FOUR = MODE.startsWith("moves4:") || MODE.startsWith("drill4:") || MODE.startsWith("bot4:"), THREE = FOUR || MODE.startsWith("moves3:") || MODE.startsWith("drill3:") || MODE.startsWith("bot3:"), TWO = THREE || MODE.startsWith("moves2:") || MODE.startsWith("drill2:") || MODE.startsWith("bot2:") || MODE.startsWith("qte"), ON = EDGE || GAMES || MOVES || DRILL || EVEN || BOT || VIEWS || SHUT || FACES;
    private static final String[] ARG = MODE.split(":");
    private static final int SECONDS = BOT && ARG.length > 1 ? Integer.parseInt(ARG[1]) : 150, SKILL = BOT && ARG.length > 2 ? Integer.parseInt(ARG[2]) : 1;
    private static final int X = 7000, Z = 7000;
    /** ({@code moves2, drill2, bot2}: phase two, in his coliseum) the middle of the sand. */
    private static volatile Vec3 sand;

    private static double ox() { return sand == null ? PLOT + 0.5 : sand.x; }

    private static double oz() { return sand == null ? 6000.5 : sand.z - 4; }
    private static int bad;

    /** (moves3, drill3, bot3) phase three: the bowl first, then his gold. */
    /** (one of him left in the bowl by the run before: its chunks load only once we are up there, long after the kill at the start) */
    private static void alone(Minecraft mc, int t) {
        if (TWO && t > 170 && t % 20 == 5) there(mc, w -> {
            for (PaponBossEntity o : w.p.serverLevel().getEntitiesOfClass(PaponBossEntity.class, w.p.getBoundingBox().inflate(120, 200, 120))) if (o != w.b && o.getId() < w.b.getId()) o.discard();
        });
    }

    private static void purge(Minecraft mc) {
        var srv = mc.getSingleplayerServer();
        srv.execute(() -> srv.getAllLevels().forEach(l -> {
            List<PaponBossEntity> old = new ArrayList<>();
            l.getAllEntities().forEach(e -> { if (e instanceof PaponBossEntity b) old.add(b); });
            if (!old.isEmpty()) PaponMod.LOG.info("[bot] {} left over from the last run: gone", old.size());
            old.forEach(PaponBossEntity::discard);
        }));
    }

    private static void gold(Minecraft mc, int t) { alone(mc, t); if (THREE && t == 240) there(mc, w -> w.b.devPhaseThree());
        if (FOUR && t == 254) there(mc, w -> {
            sand = w.b.devPhaseFour(STAGE);
            if (!BOT) w.b.solo = BossState.IDLE;
            if (!BOT && NEEDS) w.b.devGiant("summon", w.p);
        });
    }

    /** What wants El Gigante there before it begins. */
    private static final boolean NEEDS = ARG.length > 1 && (ARG[1].contains("G_") || ARG[1].contains("P4_TRIO") || ARG[1].contains("P4_LOSA") || ARG[1].contains("P4_ALZA") || ARG[1].contains("P4_ECLIPSE"));

    /** ({@code moves4, drill4, bot4: ...:<stage>}) and of phase four which part: 1, 2, 3. */
    private static final int STAGE = ARG.length > 3 && ARG[3].matches("\\d+") ? Integer.parseInt(ARG[3]) : 1, READY = FOUR && !BOT && NEEDS ? 420 : FOUR ? 300 : 260;

    /** A move by its name: one of his, or El Gigante's ({@code G_clap}: as /papon giant has it). */
    private static BossState named(String n) { return n.startsWith("G_") ? BossState.IDLE : BossState.valueOf(n); }

    private static void does(Pair w, String n) {
        whole(w);
        w.b.force(w.b.solo = named(n));
        if (n.startsWith("G_")) w.b.devGiant(n.substring(2), w.p);
    }

    /** Where the two of them begin: for El Gigante's, so far out in front of it, and him out of the way. */
    private static void stand(Pair w, String n, double from) {
        Vec3 at = n.startsWith("G_") ? w.b.devBeforeGiant(12 + from * 1.6) : null;
        if (at == null) {
            w.b.moveTo(ox(), floor(w) + 0.1, oz() + from, 180, 0);
            w.p.connection.teleport(ox(), floor(w) + 0.1, oz(), 0, 8);
            return;
        }
        w.b.moveTo(at.x, floor(w) + 0.1, at.z + 26 * (at.z > sand.z ? -1 : 1), 180, 0);
        w.p.connection.teleport(at.x, floor(w) + 0.1, at.z, 0, 8);
    }

    private FightBot() {}

    static void tick(Minecraft mc, int t) {
        // (or a fight going on in it: a run cut short)
        if (t == 30 || t == 80) mc.getSingleplayerServer().execute(() -> {
            for (var l : mc.getSingleplayerServer().getAllLevels()) for (var e : l.getAllEntities()) if (e instanceof PaponBossEntity) LEFT.add(e);
            LEFT.forEach(net.minecraft.world.entity.Entity::discard);
            LEFT.clear();
        });
        // (the last run may have left somebody dead in the save)
        if (t == 20 && mc.player.isDeadOrDying()) {
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (t == 40) AutoShot.run("gamemode survival", "effect clear @s", "time set 5000", "gamerule doDaylightCycle false", "weather clear 100000", "gamerule doMobSpawning false", "difficulty hard",
                "kill @e[type=papon:caravan]", "kill @e[type=papon:papon_boss]", "tp @s " + X + " 200 " + Z, "effect give @s slow_falling 20 0 true");
        if (t == 90) AutoShot.run("execute positioned " + X + " 0 " + Z + " positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0", "clear @s", "effect clear @s");
        if (t == 100) mc.player.getInventory().selected = 0;
        // (whoever the run before left behind goes before ours comes: he shares our bowl, and takes it down with him)
        if (t >= 60 && t <= 126 && t % 6 == 0) purge(mc);
        if (EDGE) edge(mc, t);
        else if (GAMES) games(mc, t);
        else if (SHUT) closed(mc, t);
        else if (FACES) line(mc, t);
        else if (MOVES) moves(mc, t);
        else if (DRILL) drill(mc, t);
        else if (VIEWS) views(mc, t);
        else if (EVEN) even(mc, t);
        else bot(mc, t);
    }

    private static PaponBossEntity him(Minecraft mc) { return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(300)).stream().findFirst().orElse(null); }

    /** On the server, with the two of them. */
    private static void there(Minecraft mc, Consumer<Pair> with) {
        var srv = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        srv.execute(() -> {
            ServerPlayer p = srv.getPlayerList().getPlayer(id);
            if (p == null) return;
            PaponBossEntity b = p.serverLevel().getEntitiesOfClass(PaponBossEntity.class, p.getBoundingBox().inflate(120)).stream().findFirst().orElse(null);
            if (b != null) with.accept(new Pair(p, b));
        });
    }

    private record Pair(ServerPlayer p, PaponBossEntity b) {}

    private static void check(String what, boolean ok, Object... values) {
        if (!ok) bad++;
        StringBuilder s = new StringBuilder();
        for (Object v : values) s.append(' ').append(v instanceof Number n ? String.format(Locale.ROOT, "%.3f", n.doubleValue()) : v);
        PaponMod.LOG.info("[even] {} {}:{}", ok ? "PASS" : "FAIL", what, s);
    }

    private static boolean near(double a, double b, double by) { return Math.abs(a - b) <= by; }

    static void shot(Minecraft mc, String name) { Screenshot.grab(mc.gameDirectory, "papon_" + name + ".png", mc.getMainRenderTarget(), m -> {}); }

    // ------------------------------------------------------------------ are they all the same

    private static int step, since, swings;
    private static double before, alone;
    private static float hp;

    private static void next(int t) {
        step++;
        since = t;
    }

    private static void even(Minecraft mc, int t) {
        if (t == 110) AutoShot.run("attribute @s minecraft:generic.max_health base set 900", "attribute @s minecraft:generic.armor base set 30", "attribute @s minecraft:generic.attack_damage base set 2000",
                "attribute @s minecraft:generic.movement_speed base set 0.3", "effect give @s speed 1000 3 true", "effect give @s strength 1000 9 true", "effect give @s resistance 1000 3 true",
                "effect give @s regeneration 1000 5 true", "give @s netherite_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:200s}]}",
                "item replace entity @s armor.chest with netherite_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:20s}]}");
        if (t == 130) AutoShot.run("execute at @s rotated 0 0 run papon boss");
        if (t > 6000) mc.stop();
        PaponBossEntity b = him(mc);
        if (step == 7) {
            own(mc, t - since);
            return;
        }
        if (t < 140 || b == null) return;
        BossState s = b.getBossState();
        int k = t - since;
        FightRules r = FightRules.get();
        LocalPlayer me = mc.player;
        switch (step) {
            case 0 -> {
                if (s == BossState.IDLE || !s.intro() && s != BossState.ROAR && s != BossState.WEAK) next(t);
                if (step == 1 && ARG.length > 1) step = 5;          // (even:reset, only what happens when nobody is left)
            }
            case 1 -> {
                if (k == 15) there(mc, w -> {
                    double dmg = w.p.getAttributeValue(Attributes.ATTACK_DAMAGE), sp = w.p.getAttributeValue(Attributes.ATTACK_SPEED);
                    check("health", near(w.p.getMaxHealth(), r.health(), 0.01), w.p.getMaxHealth());
                    check("armour", near(w.p.getArmorValue(), 20, 0.5), w.p.getAttributeValue(Attributes.ARMOR), w.p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
                    check("a second of swings", near(dmg * sp, r.damagePerSecond, 0.05), dmg, sp);
                    check("on foot", near(w.p.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.12, w.p.isSprinting() ? 0.04 : 0.001), w.p.getAttributeValue(Attributes.MOVEMENT_SPEED));
                    PaponBossEntity.devFrozen = true;
                });
                if (k == 20) AutoShot.run("execute as @e[type=papon:papon_boss,limit=1] at @s rotated as @s run tp @p ^ ^ ^-2.2 ~ 0", "papon bossstate IDLE");
                if (k == 30) {
                    before = b.getHealth();
                    swings = 0;
                }
                if (k > 30 && k <= 430) {
                    there(mc, w -> { if (w.b.getBossState() != BossState.IDLE) w.b.setBossState(BossState.IDLE); });          // (he stands still for it: no comal up, no stepping aside)
                    face(me, b.position().add(0, 1.2, 0), 180);
                    if (me.getAttackStrengthScale(0) >= 1 && me.distanceTo(b) < 4) {
                        mc.gameMode.attack(me, b);
                        me.swing(InteractionHand.MAIN_HAND);
                        swings++;
                    }
                }
                if (k == 436) {
                    double did = (before - b.getHealth()) * r.bossHealth / b.getMaxHealth() / 20;
                    check("twenty seconds of swings, a second of them", did > r.damagePerSecond * 0.75 && did < r.damagePerSecond * 1.08, did, swings);
                    next(t);
                }
            }
            case 2 -> {
                if (k == 60) before = b.getHealth();
                // (and again with somebody else on their feet beside them: he is as tough as the two of them)
                if (k == 170) there(mc, w -> partner(w.b, true));
                if (k == 230) before = b.getHealth();
                if (k > 60 && k <= 160 || k > 230 && k <= 330) there(mc, w -> {
                    w.b.setBossState(BossState.IDLE);
                    w.b.hurt(w.b.damageSources().playerAttack(w.p), 1_000_000F);
                });
                if (k == 166) {
                    double did = (before - b.getHealth()) * r.bossHealth / b.getMaxHealth();
                    double most = r.damagePerSecond * (2 + r.crit * 5);
                    alone = did;
                    check("a million a tick for five seconds", did > r.damagePerSecond && did <= most * 1.02, did, most);
                }
                if (k == 336) {
                    double did = (before - b.getHealth()) * r.bossHealth / b.getMaxHealth(), of = alone / (1 + r.extraPlayer);
                    check("the same from one of two", near(did, of, of * 0.1), did, of);
                    there(mc, w -> partner(w.b, false));
                    next(t);
                }
            }
            case 3 -> {
                if (k == 1) there(mc, w -> {
                    ServerLevel l = w.p.serverLevel();
                    w.p.removeAllEffects();
                    w.p.setHealth(w.p.getMaxHealth());
                    w.p.invulnerableTime = 0;
                    float was = w.p.getHealth();
                    w.p.hurt(ModDamage.of(l, ModDamage.SPATULA, w.b, w.b), 10F);
                    check("a blow of ten through netherite, protection XX and armour", near(was - w.p.getHealth(), 10, 0.01), was - w.p.getHealth());
                });
                if (k == 100) there(mc, w -> {
                    w.p.setHealth(w.p.getMaxHealth());
                    Fight.of(w.b).whole(w.p);
                    w.p.invulnerableTime = 0;
                    float was = w.p.getHealth();
                    w.p.hurt(ModDamage.of(w.p.serverLevel(), ModDamage.SPATULA, w.b, w.b), 100F);
                    check("one blow is never half of anybody", near(was - w.p.getHealth(), r.mostABlow * w.p.getMaxHealth(), 0.1), was - w.p.getHealth());
                });
                if (k == 60) there(mc, w -> {
                    float was = w.p.getHealth();
                    w.p.heal(100);
                    w.p.heal(100);
                    check("all the healing there is", w.p.getHealth() - was <= r.healAtOnce + 0.01 && w.p.getHealth() > was, w.p.getHealth() - was);
                });
                if (k == 62) there(mc, w -> w.p.setHealth(10));
                if (k == 70) there(mc, w -> w.p.setHealth(w.p.getMaxHealth()));          // (well apart: both in one tick of a slow server is no change at all)
                if (k == 76) there(mc, w -> check("health out of nowhere", w.p.getHealth() < 20, w.p.getHealth()));
                if (k == 80) there(mc, w -> {
                    w.p.getAbilities().mayfly = w.p.getAbilities().flying = true;
                    w.p.onUpdateAbilities();
                });
                if (k == 84) there(mc, w -> {
                    check("nobody flies like a god", !w.p.getAbilities().flying);
                    w.p.getAbilities().mayfly = false;
                    w.p.onUpdateAbilities();
                });
                if (k == 160) {
                    there(mc, w -> {
                        Fight.of(w.b).whole(w.p);
                        for (int i = 0; i < 6; i++) {
                            w.p.invulnerableTime = 0;
                            w.p.hurt(ModDamage.of(w.p.serverLevel(), ModDamage.SPATULA, w.b, w.b), 15F);
                        }
                        check("no combo kills from full", w.p.isAlive() && !w.p.isSpectator() && w.p.getHealth() > 1, w.p.getHealth());
                    });
                    next(t);
                }
            }
            case 4 -> {
                // somebody else still up: out, and back when the time is up
                if (k == 40) there(mc, w -> {
                    partner(w.b, true);
                    kill(w);
                });
                if (k == 44) there(mc, w -> check("out", w.p.isSpectator() && w.p.isAlive(), w.p.gameMode.getGameModeForPlayer()));
                if (k == 50) PaponBossEntity.devFrozen = false;
                if (k == 60 || k == 80 || k == 160 || k == 400) {
                    mc.options.hideGui = false;
                    shot(mc, "even_out_" + k);
                }
                if (k == 40 + 20 * r.returnSeconds + 60) {
                    there(mc, w -> {
                        check("back", w.p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && near(w.p.getMaxHealth(), r.health(), .01), w.p.gameMode.getGameModeForPlayer(), w.p.getHealth(), w.p.distanceTo(w.b));
                        partner(w.b, false);
                        w.p.getInventory().clearContent();
                    });
                    shot(mc, "even_back");
                    next(t);
                }
            }
            case 5 -> {
                if (k == 30) there(mc, FightBot::kill);
                if (k == 31) before = 0;
                if (s == BossState.REMATCH && before == 0) {
                    before = t;
                    PaponMod.LOG.info("[even] nobody left: he is at it");
                }
                if (before > 0 && s == BossState.REMATCH && (t - before) % 12 == 6) shot(mc, "even_rematch_" + (int) (t - before));
                if (before > 0 && s == BossState.CHUG && b.ticksInState() != 1) {
                    check("his last line only", b.ticksInState() > 300, b.ticksInState());
                    next(t);
                } else if (k > 400) {
                    check("he starts again", false, s);
                    next(t);
                }
            }
            case 6 -> {
                if (k % 14 == 4 && k < 120) shot(mc, "even_line_" + k);
                if (k % 10 == 0) PaponMod.LOG.info("[even] here {} {} at {}", s, b.ticksInState(), b.position());
                if (k % 10 == 0) there(mc, w -> PaponMod.LOG.info("[even] {} {} at {} on the ground {} through it {} flying {}", w.b.getBossState(), w.b.ticksInState(), w.b.position(), w.b.onGround(), w.b.noPhysics, w.b.isNoGravity()));
                if (s == BossState.IDLE || k > 400) {
                    there(mc, w -> {
                        check("the phase from the start", near(w.b.getHealth(), w.b.getMaxHealth(), 1) && w.p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && w.p.getHealth() > r.health() - 1,
                                w.b.getHealth(), w.p.getHealth(), w.p.gameMode.getGameModeForPlayer(), w.p.distanceTo(w.b));
                        w.b.discard();
                    });
                    next(t);
                }
            }
            default -> {}
        }
        if (step == 0 && t > 1200) {
            PaponMod.LOG.info("[even] FAIL he never got to the fight: {}", s);
            mc.stop();
        }
    }

    /** He is gone: everything of their own is back. */
    private static void own(Minecraft mc, int k) {
        if (k == 90) there0(mc, p -> {
            check("their own again", p.getMaxHealth() > 800, p.getMaxHealth(), p.getAttributeValue(Attributes.MOVEMENT_SPEED));
            for (String c : new String[]{"attribute @s minecraft:generic.max_health base set 20", "attribute @s minecraft:generic.armor base set 0", "attribute @s minecraft:generic.attack_damage base set 1",
                    "attribute @s minecraft:generic.movement_speed base set 0.1", "clear @s"}) p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), c);
            PaponMod.LOG.info("[even] {}", bad == 0 ? "ALL PASS" : bad + " FAILED");
        });
        if (k == 110) mc.stop();
    }

    private static void there0(Minecraft mc, Consumer<ServerPlayer> with) {
        var srv = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        srv.execute(() -> with.accept(srv.getPlayerList().getPlayer(id)));
    }

    private static void kill(Pair w) {
        w.p.setAbsorptionAmount(0);
        w.p.setHealth(1);
        w.p.invulnerableTime = 0;
        w.p.hurt(ModDamage.of(w.p.serverLevel(), ModDamage.SPATULA, w.b, w.b), 30F);
    }

    /** Somebody else in the fight, on their feet, who is nowhere to be seen. */
    @SuppressWarnings("unchecked")
    private static void partner(PaponBossEntity b, boolean there) {
        try {
            var f = Fight.class.getDeclaredField("in");
            f.setAccessible(true);
            Map<UUID, Object> in = (Map<UUID, Object>) f.get(Fight.of(b));
            UUID id = new UUID(7, 7);
            if (!there) {
                in.remove(id);
                return;
            }
            var c = Class.forName(Fight.class.getName() + "$Challenger").getDeclaredConstructor(UUID.class, FightRules.class);
            c.setAccessible(true);
            in.put(id, c.newInstance(id, FightRules.get()));
        } catch (ReflectiveOperationException e) { PaponMod.LOG.error("[even] no partner", e); }
    }

    // ------------------------------------------------------------------ the truck at night

    private static com.groid.papon.entity.npc.VendorState vendorWas;
    private static com.groid.papon.entity.PaponState paponWas;

    private static void closed(Minecraft mc, int t) {
        if (t == 90) AutoShot.run("papon escort true", "time set 11900", "gamemode spectator", "tp @s " + PLOT + " 0 5000");
        if (t == 130) AutoShot.run("execute positioned " + PLOT + " 0 5000 positioned over motion_blocking_no_leaves rotated 0 0 run papon tacoline");
        if (t < 170) return;
        var v = mc.level.getEntitiesOfClass(com.groid.papon.entity.npc.TacoVendorEntity.class, mc.player.getBoundingBox().inflate(200)).stream().findFirst().orElse(null);
        var p = mc.level.getEntitiesOfClass(com.groid.papon.entity.WanderingPaponEntity.class, mc.player.getBoundingBox().inflate(200)).stream().findFirst().orElse(null);
        if (v == null || p == null) return;
        if (v.getVendorState() != vendorWas || p.getPaponState() != paponWas) PaponMod.LOG.info("[closed] {}: vendor {}, Papon {} at {}", t, vendorWas = v.getVendorState(), paponWas = p.getPaponState(), p.position());
        boolean him = t > 600 && t < 820 || t > 1000 && t < 1080;
        // (from the front of it, a little to one side; then beside him)
        if (t % 5 == 0) AutoShot.run(him ? "execute as @e[type=papon:wandering_papon,limit=1,sort=nearest] at @s run tp @p ~-4.5 ~1.6 ~-3 facing ~ ~0.8 ~" : "execute as @e[type=papon:taco_vendor,limit=1,sort=nearest] at @s run tp @p ^3.6 ^0.3 ^10 facing ^ ^1.2 ^2");
        if (t == 260) check("open before sundown", !v.isClosed(), v.getVendorState());
        if (t == 300) AutoShot.run("time set 12100");
        if (t > 300 && t < 470 && t % 20 == 0 && !v.isClosed()) AutoShot.run("execute as @e[type=papon:taco_vendor,limit=1] at @s run papon serve");
        if (t == 480) check("shut after it", v.isClosed(), v.getVendorState());
        if (t == 500) AutoShot.run("time set 14000");
        if (t == 810) check("Papon sleeps by his place", p.getPaponState() == com.groid.papon.entity.PaponState.SLEEPING, p.getPaponState());
        if (t == 815) check("still shut", v.isClosed(), v.getVendorState());
        if (t == 820) AutoShot.run("time set 23850");
        if (t == 1100) {
            check("open in the morning", !v.isClosed() && !v.getVendorState().unmasking(), v.getVendorState());
            check("Papon back in line", p.getPaponState() == com.groid.papon.entity.PaponState.QUEUED, p.getPaponState());
        }
        if (t >= 300 && t < 400 && t % 6 == 2 || t > 400 && t % 40 == 2 || t > 820 && t < 900 && t % 8 == 2) shot(mc, "closed_" + String.format(Locale.ROOT, "%04d", t) + "_" + v.getVendorState() + "_" + p.getPaponState());
        if (t == 1140) {
            AutoShot.run("papon escort false", "gamemode survival");
            mc.stop();
        }
    }

    // ------------------------------------------------------------------ the line, face by face

    private static final String[] FOLK = {"customer_papon", "don_pollo", "edp445", "badlands_chugs", "reviewbrah", "gerbin", "wandering_papon"};

    /** Everybody at the truck from up close: a day of it, the shutter coming down, a night, a morning (-Pautoshot=line). */
    /** New ground every time: a truck, or a dying boss, saved there by the last run got into this one. */
    private static final long PLOT = 9000 + System.currentTimeMillis() / 60000 % 1500 * 400;

    private static void line(Minecraft mc, int t) {
        if (t == 90) AutoShot.run("papon escort true", "time set 6000", "gamemode spectator", "tp @s " + PLOT + " 0 5000");
        if (t == 130) AutoShot.run("execute positioned " + PLOT + " 0 5000 positioned over motion_blocking_no_leaves rotated 0 0 run papon tacoline");
        if (t >= (ARG.length > 1 ? 220 + 160 * ARG[1].split(",").length : 2420)) {
            // (before anything else: by then the cook may have been found out, and be no cook any more)
            mc.stop();
            return;
        }
        if (t < 200) return;
        var near = mc.player.getBoundingBox().inflate(120);
        var all = mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, near, e -> e instanceof com.groid.papon.entity.npc.TacoNpc || e instanceof com.groid.papon.entity.WanderingPaponEntity);
        var cook = all.stream().filter(e -> e instanceof com.groid.papon.entity.npc.TacoVendorEntity).map(e -> (com.groid.papon.entity.npc.TacoVendorEntity) e).findFirst().orElse(null);
        if (cook == null) return;
        if (t == 210) {
            check("one cook at the window", all.stream().filter(e -> e instanceof com.groid.papon.entity.npc.TacoVendorEntity).count() == 1, all.stream().filter(e -> e instanceof com.groid.papon.entity.npc.TacoVendorEntity).count());
            check("one Papon with a coupon", all.stream().filter(e -> e instanceof com.groid.papon.entity.WanderingPaponEntity).count() == 1, all.stream().filter(e -> e instanceof com.groid.papon.entity.WanderingPaponEntity).count());
        }
        mc.options.hideGui = true;
        if (t == 1540) AutoShot.run("time set 12100");
        if (t == 1900) AutoShot.run("time set 14000");
        if (t == 2300) AutoShot.run("time set 23850");
        if (ARG.length > 1) {
            // line:edp445,badlands_chugs: a close look at those alone
            String[] names = ARG[1].split(",");
            String n = names[Math.min(names.length - 1, (t - 220) / 160)];
            var e = all.stream().filter(q -> net.minecraft.world.entity.EntityType.getKey(q.getType()).getPath().equals(n)).findFirst().orElse(cook);
            float yaw = e.yHeadRot * Mth.DEG_TO_RAD;
            var eye = e.getEyePosition();
            var at = eye.add(-Mth.sin(yaw) * 0.75 + Mth.cos(yaw) * 0.35, 0.05, Mth.cos(yaw) * 0.75 + Mth.sin(yaw) * 0.35);
            var d = eye.subtract(at);
            if (t % 2 == 0) AutoShot.run(String.format(Locale.ROOT, "tp @s %.3f %.3f %.3f %.2f %.2f", at.x, at.y - 1.62, at.z, Math.toDegrees(Math.atan2(-d.x, d.z)), Math.toDegrees(-Math.atan2(d.y, Math.hypot(d.x, d.z)))));
            if (t > 240 && t % 10 == 0) shot(mc, "line_" + String.format(Locale.ROOT, "%04d", t) + "_" + n + "_" + cook.getVendorState());
            return;
        }
        net.minecraft.world.entity.LivingEntity who = cook;
        String as = "cook";
        int k = t - 220;
        java.util.function.Function<String, net.minecraft.world.entity.LivingEntity> of = n -> all.stream().filter(e -> net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath().equals(n)).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(cook))).orElse(cook);
        if (k < 420) who = of.apply(as = FOLK[Math.floorMod(k, 420) / 60]);
        else if (k >= 900 && k < 1300) {
            var c = all.stream().filter(e -> e instanceof com.groid.papon.entity.npc.TacoCustomerEntity q && q.getCustomerState().ordinal() != 0 && q.getCustomerState().ordinal() != 6)
                    .max(java.util.Comparator.comparingInt(e -> ((com.groid.papon.entity.npc.TacoCustomerEntity) e).getCustomerState().ordinal())).orElse(cook);
            who = c;
            as = c == cook ? "cook" : "served_" + net.minecraft.world.entity.EntityType.getKey(c.getType()).getPath() + "_" + ((com.groid.papon.entity.npc.TacoCustomerEntity) c).getCustomerState();
        } else if (k >= 1450) who = of.apply(as = FOLK[Math.floorMod(k / 40, 7)]);
        if (t % 4 == 0) {
            float yaw = who.yBodyRot * Mth.DEG_TO_RAD;
            boolean him = who == cook, small = as.equals("gerbin"), big = as.contains("edp") || as.contains("chugs");
            double far = him ? 3.6 : small ? 1.2 : big ? 1.7 : 1.2, side = him ? 0.9 : big ? 1.7 : small ? 0.6 : 0.95;
            var eye = who.getEyePosition().add(0, him ? 0.1 : -0.1, 0);
            var at = eye.add(-Mth.sin(yaw) * far + Mth.cos(yaw) * side, 0.12, Mth.cos(yaw) * far + Mth.sin(yaw) * side);
            var d = eye.subtract(at);
            AutoShot.run(String.format(Locale.ROOT, "tp @s %.3f %.3f %.3f %.2f %.2f", at.x, at.y - 1.62, at.z, Math.toDegrees(Math.atan2(-d.x, d.z)), Math.toDegrees(-Math.atan2(d.y, Math.hypot(d.x, d.z)))));
        }
        if (k % 60 > 8 && t % 9 == 0) shot(mc, "line_" + String.format(Locale.ROOT, "%04d", t) + "_" + as + "_" + cook.getVendorState());
    }

    // ------------------------------------------------------------------ one move at a time

    private static int turn = -1, turnAt;
    private static net.minecraft.world.entity.decoration.ArmorStand outside;
    private static Vec3 look;

    private static void whole(Pair w) {
        Fight f = Fight.of(w.b);
        if (f != null) f.whole(w.p);
        w.p.clearFire();
        w.p.removeAllEffects();
    }

    private static void strike(Pair w, double share) {
        for (int i = 0; i < 40 && !w.b.turning(); i++) {
            w.b.drop((float) (w.b.getMaxHealth() * share) + 0.5F);
            if (w.b.getBossState() != BossState.IDLE) w.b.setBossState(BossState.IDLE);
            w.b.hurt(w.b.damageSources().playerAttack(w.p), 1000F);
        }
    }

    private static void blow(Pair w, float much) {
        w.p.invulnerableTime = 0;
        w.p.hurt(ModDamage.of(w.p.serverLevel(), ModDamage.TRUE_HIT, w.b, w.b), much);
    }

    private static boolean up(Pair w) { return w.p.isAlive() && w.p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL; }

    private static void edge(Minecraft mc, int t) {
        if (t == 90) AutoShot.run("gamemode spectator", "tp @s " + PLOT + " 200 6000");
        if (t == 130) AutoShot.run("execute positioned " + PLOT + " 0 6000 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0", "effect clear @s", "gamemode survival");
        if (t == 150 || t == 290) AutoShot.run("execute at @s positioned ~ ~ ~5 rotated 180 0 run papon boss");
        if (t == 160 || t == 300) there(mc, w -> {
            w.b.force(BossState.IDLE);
            Fight.of(w.b).whole(w.p);
        });
        // a breath from death, on fire and poisoned, as the blow lands that breaks phase one
        if (t == 180) there(mc, w -> {
            w.b.force(BossState.IDLE);
            strike(w, 0.75);
            w.p.setHealth(1.5F);
            w.p.setSecondsOnFire(20);
            w.p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 400, 3));
            blow(w, 400);
            check("a blow as he turns does not take you", w.b.turning() && up(w), w.b.turning(), w.p.getHealth(), w.p.gameMode.getGameModeForPlayer());
        });
        if (t == 196) there(mc, w -> check("whole for the scene", w.b.getBossState().story() && up(w) && w.p.getHealth() > w.p.getMaxHealth() - 0.5F && !w.p.isOnFire() && w.p.getActiveEffects().isEmpty(), w.b.getBossState(), w.p.getHealth(), w.p.isOnFire(), w.p.getActiveEffects().size()));
        if (t == 200) there(mc, w -> {
            blow(w, 400);
            w.p.setHealth(0.1F);
            w.p.die(w.p.damageSources().generic());
            check("not in a scene either", up(w), w.p.getHealth());
            Fight.of(w.b).whole(w.p);
            w.b.force(BossState.IDLE);
        });
        if (t == 206) there(mc, w -> {
            float was = w.p.getHealth();
            blow(w, 10);
            check("a moment to look after it", w.p.getHealth() >= was, was - w.p.getHealth());
        });
        // an operator's /kill in the middle of a scene: dead, and no spectator afterwards
        if (t == 210) there(mc, w -> w.b.force(BossState.P2_TALK));
        if (t == 220) AutoShot.run("kill @s");
        if (t == 228) there(mc, w -> w.b.discard());
        if (t == 232) {
            check("really dead", mc.player.isDeadOrDying());
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (t == 250) there0(mc, p -> check("back in the world as themselves", p.isAlive() && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && Fight.of(p) == null && !p.getPersistentData().contains("PaponOut"), p.gameMode.getGameModeForPlayer()));
        if (t == 252) AutoShot.run("kill @e[type=papon:papon_boss]", "tp @s " + PLOT + " 200 6000", "effect give @s slow_falling 5 0 true");
        if (t == 262) AutoShot.run("execute positioned " + PLOT + " 0 6000 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0");
        // everybody down, and he breaks in the same moment: the scene, and they are back after it
        if (t == 320) there(mc, w -> {
            PaponMod.LOG.info("[even] {} at {}", w.b.getBossState(), w.b.getHealth());
            w.b.force(BossState.IDLE);
            w.b.drop(w.b.getMaxHealth() * 0.75F + 0.05F);
            kill(w);
            for (int i = 0; i < 40 && !w.b.turning(); i++) {
                if (w.b.getBossState() != BossState.IDLE) w.b.setBossState(BossState.IDLE);
                w.b.hurt(w.b.damageSources().generic(), 1000F);
            }
            w.p.die(w.p.damageSources().generic());
            check("down as he turns", w.p.isSpectator() && w.b.turning(), w.p.gameMode.getGameModeForPlayer(), w.b.getHealth());
        });
        if (t == 340) there(mc, w -> check("the scene, not the phase over again", w.b.getBossState().story(), w.b.getBossState()));
        if (t == 350) there(mc, w -> w.b.force(BossState.IDLE));
        if (t == 356) there(mc, w -> check("on their feet after it", up(w) && w.p.getHealth() > 39 && w.b.getBossState() != BossState.REMATCH, w.p.gameMode.getGameModeForPlayer(), w.p.getHealth(), w.b.getBossState()));
        // the dead's bowl
        if (t == 370) there(mc, w -> {
            w.b.solo = BossState.IDLE;
            w.b.force(BossState.IDLE);
            sand = w.b.devPhaseTwo(w.p.serverLevel());
        });
        if (t == 430) there(mc, w -> w.b.devPhaseThree());
        if (t == 445) there(mc, w -> sand = w.b.devPhaseFour(2));
        if (t == 500) there(mc, w -> does(w, "P4_VIVA"));
        if (t == 790) there(mc, w -> {
            var it = w.p.serverLevel().getEntitiesOfClass(com.groid.papon.boss.VivaEntity.class, w.p.getBoundingBox().inflate(120)).stream().findFirst().orElse(null);
            Vec3 at = w.b.wayIn(w.p);
            check("back in on its back, over the acid", it != null && it.carries(at, it.time(0)) && at.y - it.getY() > com.groid.papon.boss.VivaEntity.acid(it.time(0)), w.b.getBossState(), at);
            partner(w.b, true);
            kill(w);
        });
        if (t == 800) there(mc, w -> {
            check("out over it", w.p.isSpectator());
            partner(w.b, false);
            w.b.allDown();
        });
        if (t == 920) there(mc, w -> {
            check("he starts the phase over, and the serpent is gone", up(w) && w.p.serverLevel().getEntitiesOfClass(com.groid.papon.boss.VivaEntity.class, w.p.getBoundingBox().inflate(120)).isEmpty(), w.b.getBossState(), w.p.gameMode.getGameModeForPlayer());
            w.b.force(BossState.IDLE);
        });
        // he falls with one of them at the far end of it
        if (t == 940) there(mc, w -> {
            w.b.setPos(sand.x - 48, sand.y + 0.1, sand.z);
            w.p.connection.teleport(sand.x + 48, sand.y + 0.1, sand.z, 90, 0);
        });
        if (t == 975) there(mc, w -> {
            double far = w.p.distanceTo(w.b);
            w.p.setHealth(1.5F);
            w.b.solo = BossState.IDLE;
            w.b.devPhaseFour(3);
            for (int i = 0; i < 40 && !w.b.getBossState().theEnd(); i++) {
                w.b.setBossState(BossState.IDLE);
                w.b.drop(0.4F);
                w.b.hurt(w.b.damageSources().playerAttack(w.p), 1000F);
            }
            blow(w, 400);
            check("he falls, and whoever was far off has a part in it", w.b.getBossState().theEnd() && up(w) && w.b.devWitnesses().contains(w.p), w.b.getBossState(), far, w.p.getHealth());
        });
        if (t == 985) there(mc, w -> {
            w.p.setHealth(0.1F);
            w.p.die(w.p.damageSources().generic());
            check("nobody dies in the end of it", up(w), w.p.getHealth());
            w.b.discard();
        });
        if (t == 1000) {
            PaponMod.LOG.info("[even] {} wrong", bad);
            mc.stop();
        }
    }

    private static void moves(Minecraft mc, int t) {
        if (t == 90) AutoShot.run("gamemode spectator", "tp @s " + PLOT + " 200 6000");
        if (t == 130) AutoShot.run("execute positioned " + PLOT + " 0 6000 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0", "effect clear @s", "gamemode survival");
        if (t == 140) AutoShot.run("execute at @s run fill ~-16 ~ ~-16 ~16 ~9 ~20 air", "execute at @s run fill ~-16 ~-1 ~-16 ~16 ~-1 ~20 grass_block");
        if (t == 150) AutoShot.run("execute at @s positioned ~ ~ ~5 rotated 180 0 run papon boss");
        PaponBossEntity b = him(mc);
        if (t < 170 || b == null) return;
        // (again until he is: it was once missed, and he fought the whole of the film)
        if (t % 10 == 0 && (TWO ? sand == null : t < 180)) there(mc, w -> {
            if (TWO && sand != null) return;
            w.b.solo = BossState.IDLE;
            w.b.force(BossState.IDLE);
            if (TWO) sand = w.b.devPhaseTwo(w.p.serverLevel());
        });
        gold(mc, t);
        if (TWO && (t < READY || sand == null)) return;
        if (t % 20 == 0) AutoShot.run("kill @e[type=groidcinematics:wisp]", "kill @e[type=villager]", "kill @e[type=cat]", "effect clear @s");
        if (t < 200) return;
        String[] names = ARG[1].split(",");
        int every = ARG.length > 2 ? Integer.parseInt(ARG[2]) : 4;
        if (turn >= names.length * 2) return;
        if (turn < 0 || t >= turnAt) {
            if (++turn >= names.length * 2) {
                mc.setCameraEntity(mc.player);
                mc.stop();
                turnAt = Integer.MAX_VALUE;
                return;
            }
            int len = names[turn / 2].startsWith("G_") ? names[turn / 2].equals("G_pieces") ? 320 : 170 : switch (names[turn / 2]) { case "P4_TRIO" -> 170; case "P4_LOSA" -> 640; case "P4_ALZA" -> 1000; case "P4_TANGO" -> 720; case "P4_ECLIPSE" -> 660; case "P4_VIVA" -> 920; case "P4_CASTILLO" -> 640; case "P4_CEMPASUCHIL" -> 500; case "P4_PISTA" -> 320; case "P4_BESO" -> 560; case "P4_GIGANTE" -> 620; case "P4_SOLES" -> 800; case "P4_ULTIMA" -> 510; case "P4_PELOTA" -> 420; case "TROMPO", "SURF" -> 300; case "VANAZO" -> 150; case "ORDEN", "SALSAS" -> 190; case "CORRIDA" -> 420; case "P3_PIEDRA", "P3_PINATA_SWING" -> 270; case "P3_MACHETE", "P3_NOPAL", "P3_COMBO" -> 130; case "MOLCAJETE" -> 210; case "LLUVIA_SAL", "BANDERILLAS", "REMOLINO", "P2_GRAVITY", "P2_MASHER" -> 175; default -> THREE ? 200 : 110; };
            turnAt = t + len;
            since = t;
            there(mc, w -> {
                w.b.solo = BossState.IDLE;
                w.b.force(BossState.IDLE);
                stand(w, names[turn / 2], 4.5);
                whole(w);
            });
        }
        int k = t - since;
        String name = names[turn / 2];
        if (k == 12) there(mc, w -> does(w, name));
        mc.options.hideGui = true;
        LocalPlayer me = mc.player;
        if (hp > 0 && me.getHealth() < hp - 0.05F) PaponMod.LOG.info("[moves] {} {}: -{} ({} left)", b.getBossState(), b.ticksInState(), String.format(Locale.ROOT, "%.1f", hp - me.getHealth()), String.format(Locale.ROOT, "%.1f", me.getHealth()));
        hp = me.getHealth();
        if (hp < 34) there(mc, FightBot::whole);
        var spit = mc.level.getEntitiesOfClass(com.groid.papon.boss.TrompoEntity.class, me.getBoundingBox().inflate(30)).stream().findFirst().orElse(null);
        // from outside: a blow on the knife as it glints, and then it is broken
        boolean at0 = turn % 2 == 1 && k > 100 && spit != null && spit.stands() && spit.isAlive();
        if (at0 && k == 101) there(mc, w -> w.p.connection.teleport(PLOT + 0.5, w.p.getY(), 6000.5 - 0.4, 0, 8));
        if (at0 && k > 110 && (k < 200 ? spit.cut() == 6 && k > 112 : k % 11 == 0)) {
            mc.gameMode.attack(me, spit);
            me.swing(InteractionHand.MAIN_HAND);
            PaponMod.LOG.info("[moves] a blow on the spit, {} ticks before its cut; {} of it left", spit.cut(), spit.left());
        }
        if (name.equals("P4_ALZA") || name.equals("P4_TANGO")) {
            // three more of them, who only exist here: one dances well, one badly, one leaves in the middle of it
            if (k == 6) there(mc, w -> company(w));
            if (b.getBossState() == BossState.P4_TANGO) {
                com.groid.papon.client.QteClient.devPress();
                int q = b.ticksInState();
                if (q == 200) there(mc, w -> COMPANY.get(2).discard());
                if (q == 300) there(mc, w -> { for (int i = 0; i < 2; i++) w.b.qteResult(COMPANY.get(i), 7, i == 0, i == 0 ? 90 : 20); });
                if (q == 100) there(mc, w -> PaponMod.LOG.info("[moves] {} of them dancing, {} of the four up there", w.b.devDancers(), COMPANY.stream().filter(p -> p.getY() > w.b.getY() - 1).count() + 1));
            }
            if (b.getBossState() != was) PaponMod.LOG.info("[moves] {} after {} (together {})", was = b.getBossState(), k, String.format(Locale.ROOT, "%.2f", b.qteMeterValue()));
        }
        var up = name.equals("P4_LOSA") || name.equals("P4_ALZA") ? mc.level.getEntitiesOfClass(com.groid.papon.boss.LosaEntity.class, me.getBoundingBox().inflate(120)).stream().findFirst().orElse(null) : null;
        if (up != null && !up.calmed() && me.onGround() && up.carries(me)) {
            // (it keeps to the half that stays, as anybody would)
            float[] now = com.groid.papon.boss.LosaEntity.coming(up.time(0));
            Vec3 to = up.position().add(now[0] == 2 ? up.forward().scale(4) : up.right().scale(-now[0] * 3.5)).subtract(me.position()).multiply(1, 0, 1);
            if (to.length() > 1) me.setDeltaMovement(me.getDeltaMovement().add(to.normalize().scale(0.098)));
        }
        boolean wide = name.equals("P4_CASTILLO") || name.equals("P4_CEMPASUCHIL") || name.equals("P4_PISTA") || name.equals("P4_BESO");
        if (name.equals("P4_ECLIPSE") || name.equals("P4_VIVA") || wide) {
            // (the eclipse: out in the open for the first breath, to see it taken; behind a hand from then on)
            if (k < 14 || name.equals("P4_ECLIPSE") && k < 206 || !arena(mc, me)) keys(mc, 0, 0, false, false);
        }
        var giant = name.startsWith("G_") || name.equals("P4_LOSA") || name.equals("P4_ALZA") || name.equals("P4_ECLIPSE") ? mc.level.getEntitiesOfClass(com.groid.papon.boss.SpiritGiantEntity.class, me.getBoundingBox().inflate(120)).stream().findFirst().orElse(null) : null;
        if (!(name.equals("P4_VIVA") && k > 160)) face(me, up != null && k < 460 ? b.position().add(0, 1.3, 0) : giant != null ? (giant.loose() ? giant.piece(0) : giant.base().add(0, 9, 0)) : at0 ? spit.position().add(0, 1.5, 0) : b.position().add(0, 1.3, 0), 25);
        if (Cinematic.isActive()) {
            // (his grab has a camera of its own)
        } else if (turn % 2 == 0 || name.equals("P4_VIVA") && k > 160) {
            // (the serpent: from behind it the second time. Looked through somebody else's eyes it cannot walk)
            mc.setCameraEntity(me);
            mc.options.setCameraType(turn % 2 == 0 ? net.minecraft.client.CameraType.FIRST_PERSON : net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        }
        else {
            // from his side of it, a little up: the two of them and what is between
            if (outside == null) outside = new net.minecraft.world.entity.decoration.ArmorStand(mc.level, 0, 0, 0);
            look = new Vec3(ox(), k < 14 || look == null ? b.getY() : look.y, oz() + 2);
            Vec3 at = TWO ? look.add(-17, 11, 3) : look.add(-7.5, 3.6, 0.5);
            var g = giant;
            if (g != null) {
                // El Gigante's: the whole of it, from off to one side
                look = g.loose() ? g.piece(0).add(0, -2, 0) : g.base().add(g.forward().scale(9)).add(0, 11, 0);
                at = look.add(g.forward().scale(g.loose() ? 14 : 30)).add(g.right().scale(g.loose() ? 12 : 17)).add(0, g.loose() ? 7 : 4, 0);
                if (up != null) {
                    look = g.base().add(g.forward().scale(11)).add(0, 22, 0);
                    at = look.add(g.forward().scale(26)).add(g.right().scale(32)).add(0, 14, 0);
                }
            }
            Vec3 d = look.add(0, 1.0, 0).subtract(at.add(0, outside.getEyeHeight(), 0));
            outside.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F, (float) -(Mth.atan2(d.y, Math.hypot(d.x, d.z)) * Mth.RAD_TO_DEG));
            outside.yHeadRot = outside.yHeadRotO = outside.yBodyRot = outside.yBodyRotO = outside.getYRot();
            if (name.equals("P4_VIVA") || name.equals("P4_ECLIPSE")) {
                Vec3 mid = new Vec3(me.getX(), b.getY() * 0 + me.getY() + 8, me.getZ());
                outside.moveTo(mid.x + 26, mid.y + 12, mid.z + 38, 145, name.equals("P4_VIVA") ? 22 : -12);
                outside.yHeadRot = outside.yHeadRotO = outside.yBodyRot = outside.yBodyRotO = 145;
            }
            if (wide) {
                outside.moveTo(sand.x + 24, floorY(b) + 17, sand.z + 34, 145, 18);
                outside.yHeadRot = outside.yHeadRotO = outside.yBodyRot = outside.yBodyRotO = 145;
            }
            mc.setCameraEntity(outside);
        }
        if (k % 40 == 0) PaponMod.LOG.info("[moves] {} at {}: {} fps", name, k, mc.getFps());
        double off = sand == null ? 0 : me.getY() - sand.y;
        if (off > 2.5 && k % 8 == 0) PaponMod.LOG.info("[moves] {} {}: {} off the floor", b.getBossState(), b.ticksInState(), String.format(Locale.ROOT, "%.1f", off));
        if (k >= 12 && (k - 12) % every == 0) shot(mc, "mv_" + name + (turn % 2 == 0 ? "_you_" : "_out_") + String.format(Locale.ROOT, "%03d", k - 12) + "_" + b.getBossState() + "_" + b.ticksInState());
    }

    // ------------------------------------------------------------------ can it be dodged

    private static final double[] FROM = {3.2, 4.5, 6, 8};
    private static float lost;
    private static int struck, reps;
    private static String blows = "";
    /** What it did in the last second (what was it doing when that hit it). */
    private static final java.util.ArrayDeque<String> TRAIL = new java.util.ArrayDeque<>();
    /** How long it takes somebody to see a thing and move (0.25 s). */
    private static final int REACT = 5;

    /**
     * One move over and over ({@code -Pautoshot=drill:SWIPE,LEAP[:times]}) at somebody who knows it and does the right thing a quarter of a second after it starts, from four distances: what still lands
     * cannot be got away from on foot (the pack has no roll).
     */
    /** {@code -Pautoshot=qte[:0/1,2/2,..]}: kind/phase: he has you, for each of the grab's little games: played well, then not at all; what came of it, and pictures of it. */
    private static void games(Minecraft mc, int t) {
        if (t == 90) AutoShot.run("gamemode spectator", "tp @s " + PLOT + " 200 6000");
        if (t == 130) AutoShot.run("execute positioned " + PLOT + " 0 6000 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0", "effect clear @s", "gamemode survival");
        if (t == 150) AutoShot.run("execute at @s positioned ~ ~ ~5 rotated 180 0 run papon boss");
        PaponBossEntity b = him(mc);
        if (t < 170 || b == null) return;
        if (t == 170) there(mc, w -> {
            w.b.solo = BossState.IDLE;
            w.b.force(BossState.IDLE);
            sand = w.b.devPhaseTwo(w.p.serverLevel());
        });
        if (t < 290 || sand == null) return;
        String[] kinds = ARG.length > 1 ? ARG[1].split(",") : new String[]{"0/1", "1/1", "3/1", "2/2", "0/2", "3/2", "3/3"};
        int k = t - since;
        BossState s = b.getBossState();
        if (turn < 0 || k > 60 && s == BossState.IDLE || k > 420) {
            if (++turn >= kinds.length * 2) {
                mc.stop();
                turnAt = turn = 9999;
                return;
            }
            since = t;
            dropped = false;
            String kind = kinds[turn / 2];
            there(mc, w -> {
                w.b.force(BossState.IDLE);
                w.b.moveTo(ox(), floor(w) + 0.1, oz() + 3, 180, 0);
                w.p.connection.teleport(ox(), floor(w) + 0.1, oz(), 0, 8);
                whole(w);
            });
            before = b.getHealth();
            PaponMod.LOG.info("[qte] kind {}, {}", kind, turn % 2 == 0 ? "played" : "left alone");
            return;
        }
        int kind = kinds[turn / 2].charAt(0) - '0', phase = kinds[turn / 2].charAt(2) - '0';
        if (k == 10) there(mc, w -> {
            whole(w);
            w.b.devQte(w.p.serverLevel(), w.p, kind, phase);
        });
        if (k == 9) before = b.getHealth();
        mc.options.hideGui = false;
        if (s == BossState.QTE_HOLD) {
            if (turn % 2 == 0) com.groid.papon.client.QteClient.devPress();
            if (b.ticksInState() % 8 == 4) shot(mc, "qte" + kind + phase + (turn % 2 == 0 ? "_won_" : "_lost_") + String.format(Locale.ROOT, "%03d", b.ticksInState()));
        }
        if ((s == BossState.QTE_BROKEN || s == BossState.QTE_FAIL) && !dropped && b.ticksInState() == 30) {
            dropped = true;
            shot(mc, "qte" + kind + phase + (turn % 2 == 0 ? "_won_" : "_lost_") + "end");
            boolean won = s == BossState.QTE_BROKEN;
            PaponMod.LOG.info("[qte] {} kind {} {}: after {} ticks; you {} of 40, him -{}%", won == (turn % 2 == 0) ? "PASS" : "FAIL", kinds[turn / 2], won ? "won" : "lost", k - 10 - 30, String.format(Locale.ROOT, "%.1f", mc.player.getHealth()),
                    String.format(Locale.ROOT, "%.1f", (before - b.getHealth()) / b.getMaxHealth() * 100));
        }
    }

    private static void drill(Minecraft mc, int t) {
        if (t == 90) AutoShot.run("gamemode spectator", "tp @s " + PLOT + " 200 6000");
        if (t == 130) AutoShot.run("execute positioned " + PLOT + " 0 6000 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0", "effect clear @s", "gamemode survival");
        if (t == 140) AutoShot.run("execute at @s run fill ~-16 ~ ~-16 ~16 ~9 ~20 air", "execute at @s run fill ~-16 ~-1 ~-16 ~16 ~-1 ~20 grass_block");
        if (t == 150) AutoShot.run("execute at @s positioned ~ ~ ~5 rotated 180 0 run papon boss");
        PaponBossEntity b = him(mc);
        if (t < 170 || b == null) return;
        // (again until he is: it was once missed, and he fought the whole of the film)
        if (t % 10 == 0 && (TWO ? sand == null : t < 180)) there(mc, w -> {
            if (TWO && sand != null) return;
            w.b.solo = BossState.IDLE;
            w.b.force(BossState.IDLE);
            if (TWO) sand = w.b.devPhaseTwo(w.p.serverLevel());
        });
        // (no arena, nothing measured is worth anything: he would be walking on the sky)
        if (TWO && sand != null && sand.y < 100) {
            PaponMod.LOG.error("[drill] no coliseum over this plot: stopped");
            mc.stop();
            return;
        }
        gold(mc, t);
        if (TWO && (t < READY || sand == null)) return;
        if (t % 40 == 0) AutoShot.run("kill @e[type=groidcinematics:wisp]", "kill @e[type=villager]");
        clear(mc);
        if (t < 190) return;
        String[] names = ARG[1].split(",");
        int times = ARG.length > 2 ? Integer.parseInt(ARG[2]) : 8, k = t - since;
        LocalPlayer me = mc.player;
        BossState s = b.getBossState();
        if (turn < 0 || k > 24 && s == BossState.IDLE && b.ticksInState() > 14 && !(TWO && loose(mc)) || k > (FOUR ? 900 : 420)) {
            if (turn >= 0) {
                if (lost > 0) struck++;
                if (++reps >= times) {
                    PaponMod.LOG.info("[drill] {} hit {} of {}:{}", String.format("%-14s", names[turn]), struck, times, blows);
                    turn++;
                    reps = struck = 0;
                    blows = "";
                }
            } else turn = 0;
            lost = 0;
            since = t;
            if (turn >= names.length) {
                keys(mc, 0, 0, false, false);
                mc.stop();
                turn = names.length - 1;
                return;
            }
            double from = names[turn].equals("GUARD") ? 2.4 + 0.3 * (reps % 4) : FROM[reps % FROM.length];
            there(mc, w -> {
                w.b.solo = BossState.IDLE;
                w.b.force(BossState.IDLE);
                stand(w, names[turn], from);
                whole(w);
            });
            hp = 0;
            keys(mc, 0, 0, false, false);
            return;
        }
        if (k == 10) {
            String it = names[turn];
            there(mc, w -> does(w, it));
        }
        // (once: he does it again as long as it is the only one he has)
        if (k == 20) there(mc, w -> w.b.solo = BossState.IDLE);
        if (k < 10) return;
        if (hp > 0 && me.getHealth() < hp - 0.5F && me.getHealth() > hp - 1.5F) PaponMod.LOG.info("[drill] (a prick:{})", by(mc, me));
        if (hp > 0 && me.getHealth() < hp - 1.5F) {
            lost += hp - me.getHealth();
            blows += String.format(Locale.ROOT, " %.1f@%s%d(%.1f)", hp - me.getHealth(), s == named(names[turn]) ? "" : s.name() + ":", b.ticksInState(), FROM[reps % FROM.length]);
        }
        TRAIL.addLast(String.format(Locale.ROOT, "%d:%.1f,%.1f%s%s%s%s", b.ticksInState(), me.getX() - ox(), me.getZ() - oz(), mc.options.keyUp.isDown() ? "^" : "", mc.options.keyJump.isDown() ? "J" : "", me.isCrouching() ? "D" : "", me.onGround() ? "" : "~"));
        if (TRAIL.size() > 22) TRAIL.removeFirst();
        if (hp > 0 && me.getHealth() < hp - 1.5F) PaponMod.LOG.info("[trail] {} -{}{} marks {}: {}", s, String.format(Locale.ROOT, "%.1f", hp - me.getHealth()), by(mc, me), ArenaBot.seen == null ? "-" : ArenaBot.seen.marks().stream().map(m -> String.format(Locale.ROOT, "(%.1f,%.1f r%.1f in%.0f)", m[0] - ox(), m[1] - oz(), m[2], m[3])).limit(5).toList(), String.join(" ", TRAIL));
        hp = me.getHealth();
        if (hp < 20) there(mc, FightBot::whole);
        face(me, b.position().add(0, 1.2, 0), 25);
        double d = Math.sqrt(Mth.square(b.getX() - me.getX()) + Mth.square(b.getZ() - me.getZ()));
        if (s != was) {
            was = s;
            dodgeWay = me.getRandom().nextBoolean() ? 1 : -1;
        }
        sure = true;
        if (s == BossState.RIPOSTE && (b.ticksInState() == 5 || b.ticksInState() == 12)) PaponMod.LOG.info("[drill] counter {} at {}", b.ticksInState(), String.format(Locale.ROOT, "%.1f", d));
        // (his guard comes up in the middle of your own swings: the first of them always goes into it)
        if (names[turn].equals("GUARD") && s == BossState.GUARD && b.ticksInState() == 2 && d < 3.6) {
            mc.gameMode.attack(me, b);
            me.swing(InteractionHand.MAIN_HAND);
        }
        if (!(TWO && arena(mc, me)) && !knows(mc, me, b, s, d)) keys(mc, 0, 0, false, false);
    }

    /** A ring on its way over the floor, about to be at {@code d} from him: jump. */
    private static boolean ringNear(Minecraft mc, PaponBossEntity b, double d) {
        var srv = mc.getSingleplayerServer();
        var him = srv == null || srv.getLevel(b.level().dimension()) == null ? null : srv.getLevel(b.level().dimension()).getEntity(b.getId());
        if (!(him instanceof PaponBossEntity h)) return false;
        for (double[] r : h.devRings()) if (d - r[2] > -0.5 && d - r[2] < 3 * r[3] + 0.8) return true;
        return false;
    }

    private static double floorY(PaponBossEntity b) { return b.fieldFloor(); }

    private static final java.util.List<net.minecraft.world.entity.Entity> LEFT = new java.util.ArrayList<>();
    private static final java.util.List<ServerPlayer> COMPANY = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static void company(Pair w) {
        for (ServerPlayer p : COMPANY) p.discard();
        COMPANY.clear();
        for (int i = 0; i < 3; i++) {
            ServerPlayer p = new net.minecraftforge.common.util.FakePlayer(w.p.serverLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Bailador" + (i + 1)));
            p.moveTo(w.p.getX() + 4 * (i - 1), floor(w) + 0.1, w.p.getZ() + 14 * (i + 1), 0, 0);
            w.p.connection.send(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(java.util.List.of(p)));
            w.p.serverLevel().addNewPlayer(p);
            COMPANY.add(p);
        }
    }

    /** Any screen (somebody pressed something in the window, a mod's own) holds the keys: it stood still and everything hit it. */
    private static void clear(Minecraft mc) {
        if (mc.screen == null || mc.screen instanceof com.groid.papon.client.QteScreen) return;
        PaponMod.LOG.info("[drill] closed {}", mc.screen.getClass().getName());
        mc.setScreen(null);
    }

    private static double floor(Pair w) { return sand == null ? w.p.getY() : sand.y; }

    private static boolean loose(Minecraft mc) { return ArenaBot.seen != null && ArenaBot.seen.loose(); }

    /** Inside the serpent (boss/Viva): to its tail, and up its back; over what runs down it, against its rolling. */
    private static boolean climbs(Minecraft mc, LocalPlayer me) {
        for (com.groid.papon.boss.VivaEntity e : mc.level.getEntitiesOfClass(com.groid.papon.boss.VivaEntity.class, me.getBoundingBox().inflate(80))) {
            float t = e.time(0);
            if (t < com.groid.papon.boss.VivaEntity.ROAD) return false;
            // (PAPON_STILL=1: whoever will not climb)
            if (System.getenv("PAPON_STILL") != null) return true;
            double[] o = e.on(me.getX(), me.getZ());
            boolean on = e.carries(me.position(), t) || me.getY() > e.getY() + 0.12 && Math.abs(o[1]) < 4;
            Vec3 to = e.at(on ? o[0] + 5 : 1.5, 200);
            if (on) to = to.subtract(new Vec3(to.x - e.getX(), 0, to.z - e.getZ()).normalize().scale(1.6 * com.groid.papon.boss.VivaEntity.roll(t)));
            boolean jump = false;
            for (int b : com.groid.papon.boss.VivaEntity.BUCKS) {
                double in = (com.groid.papon.boss.VivaEntity.LONG - com.groid.papon.boss.VivaEntity.RUNS * (t - b) - o[0]) / (com.groid.papon.boss.VivaEntity.RUNS + 0.28);
                if (on && t >= b && in > 1 && in < 5) jump = true;
            }
            Vec3 way = to.subtract(me.position()).multiply(1, 0, 1).normalize();
            me.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F);
            me.setXRot(14);
            mc.options.keyShift.setDown(false);
            go(mc, me, way, jump);
            return true;
        }
        return false;
    }

    /** Out of the way of whatever is loose on the sand. */
    private static boolean arena(Minecraft mc, LocalPlayer me) {
        there(mc, w -> ArenaBot.look(w.b));
        if (climbs(mc, me)) return true;
        // (one of the moon's teeth, within reach)
        for (BossProp q : mc.level.getEntitiesOfClass(BossProp.class, me.getBoundingBox().inflate(2.6))) if (q.kind() == BossProp.Kind.TOOTH && q.tickCount > BossProp.TOOTH_FALLS + 3 && q.getDeltaMovement().y < 0.5 && me.getAttackStrengthScale(0) > 0.9F) {
            face(me, q.position().add(0, 1.5, 0), 180);
            mc.gameMode.attack(me, q);
            me.swing(InteractionHand.MAIN_HAND);
            break;
        }
        boolean[] jump = {false};
        Vec3 ball = ArenaBot.seen == null ? null : ArenaBot.seen.ball();
        if (ball != null && ball.distanceTo(me.getEyePosition()) < (sure ? 4.6 : 4.2) && !me.swinging && !misses) {
            face(me, ball, 180);
            me.swing(InteractionHand.MAIN_HAND);
        }
        Vec3 way = ArenaBot.way(mc, me, jump);
        // (it stands to the ball and keeps its eyes on it: whoever turns to run has hit nothing)
        if (ball != null && !misses && ball.distanceTo(me.getEyePosition()) < 14) {
            face(me, ball, 180);
            keys(mc, 0, 0, jump[0], false);
            return true;
        }
        // (nothing of it is coming here: then it is him)
        boolean duck = ArenaBot.duck(me.position()) && !jump[0];
        mc.options.keyShift.setDown(duck);
        if ((way == null || way.equals(Vec3.ZERO)) && !jump[0] && !duck) return false;
        // (it turns and runs, as anybody would: backing off is slower)
        if (way != null && way.lengthSqr() > 1e-4) me.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F);
        go(mc, me, way == null ? Vec3.ZERO : way, jump[0]);
        return true;
    }

    /** ({@code -Dpapon.bot.noball=true}: it lets the ball go by, and only gets out of its way.) */
    private static final boolean misses = Boolean.getBoolean("papon.bot.noball");
    /** (The drill: it misses nothing.) */
    private static boolean sure;

    // ------------------------------------------------------------------ is all of it seen

    /** What is watched: how it is brought about, whether from the air, the scene it has to come to. */
    private record Watch(String name, String state, boolean fromTheAir, BossState last) {}

    private static final Watch[] WATCH = java.util.Arrays.stream(new Watch[]{
            new Watch("one", null, false, BossState.CHUG), new Watch("knockdown", "P2_KNEEL", true, BossState.P2_RESUME), new Watch("two", null, false, BossState.P2_RESUME),
            new Watch("god", "P3_KNOCKBACK", true, BossState.P3_DANCE), new Watch("three", null, false, BossState.P3_DANCE), new Watch("guardian", "P4_FALL", true, BossState.P4_GOODTIME),
            new Watch("four", null, false, BossState.P4_GOODTIME)}).filter(w -> ARG.length < 2 || List.of(ARG[1].split(",")).contains(w.name)).toArray(Watch[]::new);
    private static final Map<String, int[]> SEEN = new java.util.LinkedHashMap<>();
    private static boolean came;

    private static void views(Minecraft mc, int t) {
        // (at midnight: it is day where he is all the same)
        if (t == 130) AutoShot.run("time set 18000", "execute at @s rotated 0 0 run papon boss");
        PaponBossEntity b = him(mc);
        if (t < 140 || b == null) return;
        BossState s = b.getBossState();
        int k = t - since;
        if (step == 0) {
            if (!s.intro() && s != BossState.ROAR && s != BossState.WEAK) next(t);
            return;
        }
        if (step > WATCH.length) {
            if (k == 40) mc.stop();
            return;
        }
        Watch w = WATCH[step - 1];
        if (k == 10) there(mc, q -> {
            came = false;
            partner(q.b, w.fromTheAir);
            kill(q);
        });
        if (k == 50 && w.state != null) AutoShot.run("papon bossstate " + w.state);
        if (k < 14) return;
        boolean scene = s.cutscene() || s == BossState.CHUG || s == BossState.ROAR && b.ticksInState() < 30;
        came |= s == w.last;
        if (scene) {
            int[] n = SEEN.computeIfAbsent(w.name + " " + s, x -> new int[4]);
            n[0]++;
            if (Cinematic.isActive()) n[1]++;
            if (inPicture(mc, b)) n[2]++;
            if (mc.player.isSpectator()) n[3]++;
            if (n[0] % (w.state == null ? 14 : 34) == 6) shot(mc, "views_" + step + w.name + "_" + String.format(Locale.ROOT, "%04d", k) + "_" + s);
        } else if (came || k > 6000) {
            SEEN.forEach((a, n) -> PaponMod.LOG.info("[views] {}: {} ticks, camera on {}, he is in the picture {}, watched from the air {}", a, n[0], n[1], n[2], n[3]));
            SEEN.clear();
            check(w.name + ": the scene came, and it is over", came, s);
            there(mc, q -> {
                partner(q.b, false);
                PaponMod.LOG.info("[views] {} after it: {} at {} blocks from him", w.name, q.p.gameMode.getGameModeForPlayer(), String.format(Locale.ROOT, "%.1f", q.p.distanceTo(q.b)));
            });
            next(t);
        }
    }

    /** His face is on the screen, clear of the bars, and nothing in front of it. */
    private static boolean inPicture(Minecraft mc, PaponBossEntity b) {
        var cam = mc.gameRenderer.getMainCamera();
        var face = BossRenderer.facePos(b);
        var d = face.subtract(cam.getPosition());
        double ahead = d.dot(new net.minecraft.world.phys.Vec3(cam.getLookVector())), tall = Math.tan(Math.toRadians(Cinematic.isActive() ? Cinematic.fov() : mc.options.fov().get()) / 2);
        if (ahead < 0.2) return false;
        double x = d.dot(new net.minecraft.world.phys.Vec3(cam.getLeftVector())) / ahead / tall / mc.getWindow().getWidth() * mc.getWindow().getHeight(), y = d.dot(new net.minecraft.world.phys.Vec3(cam.getUpVector())) / ahead / tall;
        return Math.abs(x) < 1 && Math.abs(y) < 0.8 && mc.level.clip(new net.minecraft.world.level.ClipContext(cam.getPosition(), face, net.minecraft.world.level.ClipContext.Block.VISUAL,
                net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    // ------------------------------------------------------------------ somebody playing it

    /** One attack of his, over the whole run. */
    private static final class Tally {
        int times, hit;
        double hurt;
    }

    private static final Map<String, Tally> TALLY = new TreeMap<>();
    private static BossState was = BossState.IDLE, last = BossState.IDLE;
    private static int wasFor, start = -1, deaths, landed, close, open, dodgeAt = -1, dodgeWay = 1, strafe = 1;
    private static boolean counted;
    private static final List<String> LINE = new ArrayList<>();

    /** ({@code bot4:secs:skill:stage:party}) three more beside the test player, walking round, healed as they are hit: does he share himself out? */
    private static final boolean PARTY = BOT && ARG.length > 4;
    private static final Map<String, double[]> SHARE = new TreeMap<>();
    private static final Map<String, Integer> TURNS = new TreeMap<>();
    private static net.minecraft.world.entity.LivingEntity onto;
    private static int switches;

    private static void party(Minecraft mc, int k) {
        there(mc, w -> {
            if (COMPANY.isEmpty()) company(w);
            Fight f = Fight.of(w.b);
            for (int i = 0; i < COMPANY.size(); i++) {
                ServerPlayer p = COMPANY.get(i);
                double[] s = SHARE.computeIfAbsent(p.getGameProfile().getName(), q -> new double[3]);
                if (p.getHealth() < 39.5F) {
                    s[0]++;
                    s[1] += 40 - p.getHealth();
                    p.setHealth(40);
                    f.whole(p);
                }
                // (one near him, one further out, one far off)
                double a = k * 0.012 * (i % 2 == 0 ? 1 : -1) + i * 2.1, r = 8 + 9 * i;
                p.moveTo(sand.x + Math.cos(a) * r, floor(w) + 0.1, sand.z + Math.sin(a) * r, 0, 0);
                s[2] = f.had(p);
            }
            SHARE.computeIfAbsent("(you)", q -> new double[3])[2] = f.had(w.p);
            if (w.b.getTarget() != null && w.b.getTarget() != onto) {
                onto = w.b.getTarget();
                switches++;
                TURNS.merge(onto.getName().getString(), 1, Integer::sum);
            }
            if (k % 400 == 399) {
                StringBuilder o = new StringBuilder();
                SHARE.forEach((n, s) -> o.append(String.format(Locale.ROOT, "  %s %.1f s of him, hit %.0f times for %.0f;", n, s[2], s[0], s[1])));
                PaponMod.LOG.info("[party] {} s: {} switches {} standing {}{}", (k + 1) / 20, switches, TURNS, f.up(), o);
            }
        });
    }

    private static int lostFor;

    private static void bot(Minecraft mc, int t) {
        if (t == 110) AutoShot.run("give @s netherite_sword", "effect give @s saturation 100000 1 true");
        if (t == 130) AutoShot.run("execute at @s rotated 0 0 run papon boss");
        PaponBossEntity b = him(mc);
        LocalPlayer me = mc.player;
        if (t < 140 || b == null) {
            if (start > 0 && t > start + 40) {
                if (lostFor++ == 0) {
                    PaponMod.LOG.info("[bot] LOST him: you at {}, spectating {}, dead {}, camera {}", me.position(), me.isSpectator(), me.isDeadOrDying(), mc.gameRenderer.getMainCamera().getPosition());
                    for (var e : mc.level.entitiesForRendering()) if (e instanceof PaponBossEntity o) PaponMod.LOG.info("[bot] LOST but there: {} removed {} box {}", o, o.isRemoved(), o.getBoundingBox());
                    there(mc, w -> PaponMod.LOG.info("[bot] LOST server has him: {} in {}, {} from you", w.b, w.b.getBossState(), w.b.distanceTo(w.p)));
                }
                if (lostFor > 100) finish(mc, null, t);
            }
            return;
        }
        if (lostFor > 0) PaponMod.LOG.info("[bot] LOST him for {} ticks", lostFor);
        lostFor = 0;
        BossState s = b.getBossState();
        if (TWO && t == 170) there(mc, w -> {
            w.b.force(BossState.IDLE);
            sand = w.b.devPhaseTwo(w.p.serverLevel());
        });
        gold(mc, t);
        if (TWO && (t < READY || sand == null)) return;
        if (s.intro() || s == BossState.ROAR || s == BossState.WEAK || me.isSpectator() || s == BossState.REMATCH) {
            keys(mc, 0, 0, false, false);
            if (me.isSpectator() && hp > 0) {
                deaths++;
                PaponMod.LOG.info("[bot] down after {} s, he has {}% left", (t - start) / 20, Math.round(100 * b.getHealth() / b.getMaxHealth()));
            }
            hp = 0;
            return;
        }
        if (start < 0) {
            start = t;
            PaponMod.LOG.info("[bot] skill {}, {} s of it", SKILL, SECONDS);
        }
        if (PARTY) party(mc, t - start);
        // (his bar, as you see it)
        if (t == start + 60 || t == start + 1200 || t == start + 3000) {
            mc.options.hideGui = false;
            shot(mc, "bot_bar_" + (t - start));
        }
        if (hp <= 0) hp = me.getHealth();
        if (s != was) {
            if (was != BossState.IDLE) last = was;
            was = s;
            wasFor = 0;
            counted = false;
            if (s != BossState.IDLE) TALLY.computeIfAbsent(s.name(), k -> new Tally()).times++;
            dodgeAt = s == BossState.IDLE || SKILL == 0 ? -1 : t + 7;
            dodgeWay = me.getRandom().nextBoolean() ? 1 : -1;
        } else wasFor++;
        if (me.getHealth() < hp - 0.05F) {
            Tally y = TALLY.computeIfAbsent((s == BossState.IDLE ? last : s).name(), k -> new Tally());
            if (!counted) y.hit++;
            counted = true;
            y.hurt += hp - me.getHealth();
            PaponMod.LOG.info("[bot] {} {}: -{} ({} left)", s, b.ticksInState(), String.format(Locale.ROOT, "%.1f", hp - me.getHealth()), String.format(Locale.ROOT, "%.1f", me.getHealth()) + by(mc, me));
        }
        hp = me.getHealth();
        clear(mc);
        double d = Math.sqrt(Mth.square(b.getX() - me.getX()) + Mth.square(b.getZ() - me.getZ()));
        if (d < 3.4) close++;
        if (s == BossState.IDLE || s == BossState.WINDED || s == BossState.STAGGER || b.ticksInState() > over(s)) openings++;
        face(me, b.position().add(0, 1.2, 0), 25);
        if (d < 3.6 && me.getAttackStrengthScale(0) >= 1 && (SKILL < 2 || s != BossState.GUARD && s != BossState.RIPOSTE_WIND && s != BossState.RIPOSTE)) {
            double was0 = b.getHealth();
            mc.gameMode.attack(me, b);
            me.swing(InteractionHand.MAIN_HAND);
            landed++;
        }
        if (SKILL == 0) keys(mc, d > 2.4 ? 1 : 0, 0, false, d > 6);
        else if (SKILL >= 2 && (TWO && arena(mc, me) || knows(mc, me, b, s, d))) {
            // (what he is doing has its own answer)
        } else {
            boolean dodging = dodgeAt > 0 && t >= dodgeAt && t < dodgeAt + 22;
            if (t % 70 == 0) strafe = -strafe;
            if (dodging) keys(mc, d < 4 ? -1 : 0, dodgeWay, t == dodgeAt + 4, true);
            else keys(mc, d > 2.8 ? 1 : 0, d < 5 ? strafe : 0, me.horizontalCollision, d > 5);
        }
        if (FOUR ? s.theEnd() || s == BossState.DEATH : THREE ? s.phaseFour() : TWO ? s == BossState.P3_KNOCKBACK : b.isPhaseTwo() || s.cutscene()) finish(mc, b, t);
        else if (t - start > SECONDS * 20) finish(mc, b, t);
    }

    private static final List<BossState> HEARD = new ArrayList<>();
    private static int served;
    private static BossState told = BossState.IDLE;
    private static boolean sees;
    private static Vec3 chosen = Vec3.ZERO;

    /** What did it. */
    private static String by(Minecraft mc, LocalPlayer me) {
        var p = mc.getSingleplayerServer() == null ? null : mc.getSingleplayerServer().getPlayerList().getPlayer(me.getUUID());
        var by = p == null ? null : p.getLastDamageSource();
        return by == null ? "" : " by " + by.getMsgId() + (by.getDirectEntity() == null ? "" : "/" + by.getDirectEntity().getType().toShortString());
    }

    /** The tick of a move's last blow: after it he is open. */
    private static int over(BossState s) {
        return switch (s) {
            case SWIPE, SWIPE_OVERHEAD -> 21;
            case DASH_COMBO -> 44;
            case UPPERCUT -> 13;
            case COMAL_SLAM -> 20;
            case HAYMAKER -> 38;
            case DRUNK_FLURRY -> 51;
            case CLEAVER_TOSS, BURRITO_TOSS, THROW -> 26;
            default -> 9999;
        };
    }

    private static int openings;
    private static boolean dropped;

    /** Skill 2: has died to these before. @return whether it is seeing to one of them. */
    private static boolean knows(Minecraft mc, LocalPlayer me, PaponBossEntity b, BossState s, double d) {
        int k = b.ticksInState();
        Vec3 to = b.position().subtract(me.position()).multiply(1, 0, 1).normalize(), right = new Vec3(-to.z, 0, to.x);
        // a slab coming along the ground
        boolean slab = !mc.level.getEntitiesOfClass(com.groid.papon.boss.BossProp.class, me.getBoundingBox().inflate(3.2, 1, 3.2), p -> p.kind() == com.groid.papon.boss.BossProp.Kind.PASTOR && p.radius() == 0
                && p.getDeltaMovement().dot(me.position().subtract(p.position())) > 0).isEmpty();
        if (s != told) {
            if (s == BossState.ORDEN) { HEARD.clear(); served = 0; }
            if (s == BossState.ORDEN_IZQ || s == BossState.ORDEN_DER || s == BossState.ORDEN_TODO) HEARD.add(s);
            if (told == BossState.ORDEN_CORTE_IZQ || told == BossState.ORDEN_CORTE_DER || told == BossState.ORDEN_CORTE_TODO) served++;
            dropped = told == BossState.BLINK;
            told = s;
            sees = sure || me.getRandom().nextFloat() < 0.8F;
        }
        // (it does not see everything coming)
        if (s == BossState.QTE_HOLD && sees && k % 4 == 2) com.groid.papon.client.QteClient.devPress();
        // (what follows from the last thing he did is no surprise: it is on its way already)
        if (sees && (k >= REACT || s == BossState.CHARGE || s == BossState.DRUNK_FLURRY || s == BossState.LEAP_LAND || s == BossState.RIPOSTE) && k <= over(s)) {
            Vec3 side = right.scale(dodgeWay), off = to.scale(-1).add(side.scale(0.6));
            switch (s) {
                case DRIVING -> {
                    if (!(b.getVehicle() instanceof com.groid.papon.vehicle.CaravanEntity van)) return false;
                    Vec3 rel = me.position().subtract(van.position()).multiply(1, 0, 1), f = van.forward(), l = new Vec3(f.z, 0, -f.x);
                    // across its nose and out of its road, whichever side of it is nearer
                    go(mc, me, rel.length() < 20 ? l.scale(Math.signum(rel.dot(l)) == 0 ? 1 : Math.signum(rel.dot(l))) : Vec3.ZERO, false);
                    return true;
                }
                case DASH_COMBO, GRAB, QTE_GRAB -> {
                    // (the dashes end in a spin: away from it)
                    go(mc, me, s == BossState.DASH_COMBO && k > 33 ? to.scale(-1) : side, false);
                    return true;
                }
                case P2_BARRAGE -> {
                    go(mc, me, off, false);
                    return true;
                }
                case GUARD, RIPOSTE_WIND, RIPOSTE, SWIPE, UPPERCUT, DRUNK_SWIG, DRUNK_FLURRY, COMAL_SLAM -> {
                    // (straight back, on the run)
                    go(mc, me, d < 7 ? to.scale(-1) : Vec3.ZERO, false);
                    return true;
                }
                case SWIPE_OVERHEAD, HAYMAKER, CHARGE_WINDUP, CHARGE, BREATH, GATLING, THROW, CLEAVER_TOSS, BURRITO_TOSS -> {
                    go(mc, me, side, false);
                    return true;
                }
                case LEAP -> {
                    // (the ring has stopped following: off it)
                    int from = dropped ? 16 : 28;          // (out of a blink he hangs there at once)
                    if (k < from) chosen = Vec3.directionFromRotation(0, me.getYRot() + 90 * dodgeWay);
                    go(mc, me, b.getY() - me.getY() > 3 && k > from ? chosen : Vec3.ZERO, false);
                    return true;
                }
                case LEAP_LAND -> {
                    go(mc, me, off, ringNear(mc, b, d));
                    return true;
                }
                case TROMPO -> {
                    if (k > 27) return slab && slab(mc, me, to, d);
                    go(mc, me, off, false);
                    return true;
                }
                case RALLADOR -> {
                    // out of its reach for the two across; round him for the one down
                    go(mc, me, k < 31 ? off : side, false);
                    return true;
                }
                case BLINK -> {
                    // (the way it is running already, whichever side of it he comes up on)
                    Vec3 v = me.getDeltaMovement().multiply(1, 0, 1);
                    go(mc, me, v.length() > 0.08 && Math.abs(v.normalize().dot(to)) < 0.8 ? right.scale(Math.signum(v.dot(right))) : side, false);
                    return true;
                }
                case TO_VAN, DRINK_HANDLE -> {
                    go(mc, me, d < 4.5 ? to.scale(-1) : Vec3.ZERO, false);
                    return true;
                }
                default -> {}
            }
        }
        switch (s) {
            case ORDEN_VA, ORDEN_CORTE_IZQ, ORDEN_CORTE_DER, ORDEN_CORTE_TODO -> {
                // from memory: the one being cut until it has been, then the next
                int i = served + (s != BossState.ORDEN_VA && k >= 7 ? 1 : 0);
                BossState now = i < HEARD.size() ? HEARD.get(i) : BossState.IDLE;
                go(mc, me, now == BossState.ORDEN_IZQ ? right : now == BossState.ORDEN_DER ? right.scale(-1) : Vec3.ZERO, now == BossState.ORDEN_TODO && s == BossState.ORDEN_CORTE_TODO && k >= 1 && k < 5);
                return true;
            }
            case SALSA_ROJA, SALSA_VERDE -> {
                var f = mc.level.getEntitiesOfClass(com.groid.papon.boss.BossProp.class, b.getBoundingBox().inflate(4), p -> p.kind() == com.groid.papon.boss.BossProp.Kind.SALSA_FLOOR).stream().findFirst().orElse(null);
                if (f == null || k < 6) return false;
                int bad = f.delay() & 15, turn = f.delay() >> 8;
                Vec3 best = null;
                for (int i = 0; i < 400; i++) {
                    double a = i * 2.4, r = 0.25 * Math.sqrt(i);
                    Vec3 at = me.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    boolean ok = true;
                    for (double[] o : new double[][]{{0, 0}, {0.4, 0}, {-0.4, 0}, {0, 0.4}, {0, -0.4}}) ok &= com.groid.papon.boss.SalsaFloor.at(at.x + o[0] - f.getX(), at.z + o[1] - f.getZ(), turn) != bad;
                    if (ok) {
                        best = at;
                        break;
                    }
                }
                go(mc, me, best == null || best.distanceTo(me.position()) < 0.3 ? Vec3.ZERO : best.subtract(me.position()), false);
                return true;
            }
            default -> {
                return slab && slab(mc, me, to, d);
            }
        }
    }

    /** Over it. */
    private static boolean slab(Minecraft mc, LocalPlayer me, Vec3 to, double d) {
        go(mc, me, d > 3 ? to : Vec3.ZERO, true);
        return true;
    }

    /** That way, whichever way it is looking. */
    private static void go(Minecraft mc, LocalPlayer me, Vec3 way, boolean jump) {
        if (way.lengthSqr() < 1e-4) {
            keys(mc, 0, 0, jump, false);
            return;
        }
        float a = Mth.wrapDegrees((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F - me.getYRot());
        keys(mc, Math.abs(a) < 67 ? 1 : Math.abs(a) > 113 ? -1 : 0, a > 22 && a < 158 ? 1 : a < -22 && a > -158 ? -1 : 0, jump, Math.abs(a) < 67);
    }

    private static void finish(Minecraft mc, PaponBossEntity b, int t) {
        purge(mc);
        double secs = (t - start) / 20.0;
        float left = b == null ? 0 : b.getHealth() / b.getMaxHealth();
        PaponMod.LOG.info("[bot] ---- {} s, he has {}% left, {} deaths, {} swings, {}% of it in reach, he was open {}% of it", Math.round(secs), Math.round(left * 100), deaths, landed, Math.round(close * 5 / secs), Math.round(openings * 5 / secs));
        TALLY.forEach((k, y) -> PaponMod.LOG.info("[bot] {} x{} hit {} ({}%) for {} each", String.format("%-16s", k), y.times, y.hit, y.times == 0 ? 0 : 100 * y.hit / y.times,
                String.format(Locale.ROOT, "%.1f", y.hit == 0 ? 0 : y.hurt / y.hit)));
        keys(mc, 0, 0, false, false);
        mc.stop();
        start = Integer.MAX_VALUE / 2;
    }

    private static void face(LocalPlayer me, Vec3 at, float most) {
        Vec3 d = at.subtract(me.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F, pitch = (float) -(Mth.atan2(d.y, Math.hypot(d.x, d.z)) * Mth.RAD_TO_DEG);
        me.setYRot(me.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - me.getYRot()), -most, most));
        me.setXRot(me.getXRot() + Mth.clamp(pitch - me.getXRot(), -most, most));
    }

    private static void keys(Minecraft mc, int forward, int side, boolean jump, boolean sprint) {
        mc.options.keyUp.setDown(forward > 0);
        mc.options.keyDown.setDown(forward < 0);
        mc.options.keyLeft.setDown(side < 0);
        mc.options.keyRight.setDown(side > 0);
        mc.options.keyJump.setDown(jump);
        mc.options.keySprint.setDown(sprint);
    }
}
