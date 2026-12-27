# Papon — the Groid Pack final boss

Forge 1.20.1 (47.4.10) + GeckoLib 4.8.4 mod, modid `papon`, package `com.groid.papon`. Repo: https://github.com/melvinczyk/Papon.
Current version: `mod_version` in `gradle.properties`. Work on a `claude/*` branch, never `main`.

## Who and what
The Groid Pack: boss-progression Forge 1.20.1 modpack (~190 mods) running a live server. Instance on this Mac:
`~/Documents/curseforge/minecraft/Instances/Groid Pack OG` (its own `CLAUDE.md`: **the server is production**, pull → edit →
push → verify, never push unattended). This mod never touches the server or instance; ship the jar only when asked.

Final boss = a **joke boss played completely straight**: Papon, the potato mob from Walking Crops (`wkcr:papon`). The user wants
it **extremely polished**: smooth dramatic animations, Cataclysm-quality mechanics, Block Factory's Bosses-style cutscenes.

## Spec (the user's requirements)
**Quest**
1. **Taco Coupon** crafted from boss trophies (KubeJS blocks `kubejs:<ns>_<boss>_trophy`, instance
   `kubejs/startup_scripts/boss_trophies.js`): wither, warden, ender dragon + paper for now, more later
   (`data/papon/recipes/taco_coupon.json`).
2. Give the coupon to a natural Papon → **Wandering Papon**, who walks at normal pace to the **nearest Taco Truck**.
3. Taco Truck is a structure that spawns the boss; **NEVER generates in the world**, only appears when he arrives. Always on
   land, **never water or shore/beach**.
4. Only walks with **players near**; otherwise sits, **takes out a little grill and grills tacos** until someone returns, packs up.
5. **Never dies, never harmed by enemies, never despawns**, avoids caves/ravines, fixes his own path if stuck. Efficient paths.
6. Deep water: rides his own **llama raft** (bones in his model, not an entity). Night: **sets down backpack, unrolls a burlap
   potato sack** (sleeping bag rejected) and sleeps till morning.
7. **Jarritos**: `alexscaves:radon_bottle` + beetroot (red) / carrot (orange) / potato (yellow) / cabbage (green; FD has no
   lettuce). Player: 3 hunger, 2 saturation, nausea + speed; 3D model. Papon: 1.5x speed 2 min then **tired**; **yellow makes
   him angry: smashes it**.
8. **Chancla** (2 sponges): whacking a sleeping Papon, 2%/whack wakes him **angry at you**, then he continues.
9. `/papon distance`: how far the truck is.

**Truck line (the boss timer + comic relief)**: customers in line mixing **Don Pollo, EDP445, Badlands Chugs, Reviewbrah** with
ordinary Papons; player must **wait in line**, the Wandering Papon **in front of the player**. Each served customer walks past
and does their bit (Don Pollo: salsa is spicy, in Spanish; EDP445: "Yo these tacos is heat bro, straight mother fuckin heat
bro"). Caricatures of the real people, editable models. Fight trigger: he hands the truck Papon a **fraud taco voucher**.

**Gerbin**: a chort (`realmrpg_demons:chort`) named "Gerbin", sack stripped, dishwasher's apron; **cuts lettuce** and **washes
tomatoes in a sink**. After the boss falls he gives every winner a **Makima body pillow**.

**Unmasking / phase one**: chef gets angry, found out, **rips off his mustache, takes off his hat: Norwood 7** baldness; rage;
**jumps out the front window**, **chugs a whole bottle of tequila (visible amount)**. **2001 Dodge Caravan** entity, drivable by
the player, own sounds; he **rams you unblockably** after **drinking a whole handle (visible, 2-3 s warning)**, **exits stumbling
drunk**; only uses it when close to it; can **back into you**. Own **potato/taco boss bar**; mariachi music. Phase one: fast
combos, car gimmicks, car driven accurately.

**Phase two (75%)**: kneels, his **POV with blood from his mouth**, **music stops**, "**okay, enough playing around**"; a **huge
salt shaker above his head salts him** in a flowing aura, baked golden; screams, camera shakes; pulls everyone into his pocket
dimension = **El Coliseo Papa**, a potato/Papon-themed Roman coliseum, stands **full of Papon fans cheering him**; he flies.
**Rejected**: pink sprout arms, spectral hands, tortilla wings, red glowing eyes, a Spiritcaller copy, white splits on his sides,
too dark a bake, the potato dome, the gold aura on the singer. Phase-two parts never show in phase-one animations.
Arrival: excited, but the **mariachi band (13 Papons, varied sizes) is asleep**; he wakes them (whacks the singer); they slowly
dress, grab instruments; singer (microphone, **lip-synced**) counts off. Song **"Canción del Mariachi" (Antonio Banderas & Los
Lobos)**. Intro zooms on the guitar; he **apologises for poor hospitality, aura farms, "where were we?"**; fight starts when the
singer sings; song loops, highs/lows follow the battle. (2026-10-05) The singer **counts off "¡Un, dos, tres, cuatro!" in a real
voice**, expressive and energetic, cloned from the user's reference (`tools/src/voice/singer_reference.mp3`, gitignored: a Castilian
male voiceover demo). Only Gordo (guitarron) has a chair (dozes off, chair kicked). One potato
smiley Mexican flag design everywhere, fans with small flags, lively crowd, **potato sun/moon**, a band member lights stage lamps
at nightfall. Showtime: crowd **heard roaring** at his entrance; **fireworks in flag colours** on the music (user said "red, blue
and white like the Mexican flag"; built green/white/red: say so if asked); reactions to what the player does (e.g. stealing his
car); 1-2 s cinematic cuts to instruments mid-fight. Tone: showman, "everyone is here for ME".

**Phase three (50%) "Para Siempre"**: knocked back, beaten, weak, **blurry POV** zooming on the band; "**This is NOT my style...
who do you think I AM?!**", "Let me show you how to really play"; **snatches the guitar from the singer**, band scared; everything
dark, **spotlight**, user's song **"Para Siempre"** (his record's own voice, no voice conversion); stumbles, then plays the intro
and sings; "**This is more my style, learn muchachos**", throws the guitar back, band whispers scared in their own shot, "**What
are you waiting for, GO**"; "**Now, let's dance!**" on his face. Golden form, **crimson** aura/fire. (2026-12-26) **Day in phases one and two, dusk in phase three,
night in phase four**, whatever the world's time, no painted clouds; the truck is **closed at night** so it starts by day. The dark is only the serenade's
stage blackout (spotlight); the dusk is there when it lifts. Van → **Skyline** ("It's about time I gave this thing an UPGRADE"; quick action shots, new engine roar, purple underglow
on). Tone: "**I am the ascended potato god, it's time to get serious**". Moveset: demigod, buff, flies fast, **no chef attacks**,
over-the-top potato/Mexican, arena involvement, lasers (**from his eyes**), band attacks (flashy, not particles), **La Ola a real
salsa wave**, the car **not** a way out, a **Guitar Hero duel** (hard), spam QTE. Over-the-top attacks and QTEs take **% of
health**. QTEs: **1 s per key**, squeeze mashes **K and L**, keys swallowed around QTEs, player's body acts them out.

**Phase four (25%) Final Guardian**, Day of the Dead + Aztec: scar on his chest reopened; crowd shocked, mariachi stops; "**Huh,
it reopened, didn't it**", "**Do you want to know how I got this scar?**"; pulls **Ignis's head** (pack trophy) and throws it
down: "**I remember he did a little damage, but nothing notable**", "**I assume you two have met before, no?**"; "**10,000
years...**"; story: final guardian of the world, the **potato prophecy** of a warrior who takes **the throne he kept warm for
centuries** (2026-12-24: he guarded it and NEVER sat on it, "thats the point") for a champion to care for the world; **Moctezuma/Cortés-as-Quetzalcoatl parallel**; fog, "**la luna knows it
too**"; "**My brethren... grant me your strength**": **Día de los Muertos moon** (the user's sugar skull,
`tools/src/sugar_skull.webp`), crowd souls flow into him (they turn skeletons), then the band's; "**it's not right to go into a
fight half baked**", "**Papon, The Final Guardian**"; Aztec bow, shoots the moon, **Quetzalcóatl and Kukulcán** (first
"Ouros and Boros"; the user asked for names true to Mexican lore for stone feathered serpents: Teotihuacan's and Chichén Itzá's;
Dungeon Now Loading's Fairkeeper serpents, repainted from the user's Quetzalcoatl picture) out of black smoke, huge; they **breathe
green fire** and **fuse** into one for a super attack; "**Now we are talking!**"; "**Señores, it has been an honor, but I need you to play one last
song**": **"Persona Ideal (Me Tengo Que Ir)"**, brass animated; "**Where are the muchachas?**" skeletal salsa Papons, he twirls
one; "**COME ON!!! SHOW ME A GOOD TIME!!!**". Crowd silent, him serious/wounded/panting in the transition; scenes slow enough to
land; screams screamed; grand attacks are most of what he does (serpents circling the arena, salsa, more colour); **dance-off
QTE, interactive, a tango with you as opponent**; his movement dance-like on the beat; El Gigante really in the arena (thick eye
lasers, swipes into walls); his texture must be visible (not too dark).
**Phase four, escalated (2026-10-05)**: a **major escalation and the true climax**: more frequent and intense attacks that **overlap**
(several threats at once); serpents **last longer, cover more of the arena, get progressively more threatening, part of his
patterns** (not standalone); **El Gigante a massive 3D physical presence** (proportions, depth, movement, convincing skeleton,
scale; not a flat effect) whose attacks work **alongside** the serpents and him; built **in stages**, dangerous at first and
**increasingly chaotic, the boss losing control**; the **final portion combines him, the serpents and the giant** into a
challenging, spectacular climax. **Fix rendering**: no attack may go invisible, flicker, vanish or distort (the giant potato,
lasers, piñata, serpents, skeleton...). Keep the existing style and mechanics; no needless performance cost.
**Revision pass (2026-10-05)**: "I will not make his mistake" **cold, controlled, matter-of-fact** (mood `resolute`) and every line
**clearly articulated** (diction audit: `tools/voice_clarity.py`); mix **Papon > music > band voices > SFX**, music louder; Skyline
reveal lit; El Gigante **digs out of the floor**, wears an **El Catrín top hat**, and **La Mano** (wades through the floor, bends over
the arena, grabs you from afar); the **muchachas' own attack** (El Beso de la Muerte) and roses all phase; **petals reach the walls**;
La Danza's ghosts replaced (**El Tzompantli**); **Castillo obvious** (solid tower, he lights its fuse, sparks from its wheels);
**daytime until the moon**, the **fog with the moon** (moon up dark, mist rolls in, darkening, moon lights, night); phase four
**much more aggressive**; phase two's attacks (the **fryer**) reach the whole sand; the count-in **never cut off**.

**Ending**: after Gerbin's pillow, back at the truck: **Chef Papon a friendly vendor again, menu gives free tacos**.
**Pillow**: hug "sensually", lick, put on a bed and sleep beside it on your side, hump (hand and bed); natural plump look,
slouches against the wall on a bed, squeezed/folded by use; the user's picture `tools/src/makima_pillow.jpg`. (2026-10-06) **Feet**:
sneak + right-click her on a bed sits her on its edge, feet just off the floor; right-click: you lie on the floor licking them,
jump: kneel and lift them to your face; punch takes her back. Bed hump: she lies on her back and you **plank** over her;
jump rolls her onto her knees, face down, you kneeling **behind** her; off the bed she sits back up. **Every side**: right-click
from beside the bed and you stand at its side (she lies across it on her back, legs on your shoulders; jump: on her knees, bent
over it). **Post Nut Clarity** (`effect/PostNutClarityEffect`): 30 s of humping (in hand or on a bed; a 10 s pause resets) gives
3 min: -35% speed, lower jumps, attacks -30%/slower, mining halved, can't sleep, nausea at first then in waves, only hugging
her; grey thoughts from a pool (`message.papon.clarity.N`, counts in `THOUGHTS/NOT_NOW/SLEEPLESS`: lore, you killed him for this).

**Makima (2026-10-07)**: a real Makima from the user's model (`~/Downloads/chainsawman-makima`), bigger than life (~2 blocks), humpable in
several positions (missionary, doggy, bent over, cowgirl; jump cycles), moving her arms and body with every thrust, her mouth
watering (drool). Each thrust into the body pillow has a 1/5000 chance of turning it into her, as a mob. (2026-10-07, second
request) "drastically improve its model and mechanics, its functions and sizes when humped; the player camera needs to render
her better and more closely": a real rig, her hips fitted to the rider's in every position, reverse cowgirl and carry, pace
(W/S), a heat bar and a climax, she follows you, and the camera at the rider's eyes (third person orbiting close).
(2026-10-07, third request) **facial expressions**: eyes opening and closing, **her well known look** (the Makima stare), **the way she tilts her head**, "like she's really in the game"; **arm bends less plastic, more natural**.

**User's song/voice files (gitignored, never download, e.g. from YouTube)**: `tools/src/song/` (Canción del Mariachi,
`para_siempre.mp3` from `~/Downloads/Para Siempre.mp3`, `persona_ideal.mp3`), `tools/src/voice/reference.mp3`,
`tools/src/crowd/` (stadium recordings).

## Component map
| Piece | Files |
|---|---|
| Entry, config `papon-common.toml` | `PaponMod`, `PaponConfig` |
| Items: coupon, Jarritos, chancla, tequila, Caravan Keys, tacos, pillow, spawn eggs | `registry/ModItems`, `item/*` |
| Coupon handoff (`wkcr:papon` by name, no compile dep), totem/attack hooks | `event/CommonEvents` |
| Wandering Papon: state machine, escort, invulnerability, raft, sleep, Jarritos | `entity/WanderingPaponEntity`, `PaponState`, `RaftDriver` |
| Pathing: surface-only nodes, max fall 2, legs ≤28, coarse A* route planner, rescue | `entity/ai/{SurfaceNodeEvaluator,JourneyNavigation,JourneyGoal,RoutePlanner}` |
| Destination (biome map, inland only), SavedData `papon_journeys`, truck placement | `journey/{JourneyPlanner,Terrain,JourneyData,TacoTruck,TacoTruckScene,TacoLine}`, `structures/taco_truck.nbt` |
| Vendor, customers, Gerbin, NPC base, speech, sound cues | `entity/npc/*`, `entity/Speech`, `client/SpeechBubble` |
| Boss: states, phases, moves | `boss/PaponBossEntity`, `BossState`, `TacoBoss`, `Mechanics`, `Fiesta`, `BossProp`, `BeamEntity`, `FoilPotatoEntity`, `MolotovEntity`, … |
| Coliseum, crowd, band, songs | `boss/{Coliseum,ColiseumCrowdEntity,CrowdMood,MariachiEntity,BandRole,BandState,Song}`, `block/*` |
| Phase four extras | `boss/{SkySerpentEntity,SerpentPath,SalsaDancerEntity,SpiritGiantEntity}`, `client/{SpiritGiantRenderer,GiantMesh,Shapes}` |
| Singer's count-in voice | `tools/gen_singer_voice.py` → `sounds/voice/band/count.ogg`, `voice/singer.json` (`gen_band_anims.count`): at half time, a word every other beat, COUNT/P2_COUNT 5.6 s, "cuatro" over before the downbeat |
| Mix (2026-10-05) | `client/VoiceDuck` (tiers: his voice; `music()` 0.8 under him (2026-10-06, was 0.5); band voices `SoundMix.BAND` under the music, `band()`; `get()` effects/crowd 0.22 under him, 0.6 under the band); in his arrival and apology the stands' roars follow it while they ring (`SoundMix.Stands`); `SoundMix.FIGHT` 0.5; voices on the Voice slider (`Speech.say`), band sounds `attenuation_distance` 48. Gain clamps at 1: louder music = louder files (`tools/master_music.py`: every song folder to -10 LUFS, one gain per song, lookahead limiter; idempotent). No vocal cues on the band or him but recorded lines (`MariachiEntity.MUTE`, `PaponBossEntity.MUTE_CUES`: the villager "hmm") |
| Phase-four score (2026-10-06) | `tools/sfx.py` (synth kit: filters, hall reverb, formant choir, death whistle, huehuetl, bell, braam, conch) -> `tools/gen_p4_sounds.py`: `cine_souls/soul(a,b,c)/absorb/swell/awaken/emerge` (no vanilla fire-charge/warden/thunder/beacon in P4_SOULS/HALFBAKED), his awakening roar `p4_burst` synthesized by `tools/gen_p4_roar.py` (`gen_boss_voice.SYNTH`: build leaves it alone) |
| El Gigante's sounds + tells (2026-10-06) | `tools/gen_giant_sounds.py`: `boss.laser_giant_{charge,fire,burn,end,sizzle}` (attenuation 128, `SoundMix` leaves `boss.laser_`/`boss.giant_` alone; burn cut by `ClientboundStopSoundPacket` in `stopGiantBurn`), `boss.giant_tell_{grab,swipe,slam,lunge}` played by `giantTell` on each new act; `client/GiantTells` (screen banner + bar + edge tint per attack, lang `hud.papon.giant.*`), `SpiritGiantRenderer.tells` (eye suns + falling rings + aim lines, light pillars over slam/grab marks, lunge lane); autoshot `-Pautoshot=tells` |
| Laser sounds | `tools/gen_laser_sounds.py` → `sounds/boss/laser_{charge,fire,burn,end}.ogg` (synthesized, loud; `SoundMix` leaves `boss.laser_*` alone) |
| Diction audit | `tools/voice_clarity.py` (Whisper word confidence + WER per built line, `voice_modal.clarity`); `gen_boss_voice.CLEAR` lines retaken with `CLARITY`, picked words-then-confidence |
| Band's voiced lines | `tools/gen_band_voice.py` (every `speech.papon.band.*` + the `gasp` cue, cloned from the singer's reference) → `sounds/voice/band/*.ogg`, `voice/band.json` (mouth env, bubble lengths); pitch per member `MariachiEntity.voicePitch`; new lines: `--takes a,b` then `--build a,b` (only those rewritten); no `singer_reference.mp3` (the Mac) → cloned from built band lines (`gen_singer_voice.REFS_FROM_LINES`: sounds TTS-like, placeholder) |
| Van mesh (2026-12-18) | `tools/gen_caravan.py` (uses `gen_skyline`'s Mesh/loft/box/revolve) → `meshes/caravan.json` + rig-only `geo/entity/caravan.geo.json` (same bones/pivots/size as the old cube van), `textures/entity/caravan.png` + `caravan_lamps.png`; busted: `DENTS` pushed into the rings (not mirrored), primer fender, peeling clear coat, rust, cracked windshield, WASH ME, sagging bumper, taped lamp, missing hubcap, space-saver spare. `CaravanRenderer.drawVan` (actorTint ghost washed per group). Start `tools/gen_van_start.py` (worn engine via `gen_skyline_sounds.Engine`: weak starter, rough catch at `CATCH` 1.45 s = `CaravanSounds.VAN_CATCH` 29 t, loops wait for it) + `caravan/crank.ogg` (a failed try: finale COMEON). `-Pautoshot=van` (the Skyline's tour of the van) |
| Van / Skyline | `vehicle/CaravanEntity`, `client/CaravanRenderer`, `client/CaravanSounds`; riders' view turns with the car (`riderTurn` in `positionRider`, look clamped ±150°); `client/SkylineCockpit` (first person: lean with body roll/pitch, interpolated `bodyRoll(pt)/bodyPitch(pt)`, speed FOV, hand hidden; `CaravanRenderer.hands` draws your arms on the Skyline's wheel). No `engine_idle` bob on the Skyline (it shook the cockpit 5 px). A crash by speed loss needs something solid ahead (`blockedToward`): lag stalls read as crashes. `-Pautoshot=skyshake` logs every frame's camera (`[shake]`) parked, seated, accelerating, flat out, coasting |
| Skyline fob (2026-10-06) | `item/SkylineFobItem`: pressed with no car out summons one beside you (side on, driver's door your way: `spotBeside`), sneak-press or out of range calls it to you, on the ground moves it there; `CaravanEntity.materialize` (squash up from a ball, purple particles); `-Pautoshot=skyline` ends with it |
| Skyline (2026-10-06) | mesh `tools/gen_skyline.py` → `meshes/skyline.json` (+ `groups`: opaque, glass, lamps, brake, reverse, gauges, gloss, underglow), `textures/entity/skyline.png` + `skyline_lamps.png` (regions: hood, front, tail, `R_SIDE` shaded sides with flake/handles/vents/fuel door, tyre lettering by radius, `R_DASH`/`R_CARBON`/`R_DOORCARD`/`R_FABRIC` via `planar` box UVs), rig-only `geo/entity/skyline.geo.json` (bone `door_r`: right-hand drive, opens with `gen_caravan` door_r Y -62: GeckoLib negates it); `CaravanRenderer.drawSkyline` skins it (bone matrices caught in `renderCubesOfBone`), clear coat, needles, flares; preview `tools/mesh_preview.py skyline out.png`; seats `CaravanEntity.SKY_SEATS` |
| Skyline mirrors (2026-10-07) | `client/SkylineMirrors`: each glass (mesh groups `mirror_rear/left/right`, `gen_skyline` `face_groups`) is the level drawn again from your eye reflected in its plane, off-axis frustum = the glass (near plane on it), into its own `TextureTarget` (main target + `GameRenderer.mainCamera` swapped by reflection, `f_91042_`/`f_109054_`) at RenderTickEvent END for the next frame; `CaravanRenderer.mirrors` puts it on the glass (`PaponRenderTypes.mirror`), else paints it. Nearest car only, 14 blocks, culled/fogged at 64; config `[skyline] mirrorPasses` (2: rear-view each frame, sides in turn; 0 off) / `mirrorResolution`. Off under Oculus shaders, Fabulous, and for good after any exception. Cull with a symmetric frustum ≥ ±30° (vanilla `offsetToFullyIncludeCameraCube` loops forever on off-axis/thin ones: the game hung). Aim `REAR_AIM`/`SIDE_AIM` set from the driver's eye (rear straight back, sides 11° out, level). Mesh vertices go out in one `vertex(...)` call each (per element was most of a pass). `-Pautoshot=mirrors` |
| Vehicle audio (2026-10-06) | `CaravanSounds.Sim` (rpm/gear/throttle/boost; `rpm(van)` drives the tach) + layered loops. `tools/gen_skyline_sounds.py` is a physical RB26 model (`Engine`: blowdown pulses + gas per firing, six headers in two banks, pipe resonance, muffler, intake, valve ticks): `on_<i>/off_<i>` (+`_in` cockpit) at `ModSounds.SKYLINE_RPM` (8 points), louder with rpm; only the two nearest play (started on demand); one-shots incl. `summon`, `horn`, `screech`, `crash` (impacts are noise, never sine partials: those ring like a bell; the van's `caravan/crash.ogg` still does). Listen without the game: `tools/skyline_sound_preview.py out.wav [--inside]`; `--sheet out.png` spectrograms. Van uses the same Sim with its two loops |
| Boss bars | `client/BossBarRenderer` (one path for all four phases, `bar_p1..4.png` from `tools/gen_boss_bars.py`, sheet layout in its docstring: trail, hit flash, stage ticks) |
| Wild El Gigante (2026-10-06) | `SpiritGiantEntity` with no boss (`wild()`: spawn egg `spirit_giant_spawn_egg`, `/summon papon:spirit_giant {Rift:<ticks, 0 forever>,Fury:1..3}`, `/papon giant summon` away from a boss): `boss/WildGiant` = the boss's giant layer/hazards/La Mano ported without the arena (floor = the ground, `onGround` heightmap; hunts the nearest survival player, else monsters, 80 blocks; walls = any block), purple vanilla bar for its rift (default `WILD_RIFT` 3 min), dragged under at the end; ownerless `BossProp` DEBRIS; `-Pautoshot=wildgiant` (dig, stand, a side-on walk, every act). **On its legs** (synced `walker()`, set in `wake`; the boss's giant stays waist deep): pelvis + `FEMUR/TIBIA` legs, waist `STAND` up, `crouch`/`bend` (radians at the hips) per act from `keys` curves so its hands reach the ground; `pelvis()`, `torsoUp/Forward`, `hipJoint/knee/ankle/foot` shared both sides; `tickFeet` (both sides) plants feet and steps past `STEP_AT` (arc, quicker when running; server `landed` = thud, shake, 8% stomp), rises out of the ground left knee first (`riseT` = RISE_T + `STAND_T`), feet pulled under in SINK; hands hang (`handRest`), `groundRest` = the old floor rest; legs solid (`WildGiant.legs`); La Pisada `STOMP` (appended act 14: `stomp(i, at)` reuses DATA_GRAB_TO/HAND); swipe radius ≤ 28. Renderer: torso in the trunk frame (`F/U`), `Skeleton.legs/leg/foot` |
| La Mano HUD/camera | `client/GiantGrabHud` (struggle: jump → `PaponNetwork.Struggle`), `Cinematic.giantGrabShot` (outside camera while held, `pullIn` keeps it off walls) |
| The fight's cutscenes on the Cinematic Engine (2026-12-23) | the original shots, unchanged (the user went back to them; the reshoot, `claude/fight-cinematics`, is in history only, merged with nothing taken): `client/Cinematic` still works out every shot and eases its marker, `client/FightScene` (a scene the client runs itself, engine 1.8+) stands the engine's camera on that marker every frame. QTEs, the duel, the dance and La Mano's fist keep the marker; no engine (or an older one): the marker, as before. The engine is its own repository since 1.9 (`../CinematicEngine`; `./gradlew install` there puts its jar in `libs/`; Papon, Groid World and it ship together: its network version changed). New cutscenes: films, `../CinematicEngine/docs/SCENE_FILES.md`. `FightSceneTest`: same picture to 0.02 degrees |
| Cutscenes, shake, music, bar, night, fog, sky | `client/{Cinematic,ScreenShake,BossMusic,BossBarRenderer,NightLight,PotatoSky,MuertosSky,MuertosArena,BlurFx,ClientEvents}` |
| **Fight cutscenes being remade (2026-12-23)** | **start at `docs/FIGHT_CUTSCENES_HANDOFF.md`** (what is locked, what is built, what is next; update it with every change), script `docs/superpowers/specs/2026-12-23-fight-cutscenes-design.md`, storyboards `tools/fight_board.py` |
| Credits (2026-12-24) | between his death and "3 Days Later": `credits/{Credits,PlayerStats,CreditsScene}`, `credits/client/CreditsScript`; pictures and *Amor Eterno* from `tools/gen_credits.py`; the four players' vanilla counters + Groid's ledger read live; `/papon credits [tick]`, `-Pautoshot=credits` |
| Fight cutscenes drawn without the game (2026-12-23) | `tools/fight_draw.sh [truck|apology|guardian][:STATE@a-b]` (about 30 s): the real `Cinematic`, `BossModel` and `BossFace` run on stand-ins (`src/test/.../fight/{Cast,Story,FightDraw,FightSets}`: `Story` = the server's blocking, add scenes there), drawn by `tools/fight_draw.py` to `build/fight/<scene>_sheet_N.jpg`; `<scene>_shots.txt` lists every shot with `!` complaints. No particles. Look at the sheets before and after touching a shot |
| Finale: walk-throughs and continuity (2026-12-25) | `tools/finale_through.py` after `finale_sim.sh`: bodies through furniture, walls, each other; things that pop in or out of a shot. Run it after moving anybody or anything. `docs/FINALE_HANDOFF.md`, "0-solid" |
| Finale animations retouched (2026-12-25, not in game) | `gen_finale_anims.py` "the retouch": `played()` rows, `g_mc_*`/`g_fling_*` (a clip for each announcement), `RETOUCHED`, `LONGER`, `ALIVE`, `tail_on`; `acting.weight`; `gen_band_anims.in_hand` (the trumpeter's trumpet in his hand): `docs/FINALE_HANDOFF.md`, "0-retouch" |
| Finale touch-up (2026-12-25, not in game) | `Show.{moon,hung}` (moonlight, a lamp on whoever a take marks), `Look.played`, `Rope.KEEPS` (the altar), the maestro's beat (`MAESTRO`, `Room.maestro`, `fin_maestro`), captions whole again (`client/Captions`): `docs/FINALE_HANDOFF.md`, "0-touch" |
| The ending filmed in the game (2026-12-26) | `-Pautoshot=play` to watch, `play:film` to film (silent while it does) (`client/dev/{Play,Film}`: phase four, the fight's three stages, death, credits, finale, scene 8, pillow, a taco, in one go; the picture to `run/film/game.mp4`, the game's own sound to `game.wav` by OpenAL's wave writer), cut into parts by `tools/game_film.py` |
| Title cards and captions (2026-12-25) | `tools/title_cards.py` -> `client/{TitleCard,TitleCards}` (four names, a letter a piece; `tools/title_preview.sh` without the game); `client/Captions` = "Papon: whole line" in every cutscene, the singer is **Maestro**: `docs/FIGHT_CUTSCENES_HANDOFF.md` |
| The taco stand's pictures (2026-12-25) | `tools/tacos.py` (item icons, menu board `gui/taco_menu.png`), `end_taco_<kind>` in `tools/end_props/src/model.py` (the one you ordered, in his hand: `TacoVendorEntity.taco()`), `client/TacoMenuScreen` |
| How to film a cutscene, in any project (2026-12-25) | the `filming-cutscenes` skill (`../CinematicEngine/skills/filming-cutscenes`, linked into `~/.claude/skills`): what this fight taught, without this fight in it. A lesson that holds elsewhere goes there too |
| What only the game shows (2026-12-25) | his death filmed there (`-Pautoshot=scene:guardian+death:5`): the list of what the simulator cannot see, with the fixes, is in `docs/FIGHT_CUTSCENES_HANDOFF.md`, "What only the game showed": scenes 3 to 6 and 8 filmed and put right the same day (`boss/SceneClock` = his clips on the scene's clock, `BossRenderer.Facing` = his wings lit from in front, `Cinematic.bandCaptioned`). `client/Stopped`: particles, block textures and block sounds stand while time does; `client/FightLight`: scenes 2 to 8's sheets and glows, as bright as the simulator draws them |
| The simulator draws on the GPU (2026-12-25) | `tools/fight_gpu.py` (the canvas: each picture written down in a file shared with a drawer of the worker's own) + `tools/metal/{draw.swift,draw.metal}` (Apple's Metal; `swiftc` builds `build/fight/metal/drawer` by itself). About 0.05 s a picture against 1 s, the same picture to a level or two; `--cpu` or `FIGHT_DRAW=cpu`: the old way (`finale_raster.py`; other machines fall back to it). A change to how something is filled or graded goes in both: `fight_draw.Canvas/grade` and `draw.metal`. The finale's animatic is still drawn on the processor |
| The tequila (2026-12-24) | `PaponBossEntity.tickChug`, `Cinematic.{tequilaShot,yourTurn,doubles}`, `boss/TequilaCues`, `gen_boss_anims.b_chug`, `tools/cantina.py` (two empty glasses, their pieces, the thrown bottle): `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 2 as built" |
| The fight's critic and sound (2026-12-24) | `fight/TruckCritic` (the engine's critic on the truck and the tequila, sync and silence rules; run by `tools/fight_draw.sh truck`, his whole entrance as one scene, must PASS), `boss/TruckCues` (every sound of the scene, for the game, the clip and the critic), `tools/fight_sound.py` (clips get their sound). Rules for the next scenes: `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Every scene from now on" |
| The knockdown and the arrival (2026-12-24) | `boss/{SaltScene,SaltCues,WakeScene,WakeCues}` (one clock each: P2_KNEEL → P2_SCREAM, P2_ARRIVE → P2_COUNT), `client/{SaltFx,WakeFx}`, `Cinematic.{saltShot,callShot}`, `BossFace.{SALT,CALL}`, `tools/gen_salt_sounds.py`, `@clean` in `gen_boss_anims.py` (`fight_body.clear`: arms kept out of him); `docs/FIGHT_CUTSCENES_HANDOFF.md`, "The knockdown and the arrival as built" |
| Scene 3, his apology, the whole house, one girl (2026-12-24, fourth version) | `boss/{AuraScene,AuraCues}` (one clock over `P2_APOLOGY → P2_HYPE → P2_ROSE → P2_RESUME`), `client/{AuraCrowd,AuraFx}`, `Song.OPENING` (the guitar's intro round and round, the chorus kept for the fight; same list in `gen_boss_voice.py`), `SongPlayer.guitarLoop` (all thirteen play along with it: checked by `tools/fight_band.py`), `BossFace` mood tables, `CrowdSounds.stadium`, `fight/AuraCritic`; `tools/patch_line.py` re-says part of a built line; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 3 as built". No player model in scenes 3 to 6 |
| Scene 4, his song to GO (2026-12-24, second version) | `boss/{GodScene,GodCues}`, `client/{GodFx,GodShow}` (`GodShow`: the eruption, the sun on the sand, the bolts, the drift, in `AuraFx`'s pieces), `CaravanRenderer.{scene,wheels}`, `BossFace.GOD`, `Cinematic.godShot`, `tools/gen_god_{props,sounds}.py`, `tools/god_props`; his strums turn him gold, his song runs on to `ascend.fist`; the stands silent while he plays (`noise`), their arms and turns `wild/sway/crest`; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 4 as built" |
| Scene 8, his ghost opens the truck (2026-12-24) | `boss/{ShopScene,ShopCues}`, `client/{ShopFx,VendorRenderer}`, `Cinematic.openShot`, `TacoVendorEntity.open`, `tools/gen_chef_ghost.py`, `/papon shop`; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 8 as built" |
| The critic for any scene (2026-12-24) | `fight/{SceneCritic,Scenes}` (test sources): a scene is a table of panels, sounds and punches |
| Checks for his clips (2026-12-24) | `tools/fight_body.py <clips>` (arms and props through him or each other; also `hands`/`holds`: arms keyed by where the hand is, in rig px), `tools/fight_seen.py <scene>` (an arm or a prop between the camera and his face), `tools/zfight.py` (faces in one plane; `geo_util.settle` fixes them), `tools/fight_strip.py` (a stretch of a clip as a page) |
| Fight cutscenes filmed in the game (2026-12-24) | `-Pautoshot=scene:<truck, apology, open, god, tale, guardian, death; a+b+c:5 for several>` (`client/dev/SceneShots`: frames, every sound's loudness), then `tools/fight_game.py`: the game above, the drawing below; it always enters by the real way (`guardian` plays all of scene 5 first, not filmed; `death` = the last blow in the dead's bowl) and judges itself: `[check] <scene>: PASS/FAIL` in the log (every state played, the band up and each of its lines heard, the muchachas drawn, the camera on, the dark really black); `client/KeyLight` lights his face |
| **The fight's hours (2026-12-26, the user: "it should be daytime... dusk when we are in his phase 3 and night in phase 4... cut it out with the fake clouds")** | `boss/Dusk` (`at` = how much dusk, `dark` = night; the sky's pieces, no painted clouds, shared with `tools/fight_draw.py`), `client/DuskSky` (render-only clock: by day the hour it began, held; the dusk comes under his blackout, `GodScene.night`), `NightLight`. Overrides every older line about dusk or daylight |
| The truck shut at night (2026-12-26) | `VendorState.{CLOSED,OPENING}` (12000 to 23800, never the friendly one), `TacoVendorEntity.{closingTime,shutter}`, `VendorRenderer.shutter` (mesh `finale_end_shutter`, painted in `tools/end_props/src/model.py`), Papon sleeps beside his place in line (`WanderingPaponEntity.{inLine,closedTicks}`); `-Pautoshot=closed` |
| Equal stats, death, reset (2026-12-26) | `fight/{Fight,FightRules,FightMath}`: everybody in the fight has the same health, armour, speed and damage a second whatever the pack gives them (`config/papon-fight.json`), no lifesteal, totems stay; dead = a real spectator over the arena (`client/OutView`), back after 30 s; nobody left = `BossState.REMATCH`, his last line only, the phase from its start. Every scene is seen by the dead too: `PaponBossEntity.laidOut` (the truck's set, synced), `FightScene.hides` (no strangers in the picture). Damage is out of 40. `-Pautoshot=even[:reset]`, `views[:one,knockdown,two,god,three,guardian,four]` (camera on, he in the picture, tick by tick), `bot[:seconds[:skill]]` (a player that plays it, logged) = `client/dev/FightBot` |
| His kitchen: phase one's three new moves (2026-12-26) | `boss/Cocina` (states `TROMPO`, `ORDEN*`, `SALSA*`: when, what, how hard), `boss/TrompoEntity` (the spit: counted in blows, `carry` = where it is in his hands by the clip's clock, a blow in the last `PARRY` ticks before a cut sends the slab back: STAGGER once a spit), `boss/SalsaFloor` (= `tools/gen_salsa_floor.py`: change both), `BossProp` PASTOR/HALF/SALSA_FLOOR, `client/{TrompoRenderer,GroundPaint (a picture laid on the ground block by block),Held (bell, bottles)}`, props `tools/fight_props` + `gen_fight_props.py`. Look: `-Pautoshot=moves:TROMPO,ORDEN,SALSAS[:every]` (any phase-one move: from your eyes, then from outside, damage logged) |
| The taco line alive (2026-12-26) | `client/NpcFace`, `tools/{npc_face,mesh_eyes}.py` (lids, eyes, mouths of the Papons in line, Don Pollo, Reviewbrah, Gerbin, EDP445, Chugs), one crew a window (`TacoVendorEntity`), `-Pautoshot=line[:edp445,...]` |
| Why everybody is capped (2026-12-26, the user's wording) | `BossState.WEAK` out of ROAR, the first time only (`again`: a reset skips it): the flick of his hand, golden rings, "What's wrong, amigo? Feeling... weak?", the smirk, then the title card (it lay over his mouth when it came with the roar). `tickWeak`, `Cinematic.bossShot`, `b_weak`; the take is pinned (`PICKED/CUT/FROM`) |
| His guard's answer (2026-12-26) | phase one: GUARD, then `RIPOSTE_WIND` (0.6 s: coiled behind the blades, glint, his line fixed after 6 ticks, back open), then RIPOSTE; phase two still answers at once. Drill: `drill:GUARD` hits the guard itself (0 of 12 land). WINDED drops El Trompo's rolling slabs. No on-screen message about equal stats (the user: corny) |
| Phase one's rhythm (2026-12-26) | three moves, then WINDED 2.5 s at double damage (`PaponBossEntity.PUFFED`), a breath of 12 to 22 ticks between moves; tuned with `-Pautoshot=bot:240:2` (sees 80% of what it knows): 25 to 110 s a life, he loses 0.09% a second (phase one would take it 4.5 min: a person has to hit him about twice as often for the 2.5 to 3 the user asked for) |
| Phase two in his ring (2026-12-26) | `boss/Ruedo`: the user's six: La Corrida (bull in four settled runs; into the wall = dazed, into HIM = `gored`: 2.5% and MAREADO), El Molcajete (pestle he rides, grinds after you, slow to turn), La Lluvia de Sal (pillars, then a 42% light: `shaded` = behind one), Las Banderillas (go off in the order they fell), El Remolino (then dizzy: MAREADO 70 t, x1.5), El Rallador; props `tools/arena_props` + `gen_arena_props.py`, `client/RuedoRenderer`, cape and grater in `client/Held`. His shared moves have phase one's settled lines and marks there too (`ascendedFight()`, not `isPhaseTwo()`, picks the old quick versions), blows at full strength (the x0.7 is phases three and four only), four moves then WINDED. A pull on a player goes by `drag` (`PaponNetwork.Drag`), never `hurtMarked` each tick. Test: `-Pautoshot=drill2:|moves2:|bot2:` (the test player's sense of the sand: `client/dev/ArenaBot`). Not picked by the user: La Lotería, Las Gradas |
| Phase two's brawl (2026-12-26, the user: "brutal", more combos, close combat, car attacks) | `boss/Bronca`: El Aletazo (wings: form clip `p2_form_aletazo`), El Rodillazo, El Puño de Puré (mesh `puno`, `client/Held.fist`), El Vanazo (the van for a bat: `hold(t)` = where it is, clip `vanazo` on the same ticks, `CaravanEntity.tilt`), El Surf (rides the roof: `CaravanEntity.ROOF`). Strings: `PaponBossEntity.comboDue` (3 blows, 4 hot; a string is one move to his wind; quick starters SWIPE/UPPERCUT only begin one), `press` (x1.1, hot x1.2), `hot` (< 62.5%: every old attack has a second half), `tickHouse` (the stands join in), `VAN_GAP` 340. Every line of his is fixed (`way`) 13 to 16 ticks before it lands: his yaw drifts by itself |
| La Corrida's bull (2026-12-26, remade) | `Ruedo.bull`: PAWS, RUNS_AT, SKIDS (missed you: round and again, 2 or 3 times), REARS / HOOKS (you stood by it), DAZED (only a wall behind you); aims where you will be, he throws fries meanwhile; `RuedoRenderer.toro` acts it by the same numbers |
| No "ding" (2026-12-26, the user) | the cues `tell`/`tell_heavy` are only the glint now, no sound with a red mark |
| Voice lines to remake | `docs/VOICE_LINES_TO_REMAKE.md`: add to it, **run Modal once for all of them, when the user says** |
| Quick time events (2026-12-26) | `client/{QteGame,QteGames,QteClient,GuitarDuel,DanceOff}`, look by phase (1 truck, 2 potato, 3 Mexican, 4 dead: `tools/gen_qte_ui.py`), random keys (`QteGames.Keys`) for the old fires; `-Pautoshot=qte[:kind/phase,..]` |
| Phase three overhauled (2026-12-26, the user: "completely overhaul", "a lot more brutal", Mexican and sun themed) | **A brutal onslaught, no simple line attacks, but every hit can be got away from (the user: "dark souls level", "THE final boss of the modpack", "not 100% you always get hit"; a mark's radius = the damage's, about 16 to 22 ticks to leave 3 blocks)**. The sword cuts are as the user approved them ("the sword cuts are good"): the test player never gets out of them, ask before touching. `boss/Espada` = El Machete del Sol and Relámpago (P3_MACHETE, P3_FLASH): strings of cuts, quick and held, a leap if you run, blinks to where you are going; each blow two clips (`sol_<r|l|spin|down>_w` held, `sol_..`), picked by the synced `act()`. `boss/Sol`: El Zapateado, La Lucha (off the ropes and round after you, then the elbow), El Látigo (jump the whips), La Piedra del Sol (his whole ring is the calendar stone, fields light up and go; `client/SolRenderer`, picture `tools/gen_sol_floor.py`), Los Soles, El Nopal, El Martillazo (the Skyline for a hammer), and the onslaught under all of it (`gaze`: bursts ahead of you, suns, cactus shutting you in, fire across the ring). `boss/Jarana` = bursts and blooms. Strings of 7 or 9 (`GOD_LINKS`), `press()` 1.35 / 1.5 fury, full strength (`goldFight()`; only phase four keeps x0.7). Sounds `tools/gen_sol_sounds.py` (`boss.sol_*`), props in `tools/arena_props`. The duel: three verses, faster each, held strings, the sun in your eyes (`GuitarDuel`). `-Pautoshot=drill3:|moves3:|bot3:` |
| Phase one's blows (2026-12-26) | clips `tools/gen_boss_anims.py` with `tools/fight_acting.py` (`poses`, `fought`), looked at with `tools/move_view.py`; `SceneClock` keeps them on the server's hits; cues `tell`/`tell_heavy` = the glint (`client/BladeTrail`: star, and the wake off the real edge of what he swings), sounds `tools/gen_fight_sounds.py`, pictures `tools/gen_fight_fx.py` |
| Scene 5, he just says it: scar, the singer's glasses, Ignis's head, sits on the stage's edge under the empty throne, coupon, Moctezuma, moon (2026-12-24, third version; the user: no prophecy art, **he never sat on the throne**) | `boss/{TaleScene,TaleCues}`, `client/TaleFx` (the coupon, and the mesh/glow drawing scenes 6 to 8 share), `BossFace.TALE`, `Cinematic.taleShot` (panels 520+; `aside`: he is left out of the singer's close-up), scar bones `scar_a/b/c`, `BandState.AGAPE`, `tools/gen_tale_{props,sounds}.py`; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 5 as built" |
| Scene 6, the call, the souls, the dark, the Final Guardian, the bow, the serpents, goodbye, the muchachas (2026-12-24; up to the smirk rebuilt the same day: emotion in his voice, his band frightened in five shots, whimpering (`GuardianScene.CRIES`), the crowd silent but in its own shots (`noise`), his heartbeat in the dark, streaks and two pairs of eyes and never him, the explosion; **he never screams**, no "ten thousand years", no "I can feel every one of you") | `boss/{GuardianScene,GuardianCues}`, `client/GuardianFx`, `AuraCrowd.guardian`, `BandState.{DREAD,TAKEN,GIVE}`, `BossFace.GUARDIAN`, `Cinematic.guardianShot` (panels from 600), `tools/gen_guardian_sounds.py`, simulator `fight/Dead`; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 6 as built" |
| Scene 6 after the smirk (2026-12-24, fifth version: night from the moon on, `COME ON!!! SHOW ME A GOOD TIME!!!` last, the music never stops) | `boss/GuardianBand` (his band's pairs, hugs, lines `SAID`), `client/MoonFace` (the moon's jaw and teeth; throat `gen_sky.py --throat`), `tools/duo.py` (the dance: one set of sums for both their hands), `GuardianScene.{LOOPS,run,deep,party,his,hers}`, clips `gen_band_anims.py --goodbye`, `gen_salsa.duet`; the band's lips are Rhubarb's (`MariachiModel.talk`); the house loud from the bow on, ducked under him only; pairs of heads stand side by side, never face to face |
| The serpents' heads and entrance (2026-12-24) | `tools/serpent_mouth.py` (run last by `gen_serpents.py`: hinge, teeth, skin at the corners, tongue; Ouros has one eye a side, **Boros, the gold mask, has none, nor brows nor nostrils: the user**), posed by `SerpentModel.gape` (same sums: change both; game, simulator and death scene all call it), `SkySerpentEntity.jaw`; look: `tools/serpent_view.py out.png ouros,boros 0,0.5,1 35:12,0:-5`, flicker: `serpent_view.py fights`. `GuardianScene.LANE`: each comes out at its own side of the moon's mouth (one had the other's body in its jaws). Sounds `boss.cine_serpent_*` (`gen_guardian_sounds.py`, `--events` for sounds.json only): reach 512, the camera is 170 blocks from the sand up there (at 128 the roars were silent); `SoundMix` puts them under his lines. Roars = the user's recording (`tools/src/serpents/roar.mp3`, gitignored), fight too; their names and "Come down" `tools/call_names.py`; the moon stands still in P4_BOW/P4_SERPENTS (`GuardianScene.moonStands`); `bares/SNAPS/thrash`, `GuardianFx.breath` |
| Scene 7, his death (2026-12-25, sixth version, about 6:54, `boss/Ruin` = what the serpents tear down until the dawn, `tools/credits_clip.py` = the credits for the clip: on his back, the crawl, flat on his face, the maestro in slow motion, the warrior in your shape and the serpents in the smoke, the serpents wrecking the bowl, he points, the slow climb, his turn in three heaves, the pulse and **everything 100% still**, the spiral, the shockwave, the steps sinking away, the maestro in tears in front of him, one Papon standing to call his name and then the whole house, the count-in on the song's beat, his blood into marigolds past your throne, hats off, petals, the coupon and key under them; no scream, bloody but no gore) | `boss/{DeathScene,DeathCues}` (`lag/clock` = slow time, `still`, `wave`), `client/{DeathFx,DeathAir,Wounds,Tears,EndPose}`, `BossFace.END`, `Cinematic.deathShot` (by `"STATE:beat"`), `tools/{gen_wounds,gen_end_props,gen_end_sounds,death_board,voice_tags}.py`, simulator `fight/End`, whole clip `tools/fight_long.sh`; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 7 as built" |
| What the stands wear and hold (2026-12-25, **locked by the user**) | `tools/fan_gear.py` (run last by `gen_band.py` and `gen_muertos.py band`): the original sombrero, cap and foam lump (a potato now) in their old shapes, painted clean, and new maracas and flag stick; `ColiseumCrowdRenderer.{grip,hold}` stands them up in the fist (same sums in `fight_draw.py`, `fan_view.py`). The user: original shapes only touched up, **no letter on the cap**; rejected: domed cap, cheese wedge, taco, cut-out brims, checkered weaves. Look: `tools/fan_view.py out.png [--hats] [--dead] --mod` |
| The maestro's microphone and sunglasses, the tequila glasses (2026-12-25, not in game) | `tools/instruments.py` `stand/boom/ribs` (the boom is solved from the post to the head's yoke: the head hung in the air before), `shades` (arms outside his head, lenses inflated off his eyelids), `mesh` (the coro's hand mics); `tools/cantina.py` `cup` (4x5x4). Papon wears no glasses anywhere. After `gen_muertos.py band` also run `gen_wounds.inks('mariachi')`, or the tears lose their colours (rows 252+) |
| What the other Papons wear and hold (2026-12-25, not in game) | `tools/wares.py`: tacos (two shell sides, the filling between), the line's and mourners' hats (= `fan_gear`), the wandering Papon's hat, backpack, spatula, shaker, Jarritos, Gerbin's kitchen, Don Pollo's drumstick and phone; `wares.patch(rig)` runs last in `gen_{model,vendor,customers,gerbin,finale_mourner}` (after `gen_vendor` also `gen_chef_ghost.py`); its colours also paint `gen_items` `jarrito_texture`/`chancla_texture`. EDP445's and Chugs' tacos are their own (mesh sheets) |
| His throne and the stairs to it (2026-12-25, **locked by the user**, not in game) | `tools/end_props/src/model.py` `throne/frost/step/landing` (`gen_end_props.py`): ancient Aztec in gold, after Moctezuma's throne and feather headdress: `him` = the real Papon head texel for texel (`cast` from `papon_base.png`) in the `sun`, `plumes`, `serpent` arms, `rack` of small Papons, a sack on the seat, simple block potatoes in the cups (`spud`). The user: **the face must be the actual Papon**, golden, **old in style but in use: never ruined** (no moss, cracks, missing gold), potatoes simple. No outlines or bevel frames. Under it `Coliseum.box` puts only `arena_barrier`; snow on it = `end_frost` (refit when its shape changes). A step is as deep as `DeathScene.TREAD` |
| The stands' faces (2026-12-25) | `tools/fan_face.py` (the mariachi's mouth rig on `arena_fan`, lids, eyes, tears; run last by `gen_band.py`, `gen_muertos.py band`), `client/FanFace`; never repainted faces (the user) |
| Boss rendering/face | `client/{BossRenderer,BossModel,BossFace,BeamRenderer,PropRenderer}`; item-model props drawn opaque (`PropRenderer.drawSolid`, also `TumbleRenderer` and Ignis's head: `renderStatic`'s translucent sheet showed them see-through); `BossRenderer.eyePos` scaled (his eye beams left from his chest) |
| The dead's skins, wings, props (2026-12-22, after many rounds with the user) | `tools/calavera.py` (sugar-skull painter shared by `gen_muertos`, `gen_muertos_papon`, `gen_salsa`; the user's rules: bone **boney, never white**, the old marigold/pink round the eyes and purple highlights, small heart nose, sockets and 2x2 pupils exactly where they were, brown brows, his hair and sprouts kept, **his mouth rig never touched**, no black marks on limbs). Muchachas wear Act IV's outfit (`gen_finale_mourner` `tier/crown/makeup`). Dead fans: three hat colours (`arena_fan_muertos[_1,_2].png`, a pass each in `ColiseumCrowdRenderer`). Wings (gold form, ghost, dead): feathers longest by his body, shorter to the tip, the same picture on both faces (`gen_ascended.wing_segment`, `relics.wing`). Props: `tools/gear.py` + `gen_weapons.py` (phases one to three, packed into free rows 188+ of the boss sheets, **patches** `papon_boss.geo`), `tools/relics.py` (hammer, bow, headdress), `tools/getup.py` (what he wears in phases one and two: apron, toque, mustache, butter, fry crown and wings, **original shapes and colours, only repainted: the user rejected new ones**; the vendor's hair copied from the boss's; the heckled vegetables, waves, masher), `tools/rations.py` (potatoes, fry, burrito, sprouts, tequila item, foil potato), `tools/instruments.py` (the band's instruments, mics, chair and his stolen requinto, patched into rows 200+ of `mariachi.png`; pivots, necks and strings stay where the hands are solved). Order: `gen_band` → `gen_vendor` (calls `gen_weapons.patch`) → `gen_weapons` → `gen_ascended` → `gen_muertos band` → `gen_salsa` → `gen_muertos_papon` → `gen_finale_ghost` |
| Elbows (2026-10-06) | ascended/muertos arms: `fore_r/l` bones (forearm, cuff, fist) hinged at `gen_ascended.FORE_PIVOT`, children of `arm_*` (not the mesh: no shear); `BossModel.forearm` slides/stretches them with `arm_*_mesh` every frame (animations unchanged), `bend` blends two-segment poses (`gen_boss_anims.guitar_bent` → `STRUM_*`, `BENT_*`): the serenade, the duel, P4_GIGANTE, and any animation resting a hand on the guitar (`restingOnGuitar`, by closeness to the straight pose). `phase-one papon_boss` has no forearm (falls back to `set`) |
| QTEs | `client/{QteClient,QteScreen,GuitarDuel,DanceOff,QtePlayerPose}`, `network/PaponNetwork` |
| The band's hands, eyes, voices in every scene (2026-12-24) | `client/BandHands` (after every clip: hands on what they hold, arms round him, instruments off his face unless he plays), eye bones `tools/band_eyes.py` + `MariachiModel.gaze`, `GuardianBand.{heard,yields,glance}` (their lines at your ear, stands and song under them). Checks: `tools/{band_body,band_lips,band_view}.py`. The singer's glasses drop at the scar and stay off in everything after (`MariachiEntity.bare`, `bare` in the simulator's frames). The finale's trumpeter (`actor()`) is left as he was |
| Band/crowd client | `client/{MariachiModel,MariachiRenderer,BandPoses,ColiseumCrowdRenderer,CrowdSounds,SongPlayer,FlagFireworks,VoiceDuck,SoundMix}` |
| Pillow | `item/BodyPillowItem`, `entity/BodyPillowEntity` (synced `DATA_POSE` SLOUCH/EDGE, `Act` HUMP (plank)/FLOOR/LIFT/BEHIND/SIDE_BACK/SIDE_KNEES (side from `approach`, synced `DATA_SIDE/HALF`), eased `down`/`lift` (renderer blends place/turn/shape), rider eye heights via `EntityEvent.Size` in `CommonEvents`, jump = `PaponNetwork.PillowSwap`), `client/{PillowMesh (fold + knee),PillowItemRenderer,PillowLayer,PillowClient (rider pose = `RIDE` arm pose set in RenderPlayerEvent.Pre),BodyPillowRenderer}`; `-Pautoshot=pillow`. Clicks on her or her bed handled at HIGHEST in `CommonEvents.onPillow*` (Carry On ate empty-hand sneak clicks; blacklisted too), punching the bed takes her back |
| Makima (2026-10-07, overhauled) | the user's FBX (`tools/src/makima/`, gitignored, Mac only) → `tools/makima_fbx.py` (Blender dump) → `tools/gen_makima_mesh.py`; **without the FBX it recovers the rest geometry from the built `meshes/makima.json`** (positions/UVs/triangles never change, only the rig). Rig: torso>spine>chest>neck>head>braid>braid2>braid3, chest>breast_l/r, tie, shoulder(clavicle)>arm>forearm>hand, torso>leg>shin>foot; weights: hard labels (shirt by **geodesic distance from each cuff**: her forearms cross in front of her chest; trouser legs split by connectivity below the crotch: her right leg crosses over; thigh/shin by the knee's plane), heat-diffused over the surface (`SIGMA`), knee/elbow blends sharpened, bust ellipsoids, 4 influences (`SkinnedMesh.influences`). Locators: crotch/seat/lap, mouth/eyes, finger/toe, braid/tie tips. `tools/gen_makima_anims.py`: two-bone IK arms *and* legs (`chain`, `kneel`, `plant`), braid/tie hung toward the ground (`hang`, `dress`), each pose placed so her crotch/seat/lap meets the rider's hips (`RIDER` = `MakimaEntity.FIT`: keep in step); `idle`, `walk`, six positions. Preview without Blender or the game: `tools/makima_view.py out.png doggy carry views=side,34` (software raster, Steve where the rider goes). `entity/MakimaEntity`: `Position` STAND/MISSIONARY/DOGGY/BENT/COWGIRL/REVERSE/CARRY (ordinal), `Fit` (rider hip at/up, tilt, legs), synced tempo (`TEMPO`/`HEAT`, W/S), heat (`PostNutClarityEffect.hump` fraction), climax (`CLIMAX` frantic then `CLIMAX_HOLD` held, then `finish`), stroke clock (`stroke(partial)`, both sides; stroke sounds client-side), follow mode (sneak + right-click, `FollowGoal`, walk anim speed-matched), culling box inflated off STAND. `client/MakimaRider`: rider body from the fit (`body`, `pose`), first-person camera moved to the body's eyes (`Camera.setPosition` `m_90581_` by reflection in ComputeCameraAngles), third person orbits the pair (scroll: orbit / first-person zoom), keys (W/S, 1-6 via `PaponNetwork.MakimaControl`; jump `PillowSwap`), heat HUD replaces her mount hearts, climax flash. `client/MakimaRenderer`: CPU skinning (4 influences), stroke motion per position, springs (`Jiggle`: braid chain, bust, tie), drool strands/drops/puddles (`Drool`, world space off the head's tracked matrix), hearts kept out of the camera. Every pillow thrust (hand or bed) has 1/5000 (`AWAKEN_ODDS`, `-Dpapon.makima.odds`) to become her (`MakimaEntity.awaken`). `-Pautoshot=makima` (six positions, climax, follow, pillow awakening) |
| Makima face + arms (2026-10-07) | `tools/makima_face.py` (from `gen_makima_mesh`): the whites are painted inside deep sockets, irises/lashes/crease/brows are decals; per eye an upper and lower **lid sheet** over the socket's opening (tracks per column, rim to rim, never behind the iris anywhere it looks; row 0 lifts to the `cap` the lash hid; uv's = the face's own skin above/below), lashes ride the lid edge (`followers`), morphs `smile/open/brow_worry/brow_down/brow_raise` (open = jaw in the mouth's lens + a mouth sheet), a translucent `blush` run, irises on virtual bones `eye_l/eye_r` (not in the geo); mesh `base` = the model's own counts (`recover` reads only those). Fingers `tools/makima_hands.py`: five tubes split by geodesic distance from the wrist, three bones each, `hands` curl/spread axes (rig coords, +angle curls). Shoulders: planar blend `SHOULDER_BLEND` (surface diffusion left armpit flaps); elbows blended wider. Anims: `GRIPS` per pose (`hands()`), collarbone takes part of each arm swing (`SHRUG`). `client/MakimaFace`: `Rig` (parsed from `SkinnedMesh.extras`), `State` per entity: `Mood` (CALM, NEAR, LOOK = her stare when you look at her face ~0.7 s: heavy lids, smile, head tilted 15 deg + chin down, eyes up at you, blinks rare; PLEASED on mount, PLEASURE by heat/tempo + stroke pulses, CLIMAX, DAZED, AFTERGLOW, WAKING: she opens her eyes when she appears), blinks, darting gaze, tilt spring; `-Dpapon.makima.face=<mood>`, `-Dpapon.makima.blink=true`. `MakimaRenderer`: face applied to rest positions, **dual quaternion skinning** (`skin`), `aim` (camera into head space), finger `clench`. Preview: `tools/makima_view.py out.png idle views=close,eyes face=look|blink|smile:1,lid_up:0.5 gaze=1:0.5` (DQS, stored normals). `-Pautoshot=makimaface` |
| Makima's look (2026-10-07, the overhaul: "the best-looking ... Makima", "body proportionality") | `gen_makima_mesh.reshape()` before rigging: `hips()` (2026-10-07, from the user's reference: hips widened, high round cheeks pushed out past the small of her back, fold, cleft, waist cinched; one smooth field, arms left out), arms `UPPER_ARM` 25.5 / `FOREARM` 23.5 cm (elbow at the waist, wrist at the crotch), **rest pose lowered to an A-pose** (`ARM_DOWN` 42 deg: the level T ballooned every lowered shoulder; the shoulder's planar blend is measured in the model's level pose, `LEVEL_D`, or the side of her chest followed the arm), sleeves slimmed (`SLIM`), `face_tune`: nose in (`NOSE_KEEP`), eyes x1.1, mouth narrowed, bang tips over her eyes lifted 12 mm (lifting whole locks bared the scalp painted on her forehead). `toon()` at export: face normals bent forward/up off the head's middle (the game's top light left her lower face grey), hair's toward the head's roundness. `tools/makima_look.py`: the model's atlas kept in `tools/src/makima_atlas_base.png` (committed; `atlas()` rewrites it from the FBX) restyled every build: coral hair, procedural ringed gold irises with catchlights, warm ivory skin + flush, shirt off pure white with deeper folds, trousers' folds lifted, and `bake_hair` (the anime highlight ring baked from her geometry). Irises keep block light 11 (`MakimaRenderer.irises/eyeLight`). Stance: `gen_makima_anims.stand` (weight on her right leg, hands clasped low, shoulders down: `arms(..., shrug)`), head level (MakimaFace tilts it). `makima_view.py` lights as the game does (`light=old` for the former), `hide=hair`. `-Pautoshot=makimalook` (four sides, waist, face; day, shade, dusk) |
| Makima render (2026-10-08) | `tools/makima_scene.py` (`preview out.png`: the pose in software) + `tools/blender_makima_scene.py`: the user's reference remade in Blender, the game mesh posed (`TRUNK`, hands on hips, looking back over her right shoulder, braid swung out) and skinned as the game does; outfit as shells over her own surface (`outfit()` masks by bone/atlas quad, edges cut by bone planes `cuts()`): patent corset laced up the back (`lacing()`), thigh-high patent boots, gloves, jeans recoloured indigo; low back camera, backlit alley. Writes `tools/out/makima_scene.blend` (texture packed) + `.png` (gitignored); Cycles by default (`MAKIMA_ENGINE=eevee` stripes her smooth shading), `MAKIMA_SAMPLES`, `MAKIMA_SIZE`, `BLENDER` |
| Die Glocke (2026-10-07, no use yet) | `tools/gen_glocke.py` (16-gon rings of 8 boxes, **per-face UV** with hidden faces left out; drums `drum_low/high`, `glocke` trembles, `cable_0..2`) → `geo/entity/die_glocke`, texture + glowmask; `entity/DieGlockeEntity` (spawn egg, right-click runs it: synced `Active`, hit takes it back), `client/DieGlockeRenderer` (drums spun from the eased spin, glow layer dimmed by it, beacon hum `Hum`); `-Pautoshot=glocke`. `geo_render.py` reads per-face UV |
| Trash can (2026-10-07) | `block/TrashCanBlock` + `TrashCanBlockEntity` (six iron, `" I "/"I I"/"III"`), brushed steel with a blue face. Right-click opens `menu/TrashCanMenu` + `client/TrashCanScreen` (`registry/ModMenus`, GUI texture from the generator): one slot (`Bin`); shift-click `feed`s it, the waiting stack eaten first; a stack in the slot is eaten after `CHEW` 30 t (takeable until then). Eating pays XP orbs out of the lid (`xpPer`: 8 per full stack, 1 per unstackable; fractional `credit` saved); items players throw into its mouth paid too, hoppers (`Chute`) eaten for nothing (no AFK farms). Lid + happy face = `client/TrashCanRenderer` (baked `block/trash_can_lid`, `block/trash_can_happy`, `ModelEvent.RegisterAdditional`; `EVENT_EAT` sets `happy`, flaps the lid). `ModBlocks.isArena` excludes it. Assets `tools/gen_trash_can.py`; `-Pautoshot=trash` |
| Ending: the stand after every cutscene (2026-12-25) | order: death → credits → finale → scene 8 → Gerbin's pillow over the counter → free menu. `TacoVendorEntity.{reform,bringBack,after,order}`, `GerbinEntity.owe`, `boss/HostScene` (his work, on ticks), `client/HostPapon` (the vendor drawn as the boss's ghost: real face, voice), `PaponState.{OFF_DUTY,RESTING}`, `client/{TacoMenuScreen,ScreenFade}`; `/papon after`, `-Pautoshot=vendor`; `docs/FIGHT_CUTSCENES_HANDOFF.md`, "After it" |
| Finale "Last Call" (proposal 2026-12-13, not built) | **Picking it up: `docs/FINALE_HANDOFF.md` (§0: the user's 23 notes on Act IV, to do first), `docs/FINALE_ACT4.md` (Act IV's script as built, being changed).** `docs/FINALE.md` (Acts IV-VII scripted 2026-12-20, §8-§13; Act IV rewritten the same day as a goofy all-boss party, cheesy on purpose: the party, backstage, the show to *The Impression That I Get* (the last song; `tools/src/song/impression.mp3`, sections measured in §8) with the has-beens' blackout at its 1:55 drop, dawn and the cards; "Para Siempre" cut): he stays dead; 3 days later the four's ofrenda calls his ghost to their concert (his band hired with El Requinto backs them), a bar of every boss they killed (the crowd = the server's trophies); lines are the characters' own recorded ones where possible (§12 lists all 75); Cinematic Engine optional dep, `com.groid.papon.finale` |
| Finale Act I, the ofrenda (2026-12-17) | run in game and approved (camera exact per frame: `OfrendaCamera.board`; real particles `OfrendaScript.particles`; the van is not there, he summons its ghost: `OfrendaBlocking.vanForm`, `CaravanEntity.actorTint`; arms kept out of his body, elbows straight: `tools/finale_limbs.py`; his lines his plain voice, no vocoder or reverb: `gen_boss_voice.pick_finale`; nothing but players loads into `papon:finale`: `CommonEvents.onFinaleJoin`). One pure timeline: `finale/Ofrenda` (clock, `LINES`, `CUES`, `duck`, `night`), `OfrendaBlocking` (actors/props/photo/ticket by time; `pov`: shots out of his eyes leave him out), `OfrendaFace` (every face: his Rhubarb lip sync + moods, the mourners' per clip), `OfrendaFx` (blast, petals, trail, smoke, glints: no particles; drawn by `client/FinaleFx`), `client/OfrendaCamera` (takes + marks + size), `client/OfrendaScript` draws client-only actors (`Actor.draw`; clips asked for `BLEND` 3 ticks early: GeckoLib blends, then starts them), `OfrendaScene` only builds `FinaleSet` and ferries. Ghost = `finale_ghost` rig x1.3, blue, no legs (wisps), full bright, alpha 0.86. Photo skins + blue flames from `tools/gen_finale_props.py` (his own rig, never staring out: the user). Twelve mourners (`tools/gen_finale_mourner.py`). Animations `tools/gen_finale_anims.py` (`g_*` him, `m_*`/`m_*_c` them; never key a face bone). Lines `gen_boss_voice` `finale_*`, sounds `gen_finale_sounds.py` (`--crickets <file>` for the user's recording). Check offline first: `tools/finale_sim.sh [--self]`, then `python3.11 tools/finale_animatic.py [--draft] [--strip t,t] [--take a,b] [--frame T]`; keep its constants in step with the renderer. **`docs/FINALE.md` §5: the beats, the directing rules, where it stands** (not yet run in game) |
| Finale revamp (2026-12-19, "stiff, bland") | needs Cinematic Engine 1.5 (`Frame`, `Cam.drift/between/follow/push/punch/bank/dutch/ease`, `perform/{Gaze,Life,ClipDriver,ClipController}`, `sim/*` critic: `../CinematicEngine/docs/DIRECTING.md`). Act I's takes recomposed; `finale/Acting` (gaze ripples, breath, sway: additive rotations), `finale/Posing` (face + acting + dress shared by the game and the simulator). `tools/finale_sim.sh` also runs the engine's critic (`build/finale/critic_report.txt`, `FinaleScene`) and poses the actors by GeckoLib (`FinalePoses` -> `act1_poses.*`, drawn by the animatic). Every act passes the critic and the finale checks; Act II keeps no drift or shake (the user: "the camera shake is way too much"): lagged follows only |
| Finale Acts I-III shot again (2026-12-22, not in game) | `OfrendaCamera` `on/cabin/onVan` (cameras round his face), `early` grade, `Acting.layers` in Act I; pick cameras side by side with `tools/finale_try.py`. **`docs/FINALE.md` §5, top** |
| Finale Act II, the road (2026-12-17, simulator only) | same timeline as Act I (no fade between): `Ofrenda` from ROAD, `Road` (the van's drive solved per stretch to the set's marks, La Mano's carry and flick, the pig and its ghost, the chicken jockey, his turn/lean in the seat), `FinaleSet.roadPieces()` (pure: built by `road()`, read by the simulator; the hill `ground(z)`, the venue's shell), `OfrendaCamera.actTwo`, seat clips `gen_finale_anims.py` ACT2, viewers carried over the van (`OfrendaScene.follow`: chunks). New lines lay out from `Ofrenda.FALLBACK` until voiced. One van at his size in both acts (`Road.VAN_SCALE` = `GHOST_SCALE`, `OfrendaBlocking.Van`'s default; Act I's door marks `byVan`; the pig's ghost in the passenger seat, drawn before the see-through van), road lines unattenuated, Act II faces in `OfrendaFace`, the animals drawn in game from vanilla models (`OfrendaScript.road`, ghost pig `Tinted`), La Mano `client/LaMano` (= `tools/finale_mobs.hand`), animatic models `tools/finale_mobs.py`. **`docs/FINALE.md` §6: the beats and what is left** |
| Finale Act III, the line (2026-12-18, revised script, simulator PASS, voiced) | `finale/Rope` (cast, props, the carry), `Ofrenda` OUT…SHUT + `actThree` cues + `SAID` (the trumpeter: `voice.band.*`) (no music: he goes TO the finale, the four's concert; Skyvern and Nehemoth beats cut), `OfrendaCamera.actThree`, `client/LineCast` (the pack's mobs as client copies by id, vanilla stand-ins, their acts and legs by reflection; trumpeter `BandState.FIN_*`), `FinaleLook`. Dev run loads the pack's mobs: `./gradlew packLibs`. Simulator: chunked timeline, `--take`/`--from --to`; animatic `--cam`, `--clip`. `-Pautoshot=finale:<tick>` seeks. **`docs/FINALE.md` §7** |
| El Requinto (2026-10-19) | `item/RequintoItem` (SwordItem, no durability, Better Combat `weapon_attributes/requinto.json` = hammer; model/texture `gen_items.requinto_*`): given to every fighter at his death (`tickDeath`, after Gerbin's reward). Right-click strums and hires the next of the band (BandRole order, the singer first), sneak dismisses. `boss/HiredBand` (roster = player `PERSISTED_NBT_TAG` `PaponBand` {Hired mask, KO times}; formation `SLOTS` behind the owner's heading, clipped out of walls; buffs on the band's second: trumpets Strength, violins Regen, guitar Haste, vihuela Speed, Gordo Resistance, coro absorption top-up, all 13 = a level up + fire res + the grito (next hit x1.5 after a kill) + the count-in and Canción del Mariachi; Gordo naps after a still minute; flees 80 blocks from the boss: `p3_loco`), `boss/HiredMariachiEntity` (subclass of MariachiEntity, `hired()`; no pathfinding: walks straight to its slot, hops, teleports when stuck/far; never saved; KO by explosions/monster blows, back after `[requinto] knockoutSeconds`). BandState FOLLOW (appended) = `march_<kind>` (`gen_band_anims.march`). Boss/cutscene band queries skip `hired()`; `SongPlayer` plays a hired singer's song within 40 blocks (`[requinto] music`), FOLLOW included. `/papon band all|next|dismiss`, `-Pautoshot=band` |
| Finale: his entrances, Act III again (2026-12-23, not in game) | both entrances re-voiced and re-staged (`finale_entrance`, `finale_greet1`, new `finale_closeit`, `finale_fit`); the hoglin let in before him, `client/MobLine` clips, one forecourt with Act IV's (`Room.pole`, `Show.KEYS` outside). Record the line's mobs: `-Pmobcapture=tools/line_mobs.txt`. **`docs/FINALE.md` §7, fourth pass** |
| Finale Act IV, the show (~5:28, 2026-12-21, takes in the old V + VI; simulator + critic PASS, voiced, animatic with the user, **not drawn in game yet**) | he greets the room, announces the four, the whole of *The Impression That I Get* as a music video with the gags, the bar with Ignis and the blackout cut in. `finale/{Beat,Band,Horns,Puppet,Show,Room}` (`Horns`: the record's sax and trombone as two mariachi Papons, rigs `puppets/horn_*` from `gen_puppets.py horns`; the players' mouths = his lip shapes, `Beat.sing`, on their skins' own painted mouths, eyes and brows: `gen_puppets.py faces`, `Band.face`: one flat opening, never lips or teeth), `client/{ShowCamera,PuppetRenderer}` (100 takes), `OfrendaFx.show`; `Show` = the record's clock `sec(t)` (stops POWEROFF..RESUME), lights `light/glow/KEYS`, titles, Ignis's rig `ignisBone` + solved toast. `tools/gen_show_song.py`, `gen_puppets.py`, `puppet_view.py`, `gen_cast_voice.py`, `finale_props/show`. **Acting pass** `tools/acting.py` on every finale clip; `Acting.later` (Acts II-IV): the engine's `Motion`, `Talk`, `Chain`. His drink in his left fist (`HeldAt`, generated: `tools/finale_hand.py`, after `gen_finale_anims.py --only g_grin,...`). Needs Cinematic Engine 1.6. **`docs/FINALE.md` §9, what is left: `docs/FINALE_HANDOFF.md` §7** |
| Finale Act IV, third version (2026-12-22, fifth draft; run in game, matched to the preview) | a warm reunion on the model of the bar scene; script `docs/FINALE_ACT4.md`, **where it stands: `docs/FINALE_HANDOFF.md` §0** (how it is built: §0a). `finale/{Wisps,Texts (every line in the subtitle bar, no boxes),Lamps (the hall's light, both sides),Bosses,Ghosts,Sky (the Skyvern, 15 links),Rigs}`, `client/{MobActs,MobParty (the gags' clips),Skyvern,FinaleLight,FinaleEvents}`, `tools/finale_pops.sh` (who snaps), `-Pautoshot=finale:T,T,...` (game frames of those ticks); cost: `-Pautoshot=finaleperf:A-B,...` (`client/dev/FinalePerf`), `client/{Ahead (made and rehearsed in the black opening),Batch (one draw a texture),Far (the back of the crowd reused where slow),Quick (corners straight to memory, the fast see-through sort)}`, the hall lit by `shaders/core/finale_hall` (= `Lamps.light`: change both), `SkinnedMesh.far`; dances and idles by turns `Room.{dance,about}`; every shot 1.2 wider for the black bars (`OfrendaCamera.ROOM_FOR_BARS`), `Room` (`by`/`S`/`cut`; `clear(takes, box, who...)` keeps a gag's floor to its cast). Rules from the user: humour from what happens, never explained by a line; no jokes on real players' names; the Wisps talk as in the game (bubble over the head, `client/WispWords`); no holes in the packed hall (`Room.needed`); Papon speaks in contractions; only the Chariot form of Azazel; the song plays once. Bosses speak dry (no reverb), never a bubble and a voice both; vanilla models where vanilla has the thing; `tools/mob_motion.py` finds mobs that stand still. **Draft first, checks last**: `tools/finale_quick.sh <take,take|from to|act4>` (about 25 s a scene; `STILLS=N`, `DRAW=1`; caches in `build/finale/cache`); then `tools/finale_sheet.py` (every take on contact sheets), `tools/finale_peek.py` (big stills from any camera), `tools/bb_scene.py` (a moment in Blockbench) |
| Finale props (2026-12-22, remade) | `tools/finale_props/{venue,stage,house}/src/model.py` (boxes and cut pictures: `pix.py`; `SCALE` = drawn bigger by the scene, so a texel stays 1/16 block) -> `tools/gen_finale_props.py [--names a,b]` -> `meshes/finale_*.json`; look: `tools/finale_props/look.py out.png name[*tiles][:yaw,pitch] '@stage.fn'`; Blockbench: `to_bb.py`. The horns' boxes are in `stage`, built by `gen_puppets.py horns`. Vanilla things by name (`item:`, `block:`, `chest:OPEN`): `finale/Vanilla`. Keep the heights bodies meet (chair 9.4, stool 9, cloth 18.5, buffet 14 px) |
| Finale: the pack's real mobs | `client/dev/MobCapture` (`-Pmobcapture=tools/finale_mobs.txt`: each mob's own renderer recorded) -> `tools/mob_meshes.py` (`sheet`, `sizes` -> `finale/MobSizes`: bodies as drawn, used by `Room` and the simulator), drawn by the animatic; `Room.fit(id, height)` scales the bosses. Bosses' new lines `tools/gen_cast_voice.py` (cloned from their shipped Groid World lines; never a reused recording) |
| Mesh celebrities (EDP445, Chugs) | `client/mesh/*`, `tools/{mh_human,gen_edp_mesh,gen_chugs_mesh,gen_celeb_anims,pose_solver}.py` |
| Damage types (`papon:caravan` bypasses shields; ours not `is_fire`), effects (Stunned, Brittle, Splattered, Post Nut Clarity) | `registry/{ModDamage,ModEffects}`, `data/papon/damage_type/*` |
| Entity Culling compat | `client/CullingCompat` |
| Commands | `command/PaponCommand` |
| Dev screenshot director | `client/dev/AutoShot` |
| Carry On blacklist | `data/carryon/tags/entity_types/entity_blacklist.json` |

## Wandering Papon / truck essentials
- States synced as **ordinal: append new states at the end** (`PaponState`, `BossState`, `BandState`, …; names are saved).
  Durations = one-shot animation lengths. Core: `RECEIVING → WALKING ⇄ SITTING_DOWN → GRILLING → PACKING_UP`, `ARRIVED (truck +
  line at t22) → QUEUED → PRESENTING → BUSTED`; raft, drink/smash/tired, sleep states start from WALKING only.
- WALKING priority: arrive (refined inland site) → deep water → night → Jarrito wore off → escort rule.
- Never dies: `hurt` false, no-op `die/kill`, `remove(KILLED)` ignored (only `discard()`, `/papon remove`), not targetable,
  `checkDespawn` no-op, `keepSafe()` teleports to surface if underground/in wall/lava.
- Line: `TacoLine` slots 1.5 apart; moves only while a player is in line (`lineSlack`); `/papon escort true` counts as one. Config
  `[truck]`. Vendor `IDLE → TAKING_ORDER → COOKING → SERVING`; with him at the window `INSPECTING → TacoBoss.startFight`: the boss plays the unmasking
  himself (`BossState.TRUCK`, 2026-12-24). Dialogue = lang keys `speech.papon.<who>.<line>` (+ `.gloss`).

## The boss
- Cataclysm pattern: synced `BossState` + server tick counter, frame-timed hits, one-shot anims with matching lengths.
  `choose()`/`pickWeighted` per phase (`chooseAscended`, `choosePhaseFour`), weighted, last two excluded, staleness forced.
  `strike()`, `predict()` (sampled positions), `Mechanics.trueHit` = % max health through armor. Config `[boss]` (health 800, …).
- Damage windows: `armored(state)` big moves clang off (`DATA_ARMOR`); ending one (`winds`) → `WINDED` (x1.5). Composure
  (`composureFraction`), foils, salsa burst, evade, guard. Invulnerable in all cutscenes.
- Phase one: intro TRUCK (the unmasking: `docs/FIGHT_CUTSCENES_HANDOFF.md`, "Scene 1 as built") → LEAP_OUT → CHUG → ROAR; swipes, leap, charge (ghost, through walls), uppercut/air spike, breath, molotovs,
  blink, gatling, dash, Los Tres Chefs (echoes), grab (Brittle), QTEs, van routine (TO_VAN → DRINK_HANDLE → ENTER_VAN → DRIVING
  manoeuvres → EXIT_STUMBLE), punt, bail-out.
- Van: `LivingEntity` with bicycle-model physics in `travel`; player client drives, server autopilots for the boss; run-over =
  Stunned; `lerpTo` takes each update whole. Only `/kill` or the keys remove it.
- Phase two (≤75%, `PHASE_TWO_AT`): P2_KNEEL → P2_TALK → P2_SEASON → P2_SCREAM (coliseum built at the white-out, `Coliseum`) →
  P2_ARRIVE → P2_NOTICE → P2_MARCH → P2_WAKE → P2_WAIT ⇄ P2_KICK → P2_COUNT → P2_SHOWTIME → P2_APOLOGY → P2_HYPE → P2_ROSE →
  P2_RESUME → IDLE at the first sung word. Mid-fight P2_SOLO / P2_CUTAWAY (client asks via `PaponNetwork`). Arena attacks: fryer, heckle,
  masher, La Ola, stampede, El Gran Meteoro; van is a spice (≤1 per 25 s).
- Phase three (≤50%): P3_KNOCKBACK → P3_GLARE → P3_STALK → P3_SNATCH → P3_RETURN → P3_BLACKOUT →
  P3_SERENADE → P3_ASCEND → P3_VERDICT → P3_TOSS → P3_TO_CAR → P3_CRUSH → P3_SHOWCAR → P3_GO → P3_DANCE → IDLE (RETURN..GO is
  scene 4, a pure timeline: `boss/GodScene`; P3_POWER and P3_FELT unused). Blackout (`DATA_NIGHT`, `NightLight`) only through the serenade; `NIGHT_P3` = 0 (day), spotlight,
  crimson braziers. Ascended moves `P3_*` (combo, flash, comet, laser, solar + monoliths, mariachi, duel, piñata swing,
  braziers, nova/spent, nitro, sombrero, volcán, calaveras); QTEs kind 5 squeeze (K/L), kind 6 guitar duel (D F J K).
  (2026-10-06) The fight opens on Relámpago Dorado (`p3Opener`, pyro chase); cooldowns at `P3_PACE` 0.6. Ojos de Papa: leans in as
  it charges, the shot throws him back (`a_laser`), beams 1.05 wide with an eye flare and rings (`BeamRenderer.eyeBeam`).
- Phase four (≤25%, `PHASE_FOUR_AT`): P4_FALL → P4_RISEUP → P4_IGNIS → P4_PROPHECY → **P4_THRONE** (those five are scene 5, a pure timeline: `boss/TaleScene`; BRETHREN to GOODTIME scene 6: `boss/GuardianScene`) → P4_BRETHREN →
  P4_SOULS → P4_HALFBAKED (form 4, El Coliseo de los Muertos swapped in the flash) → P4_BOW → P4_SERPENTS → P4_TALKING →
  P4_TOBAND → P4_HONOR → P4_MUCHACHAS → P4_GOODTIME → IDLE on the first sung word. Stands silent fall→souls (`p4Hushed`).
  Band (2026-10-05, never cowering in phase four): `shock` at the fall (BandState SHOCKED: `jaw_drop` → `shocked_a/b`, jaws dropped
  in the scar's band shot), (2026-10-06) `listen` from the prophecy (LISTEN appended: `listen_a/b/c`, still, leaning in, mouth shut, `MariachiEntity.watch` keeps them turned to him: the story is never "sung"; cutaway in P4_PROPHECY), `hype` only after he has risen (P4_HALFBAKED clear: HYPED `hype_<kind>`: fist pumps, pointing, arms up, nothing played) with voiced call-and-answer lines through BOW/SERPENTS (`p4_hype_*`), `rapt` (AWED, still) through the souls (the
  hype loops looked like playing), shouts at the souls/serpents/TOBAND, `settle` (READY) at P4_HONOR. (2026-10-06) Their farewell
  before the singer's "Sí, jefe": `p4_honor_a/b/c` (violin to singer, singer back, trumpet to all; beats `p4.farewell_a..c`), the rest
  turning to whoever speaks (`MariachiEntity.turnTo`; the stage's facing is the synced `stageYaw()`, never the singer's yaw), one band
  shot in `Cinematic`. Phase four's fireworks and pyro are blue and purple (`FlagFireworks.dead`, `PyroShow` SPIRIT) with soul-fire
  embers, souls and sparkles per burst; `p4Fireworks` volleys on his grand moves, the stage breaks and hits over 2.5%.
  Moonrise (P4_THRONE, beats `p4.moon` → `p4.moonlit`): daylight through the monologue; the moon up dark (`MuertosSky.lit`),
  `mistIn` banks rolling in off the stands and `DATA_FOG`/`DATA_NIGHT` ramping, then it lights and night falls (moon drawn in the
  day sky too: `NightLight` always calls `drawMoon`).
  Moves: P4_MARTILLO, P4_GIGANTE (`SpiritGiantEntity`: eye lasers, swipes fling into walls), P4_GRIETA, P4_PETALOS (petals live
  to the walls: `PETAL_LIFE`), P4_PAPEL, P4_VELAS, P4_DANZA (unused since 2026-10-05), P4_LUNA, P4_SERPIENTES, P4_FLECHAS,
  **P4_TZOMPANTLI** (appended: `SkullWave` lines/rings of skull posts, props `SKULL_LINE/RING`), **P4_BESO** (appended: the
  muchachas' attack; `SalsaDancerEntity` AWAY/KISS appended, props `ROSE/THORNS/VINE/PETAL_RING`), and the grand ones (weights `muertosWeight`, sums in `boss/Fiesta`,
  drawn by `client/MuertosArena` from `DATA_P4SEED/FIELD/CENTER`): P4_OUROBOROS (serpents on a ring, `SerpentPath.Ring`),
  P4_PISTA (beat-tile dance floor), P4_CEMPASUCHIL (marigold path, ectoplasm flood), P4_CASTILLO (fireworks tower: a solid prop
  `BossProp.CASTILLO` drawn by `PropRenderer.drawCastillo`; `Fiesta.FUSE` he lights it, sparks drop off the wheels `DROP`), P4_SALSA,
  P4_TANGO → P4_TANGO_WIN/LOSE (El Último Tango, QTE kind 7, `client/DanceOff`: call-and-response WASD + SPACE, mouse-led abrazo,
  applause meter). Serpents (2026-10-05): green fire sweeps (`breathe`/`tickBreaths`, now and then between moves:
  `tickPassiveBreath`), P4_ALIENTO (Aliento de Jade), P4_FUSION (La Gran Serpiente: both on one tight ring 30 up, a hunting beam,
  jumpable shockwaves). `p4Watchdog` puts him back on the sand from any stuck phase-four state (a scene's length is its beats': `sceneLength`).
  **Stages (2026-10-05, `p4Stage()`/`p4StageReached`, saved `P4Stage`, synced `DATA_P4STAGE`)**: 1 the guardian (25%→17%), 2 the
  storm (→8.5%), 3 the end of the world. Each break is **P4_RAGE** (appended; clutches his skull, screams, `p4_stage2/3`); the third
  goes straight into **P4_JUICIO** (appended, El Juicio Final, 25 s: serpents ring the floor and breathe via `closeRing` +
  `tickRingBreaths`, the giant's sweep/track lasers, double slams and a swipe, his arrows and the moon, a spiral of fiesta strikes,
  then the floor red and only the marigold circles survive the blast; WINDED +110 t after) and comes back every 75 s. Layers that
  run under his moves: `tickGiantLayer` (stage ≥2: the giant stays, own scheduler: swipe, laser track/sweep, slam, double slam;
  relocates to your end), `tickGiantHazards` (all giant damage, whoever directs it; P4_GIGANTE only sequences acts),
  `tickSerpentLayer` (dives on their own from stage 2, `serpentQueue` owed by his moves = the serpents inside his patterns),
  `tickTrails` (dives leave the floor burning), `tickChaos` (stage 3 eruptions), passive breaths by stage; cooldowns 1.25x/1.5x/2x.
  Aggression (2026-10-05): `p4Chain` (out of a move or a winded breath straight into El Martillo, likelier by stage), WINDED
  shorter by stage, `tickStillLayer` (stand still 3.5/2.75/2 s: the moon's beam on you), `tickMuchachaLayer` (a rose thrown every
  few seconds), serpents dive from stage 1, `hover` tighter round you.
  Client: `MuertosSky.bolts` (sky lightning by stage, red moon at 3), `BossRenderer` aura flare/stutter.
  **El Gigante's rift (2026-10-06)**: every summon has a clock (`SpiritGiantEntity.portal`, synced `DATA_PORTAL_END/LEN`; windows
  600 + P4_GIGANTE's `extendPortal`, `GIANT_WINDOW_2/3` 760/900, El Juicio and the rage extend it): the floor ring burns down
  (`SpiritGiantRenderer.floorRing`), the dead's arms pull at it (`spirits`, `pull()`), a bar under the boss bar (`BossBarRenderer.drawRift`).
  Out of time it is dragged under: SINK reworked (`SINK_T` 156, `DRAG_*`: seized, clings to the floor, one last grab at you
  `PaponBossEntity.giantGrasp` 18%, hands torn loose, the rift shuts); the boss sees SINK and respawns it after `giantRespawn`. No more
  sinking to relocate (a lunge instead). Its body is solid (`GIANT_BODY` 6.5 round its middle: thrown out, 6%). Orders: he points
  (`DATA_ORDER`, `BossModel.pointing`) and it heeds (`HEED` act: turns to him, nods) before La Mano always and some slams/lunges
  (`order`). Leaving P4_GIGANTE no longer sinks it when its hunt is due. `/papon giant portal|sink`.
  **El Gigante as a threat (2026-10-06)**: after P4_GIGANTE before the storm it stays and hunts `GIANT_HUNT` (600 t) then sinks;
  `tickGiantLayer` stalks you (`SpiritGiantEntity.stalk`), answers in ~1.5 s when you stand within its reach (`giantNearTicks`), guards
  him (crowd him: slam/swipe there, `giantGuardCd`), picks by range (under it: slam/swipe; arm's length: La Embestida `LUNGE`, sweep,
  eyes; far: La Mano, eyes). La Mano caught: hoisted 40 up, brought to its face, eyes charge (struggle free: mash jump), blast 26%,
  slam 14% + stun, then `mercyUntil` 2.5 s. Its dismount keeps the passenger where they are (the entity sits at the arena middle).
  `/papon giant <summon|lunge|grab|swipe|slam|slam2|laser>`.
  **El Gigante (rebuilt)**: entity at the arena's middle, `base()` where it stands (tracking range); `V` 0.74; acts add
  `SLAM_BOTH`, `ROAR`, `GRAB` (La Mano: synced wade target/yaw/hand, `base(partial)`/`forward(partial)` interpolate it; the caught
  player rides its hand via `positionRider`, `GrabHold` blocks the dismount; `tickGiantGrab`); RISE is the dig (124 t:
  `DIG_HANDS`, `DIG_HEAVE`, `dig()` debris = `BossProp.DEBRIS` slabs of the floor block); the Catrín hat in skull space
  (`SpiritGiantRenderer.hat`); head turns to `aim` (`look`/`skull`, same sums both sides; beams anchored with `BeamEntity.eye(giant)`);
  `client/GiantMesh` = SDF sugar skull + jaw by surface nets (AO + petals baked in vertex colours); renderer draws lit solid bone
  (`entityCutoutNoCull` + white texture, full bright) then one additive pass (shell, eyes, floor cracks). `BossModel.groove` on the beat only in La Pista, Salsa Caliente, La Danza (2026-12-24: he no longer dances under everything else in his final phase). Serpents/dancers never saved. Death line `p4_death`.
- Forms: 1 baked texture, 2 risen (wings/crown/butter), 3 ascended, 4 Final Guardian (`gen_muertos_papon.py`).
- Ending: DEATH → credits → finale → `TacoVendorEntity.reform` (scene 8) → Gerbin's pillow (`GerbinEntity.owe`; no truck: `reward`) → free taco menu.
- Coliseum: built in the sky (floor build-limit − 40) into air only, unbreakable `papon:` blocks; plan is a pure function of
  the centre (teardown removes only planned positions holding our blocks); `arena_barrier` player-only; `Coliseum.Gate` keeps
  foreign mobs out; comes down 10 s with nobody in it or after his death; `ArenaPortalEntity` in the truck window.

## Gotchas (cause bugs)
- **Append enum states at the end**; ordinals are synced.
- **The server never lets a player's `getDeltaMovement` run down**: every throw stayed in it and the next `.add` threw them further (a swipe: 30 blocks). `Fight.tick` sets it each tick to what they really moved. A hit that must keep you in reach sets the speed outright (`hitArc`), it does not add.
- **Can it be dodged on foot** (the pack has no roll): `-Pautoshot=drill:SWIPE,LEAP[:times]` throws each move at a player who does the right thing 0.25 s after it starts; every phase-one move must miss most of the time. What made them dodgeable: his line settled 6+ ticks before the blow (never `predict` in phase one), the blow no wider than it looks (`within`), marks 16+ ticks ahead. Never type in the game's window while it runs (a screen holds the test player's keys).
- A packet's array limit thrown past (`QteStart`: the mash's 20 keys, limit 16) kicks the player: "Server sent an invalid packet".
- Interjections in capitals are spelled out by the voice ("OW" -> "O", "W"): give `SPOKEN` a lower-case reading.
- He never stands inside you: `lunge` and the dashes stop at blade's length (2.2 to 2.4 blocks). Look at a move from the player's eyes (`-Pautoshot=moves:`) before calling it done.
- **He turned too late or walked sideways on the client only**: his place is sent every tick, and a packet with only a place in it restarts vanilla's three-tick turn. `PaponBossEntity.lerpTo` keeps the turn, `tickHeadTurn` keeps his body with his head in cutscenes. The simulator cannot show it.
- **GeckoLib starts a clip only when its entity is drawn**: one that begins while the camera is elsewhere runs late by as long as he is out of the picture. `BossRenderer`/`MariachiRenderer.shouldRender` draw them all through a cutscene; anything else with clips on a scene's clock needs the same. The simulator cannot show it.
- **GeckoLib leaves unkeyed bones as they were**: every animation keys every bone the model touches (`DEFAULTS` in
  `gen_band_anims M.compile`, `B.pins` in boss anims), or one entity's pose leaks onto the next drawn.
- His apron is keyed only by `p2_talk` (torn off): `BossFace.apron` says every frame whether it is on, for him and his echoes (they share the
  model's bones: one torn off stayed off in the next fight).
- Boss phase-two/form bones (`blood`, `butter`, `fry_crown`, wings, `giant_shaker`, blush, …) are pinned to scale 0 in every main
  animation (`B.pins`); only the second controller "form" (`animateForm`, class `F`) keys them; it runs after "main" so it wins.
  `blush` shows only in `chug`, `drink_handle`, `drunk_swig`.
- **Blockbench multiplies scales** of animations played together: to preview, merge main + form (form's channels replacing).
- `BossFace.add` for shared bones (it takes last frame's addition back off; plain addition piles up). Two adders on one unkeyed
  channel break each other's take-back: `BossModel.setCustomAnimations` resets `body`'s rotation every frame (groove + face).
- **Somebody new in a fight cutscene is invisible in the game** until they are on `Cinematic.inTruckShot`'s list (the simulator never asks it). `PlaySoundEvent`: `getVolume()` throws there, and the sound is lost.
- No leash in a coliseum (the dead one is wider than `ARENA_RADIUS`; a ground path never starts while flying: he hung in the air).
- The band never babbles (the villagers' "hmm" was the complaint): every band line is recorded; a new `speech.papon.band.*` key needs
  `gen_band_voice.py --takes <line>` + build, then `gen_boss_voice.py --beats` (beats leave room for band lines: `BL`) and
  `gen_boss_anims.py`.
- `voice/band.json` holds every band line's length: the beats (`BL`) come from it. A full `gen_band_voice.py` without the others' takes once wrote it with two lines only: the band's scenes ran short from 2026-12-21 to 23. After building band lines compare the beats' diff.
- Voice: phase-four lines all cloned from the `animated` reference (`P4_GEN`); `pick` drops takes more than `SIM_GATE` under the
  line's best speaker match. Check drift of built lines with `voice_modal.similarity`.
- **Glowmask removes those pixels from the normal pass**: nothing visible in phase one may be in a glowmask.
- Props never warp: arms split `arm_*` / `arm_*_mesh` / `hand_*` (`gen_vendor.rig_hands`).
- Geo cube origins are absolute: build instruments around 0 and move to pivot (`placed`).
- Tracked bone positions (`BossRenderer.bonePos/facePos/eyePos`) must be scaled by render scale (GeckoLib leaves it out).
- **Entity Culling** (tr7zw) hid/stopped entities the cutscene camera cut from: `client/CullingCompat` whitelists all `papon:`
  entities by reflection. Cutscene clock synced via `DATA_TICKS`; `Cinematic.moveCamera` auto-cuts on jumps; `BOSS_RANGE` 80.
- Rig conventions: rot X < 0 swings limb forward; `arm_r` Z > 0 / `arm_l` Z < 0 raise outward; position Z < 0 forward (face −Z).
  GeckoLib flips bone X and Z vs Blockbench.
- **Sodium Extras ("Embeddium++") distance culling** (pack config: 64 blocks round, 32 up/down) runs in
  `EntityRenderDispatcher.shouldRender`, so a renderer's own `shouldRender` cannot bypass it: `CullingCompat.distanceWhitelist` sets its
  mixin's `embPlus$checked/whitelisted` on every `papon:` entity and block entity type. Big visuals on small entities: draw by distance
  (`PropRenderer.shouldRender`), keep the entity near the arena's middle (beams at their midpoint, the giant at the centre) so the
  server's tracking range (capped by view distance) reaches every player.
- **Clicking during a cutscene kicked the player** (the camera is not the player, so the click's ray can hit their own body:
  vanilla kicks "Attempting to attack an invalid entity"): `ClientEvents.onInteract` cancels attack/use/pick while a cutscene runs.
  The user hit it mid phase two, rejoined to a half-built coliseum that came down as empty, and phase three played its ground
  version. Now: a coliseum loaded with him below it is entered at once (`resumeArena`), phases three and four wait for the
  coliseum unless there is no room for one (`arenaFailed`), and tickIdle rebuilds it at once when a phase is due.
  `-Pautoshot=phases` / `phasesdown` check the real-damage path.
- **Vanilla particle sends stop at 32 blocks** (and the client drops particles past 32 unless forced): every `Fx` effect goes
  through `Fx.far` (long-distance to every player); big client particles use `addParticle(options, true, ...)`. Without it the far
  half of an arena-wide attack was invisible though it still hit.
- **Glows never write depth**: vanilla `RenderType.lightning()` and `energySwirl` (his aura: `PaponRenderTypes.aura`) do, `entityTranslucent` too; fire and smoke are `AuraFx.flame`, not solid sheets. Lightning: a glow drawn before the crowd punched a hole in it (the
  stands missing behind phase three's spotlight). Use `PaponRenderTypes.glow()` for every additive effect; phase three's spotlight
  is queued in `BossRenderer.render` and drawn at AFTER_PARTICLES (`drawSpotlights`) so its light lies over the finished stands.
- **Finale actors froze in their rest pose** (2026-12-18, now and then, every actor): GeckoLib's controller fell to STOPPED on a clip
  change and, the clip asked for being the one it held, never built it again. `FinaleActorEntity.animate` resets a STOPPED controller
  (every finale clip loops or holds) and logs `[finale] ... controller stopped`. The engine's `Actor.draw` swallows renderer exceptions:
  `FinaleActorRenderer.render` logs them once.
- Cutscene shots choosing a side with a dot product against the arena's middle can flip every frame when the middle is on the
  line (P4_HONOR did: the camera swapped sides constantly); pick sides from something fixed (the stage's facing).
- Voice: `gen_boss_voice.py` with no args retakes every line whose cached signature changed (all of phase four on Windows): to add
  lines, take and build only them (`g.generate(new)`, `g.FRESH = set(new)`, `g.build(meta)`).
- **Never `compileJava` while a dev client is starting** (it reads half-written classes: "modClass is null", mod loading fails);
  and when waiting on an autoshot run, wait for its new screenshots, not for "Stopping!" (the last run's log still has it).
- iCloud makes `* 2` duplicates under `build/` (namespace `papon 2` build failure):
  `find build -name "* [0-9]" -prune -exec rm -rf {} +`.

## Assets: generated — edit the scripts, never the JSON
- Generated asset JSON (geo, animations, models, song, voice data) is written **compact, one line per file: never
  pretty-print**. `sounds.json` one event per line (`geo_util.read_sounds/write_sounds`); `lang/en_us.json` one key per line.
  Java one-statement blocks on one line (`python3.11 tools/compact_java.py <files>`; no bytecode change, check `javap -c`).
- Scripts: `gen_model.py`/`gen_anims.py` (Wandering Papon), `gen_items.py`, `gen_truck.py`, `gen_customers.py`, `gen_vendor.py`
  (vendor, customer_papon, papon_boss + forms, props), `gen_npc_anims.py`, `gen_gerbin.py`, `gen_boss_anims.py` (gerbin + boss),
  `gen_caravan.py`, `gen_band.py`/`gen_band_anims.py`/`band_ik.py`, `gen_crowd.py`/`gen_crowd_samples.py`, `gen_flag.py`,
  `gen_sky.py`, `gen_blocks.py`, `gen_weapons.py`, `gen_extras.py` (pillow, sun stone, splats), `gen_ui.py`, `gen_particles.py`
  (vanilla jar `$PAPON_MC_JAR` + pack jars), `gen_sounds.py`, `gen_skyline_sounds.py`, `gen_p4_sounds.py`, `gen_muertos.py`,
  `gen_muertos_papon.py`, `gen_glocke.py`, `gen_trash_can.py`, `gen_serpents.py`, `gen_salsa.py`, `gen_ignis_head.py`, `geo_util.py`. Animation sound keys are cue
  names (`SoundCues`, `onSoundCue`). Hand edits in Blockbench must be ported back into the scripts.
- Pack mods' **assets may be reused** (e.g. `tools/src/papon_base.png`, `chort_base.png`); their code is study-only
  (`tools/decompile_refs.sh`). Reference mods: Walking Crops (`wkcr`), L_Ender's Cataclysm, Block Factory's Bosses (cutscenes).
- Songs: `python tools/gen_song.py [--song para_siempre|persona_ideal] [--audio]` (demucs, librosa, Rhubarb in
  `tools/.cache/rhubarb`) → `assets/papon/song/*.json`; `.ogg` segments only with `--audio`; then `python tools/master_music.py`.
- libsndfile's Vorbis encoder overflows the stack on Windows on one big write (Python dies with no output, exit 127 or
  0xC00000FD): write `.ogg` in chunks (`master_music.py`, `gen_laser_sounds.py`).
- Mesh celebs: run the mesh generator then `python3 tools/gen_npc_anims.py`; Blender headless decimation (`$BLENDER`).
  Preview: `python3.11 tools/anim_preview.py edp445 walk_edp445 8 side`.

## Voice pipeline
- He speaks English in a cloned voice (Qwen3-TTS-12Hz-1.7B-Base on Modal, app `papon-voice`, L40S, volume `papon-voice-cache`);
  line `speech.papon.boss2.<line>` / sound `voice.boss2.<line>`; Rocko TTS (`gen_voice.py`) only as fallback.
- `python3.11 tools/gen_boss_voice.py` (`--build` from cached takes, `--redo a,b`, `--more a,b`, `--beats` only the beats).
  Modal profile: `PAPON_MODAL_PROFILE` or the active one (melvinczyk on the Mac: `python3.11 -m modal token new --profile
  melvinczyk`; zardman1 on Windows). Lines are directed text (`LINES`, `SPOKEN` for misread words, moods `DIRECTION`,
  `FRESH` lines retaken with `NATURAL` directions, `PICKED` pins takes). Whisper + speaker-embedding pick. Rhubarb lip sync →
  `voice/boss2.json`.
- **All cutscene timing comes from `gen_boss_voice.beats`** (from line lengths) into `boss2.json`; read by `VoiceLines.beat` and
  `gen_boss_anims.beat`. After new takes: `gen_boss_voice.py` then `gen_boss_anims.py`. BossState durations are fallbacks.
- No reference.mp3 → clone from built lines (`REFS_FROM_LINES`); no ffmpeg → pyloudnorm; run with `PYTHONIOENCODING=utf-8`.

## Windows notes
Python `%LOCALAPPDATA%\Programs\Python\Python312\python.exe`; run tools with `PYTHONPATH=tools`; `PAPON_MODS` must point at a pack
instance's mods folder (e.g. `C:/Users/czadi/curseforge/minecraft/Instances/OG GROID PACK/mods`). Generators re-encode PNG/ogg
byte-differently: compare contents and check out unchanged ones before committing. Autoshot save is `run/saves/papon_shots`.
No `gh` on Windows: create the release and upload the jar with `curl` against the GitHub API (token from `git credential fill`).
MCP client temp: `export BB_SID="$TEMP/bb_mcp.sid" BB_SHOTS="$TEMP/bb_shots"`.

## Blockbench MCP
Blockbench 5.2.1 + MCP plugin 1.10.0 serves `http://localhost:3000/bb-mcp` while open. Repo `.mcp.json` registers it
(or `claude mcp add --transport http blockbench http://localhost:3000/bb-mcp`); open Blockbench first, reconnect from `/mcp`.
Fallback: `python3 tools/bb_mcp.py list | schema <tool> | <tool> '<json>'`. Tools: `create_project` (`geckolib_model`),
`from_geo_json`, `create_texture`, `risky_eval`, `create_offscreen_view`, `set_camera_angle`. Helpers `tools/bb_preview.py`
(`sheet`/`anim`/`save`; leaves every open project open), `bb_frames.py`, `bb_pose.py`. Save `.bbmodel` to `tools/blockbench/`.
- **Never send big files through MCP calls** (a 700 KB animation in `risky_eval` segfaulted it): have Blockbench read/write
  files itself via `require("fs")`.
- **Never run a JS loop waiting on `Project.close()`** in `risky_eval`: it is async and freezes Blockbench.
- Preview the EDP mesh in generic format with X mirrored.

## Branches and merges (other Claude sessions work here too)
```bash
git fetch origin && git switch -c claude/<task> origin/main
git push -u origin claude/<task>          # commit small and often, push early; Co-Authored-By line
git fetch origin && git merge origin/main # prefer merge over rebase; fix conflicts on your branch
```
Land via `gh pr create --base main`, or on request: `git switch main && git pull && git merge --no-ff claude/<task> &&
./gradlew build && git push`. Only merge when `./gradlew build` passes.

**Conflicts**
- Generated files (`assets/papon/geo/**`, `animations/**`, `textures/entity/**`, `taco_coupon.png`, `taco_truck.nbt`,
  `tools/blockbench/*.bbmodel`, previews): never hand-merge. Resolve the `tools/gen_*.py` scripts, regenerate, `git add -A`,
  re-save `.bbmodel`. Binary with no script change on one side: take that side whole (`git checkout --theirs/--ours`).
  ```bash
  python3 tools/gen_model.py && python3 tools/gen_anims.py && python3 tools/gen_items.py && python3 tools/gen_truck.py
  python3 tools/gen_customers.py && python3 tools/gen_vendor.py && python3 tools/gen_npc_anims.py
  ```
- Java by hand keeping both intents, then `./gradlew compileJava`. Hot spots: state enums (append), `WanderingPaponEntity`,
  `PaponBossEntity`, `ModEntities`/`ModItems` (keep every registration), `PaponCommand` (keep every subcommand).
- `en_us.json` / `sounds.json`: union of keys, valid JSON (`python3 -m json.tool …/lang/en_us.json`).
- `mod_version`: take the higher, bump again if shipping. `CLAUDE.md`: keep both sides' additions.
- After any resolution `./gradlew build` must pass before committing.

## Building and testing
Release jars **only in the main checkout** `~/Documents/Coding/Papon`, after merging to main, never a worktree:
```bash
cd ~/Documents/Coding/Papon
git status                 # must be clean; don't disturb another session's work
git pull --ff-only
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./gradlew clean build      # build/libs/papon-<version>.jar
```
Dev in worktrees is fine (`./gradlew compileJava`, `./gradlew runServer` in `run/`, gitignored).
- **Headless server** (`./gradlew runServer -PnoPackMods`: Opposing Force kills a dedicated server): `run/eula.txt` (`eula=true`), `run/server.properties` with `online-mode=false`, `enable-rcon=true`,
  `rcon.password=papon`, `rcon.port=25575`, optionally `level-type=minecraft\:flat`. Drive with
  `python3 tools/rcon.py "<command>"`. Watch `[debug]` log lines.
- `/papon` subcommands: `locate skip arrive remove escort placetruck distance target state tacoline serve fraud reveal boss van
  bossstate cutaway serpents`. `/papon escort true` = virtual escort (also loads chunks; boss targets an armor stand).
  `/papon distance <min> [max]` writes the config: reset after testing. Truck scene: `execute positioned <x y z> rotated <yaw> 0
  run papon tacoline`. Fight: `/papon reveal` or `/papon boss`; `/papon bossstate <STATE>` (P3_KNOCKBACK, P4_FALL, any P3_/P4_
  move forces the form).
- **Autoshot client** (`./gradlew runClient -Pautoshot[=X]`, shots in `run/screenshots/papon_*.png`, then quits): default (truck,
  unmasking, phase one), `phase2`, `coliseum`, `phase3` (ends with an Ascended move showcase), `phase4`, `climax` (the giant from every
  side, the storm, El Juicio Final), `phases` / `phasesdown` (real hits through phase three and into phase four; `phasesdown` with the coliseum down first), `serpents`, `voice`,
  `nights`, `ending`, `arena`, `pillow`, `drive`, `fight` (3-min AI fight log), `pose`, `state:<STATE>:<form>:<t1,t2,…>`,
  `mirrors` (6300 6300: pillars behind the car, each mirror from the seat, outside, fps per `mirrorPasses`), `skyline` (on a cleared lot at 6000 6000: eight sides, close-ups, the driver's eye, then a logged test drive), `giant` (straight to
  the storm: stalk, lunge, La Mano caught and struggled free, positions logged; `-Dpapon.autoshot.long=true` for its free roam).
  The test world keeps state between runs (a coliseum left standing at 4000 4000): tours that need open ground go elsewhere.
- Walking Crops is not in the dev run: the coupon handoff can only be tested in the real pack. Jarrito handing and chancla need a
  real player.

## Releases (every jar build)
1. Bump `mod_version` (never reuse), merge to `main`, push.
2. Build in the main checkout.
3. `git tag -a v<ver> -m "Papon <ver>" && git push origin v<ver>`
4. `gh release create v<ver> build/libs/papon-<ver>.jar --title "Papon <ver>" --notes-file <changelog.md>` (player-facing
   changelog since the previous tag + notable dev changes). If `gh` is not logged in, `GH_TOKEN` from
   `printf 'protocol=https\nhost=github.com\n\n' | git credential fill`.
5. Give the user the release URL.

## Rules
- `claude/*` branch, commit often, push.
- Release jars only from the main checkout after merging to main.
- Regenerate assets with `tools/*.py`; re-save `.bbmodel` after model changes.
- Bump `mod_version` for every jar; every build is a tagged GitHub release with a changelog.
- Never push to the Groid server (the instance's `CLAUDE.md` governs that).
- Keep this file current and terse: update the component map and phase notes when you land something.
