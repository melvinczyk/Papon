# Voice lines to remake

One batch, one Modal session: **do not run Modal for a single line**. Add to the list as the user names them; when they say go, take them all in one call:
`python3.11 tools/gen_boss_voice.py --redo kite0,landed3,kill1` (every key below, comma separated), then the usual build. Text and mood: `LINES` in `tools/gen_boss_voice.py`; caption: `speech.papon.boss2.<key>` in
`lang/en_us.json`; sound: `sounds/voice/boss2/<key>.ogg`.

| Key | Line | When he says it | What is wrong |
|---|---|---|---|
| `landed3` | "Encore? For you, amigo... ANYTHING." | after a blow of his lands (`strike` -> `quip("landed" + 0..3)`; also as El Aletazo and the barrage start) | the user wants it remade (2026-12-26) |
| `kite0` | "Where are you GOING? The show is HERE!" | when you keep your distance (`kiteTicks`) | the user wants it remade (2026-12-26) |
| `kill1` | "Rest in PEACE... and in SALSA." | when he kills you | the user wants it remade (2026-12-26) |
