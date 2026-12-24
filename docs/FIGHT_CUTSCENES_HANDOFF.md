# Handoff: the boss fight's cutscenes, his death and the credits

**Read this first, then the script: `docs/superpowers/specs/2026-12-23-fight-cutscenes-design.md`.** Branch `claude/fight-polish` (pushed, not merged; never work on `main`).
**Keep this file current: whoever changes, decides or finishes something here updates it in the same commit** (the user's own request, 2026-12-23).

## Where it stands
| Piece | State |
|---|---|
| Script, scenes 1 to 6 (truck, tequila, aura farm, phase three, phase four's story, the transformation) | **approved** ("perfect"), nothing animated |
| Script, 7: death, throne, serpents, farewell | told through with the user, their notes in; nothing animated |
| Storyboard tool `tools/fight_board.py`, truck board | drafted (16 panels), not yet shown to the user |
| Credits (after the death, before "3 Days Later") | being built: see "The credits" |
| Earlier polish on this branch (c8dea34: shot fixes, smoke visions, the band's timings restored) | done, not merged: **main still has the band-timing bug it fixes** |
| Seen in the running game | nothing of the above |

Next: finish the credits, show the user the truck board, then one scene at a time in the script's order: storyboard, their yes, animation, `tools/fight_draw.sh`, their yes.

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

## The credits
The user: fade to black after the coupon, "Created by: Nicholas Burczyk" and the like, their 20 screenshots **oldest to newest**, the last fades out, then "3 Days Later". **Stats for four players only: melvin0czyk, mysteriousmex21, Zerobarbecue117, blindhustler** (time played, deaths...). All 20 pictures may be public in the mod on GitHub ("or find a better way if its too much storage").
- **Song:** *Amor Eterno* (`tools/src/song/amor_eterno.mp3`, the user's, gitignored). It **starts from its own beginning** ("we like the beginning") and is **not played whole** ("its too long"): it ends on a finished verse. Measured: 95.7 bpm; sung 52.8-120.7, 122.9-142.1, 157.0-202.8, 204.6-207.6, 209.8-245.3 s; instrumental 0-52.8 and 142-157.
- **Cut:** `a` 0 to 90.33 s (his death from the dawn: the first sung word at 52.8 is him turning to marigolds, the coupon about 1:10), `b` 90.33 to 210.5 s (the credits, faded out after the word that ends at 207.6).
- **Pictures:** full-size originals in `tools/src/credits/` (gitignored, copied from the pack instance's `screenshots/`, named by date: 2026-08-25_22.54.04 ... 2026-09-29_23.12.04).
- **Stats:** vanilla's own counters (`<world>/stats/<uuid>.json`, live for whoever is online) and bosses from Groid World's `<server>/groid/stats.json` (`players.<uuid>.kills`). Read by the server when the credits start, never typed in by hand.

## Tools
`python3.11 tools/fight_board.py truck [panel ...]` (stills posed by hand, seconds) · `tools/fight_draw.sh guardian[:STATE@a-b]` (the real shots, about 30 s) · both write to `build/fight/`.

## Log
- 2026-12-23: script written; truck board drafted; ending timed to the song; credits begun.
