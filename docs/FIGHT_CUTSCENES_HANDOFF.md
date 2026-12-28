# Handoff: the boss fight's cutscenes, his death and the credits

**2026-12-28, the user: the player is shown in his cutscenes** ("hes talking to no one, like in phase 2 and 3"). This overrides every "no player model" below for scenes 2b to 6: `boss/Audience` stands you on `AuraScene.YOU` in each shot with room for you; `tools/fight_draw.sh` draws you too, so look at the sheets when a camera is moved.

**Read this first, then the script: `docs/superpowers/specs/2026-12-23-fight-cutscenes-design.md`.** Merged into `main` 2026-12-25; start a new `claude/*` branch from it.
**Keep this file current: whoever changes, decides or finishes something here updates it in the same commit** (the user's own request, 2026-12-23).

## Where it stands
| Piece | State |
|---|---|
| **Scenes 1 and 2, his entrance** (truck, leap, tequila, roar) | **done and approved: the user, 2026-12-24, on the whole clip: "perfect"**. One scene, 66 s, critic PASS with no warnings, commit 143e00d. **Locked**: change it only if asked. Seen in the running game (filmed in the client three times on 2026-12-24, before scene 3's third version; not since); see "Scene 1 as built", "Scene 2 as built" |
| **Scene 3, his apology, the whole house, one girl** | **done and approved: the user, 2026-12-24: "Perfect, its perfect"**. 38 s, critic PASS. **Locked**; see "Scene 3 as built" |
| **The knockdown** (75%: down, blood, the salt) and **the arrival** (the coliseum, the band asleep, to the count-in) | **done and approved: the user, 2026-12-24: "Other than that its perfect"**, "that" being his scream at the transition: **he does not scream there**; a breath, his arms open, his chin up, and it goes white. **Locked**. 28 s and 49 s, critic PASS; see "The knockdown and the arrival as built" |
| **Scene 4, his song, his wings, his car, GO** | **second version 2026-12-24**, to the user's "not cinematic enough and makes no sense, its not dramatic, crazy, and spectacular"; 100 s, critic PASS, no clipping; see "Scene 4 as built". Waiting for the user's word |
| **Scene 5, the scar, Ignis, the throne, Moctezuma, the moon** | third version 2026-12-24 (he sits on the edge of the stage and says it; no prophecy art), 116 s, critic PASS; filmed in the game the same day (every line of his at 1.00; it showed the head sunk in the sand, his face dark on the stage and the bowl orange under the moon: all three mended, not filmed again yet) |
| **Scene 6, the transformation, his serpents, goodbye to his band** | built 2026-12-24, critic PASS, no clipping; to the smirk **locked**, the rest a fifth time; see "Scene 6 as built". Drawn only |
| Props remade with codixel and 3dixel (`tools/fight_props`) | the rose approved and in; square bottle, glasses, jug, voucher, Jarritos, chancla only previews (`props.png`), **after the cutscenes** |
| **Scene 7, his death** (the hand, the crawl, who you are, the keys, the throne, dawn, the farewell) | **locked by the user 2026-12-25**, 6:54, critic PASS, filmed in the game the same day (what it took: "What only the game showed"); see "Scene 7 as built" |
| **Scene 8, his ghost opens the truck** | built 2026-12-24, 44 s, critic PASS, no clipping; see "Scene 8 as built" |
| Storyboard tool `tools/fight_board.py`, truck board | 16 panels, approved 2026-12-24 after three fixes (the little one's tilt and point, the player's skin back to front) |
| Credits (after the death, before "3 Days Later") | built and seen in the dev game (every picture, card and the end; its sound not listened to), **set aside: the user wants the cutscenes finished first** (2026-12-24); see "The credits" |
| Earlier polish on this branch (c8dea34: shot fixes, smoke visions, the band's timings restored) | done, not merged: **main still has the band-timing bug it fixes** |
| Seen in the running game | every scene: 1 and 2 (2026-12-24), 3 to 8 and the credits (2026-12-25; what it took: the two "What only the game showed" lists). `-Pautoshot=scene:open+apology+god+tale+guardian:5`, then `tools/fight_game.py <scene>`; the Mac's screen must be awake (`caffeinate -d`) or the client hangs on "Failed to find a primary monitor" |
| Run on a headless server | scenes 4 to 8, 2026-12-24: every state follows the last on its beat, no errors; scene 8 leaves the vendor back at his window, the little one beside it, the fire blue |

**Next, once the user has seen scene 4: scenes 5 to 8 raised as scenes 3 and 4 were** (the user, 2026-12-24: "These are all good starts but all very underwhelming for what we have in mind"): the song, the band and the stadium moving under them, effects on the clock, his face open; and film each. Then **the props** ("Props remade" above: bottle, glasses, jug, voucher, Jarritos, chancla), then the credits.
**Before making a prop, look for it** in the rigs, `tools/{gear,relics,rations}.py`, `tools/finale_props/*` and the items: a crate and filled glasses made new for the tequila were thrown out ("there should have been more models and textures already made").

## How the user wants this done
- **Talk first, build after**, for anything the script does not settle. Scenes 3 to 6 are settled: build them. Read what a scene is now first. Never re-open what is locked below.
- **The finale (Acts I to IV) is locked: "do NOT touch the finale, its perfect already".** The credits end in black, and it starts as it always did.
- Judge cutscenes in the drawings, harshly, every sheet. Say plainly what was not seen in game.
- Blockbench is open for model work (MCP, port 3000); pixel art by the `codixel` skill, models by `3dixel`.
- Never push to the Groid server; ship a jar only when asked.

## Every decision, in the user's words where it matters
**From scene 3 to the death scene the player is not in it.** The user, 2026-12-24: "For the newer scenes 3-6 focus more on papon and less on the player model, in fact we dont really want to focus on the player at all until the death scene really". No player model in any shot, no shot over your shoulder: what he says to you he says to the camera.
**Everywhere.** The server is multiplayer: hide the real players and use one self-insert "player" in the watcher's own skin on a fixed mark. His facial expressions "locked down and perfect, he is very expressive". No elbows ("its creepy"): straight block arms.

**1 Truck.** No jokes about being bald (the "hair gag" that has to go is the unmasking's; his hair stroke in the *finale* stays). No roars off the coupon ("its stupid"). We are last in line: nobody steps away. Do not show him putting the coupon away. "Do you even know who I AM?!" is said to **us**; the little one tilts his head: "¿el chef?"; an awkward "Well... yes."; one more line; he leaps out.
**2 Tequila.** "Just have two empty glass cups, nothing crazy, he just pulls them out out of no where because its funny"; smashed; the whole bottle; dizzy; three of you; "NOBODY cheats my truck... and LIVES to tell the TALE!!!". Straight on from the truck.
**3 Aura farm.** As scripted, "perfect"; the wink has the finale's star and sound; a girl Papon faints.
**4 Phase three.** Dust on the wind and a tumbleweed before he plays, a zoom as a reveal. Not looking at the throne. **It is his playing that turns him gold** (this replaces "gold before the song"); "when his wings come out the whole stadium errupts and theres a crazy ammount of fire, explosions, confetti, and make it spectacular"; the car "epic", with a drift, never "like nothing happened"; **he faces the band on "What are you waiting for", not on GO**. "What are you waiting for, GO!" is **never re-recorded**, only shot better.
**5 Story.** "Did he say anything about me?" with a smirk (he knows Ignis is dead) and **nothing after it**. The visions stay, and so does him walking.
**6 Transformation.** Band's souls after the crowd's, the singer last with a nod each way. Total black, not even sky. "Half baked", cracks like a baked potato, eyes glow, "I am Papon... the Final Guardian.", then everything lights at once. Bow, serpents, goodbye to the band after. "One last dance, amigo."
**7 Death.** Legs gone when he is knocked down the last time; blood; he struggles, in real pain. The prophecy flashback is **sudden** (under a second), your stance the warrior's. **No "go home"** line: the souls were the last-ditch effort for his race and the world's balance. "I was never afraid to die." **without "amigo"**. You are seen **sitting on the throne**, and the serpents answer: sun and moon, hot and cold, winter and summer, death and rebirth. He leaves behind **only the Taco Coupon**, on it "To my champion, thank you", a slow zoom. ("Take my car, and I owe you a taco" was "lame".)
**8 After the finale.** He runs the truck as his ghost, with hat and apron. (Mine: the little one's crayon fake, "...Fraud.", tacos on the house, and that the fire stays blue.)

**Mine, not yet objected to** (say so if asked): the throne, not his hand, gives the souls back; he lives to see you sit; "Good for one (1) taco." stays printed above his handwriting; hat and mustache come to the altar from the truck, where he threw them off; Quetzalcoatl is day, Kukulcan night.

## Every scene from now on (the user, 2026-12-24: "you should always use the critic and the engine simulator")
1. **The engine's critic must PASS** before anything is shown: `tools/fight_draw.sh <scene>` runs it (`fight/TruckCritic` is the pattern: the game's own camera, everyone where their posed rigs put them, the set's blocks; report in
   `build/fight/critic_report.txt`). A green critic is not enough: look at the sheet and at a strip of every action.
2. **Do it as Acts I to IV do it** (read them first): what he reads **floats in front of him, never in his hand** (arms too short: `OfrendaBlocking.ghostTicket`); moves run through the cuts; `tools/acting.py` for follow-through; breath and
   the words in the body.
3. **Sound under everything**: one cue list like `Ofrenda.CUES` (`boss/TruckCues`), read by the game, the clip and the critic; no big move without a sound, never over 1.5 s of nothing. No tune under a scene unless asked.
4. **A word, its mouth and its cut on the same tick**: recorded lines come with up to 0.8 s of breath before the word; `gen_boss_voice.head` takes it off (truck lines so far: do the same for each scene's lines).
5. An object changing hands is acted, in its own shot.
6. **Fast**: one pass, about 25 s a check. Send the clip with sound (`tools/fight_draw.sh "truck:@0-99999"` writes `build/fight/truck_clip_sound.mp4`).
7. **What plays back to back is one scene, one clip**, and its join is staged (he lands with his back to you and comes round), never just a cut.
8. **The face is half of a line.** "Do you even know who I AM?!" was not angry mostly because his face smiled. Look at the face on every line, in a still.
9. **Simple and silly beats elaborate.** Look for a prop before making one.

### The steps for a scene
1. Read its section in the script and the user's words above; read its states in `BossState`, `PaponBossEntity`, `Cinematic`, `gen_boss_anims.py`; draw it as it is.
2. Lines: text in `gen_boss_voice.LINES` with a mood of `DIRECTION`, how it is said in `SPOKEN`, its caption in `lang/en_us.json` (`speech.papon.boss2.<line>`). Add its prefix to `FRESH`, `PADDED` and the `head()` trim (as `truck_`, `tequila_`).
3. Beats in `gen_boss_voice.beats`, from the lines' lengths. Everything else (server, clip, cameras, sounds, faces) reads the beats: nothing has its own number.
4. The clip (`b_<state>`), the server's tick, the shots, `BossFace` moods, a cue list.
5. Simulator: the states in `Story.SCENES`, his blocking in `Story.play`, panels and rules in a critic. `./gradlew simClasspath`.
6. Critic to PASS with no warnings; the sheet; a strip of every action; the clip with sound.
7. `./gradlew build`, this file, commit, push, send the one clip.

### Recording a line
- `PYTHONIOENCODING=utf-8 python3.11 tools/gen_boss_voice.py --only <line> --redo <line>` (24 takes on Modal, two to three minutes, in the background); `--only <line> --build` builds from the takes; `--beats`; then `gen_boss_anims.py` and `gen_anims.py`.
- The automatic pick knows the words and the voice, not the acting. Score the takes by word (`tools/.cache/voice/takes.json` has each word's start and end; pitch by `librosa.pyin`, level by RMS), put the number in `PICKED` with the reason, build again. Takes are gitignored; the built `.ogg` is what is kept.
- Never re-record "What are you WAITING for?! GO!!!" or his recorded last line.

### What the critic wants (so shots pass the first time)
- **Size** is his face against the frame's height, six faces to a "person": FULL under 0.9, MEDIUM 0.9 to 1.8, CLOSE 1.8 to 3.5, EXTREME over. He is all head: at 50 degrees MEDIUM is about 4 to 6 blocks off, CLOSE 2 to 3.
- A cut turns 20 degrees, or moves 2.5 blocks, or changes the lens 1.3 times. No three shots running of one size. Shortest: CLOSE 1.2 s, MEDIUM 1.5, FULL and WIDE 2, EXTREME 1. No cut inside a line.
- Eyes in the upper half of the frame; at most 40% of the shots dead centre: aim 0.3 to 0.4 blocks past him, toward where he looks. Nobody's body in front of the speaker. The camera stays on one side of the line between him and you.
- Panel names must be unique within a scene. A rule is waived only by a tag on that panel (`break:<rule>`, `dutch`, `locked`, `dominant`, `see:<id>`) and with a reason.

### Him, for whoever animates
- Scale 1.5: a texel is 0.09375 blocks; 1.5 wide, 2.25 tall, eyes at 1.83. Arms are stubs 8 long at the shoulder's middle, as deep as his belly: straight ahead they end level with his front. **A reach needs three things: the turn, `stretch`, and `pos` forward (z -5 to -8)**, or it is hidden or inside him.
- `arm_r` out is +Z, `arm_l` out is -Z; X below 0 swings forward; torso turns at y 12. He is solid: no see-through texture on him, cut-outs only.
- The entity turns, not the clip. A thrown thing gets its own bone. A clip starts from the last pose of the one before.
- `BossFace.MOODS`: a mood is lids, the corners of the mouth (above 0 smiles), brows (height, tilt: 20 and more is rage), mouth width and height, eyes.

## Scene 1 as built (2026-12-24, third version)
Ticks from the start of `TRUCK` (`truck.*`). 728 t, then the leap (30 t), then scene 2.

| Beats (t) | On screen | Panel |
|---|---|---|
| 0 to `offer` 40 | the truck, the line; the little one digs in his pack (`dig` 26) | 1 wide |
| `offer`, `out` 48 | he holds the coupon up | 18 on the little one |
| `pass` 83, `take` 114 | it floats over the counter to the cook | 17 between them |
| `over` 132, `look` 140 | "A coupon? Let me see..."; it hangs in front of his face | 2 over the little one's hat |
| `stop` 181, `half` 203, `blank` 221 | half the smile goes, then the other half | 3 one long push |
| `lean` 247, `where` 261 | "Paponcito... where did you get this?" | 5 |
| `turn` 313, `point` 331 | the little one turns and points at you | 6 |
| `line` 357 | you, last in line, all of them looking | 7 from inside the truck |
| `eyes` 399 | his eyes | 8 |
| `fraud` 433 | "...FRAUD!!!", scream, word, mouth, cut and crash zoom on one tick; the coupon blows away | 9 |
| `rip` 461 | off come the hat and the mustache | 10 |
| `counter` 491, `who` 503 | up on the counter: "Do you even know who I AM?!" | 11 |
| `tilt` 560, `chef` 578 | the little one: "...¿el chef?" | 12 |
| `frozen` 597 | caught; only his eyes move | 13 = 11, still |
| `down` 639, `well` 653 | "...Well. Yes." | 14 |
| `up` 690, `manager` 695 | "...AND the MANAGER!!!" | 15 |
| `LEAP_OUT` 0 to 30 | out through the window over your head, down past you | 16 |

- **Who plays it:** the vendor hands over at once (`VendorState.INSPECTING`, 2 t): `TacoBoss.startFight` swaps him for the boss on the same spot, still in his disguise (bones `toque`, `mustache`, scale 0 in every other clip).
  `BossState.TRUCK` -> `LEAP_OUT`; `PaponBossEntity.tickTruck`. The little one: `PaponState.TRUCK`. The vendor's old FRAUD..RAGE states only exist for old saves.
- **Clock:** beats `truck.*` in `voice/boss2.json` (`gen_boss_voice.beats`). Move one and everything follows: then `gen_boss_anims.py`, `gen_anims.py`.
- **The coupon:** the boss's own bone `fraud_coupon`, off his root and in nobody's hand, from the little one's pack to the scream that blows it away (`b_truck`, `coupon_at(x, y, z)` in the truck's blocks). It must still be his at the end (his
  death leaves it): nothing says where it went.
- **Clips:** `gen_boss_anims.b_truck`, `gen_anims.truck`, both through `performed` (acting pass, breath, words); he is dead still only while caught (`frozen`).
- **Shots:** `Cinematic.truckShot` (17 of them with the leap; panel numbers as on the board, 17 and 18 the handover), laid out in the truck's own coordinates by `set(x, y, z)`: window 0 0 0, out +z, he stands at 0 1 -2.6. All from the
  +x side of the line. Who is in each shot: `inTruckShot`.
- **You:** every watcher sees only themselves, on one fixed mark (`Cinematic.yourMark`, drawn there by `ClientEvents.onRenderPlayer`), whoever else stands in line.
- **Faces:** the boss `BossFace.truckLook` (his eyes read the coupon line by line); the little one has the mariachi's mouth, moved to the recorded words by `client/WanderingPaponModel`. Lines are in the bottom bar here (`Cinematic.atTruck`).
- **Rejected:** the hummed tune ("cut out the taco truck music"), reading from his hand, the crickets while he is caught, his arms flung wide on "who I AM".
- **Third pass (2026-12-24, the user: "who I am" not angry, the stance senseless, the manager weak):** both lines recorded again (moods `outrage`, `triumph`; takes 8 and 10 in `PICKED`, chosen by measured pitch and level); a fist jabbed at you on "Do you even know", then bent right over at
  you with both fists flung back and a stamp on "I AM"; "MANAGER" chest out, fists on his hips, the other foot. His face no longer smiles on either (`BossFace` `outraged`, `manager`: the smile was half of why it did not read as angry).
- Not seen in the running game: the swap, the teleport into line, the captions, light inside the truck, the sounds' levels against the real mix.
- Noticed, not touched: in the other cutscenes shot from outside, the speaker's line is only in his bubble, never in the bar.

## Scene 2 as built (2026-12-24, second version)
**Scenes 1 and 2 are one scene.** The user: "these will be played back to back so they should be rendered as one whole clip and should be connected accordingly in the actual cutscene". One entrance: `BossState` TRUCK -> LEAP_OUT -> CHUG -> ROAR, about 66 s, one
simulator scene (`truck`), one critic run, one clip. **Every later pair of scenes that plays back to back is to be done the same way** (add the states to one entry of `Story.SCENES`), and only the whole clip is sent to the user.

### What happens, in order (ticks from CHUG's start are the beats `tequila.*`)
| Beat | On screen | Shot (`Cinematic.tequilaShot`, panel) |
|---|---|---|
| 0 | the join: he has landed past you, his back to you, and comes round (10 ticks) | 21 low, in front of him, where you stand |
| `reach`, `out` | both hands behind his back; **two empty glasses, out of nowhere** | 21 |
| `offer`, `hold` | one is for you, all manners; the little one watches from the truck | 22 wide, side on |
| `you` | you look into your glass: nothing; up at him | 23 over to you |
| `eyes` | his eyes; the smile goes | 24 as close as it gets |
| `wide`, `cheers`, `salud` | arms flung open, "CHEERS, amigo!!!", clapped to pieces on the word | 25 low |
| `bottle`, `up` | the same nowhere has a bottle in it; at his lips | 26 round him from below, the sky behind |
| `through`, `drained` | all of it; his cheeks go red | 27 down the bottle |
| `empty`, `drip`, `toss` | shakes it: one drop; over his shoulder with it | 28 |
| `dizzy`, `crash` | three of you swim; far off the bottle breaks and a cat objects | 29 out of his eyes |
| `wrong`, `lives` | "NOBODY cheats my truck... and LIVES to tell the TALE!!!" at the wrong one; you turn to see who | 30 over your shoulder |
| `look`, `end` | one eye finds you | 31 |
| ROAR 0-30 | the roar, title, everyone thrown back; the camera is let go at 30 | 33 crash in from below |

### Where each thing lives
- **Clock:** `gen_boss_voice.beats` (`tequila.*`, from the lines' lengths) -> `voice/boss2.json`; then `gen_boss_anims.py`. The clap is on the word: the recording breathes in first, so `tequila.cheers` starts it 3 ticks early.
- **Server:** `PaponBossEntity.tickChug` holds him at 1.2 0 5.6 on the truck's blocks; `TequilaCues.turn(t)` is how far round he still is (the *entity* turns, not the clip: GeckoLib blends clips, a turn in the clip would spin him twice). With no truck (`/papon boss`) the same
  blocks are laid out from where he stands and there is no turn.
- **Clip:** `gen_boss_anims.b_chug`; it starts from `b_leap_out`'s last pose, keep the two equal.
- **Props:** his own old bottle; `tools/cantina.py`: `cup_r/cup_l` (the finale's tumbler, emptied; cut out, not see-through, his model has no blending), `piece_1..6`, `drop`, `flung`. After changing it: `gen_vendor.py`, `gen_weapons.py`, `gen_boss_anims.py`, then
  `git checkout` `animations/entity/foil_potato.animation.json` and `geo/entity/customer_papon.geo.json` (rewritten for nothing).
- **The throw:** `flung` is a second bottle on no arm, shown when the one in his hand goes: one arc back, one slow turn. (First version flew the bottle in his swinging hand: "it spins crazy everywhere". Never animate a thrown thing on the bone that throws it.)
- **You:** mark 1.2 0 2.4 (0.8 0 3.4 at the truck; the step is hidden by a cut), body and head by `Cinematic.yourTurn/tequilaHead`, put back after drawing; the other two of you `Cinematic.doubles`, drawn by `ClientEvents.onRenderedPlayer`.
- **Faces:** `BossFace.truckLook` (`gulp`, `puzzled`, `tipsy`, ...), `tequilaEyes`, `drunkEyes` (each eye by itself). **Sounds:** `boss/TequilaCues` (its last, the roar, is only for the clip: the game plays it in `tickRoar`).
- A tilt no longer leans on into the next shot (`moveCamera` sets the roll on a cut), in every fight cutscene.

### His last line
Recorded twice. "...and LIVES to tell!!!" fell flat ("no emphasis, no punctuation, no emotion and it sounds like he got cut off"): the phrase itself stops a word short, so he now finishes it, **"NOBODY cheats my truck... and LIVES to tell the TALE!!!"** (this replaces the
script's wording). Mood `threat`; take 9 of 24, chosen word by word from the takes' own timings (`tools/.cache/voice/takes.json`): LIVES the loudest (-15 dB, 424 Hz), TALE the longest (0.44 s) with the pitch falling on it, and the file decays to silence. **Judge every
line like this: the stressed words must be the loudest and longest, and the last word must fall and ring out.** A line that ends on an unfinished phrase will sound cut off whatever the take.

### Rejected
A crate, pouring, salted or full glasses; two separate clips; the bottle spinning; "LIVES to tell" as the end.

### Not checked
The sounds' levels by ear (in game they were read from the log only). The takes were chosen by measurement, not by ear.

### How to work on it
1. `tools/fight_draw.sh --list truck`: the critic alone, seconds. `tools/fight_draw.sh truck:CHUG`: his half only, three pictures a shot. `tools/fight_draw.sh "truck:@1100-1125"`: a stretch tick by tick (scene ticks; CHUG starts at 758).
2. `tools/fight_draw.sh "truck:@0-99999"`: the whole clip with sound, `build/fight/truck_clip_sound.mp4`, about 40 s. After Java changes outside `Cinematic`: `./gradlew simClasspath` first.
3. The critic must say PASS with no warnings: it also checks that nothing is silent for 1.5 s (through the join too), that every beat makes a sound, that the glasses break on the word, and that he does not jump at the join (`TruckCritic.check`).
4. The harness: a static of a stand-in or of `Cinematic` is set with `Cast.set`, which writes ints and booleans as what they are (writing them as objects crashed the JVM and silently lost two cuts).

## The knockdown and the arrival as built (2026-12-24)
They come before scene 3 and join it: `salt` (P2_KNEEL, TALK, SEASON, SCREAM, 557 ticks) and `wake` (P2_ARRIVE to P2_COUNT, 986 ticks). Each is one clock over its states, as scene 3 is: `boss/{SaltScene,SaltCues}`, `boss/{WakeScene,WakeCues}`
(where he is, who does what, every sound), beats `salt.*` and `call.*` in `gen_boss_voice.beats`; `PaponBossEntity.tickSalt/tickCall`; shots `Cinematic.saltShot` (panels 300 to 314) and `callShot` (330 to 363); faces `BossFace.SALT/CALL`;
effects `client/{SaltFx,WakeFx}`; sounds `tools/gen_salt_sounds.py`.

**The knockdown.** The blow throws his head back; a knee and a fist in the ground; his own eyes: it falls out of his mouth and stays on the grass, his left hand comes up with it on, he turns it over; he laughs ("You made me BLEED, amigo"), wipes it, gets up over us, goes
cold on "Enough playing around", the apron comes off at the lens, neck one side and the other; a palm to the sky, the shaker falls out of it and stops over his head, he shuts his eyes under it, it bursts, he goes gold; "nice and GOLDEN!"; nothing in his face; a breath, his arms open, and it goes white (no scream: the user).
**The arrival.** He falls out of the sky onto the sand fist first; the house, wide, then its faces; "ARE YOU READY?!"; round, "MUSIC, MAESTRO!!!", and nothing: eyes shut, one opens; they are all asleep; "Maestro?" sweetly, then both hands round his mouth; steam; he walks
over with the big spatula and **stops well short of them** (`WakeScene.REACH` -11.1: the singer is at -15.4; then `BACK` -9.2 for everything he says to them: the user, "he talks too close to the mariachi"); BONK; "WAKE UP"; hats, horns, the singer's shades with a gleam; "One moment, amigo"; Gordo is still
asleep; the kick; "¡Un, dos, tres, cuatro!".

**What this pass taught**
- `tools/fight_body.clear` (as `@clean(...)` over a clip in `gen_boss_anims.py`): after a clip is written, any arm that would be in his side, his head or the ground is turned out of it, as little as it takes and eased. A hand meant to be at his face is named there, and its shoulder comes forward instead.
  Use it on every clip from now on: the check (`fight_body.py`) went from 34 places to none.
- Folded arms cover his mouth (his arms are level with it): fists on hips.
- His own eyes: only the left arm is drawn, so it may be as long as it needs (`KNEEL_VIEW`, reach 2.4), and the camera looks at `bonePos(b, "hand_l")`.
- A band member is a whole hat wide: over the hats or between them, never level with them.

**He is heard over the stands** (2026-12-24, the user: "the crowd is too loud and we can't hear papon"): what drowned him was not the bed but `aura.roar` recordings that began before his line and rang on under it. In his arrival and his apology they follow `VoiceDuck` for as long as they ring (`SoundMix.Stands`; the clips': `tools/fight_sound.py`), the bed goes to a fifth under him (`CrowdSounds.under`), and the music to 0.45 under the apology. "Welcome", "listos", "musica" went from 3 to 5 dB over everything else to 13 to 17.

## Scene 3 as built (2026-12-24, fourth version)
`P2_SHOWTIME` (70 t) → `P2_APOLOGY` (161) → `P2_HYPE` (307) → `P2_ROSE` (173) → `P2_RESUME` (58): 769 t, 38 s, one clip (simulator scene `apology`). **One clock runs through the last four** (`AuraScene.clock`, 0 at `P2_APOLOGY`): every beat `apology.*`, `aura.*` is on it.
**Why a fourth.** The user on the third: "very underwhelming"; the singer's lips and everybody's arms did not move to the song; "too much showing off and it makes no sense", a minute of it before "Listen to them"; the stadium came and went; the rose "still too long"; he "looks bored" on WILD; no footsteps;
only "such poor hospitality" said again (it was a question). Wanted: "the circle showboating when he turns and waves and the crowd goes crazy", "crazy aura", confetti, fireworks; the rose: notice her, smirk, a 360, the rose is in his mouth, a pose, a wink, throw it.
**Turned down before that:** sideways walk, blocked views, clipping (first); arms laid out by the hand, nervous, sweating, in a hurry (second). He is never nervous and never bored: his eyes are open.

**The song** (`Song.OPENING`, the same list in `gen_boss_voice.py`: change both): **the guitar's intro, five times round (80 beats), and nothing else** until the first verse, on whose first word the fight starts. (The user, 2026-12-24, on the chorus under his showboat: "the intro guitar should just still be playing throughout the cutscene, not the chorus yet because that happens as soon as the fight starts".) The beats of the scene are beats of that loop: 24 his arms go up, 56 one girl. Its file is mastered as loud as the whole band (`master_music.OWN`).
**Everyone in the band plays, in every tick** (the user: "In some cuts, the mariachis arent playing their instruments"): while the loop is on (`SongPlayer.guitarLoop`) `MariachiModel` has the singer pick its very notes with his mouth shut, and the others strum, bow and blow along, whatever the record gives them. `tools/fight_band.py` measures every player's hands in every half second and fails on anyone idle; `fight_draw.sh` runs it with the whole scene.
**Two things that were wrong with it and are for every scene:** the simulator never moved the song's clock (`Cast.set` wrote a double as an object), so the drawn band froze after 8 s; and in the game **a clip that begins while he is off camera did not start until he was drawn** (GeckoLib), so his spin and the rose came 25 ticks after his turn: `BossRenderer.shouldRender` and `MariachiRenderer.shouldRender` now always draw them in a cutscene. The simulator cannot show the second: film it.
**What happens** (the clock): 0 he strolls over · 28 "My apologies, amigo" · 71 "Such POOR hospitality" · 106 "making my guest wait like that" · 143 the whole bowl holds its breath, he gathers · **161 his arms go up and everything goes off** · 185 the singer, his hands on the requinto, the horns behind him · 209 a hand to his ear, "Listen to them." · 230 "They LOVE me." ·
**247 once round the house**, a step on every beat, one arm waving, then the other, a kiss; paper and flowers come from whoever he is looking at, a rocket on every beat over his head · 314 "OLE!!!" · 343 the band, all of it · 377 down, his palms to the sand, and they go down with him · 403 "And the crowd goes..." · **430 "WILD!!!"**: his face, then back and up until the whole stadium is in the picture ·
468 one girl is not jumping · 492 half a smile · 516 winds up and round, once · **535 a rose in his teeth, one arm up** · 554 the wink · 576 out of his teeth, 586 up to her · 610 hers, 622 she faints onto whoever sits next to her · 641 "Now, where were we?" · 699 the first word.

| Piece | Where |
|---|---|
| Who is where, turned which way, how loud the house is, every rocket | `boss/AuraScene` (pure: server, client, simulator, critic): `stand`, `yaw`, `round`, `spun`, `noise`, `shells` |
| The server's side | `PaponBossEntity.tickAura`, one method for all four states |
| Every sound | `boss/AuraCues`. **No footsteps** (the user). The stands and rockets are `aura.*` names of files already there, with a reach of 96 blocks (`tools/gen_aura_sounds.py --events`): vanilla's reach of 16 forced them to full volume to be heard at all |
| The stadium | `AuraScene.noise` → `CrowdSounds.stadium`: the murmur and `crowd.frenzy` (28 s of the user's cheering recording, `gen_crowd_samples.py --frenzy`), under him while he talks but never gone; the song at 0.6 under him in this scene (`VoiceDuck`) |
| Paper, ribbons, flowers, rockets, fire round the sand, camera flashes, the light behind him, hearts | `client/AuraFx`: no particles, all from the clock, the same in the game and the clip |
| The stands, the girl, the rose once thrown | `client/AuraCrowd` over `ColiseumCrowdRenderer.Pose`. A bone's Z turns the other way round from `Vec3.zRot` |
| Him | `gen_boss_anims.b_p2_apology`, `b_p2_hype`, `b_p2_rose`, `b_p2_resume`; his arms through `Aura` (a turn, a reach, a shoulder, at a time) |
| His face | `BossFace.SORRY`, `FARM`; new moods `thrill`, `wild` (eyes wide, mouth open, he does not blink), `smirk` |
| Cameras | `Cinematic.AURA` (which beat each cut falls on), `auraShot` (panels 41 to 65), `bandShot`; 40 the guitar; no player in any |
| Saying part of a line again | `tools/patch_line.py` (takes on Modal, ranks them, splices one into the built line and redoes its lips) |
| Simulator and critic | **the band is posed by the game's own `MariachiModel` on the song** (`FightDraw.song`), so lips, bows, horns are what the game does; `AuraCritic` fails when anything but the guitar's intro is under it, the stadium drops under half, or the first verse is not on the fight |
| How loud everything is | `python3.11 tools/fight_levels.py` (stadium, song, voice, effects, second by second) |

**The sideways walk** was the game's, not the clip's: his place is sent every tick, and a packet with only a place in it starts vanilla's three-tick turn again, so his body never got round. `PaponBossEntity.lerpTo` keeps the turn he was in, `tickHeadTurn` keeps his body with his head in cutscenes. The simulator does not show such things: film it in the client.

### His arms
Swing them from the shoulder (`a.rot('arm_r', ...)` + `stretch` up to 1.9), as the entrance does. Never solve them by where the hand should be: that slides them off his shoulders (the second version). **Up is Z, out from the shoulder** (`[-14, 0, 138]`), not X: X swings an arm forward and over, and Z then leans it in through his head. In front of him (heart, mouth, a finger) the shoulder comes forward 6 px (`a.pos`).
His mouth is at belly height: folded arms cover it; put his hands on his hips.

### Two checks every scene now passes (20 s for everything)
- `PYTHONPATH=tools python3.11 tools/fight_body.py <clip ...>`: his arms and props through his body, through each other, or under the floor.
- `tools/fight_draw.sh --list "<scene>:@0-99999"` then `PYTHONPATH=tools python3.11 tools/fight_seen.py <scene>`: every tick, from the camera to each eye and his mouth: covered, or out of the picture.
Rules that fell out: the arm on the camera's side is the low one; a prop never crosses between the lens and his face; aim at y 1.72 (between eyes and mouth), not at his crown; what he bites sticks out on the side away from the camera.

`python3.11 tools/fight_strip.py apology 230 460 8 5`: a stretch of the drawn clip as a page.

## Scene 4 as built (2026-12-24, second version)
`P3_RETURN` (158 t) → `P3_BLACKOUT` (118) → `P3_SERENADE` (457) → `P3_ASCEND` (264) → `P3_VERDICT` (91) → `P3_TOSS` (66) → `P3_TO_CAR` (168) → `P3_CRUSH` (323) → `P3_SHOWCAR` (266) → `P3_GO` (85), then `P3_DANCE` as it was. Simulator scene `god`, 55 shots, panels 400 to 454 (`Cinematic.GOD`, `godShot`). `P3_POWER` and `P3_FELT` are no longer played (kept: states are synced by number).

**What happens** (beats in `gen_boss_voice.beats`; one clock over all ten states: `GodScene.clock/when`)
| State | On screen |
|---|---|
| RETURN | as before: one hand, and they are silent; eight heavy steps back to the middle, each puts out an eighth of the lights |
| BLACKOUT | nothing; the spotlight; a tumbleweed; in to him with his head down; his hand comes onto the strings (`gold.hand`) |
| SERENADE | **the record's own strums turn him** (`serenade.hit1..8`): the first burns off what he was wearing (a crown of fries, up in sparks) and starts the gold at his hand; each one takes it further over him and lights **one more ring of a sun on the sand**; what he plays goes up round him on five gold lines, with its notes on them. He opens his eyes on his first word (`sing`) and is off the ground; every lighter; in, on the breath, with everything loose in the bowl (`pick`); **the wings on the band's downbeat** (`last`) and the stadium goes up: fire all the way round the sand, explosions on the walls, rockets, every paper gun, the light straight up out of him |
| ASCEND | the record goes on into its first verse and he sings it up there (lips on the words); the band's hands are playing it whether they like it or not; fire, a blast and a rocket **on every beat**; two dragons of fire up round him; **his fist shuts, and it is all out, music and all** (`fist`); he comes down; "No more games, amigo. Behold... the POTATO GOD.", and all of it again on the last word (`word`) |
| VERDICT, TOSS, TO_CAR | as before (the guitar lower: his mouth is over it) |
| CRUSH | the pats, the lift, five folds, the ball; **his fist shuts on it and it comes out purple between his fingers**; straight up; it hangs over the bowl while **four bolts make a car of it**, a dimension each, and everything it needs flies in; it opens, its lamps come on in our eyes, it falls |
| SHOWCAR | it lands behind him in a purple blast and he does not turn round; it lights its tyres where it stands; **once and a half round him sideways, nose at him, the sand burning purple behind it**, two spins, and onto its mark at his hand; "...and in with the NEW."; its purple goes out over the sand to the walls and the whole bowl answers in purple; one smudge wiped off |
| GO | **round on the thirteen of them before the first word of "What are you WAITING for?!"**; "GO!!!", his wings, and they jump |

**New in it**
| Piece | Where |
|---|---|
| Who is where, how high, how gold, how loud, where the car is, what its wheels do | `boss/GodScene` (`stand, yaw, gold, ring, noise, wild, car, steer, spun, runs`) |
| Fire, blasts, rockets, paper, the sun, the staves, the dragons, the bolts, tyre smoke, burning rubber | `client/GodShow.at(state, tick, eye)`: quads and glows in `AuraFx`'s pieces, no particles; the same list is drawn by the game and the simulator |
| Dust, tumbleweed, bumper, his aura, the wind of the wings | `client/GodFx`, as before |
| Every sound | `boss/GodCues`; `tools/gen_god_sounds.py [--only a,b]`: the eruption in the song's own G; `drift.ogg` is the whole drift in one, the RB26 of `gen_skyline_sounds` and the rubber, timed by the beats (**run it again if `showcar.*` moves**) |
| His hands | `gen_boss_anims.ON_LOW`, `BossModel.LOW_*`: from `sing` on the guitar hangs 4 px lower, so his mouth is seen while he sings |
| His song past its opening | `PaponBossEntity.serenadeTime` runs on through ASCEND to the fist; `SongPlayer.phaseThree` plays `serenade`, `pickup`, `verse1` on that clock and cuts at the fist |
| The Skyline's wheels in the scene | `CaravanRenderer.wheels` (steered against the slide, the back pair spinning) |

**The stands** (the user, on the film: "very good, but the crowd is too loud for some things, and when he is playing, the whole crowd should be silent. And when the crowd is going cheering for Papon in the background they need to be animated, right now they are all flat")
- `GodScene.noise`: nothing at all from his raised hand to the wings; one roar for the wings, gone in two and a half seconds under his first line; nothing again till "POTATO GOD" is said. After that about half of what it was, a third of that under a line (`CrowdSounds.under`), and no roar on top of a word: it comes after it. The stands' own reactions to the server's moods are off in this scene (they came on top of the list).
- `GodScene.wild`: how many of them are up at any one time (they take turns), never none while he is cheered; `sway`: side to side with his song, all as one, arms up in it once the wings are out; `crest`: on their feet as his car goes by them, all the way round.
- **Why they were flat, everywhere, always**: a raised arm's turn "outward" goes inward once the arm is past the shoulder, so every arm ever raised in the stands was inside its owner's head (`ColiseumCrowdRenderer.out`, for every mood and scene).
- **Their arms are never stretched** (the user, on arms pulled out over their heads: "awful, do not stretch them at all"). A cheer is the hop, the sway, the turns and what is in their hands. The one exception is the girl of scene 3 reaching for the rose, approved as she is (`AuraCrowd.hands`).

**After "GO!!!" (2026-12-28, the user: "the mariachi need to gather themselves quickly and the maestro needs to put on his glasses quickly before they play").** They no longer snap from shaking to ready: `BandState.SCRAMBLE`, all thirteen at once (hats, jackets, instruments; panel 457), then close on the maestro, his glasses out of his jacket and on (458, `go.shades`), and the first note. `P3_GO` is 157 ticks. `P3_DANCE` holds the bowl for the whole of the title card, with a second shot of him from the sand.

**He turns on the band** (the user: "the mariachi singer should be scared and have the camera on them because Papon is mad at them and theyre all scared"). `P3_GO`, 119 ticks: he turns round and says nothing (`go.turn` 4); the singer, close, a second and a half (`BandState.QUAKE`, clip `quake`: off the ground, his hat after him and down crooked, shaking, a gulp, a look at the others, back up); "What are you" on his face (`go.line` 34); "WAITING for?!" over all thirteen of them down behind their arms (`go.all` 66, `MariachiEntity.quail`); "GO!!!" (`go.go` 85). The line is the one take it always was.

**Under his song** (the user: "the wind is too loud and the sfx when he is playing the song"): `GodCues` from the lights going out to his fist is a third of what it was or less. Nothing in there is louder than the strings.

**Dusk** (the user: "the fight should be at dusk regardless of the time, so the sky should be dusk"): `boss/Dusk` (when: from his roar to the year going round over his throne; the sky's pieces; the light), `client/DuskSky` (the level's clock is dusk's only while a frame is drawn, put back after; the sky over vanilla's; fog), `NightLight` warms the light and lays his night over it. Four seconds of sunset at the roar; in the coliseum it is always so. The drawing has the same sky (`build/fight/dusk.json`). Scene 4 after the song is no darker than 0.3 (0.6 for the bolts), or there is no dusk to see. Scenes 1 and 2 keep the world's own time.

**Nothing hides what is behind it** (the user: "some of your effects block rendering on other things behind them. Like Papon's wings and the shader around them ... and same thing with the music swirls and fire")
- His aura was vanilla's `energySwirl`, which writes depth: two shells of him, 7% and 16% bigger, and whoever was drawn after him behind their edge was gone (a mariachi beside his arm, half a flag). `PaponRenderTypes.aura` leaves depth alone. The drawing can not show this one: compare with the game.
- Fire, blasts, the two dragons and tyre smoke were solid squares: `AuraFx.flame` / `Frame.flames`, seen through (`GodShow.THIN`), farthest first, no depth. `sheet` is for paper and things. Notes on the staves are light.
- The gold edge of his wings was a row of holes from in front in the game: GeckoLib takes glowing pixels off the skin and draws them single-sided. `PaponRenderTypes.ember` draws both sides (all his forms).
- Same fault still to mend in scene 6: the serpents' black smoke (`SkySerpentRenderer.smoke`, `entityTranslucent`) writes depth too; it has to move to a late stage with it, or the second serpent shows over the first one's smoke.

**What this pass taught**
- Fire is hundreds of small blocks, never a few big ones, and none within 9 blocks of the lens (`GodShow.puff` caps how big one may look).
- A thing that turns him must be something he does. Light arriving on its own "makes no sense".
- A form clip is blended in over 4 ticks: ask for it 4 ticks early when it must land on a beat (`a_wings_sprout`).
- `gen_boss_anims.py --only` takes a wing clip's name without its `a_` (`wings_sprout`).
- The Mac's display asleep: the client dies with "Can't find a primary monitor" and Gradle still says BUILD SUCCESSFUL. `caffeinate -u -t 3` first, `caffeinate -d` while it films.
- **The game moved cameras the drawing did not**: `Cinematic.unblock` turned a shot away from whatever stood between it and him, and the van's unseen entity did, in four shots. Scenes on a clock in the bowl are `Cinematic.exact` now: their cameras stay where they were judged. Compare `fight_game.py` pages for the same angle, not only the same moment.
- Vanilla dust and smoke (`Fx.dust`) are see-through squares that hang in front of his face: none in a scene, `GodShow`'s blocks instead.
- The spotlight is one soft shaft turned to the lens, behind him (`BossRenderer.shaft`): two cones were panes of glass over his face.
- The log of a film says what the show costs a frame and how many pictures are still being written (`show 1.2 ms, 3000 blocks saving 4`): a low frame rate with many waiting is the film's own doing.
- **One of him**: `SceneShots` empties the world of everything of ours before the first scene, and `alone` keeps one boss while it films (the user: "you spawned in 4 papon bosses and they all overlapped").

**The scene's checks:** `tools/fight_draw.sh --list "god:@0-99999"`; `fight_seen.py god`; `fight_body.py p3_return p3_blackout ...`; `tools/fight_levels.py god`.

## Scene 5 as built (2026-12-24, third version: he just says it)
`P4_FALL` (237 t) → `P4_RISEUP` (168) → `P4_IGNIS` (380) → `P4_PROPHECY` (582) → `P4_THRONE` (952), 1:56. Simulator scene `tale`, 45 shots, panels from 520 on (`Cinematic.TALE`). Critic PASS. No player in it.

**Three looks for the prophecy were built and thrown away (smoke pictures, grey figures that moved, a painting on a wall), and a fourth idea turned down before it was built (him on the throne, the stadium acting it out).** The user: "we dont have to tell his story like that, or at all. He could just say it and we get better shots of it and cuts, and shots of other things ... he NVER sits on the throne, thats the point." So: no picture of his story anywhere, and nothing may say or show that he sat on it. Storyboard first (22 real frames, passed 2026-12-24), then built.

| | |
|---|---|
| FALL | thrown over the camera; a stadium that is not breathing; the scar (a thin old cut, subtle); "Huh... it reopened, didn't it."; the singer's jaw, and his glasses off his nose |
| RISEUP | a knee, two coughs into his fist, up; "Do you want to know how I got this scar?" in one breath |
| IGNIS | the head out from behind him, tossed on "nothing notable"; "Did he say anything about me?"; the smirk; "Of course he did..."; over his shoulder with it. Ignis is a callback and nothing more |
| PROPHECY | the head in the sand, and he walks off past it ("Ten thousand years, amigo"); round, his back to the band's stage, up on the edge of it with both hands (`p4.hop`, `p4.sat`), the empty throne over his head; two seconds of nothing. "You see that throne up there?" (a thumb over his shoulder, not a look) "I never sat on it." Cut to the throne: "Not one time." The coupon; "I had to see..."; "if YOU were." |
| THRONE | Moctezuma, from where he sits; the singer listening on "saw a god". **Each word cuts to what this one has to lose:** his gates, his gold (the golden face in the sand; the statue over the gate read as brown mud at dusk), his city (faces), his throne; "and they took everything": him alone, tiny, under all of it. Down off the edge; "I will not make his mistake", coming toward you; his eyes. The moon up dark over the throne; the light going out over his face; it lights: **moon, throne, him, one line**, his wings opening; "Ha..." and he turns round to it |

| | |
|---|---|
| Where he is | `boss/TaleScene`: the bend round the head (`ROUND`), `EDGE`, `SEAT` (0,1,-12.8), `FEET`, `CLOSER`, `MOON` (scene 6 starts there, turned the same way) |
| Sitting | `gen_boss_anims`: `SAT`, `SITTING`, `seat()` (hop and get down), `squash()`; seated he is 4 px lower with his legs out |
| The throne in the moonlight | `TaleFx.at`: two glows. `TaleFx` is otherwise the coupon and the mesh/glow drawing scenes 6 to 8 use |
| The throne and the stairs to it (2026-12-25, locked, simulator only) | `tools/end_props/src/model.py`: an ancient Aztec throne in gold, Papon's own head in the sun, green feather fan, feathered serpents, potatoes in the cups; temple steps with a small Papon in each riser and gold rails. Rejected on the way: velvet, grey stone, an invented face ("cross eyed", "doesn't look like any of the papons"), a ruined version, detailed potatoes. The gold blocks and the skull it stood over are gone from `Coliseum.box` (barriers instead) |
| The light | `NightLight`: his crimson fires go out as the moon comes up dark (`TaleScene.moonrise`), and it lights the bowl cold (`MuertosSky.lit`); `BossRenderer.keyLight`: he has the light his band has, then all of it. The moon is bone here and painted at scene 6's `p4.turn` |
| The singer's close-up | `Cinematic.aside`: he is left out of that one shot (the camera is where he sits) |
| Lines | `tale_throne` new, three parts (`PARTS`), "Not one time." starts on `ONCE`; `p4_throne`, `p4_carved`, `p4_warrior` gone |
| Sounds | `boss/TaleCues`: what is seen to touch something is heard, once (his feet, quietly: `walk`; the hop, the seat, the ground, the head caught and in the sand, the coupon, the moon, his wings), and nothing under a line that is not on the screen. The user, of a hundred and eighty: "way too many unnecessary sfx"; of nine: "you didnt include some ... when he gets off of the stage and hits the ground, or when the moon appears". Sounds of ours with no `attenuation_distance` carry 16 blocks: `boss.cine_*` was silent from a wide shot (now 96) |

## Scene 6 as built (2026-12-24): the last of him
`P4_BRETHREN` (465 t) → `P4_SOULS` (588) → `P4_HALFBAKED` (1091) → `P4_BOW` (246) → `P4_SERPENTS` (408) → `P4_TALKING` (56) → `P4_TOBAND` (289) → `P4_HONOR` (772) → `P4_MUCHACHAS` (476) → `P4_GOODTIME` (163, then the first sung word). Simulator scene `guardian`, panels from 600. No player in it.

**The souls again, longer and frantic** (2026-12-25, the user: "theres not enough of them, they arent frantic, and its just not good enough here for such a huge moment"): the stands give theirs for 9.6 s
(`STANDS` 58 to `STANDS_END` 250, his band from `p4.band` 342). Nine shots (`Cinematic.soulsPicture`, panels 694 to 702, after the last of `GUARDIAN`'s): they look at each other; nowhere to go; the first of them; out of
every row, from behind him; along the front of them; the whole storm from the top of the bowl; what it does to him; what is left sitting there; in him. `AuraCrowd.frantic` (five ways of panic) and `Pose.fear` (`FanFace.alive`: a
scream, the same for all of them, each at his own pace); `GuardianFx.{whirl,ghost,streak,storm}`: every fan's soul torn up off him, round the bowl with the rest, a screaming face when it is near the camera, a streak when it is far;
his clip's blows closer and harder to the last of them. Sound: `boss.cine_torn_crowd` (the house screaming, fewer and fewer) and `boss.cine_torn` (the storm; it ends on `STANDS_END`): `tools/gen_p4_sounds.py`.
**The stands are fuller** (same day): nine seats in ten (`Coliseum.seats`), not six. Same seats, same faces; more of them.
**Louder gods** (same day: "the serpent roars are very quiet", "the moon awakening ... very underwhelming"): `boss.cine_serpent_*`, `cine_moonlit` and `cine_torn*` are heard at the ear whatever the camera is far from (`SoundMix.Loud`), and
never under 0.4 beneath his lines; the roars mastered to -8 LUFS; the moon lights to `cine_moonlit` (the sky drawing in for a second and a half, then braam, bell, sub, the dead singing: it starts 30 t before `p4.moonlit`), and
his next line waits for it (`p4.prophecy` = moonlit + 74). **The dance line** no longer runs into "I still got it!" (the spin three beats sooner: 27 t between the two).
**To see the ending in the game**: `./gradlew runClient -Pautoshot=play` (`play:film`: filmed, its sound to a file, silent) (`client/dev/{Play,Film}`; half an hour, phase four to the taco), then `python3.11 tools/game_film.py`.

**Its sound, fourth version** (2026-12-24): the house is silent but for the shots that are of them ("my sisters", the four they give theirs in), and quiet in those (`GuardianScene.noise`: the user heard them all the way through and changed their mind: "silent throughout except when we cut to them but it should be quiet"), until `p4.flash`; the souls 6 dB down; the band whimper and cry out as theirs go (`GuardianScene.CRIES`, `voice.band.fear_*/torn_*`, mouths by `MariachiModel.cry`). His lines in the dark: his own voice, close and dry; **no "whisper", "as deep as you can" or "at somebody's ear" in a direction: they came out boxy and low**. "The Final Guardian" is spelled "Gardian" for the voice (it came out "gwardian"); never pitched (two semitones down was tried and taken off again). "my sisters" is the second half of "My brothers... my sisters." said in one breath (`FROM`): alone it came out in somebody else's voice.

**What happens** (beats `p4.*`)
| State | On screen |
|---|---|
| BRETHREN | (2026-12-24, second version, up to the smirk) round to his own, an arm to each side: "My brothers... my sisters. This is the last fight of our people." His head goes down: "And I cannot win it alone." The band look at each other. "Tonight, I ask you for everything", and then it is thrown out of him: "Give me your hearts! Give me your SOULS! GRANT ME YOUR STRENGTH!"; the moon turns and lights him |
| SOULS | the stands, afraid, five ways of it (`AuraCrowd.guardian`: at each other, a hand on the chest, holding on to the next, gone still, an oath), then theirs go, out of every row, and leave bone; **his band's in five shots (the user: not one for every one of them): a trumpet, the violins one after another, Gordo, the rest in a wave round the singer, the last of the coro alone among bones; each at the man beside him, back at Papon, and it is torn out of him** (`BandState.DREAD`, `TAKEN`; `GuardianScene.CUTS`, `GOES`, `soulAt`); **the singer does not flinch: face to face, he nods, Papon nods back, his soul crosses** ; his hand on his chest, his eyes shut, open: in on them, fast |
| HALFBAKED | **black, and his heart, nothing else, for eight seconds**; "You know... it's not right to go into a fight half baked."; greenish-blue streaks out of nowhere, round somebody who is never drawn; two white eyes: "I am Papon."; they shut; the heart slows, and stops; two seconds of nothing; **the flowers round his eyes, burnt into the dark by a spark that goes round like a fuse, a petal at a time (`p4.petals`, `GuardianScene.petal`, `GuardianFx.flowers`: pixel fire off them, embers, in front of his hair by `FRONT`); a slit of light, and his eyes open and the fire goes up (`p4.eyes2`); "The Final Guardian."**; fire and crackling and nothing else (`boss.cine_petals`, `boss.cine_flare`); `p4.flash`: all of it, the dead's coliseum, flowers over the whole floor behind the wave, 54 rockets, the stands out of their minds (**he never screams**); down on one knee; his back and his wings opening; up; the smirk |
| BOW | (up to the smirk is **locked**; from here on **fourth version**, 2026-12-24, rebuilt because "it's too sudden ... there are two huge snakes in the sky that are the gods of the world", shown, no verdict yet) drawn to his cheek; the moon struck; **its teeth come apart, bone dust, and its jaw goes all the way down** (`client/MoonFace`, `muertos_throat.png`); "Miren... la luna..."; two pairs of eyes in the dark of its mouth |
| SERPENTS, TALKING | "Quetzalcóatl!", and he comes out of the mouth; the house; "Kukulcán!", and the other; over the rim of the bowl and once round the whole arena, one each way (`GuardianScene.LOOPS`, `run`, `deep`); "¡SERPIENTES!"; "Come down... and meet the one who wants my throne!"; down on the neck of one of them; "Now we're talking!", and they cross behind him. The bow leaves his hand at `p4.over`, while nobody is looking |
| TOBAND, HONOR | (`boss/GuardianBand`: who stands with whom, who says what, `SAID`) the trumpets, a fist between them: "¡Nacimos para esto!", "¡Hasta los HUESOS, hermano!", chests together in the air; "¡La última, muchachos! ¡Con TODO!"; he walks up to them; "it has been an honor", "one last song for me"; the violins' goodbye and their hug, Gordo picks the vihuela up ("¡Ven acá, compadre!"), "Te quiero mucho, hermano"; **the singer has not moved: "Muchachos... hagamos que nuestra gente se sienta orgullosa."** Hats off to him: "¡Sí, maestro!"; a nod to Papon; his heel twice, he plays alone, and all of them come in on `p4.song` with the lamps |
| MUCHACHAS, GOODTIME | "Hey! Where are my muchachas?", a clap, and he walks to the middle as they come up either side; hers is the last, beside him; they dance (`tools/duo.py`: the same sums for both their hands as `GuardianScene.his/hers`): the basic, the spin under his arm ("I still got it!"), close: **"This was never a fight, amigo. It is a dance. Keep up with me... or fall."**, the dip on "fall"; **"COME ON!!! SHOW ME A GOOD TIME!!!"**, rockets, his whole face, his eyes, a glint; the music never stops |

**New**
| Piece | Where |
|---|---|
| Where he is, what is lit, whose soul is whose, the serpents' way | `boss/GuardianScene`, pure, for both sides, simulator and critic |
| The server | one method, `PaponBossEntity.guardianScene` (the eleven `tickP4Brethren..GoodTime` are gone). The dead's bowl is built **while the screen is black** |
| Souls, streaks, the two pairs of eyes, the burst, rockets, flowers, petals, bow, the girls' fire | `client/GuardianFx` (no particles); the black room (`black()`: nothing else of the world is drawn) |
| Sounds | `boss/GuardianCues`; 23 new `sounds/guardian/*.ogg` by `tools/gen_guardian_sounds.py` |
| His lines | `soul_call`, `soul_ask`, `soul_baked`, `soul_iam`, `soul_final`: built of parts, each its own mood (`gen_boss_voice.PARTS`; where each starts: `parts` in `voice/boss2.json`, read by `beats`). The old `p4_brethren/grant/feel/halfbaked/burst/guardian` are gone |
| The singer's nod | `BandState.GIVE`, clip `give`. (`gen_band_anims.py` run whole changes `play_violin`, `play_coro` and `band_poses.json`: only `give` was taken from it) |
| His clips | ten, on `Arms`; `hover()` for him in the air |
| The simulator | `fight/Dead`: the dead's bowl (at its real size), skeletons by when they gave, the dancers, both serpents through the game's own renderer, black, moonlight. `fight_draw.sh --list` writes no serpents (half a gigabyte) |

**His last song under him** (`GuardianScene.song`): 0.4 under his lines once it has begun, never gone (`p4.freeze` is out).
**The house from the bow on** (`GuardianScene.party`, the user: "we can't even hear them roar over things"): beds at `noise` .5 to 1, a roar for every serpent, clap, spin and the last song (`GuardianCues.house`), ducked to 0.42 under him and to `THEIRS` under his band, and roars already ringing go down with him (`SoundMix.Stands`; `fight_sound.py` the same). Measured: level with everything else, his lines 7 dB or more over all of it.
**Fifth version** (2026-12-24, the user: "when he pulls the bow, he does it sideways", "this fight needs to be at night regardless", "whenever the serpents come out they should rumble ... something huge and powerful", "the mariachi are too quiet", "cut the one last dance line ... keep the zoom in and the eye glint, but keep the music playing", "really fix the mariachi members and their animations especially with their arms"): the bow raised low, then drawn at the moon itself; real night with stars from the moon's light to the end of the fight; the moon rings and the ground shakes; the ground, then one of them slowly over the moon's teeth, looks, says so, and over your head, the other straight at you; "NOW... we're TALKING!" and "COME ON!!! SHOW ME A GOOD TIME!!!" taken again; that is his last line, the zoom and the glint stay and nothing stops under them.
**His band's lips** are Rhubarb's, as his are (`voice/band.json` `mouth`, `MariachiModel.talk`).
**The band's hands, eyes and voices, in every scene** (same day):
- `client/BandHands` runs after every clip and song: hands on the valves, necks and bows, arms round his body and never through it, and **what he plays is on his face only while he plays it** (`Hold`: PLAY, READY at the chest, TIGHT, UP, SIDE). A horn player who has something to say takes the horn down first (`MariachiModel.speaks`).
- `tools/band_eyes.py`: their eyes are bones (`eye_r/l`), `MariachiModel.gaze` moves them (`GuardianBand.glance`: who each looks at). `gen_band.py` and `gen_muertos.py band` run it last.
- `GuardianBand.heard`: their lines are at your ear, not out on the stage; `yields`: the stands (`CrowdSounds.THEIRS`) and the song go down under them. They were up to 9 dB under the rest; now over it.
- **The simulator plays the band his last two songs as well** (`FightDraw.song`): until then they stood frozen in PLAY in scenes 4 and 6. With the song on, all three violinists' left arms were gone until the first note of the melody: a sine of infinity (`violin`, `vib`), in the game since October.
- Checks: `tools/band_body.py <scenes>` (arms and instruments through him, his eyes or his hat, nobody holding what he plays, a horn on his lips when he is not playing, a sum that is no number; `BREAK=1` proves it sees), `tools/band_lips.py <scenes>` (whose mouth moves on every line, whose eyes never do), `tools/band_view.py <scene> STATE:t,t role,role out.jpg 7` (each of them close up). Pose first: `tools/fight_draw.sh --pose "wake:@0-99999"`; scene 6 in two halves, the whole of it does not fit the heap.
**Two of these heads together**: as wide as their bodies and no face from the side, so a pair stands side by side, 8 to 26 degrees in on each other, the camera before them with a long lens. Face to face shows two blank boxes.
**Look at every shot, the critic does not see everything**: a camera inside a dancer's skirt passed it. `look.sh`-style stills every twenty ticks (`tools/fight_try.py`) before a render.
**The serpents' way** (`LOOPS`): a ring may only start once the approach is over (`s0` past `SerpentPath.approachLength()`: 131.8 and 135.0). Before 2026-12-24's fix it started inside it and both bodies jumped 9 and 18 blocks there.
**Looking at it quickly:** `tools/fight_draw.sh --pose guardian:<STATE@a-b,...>` (about 20 s, with the critic), then `python3.11 tools/fight_try.py guardian every=12 <out.jpg> 7` (every twelfth tick) or a file of tries (`[state, tick, label, [eye], [aim], fov]`) to pick a camera. After changing a class the script does not compile itself (`BossModel`): `./gradlew compileJava` first.
**The scene's check:** as before, with `guardian`; `build/fight/floor.py guardian` (hands under the floor).
**Not checked:** the running game; the sounds by ear.

### The serpents' heads and what they come out to (2026-12-24, after the fifth version)
The user: "when they open their mouth it's really weird and looks glitched", "the yellow headed snake shouldnt have eyes", "add more sound effects to make their entrance more grand".
- The mouths had been rebuilt (`tools/serpent_mouth.py`) but nothing posed them: the game swung the lower jaw only, the tongue stood out through a shut snout, the skin at the corners never opened. `SerpentModel.gape` does, for the game, the simulator and scene 7.
- Kukulcan came out of the very spot Quetzalcoatl was still leaving by: his body ran through its open jaws (7.7 blocks into it). `GuardianScene.LANE` (nearest now 3.8 blocks at its roar).
- Boros: no eyes, brows or nostrils (two dark dots read as eyes), and no pair of eyes in the moon's throat before it comes.
- Its roars, launches and burst were silent on screen: made on the sand, 128 blocks of reach, the camera up to 176 away. Now `boss.cine_serpent_*`, 512. New: `sky` (the mouth stands open), `climb` (drums and voices as it comes, a breath of nothing), `call1`/`call2` (under each roar), `debris`, `drawn` (before the burst); the second roar where they meet, which had none. All of them go under his lines (`SoundMix`), 5 dB clear or more.
- `tools/fight_sound.py` now follows the camera's distance for as long as a sound rings, as the game does.

### The serpents again (2026-12-24, the user: use my recording for the roars; the names are horrendous; "my throne" too late; Kukulcán does not come out of the moon; more aggressive)
- **Roars** are the user's recording (`tools/src/serpents/roar.mp3`, gitignored), in `gen_guardian_sounds.py` (`dragon`): Quetzalcóatl near as it is, Kukulcán slower and an octave under itself; `snarl` is the same animal slowed down, `snap` their jaws. In the fight `SkySerpentEntity.roar()` sends the same two to everybody within 256 blocks (it was the vanilla dragon's); his scene calls `roar(false)`, its sounds are `GuardianCues`'.
- **Names and "Come down"**: `tools/call_names.py`. Spoken as Spanish at the end of a phrase ("¡Ven a mí, gran ...!") and cut out where the k closes; Whisper starts the word early, on the "gran", so a new cut must be heard again. The line is one sentence with no mark in it to stop at (4.1 s became 2.5, no gap over .05 s). The beats after them are shorter.
- **The moon stands still** in P4_BOW and P4_SERPENTS (`GuardianScene.moonStands`, `MuertosSky`, `fight_draw.py`): it was a picture 90 blocks from the camera wherever that was, so from up there it was not where the serpents came from. Shot 651 looks from Kukulcán's line into the mouth.
- **Angrier**: teeth bared and shivering (`GuardianScene.bares`), bites on the way round (`SNAPS`, ticks out: keep the cues in step), the first strikes at the lens as it roars (`STRIKE`), heads thrown about while they roar (`SkySerpentEntity.thrash`, the fight too), green fire out of the throat (`GuardianFx.breath`).
- Shot 649 stays 15 blocks under the head: at 9.5 the frill went through the camera.

### What only the game showed (2026-12-24)
- **The bow and the serpents never played**: `p4Watchdog` measured scenes by `BossState.duration` (240 + 600) and P4_HALFBAKED had grown to 1091 ticks. It goes by the beats now (`sceneLength`).
- **The dark was not dark**: `GuardianFx.room` had its floor 2.4 blocks under the sand, so the whole floor lay lit in it, and his own smoke hung grey over his head. The bowl is wiped, colour and depth, before he is drawn (AFTER_CUTOUT_BLOCKS), the room's floor is on the sand, and the game's particles are cleared every tick of it.
- **He danced through all of it from the flash on** (`BossModel.groove`, which the simulator never runs): only in the three moves that are dances now.
- **The test went in the wrong way**: P4_BRETHREN was forced in the middle of his arrival, his band asleep. See `SceneShots.ASK` and its `[check]` lines: read those first.
- **His band was mute** (2026-12-25): from the middle of the dead's bowl their stage is 55 blocks off and their lines were only sent 48 (`Speech.say`: now a packet to everybody within 160, as his are); and what did arrive threw in `SoundMix.onPlay` (`getVolume()` before the sound is resolved), in every scene where `GuardianBand.heard`. In `PlaySoundEvent` never ask a sound its volume.
- **They tuned up when he walked to them**: the cues of the `grab_*`/`gather_*` clips. `MariachiEntity.TUNING` is silent once they are the dead.
- **The muchachas were never drawn**: `Cinematic.inTruckShot` is a list of who may be in the picture of a scene on a timeline, and they were not on it. Anybody new in scenes 3 to 6 goes on it (7: `atEnd`, 8: `openCast`). The simulator does not ask it.
- `[check]` now fails on a line of `GuardianBand.SAID` never heard and on muchachas never drawn. `-Pautoshot=scene:guardian:5:P4_TOBAND` starts at a state: quick, for chasing one bug, not how the fight gets there.

## What only the game showed (2026-12-27, the bug hunt)
- **Several farewell songs at once** (a slow game): the client's clock of a state steps back when the server lags, and `DeathFx` began Amor Eterno again each time. It begins once a death.
- **Two ghosts at the window** in scene 8: the vendor hides while his ghost opens the truck, but the game sets a mob's visibility again from its potions on its first tick (`updateInvisibilityStatus`). `TacoVendorEntity` overrides it.
- **A petal over the whole picture** in P4_BOW: marigolds nearer than about 2.5 blocks to the lens are not drawn (`GuardianFx.inTheEye`).
- **The "Feeling... weak?" camera stood in the truck's wall** and was pushed onto the roof: nearer and wider now. WEAK is in the simulator's truck scene too.
- **What the fight left in the air could hurt whoever watched him die**: `Fight.onAttackAtHisEnd`.
- **His death did not go straight into the credits** (2026-12-28, the user: "we glitch out at the black screen and see Papon:xxx at the very top"): his boss bar came back when the scene's camera let go, text and items stand nearer than the black that was drawn over them, and the black ran out while the server took 72,000 blocks down before it began the credits. Now: the bar is off for good (`startEnd`), `ScreenFade` is drawn over everything, holds until the credits take it off, covers the loading screens and goes by its own clock (a new world's begins at nought), and the credits begin before the bowl is taken down (`tickDeath`).
- **The credits' song sometimes never began**: the engine's first tick of a scene can be its second, and a cue `.at(0, ...)` is then never given. Theirs goes by the first tick there is. The engine still does it (Groid World has 33 files with `.at(0`).
- **See the end quickly**: `/papon ending [seconds]` in any game (8 by default: that long before the black, his song from where it would be, then the credits, the finale, the truck if one is near; hold the skip key to go through a scene). `-Pautoshot=play:end` does it by itself, short cuts included, about a minute, with a picture every third tick of every join and all the music in the log.
- `-Pautoshot=scene:...` leaves the credits and the finale out on purpose (`tickDeath`, `tour`). To see the ending in its order: `-Pautoshot=play:death`.

## What only the game showed (2026-12-25, his death filmed there)
The simulator never asks any of these; every scene still to be filmed can have them.
- **The fight went on through his death** (its layers looked only for `phaseFour()`): the moon's beam and the roses killed whoever was watching. All of phase four's ticks stop at `theEnd()`, the guardian's serpents are not brought back (`keepGuardian`), and nobody near can be hurt (`CommonEvents.onHurtAtHisDeath`).
- **The maestro stood on the stage**: `MariachiEntity.serverStep` puts everybody back on his own place unless `acting` is up; `led` sets it now.
- **You were in no shot** that did not look at where you really stand: `player.noCulling` for as long as you have a mark (`ClientEvents.onRenderTick`; Entity Culling: `CullingCompat`). And you were lit by where you really stand (black, from a dark corner): `EndPose` takes the light at the mark.
- **Time stopped, the braziers did not**: `client/Stopped` holds the game's particles, moving block textures and block sounds; the fires on the ruin go by `DeathScene.clock` (`DeathAir.fallen`).
- **Every tilted shot leaned the other way** (the simulator turns the camera by a shot's roll, the game the picture): `Cinematic.roll()` is minus it, for all of the fight.
- **Day and night ran late** (eased over a second; dusk took four to go) and the stands were lit crimson: `NightLight`, `DuskSky` take his end as `DeathScene` has it.
- **Scenes 3, 4, 5, 6 and 8 filmed (2026-12-25, later the same day).** What differed, and where it is put right:
  - **He was brown and his wings dull from his song on**: the lamp by the camera was off for the golden form (`BossRenderer`: on in every scene but his death). His wings are sheets with both sides facing one way: `BossRenderer.Facing`. What his song has not reached yet is tinted 0.9, not 0.6 (the drawing had never shown the tint: it asked for the wrong state).
  - **His clips ran 3 to 7 ticks behind the camera**: `boss/SceneClock` lets a late clip catch up. **His turns 4 or 5**: `tickHeadTurn` reads them off the scene's own clock (scenes 4 to 6); about two ticks are left on a fast one, the game's own easing between ticks: let be).
  - **His car stood in the picture**: in the dark all through his song, and wherever the fight had left it in scenes 5 and 6 (once with the camera inside it; its purple on the floor of the blackout). `Cinematic.inTruckShot`; its lights are drawn apart from it, so `CaravanRenderer.drawn` asks too.
  - **Round shadows with nobody over them**: whoever is kept out of a shot still cast one (`ClientEvents.shadow`); you too, whom the engine takes out before anything here is asked: `onPlayerGone`, last of all).
  - **The bowl went dark late in his song** (eased over a second, five ticks in the clip): `NightLight` takes `GodScene.night` as it is.
  - **The unlit moon was a bare disc with a rim**: `MuertosSky` draws the skull itself, dark. The throne has light of its own in a scene (`ColiseumCrowdRenderer.throne`).
  - **The band's lines hung cropped over their hats**: under the picture now, scenes 4 to 6 (`Cinematic.bandCaptioned`).
  - **The ghost's scene opened in daylight, too dark on him, the little one not acting**: `NightLight`, the lamp, `WanderingPaponRenderer` (drawn out of sight so his clip runs).
  - Only the drawing's fault: Ignis's head turned with him on the sand. "PARA SIEMPRE" over the start of scene 5 is the test jumping there from the end of scene 4.
- **Blood and petals on the floor were brown** from some sides: `TaleFx.thing`'s normals go with the camera, as the game's two lights do, and are of the side that is seen.
- **By day everybody beside him was brown** on every side that was not up (the game's light comes from above, only he had the lamp by the camera): `KeyLight` is on the band, the stands, you and what `DeathFx` draws too, in every fight cutscene; `TaleFx.solid` (the throne) is lit on the side that is seen as well.
- **He turned into brown leaves, not marigolds** (the user): 3000 petals at every angle, and the game's two lights leave whatever they do not reach at 0.4. `TaleFx.mesh` puts the simulator's own shade in the colour of each side (by the way it lies in the world, never under 0.7) and gives the game's lights a normal they fall full on; the serpents are left out of the lamp.
- His vision swam a quarter as much as drawn: `BlurFx` goes by the picture's height.
- **Light was about half as bright as drawn** (halo, dawn, souls: a sheet is seen from both sides at once in the drawing, and a glow fades evenly): `client/FightLight` draws it so, for scenes 2 to 8. The serpents were drawn over the light and hid it: solid things go first in `DeathFx.onRender`.
- His fight's spotlight stood over him: `startEnd` puts it out.
- `-Pautoshot=scene:guardian+death:5` dies the real way (a blow in the middle of the fight) and now fails on the first three of these.

## Scene 7 as built (2026-12-25, sixth version, locked): his death
`P5_FALL` → `P5_YOU` → `P5_GOODBYE` → `P5_LOOSE` → `P5_THRONE` → `P5_FAREWELL` → black → the credits. About 6:54 (8277 ticks), simulator scene `death`, 105 shots, panels from 700 (`Cinematic.deathShot` goes by `"STATE:beat"`, not by number; the order is `Cinematic.END`, and `Scenes.DEATH` has the same list). **Waiting on the user's word; not run in the game.**
Lengths are the beats' (`gen_boss_voice.beats`, `end.*`).

| State | On screen |
|---|---|
| FALL | the last blow lifts him, and he lands and slides **on his back**, his right hand off; the ringing and his heart go on under the stands and the band; his face from above; the stump held up against the sky; "No... not yet... I can still..."; he rolls over and crawls, three drags, the stump slips and **he goes down flat on his face and lies in it** (`flat`); out of his own eyes, his cheek in it first and then as far up as he can get, the maestro comes **in real slow motion**, his "¡Jefe...!" far off and blurred; caught, the maestro's hands red, a sniff |
| YOU | you walk up; he looks; you, and twice, **two drum beats each and not a pixel of the picture moved**, the warrior: smoke in exactly your shape, no floor, no bowl, nothing but smoke, and the two serpents reared up over your shoulders with fire behind their teeth; you; **he smiles**: "So... it really is true." and a pause: "It's YOU."; "Jefe... what is it? What do you see?"; "The warrior... from the prophecy." |
| GOODBYE | "All those centuries, I kept it warm... for YOU."; the throne; "Then my time is over."; "But the world can't be without a guardian. Not even for a..." |
| LOOSE | day, for a second; night again; "No..." (torn out of him, cracking, and down again; 2026-12-27: the long cry was "stupid", a short low one "no emotion and very flat"), a catch, "it has already started." breaking on the last word, his eyes and his hand all over the place; **the serpents come down into the bowl and break it**: Kukulcán head first through the floor, Quetzalcóatl along the stands over their heads, up out of the floor beside the band, down again, holes and flying stone wherever they have been, cracks of light, the ground shaking, **twelve lengths of the wall and the stands down on the sand, half the seats gone and the fans with them, fires and smoke in every breach until the dawn** (`boss/Ruin`); the throne freezes; "HURRY!"; all of it from above; he points: "The throne! Take the THRONE!", "GO!!!"; the climb, slow; **he turns to it in three heaves**, hand and stump on the sand, his maestro lifting under his arm; "Look, jefe... look." |
| THRONE | you sit; a pulse; **everything stops: not one pixel moves**; one serpent's head turns; they go up round you, tighter and faster, trails and hoops of gold and jade, lightning from the one to the other and down to the bowl, stone and dust going up after them, you in the middle of it; down on you; the shockwave, and the floor is whole again behind it; dawn; **the stands breathe and murmur**; the serpents glide down (heard) and coil at your sides (heard), **and the steps go back into the ground, the top one first** |
| FAREWELL | a real chuckle, a breath, "It suits you."; "Maestro... play me something." **He comes round in front of him, shaking**: "Which one... jefe?"; eye to eye, a smile: "You know... the one."; he breaks: "No, no, no, no... I can't, jefe... I can't... We don't know what to do without you."; **one Papon stands up in the stands and calls his name, then the ones about him (`few`), then all of them**; the murmur goes on under it all until the song; his arm goes up, and they are quiet; "Don't cry. We'll be fine."; the twelve are in pieces; the maestro, up: "Hold it together, men. We are mariachi. And when a mariachi cries..." (his eyes shut, and it has him, three seconds) "He sings."; hats off; **he counts them in, "Uno... dos... tres... cuatro...", on the song's own beat, walks to him and kneels; he only sings, no guitar**; from there only the song: the stands crying, their hats, the flower at his wrist; "Keep it warm for me... amigo."; **his blood opens into marigolds (`turns`), and the petals go up past you on the throne (`drift`, again at `past`)**; petals; the heap; the wind: **TACO COUPON, GOOD FOR ONE (1) TACO and the key; one last gust: "To my champion, thank you."** |

| Piece | Where |
|---|---|
| Where everything is on every tick, the slow time (`lag`, `clock`), the stop (`still`), the wave (`wave`, `over`: 0.45 blocks a tick, gaining), the turning days, the serpents' one unbroken line (`serpent`), what every fan feels (`house`) | `boss/DeathScene`; sounds, lines, band `boss/DeathCues` |
| Blood that stays, flowers out of it, the pulse and the shockwave (`ring`), him into petals and the heap (`marigolds`), coupon and key, frost, dawn | `client/DeathFx`; blood in the air, rain, snow, falling stone, the warrior's smoke `client/DeathAir` |
| His wounds (the end of the arm is at y 3.28, under its box: any higher is inside it, and it was white) | `client/Wounds`, `tools/gen_wounds.py`; on the glass `textures/misc/lens_blood.png`; his eyelids over the picture `Cinematic.shut` |
| The stands' faces | `tools/fan_face.py`, moved by `client/FanFace` (`PANIC` added) |
| The band | `BandState.END_*`, clips `gen_band_anims.end_*`; the microphone's stand stays on the stage once the maestro leaves it; he kneels at his side facing out, or no camera has his face |
| His clips | `gen_boss_anims.b_p5_*`, `@clean`; `lean` lays him on his back |
| Sounds | `tools/gen_end_sounds.py` (`inside` is the ringing and what is left of the world; `LOUD`: how loud each is). `drum` **is Helvar's army's file** (Groid World `host/boom1.ogg`); the sniffs are real noses (More Critters, Alex's Mobs), in `tools/src/end/`; panic, chant and sobs are made of the band's own takes over a real stadium. What a sound is taken for by an ear that has not read the script: `tools/voice_tags.py` |
| The serpents in the bowl | `DeathScene.HUNTS` (their keyed flight), `strikes()` (when and where they hit: holes, stone, shake `jolt`, sounds), `DeathAir.ruin` (what they leave) |
| The sky breaks (2026-12-27, the user: "even more intense when it starts because it's quiet and bland and not impressive enough") | the start of P5_LOOSE, `day` to `strike1`, 2 s longer: the sky cracks like glass (`DeathScene.torn`, `DeathFx.torn/rent`: more of it at `dark` and `quake`; shut again as you get to the steps), `LURCHES` (camera, and a wave of gold out from him), `BOLTS` of lightning onto the top of the stands, sun and moon thrown across it until the steps (`round`), a second shot from over the stands (`LOOSE:dark`), the light turning on his face as he says it has started; sounds `end.{tear,shut,omen,breaks,bolt}`, placed by the camera (from the middle of the bowl they were a third as loud as his voice): the first hit -12 dB in the clip, was -23 |
| The bowl torn down (sixth version: "the arena looks the exact same and no real damage has happened") | `boss/Ruin.BITES`, pure: 17,000 blocks, each with the tick it goes on (P5_LOOSE) and the one the wave has it back on (P5_THRONE); `Coliseum.wreck` does it in the game, `fight_draw.py` leaves them out of the picture; never the floor, his box or the stage; the fans of those seats are thrown (`Ruin.thrown`); what flies, lies and burns `DeathAir.fallen/split`; sound `end.crumble` |
| Words in the bottom bar | `client/Captions`, every cutscene and the finale the same (2026-12-25, the user: "we dont like the hiding thing"): "Papon: " and the **whole line** from its first word till it is over; `Maestro` (the singer), `Mariachi` (the rest), `Wandering Papon`. Who is speaking: `Cinematic.speaker()`; nobody it covers has a bubble in a cutscene. As large as fits the bar. No times per phrase any more (`voice/captions.json`, `tools/captions.py` are gone) |
| The names (2026-12-25) | CHEF PAPON, EL COLISEO PAPA, PARA SIEMPRE, PAPON THE FINAL GUARDIAN: lettered by `tools/title_cards.py` (its own alphabets, a piece a letter -> `textures/gui/title_*.png`, `titles.json`), moved by `client/TitleCard` (pure, by tick), drawn by `client/TitleCards`, sent by `PaponBossEntity.card` (`PaponNetwork.Card`). Along the foot of the picture, never over his face; the guardian's comes `WINGS` ticks before `p4.wings` and is gone before he turns round. See them over the shots without the game: `tools/title_preview.sh` (backgrounds in `build/fight/cards_bg`). `title()` (vanilla) is left for the pocket's fallback and ¡SUPERNOVA! |
| The maestro's arms | `BandHands.Limb.reach`: the sleeve is shortened with the arm (at full length on a short arm it was all sleeve and no hand), and no arm under 0.72 |
| The maestro's goodbye | `BEFORE_HIM`, `TELLS`; `BandState.END_FRONT/TELLS/CRY`, clips `end_front`, `end_tells`, `end_cry_a/b/c`; `MariachiModel.weeps` (they cry while they play) |
| Tears (fifth version: the two blue lines are gone) | `client/Tears`, pure: they stand along the lid, a drop breaks, runs in fits with its wet way behind it, hangs off the chin and falls; the band's drawn by `Wounds.tears`, the simulator's from the same sums; the stands' four a face (`tear_*`, `drop_*`) by `FanFace.bones` |
| He walks | `gen_band_anims.walks(t0, t1, blocks)`: a step to every half block of the way he goes, the same straight line `DeathScene.singer` takes; never moved without it |
| The first voice | `DeathScene.CALLER` (a seat), `calls`, `FanFace.CALLS/CALL`; sounds `name`, `few`, `names`, a call every 36 ticks |
| Hats off | the crown away from the man, rim to his chest: `ColiseumCrowdRenderer.hatOff`, `end_bare` |
| The whole clip | `tools/fight_long.sh death P5_FALL,P5_YOU,...`: a state at a time (all at once runs out of memory), `ONLY=P5_YOU` for some again; drawn on the GPU since 2026-12-25 (`tools/fight_gpu.py`). Then `tools/credits_clip.py` and `tools/credits_clip.py --join build/fight/death_long_sound.mp4 build/fight/credits_join.mp4` |

**Rejected**: a scream; bone or meat at the wrist; heavy rain and snow; fans with painted or bent faces; poetic last lines, tacos on the house; **handing you the key**; him turned about between shots; serpents that are elsewhere after a cut; him swapped for petals at once; the bowl or the floor showing in the vision; serpents that only fly about; him turned 180 degrees like a statue; a "heh"; "cannot"; hats held crown to the chest; **an arm stretched toward the sky (nothing in the scene over 1.12)**; "no no no no"; three quick flashes, or a vision in a wider lens; tears that do not move; him sliding; the maestro with his guitar; the steps left standing after the dawn; a voice nobody is seen to have.
**Broken on purpose** in the critic (`Scenes.DEATH`): the shots out of his own eyes, the serpents' speed between cuts, the stop's silence.

## Scene 8 as built (2026-12-24): tacos are on the house
`P6_OPEN` (889 t, 44 s), one state on the truck's own set. Simulator scene `open`, 18 shots, panels 279 to 296. Plays once for every winner, straight out of the finale and before Gerbin's reward (everybody near at once); `/papon shop` plays it at the nearest truck. Then the free menu as before.

**What happens** (beats `open.*`)
| Beat | On screen |
|---|---|
| 0, `touch`, `light` | night, the truck, nobody in it, you at the counter; one marigold petal drifts in and lands on it; light runs along the counter from it and the fire he cooks on turns blue (**for good: a soul campfire**) |
| `rise`, `see`, `late` | a chef's hat comes up from behind the counter, then all of him, blue; his eyes open: "You're late, champion. I kept it warm." |
| `coupon`, `read`, `real` | the coupon he left you floats out of your hand and over; what it says, in his writing; "Now THIS one... is real." |
| `took`, `flip`, `give`, `given` | under the apron with it; one hand out to the side, not looking, and a taco lands in it; over the counter to you |
| `little`, `out`, `fake` | the Wandering Papon hops up beside you, digs in his pack, and holds up another one: crayon, the N backwards, "GOOD FOR 1OO TACO" |
| `half`, `blank`, `fraud` | scene 1's push on his face again, half the smile, then the other half: "...Fraud." The paper falls flat on the counter; the little one trembles; you look round at him |
| `back`, `house`, `wide` | the smile comes back: "Ahh, who cares. Tonight... tacos are on the house." Arms wide, and away from a lit window in the dark |

**New**
| Piece | Where |
|---|---|
| Who and what is where on every tick (petal, coupon, taco, voucher, the little one, you) | `boss/ShopScene`, pure; sounds `boss/ShopCues` (all sounds that were already in the mod) |
| The server | `TacoVendorEntity.bringBack/open` (one curtain for everybody) → `TacoBoss.openShop` → `PaponBossEntity.shopScene`; the vendor is hidden and the boss's body plays the scene, never saved. The little one is the real one if he is near, else one is made |
| Him from now on | the friendly vendor **is** his ghost: `client/VendorRenderer` (see-through, bright, no legs, no mustache, hat and apron on). Skins `papon_boss_ghost`, `taco_vendor_ghost` by `tools/gen_chef_ghost.py`, the finale ghost's blue |
| Petal, light, blue fire, motes, papers, taco | `client/ShopFx` (no particles) |
| Props | `end_taco`, `end_voucher` in `tools/end_props/src/model.py` (blocks and cut pictures) |
| "Tonight", at any hour | `ShopScene.NIGHT`: `client/NightLight` makes only as much night as there is not already |
| Clips, lines | `b_p6_open`; the little one's `shop` (`tools/gen_anims.py`); `open_late`, `open_real`, `open_fraud`, `open_house` |
| Critic, simulator | `Scenes.OPEN`; the truck's blocks shared with scene 1 (`TruckCritic.blocks`) |

**Broken on purpose** in the critic: the hat's shot starts on nobody (he is under the counter), the petal's and the papers' framing. "Under the floor" in the floor check is him down behind the counter before he rises.

### After it: the stand for good (2026-12-25)
The user's order: his death, the credits, the finale, **then** the truck and his ghost, **then** Gerbin's pillow. The cutscenes are locked; this is only what is after them.
| What | How |
|---|---|
| Straight there | `PaponBossEntity.tickDeath` rewards → `TacoVendorEntity.reform(level, at, line, winners)`: dark until everybody is at the window (`bringBack`), scene 8, then `after`. Whoever was dead or offline is in `awaited` (saved) and gets all of it the first time they come within 8 blocks |
| Gerbin | `GerbinEntity.owe`: comes up beside him to the counter (`TacoTruck.gerbinCounter`) and holds the pillow over it; "don't tell the boss", with the boss next to him, who has heard (`HostScene.HEARD`: eyes on him, no face at all). No truck: he walks to you as before (`reward`) |
| Host Papon | `client/HostPapon`: a `PaponBossEntity` in no level, drawn by `BossRenderer` on the vendor's clock (`BossState.P6_HOST/COOK/SERVE/GREET`, `boss/HostScene`, clips `b_p6_host/cook/serve/greet`). His real face, eyes on you, lips on his recorded lines (`vendor_order*`, `vendor_serve*`, `open_late` when a champion comes back) |
| An order | arm out to the fire without looking, the taco up and into his hand, over the counter, yours at `HostScene.GIVE` |
| The little one | off round the side of the truck to his own grill (`PaponState.OFF_DUTY` → `RESTING`) |
| Try it | `/papon after` at a truck; `-Pautoshot=vendor` films all of it |

## In the running game
`./gradlew runClient -Pautoshot=scene:truck` (his entrance), `apology`, `god`, `tale`, `guardian`, `death` or `open`; several in one run `scene:open+god+tale+guardian+death:5` (a frame every 5 ticks, about 15 min): films the scene as the game plays it, logs every sound with its loudness (`client/dev/SceneShots`); then `python3.11 tools/fight_game.py truck|apology` puts the game's frames above the drawn ones. Found and fixed there, 2026-12-24:
the finale's sounds were silent in the fight (not registered: `PaponBossEntity.cue` makes the event), he stood 8 degrees off his mark, vanilla's blur darkened the dizzy shot (only whole and half radii keep the light), the title lay over his eyes, his face was in shade (`client/KeyLight`), captions hung into the next shot,
**Minecraft's own music played under the scenes (none does now: `SoundMix`, `Cinematic`)**, and his blush, apron, mustache, brows and hair flickered (`geo_util.settle`, checked by `tools/zfight.py`).

**With no screen** (2026-12-24): `./gradlew runServer -PnoPackMods` (one of the pack's mods kills a dedicated server), then by `tools/rcon.py`: `papon escort true`, `forceload`, an armor stand for a player, `papon boss`, `papon bossstate P2_KNEEL`, and at P2_ARRIVE `P3_RETURN`, `P4_FALL` or `P5_FALL`; `papon tacoline` then `papon shop` for scene 8.
The log's `[debug] boss A -> B` lines are the scene's clock. Ten seconds after a scene lets go, the bowl comes down and he builds it again (nobody is in it): that is only the missing player.

## The credits
The user: fade to black after the coupon, "Created by: Nicholas Burczyk" and the like, their 20 screenshots **oldest to newest**, the last fades out, then "3 Days Later". **Stats for four players only: melvin0czyk, mysteriousmex21, Zerobarbecue117, blindhustler** (time played, deaths...). All 20 pictures may be public in the mod on GitHub ("or find a better way if its too much storage").
- **Song:** *Amor Eterno* (`tools/src/song/amor_eterno.mp3`, the user's, gitignored). It **starts from its own beginning** ("we like the beginning") and is **not played whole** ("its too long"): it ends on a finished verse. Measured: 95.7 bpm; sung 52.8-120.7, 122.9-142.1, 157.0-202.8, 204.6-207.6, 209.8-245.3 s; instrumental 0-52.8 and 142-157.
- **Cut:** `a` 0 to 90.33 s (his death from the dawn: the first sung word at 52.8 is him turning to marigolds, the coupon about 1:10), `b` 90.33 to 164.5 s (the credits; 2026-12-25, the user: not the whole song: a verse is over at 156.7, as the last picture comes, and the band alone goes out over 7.6 s under it).
- **Pictures:** full-size originals in `tools/src/credits/` (gitignored, copied from the pack instance's `screenshots/`, named by date: 2026-08-25_22.54.04 ... 2026-10-29, nine of them newer since 2026-12-25; the last is always `gen_credits.LAST`, the four at the end portal).
- **Stats:** vanilla's own counters (`<world>/stats/<uuid>.json`, live for whoever is online) and bosses from Groid World's `<server>/groid/stats.json` (`players.<uuid>.kills`). Read by the server when the credits start, never typed in by hand.

- Seen in the dev game, to look into when the credits are picked up: a small `_` in the bottom left corner of most frames (a typing cursor? maybe only the dev tour's), the skip hint lies over the first pictures.
- Dev world `run/saves/papon_shots/stats` has made-up numbers for three of the four, for the look; blindhustler has none on purpose (shows name and face only).

### How they are built (2026-12-24)
- `credits/Credits` the clock (1484 t: 1:14, 73 a picture; no list of songs and one picture of the end portal, the last: the user, 2026-12-25) and the four names · `credits/PlayerStats` the reader (counters are saved, then read from the files; a player with no file shows name and face only) ·
  `credits/CreditsScene` starts them (server) · `credits/client/CreditsScript` draws them · `PaponNetwork.CreditsStats` carries the numbers (network version 5: server and clients need the same jar).
- On screen: the pack's own animated logo (`logo.png`, 24 frames in a strip) and under it "Created by Nicholas Burczyk"; 17 pictures, 3.65 s each, with their dates, the first 16 beside the four players (4 pictures each: time played, deaths, killed most by, mobs, bosses, damage, distance,
  counting up), the last alone and large, fading out as the band does.
- `tools/gen_credits.py [pictures] [song]` makes the 1280 wide JPEGs (all 17, from `tools/src/credits/`; what is not shown is in its `unused/`), `assets/papon/credits.json` and the two song files. To change a picture: `tools/src/credits/`, run it again.
- `/papon credits [tick]` plays them alone; `-Pautoshot=credits` takes a frame of every part.
- His death (`PaponBossEntity.tickDeath`) goes black, then credits, then the finale through `CreditsScene.beforeFinale`; rewards still come last.
- **Left:** song part `a` (`papon:music.amor_eterno.a`, its beginning, to 1:30) is in the mod but nothing plays it until his new death is animated, so today the song joins at 1:30. The death must end on
  black exactly as `a` ends (90.33 s), for `b` to follow without a seam.

## Tools
`python3.11 tools/fight_board.py truck [panel ...]` (stills posed by hand, seconds) · `tools/fight_draw.sh truck|apology|god|guardian[:STATE@a-b] [--list] [--big]` (the real shots, about 30 s; `truck` is his whole entrance) · `tools/fight_sound.py` (a clip's sound, run by itself) · all write to `build/fight/`
(gitignored: a clip is drawn again, never kept). `tools/fight_strip.py`, `tools/fight_body.py` and `tools/fight_seen.py` (clipping, covered face), `tools/fight_game.py`, `tools/zfight.py` (faces in one plane), `tools/fight_props/look.py` (props beside what they replace; `rig.py` puts them on a rig).

## Log
- 2026-12-23: script written; truck board drafted; ending timed to the song; credits begun.
- 2026-12-24: credits built and wired in after his death, then set aside; the user: "We mainly want to finish the cutscenes and updating them before the credits".
- 2026-12-24: truck board's weak panels redone (6 from the side so the point reads, 10 with the hat in frame, 11/13 standing on the counter, 15 the hand up beside his head). His arms are short: a gesture needs the arm slid out of him (`pos`), not only turned.
- 2026-12-24: the user on the board: the little one's arms came off when he tilted (tilt `torso`, not `body`), his point was not how a Papon points (side on, arm straight out), the player faced backwards; "after that you can animate
  it"; and "make the little papon have its mouth move like how the mariachi does". All done; the truck scene animated and drawn. The raised hand on "MANAGER!" was hidden behind his head on the board: moved out and stretched.
- 2026-12-24: the user on the first version: "you didnt really use the critic on it or look at how the ending acts 1-4 work", the coupon must float in front of him, no truck music, the handover was never animated, no sound effects ("so dull"), FRAUD's scream
  and word apart, "you need to be a lot faster and strongly verify things". Redone: see "Every scene from now on".
- 2026-12-24: the user on the truck's second version: no crickets, "do you even know who I am" not angry, the stance senseless, "And the manager" weak; "once you fix this go onto the next scene, and you need to hurry up and make the cinemetography better". Third version.
- 2026-12-24: tequila begun with a new crate, pouring and salted glasses: "Stop, there should have been more models and textures already made ... just have two empty glass cups, nothing crazy". All of it taken out. (Every branch and old worktree was searched: no better bottle or glasses
  anywhere; the bottle on his rig is the newest.) Commit 0ea590a.
- 2026-12-24: the user on the tequila: one whole clip, connected; the last line flat and cut off; the bottle "spins crazy everywhere"; document in great detail. Commit 143e00d: joined, line rewritten and retaken, one arc.
- 2026-12-24: the user on the joined clip: **"perfect"**. Scenes 1 and 2 closed.
- 2026-12-24: "We finished scene 1 and 2, verify them in game first": filmed in the client three times, every difference from the drawings fixed ("In the running game"). The user on it: "Some FOV wasnt good and got cut off", no Minecraft music in the cutscenes, "a lot of Z fighting" on blush, apron, mustache.
- 2026-12-24: scene 3's second version turned down (arms, nervous, sweat, too fast, too much with the rose); "continue with all the rest of the scenes including the final ones, dont ask me anything but make sure to commit a lot and detail new things you added too", every scene through the same critic and simulator, the skills for textures and models. Third version.
- 2026-12-24: scene 3 built. The user on the props: use codixel and 3dixel "to remake a lot of the props"; the rose "is good", the others must keep "the blocky minecraft theme" (an eight-sided bottle and glass were turned down); then "just continue with the cutscenes first".
- 2026-12-24: scenes 5, 6, 7 and 8 built the same way, each through the critic, the clipping, face and floor checks.
- 2026-12-24: scene 4 built (his song, the wings, the car, GO) with a critic that takes any scene (`fight/SceneCritic`).
- 2026-12-24: the user on scenes 3 to 8: "good starts but all very underwhelming"; scene 3 done again (fourth version, above): its own song arrangement, `P2_ROSE`, `AuraFx`, the band really playing, a stadium that never drops.
- 2026-12-24: the user on scene 3's fourth version: "a whole lot better but the intro guitar should just still be playing throughout the cutscene, not the chorus yet", and "in some cuts, the mariachis arent playing their instruments". Both done, with the two bugs under them (see "Scene 3 as built").
- 2026-12-24: the user on the knockdown and the arrival: "Dont make papon scream when he transitions. Other than that its perfect"; on scene 4: "not cinematic enough and makes no sense", "make it spectacular", the car "epic", he faces the band on "What are you waiting for". Scene 4's second version.
- 2026-12-24: the user on scene 4's second version, watching it filmed: "This is very good, but the crowd is too loud for some things, and when he is playing, the whole crowd should be silent", and the crowd in the background "all flat". Done: "The stands", above.
- 2026-12-24: the user, same pass: the fans' stretched arms "awful, do not stretch them at all"; effects hide what is behind them. Both done: "The stands" and "Nothing hides what is behind it".
- 2026-12-24: the user, same day: camera on the frightened singer and band; the whole fight at dusk; wind and effects down under his song. All three done (sections above); then "lets move on": scene 5 next.
- 2026-12-24: the user on scene 6's fourth version: the list in "Fifth version" above; then "go back to all the other previous scenes with mariachi and fix them and their animations and make their lips and eyes move too". Both done, drawn only.
- 2026-12-25: the user on the death's sixth version: **"perfect", locked**, and tested in the game ("What only the game showed"). Last notes, made: the credits not the whole song and a natural fade, smoke and fire stop with time, no list of songs, one picture of the end portal and not four.
- 2026-12-25: the user on the death's fifth version: "almost perfect", six things: "NO" and "it has already started", the serpents' damage, captions ahead of the words, the maestro's hands gone in his sleeves, "He sings" not in his mouth (only the simulator's fault), the credits on the end of the clip with the pack's logo, "Created by Nicholas Burczyk", newer pictures, and "3 Days Later". Made: "Scene 7 as built", "The credits".
- 2026-12-25: the user on the death's fourth version: "better but we still need to fix a few things", sixteen of them (the stretched arm, the flat line, the white stump, the fall, the tears, the flashes, the smile, frantic, the steps, the first voice, "He sings", the walk and the count, the hum after "Keep it warm for me", "amigo", petals past the throne, a slower end). Made: "Scene 7 as built".
- 2026-12-25: the user on the death's third version: "almost perfect"; lines re-said (pauses, down at the ends, frantic where it is), the vision, the sniff, Helvar's drum, the end of the world, his turn, the spiral, the sound after the dawn, the whole goodbye, hats the right way round, the coupon in two gusts. Made: "Scene 7 as built".
- 2026-12-25: the user on the death's second version: too fast, no pauses, nothing explained, him turned at every cut, serpents jumping, no stillness, no shockwave seen, the key handed over "isn't serious", hats left on, petals all at once. Made again: "Scene 7 as built".
