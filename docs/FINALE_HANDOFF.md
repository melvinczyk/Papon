# Handoff: the finale "Last Call" (2026-12-21)

For the next agent. Read this first, then `docs/FINALE.md` (the script and directing rules, act by act) and `CLAUDE.md` (the component
map). Branch `claude/finale-act1`; never work on `main`. Everything here is about the ending cutscene of the whole Groid Pack.

## 1. Where it stands

| Act | What | State |
|---|---|---|
| I | The ofrenda: his ghost comes to his own memorial (FINALE.md §5) | Run in game, approved |
| II | The road, in his ghost van (§6) | Simulator PASS, voiced; not run in game |
| III | The line outside the venue (§7) | Simulator PASS, voiced; not run in game |
| IV | The party (§9), about 52 s with its fade (the user asked for "about 45 s") | Built, voiced; **the user has not seen this version**; not run in game |
| V | Backstage (§10) | Script only |
| VI | The show, *The Impression That I Get* with the gags as cutaways (§11) | Script only |
| VII | Dawn and the cards (§12) | Script only |

**The very last edit, and its check.** The shot `onedance` (he is folded on the bar: "...and I cannot get ONE dance") was moved to
`(27.0, y + 1.4, 569.6)` so his mouth is in frame, and its mark lowered 0.4 to where the slumped pose has his eyes. See §8 for the
result of the simulator run on that edit. `build/finale/act4_animatic.mp4` was rendered again after it.

## 2. What the user wants (their words decide)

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
python3.11 tools/finale_animatic.py --take love,goes --fps 20 --size 960x540 --no-aa --clean --out build/finale/act4_animatic.mp4
```
Act IV with sound, about 50 s to render.

## 5. Techniques worth keeping

- **Real mobs.** `./gradlew packLibs` copies the pack's mod jars to `libs/`. `./gradlew runClient -Pmobcapture=tools/finale_mobs.txt` runs
  `client/dev/MobCapture`: each mob's own renderer draws into a recording buffer (idle and walk, 20 frames), saved to `run/mobcapture/`.
  `tools/mob_meshes.py sheet out.png` shows all 78, `sizes` writes `MobSizes`. Captures are gitignored: redo them on a new machine.
- **Bodies as drawn, not hitboxes.** The bosses' models dwarf their hitboxes (Azazel's 13 blocks tall, the Ur-Ghast's 19). A body is the middle 80%
  of the drawn surface, so a held-out sword does not count, and its middle can be off the feet (`MobSizes.offset`). `Room.fit(id, height)`
  scales a boss to a height, about 3 blocks. Only Act IV uses drawn sizes; Act III keeps the hitboxes it was laid out with.
- **The crowd** (`Room.crowd`) fills a jittered grid and rejects spots on his path (`HIS_WAY`), the conga, the furniture, other bodies and the camera lines
  (`SIGHT`). Move a camera and you may need a new `SIGHT` line. Never place crowd by hand.
- **Party faces.** The mourner rig has tear streams that show at full length unless a face scales them to 0. That was the "crying". Any Papon on
  that rig needs `OfrendaFace.mourner` or `.guest`. The muchachas' dress is the bone `lady` (hat code 3), from `tools/gen_finale_mourner.py`.
- **Acting pass.** `tools/acting.py`, run by `gen_finale_anims.py` on every finale clip: overlap, offset limbs, anticipation, moving holds. Never key a face bone in a clip.
- **Voices.** Papon: `tools/gen_boss_voice.py --only a,b` (text and mood in `LINES`, moods in `DIRECTION`; 12 takes from each of two references,
  picked by Whisper and speaker match). Bosses: `tools/gen_cast_voice.py`, cloned from their shipped Groid World lines, because the
  original references are not on this Mac. Both run on Modal (profile `melvinczyk`) and cost the user a little money.
- **Cut-off endings.** The clone stops inside its last syllable. Lines are spoken with " Hmm." after them and cut in the silence before it. **Check a spectrogram**:
  the last word must fade out. Ignis's hall echo was cut with the pad, so `hall()` puts a tail back.
- **Speed.** The simulator's time went on testing every pair of about 200 bodies; a bounding-circle test first removed it with an identical report. Still slow:
  the clip bake (`gen_finale_anims.py`, 15 minutes or more).

## 6. Traps

- **Static order in `Room`**: a field used by the static block must be declared above it, and one that is not a compile-time constant reads as 0 before its
  line runs. A `CONGA = SHUT` did this: the conga's speed came out wrong and the girls flew across the room.
- `TAKEN` is when the conga's head reaches the girls' stools; `buildConga` solves the speed for it. Do not set the speed by hand.
- Orion stands behind his knights from most angles: mark the girls, not him, in `taken`.
- A new Java file the simulator needs must be added to `SRC` in `tools/finale_sim.sh`.
- Bump `FinaleSet.VERSION` whenever the set changes (7 now, for the new chandeliers), or the old room stays in a world.
- Never edit generated JSON or `MobSizes`; edit the script. Never `compileJava` while a dev client starts.
- Do not commit `.sync-conflict-copies/` or iCloud's `* 2` files.
- Another session may be running Java or Minecraft on this Mac. Leave its processes alone; timings double while it runs.

## 7. Next steps, in order

1. If §8 does not say PASS, fix `onedance` until it does (another angle for the jump cut, the mark for the framing).
2. Watch `build/finale/act4_animatic.mp4` (gitignored: render it with §4 on another machine) and **send it to the user**. Tell them it is about 52 s, not 45: his recorded lines came out longer
   than planned. To cut more: the leading breaths in `finale_notable` and `finale_whystart` (about 0.9 s each), or the drinks (`TWO` to `CHANGED`).
3. Known weak spots to look at: five ids have no capture and draw as stand-ins in the animatic (emu, Paimon, creeper, enderman, witch); the
   Naga is a head only (its body is separate parts); nobody has *listened* to the new lines, only measured them (words, speaker match, spectrogram).
4. After their OK, run Acts II to IV in game: `./gradlew runClient -Pautoshot=finale:<tick>` seeks to a tick (Act IV starts at 6782). Look for the faces and skirts,
   mobs whose legs do not move, and frame rate: about 200 mobs in one room has **never been measured in game**.
5. Then Act V, then Act VI. The song needs `python tools/gen_song.py --song impression` for its beat map; the user's file belongs at
   `tools/src/song/impression.mp3`, but **that folder is empty on this Mac today**: ask the user for it, never download it.
6. The bosses' song lines are listed in FINALE.md §13 (Helvar, Azazel, Harbinger, Obliterator, Scylla, Ignis's second). Add each to `LINES` in
   `gen_cast_voice.py`. The Harbinger and the Obliterator have machine voices in Groid World: cloning those is untried.
7. Open questions for the user: FINALE.md §15.

## 8. Last check

On the last `onedance` edit: simulator PASS, critic PASS (0 failures, 97 warnings), 18 s; `./gradlew compileJava` passes. No `./gradlew build` and no
run in game since the Act IV rebuild.
