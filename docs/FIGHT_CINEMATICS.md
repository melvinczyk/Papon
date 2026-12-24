# The fight's cutscenes

Every cutscene between his window and the last song, filmed with the Cinematic Engine the way the finale (Acts I-IV) is: pure functions of
the state's clock, judged by the engine's simulator and critic before the game is ever opened. General directing rules:
`CinematicEngine/docs/DIRECTING.md`. This file is what is particular to him and to the fight.

## 1. Who he is

A **rudo**: the showman heel. Everything he does is for the back row. The joke is that he is played completely straight, so the films never wink.

| | On top | Underneath |
|---|---|---|
| The vendor | an honest small businessman | a fraud in a fake mustache, and he knows it is coming off |
| Phase one | loud, drunk, untouchable | vain: the hair is the wound. Every look at it costs him |
| Phase two | host, star, "everyone is here for ME" | needs them to love him; an empty band stand mortifies him |
| Phase three | "who do you think I AM?" | a singer who used to have hair and a guitar, and means the song |
| Phase four | calm, amused, ten thousand years old | lonely: he kept a throne warm and bought a truck to have somebody to cook for |

So: **bravado is the mask**. It gets smaller and quieter each act, until phase four, when he hardly raises his voice and is most dangerous.

## 2. His face (`client/fight/FightFace`, drawn by `client/BossFace`)

- One **thought** at a time, on the clock: `score("P2_TALK").at(6, "wry").at(...)`. Never one look a scene.
- The mask holds for most of a line. **One tell** lands on the word that touches the sore place, then it snaps back.
- Order: **eyes, then brows, then mouth**. Each channel has its own spring; a big line is taken in first (brows up, a breath).
- He blinks when the thought changes, not on a timer only. Held stares (`resolute`) hardly blink.
- Shapes are asymmetric: a smirk is one corner, a scowl one brow first.
- The gaze is somewhere: the lens, you, the band, up (salt, moon, throne), down (his hands). Straight ahead at nothing is a fault.
- Words are Rhubarb's lip shapes (`voice/boss2.json`); `FightFace` gives how hard they are said (`talk`, `lift`, `teeth`).
- The vendor uses the same face (`BossFace.vendor`; his rig has it from `gen_vendor.face_rig`).

## 3. Where: fixed marks (`boss/Marks`)

Nobody is filmed where the fight happened to leave them. A scene opens in its first cut or flash with him, you and the band **on marks measured
from the coliseum's middle (or the truck's window)**, and he walks from mark to mark on the clock. That is what lets the simulator see the scene
exactly as the game does, and why no camera is ever in a wall. A new move in a scene goes in `Marks`, never in the camera.

## 4. Filming him (`client/fight/{FightTakes,Lens}`)

Sizes are measured, not hoped for. For him the critic's fill is `2.46 / tall`:

| Size | `view(tall, ...)` | for |
|---|---|---|
| EXTREME | 0.45-0.70 | the tell; a threat said quietly. Once or twice a scene |
| CLOSE | 0.75-1.35 | lines |
| MEDIUM | 1.4-2.7 | what his hands do; lines with a gesture |
| FULL | 2.8-5.4 | transformations, walks |
| WIDE | 5.5+ | where we are; how small, or how big |

- Angle **+** = the camera is on his own right and he **faces screen right**; `view` puts him on the left third by itself. Keep one sign for a
  run of shots; change sides only through a head-on shot, a reaction or a wide.
- He is big: a FULL shot at 38 degrees is 13 blocks away. Near a wall or the stage, widen the lens (54-66) instead of backing up.
- Cameras facing him from the band's side stand on the stage: keep the tilt at -4..+3.
- A line is one shot, unless it is long and the cut goes to who is hearing it. Lines open on his face.
- Faces first; the band and the crowd are the reaction, never the filler. Never trail his back through a silent crowd; aura from the front.
- Shake is a jolt of 3-8 ticks on an impact, never a state. The pictures are 1.22 wider than asked for the black bars (`Lens.ROOM`).
- Details with no face in them are INSERTs without `show`.
- A night scene still needs faces: `.lit(k)` takes that much of the night off everything for one take (`NightLight.fill`; the sky stays black).
- `.clear(k)` takes that much of the fog off for the take (`NightLight.clear`): the mist is thick enough to hide the stands, so any shot *about* something in it needs it.
- `BossFace` also moves the rest of him: breath, weight from foot to foot, and arms on the stressed words (`hands(state)`: a showman's in phase two,
  hardly any as the guardian, none while he holds something).

## 5. The scenes

New since the revamp in **bold**. Lines the user dictated are all there, unchanged.

| Scene | What it is about | The beats |
|---|---|---|
| The unmasking | a man losing his disguise a piece at a time | the little Papon hands up the coupon and a plate; bitten, weighed, held to the light: "Huh... it's real."; "One taco, for... free?"; **"FRAUD!"**; the mustache slips and is pressed back; RIP; the light comes off the head; everyone saw; out of the window; the bottle; the roar, **CHEF PAPON** slammed across it |
| The salt | hurt, then seasoned | the knee; through his eyes, his own hand red; "okay, enough playing around"; the apron off; salt; golden; the scream |
| El Coliseo Papa | a host whose band is asleep | dark sand and a crowd only heard; the lamps; he comes down into them; the smile dies; the march; the whack; he plays host in front of them dressing; Gordo; the count; the star; the apology, straight to you; the bowl fed side by side |
| Para Siempre | the act drops; the singer under it | flung the width of the sand; "who do you think I AM?!"; the guitar; dark; **the serenade as he is, beaten, in one unbroken shot**, gold cracks out of his strumming hand; the last chord splits him: **PAPON, The Ascended Potato God**; the guitar thrown home; the Skyline |
| The Final Guardian | an old thing, telling the truth | thrown, silent bowl; the scar; Ignis's head, **and the blow in the smoke behind him**; ten thousand years walked in one line; the throne; **the warrior, Moctezuma, the gates, what was left, in the smoke**; "I will not make his mistake" with nothing moving; the moon; the brethren, **Gordo first**; half baked; his name |
| The last song | goodbye | the bow; **two shadows over the sand before anybody looks up**; the serpents; to the band, "So... I bought a truck"; the farewells one at a time; the muchachas; "SHOW ME A GOOD TIME" |
| His rage (17%, 8.5%) | he is losing hold of it | hands empty (hammer and foils gone), `FightTakes.rage` rides up with him, scores `P4_RAGE`, `P4_RAGE_END`; nobody can be hurt while it runs (`CommonEvents.onFilmed`) |
| His death | a throne handed over | `FightTakes.death`, `PaponBossEntity.tickLastStand`: the band stops an instrument at a time (`tools/gen_death_music.py`), one guitar, his three lines, the band bows, nothing moves |

The pictures in the smoke: `client/Visions` (when, where), `tools/gen_visions.py` (what). They stand 30 degrees round to his right, so the take has
him on the left of the frame and the smoke on the right.

Title cards: `client/fight/TitleCard`, one per form of him, slammed on across the frame in the act's colour (`PaponNetwork.card`).

## 6. Changing a scene

1. Beats come from the voice lines (`tools/gen_boss_voice.py --beats`, then `tools/gen_boss_anims.py`). Never type a tick a beat could give.
2. Edit `FightTakes`, then `tools/fight_sim.sh <scene>` (about 10 s): `build/fight/<scene>_report.txt`. **No failures**; read the warnings. After
   changing anything outside `client/fight` and `Marks`: `./gradlew simClasspath --offline -q` first.
3. Look at it: `tools/fight_draw.sh <scene>[:STATE[.take],...]` (three pictures a take: `build/fight/<scene>_sheet_<n>.jpg`, picks `_pick_1.jpg`; his own rigs, the
   band, the real sets, blends and faces as the game poses them). `STATE@tick --around=him|<role>|dancer0 --tall=.. --fov=.. --tilt=..` = that moment from
   twelve sides (`_around.jpg`): pick `view`'s angle from it. `tools/fight_audit.py` after a full draw: how much is close, what is side-on.
   **Never run a client or a server to judge a shot (the user).** Not drawn: particles, spell effects, El Gigante, the cards.
   Watch it with its sound: `SIM_NONE=1 tools/fight_sim.sh --draw "<scene>:@0-99999"`, then `tools/fight_film.py <scene>` -> `build/fight/film/<scene>.mp4` (`--sound`: only the sound again). No particles, El Gigante or fireworks.
4. `python3.11 tools/fight_bodies.py [scene ...] [--all]` (a minute a scene, after the sources compile; never next to `fight_sim.sh`): every body, every tick,
   as the game poses it -> `build/fight/<scene>_bodies.txt`. `limb` an arm in its own body, `touch` one in another, `set` standing inside the set, `floor`
   over or in it, `slide` feet that skate, `pop` a hand, foot or head that jumps, `dead` nothing moves, `twin` both arms as one.

### The harsh critic (2026-12-23, the user: "redo everything... clipping, incorrect positioning"; "harsh critiques")
- `HarshRules` (test sources) on top of the engine's critic, failures not warnings: `harsh.back`, `profile` (past 55 degrees), `tight`, `again` (the last shot
  over again: size, side and angle), `formula` (every shot the same move), `trace`, `air` (seconds with nothing said), `where`, `close`, `flat` (nobody nearer or
  farther than him), and the engine's composition warnings. A shot that breaks one on purpose is tagged `break:<rule>` and shows as a note.
- `client/BodyGuard`: the last word on arms in the game and in both critics: after the clip, the face and the hands' additions it turns an arm out of the
  body it is in, the same frame. Only a *change of side* is slowed. It puts the shoulder to rest first (`before`): GeckoLib eases a channel no clip keys back from
  the last value it saw, so corrections piled up on themselves.
- `tools/fight_acting.py` (run by `gen_boss_anims.py`): arms thrown up lean out past his head, and `LATE` clips have one arm behind the other.
- `Marks`: he walks by planted steps (`steps`, `walkOn`: never faster than his legs) or bounds (`bounds`); the stage is one block up (`STAGE`), and at the singer
  and at Gordo's chair he stands on it.
- A take never sees him from before its own start (`Reel.since`): a new mark on the cut does not drag the camera.
- Both critics pass shots that still look wrong. Draw them and look: heads cropped, a face behind a hat, half the frame empty grass, the moon out of the top.
- Subtitles over 84 characters turn in pages with the voice (`Subtitles`).

What the pictures taught (2026-12-23, the user: "too close, only the side profiles, no cinematography"):
- Not every shot a close-up (close 15-40% of a scene), never past 50 degrees off his face unless the shot is about something else. Open on where we are.
- Low (tilt 13+) when he has the power, high (-13 or less) when he has not; eye level the rest, under 70% of a scene.
- Two people: open both to the lens (`Marks.beside/openTo/herOpenTo`: the dance); face to face, one hides the other. Somebody in the way of every angle:
  move or turn *him* in `Marks` (P2_WAKE turns along the stage to bellow), do not hunt for a hole.
- In the goodbyes each faces who he talks to: aim off `Who.facing(...)` at that one, not off his seat.
