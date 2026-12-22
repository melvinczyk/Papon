# Handoff: the finale "Last Call" (2026-12-21)

For the next agent. Read this first, then `docs/FINALE.md` (the script and directing rules, act by act) and `CLAUDE.md` (the component
map). Branch `claude/finale-act1`; never work on `main`. Everything here is about the ending cutscene of the whole Groid Pack.

## 0. START HERE: the user watched Act IV (2026-12-21) and wants it reworked

**The new script is drafted: `docs/FINALE_ACT4.md`, waiting for the user's OK. Build none of it before that.**
Fourth draft, 2026-12-21: the Wisps all through it, many more short gags from the group's own chat (*"chill and happy and goofy"*); mobs without a voice get a text bubble and their own sound; the ghosts' skins are in `tools/src/skins/`.

They watched `build/finale/act4_show.mp4`. **Not approved.** Rework it in the simulator and animatic, send the new video, get their OK, and only then run it in
game. Their 14 points, in their words where quoted, each with what was found in the code. "Found" was measured; "suspect" was not checked.

**The direction in one line:** *"more jokes because thats the point, its the final wrap up of the whole modpack"*. Fewer band shots, more bosses and mobs being
funny together. **The bar scene with Ignis is *"perfect, and this is more of what we want"***: use it as the model for every other bit (two characters, a
want, a turn, a punchline, faces that act).

### The mobs

**1. Mobs are static** (*"Helvar, the Enforcer, and a lot of just the normal mobs"*). Found:
- `client/dev/MobCapture.capture` only sets `tickCount` and renders. It never ticks the mob, so any idle started from the mob's own `tick()` (vanilla
  `AnimationState`, Cataclysm, Legendary Monsters...) never begins. **35 of the 78 captures have an idle with zero movement**: the Enforcer, Maledictus,
  Scylla, the Obliterator, the Monstrosity, Orion (`posessed_paladin`), the haunted knights, Snow Queen, Hydra, Naga, all the deeplings, Volt, Frowzy,
  Terror, Rambler, the chicken and more. About ten others move under 3% of their height, so they look static too.
- About 20 have walk identical to idle (GeckoLib mobs decide "walking" from real movement). Azazel, the Yeti and the frozen skeleton have an empty walk clip.
- **Helvar is static because of my fix**: his captured idle is a fighting crouch that dropped him out of frame, so `tools/mob_meshes.py` `STANDING` holds him
  (and the frozen skeleton) on one rest frame. Remove that and give him real acting.
- **The game has the same fault**: `client/LineCast.act` never ticks the cast either; it only moves heads and vanilla legs.
- Do: tick each mob properly in both places (NoAI, `tick()` once per captured tick, real partial ticks, really moved for the walk), capture longer loops, and capture
  **named clips** (attack, roar, sit, laugh, sleep: whatever each mod has) so mobs can act. For the bosses with jokes, pose a rig ourselves as `Show.ignisBone` does
  for Ignis; that is why the bar scene looks good. Add a check that fails when a mob on screen has no movement.

**2. More kinds of mobs**, *"more from skarrier mobs, opposing force, and enemy expansion like the meature"*. Found: Skarrier and Enemy Expansion are not in the dev run at
all. Add them, Alex's Caves, Roaring and Groid World to `packMods` in `build.gradle`, run `./gradlew packLibs`, add ids to `tools/finale_mobs.txt`, capture, then `mob_meshes.py sizes`. Ids from
the pack's jars:
- `skarrier_mobs` (1.1.3; the instance also holds 1.1.2, use one): `grave_construct`, `endorah_body`, `slither_matriarch`, `colossadon`, `hellamander`, `carniflore`, `viruleon`, `vicemaw`,
  `gorger`, `carnager`, `wretch`, `rager`, `stone_golem`, `bowlder`, `quake`, `sorcerer`, `serene`, `krill`, `trawler`, `istukan`, `voidrake`, `breacher`
- `enemyexpansion`: `meature`, `troll`, `huntsman`, `vampire`, `silverqueen`, `goblin`, `equestrian`, `slugger`, `sprinter`, `starved`, `scorpion`, `wasp`, `tarantula`, `ladybug`
- `opposing_force`, not used yet: `dicer`, `guzzler`, `trembler`, `umber_spider`, `whizz`, `slug`, `fire_slime`, `skyvern`

**5. Nobody bounces to the beat.** *"Every single mob is bouncing to the beat and its really bad and stupid, dont do this."* Found: `Room.bounce` lifts every `still(...)` cast member,
and `Room.extra` adds the same bounce plus a synced sway to the whole crowd; `Room.ghostAt` bobs Papon and the Ignis line in `Room` slides him on the beat. Remove all of it. A crowd at a gig talks,
drinks, points, argues, eats, shoves, sleeps, looks the wrong way. Dancing only where it is the joke (the conga, the last chorus), each in their own way.

**8. Missing bosses**: *"you never included Azazel, Paimon, Maledictus, Scyla, Roaring Knight, tremorzilla, and others"*, and *"bits with the twilight forest bosses too"*. Found:
- Azazel, Maledictus, Scylla, the Leviathan, the Demon Lord, Snow Queen, Naga, Hydra, Ur-Ghast, Lich, Warden, Yeti and Monstrosity **are placed in `Room`, but no take in `ShowCamera` is about them**. To the
  viewer they do not exist. Everyone named needs a shot of their own with something to do.
- Paimon is `groidcinematics:paimon` and Groid World is not in the dev run, so he is a plain wither skeleton stand-in.
- Not cast at all: `roaring:roaring_knight` (`roaring-beta-0.3.jar`), `alexscaves:tremorzilla`, `minecraft:wither`, `twilightforest:minoshroom`, `legendary_monsters:cloud_golem` (Cumulonimbus) and
  `dark_cloud_golem` (called "Cloud Golem" in game, but nobody has ever killed one; `cloud_golem` was fought 16 times, so it is the one farmed), `fdbosses:chesed/geburah/malkuth`, `twilightforest:alpha_yeti`, `knight_phantom`, `cataclysm:ancient_remnant`, `ender_guardian`,
  `block_factorys_bosses:infernal_dragon`, `kraken`, `netherman:azazel` (the Chariot).
- Tremorzilla does not fit indoors: the old draft had its tail thumping outside in time and taking out the power line.

### The jokes and the pacing

**3, 12. Less band, more bosses; better pacing.** Of about 73 takes from the count-in to the last hit, most are band or lights, 2 to 3 s each. Cut the band to the song's landmarks (first hit, each chorus,
solo, last chorus) and give the time to bits. Let bits run long enough to land (the bar does) and vary the lengths. This replaces the older "ten gags, 3 to 6 s" limit; "too long" was said about
wandering with no jokes.

**11. Jokes they asked for by name** (their wording is the brief):
- **Azazel**, foot tapping: *"I actually like this song."* Fuller version in git: the Chariot *"THIS IS BENEATH US."*, True Azazel *"...I actually like this song."*, a beat, the Chariot's wheels start turning.
- **The Demon Lord**: *"That zero guy mined a lot of Netherite, I wonder where that all went"*. (Zero's chests are the running gag; cut to them.)
- **The Wither** to the **Cloud Golem**, the **Hadean Enforcer** and the **Minoshroom**: *"Did you guys get farmed too?"* and they all put their heads down: *"Yeah."*
- *"and other jokes like that"*: about what players really did in this pack.

**More, already written** ("the doc" is `docs/FINALE.md`; most of its jokes were cut and live in git): `git show 10ce12e:docs/FINALE.md` (lines 195 to 300) and `git show 53c35d4:docs/FINALE.md` (§9 to §11). The best:
Paimon guarding the punch bowl, bursting to dust from a cork, reforming with a kobold stuck in him; Orion *"...That is my armor." "...That is ALSO my armor."*; the True Azazel tips a gem, the Chariot: *"GIVE IT
BACK."*; Maledictus in the pit: *"...Banger."*; Scylla shushing the room over the sleeping Leviathan; the ladder of skeletons each scared of the next; Helvar giving Maledictus his cloak; three Husks, one
drink, three straws; the Hydra ordering three of everything; the Wither's three heads; Ignis *"You threw my head on the floor."* / *"Affectionately."* New recordings only, never reused lines.

**13. The introduction.** *"We dont like Papon breaking the 4th wall when he says Melvin made the world, its stupid."* Replace `finale_ann_melvin`. They want: **"Ladies and Gentlemen, and other things with too many heads...
THE GROIDS!!!!"**, *"And then their names pop up too, but I like the jokes too from Papon, give him more charisma."* So: that line as the big reveal, name cards kept, his jokes about each player kept, melvin's
rewritten with no mention of making the world, modpack or game. Check every other line for the same fault, Act VII's cards and last chat line included.

**9. The Cave Dweller and the blackout.** *"bones arent correct in the animation and this whole segment is weird. Like why does Papon say everyone clap? It makes 0 sense"*. The blackout is unclear: nobody
is shown losing power, the scare has no target, and the clap answers a question nobody asked. Ask them: rewrite it so it reads (someone visibly pulls the lever, the room groans at them, one joke, lights back), or cut
it. Either way drop `finale_clap`. If it goes, the song need not stop (`POWEROFF..RESUME`, `Show.sec`, files `a.ogg`/`b.ogg`). Bones: rig from `gen_puppets.py cave_dweller`, posed by `Show.dwellerBone`; suspect
the axis conversion of rotations (`rot`, `conv`). View it with `tools/puppet_view.py cave_dweller out.png` at rest first, then one joint at a time.

**10. The bar: keep it**, one change: *"Ignis comes into the picture after Papon gets rejected, because now we can see PApon beside him before this and its awkward."* Found: `Room`'s `IGNIS_P` has him at the bar already, in frame during
`hola`, `taken` and `onedance`. Keep him out of those three shots; he should walk in, or his hand land on Papon's back, at `ignis` (tick 10274). Do not touch the rest of the scene.

**14. The ghosts of players who barely played**: **DonMonk141414, Hey_Zeus77, FastboiOG, st_kip**. See-through, in their own skins, on the four's rig (`Band`'s head, limbs and `drawn` with an alpha; the user wants
simple mouths and no lips). Suggested bits: at the back in starter gear, nobody recognises them. At least some of these names are in the instance's `kubejs/exported/players.json` (stats are in `docs/FINALE_ACT4.md`, from `world_data.json`, `boss_fights.json` and `chat_log.json`); no
skins are on this Mac, so ask the user for them, or for an OK to fetch them from Mojang.

### The band

**4. Each instrument must follow its own part of the record.** *"you need to hear what instruments are being played at specific times of the song like bass, vocals, guitar, drums, sax, and trombone."* Found: the stems
are in `tools/.cache/song_finale/htdemucs_6s/impression/` (vocals, drums, bass, guitar, piano, other). `gen_show_song.py` only finds hits, plus loudness for voice, guitar and horns. Missing: **when each one plays and when it
rests**, bass loudness, which drum, rhythm against lead guitar, and sax against trombone (both are in `other` and move together now). **Measured, half-second loudness per stem:** voice rests 0:00-0:21, 0:59-1:09, 1:47-1:55, 2:27-2:47; horns play 0:05-0:21, 0:59-1:09, 1:35-1:55 (on and
  off), 2:04-2:15, 2:24-2:59; guitar mostly rests 0:12-0:36 and 2:27-2:40 (the four play through it now); drums and bass drop out at 1:55, drums back 2:04, bass 2:08.
  Not yet checked by ear, sax and trombone not yet split. Build an on/off map per instrument, plot it against the stems, and have the
user check it by ear. Whoever is resting stops playing; the camera goes to whoever leads.

**6. The four move identically.** Found: `Band.groove` is one formula for the three guitarists; `who` only shifts its phase. mex is separate. Write four performers, each with their own stance, moves, energy
and habits: melvin the frontman, blindhustler the show-off, Zerobarbecue117 loose and goofy with his tongue out, mex heavy behind the kit. Have them play to each other. Moves come from the part they play, not a shared beat.

**7. Joints spinning or bending the wrong way.** Found, measured on the exported timeline: joints turn **up to 180 degrees in half a tick**. Jumps over 25 degrees: the guitarists' thighs and shins 250 to 630
times each, mex's right forearm 633, right arm 423. Bad ticks: Zero's legs 8262, 9020, 12263, 12705; blind's legs 9621, 9744, 12600, right arm 11633; melvin's legs 9013, 11541, 12027, 13104, right arm 13003; mex's right arm 9222, 9711, 10775. All
go through `Band.limb` -> `Ik.solve(root, target, a, b, pole, 0.15)`. **Cause (reproduced in numbers, the solver is fine):** `Band.limb` rolls each bone toward
  `front * 1.2 - bend * 0.45`; once a knee is bent more than 2.67 px (1.2 / 0.45) the bend wins and the leg's front turns to its back. The bounce crosses that
  line on every beat. An elbow's roll also flips when `bend.dot(front)` changes sign. Roll by the limb's own hinge (the pole's side), not by the bend, then **add a
joint-speed and bend-direction rule to `OfrendaSimTest`**: today it passes all this, so its PASS says nothing about joints.

### Order to work in
1. The user's OK on `docs/FINALE_ACT4.md` and its §6 questions. Script before animation.
2. Fix the foundations: ticking mobs (1), no bounce (5), joints (7), instrument map (4). Each with a check that would have caught it.
3. New mobs and bosses captured (2, 8), ghosts (14), four performers (6).
4. Re-cut the act (3, 9 to 13), voice the new lines, simulate, **watch it at full speed**, send it.

**A lesson from this round:** I judged the video from stills, and stills cannot show static mobs, spinning joints or everyone moving the same. Render short clips and compare frames a few ticks apart.

**Keep:** the bar scene, name cards, Papon's jokes about the players, the sax and trombone Papons, simple flat mouths, the song's lifted ending. To send a video to the user's phone it must be under 30 MB.

## 1. Where it stands

| Act | What | State |
|---|---|---|
| I | The ofrenda: his ghost comes to his own memorial (FINALE.md §5) | Run in game, approved |
| II | The road, in his ghost van (§6) | Simulator PASS, voiced; not run in game |
| III | The line outside the venue (§7) | Simulator PASS, voiced; not run in game |
| IV | **The show**: he greets the room, announces the four, the whole song as a music video, the bar with Ignis, the blackout (§9; takes in the old V and VI) | Simulator and critic PASS, voiced; **the user watched it and wants it reworked: §0**; never run in game |
| VII | Dawn and the cards (§12) | Script only |

**Act IV was rebuilt on 2026-12-21** when the user said the party made no sense before the band played (their words: FINALE.md §9).
- His drink is in his **left** hand, at the fist's real place in each clip (`HeldAt`, generated by `tools/finale_hand.py`).
- Ignis is posed by our own rig (`Show.ignisBone`), not the mod's animation; his arm at the toast is solved to reach Papon's glass.
- The four are puppets of the players' skins (`Band`), their instruments props (`tools/finale_props/show`).

## 2. What the user wants (their words decide)

(Where this differs from §0, §0 is newer and wins.)

- Goofy, "like a cheesy ending to a movie", but short: the first Act IV was "way way too long" with "too many interactions". The jokes
  belong **during the song**, about ten of them, 3 to 6 s each.
- **No reused voice lines, from anyone**: "players automatically know". New lines, each cloned in that character's own voice. (The one kept
  take in the plan is the singer's count-in, `band.count`: it is the band's. Say so if asked.)
- The room **packed**, and 90% **modded** mobs, the real ones, in the renders and simulations too.
- The lady Papons: Papons in skirts, full size, not crying. Ordinary Papons never speak.
- Not "flat and stiff"; faces and lips must move; he should be charismatic. "The camera shake is way too much" (Act II): no drift or shake there.
- "Triple verify everything", and keep the simulation, bake and render fast.
- The animatic goes to the user for approval **before** any run in game.

## 3. How it works

**One pure timeline.** Nothing is simulated or random at run time: every actor, prop, camera and face is a function of the scene tick `t`,
so the game, the simulator and the animatic show the same film.

| File (`src/main/java/com/groid/papon/finale/`) | Holds |
|---|---|
| `Ofrenda` | The clock: every beat as an `int` built from the one before; `LINES` (his), `SAID` (others'), sounds, ducking |
| `OfrendaBlocking` | Where he and the mourners are, his clips by time (`G_CLIP`) |
| `Room` | Act IV: cast, paths, props, the conga, the crowd |
| `Rope`, `Road` | Acts III and II |
| `OfrendaFace` | Every face: his lip sync and moods (`MOOD`), the mourners', the party Papons' (`guest`) |
| `Acting`, `Posing` | Gaze, breath, sway on top of the clips; what both the game and the simulator set on bones |
| `MobSizes` | **Generated**: each mob's body as drawn |
| `client/OfrendaCamera` | The takes: `Take(from, to, name, Size, shot, marks, seeThrough)`; the first mark is the subject |
| `client/LineCast` | Draws the cast in game as client-only copies |

`len("line_id", fallback)` gives a line's real recorded length (from `voice/boss2.json`), so **new recordings move every later beat**. Bosses'
lines (`cast_*`) are not in that file: their fallback is set by hand (Ignis: 36 ticks). Always rerun the simulator after a voice change.

## 4. The loop to work in

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```
```bash
tools/finale_sim.sh
```
About 20 s on a quiet Mac (it was 90 to 145 s). `--take NAME` or `--from T --to T` checks a stretch, `--self` proves that every rule catches a
broken take. It must print `PASS` **and** `critic: PASS`. Reports: `build/finale/act1_report.txt` (camera, framing, sight, cuts, continuity,
lines, blocking) and `critic_report.txt` (the engine's film critic). Its warnings are advice, about 96 of them; failures are not.

```bash
python3.11 tools/finale_animatic.py --strip 6830,6965,7200 --size 640x360 --no-aa
```
Stills to `build/finale/strip.png`. **Look at them**: the simulator cannot see an ugly frame. `--cam "EYE>TARGET@FOV"` tries a camera without
touching Java. The animatic reads the simulator's export, so run the simulator first.

```bash
python3.11 tools/finale_animatic.py --take love,picture --fps 20 --size 854x480 --no-aa --clean --out build/finale/act4_show.mp4
```
Act IV with sound (6,558 frames). The set's faces are cached in `build/finale/cache`; run the simulator **with** poses first, or every start reads all
the frames.

## 5. Techniques worth keeping

- **Real mobs.** `./gradlew packLibs` copies the pack's mod jars to `libs/`. `./gradlew runClient -Pmobcapture=tools/finale_mobs.txt` runs
  `client/dev/MobCapture`: each mob's own renderer draws into a recording buffer (idle and walk, 20 frames), saved to `run/mobcapture/`.
  `tools/mob_meshes.py sheet out.png` shows all 78, `sizes` writes `MobSizes`. Captures are gitignored: redo them on a new machine.
- **Bodies as drawn, not hitboxes.** The bosses' models dwarf their hitboxes (Azazel's 13 blocks tall, the Ur-Ghast's 19). A body is the middle 80%
  of the drawn surface, so a held-out sword does not count, and its middle can be off the feet (`MobSizes.offset`). `Room.fit(id, height)`
  scales a boss to a height, about 3 blocks. Only Act IV uses drawn sizes; Act III keeps the hitboxes it was laid out with.
- **The crowd** (`Room.crowd`) fills a jittered grid and rejects spots on his path (`HIS_WAY`), the conga, the furniture, other bodies and the camera lines
  (`SIGHT`). Move a camera and you may need a new `SIGHT` line. Never place crowd by hand.
- **Light a gag.** The hall goes dark for the song. `Show.KEYS` puts a soft lamp over a place for as long as its cut (the game, the simulator's export and the
  animatic read the same list). Check a new one in a strip.
- **Party faces.** The mourner rig has tear streams that show at full length unless a face scales them to 0. That was the "crying". Any Papon on
  that rig needs `OfrendaFace.mourner` or `.guest`. The muchachas' dress is the bone `lady` (hat code 3), from `tools/gen_finale_mourner.py`.
- **Acting pass.** `tools/acting.py`, run by `gen_finale_anims.py` on every finale clip: overlap, offset limbs, anticipation, moving holds. Never key a face bone in a clip.
- **Voices.** Papon: `tools/gen_boss_voice.py --only a,b` (text and mood in `LINES`, moods in `DIRECTION`; 12 takes from each of two references,
  picked by Whisper and speaker match). Bosses: `tools/gen_cast_voice.py`, cloned from their shipped Groid World lines, because the
  original references are not on this Mac. Both run on Modal (profile `melvinczyk`) and cost the user a little money.
- **Cut-off endings.** The clone stops inside its last syllable. Lines are spoken with " Hmm." after them and cut in the silence before it. **Check a spectrogram**:
  the last word must fade out. Ignis's hall echo was cut with the pad, so `hall()` puts a tail back.
- **Speed.** The simulator's time went on testing every pair of about 200 bodies; a bounding-circle test first removed it with an identical report. Still slow:
  the full clip bake (`gen_finale_anims.py`, 15 minutes or more). **`--only g_grin,g_bar` bakes just those of his clips, about 10 s each.** After
  changing a clip he holds his glass in, run `tools/finale_hand.py`.

## 6. Traps

- **Static order in `Room`**: a field used by the static block must be declared above it, and one that is not a compile-time constant reads as 0 before its
  line runs. A `CONGA = SHUT` did this: the conga's speed came out wrong and the girls flew across the room.
- `TAKEN` is when the conga's head reaches the girls' stools; `buildConga` solves the speed for it. Do not set the speed by hand.
- Orion stands behind his knights from most angles: mark the girls, not him, in `taken`.
- A new Java file the simulator needs must be added to `SRC` in `tools/finale_sim.sh`.
- Bump `FinaleSet.VERSION` whenever the set changes (8 now, for the drum riser), or the old room stays in a world.
- Never edit generated JSON or `MobSizes`; edit the script. Never `compileJava` while a dev client starts.
- Do not commit `.sync-conflict-copies/` or iCloud's `* 2` files.
- Another session may be running Java or Minecraft on this Mac. Leave its processes alone; timings double while it runs.

## 7. Next steps, in order

1. **§0, all of it**, then a new video and the user's approval. Nothing below starts before that.
2. **Draw the show in game** :
   - written and compiling, never run: `client/PuppetRenderer` (the four, the horns, Ignis, the has-beens), the show's light on mobs and props
     (`LineCast.lit`: the shader colour between batches), the title cards and the flash (`OfrendaScript.hud`), the `stage` and `lever` cue places;
   - still to write: **the set going dark** (`NightLight` only knows the coliseum), the group photo's frame, the Cave Dweller's eyes layer;
   - Helvar (`block_factorys_bosses:underworld_knight`): his own idle is a fighting crouch; at the table he must hold his rest pose, as the animatic
     shows him (`mob_meshes.STANDING`).
3. Run Acts II to IV in game: `./gradlew runClient -Pautoshot=finale:<tick>` (Act IV starts at 6782). Look at faces, skirts, mobs whose legs do not
   move, and the frame rate: about 200 mobs in one room has **never been measured**. Free disk first.
4. Credit the Cave Dweller (MIT) and everything else borrowed in `docs/THIRD_PARTY.md` (it does not exist yet).
5. Act VII, dawn and the cards (FINALE.md §12). Open questions for the user: FINALE.md §15.

Weak spots: five ids have no capture and draw as stand-ins in the animatic (emu, Paimon, creeper, enderman, witch); the Naga is a head only; nobody has
*listened* to the new lines, only measured them (words, speaker match, spectrogram).

## 8. Last check

2026-12-21, on the version the user rejected: simulator PASS, critic PASS (0 failures, 160 warnings), self-test caught every broken take. No
`./gradlew build` since the rewrite; Acts II to IV have never run in game. **These checks cover camera and staging only, not whether anything moves well.**
