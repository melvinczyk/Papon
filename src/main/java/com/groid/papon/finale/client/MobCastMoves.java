package com.groid.papon.finale.client;

import com.groid.papon.finale.client.MobActs.Clip;
import com.groid.papon.finale.client.MobActs.Pose;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which of {@link MobMoves}' moves each of the party's mobs makes: its idle where its own hardly moves (tools/mob_motion.py), its walk where
 * its own never starts, how it dances ("party"), and what it does for the group photo ("photo").
 */
final class MobCastMoves {
    private MobCastMoves() {}

    /** Id, idle, walk, party, photo; "-": its own. A number after a dot: how much of the move, in tenths. */
    private static final String TABLE = """
            hadean_breathe:hadean_enforcer          stand     -        roof     crab
            legendary_monsters:haunted_knight       -         -        stir     crossed
            twilightforest:lich                     -         -        disco    peace
            legendary_monsters:the_obliterator      -         -        robot    biceps
            cataclysm:maledictus                    stand     -        bang     crossed
            cataclysm:ignis                         -         walk.6   fist     pals
            twilightforest:snow_queen               stand     -        wave     model
            twilightforest:ur_ghast                 -         -        drift    swoop
            twilightforest:kobold                   -         -        chicken  hooray
            eeeabsmobs:corpse_warlock               -         -        stir     tada
            cataclysm:netherite_monstrosity         stand     -        roof     crab
            realmrpg_demons:imp                     stand.6   -        twist    peace
            mutantmonsters:mutant_zombie            stand.8   -        bang     biceps
            legendary_monsters:posessed_paladin     -         -        fist     hero
            cataclysm:scylla                        stand     -        twist    model
            cataclysm:the_leviathan                 -         -        drift    swoop
            block_factorys_bosses:yeti              stand     walk     chicken  tada
            realmrpg_demons:ancient_demon_lord      stand     -        cool     guns
            mutantmonsters:mutant_skeleton          stand     -        robot    thinker
            mutantmore:mutant_wither_skeleton       -         -        disco    fever
            twilightforest:swarm_spider             paws      -        romp     grin
            opposing_force:volt                     -         -        drift    swoop
            opposing_force:frowzy                   -         -        cheer    hooray
            mutantmonsters:spider_pig               paws      -        romp     grin
            fromtheshadows:froglin                  -         -        chicken  biceps
            alexsmobs:seagull                       paws      -        romp     grin
            alexsmobs:emu                           paws      -        romp     grin
            fromtheshadows:nehemoth                 -         -        romp     grin
            minecraft:warden                        -         -        cool     crab
            minecraft:skeleton                      stand     -        disco    fever
            minecraft:chicken                       -         -        romp     grin
            cataclysm:ignited_revenant              -         -        howl     grin
            cataclysm:ignited_berserker             -         -        howl     grin
            cataclysm:deepling                      stand     -        wave     peace
            cataclysm:deepling_brute                stand     -        fist     biceps
            cataclysm:deepling_angler               stand     -        cheer    hooray
            legendary_monsters:haunted_guard        -         -        clap     crossed
            legendary_monsters:beheaded_knight      -         -        roof     hero
            legendary_monsters:flameborn_warrior    -         -        fist     biceps
            legendary_monsters:resurrected_knight   -         -        stir     hooray
            block_factorys_bosses:crossbow_pirate   stand     -        clap     guns
            block_factorys_bosses:pirate_rook       stand     -        twist    thinker
            block_factorys_bosses:pirate_captain    stand     -        cheer    hooray
            block_factorys_bosses:soul_skeleton     -         -        robot    peace
            block_factorys_bosses:soul_knight_wither_skeleton stand -  fist     crossed
            twilightforest:redcap                   stand     -        chicken  hooray
            twilightforest:minotaur                 stand     -        bang     biceps
            twilightforest:lower_goblin_knight      stand     -        twist    hooray
            twilightforest:skeleton_druid           stand     -        wave     peace
            mutantmonsters:mutant_snow_golem        stand     -        roof     tada
            fromtheshadows:cleric                   -         -        stir     tada
            opposing_force:terror                   -         -        romp     grin
            opposing_force:rambler                  paws.8    -        romp     grin
            realmrpg_demons:imp_guard               -         -        clap     crab
            realmrpg_demons:demon                   -         -        fist     crossed
            realmrpg_demons:chort                   stand     -        chicken  model
            eeeabsmobs:immortal_skeleton            stand     -        clap     fever
            eeeabsmobs:immortal_knight              stand     -        disco    guns
            eeeabsmobs:immortal_warrior             stand     -        cheer    biceps
            eeeabsmobs:corpse                       -         -        wave     pals
            hadean_breathe:flamed_husk              stand     -        cheer    pals
            hadean_breathe:flame_guardian           stand     -        howl     grin
            netherman:believer                      stand     walk     wave     pals
            netherman:welcomer                      -         walk     wave     pals
            netherman:blacksmith                    -         -        wave     pals
            mutantmore:mutant_husk                  -         walk     stir     crab
            mutantmore:mutant_blaze                 -         -        drift    swoop
            alexsmobs:raccoon                       paws      -        romp     grin
            alexsmobs:gorilla                       paws      -        romp     grin
            alexsmobs:capuchin_monkey               paws      -        romp     grin
            minecraft:wither                        -         -        drift    swoop
            minecraft:zombie                        stand     -        wave     pals
            legendary_monsters:cloud_golem          -         -        cheer    pals
            twilightforest:minoshroom               stand     -        fist     biceps
            twilightforest:knight_phantom           -         -        cheer    guns
            twilightforest:alpha_yeti               stand     walk.5   chicken  hooray
            alexsmobs:mimicube                      hover.6   -        hop      grin
            groidcinematics:paimon                  stand.6   -        cool     model
            roaring:roaring_knight                  -         -        disco    fever
            alexscaves:tremorzilla                  -         -        -        grin
            benstitans:dagonzilla                   paws      -        howl     grin
            enemyexpansion:meature                  -         -        chicken  tada
            enemyexpansion:troll                    stand     -        roof     biceps
            enemyexpansion:huntsman                 stand     walk     twist    crab
            enemyexpansion:vampire                  -         -        cool     model
            enemyexpansion:goblin                   -         -        clap     guns
            enemyexpansion:silverqueen              -         -        twist    fever
            enemyexpansion:slugger                  stand     -        stir     tada
            skarrier_mobs:bowlder                   -         -        romp     grin
            skarrier_mobs:carnager                  -         -        cheer    grin
            skarrier_mobs:rager                     -         -        bang     tada
            skarrier_mobs:sorcerer                  stand     walk     wave     thinker
            skarrier_mobs:trawler                   -         -        romp     grin
            skarrier_mobs:stone_golem               -         -        roof     crab
            opposing_force:trembler                 -         -        howl     grin
            opposing_force:umber_spider             -         -        romp     grin
            opposing_force:dicer                    -         -        robot    thinker
            opposing_force:slug                     -         -        howl     grin
            opposing_force:whizz                    -         -        drift    swoop
            minecraft:bee                           -         -        drift    swoop
            minecraft:blaze                         -         -        spin     swoop
            minecraft:drowned                       stand     -        chicken  hooray
            minecraft:enderman                      -         -        wave     fever
            minecraft:evoker                        stand     -        stir     tada
            minecraft:fox                           paws      -        romp     grin
            minecraft:ghast                         -         -        drift    swoop
            minecraft:guardian                      -         -        drift    swoop
            minecraft:husk                          stand     -        clap     hooray
            minecraft:iron_golem                    stand     -        roof     biceps
            minecraft:panda                         paws      -        howl     grin
            minecraft:piglin                        stand     -        twist    peace
            minecraft:piglin_brute                  stand     -        fist     crossed
            minecraft:pillager                      stand     -        cheer    guns
            minecraft:polar_bear                    paws      -        howl     grin
            minecraft:ravager                       paws      -        romp     grin
            minecraft:snow_golem                    stand     hop      wave     tada
            minecraft:spider                        paws      -        romp     grin
            minecraft:stray                         stand     -        clap     peace
            minecraft:villager                      stand     walk     wave     pals
            minecraft:vindicator                    stand     -        chicken  crossed
            minecraft:witch                         stand     walk     wave     pals
            minecraft:wither_skeleton               stand     -        robot    guns
            minecraft:slime                         hover.7   hop      hop      grin
            minecraft:creeper                       paws      walk     howl     grin
            papon:gerbin                            -         walk     chicken  hooray
            aether:sun_spirit                       hover     hover    cheer    guns
            aether:valkyrie_queen                   stand     -        fist     fever
            aether:slider                           hover.8   slide    spin     swoop
            ancient_aether:ancient_guardian         hover     slide    spin     swoop
            lost_aether_content:aerwhale_king       -         -        drift    swoop
            eeeabsmobs:immortal                     hover.6   slide    fist     biceps
            eeeabsmobs:nameless_guardian            stand     -        roof     flex
            eeeabsmobs:relic_annihilator            stand.6   walk     robot    hooray
            eeeabsmobs:relic_earthshaker            -         -        roof     crab
            eeeabsmobs:relic_ripper                 -         -        robot    fever
            eeeabsmobs:relic_observer               -         -        spin     swoop
            eeeabsmobs:realm_warden                 stand     -        robot    crossed
            eeeabsmobs:immortal_golem               stand     -        chicken  tada
            eeeabsmobs:immortal_executioner         hover.6   slide    fist     crab
            cataclysm:ancient_remnant               paws.6    -        howl     grin
            cataclysm:ender_guardian                stand     -        roof     biceps
            cataclysm:ender_golem                   stand     -        chicken  tada
            cataclysm:coralssus                     stand     -        clap     hooray
            cataclysm:wadjet                        hover.6   slide    cheer    model
            cataclysm:kobolediator                  stand     -        bang     fever
            cataclysm:aptrgangr                     stand     -        fist     flex
            cataclysm:clawdian                      paws      -        cheer    guns
            cataclysm:hippocamtus                   -         -        wave     hero
            cataclysm:amethyst_crab                 paws.6    -        romp     grin
            cataclysm:the_prowler                   -         -        spin     guns
            legendary_monsters:ancient_guardian     stand.6   -        roof     tada
            legendary_monsters:overgrown_colossus   stand     -        chicken  biceps
            legendary_monsters:frostbitten_golem    stand     -        stir     crab
            legendary_monsters:lava_eater           paws      -        howl     grin
            legendary_monsters:endersent            stand     -        wave     fever
            legendary_monsters:withered_abomination paws.6    -        bang     crab
            legendary_monsters:dune_sentinel        hover.8   slide    nod      swoop
            legendary_monsters:annihilation_pursuer stand.6   -        robot    model
            legendary_monsters:skeletosaurus        paws      -        howl     grin
            legendary_monsters:shulker_mimic        -         -        hop      grin
            block_factorys_bosses:infernal_dragon   -         -        howl     grin
            alexscaves:licowitch                    stand     walk     twist    model
            alexscaves:hullbreaker                  -         -        drift    grin
            alexscaves:luxtructosaurus              paws.8    walk     howl     grin
            mutantmonsters:mutant_creeper           paws      -        romp     grin
            mutantmonsters:mutant_enderman          stand     -        wave     pals
            mutantmore:mutant_hoglin                paws      walk     romp     grin
            mutantmore:mutant_shulker               paws.8    -        romp     grin
            skarrier_mobs:colossadon                paws      -        howl     grin
            skarrier_mobs:hellamander               paws      -        romp     grin
            skarrier_mobs:viruleon                  paws      slide    howl     grin
            twilightforest:king_spider              paws      -        romp     grin
            twilightforest:upper_goblin_knight      stand     -        fist     biceps
            twilightforest:blockchain_goblin        stand     walk     bang     crab
            twilightforest:helmet_crab              paws      -        romp     grin
            twilightforest:troll                    stand     -        clap     pals
            twilightforest:quest_ram                paws      -        howl     grin
            twilightforest:penguin                  -         -        chicken  tada
            groidcinematics:mech_monstrosity        stand     -        robot    grin
            groidcinematics:charred_knight          -         -        stir     crossed
            aether:aerbunny                         paws      -        romp     grin
            alexsmobs:kangaroo                      -         walk     box      crab
            fromtheshadows:bulldrogioth             -         -        romp     grin
            mutantmore:mutant_jungle_zombie         stand     -        bang     biceps
            mutantmore:mutant_frozen_zombie         stand     -        stir     crab
            benstitans:dagonzillaevolved            paws      -        howl     grin
            cataclysm:royal_draugr                  stand     -        fist     biceps
            cataclysm:koboleton                     stand     -        twist    guns
            cataclysm:the_watcher                   -         -        drift    swoop
            alexscaves:gingerbread_man              stand     -        chicken  hooray
            alexscaves:caniac                       stand     -        robot    fever
            alexscaves:candicorn                    paws      -        romp     grin
            alexscaves:vallumraptor                 paws      -        romp     grin
            alexscaves:grottoceratops               paws      -        howl     grin
            alexscaves:underzealot                  stand     -        cheer    hooray
            alexscaves:deep_one_mage                stand     -        wave     tada
            alexscaves:brainiac                     stand     -        bang     crab
            alexsmobs:crocodile                     paws      -        howl     grin
            alexsmobs:tiger                         paws      -        romp     grin
            alexsmobs:elephant                      paws      -        howl     grin
            alexsmobs:froststalker                  paws      -        romp     grin
            alexsmobs:bunfungus                     paws      -        chicken  grin
            alexsmobs:warped_mosco                  stand     -        roof     biceps
            alexsmobs:roadrunner                    paws      -        romp     grin
            twilightforest:winter_wolf              paws      -        howl     grin
            twilightforest:armored_giant            stand     -        roof     biceps
            twilightforest:carminite_golem          stand     -        robot    crab
            twilightforest:deer                     paws      -        romp     grin
            aether:moa                              paws      -        romp     grin
            aether:cockatrice                       paws      -        chicken  grin
            aether:valkyrie                         stand     -        cheer    hero
            legendary_monsters:skeloraptor          paws      -        romp     grin
            legendary_monsters:mossy_golem          stand     -        stir     tada
            legendary_monsters:chorusling           -         -        hop      grin
            groidcinematics:shy_guy                 stand     -        twist    tada
            groidcinematics:kept_legionary          stand     -        fist     hero
            netherman:gilded_golem                  stand     -        robot    biceps
            """;

    private static final Map<String, Move> MOVES = new HashMap<>();

    /** A move, how much of it, where in its round it starts, and which side it favours. */
    private interface Move { Pose of(float k, float phase, float side); }

    static {
        MOVES.put("stand", (k, p, s) -> MobMoves.stand(k, p));
        MOVES.put("paws", (k, p, s) -> MobMoves.off(MobMoves.paws(k, p)));
        MOVES.put("hover", (k, p, s) -> MobMoves.hover(k, p));
        MOVES.put("walk", (k, p, s) -> MobMoves.walk(k));
        MOVES.put("slide", (k, p, s) -> MobMoves.slither(k));
        MOVES.put("hop", (k, p, s) -> MobMoves.hop(k));
        MOVES.put("cheer", (k, p, s) -> MobMoves.cheer(p));
        MOVES.put("fist", (k, p, s) -> MobMoves.fist(p));
        MOVES.put("clap", (k, p, s) -> MobMoves.clap(p));
        MOVES.put("twist", (k, p, s) -> MobMoves.twist(p));
        MOVES.put("wave", (k, p, s) -> MobMoves.wave(p));
        MOVES.put("disco", (k, p, s) -> MobMoves.disco(p));
        MOVES.put("robot", (k, p, s) -> MobMoves.robot(p));
        MOVES.put("bang", (k, p, s) -> MobMoves.bang(p));
        MOVES.put("stir", (k, p, s) -> MobMoves.stir(p));
        MOVES.put("chicken", (k, p, s) -> MobMoves.chicken(p));
        MOVES.put("roof", (k, p, s) -> MobMoves.roof(p));
        MOVES.put("cool", (k, p, s) -> MobMoves.cool(p));
        MOVES.put("romp", (k, p, s) -> MobMoves.off(MobMoves.romp(p)));
        MOVES.put("howl", (k, p, s) -> MobMoves.off(MobMoves.howl(p)));
        MOVES.put("drift", (k, p, s) -> MobMoves.drift(p));
        MOVES.put("spin", (k, p, s) -> MobMoves.spin(p));
        MOVES.put("nod", (k, p, s) -> MobMoves.off(MobMoves.nod(p)));
        MOVES.put("box", (k, p, s) -> MobMoves.box(p));
        MOVES.put("shuffle", (k, p, s) -> MobMoves.shuffle(p));
        MOVES.put("sing", (k, p, s) -> MobMoves.sing(p));
        MOVES.put("air", (k, p, s) -> MobMoves.air(p));
        MOVES.put("chase", (k, p, s) -> MobMoves.off(MobMoves.chase(p)));
        MOVES.put("bow", (k, p, s) -> MobMoves.off(MobMoves.bow(p)));
        MOVES.put("bob", (k, p, s) -> MobMoves.bob(p));
        MOVES.put("chat", (k, p, s) -> MobMoves.chat(p));
        MOVES.put("listen", (k, p, s) -> MobMoves.listen(p));
        MOVES.put("sniff", (k, p, s) -> MobMoves.off(MobMoves.sniff(p)));
        MOVES.put("biceps", (k, p, s) -> MobMoves.biceps());
        MOVES.put("crab", (k, p, s) -> MobMoves.crab());
        MOVES.put("crossed", (k, p, s) -> MobMoves.crossedArms(s));
        MOVES.put("peace", (k, p, s) -> MobMoves.peace(s));
        MOVES.put("flex", (k, p, s) -> MobMoves.flex());
        MOVES.put("fever", (k, p, s) -> MobMoves.fever(s));
        MOVES.put("guns", (k, p, s) -> MobMoves.guns());
        MOVES.put("tada", (k, p, s) -> MobMoves.tada());
        MOVES.put("hero", (k, p, s) -> MobMoves.hero());
        MOVES.put("model", (k, p, s) -> MobMoves.model(s));
        MOVES.put("thinker", (k, p, s) -> MobMoves.thinker());
        MOVES.put("pals", (k, p, s) -> MobMoves.pals());
        MOVES.put("hooray", (k, p, s) -> MobMoves.hooray());
        MOVES.put("grin", (k, p, s) -> MobMoves.off(MobMoves.grin(s)));
        MOVES.put("swoop", (k, p, s) -> MobMoves.swoop(s));
    }

    /** Who dances on what: on two legs, on four, in the air. Each has three of its kind's dances, its own ("party") and the two after it but some ("party2", "party3"): nobody does the same thing for
     *  the whole song, nor the same as everybody else of their kind (Room.dance). */
    private static final List<List<String>> DANCES = List.of(List.of("cheer", "shuffle", "fist", "sing", "clap", "disco", "air", "wave", "twist", "bang", "roof", "stir", "chicken", "cool", "robot", "box"),
            List.of("romp", "howl", "bow", "chase"), List.of("drift", "spin", "bob"));

    /** {@code n} more like that one, never the same. */
    private static String another(String dance, int n, int h) {
        for (List<String> of : DANCES) {
            int i = of.indexOf(dance), m = of.size();
            if (i >= 0) return of.get((i + (m < 6 ? n : n == 1 ? 1 + (h & 3) : 6 + (h >> 2 & 7))) % m);
        }
        return dance;
    }

    private static final String[] CLIP = {"idle", "walk", "party", "photo"};
    private static final int[] LONG = {80, 40, 64, 16};

    static void fill(Map<String, Map<String, Clip>> to) {
        MobRig.ROLES.put("mutantmonsters:mutant_zombie", new String[]{"armR", "arm1", "foreR", "fore_arm1", "armL", "arm2", "foreL", "fore_arm2", "legR", "leg1", "shinR", "fore_leg1", "legL", "leg2", "shinL", "fore_leg2", "body", "waist"});
        MobRig.ROLES.put("mutantmonsters:mutant_skeleton", new String[]{"armR", "arm1", "foreR", "fore_arm1", "armL", "arm2", "foreL", "fore_arm2", "legR", "leg1", "shinR", "fore_leg1", "legL", "leg2", "shinL", "fore_leg2", "body", "waist"});
        MobRig.ROLES.put("mutantmonsters:mutant_snow_golem", new String[]{"armR", "arm1", "foreR", "fore_arm1", "armL", "arm2", "foreL", "fore_arm2", "legR", "leg1", "shinR", "fore_leg1", "legL", "leg2", "shinL", "fore_leg2", "body", "abdomen"});
        MobRig.ROLES.put("skarrier_mobs:trawler", new String[]{"jaw", "none"});       // (its jaw is half of it: it comes off when it opens)
        MobRig.ROLES.put("minecraft:wither", new String[]{"head", "center_head"});
        MobRig.ROLES.put("cataclysm:the_harbinger", new String[]{"head", "main_head", "armR", "righthead", "armL", "lefthead"});
        MobRig.ROLES.put("eeeabsmobs:relic_annihilator", new String[]{"foreR", "rightHand", "foreL", "leftHand", "body", "upper"});
        MobRig.ROLES.put("legendary_monsters:posessed_paladin", new String[]{"foreR", "lowerarm2", "foreL", "lowerarm"});
        MobRig.ROLES.put("groidcinematics:mech_monstrosity", new String[]{"armR", "arml", "foreR", "arml03", "armL", "arml2", "foreL", "arml4", "head", "head", "legR", "legL", "legL", "legR"});
        // (their "legs" hang from the foot: the thigh is the second bone)
        for (String n : new String[]{"crossbow_pirate", "pirate_rook", "pirate_captain"}) MobRig.ROLES.put("block_factorys_bosses:" + n, new String[]{"legR", "RightLeg2", "shinR", "none", "legL", "LeftLeg2", "shinL", "none"});
        for (String line : TABLE.split("\n")) {
            String[] w = line.trim().split("\\s+");
            if (w.length < 5) continue;
            int h = w[0].hashCode();
            float phase = (h >>> 8 & 63) / 64F, side = (h >>> 3 & 1) == 0 ? 1 : -1;
            Map<String, Clip> m = to.computeIfAbsent(w[0], k -> new LinkedHashMap<>());
            for (int i = 0; i < 4; i++) {
                if (w[i + 1].equals("-")) continue;
                String[] n = w[i + 1].split("\\.");
                Pose p = MOVES.get(n[0]).of(n.length > 1 ? Integer.parseInt(n[1]) / 10F : 1, phase, side);
                m.put(CLIP[i], new Clip(null, null, List.of(), LONG[i], i < 3, i == 1 ? MobActs.STROLL : 0, p));
            }
        }
        // what the table gave each to dance; whose own act takes its place (MobMoves.acts: a gown, a skeleton of its own) keeps to that
        Map<String, Clip> given = new HashMap<>();
        to.forEach((id, m) -> { if (m.get("party") != null) given.put(id, m.get("party")); });
        MobMoves.acts(to);
        for (String line : TABLE.split("\n")) {
            String[] w = line.trim().split("\\s+");
            if (w.length < 5 || !MOVES.containsKey(w[3])) continue;
            Map<String, Clip> m = to.get(w[0]);
            int h = w[0].hashCode() >>> 5;
            float phase = (h & 63) / 64F;
            // whoever stands about talks and listens too: with its hands if it has any, over its own mod's idle if that is how it stands
            if (w[1].startsWith("paws")) m.putIfAbsent("idle2", talk("sniff", phase));
            else for (String[] of : new String[][]{{"idle2", "chat"}, {"idle3", "listen"}}) {
                Pose hands = MOVES.get(of[1]).of(1, phase, 1), eyes = MobMoves.peek(phase + (of[0].equals("idle2") ? 0 : 0.4F));
                m.putIfAbsent(of[0], new Clip(null, null, List.of(), 80, true, 0, w[1].startsWith("stand") ? hands : (r, t) -> (r.node("armR") != null && r.node("armL") != null ? hands : eyes).at(r, t)));
            }
            if (m.get("party") != given.get(w[0])) continue;
            for (int n = 1; n <= 2; n++) m.putIfAbsent("party" + (n + 1), new Clip(null, null, List.of(), 64, true, 0, MOVES.get(another(w[3], n, h)).of(1, phase, 1)));
        }
        // these stand or hang a little through the floor by themselves: up out of it (degrees back, parts of their height up)
        up(to, "mutantmonsters:spider_pig", -7, 0.14F);
        up(to, "opposing_force:whizz", 0, 0.24F);
        up(to, "opposing_force:umber_spider", -4, 0.06F);
        // its fists hang a block through the floor in its own idle
        to.get("cataclysm:netherite_monstrosity").putIfAbsent("walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL));
        to.get("cataclysm:netherite_monstrosity").replaceAll((n, c) -> { Pose p = c.pose(); return c.with((r, t) -> { if (p != null) p.at(r, t); r.knuckles(); }); });
    }

    private static Clip talk(String move, float phase) { return new Clip(null, null, List.of(), 80, true, 0, MOVES.get(move).of(1, phase, 1)); }

    private static void up(Map<String, Map<String, Clip>> to, String id, float back, float by) {
        Map<String, Clip> m = to.get(id);
        m.putIfAbsent("idle", new Clip(null, null, List.of(), 80, true, 0));
        m.putIfAbsent("walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL));
        m.replaceAll((n, c) -> { Pose p = c.pose(); return c.with((r, t) -> { if (p != null) p.at(r, t); r.tilt(back, 0, 0); r.go(0, by, 0); }); });
    }
}
