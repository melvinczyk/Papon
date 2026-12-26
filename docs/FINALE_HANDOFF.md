# Handoff: the finale "Last Call" (2026-12-22)

For the next agent. Read this first, then `docs/FINALE.md` (the script and directing rules, act by act) and `CLAUDE.md` (the component
map). Branch `claude/finale-act1`; never work on `main`. Everything here is about the ending cutscene of the whole Groid Pack.

## 0-solid. Nobody walks through anything (2026-12-25, the user: "fix inconsistencies in it like the possessed paladin walks right through a chair"): simulator only, **not seen in game**

- **`python3.11 tools/finale_through.py`** (after `finale_sim.sh`; about 25 s): bodies in props, in blocks and in each other, what comes, goes or jumps within a shot, and what is elsewhere after a cut that shows the same place. Only what the
  camera sees, worst first. What it still lists is meant: people sat on chairs, the coats kobold, the maestro's hug, the slime splitting, the bowling, `BIG` holding `SMALL`, whoever changes place between two gags.
- Fixed: the Paladin (the spare chair stood in his way in; he goes round his own), the Enforcer beside the chair he brings, Makima before her chair, the girls one behind the other after the Paladin, nobody of the crowd in the doors' swing,
  a stool under the slime, the glasses along the bar from out of the picture, Papon's card and Melvin's phone until the cut. What a gag needs is there from its cut on and until one (`cut(...)` in `Room.props`): do the same for a new one.
- Gerbin's pillow was never seen in the simulator (recorded 6000 blocks from itself: `mob_meshes.work_out`).

## 0-retouch. Every animation of Acts I to IV gone over (2026-12-25, "Retouch the animations to make them all better"): with the user, simulator only, **not seen in game**

No joke, line, time or order changed. Rules, critic, arms and snaps checked. What was wrong most: clips that ended before their shot did (he stood frozen up to 13 s), and the same gesture for everybody.
- **A clip of his own for each player's announcement** (`g_mc_<x>`, acted to the words; `g_fling_<x>` on into the next), and `g_host`, `g_getup`, `g_noise`, `g_groids`, `g_hurrah`. Written with `played()` in `gen_finale_anims.py` ("the retouch"):
  one row a pose, everything the row does not say eased.
- **Remade under their old names** (`RETOUCHED`): stand, vip, glide, walk, dangle, wheel, drive, admire, honest, smug, awe. **Longer** (`LONGER`), so nothing stops in its shot; clips held longer than they last breathe on (`ALIVE`).
- **Weight** (`acting.weight`): he leans away from an arm that goes up, rises and stretches with it, his body a moment ahead of the hand. The truck's rig has none: the fight's locked clips are as they were.
- **His tail turns with his body** (`tail_on`): when he tipped, a slit opened under him and he was seen to be hollow.
- **The mourners** shake in three ways (`m_quake/2/3`, dealt by `QUAKES`), peep, tilt their heads together at the ghost. **The players** stand over one hip and are thrown back by the big hits (`Band.stance`).
- **The trumpeter** (`fin_mop/double/wave`): his waving arm was behind his own head, and in the game his trumpet hung in the air before his mouth (`BandHands` leaves actors out; the simulator hid the trumpet, so it was never seen).
  `gen_band_anims.in_hand` puts it in his left hand. For his arm to be seen up: Z the other way once X is past -90, or X near 0 and Z 130 to 150.
- **Snaps**: the Hydra's straws, Ignis and whoever has to turn right round for the picture (`Rigs.faces`, `between`), the Paladin at his chair, the trombone's slide, the last hit.
- **Baking**: `gen_finale_anims.py` does the clips side by side (all: about 5 minutes, it was 15; `--only a,b` about 1), then `finale_hand.py`. Look at a clip: `finale_hand.py --look`.

To look at in the game: the trumpet in his hand, the announcements against the microphone, the picture.

## 0-touch. The touch-up of Acts I to IV (2026-12-25, once the fight's scenes were locked): with the user, simulator only, **not seen in game**

No joke, line or order changed. Rules and critic PASS. Six things:
- **Moonlight** (`Show.moon`, over everything out of doors before COAST): a little at the wake, the whole road. In the game it is multiplied into the light map (`FinaleLight.map`), in the simulator a frame's three-number `light`.
- **A lamp on whoever a shot is of** (`Show.hung()` = `KEYS` + one on every `rope:` mark of a take, as strong as they need there): a new take has it by itself. Not in the dark (DARK4..BURST4). At most 14 lamps at once; a part of the hall takes 16 (`Lamps.MOST`). The hall and the song's lights are up a little.
- **His face further** (`OfrendaFace.Look.played()`: corners, brows, tilt; the mourners' as well).
- **The altar** holds what his death left: the marigolds and the coupon (`Rope.KEEPS`).
- **The maestro** (`MAESTRO`, 132 ticks after "backs", takes `maestro/through4/jefe4/jefe5`): everybody is cheering a microphone stand but his singer: hat off, runs, the hug goes straight through him; a hand on his head, or as near as it gets. No line. Clip `fin_maestro` (`gen_band_anims.py --only fin_maestro`), `Room.maestro`, `BandState.FIN_MAESTRO`; his shades stay off. Everything after it is 132 ticks later (6.6 s).
- **Captions**: whole lines, in the fight's bar and style (`OfrendaScript.caption` -> `client/Captions`; 2026-12-25, later: the phrase by phrase version was taken out, the user did not like it).

To look at in the game: the moonlight, the maestro's clip and his hat, the captions' timing, the first picture after the black.

## 0-now. Steadier, livelier, lighter (2026-12-22, after the in-game round `8d96c84`)

*"make things more consistent in animation and higher quality, so more unique things and maybe performance too so that players don't have issues and get lagged behind or get frozen"*

- **Everybody has more than one thing to do**: three dances a kind (`MobMoves` `shuffle/sing/air/chase/bow/bob`, dealt out by `MobCastMoves.DANCES` as `party/party2/party3`), another at every section of the song (`Room.verse`), two idles more (`idle2` talks or sniffs, `idle3` listens), taken in turns by each one's own clock, a cheer for each of the four (`Room.about`). Whoever a shot is about is left alone.
- **From one act into the next in five ticks** within a shot (`LineCast.did`, `MobActs.bent`; `acting()` in the animatic).
- **What it costs**: `-Pautoshot=finaleperf:FROM-TO,...` (`client/dev/FinalePerf`: times by part and by body, every freeze). `finale/client/Ahead` makes and rehearses everything during the black opening; `Batch` joins the draws; `FinaleLight` relights only what changed and bakes the hall ahead; out of the picture is not worked out (`FinaleLight.sees`, `seesCar`); `SkinnedMesh.far` thins Makima and the cars across the hall; `Far` keeps the back of the crowd a picture or two, only on a machine under about 48 frames a second.
- **Lighter again (2026-12-23)**: the cost was the render thread's, not the graphics card's. `finale/client/Quick` writes bodies' and glows' corners straight to memory, 256 at a time (off under a shader pack), and `Quick.FAR_FIRST` puts see-through faces in the game's own order ten times as fast; the hall's blocks are kept on the card and lit there (`shaders/core/finale_hall`: `Lamps.light` again in GLSL, **change the two together**; `FinaleLight` falls back to the old way with a shader pack, Fabulous or no shader); the van's sheen is worked out once a corner; the crowd live their ticks spread over the pictures; from the street only those a window or the doorway shows are drawn (`FinaleLight.seesIn`); the hall practises off the screen during the line (`LineCast.practice`), or its first pictures stutter. Compare before and after by `-Pautoshot=finale:T,T,...` frames.
  Measured (mean ms a picture, before -> after): the road 18.8 -> 11, the line 14.5 -> 8.7, into the hall 40.3 -> 22, the machines' table 29.5 -> 18, the bowling 24 -> 15.5, the lamps out 35.8 -> 21.5, the conga 29.1 -> 17, the last picture 26.1 -> 18; all of it played through: no picture over 85 ms (it was 200 and more). Time it with nothing else running: another client makes every number three to five times as long.
- **The user's notes of 2026-12-23, done and looked at in game**: the Wisps talk as in the game (`client/WispWords`: a bubble over the head, kept inside the picture; `finale.wisp` = vanilla's allay at its full level, vanilla plays it at a quarter). The hall has no holes: a gag's floor (`Room.clear`) empties only round its own people and before the lens (`Room.needed`), and the crowd also stands on his way and from the doors to the middle, stepping out shot by shot. The Netherite Monstrosity and the Realm Warden were asleep (`MobActs.awake`; both recorded again); the Realm Warden does the robot with the other three.

## 0. START HERE: the user's 20 notes on Act IV, draft 4 (2026-12-22)

*"A lot better but still some glaring issues."* Their words, shortened only where nothing is lost. Their picks from my gag ideas are under it. **Answered in draft 5 (`build/finale/act4_draft5.mp4`): with the user; what is where is under the picks.**

1. The Skyvern does not fly as it does in game. 2. The Paladin slides into the chair: he must walk to it and take a seat; still a little too big; he takes the drink and **drinks** it.
3. The Harbinger's last word is always pitched up: robotic, flat. 4. Cut Maledictus and Helvar's ledger gag → Maledictus and **Aptrgangr** (below).
5. Helvar's ledger must be Groid World's (`HelvarFx.ledger`: the glowing soul-blue scroll of names). Many characters are stiff, "like they move in 5 fps".
6. The Mutant Wither Skeleton is in its T-pose: use its real animations. 7. Papon's card: not centred on him, he does not look at it, and he does not speak into the microphone.
8. Too few mobs close to the stage, above all when they play. 9. The Enforcer does not stick up his finger. 10. Bowling: the Troll knocks the Bowlder's **head** off and the head rolls, not the whole mob.
11. Tremorzilla still does not open his mouth for the straw; the same with Dagonzilla. 12. The Yeti is **Block Factory's Bosses'**; the sand worm is too small and looks like 5 fps.
13. The mutant creeper: those round it are scared it will blow up; it farts; they are disgusted. More small mobs from all the mods there (a Meature, Enemy Expansion).
14. Another gag than the kobold on the mutant skeleton's ribs → the Roaring Knight (below). 15. Too long on the band and on blindhustler at the end: more gags. 16. Papon stays **off the stage**.
17. The IOU goes: Helvar asks "How much per drink?", scratches his head, "Do you take soul pay?", and whips out his ledger. 18. The Harbinger's laser: its own beam and its own sound.
19. Papon still moves once the photo is taken. The Groid Pack OG logo fades in slowly, then black: **"Thank you for playing, I love all you guys"**. 20. Ideas for gags first (done).

**Their picks (2026-12-22):**
- **Aptrgangr, "blocked from everything"**: quick cuts, he reaches for a drink: the axe drops before it; the snacks: axe; the dance floor: axe. MALEDICTUS *"The prison is GONE."* Nothing. *"...You don't even get PAID."* Aptrgangr slowly lowers the axe and thinks. Next we see them at the bar together, and he blocks somebody else from Maledictus's drink.
- **The Roaring Knight's cake**: all back away as he raises the blade; dark, one huge slash, silence; the cake falls into perfectly even slices; polite applause; he hands a kobold a plate.
- **The stolen arm**: a Winter Wolf trots past with a bone; the Mutant Skeleton's arm is missing; the chase; somebody throws it: fetch. **The conga line**: each bigger than the last (kobold, goblin, minotaur, Yeti, golem), and at the end the Skyvern, a line by itself.
- **Coat check**: the Beheaded Knight hands in his sword (he never had a head to hand in), gets a pumpkin for the head he has not got, looks in a mirror, is happy with it. **The robot**: the **Netherite Monstrosity, the Relic Annihilator and the Harbinger** do the robot (it is how they move); the crowd loses its mind; they do not know why.
- Turned down: Limbo, the shy Enderman, the snack table, the mosh pit bunny, the fan, the headbanger.

**Causes found:** the recordings keep every second tick and the animatic showed the nearest one: 10 pictures a second (`MobCapture.STEP`, `Mob.frame`). The Mutant Wither Skeleton runs on Mutant More's own `EntityAdvancedAnimation`s, which nothing starts on a client copy: bind pose, ribs spread.

**How draft 5 answers them, where it is not obvious:**
- 1: `finale/Sky` flies it: the head and fourteen links, each a mob of its own as in the game (`client/Skyvern`), following the head's path. 2: `Room` "orion", `Rigs` `pull`/`sitdrink`.
- 3: the Harbinger is macOS's *Daniel* through the vocoder on one note (`MACHINE` 80 Hz, `gen_cast_voice.py`): there is no pitch left to go up.
- 5: `Mob.Between` blends the recordings between their frames, layer by layer. The ledger is `Rigs.Sheet` (where, how open) + `OfrendaFx.sheet` (the look of `HelvarFx.ledger`, letters in quads).
- 7: `finale_hand.BOTH` hangs the card between both fists, tipped to his eyes; the clips are `gen_finale_anims.py` `g_card*`; run `finale_hand.py` after them. `finale_hand.py --look g_card,... out.png` shows it from three sides.
- 8: `Room.crowd()` packs the small ones up to the stage first (under 1.62 blocks), then everybody else.
- New gags: `Room.clear("take,...", x0, z0, x1, z1, who...)` keeps a shot's floor to its own cast: use it for every new one. The arm is a mob of its own (clip `arm`: the skeleton with everything else hidden), the Bowlder's head the same (`head`).
- 19: from `FLASH4` everything is drawn at the time of the flash (`Ofrenda.held`, `client/StillPicture` in game: untested there); `OfrendaCamera.logo/black/thanks`; the simulator's `[ending]` rule keeps it still.
- Working in parallel (2026-12-22): four agents, each in its own worktree with `cp -cR` copies of `libs`, `run/mobcapture`, `tools/.cache`, the ignored `tools/src/*` and `build`, merged by git; the clip file merges animation by animation. A whole render of Act IV is about 4 minutes on a quiet Mac, a changed shot seconds.
- Weakest (known): the air guitar reads mostly by its movement; the Roaring Knight is a black model, an outline even when lit; the body pillow on the chair in `hi` is not drawn by the animatic. Not run in game.
- 18: `OfrendaFx` draws the beam in the colours of Cataclysm's textures; the sounds are its own (`cataclysm:death_laser`).

**Two notes on draft 5 (2026-12-22), answered** (`build/finale/act4_draft6_guard_dap.mp4`, `guard1`..`dap` only; the whole act has not been drawn again; from there on everything is 36 ticks later):
- *"The mutant wither and skeleton scene looks awkward, they are too close and look like they are kissing"*: `Room.DAP_APART` 2.5 -> 4.4, `MobGags.loom(feint)` upright, `dap` a clasp at arm's length (no hug), the crossbow gone. A hand's target in `reach` is measured from where the mob stands, not from where `go` has taken it.
- *"why is he shooting his axe, it doesn't make sense"*: the axe was held level over Maledictus, pointing at nothing. Now `Room.behind` puts Aptrgangr a step behind him and `MobParty.chop` lands between him and the thing (`AXE1..4`), always seen from his left. Maledictus has no weapons and half his wings in it (`offduty`): they hid everything.
- `S.moved(t)` also moves when somebody gets there; `S.since(t)` only when the clip starts. `live(...)` picks its side by where the eye is: never give it a moving eye. A recording needs the display awake (`caffeinate -d -u -t 100 &` first, or the client hangs on "Failed to find a primary monitor").

**Two more (2026-12-22), answered** (`build/finale/act4_draft7_knights.mp4`, `coats`..`mirror4` and `cake`..`serve` only):
- *"use the mods own sounds and have the actual textures and slash for when it slashes"*: the Roaring Knight plays his mod's `slash_prepare` and `slash` (`MobParty` "coil", "cut"); `OfrendaFx.stroke` draws his mod's red line (`slash.geo`, "west_east"), crescent (`particle/slash_1..6`) and squares (`charge_1..3`) by `OfrendaFx.Picture`: a texture read out of the mod at run time, nothing copied, nothing drawn without it. Sounds `roaring:entity.knight.*`. The simulator now exports the dark of the stroke (it never had), and `Show.own` keeps him bright in it.
- *"fix the placement of the pumpkin head and animation on the headless knight"*: the recorder writes where his neck and fists are in every clip (`neck.json`) -> `tools/finale_neck.py` -> `finale/NeckAt`; run it after any change to his clips. The pumpkin goes by his fists, then by his neck (`Room.coats`). A take of its own for putting it on (`puton4`): from the side his shoulder hid it.
- *"the knight doesn't have a helmet at all so it makes no sense for it to give the kobold one"* (`build/finale/act4_draft8_coats.mp4`): the helm prop is gone. He lays down his own `broken_sword` (`MobRig.bring` puts a held bone at a place), the kobold drags it off, looks for his face (`whatface4`), he feels for it (`nohead4`), and the pumpkin comes up (`lost4`). 92 ticks longer; everything after it moved by that.
- *"the yeti is too awkward with its animation"* (`build/finale/act4_draft9_yeti.mp4`): he had been posed over his bind pose, because Block Factory's Bosses keeps its animations in a cache of its own (`BossesRiseAnimationCache`), not GeckoLib's; `MobActs.animations` reads it now, so any of that mod's animations can be a `Clip` by name. "watch" is his own idle, "smack" his own `hand_punch_1` with the fist stopped on the worm's side (contact = `HURL4`), "laugh" posed over his idle. His "idle", "party" and "conga" elsewhere are still over the bind pose.
- *"the sand worm is very laggy and looks like it's moving at low fps"* (`build/finale/act4_draft10_worm.mp4`): two causes. The preview's blending between recorded frames (`mob_meshes.alike`) gave up on any move bigger than the mob's hitbox allows, so every quick move of the 14-block worm showed at 10 fps: it goes by the drawn size now. And its clips did not meet: `MobGags.flows` carries each out of the one before and lets the head come after the root. `MobCapture.FAST` mobs are recorded every tick. Send clips at 40 fps (the animatic's default), not 20.
- *"now fix the yeti in the conga line too"* (`build/finale/act4_draft11_conga.mp4`): his conga is on his own mod's idle now, not the bind pose, and at 4.9 (was 3.6). His leg boxes are turned inside their bones, so `MobRig.aim` cannot point them: `MobRig.leg` aims by the drawn box and `MobRig.stand` puts the lower sole on the floor. `MobParty.STRIDE` is matched to the line's 0.072 a tick (the feet slide 0.03 at most): change one, change the other.
- **Run in game by the user (2026-12-22)**, and put right: bosses with rigs of their own were drawn a second time as the mob itself (`LineCast` leaves `PuppetRenderer.shown` out); the game's
  light is the preview's (`Lamps` = `Show.light/glow`; `client/FinaleLight`: the scene's own light map, the hall's blocks redrawn in the show's light, a light-map slot per actor); the set's
  lamps are lit at the start (`FinaleSet.lamps`: chunks put away as they were built had lost their light); every shot 1.2 wider for the black bars (`OfrendaCamera.ROOM_FOR_BARS`; the rules
  check what is between the bars) and no other mod's FOV on top (`client/FinaleEvents`); crowd beds run on across cuts and a cue keeps the place it was heard from (`OfrendaScript.heard`,
  `Ofrenda.bed`); no speech boxes: `Texts`, in the subtitle bar, but the Wisps', in Groid World's own bubble over their heads (`client/WispWords`, 2026-12-23). Frames of chosen ticks: `-Pautoshot=finale:T,T,...`. Who snaps from pose to pose: `tools/finale_pops.sh [from to]`
  (642 at first, 40-odd left, nearly all drum hits, slide and strums). What makes them: something sampled at `t - i` while it changes in a step (sample on whole ticks and weigh the ends:
  `Rigs.facing/pace/late`, `Rope.eased`, `Room.look`, `Wisps.yaw`), and a limb's front taken from its pole as it passes it (`Band.loose`).

## 0-draft3. The user's 28 notes on Act IV, draft 3 (2026-12-22): answered in draft 4

*"This is a lot better but needs more refining, and we dont want to wait 2 hours for the next render."* Their words, shortened only where nothing is lost; what is being done after the arrow. The notes on draft 2 are under this (done).

1. He says "buenos no cheese" → retake `finale_greet1`. 2. Possessed Paladin *slightly* too big → 0.92.
3. The slime: the doors **bulge** like something is fighting, the mutant zombies **dead on the ground** behind it when they open; the slime shows before the doors even open → fix.
4. Mutant wither skeleton and mutant skeleton in a scene: intimidate each other, then laugh and a firm **dap up** → new `DAP` scene before the microphone.
5. Nameless Guardian too small. 6. Cut the lamp; another boss interaction, *"maybe Maledictus and Helvar"* → "What do I owe you?" the ledger turned round; "...Per SOUL?" "Per soul." and he leaves.
7. The card: arm clips into his body, reads too long, the faces are not good → clips redone, about half as long.
8. After mex the bosses are all "dabbing", and the Tempest is never shown → a hero shot of the Tempest; `recoil` instead of `flinch`.
9. The small ones do not look scared of Zero; add a redcap and a baby skeleton druid; all look up at him, shake, sweat, look down.
10. melvin: too busy building to do anything notable, but he has a nice basement. 11. No names over the five. 12. "Get UP here" sounds like a question → retake.
13. The arm wrestle again: Enforcer clipping, unreadable, Helvar's book in his arm; the Enforcer may stand on a stool; check in Blockbench; knocked down, **shakes his head**, then "Best of three?". 14. Tremorzilla drinks from a **barrel**, mouth a little open.
15. The sand worm (Sirok) eats the whole meal in one go; the Yeti pats his back; up it all comes; he is disappointed, the Yeti laughs. 16. Ignis's chest keeps rotating at the bar → fix. 17. "you were VERY notable" sounds like a question → retake.
18. Another gag instead of "Hold my drink" → the mutant creeper holding it in. 19. Too long on the guitar and him dancing → a gag inside it (a kobold plays the mutant skeleton's ribs). 20. The pole is a little too long. 21. Dagonzilla: the **purple** skin.
22. Helvar on the box: *"And your throne was uncomfortable"*. 23. The ghast only cries, short; more gags in the time → the Skyvern with kobolds on its back. 24. "Paid in full" → the ledger whipped out: *"Do you take IOUs?"* to a **kobold bartender**.
25. The Harbinger's laser comes up first: *"Whoops. Wrong setting."*, then the photo. 26. The picture: Helvar is not in it; the Enforcer, the Paladin and Helvar look the wrong way; Papon still moves after it; no Sun Spirit; add the mutant wither skeleton and a Skyvern. 27. Many more mobs: a Skyvern flying around, mutants (wither skeleton, husk, jungle zombie, hoglin...). 28. More in the picture: Ignis looking at the camera, small ones in the middle (redcap, swarm spider).

**Where it stands (2026-12-22): draft 4 is with the user** (`build/finale/act4_draft4.mp4`, 7:18, 720p). All 28 are answered in it. Wait for their notes. How, where it is not obvious:
- 13: the Enforcer does **not** stand on a stool (over the table from one, his back hid their hands): he stands upright at it, the stool pushed back behind him (`Rigs.Bout`, `loser`). In the air his legs go from standing to sitting by turning (`Posed.face`), never by reaching for the floor: that turned them over.
- 4: shot from the door side, the red curtain behind the dark one. 26, 28: `Room.PICTURE`; the Skyvern in three quarters (its own yaw).
- The Skyvern's body follows its head, so the simulator tests its front only; it flies at 5 up, under the lamps (7), and keeps out of the shots in `Room.NOT_IN`.
- Looking at it fast: `tools/finale_sheet.py [per take] [takes]` (every take of `quick.mp4` on sheets), `tools/finale_peek.py T,T ["EYE>TARGET@FOV"]` (big stills, a row a camera; floor is y 80). **Choosing a camera**: `tools/finale_try.py -c 5 "TICK EYE>TARGET@FOV" "TICK r DIST ANGLE UP AIM_UP ASIDE @FOV"` draws many side by side in about 3 s (`r` = `on`, `v` = `cabin` in `OfrendaCamera`; marks `ghost`, `van`, `skyline`, `rope:NAME`). In Blockbench: `tools/bb_scene.py`, his clips `tools/bb_preview.py anims out.png finale_ghost g_card:0.5 ...`.
- Critic, left on purpose or for later: `nothing` 0.6 s, `notme` cuts inside a line, `cup` measures FULL. Not run in game.

## 0-old. The user's 23 notes on Act IV, draft 2 (2026-12-22): done in draft 3

They watched `build/finale/act4_draft2.mp4` (6:44): *"this version is better but still a few glaring issues"*. **Being built**: the new script (`docs/FINALE_ACT4.md`, fourth version), clock, staging and cameras are in the code since `9e7c643`; the agents' parts (below) are merged as they finish. The version they saw is explained in §0a (its shot ticks no longer hold; how to preview a scene in seconds still does). Branch `claude/finale-act1`, all pushed. Never run in game: the animatic goes to them first.

**Their words decide. Anything marked *(proposal)* is mine, not theirs**: put the proposals to them as one list before building or voicing them. They reject jokes that are too direct, obscure or forced, jokes about a character's name,
and anything that needs explaining. The bar scene with Ignis is still the model.

**The user's answers on the proposals (2026-12-22); they win over the text below:**
- New gags **yes**: the Hydra's three heads share one drink and fight for it; the Ur-Ghast sobs at the song and the Snow Queen passes it a handkerchief frozen stiff. **No**: Maledictus chilling drinks, the Alpha Yeti as an ice machine, the Immortal catching blindhustler.
- The third boss at the machines' table is the **Nameless Guardian**: *"I have a cup holder."* [T]; they are truly impressed.
- mysteriousmex21's introduction: as written in note 10. melvin0czyk's: *not* the castle; **he built Zero's house and Zero never paid rent**: *"And on the microphone! He's the one who built Zero's HOUSE! And Zero has NEVER paid rent! MELVIN!"*
- The lamp: done once, properly (note 21).

**The work is split (2026-12-22)** between four agents by files, each on its own branch from `c795361`, merged by the lead: `claude/act4-mobs` (recordings, `MobActs`, sizes), `claude/act4-rigs` (`gen_puppets.py`, `Bosses`: Hydra, Naga, Enforcer, Paladin, Azazel), `claude/act4-props` (props, instruments, card, chest, Tempest), `claude/act4-voices` (dry voices, new lines).
The lead has `Ofrenda`, `Room`, `Show`, `Ghosts`, `Wisps`, `Texts`, `client/ShowCamera`.

### Their notes, word for word

1. *"The jokes are good but we are missing some for important characters like Paimon, Azazel, Maledictus, and we are completely missing the mech bosses like The Immortal, The Relic Anihilator, The Nameless Guardian, and others. And we need to cut some or change it like the Demon Lord saying where the netherite went BEFORE Zero even gets on stage, it doesnt make sense, and make sure to use an actual minecraft chest and not one that you made."*
2. *"Cut the franklin joke, we have no idea what that even means and its stupid."*
3. *"A lot of bosses dont even have animations like the Possessed Paladin, we need to add them and make them a lot better."*
4. *"THe slime joke is executed very poorly, it would be more funny if we heared a bunch of explosions and chaos behind the door and groaning from the mutant zombies and then the slime comes in, and beside the bar where hes getting drinks is like a boss and he just awkwardly scoots further away from the slime. Keep the slime in the bar, we dont want him leaving the venue."*
5. *"It makes no sense for Papon to say his Buenos Noches line after he has been there for 2 minutes, you would think this is the first thing he says like busting through the doors being all excited and stuff."*
6. *"There is a noticeable lack of the Aether Bosses, like maybe have papon say te "I dont know who you are" line to the Orange fiery Aether boss because we never fought that guy so it makes sense."*
7. *"You dont render in the Hydra's 3 heads at all from the Twilight Forest."*
8. *"There is also a notable lack of Twilight Forest boss jokes, like maybe do something with that."*
9. *"The Paper papon holds when he announces is not rendered good, hes not reading it from his hand its just clipping into hisbody. And this scene needs more emotion and funny to it because he realizes that the star of the show isnt him so he is like crazy and then hes like, "Well, it is their night" or something like that."*
10. *"And again the introductions are stupid for each player, they only talk about deaths and kills, here is what I want for each: Mysteriousmex21 lives in a cave and had the Tempest weapon which he never left because he killed the bosses with that weapon. So maybe like "A weapon you are all too familiar with" or something, and include Simply Swords in this because it has the actual weapons and sprites. Melvin0czyk built the whole castle, and made the home for the bum Zero barbecue because he was too lazy to make his own house. I liek the one for Zero Barebceue now, its nice because he mined so much of the nether. And for Blindhustler I like his too because he died a lot."*
11. *"I hate the remarks from the Bosses during the intros for the players because they were mainly all stupid, like Maledictus saying he buried him twice, like it makes no sense and is stupid, maybe have some funny remarks from bosses or enemies. And like how Zero Barbecue was a real demon and killed so much so maybe havea. swarm spider, kobold, and spider all scared because he killed like 100k of them."*
12. *"And cut the wisp saying "Ill go find the Flamingo" Because its stupid and makes no sense, he should just crowdsurf with the flamingo at the end, because now the wisp is in the front of the flamingo, not the middle"*
13. *"You dont get the instruments correct for the players or mobs, like you never show the marriachi sax or trombone."*
14. *"You made the Azazel joke incorrect, you gave him speech bubble then a spoken word, and then made him roll for some reason? Just have him in the middle of the crowd and bigger saying "I actually like this song" and then his face spins like his animation and beside him is Paimon being like "Yeah, its not to bad". And for all of the spoken bosses, get rid of their sfx like reverb or delay and stuff, just have them talk."*
15. *"The animation with Helvar and the Enforcer Arm wrestling is good but not quite there, the Enforcer just falls to the ground which is bad and not animated well"*
16. *"The scene with the Tremorzilla through the window is very good but its not clear what is happening, like is he getting a drink? What is going on?"*
17. *"The scene with the players returning is bad, just have them come back and get on stage and thats the scene and they stay on the sgtage throughout the whole concert."*
18. *"Cut the Scyla joke"*
19. *"And the final hold still is bad, this is supposed to be the cheesy 80s freeze frame like all the characters, all the players, all the things in one photo, and its not clear where the players are and theres no good poses, and bosses are kinda just standing there, at least papon is good."*
20. *"The Obliterator hug joke is stupid, jsut have teh Harbinger and Obliterator compliment their cybernetics or something like "Nice laser", and then like "Cool bombs" or something and then like another boss comes in and is like blah blah something funny."*
21. *"The lamp joke is kinda dumb because the wisp doesnt even turn into a lamp its just there."*
22. *"THe props are all garbage, they look really bad, I want you to remake all of them in better style, we have blockbench open mcp and I want you to use the 3dixel and codixel skills to make them props."*
23. *"You need to add a lot more of the bosses, and enemies into the venue, because it doesnt feel packed enough."*

**What they liked, keep:** the jokes overall, Zero's introduction, blindhustler's introduction, the arm wrestle up to the fall, Tremorzilla at the window, Papon in the photo, the bar.

### Each note: what is there now, why, what to do

Takes are named as in §0a's list. "Found" was read in the code or measured on 2026-12-22.

**1. Missing characters; Zero's chest.**
- Found: Paimon stands at `PAIMON_AT` all night and no take is about him; Azazel has the booth and `flatout`; Maledictus has `buried` (now cut) and `banger`. The Immortal, the Nameless Guardian and the Relic Annihilator are not in the scene or recorded.
  Ids: `eeeabsmobs:immortal`, `eeeabsmobs:nameless_guardian`, `eeeabsmobs:relic_annihilator`, and their kin `relic_earthshaker`, `relic_ripper`, `relic_observer`, `realm_warden`. That mod is already in `packMods`. More machines: `cataclysm:ancient_remnant`, `ender_guardian`, `groidcinematics:mech_monstrosity`.
- Do: Azazel and Paimon share note 14's bit. The machines get a corner together (note 20). *(proposals)* **Maledictus** is a warrior of ice: people hold their warm drinks near him one after another, he looks at the row of cups, then at whoever is beside him, resigned. **The Immortal** catches
  blindhustler when the crowd drops him and passes him on, gently, without looking. Do not joke on the names *Immortal* or *Nameless*: they said never to build a bit on a name.
- The netherite: cut the take `chests` (tick 8072) with the bubble `finale4.netherite`, and with it the Monstrosity's sneaking away. After Zero has landed (`in_zero`) with his chest full of netherite, the Demon Lord says it **then**, in the crowd: *"That Zero guy mined a lot of netherite. I wonder where that all went."* and sees the chest. One line; `went` goes.
- The chest: ours are `finale_chestopen` (`Room.props`) and `finale_chestfull` (`Band.java:884`). Use the vanilla one: in game the block entity's own model with its lid, in the animatic the vanilla jar's `textures/entity/chest/normal.png` on the vanilla model's boxes; real netherite ingots and blocks inside.

**2. Franklin: cut.** Take `franklin`, `TAG`/`FRANKLIN` in `Ofrenda`, his tag in `Bubbles`, `finale_franklin`, the cast member. He is also the zombie of `zombiebow`, which goes with melvin's old introduction (note 10).

**3. Animations.**
- Found, measured with `python3.11 tools/mob_motion.py` (how far a body moves over a clip, % of its height; under 4 reads as a statue): **69 of the 136 recorded mobs have an idle under 4.** Bosses: Alpha Yeti, Hydra, Naga, Minoshroom, Snow Queen, Skor, the Monstrosity 0; Sirok 1; the Enforcer, Scylla, Dagonzilla, Demon Lord 2; Maledictus, Paimon 3; the Harbinger 4.
  Even some of our own clips barely move: `sitpat` 3, `kneel` 2, `pat` 3, `minoshroom hug` 2, `obliterator scream` 3, `harbinger hugged` 4, `scylla stroke` 4. Naga, Sirok and Skor do not move when walking either.
- The Possessed Paladin (Orion) moves 11 at rest and has five clips of ours, but they are a few bones turned on his idle (`MobActs`), so he reads as stiff. His mod has real ones nobody uses.
- **Use the mods' own animations first.** `MobActs.Clip` already plays them: `geo` (a GeckoLib name) or `state` (an `AnimationState` field). Available:
  - Paladin (`PosessedPaladinEntity`): idle, sleep, awake, slash, midSlash, combo, combo1, 3, 7, 8, run, postRun, dmg, c9, c10, death.
  - Cloud Golem: idle, awake, sleep, attackarm1/2, attackarms, stomp, flip, charge, laser, block, blockHitStun, land. Maledictus: idle, shot, swing, spinslashes, uppercut left/right, dash, grab start/loop/success, halberdswing.
  - Scylla: spin, parry, enchant1/2, wave, summonSnake, spawn. Monstrosity: sleep, awake, smashs, phase, shouldercheck, fire. Ancient Remnant: roars, bite, stomps, tail swing, sleep, awaken.
  - Azazel's Chariot (GeckoLib): `idle`, `idle_t`, `pray`, `idle_pray`, `wheel`, `defence_stun`, `cinematic_mercy`, `cinematic_spawn`. Paimon: `idle`, `guard`, `rise`, `cast`, `stagger`, `fallen`, `walk`, `fakedeath` and about thirty more.
- For whoever acts in a scene (Paladin, Enforcer, Maledictus, the Harbinger, the Obliterator, the new ones) a pose of a few bones is not enough: rig them as Ignis and Helvar are (`gen_puppets.py`, `Bosses`, `puppets/helvar_poses.json` read from the mod by `tools/bedrock_clip.py`), with weight, anticipation and overlap.
- Check: `mob_motion.py` after every new recording, nobody on screen under 4, and look at each boss **moving** (`finale_quick.sh`), not in stills.

**4. The slime.** (`laughing`, `silence`, `hop`, `sip`, `phew`; `SLIME_P` in `Room`.) New order: laughter; from **behind the closed doors** explosions, things breaking and mutant zombies groaning; the room falls silent, everyone looks at the doors; a pause; the doors open and one small end slime hops in
(`alexsmobs:mimicube`, their earlier note). It hops to the bar and orders. The boss on the next stool looks at it, looks ahead, and scoots his stool away, twice, with the scrape. **It stays at the bar for the rest of the night**: take out `SLIME_OUT` and its walk to the door, and keep it in the later bar shots with its drink. The mutant zombie inside must not be in the room then, or be a different one.

**5. "Buenas noches!" first.** Found: `finale_greet1` is said at tick 8562, 84 s after he comes in (6873). Make it the first thing of the act: the doors burst open, he flies in arms wide, *"BUENAS NOCHES!"*, over the top, and the roar. Retake it louder and happier. Then the roadie turn (*"Listen to them. They LOVE me."*). The take `greet` goes.

**6. The Aether.** The fiery orange one is the **Sun Spirit**, `aether:sun_spirit`. He gets *"And YOU! ...I have no idea who you are. Thank you for coming!"* (`finale_greet3`, now said to a kobold in `kobold`); he is pleased anyway. Also bring `aether:valkyrie_queen`, `aether:slider`, `ancient_aether:ancient_guardian`, `lost_aether_content:aerwhale_king`
(outside or up in the rafters: it is big). None of these mods are in the dev run: add them to `packMods` (jars `aether-1.20.1-1.4.0-neoforge.jar`, `ancient_aether-0.8.8.jar`, `deep_aether-1.20.1-1.0.2.jar`, `lost_aether_content-1.20.1-1.2.3.jar`), one at a time, since a mod with SRG mixins can kill `runClient` (fix: GroidCinematics' `GroidWorld/tools/dev_remap_mixins.py`).

**7. The Hydra's heads.** Found: in the Twilight Forest its heads and necks are **separate part entities**, so `MobCapture`, which draws only the Hydra itself, got the body alone. `gen_puppets.py` already builds `hydra_head` and `hydra_neck` (used by nothing). Rig the three heads on their necks over the recorded body in `Bosses`: each looks about, blinks and snaps on its own time.
`Room` also sends it away at `SONG`: keep it in all night. The **Naga** has the same fault (a head without its segments; `naga_segment` exists), and check the Aerwhale King and the Ur-Ghast.

**8. Twilight Forest jokes.** In the scene now: Naga, Lich, Knight Phantom, Ur-Ghast, Alpha Yeti, Snow Queen, Hydra, Minoshroom; only the Minoshroom has a bit. *(proposals, all without words)* The Hydra's three heads share one drink through three straws, and fight for it. The Ur-Ghast cries at the song (it really cries in the game) and the Snow Queen passes it a handkerchief, frozen stiff.
The Alpha Yeti is the ice machine: glasses are held out, he drops ice in. The Lich sits with his shadow copies at one table, all lifting the same cup at the same time. The Knight Phantoms ride round in their ring as the ring dance. The queue joke with the Naga stays cut.

**9. The card.** Found: it is placed at a fixed point in front of him (`Show.java`, `g.local(1.05, 0.42, 1.12)`), not in his hand, and it crosses his face. Put it in his fist (`HeldAt` by `tools/finale_hand.py`, as his glass is), hold it out and down where he can read it, eyes going along the lines, a new paper (note 22). The scene, longer and played big: he is sure it is his night; reads; stops; reads again, closer; turns it over; looks behind him; *"...It's not ME?"*;
loses his mind for a moment (shakes the card, checks the back, holds it up to a light, laughs too loudly); breathes; looks at the four Wisps waiting; softens, and means it: *"...Well. It IS their night."* Then he throws his arms out and is the greatest announcer alive. Takes `reason`, `card`, `groids`; clip `g_card`; new line `finale_ann_night`; `finale_ann_not` retaken.

**10. The introductions.** Zero's and blindhustler's lines stay. *(proposed wording for the two new ones)*
- mysteriousmex21: *"On the drums! He lives in a CAVE! And he brought a weapon that you are ALL too familiar with... MYSTERIOUS MEX!"* He raises **the Tempest**, and the front rows of bosses lean back. It is `simplyswords:tempest` (`simplyswords-forge-neoforge-1.70.2-1.20.1.jar`; model `models/item/tempest.json`, animated texture `item/tempest_anim_01.png`): in game draw the item itself by id, in the animatic read the pack's jar. Nothing of it is shipped by us. Bright, held high, a proper hero shot.
- melvin0czyk: *"And on the microphone! He built the CASTLE! ALL of it! He even built a house for ZERO BARBECUE... because Zero was too LAZY to build his own! MELVIN!"* Cut to Zero, who shrugs: true. Nothing about making the world, the pack or the game (their older rule).
- Papon keeps to contractions wherever it sounds natural.

**11. The remarks.** Cut `nine` (Helvar), `buried` (Maledictus), `zombiebow`, `isawit`. After Zero: a **swarm spider, a kobold and a spider** holding on to each other and shaking, trying to get behind one another as he looks their way; no words, only their sounds (`twilightforest:swarm_spider`, `twilightforest:kobold`, `minecraft:spider`; the server's records: 108,494 swarm spiders, 18,545 kobolds and 760 spiders are his). After mex: the bosses flinching at the Tempest is the remark.
After blindhustler *(proposal)*: a zombie, his most frequent killer (55 times), waves at him like an old friend, and he waves back. If a remark does not make them laugh, no remark.

**12. The flamingo.** Cut the take `flamingo` and its bubble (`FLAMINGO`), and the search behind it (`foundit`, `FOUND IT`). blindhustler crowd-surfs **in** the flamingo at the end, once, clear and long enough. Found: the purple Wisp is placed 2.1 blocks ahead of it (`Wisps.java:170`, `flamingo(t).add(-2.1, 0.5, -0.5)`); it goes in the middle of the ring, with him. Keep the Relics mod's own flamingo model.

**13. Instruments.** Found: a saxophone and a trombone Papon do play (`Horns`), but no take is about either. They stand small at the back left behind the others (x 1.5 and 4.4, z 606), and the trombone is held upright in front of its player's face, so head on it is a stick.
- Bring them forward onto their own riser, bigger, turned a little sideways so that the bell and the slide show, and give them takes when the record's horns play: ticks 10808 to 11128, 11888 to 12088, 12608 to 13008, 13588 to 14288 (tick = 10708 + 20 x the second in the song). Sax and trombone are not split in the stems: check by ear who leads.
- Instruments are remade with the props (note 22), true to the real thing: Stratocaster, Flying V, four-string bass, full kit, tenor sax, slide trombone. Then check hands: fretting hand on the neck, picking hand over the strings, sticks on the drum being heard, right hand moving the slide.
- Whoever the song is on gets the shot. Nobody plays while their part rests (`Beat.LINES`; the list per instrument is in §0b, point 4).

**14. Azazel and Paimon; every boss's voice.**
- Found: `booth` gives him the bubble *"This is beneath us."*, `ilike` the spoken line, and then a sideways lean and the `wheel` clip roll him. All three takes and `foot` go; so does `flatout`.
- New: one shot, **in the middle of the crowd**, him clearly **bigger** than everyone near (he is 3 blocks now; about 5), Paimon beside him. AZAZEL, spoken: *"I actually like this song."* Then his face spins, as in his own idle animation (`idle`, `netherman:azazel`). PAIMON, spoken: *"Yeah. It's not too bad."* No bubble. Only the Chariot form, ever.
- **Voices dry, all of them, the lines already made too.** Found, two sources: `hall()` in `tools/gen_cast_voice.py` (called in `build`, line 171) adds a room to every line: remove it. And the lines they are cloned from carry effects of their own (pitch, sub-octave, drive, room: `VOICES` in Groid World's `gen_voice.py`), which the clone copies.
  Dry recordings exist for Azazel (all), Helvar (`v_`, `w_`, `g_` lines) and the Paladin (`f_` lines): clone from those instead (`LINES`' last field). None for Ignis, Maledictus, Scylla, the Enforcer, Paimon: take the room off the references first (a dereverberation pass, kept in the cache), or ask the user for the original recordings, which are not on this Mac.
  The Harbinger is macOS `say` (Zarvox) and can be made again dry; the Obliterator is a designed voice through a vocoder: clone it plain. Listen for the tail with a spectrogram: words, then silence. Bubbles are only for those without a voice, never both on one character.

**15. The arm wrestle.** (`wrestle`, `three`.) Found: the fall is one line, the whole recorded body tipped 84 degrees and pushed through the table (`Room`, the Enforcer, `u`). Animate it on a rig: the arms lock, tremble, creep back and forth; the Enforcer strains, shoulders up; Helvar turns a page with his free hand; then, quite calmly, puts the Enforcer's arm down. The slam takes the elbow, then the shoulder,
his weight goes over it, the table cracks under his forearm and gives, and he ends **sitting** in the pieces, looking at his own hand. *"Best of three?"* stays.

**16. Tremorzilla at the window.** Yes: he is too big to come in and is being served a drink. Make it readable in the order of things: outside, he is up against the wall, too large for the door, looking in at the party; inside, the bartender fills a **bucket**; the kobold climbs on the counter with a long straw and feeds it out through the open window; the straw reaches his mouth; the level in the bucket drops, fast; his eyes close, happy; the kobold pats the glass.
Show the straw's **both ends in one shot**. Eye and mouth big in the frame and lit. Takes `window` and later `straws`.

**17. The old players.** (`cameback`, `missed1` to `3`, `getup`, `up`; `Ghosts`.) New: right after the four are on, before the first song note: the doors open and the five walk in, name tags on. Everyone turns. Papon: *"Amigos! What are you waiting for? Get UP here!"* (exists). They go up, the four make room, a fist bump, done. **They are on the stage for the whole concert**, each with something to do (tambourine, clapping, singing along, on the riser beside the drums), and in every wide shot.
The three *"We missed you guys"* bubbles go: *"thats the scene"*. No jokes on their names. The Wisps' *"You came back!"* may stay if it does not slow it *(proposal)*.

**18. Scylla: cut.** Take `shh`, `cast_scylla_shh`, the music dip. She and the Leviathan stay in the crowd, awake.

**19. The last picture.** Found: in `lens` (14674 to the end) the four Wisps fill the bottom half of the frame, the players are tiny and behind them, two muchachas and the netherite chest cover the band, the old players crouch out of frame, and most bosses stand in their idle.
- An **80s freeze frame**: everybody jumps or strikes a pose, FLASH, and the picture **stops dead** on the best instant and stays (every actor, light, prop and hair held at one tick), with the song's last ring; border and title like the end of a film.
- Build it as a group photo, in rows by height: the four **front and centre, big, faces to the lens, instruments up**, Papon where he is, the old players around them, small mobs lying and kneeling in front, bosses behind on the riser and drum stand, giants at the back and looking in at the window. Nobody hides a player. The camera near and low, about 40 degrees, not 57 from far off.
- **A pose each, made for this**: flexing, back to back, peace sign, Helvar with a thumb up and no smile, Ignis's arm round Papon, the Hydra's three heads grinning three ways, the slime on somebody's head, Azazel's face mid-spin, Tremorzilla's eye in the window.
- The Harbinger's *"Hold still. Smile."* may stay. The Wisps are in the picture, small, over their own players; *"Where are we?" / "We blinked."* goes with them being in it *(proposal: confirm)*.
- Check it as one still at 1280x720 before anything else: can you name every player in two seconds?

**20. The machines.** (`scan`, `hugq`, `machines`, and `hug` near the end.) Cut the hug. The Harbinger and the Obliterator side by side at a table, looking each other over: HARBINGER *"...Nice laser."* OBLITERATOR *"Thank you. Cool bombs."* Both nod. Then a third boss leans in with something that is not a cybernetic at all *(proposals, one of these)*: the Minoshroom, proud, *"I have a mushroom."* [T]; or Gerbin, holding it up, *"I have a sponge."* [T].
They look at it. *"...Nice sponge."* The Immortal, the Nameless Guardian and the Relic Annihilator are at the same table.

**21. The lamp.** (`lamp`, Blue in `wrestle` and `paid`.) Found: the Wisp only holds still; nothing changes shape. Either it visibly **becomes** one or the joke goes. *(proposal: do it once, properly)* Blue is peeking into Helvar's ledger; Helvar starts to look up; Blue panics, snaps shut with a pop into a real vanilla soul lantern on the table; Helvar looks at it a long time: *"...Was that lamp always there?"*; he looks away; the lantern grows two eyes. If that is not clear in the first draft, cut all three.

**22. Every prop again.** With the **3dixel** skill (models), the **codixel** skill (textures) and **Blockbench** through its MCP (it answers on port 3000; `python3 tools/bb_mcp.py list`). Both skills want a reference and the user's look at a preview at each step: show them a sheet of two or three props for the style before doing all.
- In use in Act IV: mic, amp, truss, lamp (stage), banner, drums, hihat, cymbal, stick, strat, flyingv, bass, horn_sax and horn_trombone (`gen_puppets.py horns`), card, table, table_long, table_broken, chair, stool, booth, buffet, bowl, salad, roast, tankard, glass, glass_blue, straw, groupcandle, ledger, pole, phone, bandonly, door, stanchion, rope. New: bucket, tambourine, the photo's frame.
- **Use vanilla where vanilla has it**: chest, soul lantern, candle, bucket, item frames, ingots. Sources: `tools/finale_props/{show,party,act4,act3,extras}/src/model.py` -> `tools/gen_finale_props.py` -> `meshes/finale_*.json`. Look at the old ones first (`gen_finale_props.py --sheet out.png`); the new ones need a readable silhouette, chunky pixels at the game's 16 per block, shading, wear, and a size that fits hands (`HeldAt` after any change).

**23. A packed room.** Found: 162 of the crowd are placed, but few are in the picture once the show starts: 11 in `noise`, 10 in `chorus1`, 3 in `burst`, 8 in `lasthit` (132 in `wisps`, 162 in `flight`). Two reasons: the wide shots look at the stage with the floor behind the lens, and `Room.clear` removes everybody near a line from the lens to any player for the whole take.
- Do: shots from **behind the crowd** with heads and raised hands along the bottom of the frame, and from the stage out over the room; let `clear` keep whoever only covers a player's legs; a tighter grid (1.5 now, and 0.3 between bodies), small ones in front, big ones behind; people on the tables, the bar, the balcony, the rafters.
- **More bosses and enemies**, each with an idle that moves. Not there yet, all in the pack: `cataclysm:` ancient_remnant, ender_guardian, ender_golem, coralssus, wadjet, kobolediator, aptrgangr, clawdian, hippocamtus, amethyst_crab, the_prowler, koboleton, draugr; `legendary_monsters:` ancient_guardian, overgrown_colossus, frostbitten_golem, lava_eater, endersent, withered_abomination, dune_sentinel, annihilation_pursuer, skeletosaurus, shulker_mimic;
  `block_factorys_bosses:` infernal_dragon, kraken, yeti (recorded, not cast); `eeeabsmobs:` the seven in note 1, immortal_golem, immortal_shaman, immortal_executioner, corpse_warlock (recorded); `fdbosses:` chesed, malkuth, geburah; `alexscaves:` luxtructosaurus, hullbreaker, atlatitan (outside), gum_worm, licowitch; `mutantmonsters:` mutant_creeper, mutant_enderman, mutant_skeleton; `mutantmore:` mutant_hoglin, mutant_shulker, mutant_blaze, mutant_husk;
  `skarrier_mobs:` colossadon, hellamander, slither_matriarch, viruleon, endorah_body, grave_construct; `fromtheshadows:` bulldrogioth, nehemoth; `twilightforest:` armored_giant and giant_miner (outside), king_spider, upper_goblin_knight, blockchain_goblin, helmet_crab, troll, quest_ram, raven, penguin; `alexsmobs:` more; `groidcinematics:` mech_monstrosity, charred_knight, standard_bearer; the Aether's (note 6). Not the Gorger or the Warden (cut).
- About 200 bodies have never been measured **in game**. Skip whoever is behind the camera (`CineFx.seen`, Cinematic Engine 1.7).

### How the new version is built (lead's part)

- **The freeze**: `Ofrenda.held(t)` gives everybody `FLASH4` from the flash to the end; the camera, sound, flash and fade keep the real time. Used by `OfrendaScript` and the simulator's frames.
- **The picture**: `Room.PICTURE` (x, up, z, yaw per boss; the drums keep x 11 to 16, z 605 to 609 free), `Band.picture`, `Ghosts.PIC`, `Wisps`; everybody slides in from outside during `LENS`..`FLASH4`. Bodies are far wider than hitboxes (Maledictus 5.2 blocks): place them by `MobSizes`.
- **The five**: `Ghosts` walk in at `BACK4`, up at `UP4`, on stage at `UP_AT` for the whole song.
- **The crowd**: a tighter grid; `Room.clear` only hides whoever covers a face or chest, not legs, so the room looks full.
- **The doors** from inside: `Rope.inward`. **The Enforcer's stool**: `Room.scooted`. **The lantern**: `Wisps.lantern`.
- Bosses whose clip has no recording yet stand in their idle in the preview: `photo`, `cup`, `leanin`, `lookover`, `nodslow`, `sob`, `offer`, `notbad`, `scared`, `flinch`, `drink`.

**More notes from the user (2026-12-22, while draft 3 was being made):**
- *"for the picture we dont want the players that werent there as the main focus. And make sure to include Azazel, cloud golem, ignis, possessed paladin, and the enforcer, and the twlight bosses in there too."* → the five from the start are small at the back, on the Hydra; the Paladin, the Enforcer and Ignis either side of the four; Azazel, the Cloud Golem and the Twilight Forest's bosses over them (`Room.PICTURE`, `Ghosts.PIC`).
- *"possessed paladin is way too tiny and enforcer is too big, the enforcer is as tall as a player for reference"* → the Enforcer was made 1.95 blocks for this, then: *"the Enforcer is too small, why dont you just use his real size in the game from the mod"* (the later word wins) → **2.6 blocks, his renderer's own 1.25 on his model** (`Rigs.ENFORCER`, `Room` `big = 1`), the Paladin at his mod's own size (hitbox 3 blocks). `MobSizes` heights include raised swords and wings: never fit a boss by them without looking at what is on top.

**Where it stands (2026-12-22): draft 3 is with the user** (`build/finale/act4_draft3.mp4`, 7:06, and `act4_voice_reel.mp4`, the 26 new voice lines, in the rigs worktree). Wait for their notes on both, and on the props' new style (`props_all.png`), before polishing.
- **Merged into `claude/finale-act1`**: voices, mobs, rigs, props. Checks: rules PASS, critic PASS (0 failures, 195 warnings), self-test PASS, `./gradlew build` passes. **Never run in game.**
- Done by the lead at the merge: the card in his fist, acted out over nine clips (`Card`, `g_card*`; about 9 s longer); the window thrown open (`FinaleSet`), Tremorzilla's face filling it, the straw from the bucket to his mouth, Dagonzilla beside him later (`Room.looksIn` clears the queue outside, `Room.litFrom` lights giants sunk in the ground at the window); everybody with nothing to do dances while the band plays (`Room.dances`: the `party` clips); FINALE outside spelled right (it read FIMALE).
- Recordings: 203 mobs in `run/mobcapture` of the mobs and rigs worktrees (1.5 GB, gitignored). A checkout without them draws stand-ins: copy the folder, or record again. The cave dweller cannot be recorded (its mod is not in the dev run; `Bosses` has a rig).
- Doubts: the shouted "MEX!"/"MELVIN!" are only a little louder than their lines; the Obliterator sounds unlike his fight voice; `helvar_apology` was cut by hand. Cut lines are still in the assets: `gen_cast_voice.py --prune` only after the user's yes.
- Built, not placed: `photoframe`, `tambourine`. Seen straight from the front, the sax's bell hides its body.
- A shot can pass the rules and still have a body on the lens (big mobs are wider than their boxes; the Hydra and the Cloud Golem did it): look at a contact sheet of the whole draft before sending it.

### The act's new order (as built: `FINALE_ACT4.md`)

1. **He bursts in**: *"BUENAS NOCHES!"*, the roar, the roadie, *"They LOVE me."* 2. The Wisps. 3. Orion and Helvar. 4. The support group. 5. The Sun Spirit. 6. Chaos behind the doors, the slime, the scoot. 7. The machines' table. 8. The lamp. 9. The microphone; the card; *"It IS their night."* 10. mex and the Tempest; Zero, the three scared ones, the Demon Lord and the chest;
blindhustler; melvin and the castle. 11. The old players come up. 12. **The song**: Azazel and Paimon, junk, the arm wrestle, bowling, the horns, Tremorzilla's drink, Sirok, **the bar**, the air guitar, the blackout, the cave dweller, Ignis and the Enforcer, Twilight Forest bits between, Maledictus *"...Banger."*, *"...For me?"*, the flamingo, Gerbin and Makima, *"Paid in full."* 13. The last hit and **the freeze frame**.
It is 6:44 now; the cuts free about 60 s. Let bits run as long as they need, never two at once.

### Cut from now on (added to `FINALE_ACT4.md` §4)

Franklin; the Demon Lord before Zero's entrance; the late *"Buenas noches"*; Helvar's *"Nine"*; Maledictus's *"I buried him twice"*; the zombie's bow and the Wisp's *"I saw it"*; *"I'll go find your flamingo"* and *"FOUND IT"*; *"This is beneath us"*, the Chariot's foot, its rolling and its dance; the hug and the group hug; the slime leaving; Scylla's *"Shh"*; the three *"We missed you"* bubbles; our own chests.

### Order to work in

1. **Ask first, once**: the proposals above (Maledictus, the Immortal, Twilight Forest, blindhustler's zombie, the third boss at the machines' table, the two new introductions, the lamp: once or never, the Wisps' last joke). Everything else needs no question.
2. **Stills of the last picture and a sheet of three props** for their eye, while recording: `packMods`, `./gradlew packLibs`, ids into `tools/finale_mobs.txt`, `./gradlew runClient -Pmobcapture=<list>`, `mob_meshes.py sizes`, `mob_motion.py`.
3. Rigs and animation (Paladin, Enforcer, Hydra, Azazel and Paimon, the machines). 4. Script into `Ofrenda`, `Room`, `Bubbles`, `ShowCamera`; new lines with stand-in lengths (`len(id, fallback)`). 5. Voices last but one, dry (Modal costs them a little money). 6. `finale_quick.sh` scene by scene, one draft of the act, sent with its faults listed. 7. Checks (`finale_sim.sh --self`) on what they liked.

New lines: his `finale_greet1` (retake), `finale_ann_not` (retake), `finale_ann_night`, `finale_ann_mex`, `finale_ann_melvin`; cast `azazel_like` (dry), `paimon_notbad`, `harbinger_laser`, `obliterator_bombs`, and every other cast line built again dry. Bubbles in `lang` as `speech.papon.finale4.<id>`.

**State of the code**: simulator PASS, critic PASS (0 failures, 192 warnings), self-test PASS on commit `535f2c5`; the drafts draw in about 50 s (11 s when nothing changed). Cinematic Engine 1.7.0 waited on GroidCinematics branch `claude/cine-speed`: not merged, no Groid World boss scene has been played on it.
Leave alone: `.sync-conflict-copies/`, `logs/` (untracked, not ours).

## 0a. The version those notes are about: Act IV, third version (2026-12-22)

Rebuilt from the user's 14 notes on the first draft and the two after them (below, in their words). Script as built: `docs/FINALE_ACT4.md`. Second rough draft: `build/finale/act4_draft2.mp4` (480x270, 10 fps, sound). **Not
approved, never run in game.** Their notes on it are §0, which wins wherever the two differ.

### The user's 14 notes on the first draft (2026-12-22, their words): still in force where §0 does not change them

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
- **In game: Cinematic Engine 1.9** (`../CinematicEngine`, its own repository; picture and sound together after a hang, zooms and rolls every frame, slow frames logged: `[cine] slow: ...`).
  `OfrendaScript` has its lines and effects decoded as the scene starts (`ready`), and gives the held ambience to whoever joins part way (`state`). Still worth adding there:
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
| `Wisps`, `Texts` | the four Wisps (where, face, body language, light); every text line, in the subtitle bar; the Wisps' over their heads (`Say.over`, `client/WispWords`, the animatic's `bubbles`) |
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
- Delete, once an act is approved: old cast lines nobody uses (`enforcer_benchmark`, `helvar_again/eight/noted`, `obliterator_ready`, `paimon_pass`), Papon's `finale_backup/amateur/start/front`, props of cut gags, Act VII's cards for the two has-beens.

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
| I | The ofrenda: his ghost comes to his own memorial (FINALE.md §5) | Run in game, approved; camera shot again 2026-12-22 (§5, top), that version not run in game |
| II | The road, in his ghost van (§6) | Simulator PASS, voiced; shot again 2026-12-22; not run in game |
| III | The line outside the venue (§7) | Simulator PASS, voiced; shot again 2026-12-22; not run in game |
| IV | **The show**: he comes in, announces the four, the whole song as a music video, the bar with Ignis, the blackout (built: `FINALE_ACT4.md`) | Third version simulated, voiced, second draft watched: **23 notes to do, §0**; never run in game |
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

1. **The user's 23 notes on draft 2 (§0)**, scene by scene with `finale_quick.sh`, then the clean render and their approval. Nothing below starts before that.
2. **Draw the show in game** :
   - written and compiling, never run: `client/PuppetRenderer` (the four, the horns, Ignis, the has-beens), the show's light on mobs and props
     (`LineCast.lit`: the shader colour between batches), the title cards and the flash (`OfrendaScript.hud`), the `stage` and `lever` cue places;
   - still to write: **the set going dark** (`NightLight` only knows the coliseum), the group photo's frame, the Cave Dweller's eyes layer;
   - Helvar (`block_factorys_bosses:underworld_knight`): his own idle is a fighting crouch; at the table he must hold his rest pose, as the animatic
     shows him (`mob_meshes.STANDING`).
3. Run Acts II to IV in game: `./gradlew runClient -Pautoshot=finale:<tick>` (Act IV starts at 6782). Look at faces, skirts, mobs whose legs do not
   move, and the frame rate: about 200 mobs in one room has **never been measured**. Free disk first.
4. Credit everything borrowed in `docs/THIRD_PARTY.md` (it has the Cave Dweller, MIT).
5. Act VII, dawn and the cards (FINALE.md §12). Open questions for the user: FINALE.md §15.

Weak spots: five ids have no capture and draw as stand-ins in the animatic (emu, Paimon, creeper, enderman, witch); the Naga is a head only; nobody has
*listened* to the new lines, only measured them (words, speaker match, spectrogram).

## 8. Last check

2026-12-22, commit `535f2c5` (draft 2, speed work merged): simulator PASS, critic PASS (0 failures, 192 warnings), self-test caught every broken take. No `./gradlew build` since the rewrite; Acts II to IV have never run in game.
**These checks cover camera and staging only**: they passed on statues, a card through his face and a photo nobody could read. Watch it moving.
