# Handoff: the finale "Last Call" (2026-12-21)

For the next agent. Read this first, then `docs/FINALE.md` (the script and directing rules, act by act) and `CLAUDE.md` (the component
map). Branch `claude/finale-act1`; never work on `main`. Everything here is about the ending cutscene of the whole Groid Pack.

## 0. START HERE: Act IV, third version (2026-12-22)

Rebuilt from the user's 14 notes on the first draft and the two after them (below, in their words). Script as built: `docs/FINALE_ACT4.md`. Second rough draft: `build/finale/act4_draft2.mp4` (480x270, 10 fps, sound). **Not
approved yet, never run in game.** Next: their notes on draft 2, then the clean render, then in game.

### The user's 14 notes on the first draft (2026-12-22, their words): the current brief, over everything older

1. *"You are being too direct with some jokes like the one with the enforcer being "I am the benchmark" its too in your face and direct, like yeah the joke was that he was really hard and you are strong if you can beat him, not him directly
   saying "I am the benchmark" thats so stupid. Same with the other ones like what is the deal with the Better Minoshroom, just cut that its so stupid. Same thing with giving blindhustler a weapon and giving zero barbeceue a stone, like it makes
   no sense and its too direct and forced. Like Paimon saying none shall pass, what even is this its so dumb."*
2. *"The wisps are way too big, look at how they are in game. You also render them correctly, they arent 2 arts they are 1 whole part, bottom and top."* (read as: rendered **in**correctly; one whole body, top and bottom joined)
3. *"Don't use Azazel's true form, just only use the charriot form."*
4. *"You make too many jokes that make no sesne and have no real plot points and dont get it. Like whats the joke with "We cant order yet the naga hasnt" it makes no sense and is so stupid, same thing with the Obliterator saying he will find them
   like what does this mean? They dont flow together and just seem like jokes you would need to really look into to understand."*
5. *"Cut the junk with Papon being the backup singer because he literally doesnt even sing and it just is really stupid."*
6. *"Papon should use wording like "can't" and "won't" and "wouldnt" instead of "cannot" and things like that."*
7. *"For the intros they are stupid and make no sense, like Helvar is the big bad guy, you would think he would be in a little more scenes. And so would Ignis and others."*
8. *"We like the playful scene like the boulder being run into the kobolds"*
9. *"The scene with the gorger and the meature makes 0 sense, we barely saw a gorger so just cut that mob from it."*
10. *"Papon doesnt even grab the bar in his bar scene, he just floats."*
11. *"The stupid roaring knight with aura is stupid and a bad joke, we want more bosses with voice lines because its more fun. Also the Tremorzilla scene is too fast and we dont know whats going on, maybe make it so that it cuts the power out and
    then the Dragonzilla comes and Tremorzilla is scared and holds its ehad down in shame."*
12. *"The scene with the old players is so stupid, dont ever make a theme based on the name of the character name, its so dumb and makes no sense. Just have them in the front and be like "We missed you guys, it wasa lot of fun but we are glad you
    could play with us" or something and have them come on stage too."*
13. *"The music loops over, you made it so that the song loops which isnt correct"*
14. *"We still want a cave dweller scene."*

### And one more (2026-12-22, while the notes were being worked on)

*"We want to make it lighthearted and have them all reunite, like the scene with papon and ignis, also you dont animate Helvar correctly and hes too small too, and you need to make sure you are animating all of them correctly."*

### How we work now (the user, 2026-12-21: *"why does this take so long, we need to seriously revise how we do this... almost 2 hours for 1 view of the render"*)

1. **Picture first.** A rough draft goes to the user as soon as it can be drawn, with its faults listed. No polishing rules or chasing the critic before they have seen it.
2. **Only what changed.** `tools/finale_quick.sh lamp,greet` simulates and draws just those takes, with sound, to `build/finale/quick.mp4` (`STILLS=1` for eight stills; `8277 8465` for ticks). Send that, not the act.
3. **Full checks last**: `tools/finale_sim.sh --self` and the critic once, on what they liked, before the clean render and before any run in game.
   *Where the two hours went (2026-12-21):* rounds of simulator rules before anybody had seen a frame. The act itself draws in about 6 minutes as a draft; its sound took longer than that because the mixer read 38 MB files
   again and again (fixed: `heard`, about 2 minutes on a busy Mac). `--sound-for silent.mp4` mixes new sound onto a finished picture without drawing it again.
4. Notes from the user go into one list, fixed together, then one new draft.
5. Everything added is written here the same day.

**Speed (2026-12-22; output checked identical to the old: 22 frames pixel for pixel, the sound bit for bit, the simulator's report the same):**

| | before | now |
|---|---|---|
| one scene, edit to video (`tools/finale_quick.sh farmed,tally`, 16 s of film) | minutes | about 25 s; `DRAW=1` (draw only) 9 s |
| simulator, `--self` with the critic | 3 min and more | 35 s; `--no-critic` 20 s |
| the act's sound | 134 s | 10 s |
| renderer start-up | 12 to 15 s | 2.5 s |

**Speed, second pass (2026-12-22, `claude/cine-speed-51436a`, merged into this branch the same day: the whole Act IV draft drew in 49 s, same sound, same picture as draft 2; the gags' lamps still reach the giants outside the window, `finale_raster.lights`)**, measured on a busy Mac (another session rendering), before and after side by side:

| | before | now |
|---|---|---|
| Act IV draft with sound, everything drawn | 273 s (585 s of processor) | 65 s (182) |
| the same again with nothing changed, or one scene changed | 273 s | a few seconds: only pieces that changed are drawn |
| a draft frame of Act IV / a clean 1280x720 frame (processor) | 85 ms / 345 ms | 28 ms / 205 ms |
| `finale_sim.sh --self` (processor) | 214 s | 178 s; frames no longer wait for the checks |
| the critic, with Cinematic Engine 1.7 | 33 s | 17 s, same verdicts |
| his poses (every run) | 18.8 s | 8.2 s |

- **A piece a take** (`finale_animatic.py`, `Cuts`): every take is drawn and encoded on its own into `build/finale/cache/cuts` (3 GB at most, the oldest go first) and joined without encoding again. A piece is drawn again when its frames, poses, words,
  set, meshes, puppets, mobs or the drawing scripts change; `--fresh` draws everything whatever is kept. Pictures before encoding are the old ones pixel for pixel (273 draft frames, 24 clean ones, strips, stills, `--cam`, `--clip`), the
  sound bit for bit; the mp4 itself is compressed a piece at a time, so its bytes differ.
- The set's faces hidden behind other blocks are left out before drawing (`finale_raster.walls`); drawing stays in one compiled `quads`. Mobs' faces are kept solid first, then see-through, then glowing (`mob_meshes.py sheet` therefore draws two of its 135 a little differently).
- `finale_sim.sh` runs five parts side by side: `check`, `frames` (the timeline for the animatic, even when a rule breaks), `poses`, `critic`, `self`.
- Left in the finale's own Java (not done, to keep its files free): remember `OfrendaBlocking.ghost(t)` for the last few hundred times asked (`Acting.later` asks it hundreds of times a frame through its springs, in game too),
  binary search in `OfrendaBlocking.Keys.idx`, keep `Line.ticks()`/`Said.ticks()` instead of a map lookup each call.
- **In game: Cinematic Engine 1.7.0** (GroidCinematics branch `claude/cine-speed`, not merged or released): Act I ran on it for 80 s, no error, on time. To take it up: its jar into `libs/`,
  `cinematicengine_version=1.7.0`. It keeps picture and sound together after a hang, moves zooms and rolls every frame, and logs each slow frame with its take (`[cine] slow: ...`).
  Worth adding in `OfrendaScript` then: `.preload(p -> p.sounds(...))` with the lines and effects (the first playing of a sound is otherwise 16 to 410 ms late), and
  `CineFx.seen(at, 3)` before drawing the mourners, the crowd and the props behind the camera (actors are 23% of the frame in Act I, props 7%; keep the takes' first ticks in mind: a GeckoLib clip starts when it is first drawn).

- `finale_quick.sh <takes | from to | act1..act4 | all>`: the one command. `STILLS=N` for stills, `DRAW=1` to only draw. It simulates the whole film by itself when the change moved other takes, and stops if Java did not compile.
- `finale_sim.sh`: its parts are processes side by side (`--no-critic`, `--no-poses`); logs in `build/finale/simclasses/*.log`. The self-test only re-checks Act I.
- `finale_animatic.py`: frames are read one line at a time from mapped files; decoded sounds are kept in `build/finale/cache/pcm`; mobs worked out once in `build/finale/cache/mobs` (about 500 MB, safe to delete; rebuilt when a capture or `mob_meshes.py` changes);
  off-screen mobs skipped; a repeated frame drawn once; sound mixed beside the picture. Default jobs = cores - 1.

Only `finale_quick.sh` for one scene at a time: it writes into `build/finale`, so never while a render is reading it. A change that moves later beats (a new voice line, a constant in `Ofrenda`) needs one full
`tools/finale_sim.sh` (`--no-critic` skips the slowest part; run it in the background).

### What each note became

| Note | What was done |
|---|---|
| 1, 4, 9, 11 forced or obscure jokes | cut (list in the script's §4). The introductions are answered by a boss who fought that player; Orion and Helvar, the two machines, *"Best of three?"*, the box |
| 2 Wisps | `Wisps`: in-game size; the rig's body and tentacles are one piece (`gen_puppets.py`) |
| 3 True Azazel | gone everywhere; only `chariot` |
| 5 backup singer | gone; he plays air guitar beside the solo (`g_airguitar`) |
| 6 contractions | 12 of his lines retaken |
| 7 Helvar, Ignis | Helvar has six scenes, Ignis two (the bar; the Enforcer and the box) |
| 8 bowling | kept |
| 10 the bar | his ten bar clips re-posed with both fists on the counter, his stool and Ignis moved up to it (`Room.STOOL`, `HIS_SPOT`, `IGNIS_BY`, `IGNIS_SPOT`). Measured: fists within 0.05 of the counter's top |
| 11 Tremorzilla | five takes: dances, tail hits the pole, black, Dagonzilla (`benstitans:dagonzilla`) rises, shame, puts it back up |
| 12 old players | front row, names only, *"We missed you guys"*, up on stage |
| 13 the loop | the song's bed closes at 193.5 s of 193.6 |
| 14 cave dweller | lights a candle in the blackout (`cave_dweller:cave_dweller` 1.6.4, MIT: `docs/THIRD_PARTY.md`), our own rig |
| reunion, Helvar | Helvar bigger (`Bosses`, poses in `puppets/helvar_poses.json`, read from his own mod's animations by `tools/bedrock_clip.py`) |

### How it is built (`src/main/java/com/groid/papon/finale/`)

| File | What it does now |
|---|---|
| `Ofrenda` | Act IV's clock: every beat a named constant, `ROOM` to `END` (14960); lines, `SAID` (the cast's), cues, sound beds |
| `Room` | everybody's place and clip over time: `by(t, new S(from, at, yaw, clip, since, look), ...)`; `cut` snaps a change of place to a camera cut within 14 ticks. Papon's `PATH`. Giants outside the window: `STRAWS`. The crowd is cleared from the lens and round the cast (`inShot`, `clear`) |
| `Bosses` | Helvar, Orion's helpers, Demon Lord, Chariot, the cave dweller: rigs posed by the clock; `hand` = where a held thing sits |
| `Ghosts` | the five old players: front row, wave, nod, hop on stage |
| `Wisps`, `Bubbles` | the four Wisps (where, face, body language, light); every text line and the players' name tags |
| `Show` | the record's clock, `dark(t)`, `KEYS` (lamps over scenes; lit by the actor's **feet**, so a giant's lamp goes down at its feet), Ignis's rig |
| `Band`, `Horns`, `Puppet` | the four, the sax and trombone, how they hold and play |
| `client/ShowCamera` | the takes; `v(x, up, z)`; helpers `on`, `wisp`, `wisps`, `ghostly`, `live` |
| `client/MobActs` | what each captured mob does by clip name. A new clip needs `./gradlew runClient -Pmobcapture=<list>`, then `mob_meshes.py sizes` |
| `HeldAt` | generated (`tools/finale_hand.py`) after any change to his bar clips |

Clips (`gen_finale_anims.py --only a,b`, about 12 s each, one at a time). Voices: Papon `gen_boss_voice.py`, bosses `gen_cast_voice.py`: measured, **nobody has listened to the 12 new boss lines and 13 of his**.
Simulator exemptions added: `TOGETHER` pairs that are meant to touch (hug, wrestle, box, spiders in front of Tremorzilla), Dagonzilla and the kneeling Enforcer under the ground, the two at the bar against the counter's planks.

### Every shot of Act IV, by name and tick

`backs` 6873-6917, `wisps` 6917-6975, `theyall` 6975-7137, `seat` 7137-7243, `apology` 7243-7293, `oweme` 7293-7350, `slide` 7350-7399, `franklin` 7399-7575, `farmed` 7575-7627, `yeah1` 7627-7688, `yeah2` 7688-7723, `yeah3` 7723-7762, `secs` 7762-7864, `laughing` 7864-7894, `silence` 7894-7920, `hop` 7920-7964, `sip` 7964-7992, `phew` 7992-8072, `chests` 8072-8196, `scan` 8196-8306, `hugq` 8306-8360, `machines` 8360-8434, `lamp` 8434-8562, `greet` 8562-8626, `kobold` 8626-8750, `mic` 8750-8811, `ofcourse` 8811-8839, `flight` 8839-8923, `reason` 8923-9010, `card` 9010-9117, `groids` 9117-9235, `lights4` 9235-9309, `ann_mex` 9309-9457, `in_mex` 9457-9509, `nine` 9509-9583, `ann_zero` 9583-9729, `in_zero` 9729-9789, `went` 9789-9855, `ann_blind` 9855-9993, `in_blind` 9993-10062, `buried` 10062-10142, `ann_melvin` 10142-10304, `in_melvin` 10304-10362, `zombiebow` 10362-10408, `isawit` 10408-10459, `flamingo` 10459-10514, `noise` 10514-10652, `clicks` 10652-10708, `strings` 10708-10764, `riff` 10764-10816, `hit` 10816-10867, `booth` 10867-10957, `foot` 10957-11015, `ilike` 11015-11063, `wheels` 11063-11129, `junk1` 11129-11177, `junk2` 11177-11259, `junk3` 11259-11313, `wrestle` 11313-11366, `three` 11366-11423, `troll` 11423-11460, `strike` 11460-11494, `again` 11494-11530, `window` 11530-11650, `chorus1` 11650-11717, `cameback` 11717-11824, `sirok` 11824-11932, `hola` 11932-12001, `taken` 12001-12051, `onedance` 12051-12178, `ignis` 12178-12230, `soulfire` 12230-12256, `changed` 12256-12300, `whystart` 12300-12388, `verse2` 12388-12408, `riff2` 12408-12439, `notable` 12439-12550, `laugh` 12550-12591, `clink` 12591-12634, `chorus2` 12634-12675, `bass2` 12675-12711, `holddrink` 12711-12782, `airguitar` 12782-12862, `solo` 12862-12942, `dancing` 12942-13017, `nothing` 13017-13038, `father` 13038-13134, `eyes` 13134-13178, `light` 13178-13202, `lanterns` 13202-13278, `bestnight` 13278-13324, `putback` 13324-13396, `burst` 13396-13441, `held` 13441-13506, `doubt` 13506-13563, `you` 13563-13640, `box` 13640-13727, `shh` 13727-13782, `missed1` 13782-13827, `missed2` 13827-13868, `missed3` 13868-13909, `getup` 13909-13985, `up` 13985-14069, `foundit` 14069-14113, `surf` 14113-14146, `forme` 14146-14202, `banger` 14202-14244, `flatout` 14244-14281, `hug` 14281-14307, `straws` 14307-14346, `hi` 14346-14385, `paid` 14385-14451, `lasthit` 14451-14521, `junktoo` 14521-14611, `smile` 14611-14674, `lens` 14674-14960

### Known faults and what is left

- Emu and creeper have no recording (stand-ins in the preview only).
- The critic's warnings are taste: many takes measure one size wider than they are called, most are at eye level.
- Delete, once draft 2 is approved: old cast lines nobody uses (`enforcer_benchmark`, `helvar_again/eight/noted`, `obliterator_ready`, `paimon_pass`), Papon's `finale_backup/amateur/start/front`, props of cut gags, Act VII's cards for the two has-beens.
- In game nothing of Acts II to IV has run: bubbles, photo, set going dark, name tags are written, never seen.

## 0b. The user's 14 points on the first Act IV (2026-12-21): all answered in the new script, kept as the brief

**The new script is `docs/FINALE_ACT4.md`: approved with changes on 2026-12-21, being built.**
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
| IV | **The show**: he greets the room, announces the four, the whole song as a music video, the bar with Ignis, the blackout (§9; takes in the old V and VI) | Simulator and critic PASS, voiced; rebuilt after the user's 14 points: **§0**; rough draft with the user; never run in game |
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

1. **The user's notes on the draft (§0)**, scene by scene with `finale_quick.sh`, then the clean render and their approval. Nothing below starts before that.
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
