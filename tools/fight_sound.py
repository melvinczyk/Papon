"""The fight's cutscenes, heard: for tools/fight_film.py. mix(scene, wav) from what the simulator wrote (every tick of build/fight/draw/<scene>.json).

SOUNDS and SHOUTS are the server's own (PaponBossEntity's cutscene ticks), by its beats: keep them in step. Not here: the fireworks' and El Gigante's."""
import json
import os
import random
import re
import wave

import numpy as np

import finale_animatic as F

SR = F.SR
JAVA = os.path.join(F.ROOT, 'src/main/java/com/groid/papon')
BOSS2 = json.load(open(os.path.join(F.ASSETS, 'voice/boss2.json')))
EVENTS = json.load(open(os.path.join(F.ASSETS, 'sounds.json')))
ROLES = ['SINGER', 'TRUMPET_1', 'TRUMPET_2', 'TRUMPET_3', 'VIOLIN_1', 'VIOLIN_2', 'VIOLIN_3', 'GUITAR', 'VIHUELA', 'GUITARRON', 'CORO_1', 'CORO_2', 'CORO_3']
FINALE = {'last_song', 'storm', 'end_of_the_world', 'farewell'}


def B(k):
    return BOSS2['beats'][k]


def soul_at(i):
    return 120 if i == 9 else 150 + (i - 1 if i > 9 else i) * 4


def souls():
    r = random.Random(4)
    out = [(10, 'boss.cine_souls', 8, 1, 'him')]
    out += [(t, 'boss.cine_soul', 8, 0.8 + r.random() * 0.5, (r.uniform(-60, 60), 9, r.uniform(-45, 45))) for t in range(12, 111, 4)]
    out += [(t, 'boss.cine_absorb', 8, 0.75 + 0.5 * (t - 10) / 124, 'him') for t in range(28, 135, 7)]
    for i in range(13):
        out += [(soul_at(i), 'boss.cine_soul', 8, 1.1 + 0.04 * i, i), (soul_at(i) + 14, 'boss.cine_absorb', 8, 1 + 0.05 * i, 'him'), (soul_at(i) + 8, 'SKELETON_AMBIENT', 1.4, 0.8, i)]
    return out


REACH = 8                                         # Speech.say: his volume, so how far it carries (x 16 blocks)
SKY = (0, 40, -40)
#   state: (tick, event or SoundEvents' name, volume, pitch, from whom: him, car, you, up, a band member's number or a place)
SOUNDS = {
    'V_UNMASK': [(57, 'boss.reveal', 2, 1, 'him')],
    'V_RAGE': [(34, 'RAVAGER_ROAR', 2.5, 0.8, 'him')],
    'CHUG': [(89, 'GLASS_BREAK', 1.5, 0.9, 'him')],
    'ROAR': [(6, 'RAVAGER_ROAR', 3, 0.75, 'him')],
    'P2_KNEEL': [(1, 'RAVAGER_STUNNED', 2, 0.6, 'him')],
    'P2_SEASON': [(18, 'AMETHYST_BLOCK_CHIME', 2, 0.6, 'him')] + [(t, 'SAND_FALL', 1.4, 1.4, 'him') for t in range(24, 65, 6)]
    + [(66, 'GLASS_BREAK', 2, 0.7, 'him'), (80, 'FIRECHARGE_USE', 2, 0.6, 'him'), (80, 'LAVA_EXTINGUISH', 2, 0.8, 'him')],
    'P2_SCREAM': [(15, 'RAVAGER_ROAR', 4, 0.5, 'him'), (15, 'WITHER_SPAWN', 2, 1.4, 'him'), (15, 'ENDER_DRAGON_GROWL', 2, 0.8, 'him')],
    'P2_ARRIVE': [(B('arrive.lights'), 'IRON_DOOR_CLOSE', 6, 0.5, (0, 6, 0)), (B('arrive.lights'), 'LEVER_CLICK', 6, 0.6, (0, 6, 0)), (B('arrive.musica'), 'NOTE_BLOCK_HAT', 2, 1.6, 'him')],
    'P2_NOTICE': [(B('notice.fume'), 'FIRE_EXTINGUISH', 1.5, 0.6, 'him')],
    'P2_MARCH': [(t, 'RAVAGER_STEP', 1, 1.2, 'him') for t in range(8, 200, 9)],
    'P2_WAKE': [(14, 'ANVIL_LAND', 1.4, 1.7, 0), (14, 'NOTE_BLOCK_BASEDRUM', 2.5, 0.6, 0), (14, 'SLIME_JUMP', 2, 0.6, 0)],
    'P2_KICK': [(B('kick.boot'), 'ZOMBIE_ATTACK_WOODEN_DOOR', 1.5, 1.2, 9)],
    'P2_APOLOGY': [(B('apology.aura'), 'BEACON_POWER_SELECT', 2, 0.7, 'him'), (B('apology.wink'), 'AMETHYST_BLOCK_CHIME', 3, 1.6, 'him')],
    'P2_HYPE': [(t, 'NOTE_BLOCK_BASEDRUM', 1.4, 0.7, 'him') for t in range(80, 120, 10)] + [(138, 'ANVIL_PLACE', 1.4, 0.6, 'him'), (150, 'RAVAGER_ROAR', 3, 0.9, 'him')],
    'P3_KNOCKBACK': [(t, 'SAND_BREAK', 1.6, 0.6, 'him') for t in (17, 21, 25)] + [(t, 'HORSE_BREATHE', 1.4, 0.55, 'him') for t in range(44, B('knock.end'), 18)]
    + [(40, 'RAVAGER_HURT', 1, 0.6, 'him'), (B('knock.fall'), 'RAVAGER_STEP', 1.4, 0.5, 'him'), (B('knock.knee') - 6, 'PLAYER_HURT', 1, 0.5, 'him'), (B('knock.hurt') + 30, 'PLAYER_HURT', 1, 0.5, 'him'),
       (B('knock.knee'), 'RAVAGER_STEP', 1.2, 0.6, 'him')],
    'P3_GLARE': [(t, 'WARDEN_HEARTBEAT', 1.4, 0.8, 'him') for t in range(1, B('glare.end')) if t % (26 if t < B('glare.scare') else 20) == 0]
    + [(B('glare.scare'), 'NOTE_BLOCK_BASS', 1.4, 0.5, 'him'), (B('glare.maraca'), 'BAMBOO_WOOD_FALL', 1, 1.4, 10), (B('glare.face'), 'RAVAGER_ROAR', 0.8, 1.3, 'him')],
    'P3_STALK': [(t, 'RAVAGER_STEP', 1.6, 0.55, 'him') for t in range(5, 200, 9)],
    'P3_SNATCH': [(B('snatch.grab'), 'NOTE_BLOCK_GUITAR', 1.6, 0.6, 0), (B('snatch.grab'), 'NOTE_BLOCK_GUITAR', 1.2, 0.75, 0), (B('snatch.grab'), 'PLAYER_ATTACK_SWEEP', 1.2, 0.6, 0)],
    'P3_RETURN': [(t, 'RAVAGER_STEP', 1.2, 0.6, 'him') for t in range(5, 200, 9)],
    'P3_BLACKOUT': [(30, 'IRON_DOOR_CLOSE', 3, 0.5, 'up'), (30, 'BEACON_ACTIVATE', 3, 0.6, 'up'), (30, 'PISTON_EXTEND', 2, 0.5, 'up')],
    'P3_ASCEND': [(B('ascend.hand') + 14, 'AMETHYST_BLOCK_RESONATE', 2, 0.6, 'him'), (B('ascend.hand') + 14, 'WARDEN_HEARTBEAT', 2, 0.6, 'him'), (B('ascend.groan1'), 'RAVAGER_HURT', 1.6, 0.5, 'him')]
    + [(t, 'SLIME_BLOCK_BREAK', 1, 0.5 + 0.3 * t / B('ascend.burst'), 'him') for t in range(B('ascend.groan1'), B('ascend.burst')) if t % 7 == 3]
    + [(B('ascend.burst'), 'LIGHTNING_BOLT_THUNDER', 4, 0.8, 'him'), (B('ascend.burst'), 'ENDER_DRAGON_FLAP', 3, 0.5, 'him'), (B('ascend.burst'), 'PLAYER_ATTACK_CRIT', 2, 0.5, 'him'),
       (B('ascend.roar'), 'ENDER_DRAGON_GROWL', 2.5, 0.7, 'him'), (B('ascend.god'), 'WARDEN_HEARTBEAT', 2, 0.5, 'him')],
    'P3_POWER': [(2, 'LIGHTNING_BOLT_THUNDER', 1.6, 1.4, 'him')] + [(t, 'RAVAGER_STEP', 1.4, 0.6 + t * 0.01, 'him') for t in (8, 16, 26)] + [(B('power.grin'), 'WARDEN_NEARBY_CLOSER', 1.2, 0.8, 'him')],
    'P3_TOSS': [(B('toss.throw'), 'PLAYER_ATTACK_SWEEP', 1.2, 0.8, 'him'), (B('toss.catch'), 'NOTE_BLOCK_GUITAR', 1, 1.2, 0)],
    'P3_FELT': [(2, 'WARDEN_HEARTBEAT', 2, 0.6, 'him'), (B('felt.smile'), 'WARDEN_NEARBY_CLOSE', 1.4, 0.7, 'him')],
    'P3_TO_CAR': [(t, 'RAVAGER_STEP', 1.4, 0.55, 'him') for t in range(6, 200, 12)],
    'P3_CRUSH': [(B('crush.upgrade'), 'IRON_GOLEM_STEP', 1, 1.4, 'car'), (B('crush.lifted') - 8, 'IRON_GOLEM_REPAIR', 1.5, 0.5, 'car')]
    + [(t, e, v, p, 'car') for t in range(105, B('crush.ball') + 1, 5) for e, v, p in (('ANVIL_LAND', 1.2, 0.6 + t * 7 % 10 / 17), ('ZOMBIE_BREAK_WOODEN_DOOR', 1, 0.6))]
    + [(t, 'GLASS_BREAK', 1.2, 0.95, 'car') for t in (108, 117, 126)] + [(B('crush.reform'), 'BEACON_ACTIVATE', 3, 1.5, 'car'), (B('crush.reform'), 'LIGHTNING_BOLT_THUNDER', 2, 1.3, 'car'),
                                                                         (B('crush.down'), 'caravan.crash', 1.6, 1.3, 'car'), (B('crush.down'), 'GENERIC_EXPLODE', 1, 1.4, 'car')],
    'P3_SHOWCAR': [(B('showcar.keys'), 'skyline.chirp', 1.6, 1, 'car'), (B('showcar.lamps'), 'skyline.start', 2.2, 1, 'car'), (B('showcar.glow'), 'skyline.glow', 2, 1, 'car'),
                   (B('showcar.rev'), 'skyline.rev', 3, 1, 'car'), (B('showcar.roar'), 'skyline.bov', 1.4, 1.1, 'car')],
    'P3_DANCE': [(B('dance.drop'), 'RAVAGER_ROAR', 3, 0.8, 'him'), (B('dance.drop'), 'BLAZE_SHOOT', 3, 0.5, 'him')],
    'P4_FALL': [(1, 'boss.scratch', 0, 1, None), (B('p4.land'), 'GENERIC_EXPLODE', 1.6, 0.5, 'him'), (B('p4.land'), 'ANVIL_LAND', 1.4, 0.4, 'him'), (B('p4.look'), 'HONEY_DRINK', 1, 0.5, 'him')]
    + [(t, 'boss.pant', 1.2, 0.95, 'him') for t in range(B('p4.land') + 5, B('p4.fall_end')) if (t - B('p4.land')) % (11 if t < 100 else 16) == 0],
    'P4_RISEUP': [(B('p4.knee'), 'RAVAGER_STEP', 1.2, 1.3, 'him'), (B('p4.cough'), 'PLAYER_HURT', 1.4, 0.5, 'him'), (B('p4.cough') + 7, 'PLAYER_HURT', 1.4, 0.5, 'him')]
    + [(t, 'boss.pant', 1.1, 0.94, 'him') for t in range(15, B('p4.riseup_end'), 15) if t < B('p4.cough') - 4 or t > B('p4.cough') + 12],
    'P4_IGNIS': [(4, 'ARMOR_EQUIP_LEATHER', 1.2, 0.6, 'him'), (B('p4.head_out'), 'BLAZE_AMBIENT', 1, 0.6, 'him'), (B('p4.throw'), 'PLAYER_ATTACK_SWEEP', 1.2, 0.6, 'him'),
                 (B('p4.thud'), 'ANVIL_LAND', 1.6, 0.45, 'you'), (B('p4.thud'), 'STONE_BREAK', 2, 0.5, 'you')] + [(t, 'boss.pant', 0.8, 0.95, 'quiet') for t in range(12, 283, 24)],
    'P4_PROPHECY': [(t, 'boss.pant', 0.6, 1, 'quiet') for t in range(15, 588, 30)],
    'P4_THRONE': [(B('p4.mistake') + 2, 'WARDEN_HEARTBEAT', 2, 0.6, 'him'), (B('p4.moon'), 'AMBIENT_BASALT_DELTAS_MOOD', 3, 0.6, 'up'), (B('p4.moon'), 'WARDEN_HEARTBEAT', 2, 0.4, 'up'),
                  (B('p4.moonlit'), 'boss.cine_moon', 8, 0.8, 'up'), (B('p4.moonlit'), 'AMETHYST_BLOCK_CHIME', 4, 0.5, 'up'), (B('p4.moonlit'), 'BEACON_ACTIVATE', 3, 0.5, 'up')],
    'P4_BRETHREN': [(B('p4.turn'), 'boss.cine_moon', 8, 1, 'up'), (B('p4.turn'), 'LIGHTNING_BOLT_THUNDER', 5, 0.5, 'up'), (B('p4.turn'), 'WITHER_SPAWN', 3, 0.6, 'up')],
    'P4_SOULS': souls(),
    'P4_HALFBAKED': [(max(B('p4.halfbaked') + 1, B('p4.flash') - 88), 'boss.cine_swell', 8, 1, 'him'), (B('p4.flash'), 'boss.cine_awaken', 8, 1, 'him'), (B('p4.clear'), 'boss.cine_emerge', 8, 1, 'him')],
    'P4_BOW': [(8, 'BEACON_POWER_SELECT', 2, 0.7, 'him'), (30, 'CROSSBOW_LOADING_MIDDLE', 2, 0.5, 'him'), (40, 'CROSSBOW_LOADING_END', 2, 0.4, 'him'), (66, 'ARROW_SHOOT', 4, 0.4, 'him'),
               (66, 'TRIDENT_RIPTIDE_3', 3, 0.6, 'him'), (76, 'LIGHTNING_BOLT_THUNDER', 6, 0.4, SKY), (86, 'WITHER_SPAWN', 6, 0.4, SKY)],
    'P4_SERPENTS': [(8, 'ENDER_DRAGON_GROWL', 3, 0.55, 'up'), (40, 'ENDER_DRAGON_GROWL', 3, 0.42, 'up'), (150, 'ENDER_DRAGON_GROWL', 3, 0.55, 'up')],
    'P4_TOBAND': [(t, 'SKELETON_STEP', 1.4, 0.6, 'him') for t in range(5, 200, 10)],
    'P4_MUCHACHAS': [(B('p4.clap') + d, e, v, p, 'him') for d in (0, 6) for e, v, p in (('SKELETON_HURT', 1.6, 1.6), ('ARMOR_STAND_HIT', 2, 0.8))] + [(B('p4.rise'), 'ZOMBIE_VILLAGER_CONVERTED', 2, 1.2, 'him')],
    'P4_GOODTIME': [(B('p4.erupt'), 'RAVAGER_ROAR', 3, 0.7, 'him')],
    'P4_RAGE': [(1, 'boss.cine_swell', 8, 0.75, 'him'), (1, 'WITHER_AMBIENT', 4, 0.4, 'him'), (B('p4r.burst2'), 'LIGHTNING_BOLT_THUNDER', 8, 0.5, 'him'), (B('p4r.burst2'), 'ENDER_DRAGON_GROWL', 6, 0.6, 'him'),
                (B('p4r.burst2'), 'ENDER_DRAGON_GROWL', 3, 0.42, 'up'), (36, 'ENDER_DRAGON_GROWL', 3, 0.55, 'up'), (50, 'ENDER_DRAGON_GROWL', 3, 0.42, 'up')],
    'DEATH': [(0, 'boss.cine_band_dies', 8, 1, 'him'), (B('death.land'), 'GENERIC_EXPLODE', 3, 0.6, 'him'), (30, 'ENDER_DRAGON_GROWL', 3, 0.55, 'up'), (B('death.knees'), 'GENERIC_BIG_FALL', 3, 0.6, 'him'),
              (B('death.guitar'), 'boss.cine_last_guitar', 8, 0.8, 'him')],
}
#   state: (tick, band member, line), beside the lines the simulator knows
SHOUTS = {
    'P2_WAKE': [(46, 0, 'ya_voy')],
    'P2_COUNT': [(35, 0, 'count')],
    'P3_TOSS': [(B('toss.talk3'), 8, 'p3_loco')],
    'P4_HALFBAKED': [(B('p4.clear') + 4, 4, 'p4_hype_look')],
    'P4_BOW': [(B('p4.bowline') + 86, 7, 'p4_hype_wow')],
    'P4_SERPENTS': [(14, 3, 'p4_hype_serp'), (74, 11, 'p4_hype_epic'), (124, 1, 'p4_ay'), (172, 0, 'p4_hype_ready')] + [(208, r, 'p4_hype_ready_a') for r in (10, 2, 6, 7, 8)] + [(232, 12, 'p4_hype_fiesta')],
    'P4_TOBAND': [(12, 10, 'p4_hype_last'), (70, 2, 'p4_hype_andale'), (112, 6, 'p4_hype_eso')],
}
HUSHED = {'P4_FALL', 'P4_RISEUP', 'P4_IGNIS', 'P4_PROPHECY', 'P4_THRONE', 'P4_BRETHREN'}
BOSS_MUTE = {'hmm', 'sob', 'nervous', 'hype', 'cheer', 'gasp', 'grumble'}
BAND_MUTE = {'grumble', 'yelp', 'sigh', 'yawn', 'grunt', 'gulp', 'hmm', 'hype', 'cheer'}

# ---------------------------------------------------------------- files

VANILLA, NAMES, OBJECTS = {}, {}, {}
MISSING = set()


def vanilla():
    if VANILLA:
        return
    d = os.path.join(F.MC_ASSETS, 'indexes')
    for idx in ('5.json', '5 2.json'):
        p = os.path.join(d, idx)
        if os.path.exists(p):
            OBJECTS.update(json.load(open(p))['objects'])
            break
    VANILLA.update(json.load(open(obj('minecraft/sounds.json'))))
    for e in VANILLA:
        full = re.sub(r'[.]', '_', e).upper()
        NAMES.setdefault(full.split('_', 1)[1] if '.' in e else full, e)
        NAMES[full] = e
    NAMES['HONEY_DRINK'] = 'item.honey_bottle.drink'


def obj(k):
    h = OBJECTS[k]['hash']
    return os.path.join(F.MC_ASSETS, 'objects', h[:2], h)


def find(name, pick=0):
    """(file, its own volume, its own pitch) of a papon event or a SoundEvents constant."""
    if name in EVENTS:
        s = EVENTS[name]['sounds']
        s = s[pick % len(s)]
        n = s if isinstance(s, str) else s['name']
        return F.papon_sound(n.split(':', 1)[1]), 1.0 if isinstance(s, str) else s.get('volume', 1.0), 1.0
    vanilla()
    e, vol, pitch = NAMES.get(name), 1.0, 1.0
    for _ in range(4):
        s = VANILLA.get(e, {}).get('sounds')
        if not s:
            break
        s = s[pick % len(s)]
        if isinstance(s, str):
            s = {'name': s}
        vol, pitch = vol * s.get('volume', 1), pitch * s.get('pitch', 1)
        n = s['name'].split(':')[-1]
        if s.get('type') == 'event':
            e = n
            continue
        if 'minecraft/sounds/%s.ogg' % n in OBJECTS:
            return obj('minecraft/sounds/%s.ogg' % n), vol, pitch
        break
    if name not in MISSING:
        MISSING.add(name)
        print('  no sound for', name)
    return None


def cues():
    """The clips' sound keys: SoundCues' own table."""
    out = {}
    for m in re.finditer(r'case "(\w+)" -> \{ sound = (.*?); (?:volume = ([\d.]+)F; )?(?:pitch = ([\d.]+)F; )?\}', open(os.path.join(JAVA, 'entity/npc/SoundCues.java')).read()):
        s = re.search(r'SoundEvents\.(\w+)', m[2])
        out[m[1]] = s[1] if s else re.search(r'id\("([\w.]+)"\)', m[2])[1], float(m[3] or 0.7), float(m[4] or 1)
    return out


# ---------------------------------------------------------------- the mix


def mix(scene, out):
    name, frames = scene['scene'], scene['frames']
    t0, t1 = frames[0]['time'], frames[-1]['time'] + 1
    n = int((t1 - t0) / 20 * SR)
    buf = np.zeros((n, 2), np.float32)
    rng = random.Random(7)
    by, last = {}, None
    held = {f['time']: f for f in frames}
    for t in range(t0, t1):
        last = by[t] = held.get(t, last)
    starts = {}                                       # each run of a state: (scene time of its tick 0, first tick, end)
    runs = []
    for f in frames:
        if not runs or runs[-1][0] != f['key'] or f['tick'] - f['time'] != runs[-1][1]:
            runs.append([f['key'], f['tick'] - f['time'], f['time'], f['time']])
        runs[-1][3] = f['time'] + 1

    def on(key):
        """(this state's clock's zero, from, to) for each time it runs."""
        return [(-o, a, b) for k, o, a, b in runs if k == key]

    def at(key, tick):
        return next((z + tick for z, a, b in on(key)), None)

    def frame(t):
        return by[min(t1 - 1, max(t0, int(t)))]

    def where(who, t):
        f = frame(t)
        if isinstance(who, tuple):
            return np.array(who, float)
        if who == 'car' and 'car' in f:
            return np.add(f['car'][:3], [0, 1, 0])
        if who == 'you':
            return np.add(f['you'][:3], [0, 0.3, 0])
        if isinstance(who, int) and len(f['band']) > who:
            return np.add(f['band'][who][:3], [0, 1.4, 0])
        return np.add(f['him'][:3], [0, 22 if who == 'up' else f['him'][4] * 0.7, 0])

    # who is talking: his lines, the band's
    said = []
    for a, ticks, who, line in scene['lines']:
        ev = ('voice.boss2.' if who == 'him' else 'voice.band.') + line
        said.append((a, ev, 'him' if who == 'him' else 0 if who == 'singer' else ROLES.index(who[5:])))
    for key, l in SHOUTS.items():
        said += [(z + t, 'voice.band.' + line, r) for z, a, b in on(key) for t, r, line in l if a <= z + t < b]
    talk = np.zeros((2, t1 - t0 + 1), bool)
    voices = []
    for a, ev, who in said:
        if a < t0 or a >= t1:
            continue
        s = find(ev)
        if not s or not os.path.exists(s[0]):
            print('  no voice for', ev)
            continue
        long = len(F.decoded(s[0])) / SR * 20
        voices.append((a, ev, who, s))
        talk[0 if who == 'him' else 1, int(a) - t0:int(a + long + 6) - t0] = True
    # VoiceDuck: the effects and the stands, the music, the band's voices
    duck = np.ones((3, t1 - t0 + 1))
    lv = [1.0, 1.0, 1.0]
    for i in range(t1 - t0 + 1):
        h, b = talk[0, i], talk[1, i]
        for j, (want, down, up) in enumerate(((0.22 if h else 0.6 if b else 1, 0.6, 0.1), ((0.4 if frame(t0 + i)['key'] == 'P4_RAGE' else 0.8) if h else 1, 0.3, 0.12), (0.6 if h else 1, 0.5, 0.1))):
            lv[j] += (want - lv[j]) * (down if want < lv[j] else up)
            duck[j, i] = lv[j]

    def under(j, t):
        return duck[j, min(t1 - t0, max(0, int(t) - t0))]

    def lay(y, t, gains):
        s0 = int((t - t0) / 20 * SR)
        a, b = max(0, s0), min(n, s0 + len(y))
        if b > a:
            buf[a:b] += (y[a - s0:b - s0] * gains).astype(np.float32)

    def play(t, s, vol, pitch, who, reach=None, k=1.0):
        """As the sound engine does: heard from the camera, fading out in a line over 16 blocks x the volume."""
        if not s:
            return
        y = F.pcm(s[0], pitch * s[2])
        g, gains = min(1.0, vol) * s[1] * k, np.ones(2)
        if who is not None:
            f, p = frame(t), where(who, t)
            eye, d = np.array(f['eye']), p - np.array(f['eye'])
            dist = np.linalg.norm(d)
            g *= max(0.0, 1 - dist / (reach or 16 * max(1.0, vol)))
            r = np.cross(np.array(f['aim']) - eye, [0, 1, 0])
            side = float(d @ r / max(1e-3, np.linalg.norm(r)) / max(2.0, dist))
            gains = np.array([1 - 0.5 * max(0, side), 1 + 0.5 * min(0, side)])
        lay(y, t, g * gains)

    def effect(t, ev, vol, pitch, who):
        k = 0.4 if ev == 'boss.cine_last_guitar' else 1.0 if ev.startswith(('boss.cine_', 'voice.')) else 0.5 * min(1.0, under(0, t) + 0.15)
        play(t, find(ev, rng.randrange(8)), vol, pitch, who, k=k)

    # his voice, the band's
    for a, ev, who, s in voices:
        if who == 'him':
            play(a, s, REACH, 1, 'him')
        else:
            play(a, s, 1, voice_pitch(who), who, reach=48, k=1.0 if ev.endswith('.count') else 0.62 * under(2, a))
    # the server's sounds
    for key, l in SOUNDS.items():
        if name == 'end_of_the_world' and key == 'P4_RAGE':       # its third break: deeper, later, and no names called
            l = [(B('p4r.burst3') if t == B('p4r.burst2') else t, ev, vol, 0.6 if ev == 'boss.cine_swell' else p, who) for t, ev, vol, p, who in l if t not in (36, 50)]
        for z, a, b in on(key):
            for t, ev, vol, pitch, who in l:
                if not a <= z + t < b:
                    continue
                if who is None:
                    lay(F.pcm(find(ev)[0]), z + t, 0.9)
                elif who != 'quiet' or not talk[0, int(z + t) - t0]:
                    effect(z + t, ev, vol, pitch, 'him' if who == 'quiet' else who)
    # the clips' own keys: his, then the band's
    table, clips = cues(), {}
    heard = {}

    def clip(full):
        f, c = full.split('.', 1)
        if f not in clips:
            clips[f] = json.load(open(os.path.join(F.ASSETS, 'animations/entity', f + '.animation.json')))['animations']
        c = clips[f].get('animation.%s.%s' % (f, c), {})
        return [(float(t) * 20, e['effect']) for t, e in (c.get('sound_effects') or {}).items()], c.get('animation_length', 1) * 20, c.get('loop') is True

    def cue(t, c, who, mute):
        if c in mute or t - heard.get((who, c), -99) < 8 or not t0 <= t < t1:
            return
        heard[who, c] = t
        if who != 'him' and c == 'gasp':
            return play(t, find('voice.band.gasp'), 0.8, voice_pitch(who), who, reach=48, k=0.62 * under(2, t))
        if c in table:
            ev, vol, pitch = table[c]
            effect(t, ev, vol, pitch * rng.uniform(0.95, 1.05), who)

    keys = []
    prev = None
    for f in frames:
        if f.get('clip'):
            fx, long, loops = clip(f['clip'])
            now = f['clipTick']
            was = prev[1] if prev and prev[0] == f['clip'] and prev[1] < now else now - 1
            for t, c in fx:
                q = (was - t) // long + 1 if loops else 0       # the next time round it falls due
                if was < t + q * long <= now:
                    keys.append((f['time'], c, 'him', BOSS_MUTE if not f['key'].startswith('V_') else ()))
            prev = f['clip'], now
    mine = {}
    for r, a, state, c in scene.get('bandCues', []):
        mine.setdefault(r, []).append((a, c))
    for r, l in mine.items():
        for i, (a, c) in enumerate(l):
            end = min(t1, l[i + 1][0] if i + 1 < len(l) else t1)
            fx, long, loops = clip(c)
            for t, e in fx:
                k = a + t
                while k < end:
                    keys.append((k, e, r, BAND_MUTE))
                    if not loops:
                        break
                    k += long
    for k in sorted(keys, key=lambda x: x[0]):
        cue(*k)

    # the song
    ts = np.arange(t0, t1 + 1)
    playing = []                                      # (from, to, the recording's time then, its beats)

    def carry(y, t, env):
        """A track laid from t on, its level a tick at a time."""
        s0 = int((t - t0) / 20 * SR)
        a, b = max(0, s0), min(n, s0 + len(y))
        if b > a:
            i = np.arange(a, b)
            buf[a:b] += (y[a - s0:b - s0] * np.interp(i / SR * 20 + t0, ts, env)[:, None]).astype(np.float32)

    def song(which, sounds, ids, t, env=None):
        """Segments one after another, the first's downbeat at t, each with its lead-in."""
        d = json.load(open(os.path.join(F.ASSETS, 'song', which + '.json')))
        for i in ids:
            s = next(x for x in d['segments'] if x['id'] == i)
            carry(F.pcm(find('music.%s.%s' % (sounds, i))[0]), t - s['pre'] * 20, duck[1] if env is None else env)
            playing.append((t, t + s['length'] * 20, s['start'], np.array(d['beats'])))
            t += s['length'] * 20
            if t > t1:
                break

    if name == 'salt':
        carry(F.pcm(find('music.boss')[0])[20 * SR:], t0, np.clip(1 - 0.15 * (ts - t0), 0, 1))
    if name == 'coliseum':
        song('cancion', 'song', ['intro'] * B('song.passes') + ['verse1', 'break1'], at('P2_SHOWTIME', 0))
    if name == 'siempre':
        # knocked flat: the band plays on, muffled in his ears, and grinds to a halt when they see him staring
        stop, muffle, env = at('P3_GLARE', B('glare.scare')), 1.0, np.zeros(len(ts))
        for i, t in enumerate(ts):
            muffle += (0.3 - muffle) * 0.08
            env[i] = duck[1, i] * muffle if t < stop else 0
        y = F.pcm(find('music.song.climax1')[0])
        y = np.concatenate([y[4 * SR:], F.pcm(find('music.song.climax2')[0])[int(0.08 * SR):]])
        carry(y, t0, env)
        k = int((stop - t0) / 20 * SR)
        w = np.arange(int(22 / 20 * SR)) / SR * 20
        pos = k + np.cumsum(np.maximum(0.5, 1 - w * 0.035))
        pos = np.minimum(pos, len(y) - 2).astype(int)
        lay(y[pos] * ((1 - (w / 22) ** 2) * muffle)[:, None], stop, 1.0)
        song('para_siempre', 'para_siempre', ['serenade'], at('P3_SERENADE', B('serenade.start')))
        song('para_siempre', 'para_siempre', ['pickup', 'verse1'], at('P3_DANCE', 0))
    if name == 'last_song':
        song('persona_ideal', 'persona_ideal', ['intro'] * B('p4.passes') + ['verse1'], at('P4_HONOR', B('p4.song')))
    if name in ('storm', 'end_of_the_world'):
        song('persona_ideal', 'persona_ideal', ['chorus2' if name == 'storm' else 'climax'], t0 - 80)

    # the stands
    if any('mood' in f for f in frames):
        bed, swell, was, beat_was, roar, env = 0.0, 0.0, frames[0].get('mood'), None, 120, np.zeros(len(ts))
        for i, t in enumerate(ts):
            f = frame(t)
            m, key = f.get('mood', 'HUSH'), f['key']
            hushed, finale = key in HUSHED, name in FINALE and key != 'DEATH' or key == 'P4_HALFBAKED' or key == 'P4_SOULS'
            want = 0.55 * {'HUSH': 0.18, 'MOURN': 0.18, 'LIGHTERS': 0.05, 'ROAR': 0.9, 'FIESTA': 0.9, 'GASP': 0.75, 'CHANT': 0.5, 'CLAP': 0.5, 'WAVE': 0.5}.get(m, 0.55)
            want = 0 if hushed else min(1, max(want * 1.6, 0.7)) if finale else want

            def crowd(ev, vol, pitch, loud):
                vol *= (max(0.42, under(0, t)) if loud else under(0, t)) * 0.55
                lay(F.pcm(find(ev, rng.randrange(3))[0], pitch), t, min(1.0, vol))

            if finale:
                roar -= 1
                if roar <= 0:
                    roar = 200 + rng.randrange(160)
                    crowd('crowd.roar', 1.3, 0.95, True)
                    swell = max(swell, 0.7)
            if m != was and not hushed:
                one = {'ROAR': 'crowd.roar', 'CHEER': 'crowd.roar', 'FIESTA': 'crowd.roar', 'BOO': 'crowd.boo', 'GASP': 'crowd.gasp', 'MOURN': 'crowd.gasp', 'SWOON': 'crowd.swoon'}.get(m)
                if one and t < t1:
                    loud = m == 'ROAR'
                    crowd(one, (0.7 if m == 'CHEER' else 1) * (1.5 if loud else 1) * (1.5 if finale else 1), rng.uniform(0.94, 1.06), loud)
                    swell = 1.0 if loud else swell
            was = m
            swell = max(0, swell - 0.02)
            bed += (min(1, want + swell * 0.35) - bed) * 0.08
            env[i] = bed * max(under(0, t), swell)
            now = next(((s + (t - a) / 20, q) for a, b, s, q in playing if a <= t < b), None)
            beat = int(np.searchsorted(now[1], now[0])) if now else int(t / 9.4)
            if beat != beat_was and beat_was is not None and not hushed:
                if m == 'CHANT' and beat % 2 == 0:
                    crowd('crowd.chant', 1.4 if finale else 0.9, 1, finale)
                if m == 'FIESTA' and beat % 2:
                    crowd('crowd.clap', 0.6, 1.05, False)
                if m == 'CLAP':
                    crowd('crowd.clap', 0.7, rng.uniform(0.95, 1.05), False)
            beat_was = beat
        y = F.pcm(find('crowd.ambience')[0])
        carry(np.tile(np.asarray(y), (n // len(y) + 1, 1)), t0, env)

    # a limiter in place of the sound card's clipping
    buf *= 0.6
    peak = np.abs(buf).max(1)
    hop = SR // 200
    p = np.array([peak[i:i + hop].max() for i in range(0, n, hop)])
    p = np.array([p[max(0, i - 2):i + 3].max() for i in range(len(p))])
    g, lv = np.ones(len(p)), 1.0
    for i, x in enumerate(p):
        want = min(1.0, 0.95 / max(x, 1e-6))
        lv = want if want < lv else lv + (want - lv) * 0.02
        g[i] = lv
    buf *= np.interp(np.arange(n), np.arange(len(g)) * hop, g)[:, None]
    fade = min(n, SR // 4)
    buf[-fade:] *= np.linspace(1, 0, fade)[:, None]
    with wave.open(out, 'wb') as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(buf, -1, 1) * 32767).astype('<i2').tobytes())
    print('  %s: %.1f s, %d lines, limited %d%% of the time' % (name, n / SR, len(voices), (g < 0.98).mean() * 100))


_WIDTHS = None


def voice_pitch(r):
    """MariachiEntity.voicePitch, from BandRole's widths."""
    global _WIDTHS
    if _WIDTHS is None:
        s = open(os.path.join(JAVA, 'boss/BandRole.java')).read()
        _WIDTHS = [tuple(float(x) for x in re.findall(r'([\d.]+)F', m)) for m in re.findall(r'^    [A-Z_0-9]+\((.*?)\)[,;]', s, re.M)]
    if r == 0:
        return 1.0
    w = _WIDTHS[r][_order()]
    return min(1.14, max(0.84, 1 + (1.08 - w) * 0.55 + (0.03 if r % 2 == 0 else -0.03)))


def _order():
    s = open(os.path.join(JAVA, 'boss/BandRole.java')).read()
    args = [a.split()[-1] for a in re.search(r'BandRole\(([^)]*)\)', s)[1].split(',') if a.split()[0] == 'float']
    return args.index('width')
