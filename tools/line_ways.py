#!/usr/bin/env python3
"""A line said through in one breath, felt several ways, for picking by ear: each way's takes are tools/.cache/voice/takes/<line>_<way>_<n>.wav, what was heard is in takes.json, and
gen_boss_voice.BORROWED has the ones used. python3.11 tools/line_ways.py death_begun|tale_coupon   (Modal, about four minutes)"""
import sys

import gen_boss_voice as g

# line: (its ways: moods of gen_boss_voice.DIRECTION; what is tried; whose voice it is cloned from: 'loud' is his own loudest lines)
LINES = {
    'death_begun': (('horror', 'heartbreak', 'desperate'), ("No! It has already STARTED!", "No... it has ALREADY started!", "Nooo... It has already... STARTED!"), ('excited', 'loud')),
    'tale_coupon': (('confide', 'moved', 'testing'), ("I knew it was real, the moment I saw it. I had to see... if YOU were.", "I knew it was real... the moment I saw it. I had to see... if... YOU... were.",
                                                      "I KNEW it was real, the MOMENT I saw it. I had to see, if YOU were."), ('animated', 'excited')),
}


def main(name):
    moods, texts, voices = LINES[name]
    ways = {'%s_%s' % (name, m): m for m in moods}
    import modal
    import voice_modal
    for line, mood in ways.items():
        g.LINES[line] = (texts[1], mood)
    g.PADDED.update(ways)
    g.FRESH.update(ways)
    refs = dict(g.references(), loud=g.loud_reference())
    meta, have, _ = g.batch_of(list(ways))
    batch = [dict(g.signature(line), id='%s@%s%d' % (line, ref, i), text=text + g.PAD, ref=ref, seed0=100 * i) for line in ways for ref in voices for i, text in enumerate(texts)]
    for line in ways:                                              # (keep() gathers every "@" under its line)
        first = next(b for b in batch if b['id'].startswith(line + '@'))
        first['id'] = line
    with modal.enable_output(), voice_modal.app.run():
        n, done = 9, {}
        for r in voice_modal.clone.map([refs] * n, [batch[i::n] for i in range(n)], [g.TAKES] * n):
            done.update(r)
    meta = g.keep(done, meta, have)
    print({k: len(meta[k]['takes']) for k in ways})


if __name__ == '__main__':
    main(sys.argv[1])
