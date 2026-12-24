# Handoff: the boss fight's cutscenes, his death and the credits

**Read this first, then the script: `docs/superpowers/specs/2026-12-23-fight-cutscenes-design.md`.** Branch `claude/fight-polish` (pushed, not merged; never work on `main`).
**Keep this file current: whoever changes, decides or finishes something here updates it in the same commit** (the user's own request, 2026-12-23).

## Where it stands
| Piece | State |
|---|---|
| **Scene 1, the truck** | **animated in the mod 2026-12-24** (voices, hum, both clips, 16 shots, both faces); looked at only in the drawings (`tools/fight_draw.sh truck`), **waiting for the user's word**; see "Scene 1 as built" |
| Script, scenes 2 to 6 (tequila, aura farm, phase three, phase four's story, the transformation) | **approved** ("perfect"), nothing animated |
| Script, 7: death, throne, serpents, farewell | told through with the user, their notes in; nothing animated |
| Storyboard tool `tools/fight_board.py`, truck board | 16 panels, approved 2026-12-24 after three fixes (the little one's tilt and point, the player's skin back to front) |
| Credits (after the death, before "3 Days Later") | built and seen in the dev game (every picture, card and the end; its sound not listened to), **set aside: the user wants the cutscenes finished first** (2026-12-24); see "The credits" |
| Earlier polish on this branch (c8dea34: shot fixes, smoke visions, the band's timings restored) | done, not merged: **main still has the band-timing bug it fixes** |
| Seen in the running game | nothing of the above |

Next: the user's word on the animated truck scene, then **scene 2, the tequila**, and so on, one scene at a time in the script's order: storyboard, their yes, animation, `tools/fight_draw.sh`, their yes.

## How the user wants this done
- **Talk first, build after.** Read what a scene is now before proposing. Never re-open what is locked below.
- **The finale (Acts I to IV) is locked: "do NOT touch the finale, its perfect already".** The credits end in black, and it starts as it always did.
- Judge cutscenes in the drawings, harshly, every sheet. Say plainly what was not seen in game.
- Blockbench is open for model work (MCP, port 3000); pixel art by the `codixel` skill, models by `3dixel`.
- Never push to the Groid server; ship a jar only when asked.

## Every decision, in the user's words where it matters
**Everywhere.** The server is multiplayer: hide the real players and use one self-insert "player" in the watcher's own skin on a fixed mark. His facial expressions "locked down and perfect, he is very expressive". No elbows ("its creepy"): straight block arms.

**1 Truck.** No jokes about being bald (the "hair gag" that has to go is the unmasking's; his hair stroke in the *finale* stays). No roars off the coupon ("its stupid"). We are last in line: nobody steps away. Do not show him putting the coupon away. "Do you even know who I AM?!" is said to **us**; the little one tilts his head: "¿el chef?"; an awkward "Well... yes."; one more line; he leaps out.
**2 Tequila.** Two glasses, smashed; the whole bottle; dizzy.
**3 Aura farm.** As scripted, "perfect"; the wink has the finale's star and sound; a girl Papon faints.
**4 Phase three.** Dust on the wind and a tumbleweed before he plays, a zoom as a reveal. Not looking at the throne. Gold before the song, the wings only on the last chord, violently, with fire. The van crush made better. "What are you waiting for, GO!" is **never re-recorded**, only shot better.
**5 Story.** "Did he say anything about me?" with a smirk (he knows Ignis is dead) and **nothing after it**. The visions stay, and so does him walking.
**6 Transformation.** Band's souls after the crowd's, the singer last with a nod each way. Total black, not even sky. "Half baked", cracks like a baked potato, eyes glow, "I am Papon... the Final Guardian.", then everything lights at once. Bow, serpents, goodbye to the band after. "One last dance, amigo."
**7 Death.** Legs gone when he is knocked down the last time; blood; he struggles, in real pain. The prophecy flashback is **sudden** (under a second), your stance the warrior's. **No "go home"** line: the souls were the last-ditch effort for his race and the world's balance. "I was never afraid to die." **without "amigo"**. You are seen **sitting on the throne**, and the serpents answer: sun and moon, hot and cold, winter and summer, death and rebirth. He leaves behind **only the Taco Coupon**, on it "To my champion, thank you", a slow zoom. ("Take my car, and I owe you a taco" was "lame".)
**8 After the finale.** He runs the truck as his ghost, with hat and apron.

**Mine, not yet objected to** (say so if asked): the throne, not his hand, gives the souls back; he lives to see you sit; "Good for one (1) taco." stays printed above his handwriting; hat and mustache come to the altar from the truck, where he threw them off; Quetzalcoatl is day, Kukulcan night.

## Scene 1 as built (2026-12-24)
- **Who plays it:** the vendor only takes the coupon (`VendorState.INSPECTING`, 48 t), then `TacoBoss.startFight` swaps him for the boss on the same spot, still in his disguise (bones `toque`, `mustache`,
  `fraud_coupon`, scale 0 in every other clip). `BossState.TRUCK` -> `LEAP_OUT`; `PaponBossEntity.tickTruck`. The little one: `PaponState.TRUCK`. The vendor's old FRAUD..RAGE states only exist for old saves.
- **Clock:** beats `truck.*` in `voice/boss2.json` (`gen_boss_voice.beats`). Move a line and everything follows: then rerun `gen_truck_hum.py`, `gen_boss_anims.py`, `gen_anims.py`.
- **Clips:** `gen_boss_anims.b_truck`, `gen_anims.truck`. **Shots:** `Cinematic.truckShot` (panel numbers as on the board, laid out in the truck's own coordinates by `set(x, y, z)`: window 0 0 0, out +z, he
  stands at 0 1 -2.6); who is in each shot: `inTruckShot`. The leap's camera stands further back than panel 16 did: he landed on it.
- **You:** every watcher sees only themselves, on one fixed mark (`Cinematic.yourMark`, drawn there by `ClientEvents.onRenderPlayer`), whoever else stands in line.
- **Faces:** the boss `BossFace.truckLook`; the little one has the mariachi's mouth (`gen_model`: `mouth, lip_up, mouth_in, teeth, lip_low, tongue`), moved to the recorded words by `client/WanderingPaponModel`
  (and babbled when a line is not recorded). Lines are in the bottom bar here (`Cinematic.atTruck`).
- **Lines** (7, `truck_look, where, fraud, who, well, manager`, the little one `truck_chef`) and the hum (`boss/truck_hum.ogg`, La Cucaracha): new, **nobody has listened to them yet**, only measured.
- Not seen in the running game: the swap, the teleport into line, the captions, light inside the truck.
- Noticed, not touched: in the other cutscenes shot from outside, the speaker's line is only in his bubble, never in the bar.

## The credits
The user: fade to black after the coupon, "Created by: Nicholas Burczyk" and the like, their 20 screenshots **oldest to newest**, the last fades out, then "3 Days Later". **Stats for four players only: melvin0czyk, mysteriousmex21, Zerobarbecue117, blindhustler** (time played, deaths...). All 20 pictures may be public in the mod on GitHub ("or find a better way if its too much storage").
- **Song:** *Amor Eterno* (`tools/src/song/amor_eterno.mp3`, the user's, gitignored). It **starts from its own beginning** ("we like the beginning") and is **not played whole** ("its too long"): it ends on a finished verse. Measured: 95.7 bpm; sung 52.8-120.7, 122.9-142.1, 157.0-202.8, 204.6-207.6, 209.8-245.3 s; instrumental 0-52.8 and 142-157.
- **Cut:** `a` 0 to 90.33 s (his death from the dawn: the first sung word at 52.8 is him turning to marigolds, the coupon about 1:10), `b` 90.33 to 210.5 s (the credits, faded out after the word that ends at 207.6).
- **Pictures:** full-size originals in `tools/src/credits/` (gitignored, copied from the pack instance's `screenshots/`, named by date: 2026-08-25_22.54.04 ... 2026-09-29_23.12.04).
- **Stats:** vanilla's own counters (`<world>/stats/<uuid>.json`, live for whoever is online) and bosses from Groid World's `<server>/groid/stats.json` (`players.<uuid>.kills`). Read by the server when the credits start, never typed in by hand.

- Seen in the dev game, to look into when the credits are picked up: a small `_` in the bottom left corner of most frames (a typing cursor? maybe only the dev tour's), the skip hint lies over the first pictures.
- Dev world `run/saves/papon_shots/stats` has made-up numbers for three of the four, for the look; blindhustler has none on purpose (shows name and face only).

### How they are built (2026-12-24)
- `credits/Credits` the clock (2400 t) and the four names · `credits/PlayerStats` the reader (counters are saved, then read from the files; a player with no file shows name and face only) ·
  `credits/CreditsScene` starts them (server) · `credits/client/CreditsScript` draws them · `PaponNetwork.CreditsStats` carries the numbers (network version 5: server and clients need the same jar).
- On screen: card "Created by Nicholas Burczyk"; 20 pictures, 5.25 s each, with their dates, the first 16 beside the four players (4 pictures each: time played, deaths, killed most by, mobs, bosses, damage, distance,
  counting up), 17 to 19 beside the songs, the last alone and large, fading out on the last sung words.
- `tools/gen_credits.py [pictures] [song]` makes the 1280 wide JPEGs (2.7 MB for all 20, from 27), `assets/papon/credits.json` and the two song files. To change a picture: `tools/src/credits/`, run it again.
- `/papon credits [tick]` plays them alone; `-Pautoshot=credits` takes a frame of every part.
- His death (`PaponBossEntity.tickDeath`) goes black, then credits, then the finale through `CreditsScene.beforeFinale`; rewards still come last.
- **Left:** song part `a` (`papon:music.amor_eterno.a`, its beginning, to 1:30) is in the mod but nothing plays it until his new death is animated, so today the song joins at 1:30. The death must end on
  black exactly as `a` ends (90.33 s), for `b` to follow without a seam.

## Tools
`python3.11 tools/fight_board.py truck [panel ...]` (stills posed by hand, seconds) · `tools/fight_draw.sh truck|apology|guardian[:STATE@a-b]` (the real shots, about 30 s) · both write to `build/fight/`.

## Log
- 2026-12-23: script written; truck board drafted; ending timed to the song; credits begun.
- 2026-12-24: credits built and wired in after his death, then set aside; the user: "We mainly want to finish the cutscenes and updating them before the credits".
- 2026-12-24: truck board's weak panels redone (6 from the side so the point reads, 10 with the hat in frame, 11/13 standing on the counter, 15 the hand up beside his head). His arms are short: a gesture needs the arm slid out of him (`pos`), not only turned.
- 2026-12-24: the user on the board: the little one's arms came off when he tilted (tilt `torso`, not `body`), his point was not how a Papon points (side on, arm straight out), the player faced backwards; "after that you can animate
  it"; and "make the little papon have its mouth move like how the mariachi does". All done; the truck scene animated and drawn. The raised hand on "MANAGER!" was hidden behind his head on the board: moved out and stretched.
