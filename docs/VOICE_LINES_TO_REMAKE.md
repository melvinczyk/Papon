# Voice lines to remake

One batch, one Modal session: **do not run Modal for a single line**. Add to the list as the user names them; when they say go, take them all in one call:
`python3.11 tools/gen_boss_voice.py --redo kite0,landed3,kill1` (every key below, comma separated), then the usual build. Text and mood: `LINES` in `tools/gen_boss_voice.py`; caption: `speech.papon.boss2.<key>` in
`lang/en_us.json`; sound: `sounds/voice/boss2/<key>.ogg`.

| Key | Line | When he says it | What is wrong |
|---|---|---|---|
| `kill_p1_0` | Order UP! One fool, extra crispy! | somebody is down, phase 1 (shout) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_1` | That is what FRAUD gets you. | somebody is down, phase 1 (angry) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_2` | Gerbin! Clean-up, in front of the truck! | somebody is down, phase 1 (shout) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_3` | No coupon, no tacos, no PULSE. | somebody is down, phase 1 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_4` | Kitchen is CLOSED, amigo. | somebody is down, phase 1 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_5` | You should have TIPPED. | somebody is down, phase 1 (sly) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_6` | And I did that DRUNK! | somebody is down, phase 1 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p1_7` | NEXT in line, please! | somebody is down, phase 1 (warm) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_0` | And the crowd... goes... WILD! | somebody is down, phase 2 (shout) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_1` | Somebody sweep that off my SAND! | somebody is down, phase 2 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_2` | Maestro! Something SAD for our guest. | somebody is down, phase 2 (sly) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_3` | Thank you, thank you! I am here ALL night! | somebody is down, phase 2 (warm) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_4` | Hmph. Needed more SALT. | somebody is down, phase 2 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_5` | You were only the APPETIZER. | somebody is down, phase 2 (sly) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_6` | MASHED! The classics never fail. | somebody is down, phase 2 (warm) | new (2026-12-28): no recording yet, only its caption |
| `kill_p2_7` | Do not boo them. They did their... best. | somebody is down, phase 2 (sly) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_0` | You looked at the sun. The sun looked BACK. | somebody is down, phase 3 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_1` | Even the sun goes down. You went FASTER. | somebody is down, phase 3 (sly) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_2` | THAT is my style. Learn it in the next life. | somebody is down, phase 3 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_3` | Kneel to a god, or lie down. It is the same. | somebody is down, phase 3 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_4` | Out of tune. Out of TIME. | somebody is down, phase 3 (sly) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_5` | I had not even started the second VERSE. | somebody is down, phase 3 (smug) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_6` | Ashes. That is all there was to you. | somebody is down, phase 3 (angry) | new (2026-12-28): no recording yet, only its caption |
| `kill_p3_7` | You danced with a god. Be PROUD. | somebody is down, phase 3 (warm) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_0` | Rest now. The dead keep good company. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_1` | You are not the one. Not yet. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_2` | The throne stays empty. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_3` | Another candle goes out. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_4` | La luna saw it all. She looked away. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_5` | I will lay marigolds for you. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_6` | Get up, champion. The world is still waiting. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |
| `kill_p4_7` | Do not be ashamed. Few have come this far. | somebody is down, phase 4 (resolute) | new (2026-12-28): no recording yet, only its caption |

**Ready to record (2026-12-28):** they are in `LINES` with their moods (phase four's has its own, `overdead`), 48 takes a line. The run was refused: the Modal workspace had reached its spend limit, nothing was made. When it can run again: `python3.11 tools/gen_boss_voice.py --only 'kill_p*'`, then listen for takes that are `uncut`. Until then `PaponBossEntity.speak` shows the caption alone; a recorded one is said by itself.

**Done 2026-12-27** (one run, 72 takes a line): `landed3`, `kite0`, `kill1`, and his death's `death_begun` ("No... it has already started.": the drawn out cry of "no" was "stupid"; a short, low one was then "no emotion and very flat": it is horror 68 of `tools/line_ways.py` now; heartbreak 65 and desperate 68 are next in line).
A quip that is remade has to be in `FRESH` (or the build keeps the old one) and gets a direction of its own, with the face it is said with in `FACES`.

**Also 2026-12-27:** `tale_coupon` (the ticket: "sounds bad and has a hmmm in it"): one read (testing 10 of `tools/line_ways.py`), 0.9 s of nothing before "if YOU were."; next in line moved 59, moved 3. The "hmmm" was the
pad every line of his is recorded with, left on a take that was never cut (`uncut` in takes.json) and stood in the middle of a joined line. The same was in `truck_who` and `tale_ofcourse`: silence there now, their timing as it was (`HUSHED`).
**Before picking a take: never one that is `uncut` without a `CUT` for it.**

## The finale's bosses, plain (2026-12-28; the user: "we just want the voice recordings no post processing"; put off by them the same day)

The shipped takes were cloned from Groid World lines with effects on them and copied the effects (most of all the octave-down voice under Ignis, the Enforcer and Maledictus). `tools/gen_cast_voice.py` now clones
from clean references instead (`RAW`, `TREATED`, `tools/voice_clean.py`; the recordings are in `tools/.cache/cast_voice/raw`, this Mac only). Still to be taken, 15 lines:

    python3.11 tools/gen_cast_voice.py --takes enforcer_gate,enforcer_three,enforcer_yeah,helvar_apology,helvar_box,helvar_howmuch,helvar_soulpay,ignis_box,ignis_changed,ignis_doubt,ignis_laugh,maledictus_banger,maledictus_gone,maledictus_unpaid,paimon_notbad

then `--build` the same lines, then `tools/finale_sim.sh` (their lengths move the film). `--local` makes them on this Mac, once the Qwen3-TTS download is finished (2.7 GB were missing). Do not `--build` the old takes
again: they are now cut in other places than the shipped ones.
