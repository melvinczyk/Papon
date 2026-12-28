# Voice lines to remake

One batch, one Modal session: **do not run Modal for a single line**. Add to the list as the user names them; when they say go, take them all in one call:
`python3.11 tools/gen_boss_voice.py --redo kite0,landed3,kill1` (every key below, comma separated), then the usual build. Text and mood: `LINES` in `tools/gen_boss_voice.py`; caption: `speech.papon.boss2.<key>` in
`lang/en_us.json`; sound: `sounds/voice/boss2/<key>.ogg`.

| Key | Line | When he says it | What is wrong |
|---|---|---|---|

Nothing waiting.

**Done 2026-12-27** (one run, 72 takes a line): `landed3`, `kite0`, `kill1`, and his death's `death_begun` ("No... it has already started.": the drawn out cry of "no" was "stupid"; a short, low one was then "no emotion and very flat": it is horror 68 of `tools/begun_takes.py` now; heartbreak 65 and desperate 68 are next in line).
A quip that is remade has to be in `FRESH` (or the build keeps the old one) and gets a direction of its own, with the face it is said with in `FACES`.
