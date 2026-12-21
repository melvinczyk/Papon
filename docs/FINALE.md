# Last Call: the Groid Pack OG finale

The last cinematic of the pack, built in the Papon mod and cast from the whole modpack. Papon dies, and that's it. Fade to black.
**3 Days Later**: his grave is an ofrenda, and the Papons who mourn him have just gone home. A ticket falls onto it like a leaf: **FINALE**.
His ghost comes out of his own photo, reads it, finds out the ending is happening without him, and, with no Skyline any more, drives
off in the ghost of his old van. At the door, a bar full of the dead: every boss the four ever killed, back for one night.

Status: design draft, rewritten 2026-12-13 from the lines the characters actually say (Papon's `lang/en_us.json`, Groid World's
`cine.groidcinematics.*` lines and voice banks, `GroidWorld/lore/GROID_LORE_BIBLE.md`). Nothing built. Open questions are at the end.
**The opening (the death, the card and Act I) and Act II were agreed with the user on 2026-12-14.** Act III was agreed 2026-12-18.
**Acts IV to VII (the room, backstage, the show, dawn) were written 2026-12-20** (§8 to §12) from the 2026-12-14 draft on
`claude/finale-keys`, cut down and tied to Acts I to III; they are a script, nothing of them is built.

---

## 1. Why any of this happens

Everything here follows from something already in the game. Inventions are marked ✎.

- **He is dead, and he said goodbye.** His last line: *"So it was true... The throne is yours now, champion. Take care of them... and
  keep it warm."* (`p4_death`). Nothing in the finale brings him back.
- **The four have his car and his band.** At his death the fighters get the Skyline fob and El Requinto (`tickDeath`). El Requinto
  hires his mariachi band. So three days later the band works for the four, and the Skyline is theirs.
- **The dead come home for one night.** Phase four is Día de los Muertos, and he talked about it the whole fight: *"Every year they
  leave me flowers."* (`p4_charm0`), *"Marigolds, to guide you home!"* (`p4_petalos`), *"Follow the marigolds, amigo. They lead the souls
  home."* (`p4_cempasuchil`), *"Death is just a very long siesta."* (`p4_charm3`). An ofrenda calls the dead; they go home at dawn.
- **✎ His grave is an ofrenda**, kept by the Papons who mourn him: his fans from the stands. Nobody leaves him the ticket. It falls out
  of the night onto the altar like a leaf, and says one word: **FINALE**. That is the invitation, and the reason he's late: the long
  siesta.
- **He gave the four his car.** The Skyline's fob went to them when he died. So when he reaches for it, it isn't there, and he has to
  take the ghost of the old 2001 Caravan instead: it died too, when he turned it into the Skyline (*"Out with the OLD..."*, `p3_out`).
- **Why every boss is in the same bar:** they're all dead, and the same four killed every one of them. Their own lines already say so:
  Ignis *"Helvar is dead... and it was you who killed him."*, Maledictus *"I smell his death on your hands."*, Azazel *"you have killed
  them all."*, the Obliterator *"Thank you for killing the Titan."*, Scylla and the Leviathan *"The clerk is dead."* Nobody becomes
  friends. They just share a night out and a killer.
- **✎ What calls them** is the four's trophy wall behind the stage, dressed as an ofrenda: marigolds, candles, papel picado, and every
  boss trophy the server has. Each trophy is a portrait on the altar. **The guest list is the server's trophies**, so every server gets
  its own crowd.
- **His soul rises.** A Grown death rises; Helvar's dead sink (bible II.6.3, II.8). So Helvar cannot keep him.
- **✎ Ghost rule:** he can hold only what was offered to him on the ofrenda. Its ghost copy lifts out in his hand, and the real thing
  stays where it was. Everything else passes through him.

## 2. Rules for every line

- **Use their own words.** Most lines below are lines the characters already say, most of them already voiced, played in a new
  situation. New lines are marked **NEW** and are written in that character's established voice.
- **Papon** speaks English with Spanish flourishes, loud and theatrical. The players are *amigo* or *champion*. Only the band are
  *muchachos*, and the band's leader is *Maestro*.
- **Nobody changes character.** Helvar is still a clerk who never jokes. Azazel still wants everything in his hand. Ignis is still
  proud and tired, and still respects only Papon. Scylla is still quiet. The joke is always the situation, never a character winking.
- **The four barely speak** (the user, 2026-12-20: "a few lines"): seven lines in Acts V and VI, in their GroidVoice voices. Otherwise they play.
- **Titans don't speak.** The Leviathan has lines of its own in Groid World, but here it sleeps.
- **Ordinary Papons never speak.** The ones mourning him at the ofrenda cry, without a word. The Grown never speak (bible II.7.3).
- **Never corny** (the user, 2026-12-14) **in Acts I to III. From Act IV on, cheesy on purpose** (the user, 2026-12-20: *"goofy and
  non serious"*, *"like a cheesy ending to a movie"*): the party, the old enemies making up, the group photo, the cards. Each gag still
  plays straight first, one at a time; no narrator, no whoosh.
- **At the party everyone is themselves, having a good time** (the user, 2026-12-20): Helvar still writes everything down, Paimon still
  guards something, Azazel still wants the gems, Maledictus is still cold. The old beefs are set aside, never denied.

Notation in the script: ↺ `key` is an existing line (Papon's `speech.papon.*`, or Groid World's `cine.groidcinematics.*`), ♪ means it is
already voiced, **NEW** is a new line, *(text)* is a subtitle only, the way that character already talks.

## 3. The running gags

Each gag is planted, turned and paid off (the rule of three), and each does a job in the story. Rewritten 2026-12-20: Helvar is not at
the rope (rejected 2026-12-18), Badlands Chugs and Gerbin are truck regulars (their time has passed), so their beats are gone.

| Gag | 1 | 2 | 3 |
|---|---|---|---|
| **The ticket** | Act I: it falls onto the ofrenda like a leaf. | Act III: the seagull steals it at the rope. | Act VII: it falls like a leaf again, through the light where he stood. |
| **The car he gave away** | Act I: *"...I should have given them a rental."* | Act III: the Skyline, polished: *"Hm. It looks good on them."* | (paid) |
| **His vanity lines, turned round** | Act IV: ↺ `boss2.charm1` ♪ *"Listen to them. They LOVE me."* Nobody turns. | Act VI: ↺ `boss2.p3_charm2` ♪ *"Every star needs a little background dancer."* That's him now, by choice. | Act VI, the blackout: ↺ `boss2.p3_charm0` ♪ *"LOUDER! I cannot hear my FANS!"*: theirs. |
| **A ghost's hands** | Act I: through the small one's head. | Act IV: through the yellow Jarrito, through the lady Papon's hand, through his own drink; Ignis's soul fire is the first thing he can hold. | Act VI: through the wood he knocks on; so he claps. |
| **Ignis and the good time** | His dying words: ↺ `ignis.death_thanks` *"Visit the potato... and show him a good time."* | Act IV, the bar: he buys Papon a drink a ghost can hold. *"You haven't changed, have you?"* / *"For the record... you were VERY notable."* | Act VII, at the door: *"Did they show you a good time?"* / *"...Very notable."* |
| **Helvar's tab** | Act IV: he loses the arm wrestle and writes it down: *"...Entered."* | Act IV: the smashed Jarrito, on Papon's tab: *"...Entered."* | Act IV: Ignis and Papon's round: *"...Entered."* (Act VI: he writes the song's title, and closes the book.) |
| **Azazel's gems** | Act IV: Paimon in dust at his feet, the jewelled instruments on stage: *"Every stone in this room is mine. When the music ends, I take them back."* | Act VI: his foot is going. *"...The gems. They resonate."* | Act VI: a gem into the tip jar. *"...Keep them."* |
| **The has-beens** | Act IV: the Cave Dweller screams at the window; nobody inside turns. They take Nehemoth out of the line. | Act VI: they pull the power at the drop. Nobody panics. | Act VI: melvin lets them back in; they are the show's fog, fire and scream, and the room cheers them. |

## 4. Running order

Rewritten 2026-12-20 (the user: *"The Impression That I Get"* is **the last song the band plays**; "Para Siempre" is cut: he sang it
in phase three, and tonight is the four's). Lengths of IV to VII are the script's, not yet timed.

| Act | | Length | Sound |
|---|---|---|---|
| — | **The death** as it plays now, fade to black, **3 DAYS LATER** | 0:08 | silence |
| I | **The ofrenda** | ~2:00 | crickets, candles, the mourners crying |
| II | **The road** | ~1:40 | the old van, the radio, the fields |
| III | **The line** | ~1:45 | the crowd inside, the line's own sounds; no music |
| IV | **The party** | ~4:00 | the party, the bar; no music (the band is the four's, later) |
| V | **Backstage** | ~1:20 | the crowd through the curtain |
| VI | **The show**: *The Impression That I Get* + the blackout | ~3:50 | the song (3:14) in the room, paused ~35 s at the drop |
| VII | **Dawn**, then the cards | ~2:00 | room tone, birds; the cards silent; melvin's line |

Then everyone is back in the game where they stood.

---

## 5. Act I: The ofrenda

**The death.** The fight ends as it does now: his last line, *"So it was true... The throne is yours now, champion. Take care of
them... and keep it warm."* (`p4_death`), the band's bow, his body. The line plays out in full (today the move home at 5 s cuts off its
last words). A beat on the body, nothing moving.

**The card.** The picture and every sound fade out together, slowly (about 2.5 s). Black, and a moment of silence. **3 Days Later**,
in small plain white text, fades in and out: no movement, no sound, no music. Black again. The sound comes back before the picture:
crickets first, then the shot. No victory jingle. The pillow, El Requinto and the fob are handed over when everyone is back in the
game, after the credits.

**The set.** Night at the taco truck, shutters down. His grave is an ofrenda against it: his photo in the middle (the chef as he was,
mustache and hat), the mustache and hat he tore off at his unmasking laid beside it, marigolds, candles, papel picado, a plate of tacos.
Behind the truck, the old van, a ghost. The four are not there.

**The comedy (2026-12-17, the user: "the final goofy cutscene", the mourners "very dramatic", "super shocked and one faints"; then,
the same day: "Papon doesn't even move his legs, isn't goofy", "you never did anything with his facial expressions or make his lips
move", "you reused lines he says in the fight", "don't copy anything from other cutscenes", "more buildup and more Papons", "he isn't
as charismatic as he should be").** Twelve mourners: five round the altar and seven who come down the road in a candle procession. They
never speak: they wail, sob, honk and scream (`tools/gen_finale_sounds.py`). He is a showman to the last, a ghost who has not noticed:
he takes their screaming for an ovation and their fainting as a compliment. Third pass (the same day, the user: "up the funnyness",
"more spectacular", "a ghostly blue color and have no legs because he floats", "interact more with the papons", "we like the scene where
the papon faints and then comes up and faints again"; the picture: "I just dont want him staring"). Everything is its own: every
animation (`tools/gen_finale_anims.py`), every line (`gen_boss_voice.LINES` `finale_*`), every face (`finale/OfrendaFace`).

| Take | Beat | Line |
|---|---|---|
| portrait | The ofrenda, close: his picture (his own face, half turned, a smirk and a wink, looking off to one side). A glint on his tooth, *ting*. Slowly out to the whole altar. | |
| mourners, offerings, honk | Five grieving at the top of their lungs; two bring tacos and a marigold; the plate's bearer takes a taco back and eats it in secret, sobbing; the HONK. | *(wails, HONK)* |
| procession, drape, outdo, crescendo | Seven more with candles; the one-upping; all twelve howling at the sky with fountain tears, and stopping dead one by one. | |
| leaf, insert | A ticket falls like a leaf, every head after it. **FINALE**. The candles go blue, the crickets stop, and above it the picture opens its eyes: a look left, a look right, a smirk. | |
| lean, rise, stuck | They lean in. He squeezes out of the photo to the shoulders and sticks. | *"One moment, please! ...I am making an ENTRANCE!"* |
| pop, tada | Out like a cork in a blue blast: flash, rings, petals and papel picado over everybody, a loop over the truck trailing light, down: TA-DA. | |
| gawk, tada2 | Dead silence, crickets. Out of his eyes: twelve jaws on the floor. A smaller, hopeful "ta-da?" | |
| shock, applause, bow | They scream; he takes it for an ovation. His bow bowls the big one over in a faint. | *"Oh, thank you! Thank you! Please... no applause."* |
| pat, dead | He pats the small one's head: his hand goes clean through it. Twice. He looks at the hand; at us. He checks himself over. | *"Huh... I am dead."* ... *"...And I STILL look fantastic!"* |
| candle, wish, smoke, effect | A candle held out, shaking: he takes it for a birthday. Eyes shut, a wish, and blows it out. The smoke goes up past its bearer's face; it faints. A wink at us. | *"A candle? For ME? Oh... you shouldn't have!"*, *"It happens. I have that effect on people."* |
| spot, ticket | A glint on the altar. Out of his own eyes: the ticket's ghost hangs in the air before him upside down; his head tips over, further; a flick of the finger rights it. | *"Oh? A ticket... for me?"* |
| scream, scatter | Stopping on the word. He blows, swollen to twice himself; they run for their lives. | *"The FINALE?! ...Without ME?!"* |
| autographs | One still shot: him calling after them, deflating; behind him the big one sits up. | *"Wait! Come back! Autographs are FREE today!"* |
| fan | Down into the picture head first, nose to nose with it. It faints again. | *"You stayed! ...A TRUE fan."* |
| time, moon, late | Upright again. He looks up: the moon. A blank stare, held. The crash zoom: his eyes go. | *"Wait... what time is it?"*, *"Ay, Dios mío! I'm going to be LATE!"* |
| keys, right | Patting down a body with no pockets. He stops. He gave the fob to *them*. | *"The keys, the keys... where are the KEYS?!"*, *"...Ah. Right."*, *"So generous of me... So STUPID."* |
| corner, vanlook, door | Round the truck's corner to where the van was: the lot is empty (he gave it to them). A look; then the showman's flourish, and the van's ghost squashes up out of a ball of soul fire, his blue, see-through (2026-12-17, the user: "make it so that its not there and he summons the ghost version of it instead"; `OfrendaBlocking.vanForm`, `CaravanEntity.actorTint`). Round its nose to the driver's door, shot from high over that side so the door swings out clear of him: (the van's driver door swung *into* the cabin in game, in the fight too: `gen_caravan` door_l +62; the animatic still shows GeckoLib's sign the other way round) he pulls it open (it swings out, its own sound), ducks in behind the wheel, drops onto the seat; the door shuts after him (as he gets in in phase one; 2026-12-17, the user: the walk through it was bad). | |
| rental, lamps, wake, road | Slumped at the wheel, out of the window. The engine wakes the big one; it sees him drive by, and faints again. | *"...I should have given them a rental."* |

**Directing rules (learned on this act; what the references on comic staging agree on).** A tight shot, then the reveal wide. When the movement
is the joke the camera stands still, and shows the whole of it (autographs, door). Cut to the reaction after the gag, not during it. A silent
beat before the punchline; a stare holds 2-3 s, a suspense 0.75 s. A double take is see, ignore, realise, react. The crash zoom is
for one realisation an act. Their faces are flat fronts: two of them in one shot stand turned out to the camera, as on a stage, never in profile
to each other. A thing he is looking at: shoot it out of his own eyes (gawk, ticket: `OfrendaBlocking.pov` leaves him out), never over his
shoulder (he is as wide as the frame). A close-up needs about 3.3 blocks: his arms and the tail are part of the joke.

**Light and paper.** `finale/OfrendaFx`: the glint, the photo's rays, the blast, 110 petals and scraps, the trail, the candle smoke, all worked
out from the clock; drawn by `client/FinaleFx` (its glows wound to face the eye: the glow type culls back faces, and the first in-game run
showed none of them). On top, real particles (2026-12-17, the user: "no smoke particles or other particles"; `OfrendaScript.particles`): soul
sparks off the waking photo, the blast of soul fire and sparks, soul fire streaming off him in flight, souls rising off his wisps, the
landing's dust, a puff where his hand goes through the small one's head, flames burning on the mourners' candles (at the candle bone's tip: `FinaleActorRenderer` reports it), the blown candle's smoke, the van's exhaust. The flowers round the
altar are vanilla torchflowers and orange tulips (the phase-four marigold block is a full cube: "random orange blocks"; `FinaleSet` v3).
Props in a mourner's hand are drawn after its body (`FinaleActorRenderer`): asking the buffers for the prop's type mid-model ended the
body's batch and the rest of the mourner came out in the prop's texture (the green and grey boxes).

**Faces.** `finale/OfrendaFace` works out every face from the clock too (the client sets the bones in `client/FinaleFace` after the
animation). His: Rhubarb mouth shapes opened as loud as he is, brows on the stressed syllables, a mood per beat, his eyes on the camera only
when he plays to us. The ghost is his own rig (`finale_ghost`: blue, see-through 0.86, full bright, wings, wisps for legs). The photo's
pictures are rendered from his own rig (`tools/finale_props/src/portrait.py`; `frame_left/right/empty.png`), as are the altar's blue
flames (`altar_blue.png`: `tools/gen_finale_props.py`). The mourners (`tools/gen_finale_mourner.py`): a face per clip. His arms never go
into him (2026-12-17, the user: "make sure his limbs arent clipping into his body"): `tools/finale_limbs.py` checks every clip every 0.05 s,
and `unclip` (run by `gen_finale_anims.py`) turns the shoulder (never the elbow: "His arms bend and we dont want that"), as little as clears it (54 degrees at most, 75 in a last pass), wherever a
hand or forearm would.

**His voice (2026-12-17, the user: "too loud and sudden... drowns out all the other sounds... doesn't sound coherent, like it's just
phrases"; "too dry and close", "bad audio quality").** Retaken in the third pass ("no emotion", "some cut off"): each line
one acted thought, the last word padded so the clone cannot stop inside it; played positional from his face, and everything else ducks
under him (`Ofrenda.duck`). Fourth pass (2026-12-17, the user: "get rid of the ghostly voice... his normal voice", "all of his lines sound
flat", the thank-you lines "pitched up too high and dont sound like him", "ME" said "M" "E"): no vocoder acting (`voice_act` shifted him up
to an octave and made him sound processed) and no reverb (`finale_master`: fades, -16 LUFS, a soft limit); capitals said in lower case
(`SPOKEN`: capitals read as letters); 48 takes a line from both references, picked by `pick_finale`: said whole, not cut off, his voice,
the most pitch movement, never more than 3.5 semitones over his own speaking pitch (6 when worked up; `his_pitch`, his fight lines).

**Testing (Act I, 2026-12-17).** Act I is one pure timeline: `finale/Ofrenda` (the clock, the lines), `OfrendaBlocking` (every actor
and prop as a function of time), `client/OfrendaCamera` (the takes, each with the marks it must show and its size); the client draws
client-only actors from it (`client/OfrendaScript`), the server only builds the set and ferries viewers (`OfrendaScene`). Three steps,
in this order, before the game:
1. `tools/finale_sim.sh [--self]` (~3 s, ~10 with `--self`: javac on the timeline and the test only, the source resources first; `./gradlew test
   --tests '*OfrendaSimTest*'` does the same in ~40 s): the simulator samples every half tick against the truck (its .nbt), the altar's
   boxes and the actors' bodies: camera clearance (and never inside the truck), framing, sight lines, take sizes by subject, motion,
   jump cuts, the 180-degree line, continuity, lines never cut, blocking overlaps, the ticket's mesh never in the altar or the frame
   and never snapping, clips that exist. Its self-test breaks a take on purpose for each rule and fails if the rule misses it.
   Out: `build/finale/act1_report.txt`, `act1_timeline.json` (camera, actors, props per tick).
2. `python3.11 tools/finale_animatic.py`: the timeline drawn from the real assets (truck blocks with vanilla textures, the geo rigs
   posed from their animations and their faces, the altar's meshes, see-through as entityTranslucent draws it) with the scene's sound
   (his voice positional, the rest ducked under it):
   `build/finale/act1_animatic.mp4` and `act1_sheet.png` (one frame per take and per line). `--draft` the whole act in ~16 s;
   `--strip t,t,...` chosen ticks on one sheet (`strip.png`), the quickest look; `--take a,b`; `--frame <tick>`. It found
   what the rules cannot: the close-ups too tight on his 1.3x body, the ticket in his fist hiding his face, the landed ticket sunk in
   the cloth and under the frame.
3. In game, only once the animatic is approved: `/papon finale`, `-Pautoshot=finale` for the contact sheet. The scene's camera is exact
   (`OfrendaCamera.board`: every shot `asExact`, placed each frame): the engine's default eased it and moved it round walls, and the first
   in-game run came out tighter and swung from what the simulator checked.

**Act I: where it stands (2026-12-17, after the in-game runs).** Approved by the user with the door and candle fixes above; nothing outstanding. The rest of this paragraph is the earlier state.

**Act I, before.** Branch `claude/finale-act1`. The third pass above: simulator PASS with `--self`, the game's code compiles on the
same timeline, the animatic sent to the user for approval. **Not yet run in game** (step 3). Crickets: the user wants a particular
recording (a YouTube clip): it cannot be downloaded here; with the file saved, `python3.11 tools/gen_finale_sounds.py --crickets <file>`
puts it in. Until then a synthesized one plays.

**Build order.** 1. The sets, rendered: yes or no. 2. An animatic with the songs and every existing line in place: yes or no. 3. The
cast and poses, act by act. 4. The new lines. 5. Polish and the contact sheet.

---

## 6. Act II: The road (2026-12-17; polished 2026-12-18: in the simulator, not yet run in game)

The user, 2026-12-17: *"Keep it funny, it doesnt have to be short, this is just the ride to the venue"*: the van struggles (*"Running a
little low on ectoplasm"*), he checks his hair, he runs over a pig, more gags on the way. Then: *"Maybe make a reference to El Gigante,
like 'I should have asked him for a ride' ... keep him extra and expressive"*, and *"Do B"*: the line, then La Mano's payoff (it takes the
van up the hill and flicks it to the venue). One scene with Act I, no fade: a cut from the van leaving the lot to the road. **2:00**
(ROAD 3317 to END 5709 with the fallback lengths). The later acts' draft (the lot, the room, backstage, the show) is on branch
`claude/finale-keys` (2026-12-14); the venue here is built for its Act III lot.

Each gag plays straight first and gets its beat; one gag at a time. He is extra in all of it: every line acted with his whole body
(his seat clips, `gen_finale_anims.py` ACT2), never just said.

| # | Take | Beat | Line |
|---|---|---|---|
| 1 | moonroad (high, wide) | The road under the moon, the ghost van small on it, crawling toward us. | |
| 2 | rehearse (windscreen) | **The rehearsal.** One hand off the wheel, presenting to an imagined crowd; then both, chest out. | **NEW** *"Ladies and gentlemen..."* / *"No, no. LADIES... and gentlemen..."* |
| 3 | finale (off his side) | The biggest: eyes shut, both arms straight up, head back. The van drifts. | **NEW** *"LAAADIES AND GENTLEMEEEN!"* |
| 4 | pig (low, the verge) | **The pig.** In the road, frozen in the lamps. He sees it, slaps his hands back on the wheel, honks. The van goes straight through it (a ghost). | |
| 5 | through (wide) | The van stops past it. The pig stands there, fine. A beat. Over it goes, stiff: a puff, a porkchop. Of fright. | |
| 6 | sorry (out of his window) | Twisted round out of his window, looking back at it. | **NEW** *"Ay. ...Lo siento, amigo."* / *"He was so young."* |
| 7 | porkchop (insert) | The porkchop on the road. | |
| 8 | delicious | A sniff of the air, a hand to his chin, a little shrug. | **NEW** *"...Smelled delicious, though."* |
| 9 | pigrise (wide) | The pig's ghost comes up out of the porkchop, floats over and in through the passenger door, and sits. He has not noticed. | |
| 10 | oblivious (windscreen) | The two of them; off again. It rides with him the rest of the way (his plus one in Act III). | |
| 11 | mirror (out of his eyes) | **The hair.** He tips the mirror to himself: the back of the van, the pig's ghost in it... and no him. He pats his hair anyway. | |
| 12 | gorgeous | Chin up, a hand framing his jaw. | **NEW** *"...Still gorgeous."* |
| 13 | honestly (two-shot) | He turns to the pig's ghost, palm open. It looks at him. An oink. | **NEW** *"Tell me honestly."* |
| 14 | iknow | Hand on his chest, a satisfied nod. | **NEW** *"...I know."* |
| 15 | sing (off the passenger side) | **The radio:** a twist of the knob, a crackle, a thump on the dash; dead (like everything here). So he sings it himself, head back, hand on heart, the other arm up over the held note. The pig's ghost sinks down through its seat, and comes back up when he is done. | **NEW** *"¡Ay, ay, ay, ay! ¡Canta y no llores!"* (Cielito Lindo, traditional, sung) |
| 16 | jockey (behind, low) | **Overtaken.** A chicken jockey coming up fast on his side. | |
| 17 | concert | Level with his window, the baby zombie looks at him. He leans out, fist shaking. It pulls away. | **NEW** *"I have a CONCERT, you little—!"* |
| 18 | showoff | Slumped over the wheel. | **NEW** *"...Show off."* |
| 19 | hill (from its foot) | The road climbs; the venue's lights over the crest. The van slows on the slope. | |
| 20 | ecto (windscreen) | **The ectoplasm.** The engine coughs; he leans in and pats the dash. | **NEW** *"Running a little low on ectoplasm..."* |
| 21 | stall (wide, downhill) | It dies; the van rolls back a little. He turns the key that will not catch, rocking at the wheel. | **NEW** *"Come on, come on, come on..."* |
| 22 | ride (windscreen, low) | Chin on the wheel, arms round it. | **NEW** *"...I should have asked El Gigante for a ride."* |
| 23 | rumble (his side, shaking) | The ground rumbles. He sits bolt upright. | **NEW** *"...Gigante?"* |
| 24 | hand (wide, from below) | **La Mano** bursts out of the field beside the road in a shower of earth and rises over the van. Arms crossing over his head. | **NEW** *"NO NO NO, it was a JOKE!"* |
| 25 | grab | It closes round the van and lifts it. He grips the wheel, rigid. | |
| 26 | carry (from the crest) | Carried up over the hill, swinging, the forearm wading through the ground under it (as in the fight). | |
| 27 | aim | Set down on the crest. The hand goes round behind it, a finger cocked. | |
| 28 | fling (from the forecourt) | **The flick.** The van shoots over the top at us, him pressed flat, and stops dead at the venue. A thumbs up, and the hand sinks back into the hill. | |
| 29 | gracias (windscreen) | Unstuck from his seat, wobbling, a weak salute to the sky. | **NEW** *"...Gracias, gordo."* |
| 30 | reveal (rising behind the van) | He looks up: the venue. | **NEW** *"Now THAT... is a venue."* |
| 31 | coast (wide) | The van coasts into the lot under the marquee. Fade out (until Act III follows on). | |

**Code** (one timeline with Act I): `Ofrenda` (Act II's clock from ROAD, its LINES and CUES; FADE_OUT/END now after it; a new line's
length is its fallback, `FALLBACK`, until it is recorded), `Road` (the blocking: the van's drive as a speed profile per stretch, each
solved so the van is at the set's marks when the clock says; the drift; La Mano's carry and flick; the pig, its ghost, the jockey; his
turn and lean in his seat), `OfrendaBlocking.van` hands over to `Road.van` from ROAD (`Van` has pitch and roll now), his clips in
`G_CLIP`, `OfrendaCamera.actTwo` (31 takes), `OfrendaScene.follow` (the ferried viewers ride along 70 over the van, a second at a time,
so the chunks round the camera are loaded), `OfrendaScript` (the van tipped up the hill: Actor's tilt; cue sources).

**The set** (`FinaleSet`, VERSION 4, `roadPieces()`: pure, built by `road()` and read by the simulator): the road straight on south
from the lot through fields (x -48..64) and a few trees; the pig at z 150; the hill from z 380 to its crest at 460 (16 up, a smooth
step: `ground(z)`), paved and built to the half block (slabs); the stall at 420; La Mano sets the van down at 466; the flick stops it at
518; the venue's lot at 540. **The venue** on the hilltop: walls x -12..39, z 566..612, 18 high, dark brick with a light band at the
top, doors in the middle of its front under a marquee; a paved forecourt and lot in front (room for the line, the rope, the cars, the
bouncers: Act III). Its details (neon FINALE sign, searchlights, a stage door, the basement window) are still to come.

**Polish pass (2026-12-18, the user: "awful, it doesn't fit together coherently and the voices still sound off").** The van on the road is
his size (`Road.VAN_SCALE` = the ghost's 1.3: his head stood out of its roof). He sits up at the wheel (`gen_finale_anims.seat` halves
every forward lean: the windscreen shots showed his scalp). His face plays the road (`OfrendaFace` Act II moods from the rehearsal's
bliss to the venue's beaming; his eyes on the road, the pig behind him, the mirror, the pig's ghost, the jockey, the hand, the venue).
The ghost pig sits up like a dog in a car, hooves on the dash, so it is in every two-shot. The rear-view mirror shot is its picture in a
mirror frame (`OfrendaCamera.mirrorShot`, `OfrendaScript.mirrorFrame`): the cab behind him, the pig's ghost in it. A close-up of the pig
for its *"oink"* (`OfrendaCamera` oink). The road's lines play unattenuated (`ROAD_VOICE`): 22 blocks off, *"NO NO NO, it was a
JOKE!"* was nearly silent. The set: a lamp post every 24 blocks on the road's east side, the venue dressed (marquee lights, a lit lobby,
**FINALE** in red blocks on a white sign in a light frame, lit windows, corner towers with sea lanterns, a red carpet), two searchlights
from its towers (`OfrendaFx.road`), ectoplasm exhaust from the stall, earth bursting where La Mano comes up, dust where the van lands.
32 takes; the simulator passes. Drawn in game: the pig, the porkchop (a dropped item), the chicken jockey (vanilla models), the
pig's ghost (the pig, blue and see-through: `OfrendaScript.Tinted`), La Mano (`client/LaMano`, the animatic's shapes:
`tools/finale_mobs.hand`). Voices: *"Laaaadies... aaaand... gentlemeeeen!"* and the sung *"¡Ayyy, ay, ay, ayyyy!"* held
(`gen_boss_voice.HELD` picks the longest), *"Pfff. Show off."* voiced (it was a whisper), the flat lines given more takes.

**Trim and sound (2026-12-18, the user: "too long and unnecessary, the chicken jockey is too much, the pig scene too... have a song
on the radio, one of the arena songs, and have him sing along before he hits the pig"; "it feels dead, look for sound effects, I would
rather you not make your own").** Cut: the rehearsal (three lines), the dead radio and his own "¡Ay, ay, ay!", the chicken jockey and
"Show off" (their takes are kept in `gen_boss_voice` for Act III). Now: the radio plays Canción del Mariachi's intro over the road
(`g_groove`), then its first verse and he sings along, eyes shut, his mouth on the song's own lip sync (`OfrendaFace`: `Song.mouthAt`),
`g_singalong`; the van drifts into the pig and runs it over (the radio cut dead), a puff, a porkchop, its XP; his three lines; the ghost
floats in and sits (a saddle); the radio back on (verse two) under the mirror bit, dying with the engine on the hill (pitch falling). The
pig is at z 215 (the drive kept its pace). About 98 s. Sounds are found, never made: vanilla's (warden dig/emerge for the ground, slime
squelches for the ectoplasm, the XP orb, chimes, anvil, sweep and arrow whooshes), the van's recordings, the crowd's
stadium recordings for the venue, and field recordings from the pack's AmbientSounds (LGPL-3.0, CreativeMD): crickets, owls, a crow,
light wind, howling wind (`sounds/finale/road/`). Held sounds are `Ofrenda.BEDS` (CineSound.ramp in game; exported per frame for the
animatic's mix), one-shots `CUES` (sources `field`, `radio`, `venue` besides the actors).

**Smoother, livelier (2026-12-18, the user: "the pig is awkward in animations, so smooth out all animations and add more sound
effects").** The pig wanders in off the verge (legs only as fast as it walks: `Road.pigPace`), turns to the lamps and freezes there
trembling; hit, it goes head over heels over the van onto the verge and lands on its back (`Road.PIG_LAND`), the puff and the porkchop
there. Its ghost eases into sitting up (no snap at PIG_SIT), breathes, jolts with the road, paddles its legs as it floats. His clips
(`gen_finale_anims` `GB.smooth`) curve through their keys (catmull-rom) where a pose changes, holds stay still, own easings kept;
`g_pockets` stays linear (its rummage is meant to jitter; curved it went 3 px into him). More found sounds: the van's own engine
recordings as beds (`caravan.drive` pitched by its speed, `caravan.idle`), frogs, a bat, a fox and a wolf in the fields, the van
rattling, the pig's trot and snuffles, its landing, the ghost's allay coos, the radio dial, ectoplasm bloops (lava pops), dry key clicks
at the stall, the van creaking in La Mano's grip, the venue's applause and chant. A held sound stops for good once silent
(`CineSound.ramp`): beds by speed keep a floor while the van stands.

**Run in game again (2026-12-18, the user: "use El Gigante's real hand, the pig animation doesn't work, Papon isn't animated, it
feels awkward with no real sound effects or flow").** La Mano is now the giant's own bone (`SpiritGiantRenderer.drawHand`: the
fight's hand shapes, paint and blue shell, at 0.88 of its size; `client/LaMano` maps Road.Hand's grip/flick/thumb onto it). The cues
were inaudible in game: played where they happen with vanilla's falloff (16 blocks x volume) while the camera stood a hill away; in
Act II they are film sound (`OfrendaScript.heard`: never further than `FILM` 3.5 blocks from the camera, toward their source; the
animatic mixes them the same), the engine beds flat, Act I's engine loop handed over at ROAD (it droned at 0.8 under all of Act II).
His seat clips froze on their last key for seconds: each held one runs on to `ALIVE_LEN` 12 s with a living idle round its last
pose (`GB.live_on`), the groove and the sing-along rebuilt big and on the beat (bounce, squash, sway, arms over his head); his
wings' feathers hidden too (GeckoLib drew `wing_*2..4` under a wing at scale 0). The pig's legs stepped per frame (three times too
fast) and now per tick, its head snuffles and trembles; the animatic's pig walks (`finale_mobs.pig(swing)`). Every Act II take
creeps in 6% and breathes (Cam.handheld 0.035).

**Fixes after the run (2026-12-18).** Every actor now and then froze in its rest pose: GeckoLib's controller stopped on a clip change
and never restarted (the same clip asked for again is "already playing"); a stopped controller is now reset. His size: the van was 1.3
in Act II only, so he looked smaller than in Act I, and at Act I's size he went through its roof; now one van at his size in both
acts (Act I's door marks and two cameras refit), and the pig's ghost in the passenger seat, drawn before the see-through van (it was drawn after, and the
van's depth hid it). The handheld drift on every Act II take is gone; the stall's shudder and the pig's road bumps are slower and
smaller (the cameras ride and aim at them).

**Still to do:** his ghost tipped with the van on the hill (his pose has no pitch yet), the venue's stage door and basement window,
then a run in game.

## 7. Act III: The line (agreed 2026-12-18; script revised 2026-12-18, second pass)

The user, 2026-12-18, after four drafts: *"the plot here is that Papon is late to the finale, he is a super important character, he IS
the FINAL boss so he thinks he can get in but the mutants dont let him, so he has an ego and then has to get set to the back of the line,
and then a mariachi member gets noted that Papon is in line so he opens the front door and is like 'JEFE??? Get in here', and then papon
gets in and smirks at the mutants like 'see I told you'. This is the main plot."* Build up before each turn; not crammed. **No bosses in
the line: they are all inside already, because he is late. No characters from the Papon mod's early days** (the truck regulars: their
time has passed). The line is the pack's mobs, and every mob joke does a job in the plot: it shows the bouncers cannot be beaten, takes
his way in, or punctures his ego. Rejected: Helvar at the rope, Ignis in line (he is inside), jokes that play out alone.

**Second pass (the user, 2026-12-18, after seeing it in game: "his lines make no sense", "why does he say I can't see the stage, there is
no stage", "the Mutant Zombie doesn't walk, it floats", "the mariachi has the default animation", "the seagull isn't animated", "Old
Creeper is just stupid... it just stands in place", "cheesy", the song "always on loop").** Rules from it:
- **Only Papon and the trumpeter speak.** Mobs never talk: they make their own sounds and do what their own animations do (walk, roar,
  slam, hop, flap). No mob is given a name card.
- **Every line answers what is in front of him**, nothing that is not there (no stage out here).
- **Nobody stands still while something happens to them**: walkers walk with their legs, fliers flap, the band member moves like the band.
- ~~The band plays once~~ **No music** (third pass): Papon is not the finale, he is going TO it: the finale is the four players' concert
  (he must be there: without the final boss it would not be the finale). Inside is only the crowd waiting.
- Cut: the Old Creeper and its lines, the carpet of spiders and kobolds ("Permiso"), "In LINE", "I can't see the stage", the swoop over
  the line to the gull.

**Third pass (the user, 2026-12-18: "the skyvern is really bad and it gets exploded into a huge star", "stop with the music", "make the
scene shorter... cut some things out like the skyvern or the creeper getting onto Papon").** Cut the Skyvern beat and the Nehemoth
stepping out to roar at him ("Yes, yes. Very scary."): the Nehemoth only stands in line and watches him. No music. Pauses tightened.

| # | Beat | Line |
|---|---|---|
| | **Arrival** | |
| 1 | Wide: the van coasts into the lot, coughing, and dies beside the Skyline. The crowd inside; a line of the pack's mobs from the doors round the corner. | |
| 2 | He gets out and sees the Skyline: the four's now, polished, its underglow on. Looks back at his dusty van. Pats its roof. | PAPON: *"Hm. It looks good on them."* |
| 3 | A cheer inside. He turns to the venue. Straightens up, chin high, and floats past the line toward the doors without a glance at it. Heads turn as he passes. | PAPON: *"Excuse me. Pardon. Final boss, coming through."* |
| | **The rope** | |
| 5 | He arrives at the rope: the doors, two Mutant Zombie bouncers. | |
| 6 | He takes the FINALE ticket out and holds it up to them. A seagull (Alex's Mobs: they steal what you hold) swoops down, snatches it, and flaps up onto the marquee. | PAPON: *"...No. No, no, no..."* |
| 7 | He turns back to the bouncers, a hand on his chest. They look at each other, then down at him: a little see-through potato with no ticket. Both turn their heads to the back of the line. | PAPON: *"Gentlemen. Papon. The FINAL boss."* |
| 8 | Nothing. | PAPON: *"I am the FINAL. BOSS. Without me, there IS no finale!"* |
| 9 | Still nothing. | PAPON: *"Do you know who I AM?!"* |
| 10 | The east bouncer picks him up and walks him down the line (walking, him dangling from its fist), arms folded, dignified. The line watches him go by; the Nehemoth turns its head after him. | |
| | **The back** | |
| 11 | Set down at the very back, behind a huge Slime. Arms crossed. | PAPON: **NEW** *"Fine. I will WAIT."* |
| 12 | Two seconds. He leans to slip past it on the left: it hops left, into his way. Right: it hops right. He pokes it. It splits in four, and the four hop into line ahead of him. | PAPON: *"...Perfecto."* |
| | **Rescue** | |
| 13 | Inside, the crowd cheers. A door opens and the trumpeter steps out for air, mopping his brow, trumpet in hand. He looks down the line... and back again: the boss, at the very back. | |
| 14 | He waves him in with both arms. | TRUMPETER: *"¿JEFE?! What are you doing out there? Get in here!"* |
| 15 | Papon brightens. He floats back up the line, slowly, chin up, past the four slimes and the Nehemoth. At the rope he stops and gives the seagull on the marquee a look. | |
| 16 | Between the bouncers he looks up at each of them. | PAPON: *"See? I told you."* |
| 17 | He goes in, an arm round the trumpeter; a roar inside as the doors swing shut. The bouncers look at each other. | |

**Who moves how.** Bouncers: idle, a real walk (legs by their speed: the carry walks, it never glides; he hangs from its fist, not held
in the throw pose, which locks its legs). Nehemoth: in line, its head follows him. Seagull: flaps on the way down and up, lands, pecks at the ticket. Slimes: hop (squish) into his way and into line. Trumpeter: walks
out, mops his brow, double take, waves both arms, walks in (new band clips in `gen_band_anims.py`, standing ones: never the floor
startle). The line: idle, heads turning as he passes. Him: his own clips for each beat.

**Casting.** The mobs are client-only actors made from their own entity types by id (`EntityType.byString`), drawn by their own
renderers, never spawned: no compile dependency. A mod missing from the pack is replaced by a vanilla stand-in (spider, silverfish,
ravager, phantom, parrot, zombie), never a hole in the scene. The line's crowd is the pack's common mobs, each from its mod if loaded.
Voices: Papon's lines in `gen_boss_voice` (`finale_*`), the trumpeter's in `gen_band_voice` (`finale_jefe`); everyone else makes only
their own sounds.

**Built (2026-12-18, second pass: simulator PASS, voiced).** Blocking `finale/Rope` (cast `Rope.CAST`: who, id, vanilla stand-in, body
for the simulator, `act(t)`; props `Rope.props`: stanchions, rope, the doors), times in `Ofrenda` (OUT … SHUT; Act III's walk is
`STROLL_T` and the number's end `CLAPS`: Act I has its own `WALK_T`, `APPLAUSE`), his clips `gen_finale_anims.py` ACT3 (`g_crossed`,
`g_sidle` new), moods `OfrendaFace` (`sulky` new), 29 takes `OfrendaCamera.actThree`, cues `Ofrenda.actThree`. The number plays once
through the walls (`Ofrenda.number`: the song's segments back to back so its ending lands on `CLAPS`, low, under his lines), then the
intro as he goes in; never a loop. In game `finale/client/LineCast`: each mob a client copy of the pack's own by id; legs from its speed
(`walkAnimation`), the Mutant Zombies walking (no animation, or their legs lock), the seagull's wings
(`flyProgress/flapAmount`) and peck, the slime's squish; the trumpeter's clips `fin_mop/fin_double/fin_wave` (`BandState` FIN_*,
appended) and his lip sync (`TacoNpc.actorSpeech`). A mob whose act fails logs `[finale] <id> cannot act` once; each cast member logs its
id and size. The trumpeter's line is `Ofrenda.SAID` (voice `voice.band.finale_jefe` at his pitch, subtitle `speech.papon.band.*`). His
voice is a placeholder cloned from the band's built lines (`gen_singer_voice.REFS_FROM_LINES`: the singer's reference is not on the Mac):
re-clone it from a real reference. The pack's mobs load in the dev run (`./gradlew packLibs` copies them from the pack into `libs/`).
`-Pautoshot=finale:5140` starts the scene at the coast.

**The simulator's tools.** `tools/finale_sim.sh [--take NAME | --from T --to T]` (a stretch re-simulates only its chunks of
`build/finale/act1_frames_<k>.json`); `finale_animatic.py --take NAME`, `--frame T`, `--strip a,b`; `--cam "EYE>TARGET[@FOV]"` tries a
camera (marks: ghost, van, skyline, rope:NAME, x,y,z, +dx,dy,dz) and prints the Java `Cam.look` line; `--clip g_name --poses N` his
clip from three sides. Shared look constants (ghost alpha, van tint, voice volumes) in `finale/FinaleLook`, exported to the animatic.

## 8. The story of Acts IV to VII (written 2026-12-20)

**Decided with the user (2026-12-20):** *The Impression That I Get* (The Mighty Mighty Bosstones) is the last song the band plays and
the only song of the night; "Para Siempre" is cut. **The four speak a few lines** (in their GroidVoice voices: melvin0czyk a SpongeBob
voice pitched way up with a Chinese accent, blindhustler Vegeta, mysteriousmex21 the Nicole voice pitched way down, Zerobarbecue117 the
plain Adam voice; six lines in all, below), otherwise they play. **The blackout is the has-beens'** (the Cave Dweller and the Man from
the Fog, removed from the pack, with Nehemoth from Act III's line). **It ends at dawn**, then the cards.

**The spine.** He arrives believing he IS the finale (*"Without me, there IS no finale!"*, Act III). The truth: the finale is the four's
concert, and every boss in the room came for *them*. What he wants is to be the star; what he needs is to let go, which is what his last
words already did (*"The throne is yours now, champion. Take care of them... and keep it warm."*, `p4_death`). Each beat follows from the
one before by *but* or *therefore* (Parker and Stone's rule), never *and then*:

> He walks in to the party of the century, **but** the cheer is for a mic stand. **Therefore** he works the room like the host, table by
> table, **but** everyone already has someone (the old enemies are arm wrestling, dancing, making up). **Therefore** he tries the bar and
> the girls, **but** they leave with the Paladin. **But** Ignis, the old enemy, buys him a drink a ghost can hold, and the beef is set
> aside. **Therefore**, with a friend at the bar, he hears frightened voices backstage: the four, frozen at the curtain by a room of
> everything they ever killed. **Therefore** the showman gives them his stage. **But** at the drop the power dies (the has-beens, sure
> they'll finally scare someone). **Therefore** he keeps the room alive in the dark without a mic, and melvin goes down alone. **But**
> nobody is scared of the has-beens, least of all the man who made them. **Therefore** they come back in as the show. **But** the sun
> comes up, and the dead go home. **Therefore** he says goodbye, as himself.

**The show is the five-point finale:** gather the team (backstage), carry out the plan (the song's first half), the surprise in the high
tower (the blackout), dig deep down (no mic, no power, the room knocking on wood; the weakest of the four goes into the dark alone), the
new plan carried out (the has-beens as the pyro, the last chorus, every payoff).

**Rules for these acts**, the ones learned on Acts I to III: one gag at a time, played straight first, a silent beat before the
punchline; every joke does a job; only what is in front of a character is talked about; nobody stands still while something happens to
them; mobs make their own sounds and never talk; bosses speak only in their own voices and rarely (the bible's *rarity makes weight*);
ordinary Papons never speak (the girl Papons included). The sincere beats (backstage, dawn) play straight, and the laugh after them comes
from who he is, never from a gag laid on top.

**The song, measured** (the user's file `tools/src/song/impression.mp3`, 3:14, 92 bpm; demucs vocals + loudness, check by ear):

| Time | Section |
|---|---|
| 0:00 | Intro, horns |
| 0:21 | Verse 1 |
| 0:36 | Pre-chorus |
| 0:47 | **Chorus 1** (the knock on wood) |
| 0:59 | Horn break |
| 1:09 | Verse 2 |
| 1:24 | Pre-chorus |
| 1:35 | **Chorus 2** |
| 1:47 | Horn peak: the loudest moment of the song |
| **1:55** | **The drop**: the band falls to a third, the voice nearly alone. **The blackout lands here**: for half a second the room thinks it's the song. |
| 2:04 | The build back |
| 2:27 | Horns, no voice: the band's biggest stretch |
| 2:47 | **Last chorus**, the band thinning under the singing |
| 3:06 | Outro, last hit |

No lyrics are quoted on screen or in this doc. The song's subject (a man who has been lucky, has never had to face the worst, and
wonders how he would) is sung tonight to a room of the dead, every one of them killed by the band. Nobody comments on it.

## 9. Act IV: The party

Rewritten 2026-12-20 (the user: *"a final mashup between all of the characters and they interact with each other in a goofy and
non serious way, like Helvar and all the bosses just having a good time"*, *"like a cheesy ending to a movie"*). Every boss the four
ever killed, under one roof, the old wars set aside for one night. Everyone stays who they are (Helvar is still a clerk, Paimon still
guards a door, Azazel still wants every gem): the joke is them doing it **at a party**. Each table is one gag, he floats through every
one of them as the host nobody invited, and the act ends on the one beef that matters, Ignis's, set aside at the bar.

**The room** (the venue's inside): the bar along the front wall (a window behind it onto the line outside), the stage at the far end
with the band's jewelled instruments on stands, a dance floor before it, tables and booths round it, a buffet, a punch bowl, a photo
booth, a big fireplace on the west wall, Zero's chests stacked to the ceiling down both walls, a *BAND ONLY* door beside the stage.
Lines from Groid World's bosses are their own recorded ones (↺ `groid:<speaker>.<key>`, `GroidWorld/tools/gen_voice.py`; most of their
fight lines turn out to be party lines), new ones cloned there in their voices. Expanded 2026-12-20 (the user: *"more more more"*, and
the Ender Dragon cut). About 4 minutes.

**Running through the whole act** (one more beat each time we pass them; never the subject of a shot until their last one):
- **Sirok the Sandworm** comes up through the dance floor, looks round, sinks again. Then up in the middle of the conga, everyone
  stepping over it without breaking step. The third time it swallows the Corpse Warlock's chicken (below) and sinks, satisfied.
- **The chicken**: the Corpse Warlock raises the roast chicken off the buffet; it runs for its life through the background of every
  shot after, until Sirok.
- **Orion's conga line** grows every time we see it: his old knights, then the Corrupted Champion, the kobolds, the Mutant Zombie
  bouncers, the lady Papons at the end.

### A. The door

| # | Beat | Line |
|---|---|---|
| 1 | Straight on from Act III: inside the doors, the party of the century roaring. He spreads his arms to it. | PAPON: **NEW** take of *"Listen to them. They LOVE me."* (his fight line's words, recorded fresh in his finale voice) |
| 2 | Reverse: every back is to him. On the empty stage a Papon roadie has just set down the mic stand, and the room is cheering *that*. It takes a little bow. The trumpeter pats Papon's shoulder and jogs off backstage. | |
| 3 | **The wide**, no words, the whole party at once before we go table by table: the Twilight table (*RESERVED: TWILIGHT FOREST*) where somebody hands the Hydra three straws; the Ancient Demon Lord up to his waist in Zero's chests, digging for his coat (rotten flesh, cobblestone, saplings, one cake); the fear ladder at the bar (two skeletons shaking because the Mutant Skeleton sat behind them, which shakes because the Mutant Wither Skeleton sat behind it, which pats all three and slides them drinks); the Leviathan asleep across three booths; Sirok's first look round. | |

### B. He works the room

| # | Beat | Line |
|---|---|---|
| 4 | **The arm wrestle.** A small table, a ring of the dead round it, coins down: the **Hadean Enforcer** against **Helvar**, nine nights at the gate settled at last. Azazel puts his money on the Enforcer (he pulled Helvar's strings for ages; he knows). Papon slaps a coin down too. | PAPON: **NEW** *"Ten on the big one!"* |
| 5 | Before they start, the Enforcer looks across the room to Ignis at the bar. | ENFORCER: ↺ `groid:hadean.wake_king` ♪ *"My king. Is it time?"* |
| 6 | Ignis, not even turning round, raises one finger. The Enforcer slams Helvar's arm through the table. Splinters, a roar from the ring. Helvar, flat on the wreck, takes out his ledger and writes it down. The Enforcer raises his tankard to him: no hard feelings. | HELVAR: ↺ `groid:helvar.entered` ♪ *"...Entered."* / ENFORCER: ↺ `groid:hadean.wake_fire` ♪ *"Hope you can be reborn in fire."* (a toast) |
| 7 | **The quiet corner.** The Leviathan asleep across three booths, a bubble of snore rising and popping. **Scylla** sits by its head with a cup of tea. The arm wrestle's roar carries over: the Leviathan's eye opens. Scylla turns to the whole room. | SCYLLA: ↺ `groid:scylla.wake_paid` ♪ *"It sleeps because I paid. Do not make me pay again."* |
| 8 | The whole party goes quiet at once and finishes its sentences in whispers. The Warden, at the next table in earmuffs, gives her a thumbs up. Papon tiptoes past, which he cannot do; he floats on tiptoe anyway. | |
| 9 | **The buffet.** The **Corpse Warlock** reading two books at once (one in each hand, as in his lair), raising the roast chicken off the platter by accident. It sits up, looks at him, and runs. | |
| 10 | Beside the buffet, the **Netherite Monstrosity** lies still as a lot of imps roast skewers on its glowing back. It shifts in its sleep; every imp jumps. Papon takes a skewer, sniffs it, pretends to eat it (it goes through), gives a thumbs up to the imps anyway. | |
| 11 | **The punch bowl.** **Paimon** guards it the way he guards Azazel's door: arms folded, immovable. A kobold reaches for a cup; another; a third. | PAIMON: ↺ `groid:paimon.s_none` ♪ *"None pass. Not while one grain of me remains!"* |
| 12 | Behind him the Snow Queen pops a bottle of something fizzy. The cork hits Paimon square in the back of the head and he bursts into gem dust all over the floor (as he does when broken). The kobolds scatter with every cup. | PAIMON: ↺ `groid:paimon.a_crack` ♪ *"The dust... it will not hold! I am coming... apart!"* (as he goes) |
| 13 | **Azazel**, in the next booth, looks down at the dust round his feet, then up at the jewelled instruments on the stage. Paimon pulls himself back together behind him, a kobold still stuck in his chest. | AZAZEL: **NEW** *"Every stone in this room is mine. When the music ends, I take them back."* |
| 14 | **The limbo.** A broom across two Mutant Zombies' fists. The line goes under, bending back: Orion's knights, the lady Papons, the Lich (his crown knocked off). Azazel stands at the side, arms folded, refusing. | AZAZEL: ↺ `groid:azazel.not_kneel` ♪ *"They kneel. You stand."* (to Helvar, also standing; the two of them the only ones too proud) |
| 15 | The broom goes lower, to the floor. Nobody can. Then Papon floats up, considers it, lies flat in the air and drifts under at ankle height: he has no legs. The room erupts. He takes a bow. **The only thing he wins all night.** | |
| 16 | **The photo booth.** The **Harbinger** is the camera: everyone squeezes into frame in front of its red eye (the Lich, two kobolds, the Mutant Wither Skeleton holding the two little skeletons up). | HARBINGER: ↺ `groid:harbinger.scan` ♪ *"Scanning."* |
| 17 | Flash. Papon slides into the corner of the frame just in time, mid pose. The strip of photos comes out: four frames of him photobombing, the last one just his grin. (The Harbinger takes the group photo at the end of Act VI, the same way.) | |
| 18 | **Hide and seek.** The **Obliterator**, face to the wall, counting. Kobolds scatter, every one of them under the Twilight table (this is why they are there). It turns round slowly. | OBLITERATOR: ↺ `groid:obliterator.free_see` ♪ *"I see all."* |
| 19 | It looks straight at the table. The kobolds hold very still. It walks right past. | OBLITERATOR: ↺ `groid:obliterator.free_mark` ♪ *"Marked. You will be found."* (it will not; Act VII's card) |
| 20 | **The fireplace.** **Maledictus**, hunched at the hearth, warming his hands. Helvar walks past behind him with his ledger. | MALEDICTUS: ↺ `groid:maledictus.mal_cold` ♪ *"So many winters... so cold."* |
| 21 | He sees who it is. | MALEDICTUS: ↺ `groid:maledictus.mal_helvar` ♪ *"Helvar!"* |
| 22 | Helvar stops. Looks at him. Takes off his own cloak and drops it round Maledictus's shoulders, and walks on writing something down. Maledictus, stunned, pulls it tight. Then the Snow Queen sits down beside him with her drink, and he gets up and moves to the other side of the fire. | |
| 23 | **The dance floor.** **Orion**, the Possessed Paladin, out of Helvar's book for good, dancing like nobody is watching, wings out, at the head of the conga. Papon claps along, delighted; Orion spins past him. Sirok comes up under the conga and everyone steps over it. | ORION: ↺ `groid:paladin.f_free` ♪ *"..Am Free.."* |

### C. The bar

| # | Beat | Line |
|---|---|---|
| 24 | Papon slides onto a stool, chin up, a snap of the fingers. Helvar sits at the end of the bar with the ledger open: he keeps the tab. | PAPON: **NEW** *"Something STRONG."* |
| 25 | Behind the bar the bartender Papon scoops ice out of **Skor the Yeti**'s fur (it sits in the corner as the ice machine, unbothered), and a tentacle of **Nerakyss the Kraken** comes up out of the sink and hands over a bottle: the bar's busboy. | |
| 26 | The bartender slides him a **yellow** Jarrito. His eye twitches (yellow makes him angry: he smashes them). He slaps it off the bar: his hand goes through. Again: through. He leans in nose to nose and *blows*, as he blew out the candle in Act I. It tips and smashes. He sits back, satisfied. At the end of the bar, the pen moves. | HELVAR: ↺ ♪ *"...Entered."* (the bottle, on Papon's tab) |
| 27 | **The muchachas.** Two lady Papons on the next stools, marigolds in their hair. He slides over, elbow on the bar, and offers his hand. | PAPON: **NEW** *"Hola, muchachas. Ten thousand years on a throne... and tonight, I am FREE. Which one of you wants to DANCE?"* |
| 28 | They look at each other. At him. One gives his hand a sympathetic pat (it goes through). Then the conga comes past and Orion holds out an arm to each of them, and off they go with him, to the end of the line. | |
| 29 | He watches them go. In the background, Sirok comes up and swallows the running chicken in one bite and sinks. Slowly Papon folds onto the bar, chin on his arms, see-through and very small. | PAPON: **NEW** *"I kept the world warm for ten thousand years... and I cannot get ONE dance."* |
| 30 | **Ignis.** The stool beside him creaks. A huge hand claps him on the back, and doesn't go through (the dead can touch the dead). Ignis, the old enemy, holds up two fingers to the bartender. | |
| 31 | Two drinks. Papon reaches for his: through it. Ignis wraps it in a curl of his blue soul fire and pushes it back: now a ghost can hold it. Papon lifts it, amazed, and looks at him. | IGNIS: **NEW** *"You haven't changed, have you?"* |
| 32 | A grin, the old one. | PAPON: **NEW** *"Ten thousand years, amigo. Why start now?"* |
| 33 | A beat, the two of them looking at their drinks. Then, quieter, the beef set aside (in the fight he called him *"nothing notable"*: `p4_ignis`): | PAPON: **NEW** *"For the record... you were VERY notable."* |
| 34 | Ignis laughs, the big booming laugh, and they clink: a puff of blue fire off the glasses. The bar cheers, the Enforcer loudest. At the end of it, the pen moves. | HELVAR: ↺ ♪ *"...Entered."* (their round) |

### D. The way out

| # | Beat | Line |
|---|---|---|
| 35 | **The window** behind the bar, the line outside. Two faces at the glass: the **Cave Dweller** and the **Man from the Fog**, removed from the pack, not let in. The Cave Dweller presses its face to the glass and screams at the room. Nobody inside even turns. They look down the line to **Nehemoth**, still in it from Act III, and beckon: *nobody's scared of you any more either.* It steps out of the line to go with them. Only we see it. | |
| 36 | Across the room, the *BAND ONLY* door. Behind it, nervous voices. Papon and Ignis look at it, then at each other. The showman knows that sound. He pushes his glass along the bar to Ignis and goes. | PAPON: **NEW** *"Hold my drink."* |

### E. Where it stands (2026-12-21: built, simulator PASS, animatic sent; voices pending)

Built like Acts I-III: `finale/Room` (the room's cast, props and paths), `Ofrenda` ROOM..FADE_OUT, `OfrendaBlocking` G_CLIP (his Act IV
clips), `OfrendaCamera.actFour` (55 takes), `OfrendaFace`, the props `tools/finale_props/act4/` (+ a bar stool), clips
`gen_finale_anims.py` ACT4 (him) and MOURN4 (the Papons). Lines laid out from `Ofrenda.FALLBACK` until voiced: his 8 new
`finale_*` lines (`gen_boss_voice`), `cast_azazel_stones` and `cast_ignis_changed` (Groid World `gen_voice.py`, PADDED, copied to `voice/cast/`).
`tools/finale_sim.sh` PASS, the engine's critic PASS (0 failures); `python3.11 tools/finale_animatic.py --from 6720 --to 11600`.

Changed from the script above: the fear ladder sits at the foot of the stage (x -7); the limbo-goers are the knights and the Lich; he
claps in the middle of the conga ring and flies over the line; the order round the room is door, wrestle, photo, seek, fireplace,
buffet, limbo, conga, punch bowl and the Leviathan, bar, window, BAND ONLY. Not built: the jewelled instruments on stands, the BAND
ONLY door's nervous voices.

**Acting and camera (2026-12-21, the user: "very very flat and stiff ... don't read like a real cutscene", after BBS2 and
NarrativeCraft).** Every finale clip goes through `tools/acting.py` when it is generated (springs per bone chasing the keys, the weaker
arm two ticks behind, wind-ups before fast big moves, holds that drift; contact clips keep their arms in step: `gen_finale_anims.contact`).
At run time, from Act II on, `Acting.later` adds the engine's `Motion` (lean into a glide, rock back at a stop, bank, the body trailing
the face), `Talk` (head and chest with his lines, nods on the beats), `Chain` on his tail (turns and speed), breath and sway.
Act IV's camera: `live` (an operated shot: a few degrees of arc round the subject and a little push over each take, centred on its
middle), `Cam.settle` on follows, `Cam.shake` on the slam, the cork, the eruption, the flash and Ignis's clap, and `OfrendaCamera.grade`
(cold round him when the muchachas leave, warm from "You haven't changed" to the clink).

## 10. Act V: Backstage

| # | Beat | Line |
|---|---|---|
| 1 | The corridor, Zero's chests on both walls. At the curtain, the **four**, instruments on, not moving. The mariachi band behind them with their trumpets, waiting. | |
| 2 | They peek through the gap, four faces one above the other. **Their eyes:** the front row is the Mutant Wither Skeleton, looking straight at the curtain. The Leviathan asleep across three booths. Helvar at the end of the bar, pen ready. The Hadean Enforcer cracking his knuckles. The **Cloud Golem** at the bar: a flash of the first weeks of the pack, washed out (four players in leather with stone swords, four deaths in four seconds). Everything they ever killed, looking back. | |
| 3 | The curtain falls shut. Nobody moves. | MEX: **NEW** *"You go first."* / BLINDHUSTLER: **NEW** *"YOU go first."* |
| 4 | Papon floats in, arms wide. | PAPON: **NEW** *"Amigos!"* |
| 5 | They look at him: the final boss, the thing that took them months. A little see-through potato, about waist high. | MEX: **NEW** *"...We fought THAT?"* |
| 6 | He doesn't hear it. He looks through the curtain and back at their faces, and he knows the look: a performer's at the door. It costs him to say it. | PAPON: **NEW** *"Listen to them. Every one of them came back tonight. Not for me..."* (beat) *"...for YOU."* |
| 7 | Quiet, to the four. | PAPON: **NEW** *"I kept that throne warm for ten thousand years, so somebody could sit in it."* (beat) *"It's warm."* |
| 8 | Then the showman again, all of him. | PAPON: ↺ `boss2.go` ♪ *"What are you WAITING for?! GO!!!"* |
| 9 | The singer looks to Papon for the nod, out of habit: *jefe*. Papon shakes his head and points at the four. The singer understands. | SINGER: ↺ `band.p4_listo` ♪ *"...Sí, jefe. One last song."* (he said it in phase four; this time it is.) |

## 11. Act VI: The show

**Who plays what** (default, to confirm): melvin0czyk vocals and rhythm guitar, blindhustler lead guitar, Zerobarbecue117 bass,
mysteriousmex21 drums (the drums need no power: the blackout needs that). Papon's mariachi band is the horn section: the trumpets take
the song's horn lines.

| Time | Beat | Line |
|---|---|---|
| — | Black stage. The singer steps to the mic. | SINGER: ↺ `band.count` ♪ *"¡Un, dos, tres, cuatro!"* |
| 0:00 | The curtain opens on the horns: the lights come up in a wave across the room. Zero's aura comes on, made of every Skyvern he killed: in the rafters every Skyvern shuffles to the far end of the beam. The front row (every one of them once shredded by a Tempest) sees the Tempests on Zero's and mex's backs and takes one big step back. | |
| 0:21 | Verse 1. Cutaways: Azazel watching the gems; Helvar's pen; Papon in the wings, alone, mouthing every word. He knows it. | |
| 0:47 | Chorus 1. On the knock-on-wood line the whole room knocks on the nearest wood on the beat: the bar, the tables, the Lich's walking stick. Papon knocks on the wing's wooden post: through it. | |
| 0:59 | Horn break: the trumpets' moment. The fear ladder's three skeletons dancing in a row. | |
| 1:09 | Verse 2. **The basement**: the has-beens and Nehemoth climb in through mex's window into his little house built into the basement (a doormat, a flowerpot: Nehemoth knocks it over). In the kitchen, on the wall: the building's power, one big lever. They look at each other. | |
| 1:24 | Azazel's foot is going. Paimon looks at it. | AZAZEL: **NEW** *"...The gems. They resonate."* |
| 1:35 | Chorus 2. The floor. Papon can't stand it any more: he floats on behind the four, takes the singer's spare mic and sings backing, a step behind them, by choice. | PAPON: ↺ `boss2.p3_charm2` ♪ *"Every star needs a little background dancer."* (spoken as he takes his place) |
| 1:47 | The horn peak, the loudest the song gets... | |
| **1:55** | **...and Nehemoth pulls the lever.** | |

**The blackout** (the track stopped at 1:55, about 35 s of our own sound):

| # | Beat | Line |
|---|---|---|
| 1 | Black. The amps die mid-chord. Silence. Then up the basement stairs: the Cave Dweller's scream, fog pouring out, Nehemoth's roar; the three at the top, lit from below, waiting for the panic. | |
| 2 | Nobody panics. One long, tired groan from the whole room. | DEMON LORD: **NEW** *"Not these two AGAIN."* |
| 3 | The only lights on stage are the four's wisps. mex sends his to melvin. | MEX: **NEW** *"Go with him, buddy."* |
| 4 | melvin takes his guitar off and follows the cable down the stairs by the wisp's light: the weakest of the four, alone. | |
| 5 | The room is going: people drifting to the bar. Papon, no mic, the loudest voice in the pack, floats to the edge of the stage. | PAPON: ↺ `boss2.p3_charm0` ♪ *"LOUDER! I cannot hear my FANS!"* (theirs, not his) |
| 6 | He knocks on the stage to start the beat: through it. So he claps it, over his head. mex picks it up on the drums (no power needed); the trumpets come in on the horn line (no power needed); and then the room knocks on wood with them, everyone, in the dark. Helvar too, on his ledger's wooden cover. The song keeps going without a single amp. | |
| 7 | **The basement**: melvin in mex's kitchen with the three. They give him everything: the scream an inch from his face, the fog, the roar. He waits until they're done. | MELVIN: **NEW** *"I know. I made you scary."* / beat / **NEW** *"Then you got annoying."* / beat / **NEW** *"...You want back in?"* |
| 8 | He holds out three FINALE tickets. The Cave Dweller's lip trembles. The Man from the Fog throws the lever back. | |

**The track resumes at 1:55:**

| Time | Beat | Line |
|---|---|---|
| 1:55 | The breakdown: the lights come back one bank at a time, up the room toward the stage. The amps hum. | |
| 2:04 | The build. melvin runs up the stairs, the three behind him; Papon steps back into his place behind the four. | |
| 2:27 | The horns, the biggest stretch: everything at once. Fog rolls across the stage (the Man from the Fog), fire up both sides (Nehemoth), and the Cave Dweller screams exactly on the beat. The room cheers them: the first time anyone has. | |
| 2:47 | **The last chorus: every payoff.** The two girl Papons cross the floor. One taps Papon on the shoulder; the other holds her hand out to Ignis, who looks at Papon. | PAPON: **NEW** *"Go, go, GO!"* |
| | They dance, the four of them, badly; his partner dances with him without touching, like a mirror. | |
| | Azazel walks to the stage, opens his hand over the tip jar, and a gem drops in. | AZAZEL: **NEW** *"...Keep them."* |
| | Helvar looks at the stage, writes something under the night's tab (the song's title), and closes the book. | HELVAR: ↺ `helvar.entered` ♪ *"...Entered."* |
| | The Mutant Wither Skeleton lifts the two little skeletons onto its shoulders. The kobolds come out from under the table. | |
| 3:06 | The last hit: everyone jumps, and the Harbinger, at the front of the stage: ↺ `groid:harbinger.scan` ♪ *"Scanning."* The lights blow white (its flash)... | |

## 12. Act VII: Dawn

A cut from the white to the first grey of morning. The dead go home at dawn (Día de los Muertos: an ofrenda calls them for one night).

| # | Beat | Line |
|---|---|---|
| 1 | The room after: chairs up on the tables, the stage lights ticking as they cool, grey light at the windows. The guests leave by the front doors into the dawn, and each is gone as they cross into the light. The mariachi band asleep on their instrument cases; Gordo asleep in his chair (they slept on stage the day he arrived in the coliseum). | |
| 2 | Ignis, the last boss out, stops in the doorway. | IGNIS: **NEW** *"Did they show you a good time?"* |
| 3 | Papon, at the edge of the stage. A smile. | PAPON: **NEW** *"...Very notable."* |
| 4 | Ignis laughs, the big laugh from the bar, and walks out into the light. | |
| 5 | The four packing up. The sun comes through the doors and across the floor and reaches the stage; where it touches him, his edges start to go. They see it. Nobody says anything for a moment. | |
| 6 | He looks at the empty room: every one of them had the night of their lives. To the four, quietly, the thing his last words asked of them. | PAPON: **NEW** *"You took care of them."* |
| 7 | A beat. Then the showman: shoulders back, a brush of his shoulder, a wink. Día de los Muertos comes every year (↺ `p4_charm0`: *"Every year they leave me flowers."*). | PAPON: **NEW** *"...Same time next year?"* |
| 8 | He bows, the great bow from Act I, and the light takes him in the middle of it. | |
| 9 | From the rafters, the FINALE ticket comes down like a leaf, as it did onto his ofrenda, through the light where he stood, and lands on the stage. | |
| 10 | Black. | |
| 11 | **The group photo.** The white of the last hit in Act VI was the Harbinger's flash (the photo booth, Act IV): the picture develops out of the black like a Polaroid, everyone in the room in it (the four in front, Papon behind them mid bow, Ignis's arm round him, Helvar writing, Paimon half dust, the kobolds peeking out under the table). It is pinned to the truck's ofrenda next to his portrait from Act I. | |

**The cards.** 80s style: each a freeze frame from the night of one character with a white caption under it, a beat each, no sound.

| Freeze frame | Card |
|---|---|
| Zerobarbecue117 at the chests | *Still has not built a base. Bought more chests.* |
| blindhustler | *Is still looking for a better sword. It is in Zero's chests.* |
| mysteriousmex21 and his wisp | *Still lives in the basement. Fixed the window.* |
| melvin0czyk | *Is making another modpack. The Cave Dweller is in it.* |
| Papon, mid bow | *Got his dance. Will be late next year too.* |
| Ignis | *Still holding Papon's drink.* |
| Helvar | *Has still not closed the tab.* |
| The Hadean Enforcer and Helvar | *Rematch every year. Helvar has not won.* |
| Orion | *Teaches salsa. The lady Papons are regulars.* |
| The Harbinger | *Takes every photo now. Papon is in all of them.* |
| The Obliterator | *Has not found the kobolds.* |
| Scylla and the Leviathan | *It slept through the whole thing.* |
| Sirok | *Ate the chicken.* |
| The Corpse Warlock | *Has been asked to stay away from the buffet.* |
| Paimon | *Still finding kobolds in himself.* |
| Maledictus | *Warm.* |
| Azazel | *Denies everything.* |
| The Cave Dweller and the Man from the Fog | *Back in the pack. Still annoying.* |
| Nehemoth | *Not scary. Excellent at pyro.* |
| The Mutant Zombie bouncers | *Still on the door. Still cannot read a ticket.* |
| The kobolds | *Still under the table. Still winning.* |

**The last line.** Black. A chat line types itself at the bottom of the screen, `<melvin0czyk> thank you for playing. it's been a
blast.`, and GroidVoice reads it in his voice, the way it read every message on the server.

## 13. Lines and casting for Acts IV to VII

**New lines** (rewritten 2026-12-20 for the party). Papon (`gen_boss_voice` `finale_*`): *"Listen to them. They LOVE me."* (a fresh
take of the fight line), *"Ten on the big one!"*, *"Something STRONG."*, *"Hola, muchachas..."*, *"I kept the world warm..."*, *"Ten
thousand years, amigo. Why start now?"*, *"For the record... you were VERY notable."*, *"Hold my drink."*, *"Amigos!"*, *"Listen to them.
Every one of them came back tonight..."*, *"I kept that throne warm..."* / *"It's warm."*, *"Go, go, GO!"*, *"...Very notable."*, *"You
took care of them."*, *"...Same time next year?"* (17). The four (GroidVoice, rendered once and shipped): mex *"You go first."*,
*"...We fought THAT?"*, *"Go with him, buddy."*; blindhustler *"YOU go first."*; melvin the three in the basement (7 lines in all).
Groid World's voices (`GroidWorld/tools/gen_voice.py`, cloned in their own voices, shipped in Papon as `voice.cast.*`): Ignis *"You
haven't changed, have you?"*, *"Did they show you a good time?"*; Azazel *"Every stone in
this room is mine..."*, *"...The gems. They resonate."*, *"...Keep them."*; the Ancient Demon Lord *"Not these two AGAIN."*.
**Existing, voiced:** `boss2.go`, `boss2.p3_charm0`, `boss2.p3_charm2`, `band.p4_listo`, `band.count`; Groid World's `helvar.entered`,
`hadean.wake_king`, `hadean.wake_fire`, `paladin.f_free`, `maledictus.mal_cold`, `maledictus.mal_helvar`, `scylla.wake_paid`,
`paimon.s_none`, `paimon.a_crack`, `azazel.not_kneel`, `harbinger.scan`, `obliterator.free_see`, `obliterator.free_mark` (copied into Papon's sounds, so Papon never needs Groid World loaded).

**Cut from the 2026-12-14 draft** (for length, or one gag at a time): the football match, Helvar's army at the walls, the Lichblade and
the wisp that won't light, Zero's dirt block, Don Pollo and EDP445 (truck regulars), Gerbin at the bar, the tequila through his body,
the girl Papons' lines (ordinary Papons never speak), the Harbinger and Maledictus at the bar, the players who started (§15).

**To build** (none of it yet): the venue's interior (the room, the bar, the stage, the corridor, the basement with mex's house and the
lever), the girl Papons (new models), the Cave Dweller and the Man from the Fog (models and sounds from their old mods, or look-alikes:
they are not in the pack), the four (players' skins, instruments, wisps), a Papon roadie and bartender (the customer rig), the song through
`gen_song.py --song impression` for the beat map (the cuts, the knocking, the lights), split at 1:55.

## 15. Open questions (my default in brackets)

1. **The truck after the fight.** Today he comes back to life as the friendly vendor (`TacoVendorEntity.reform`, and the bible's §10
   says the same). That contradicts him staying dead. [Replace it: Gerbin opens the truck with the free menu, as in the stinger]
2. **The four's song.** Decided 2026-12-14, confirmed 2026-12-20: *The Impression That I Get* (`tools/src/song/impression.mp3`).
3. **Who plays what**, and who plays El Requinto? [melvin0czyk vocals, mysteriousmex21 El Requinto, blindhustler bass, Zerobarbecue117 drums]
4. **The bar's name.** [none] (The ticket says only FINALE: decided 2026-12-14.)
5. **His ghost's look.** Decided 2026-12-17: the Ascended wings, ghostly blue, no legs: he floats.
6. **Who watches.** [everyone on the server]
7. **The players who started** (the 2026-12-14 draft: the first weeks' players who didn't stay to the end, see-through at the back,
   nodding at the four). Cut for now; if wanted, their place is at dawn, in the doorway, before Ignis. Their names and skins.
8. **The girl Papons' look**, and whether his dance partner dancing "like a mirror" (no touching) reads.
9. **Releases:** the song and the four's GroidVoice lines in a public jar. Ship the finale only to the group?
