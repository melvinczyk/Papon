"""The fight's cutscenes, looked at: drives the dev client's Retake (src/main/java/.../client/dev/Retake.java).

    ./gradlew runClient -Pretake            (once, left up; needs `./gradlew compileJava takesClasspath` before)
    python3.11 tools/retake.py takes        compile client/fight/{FightTakes,Lens}.java alone and swap them into the running client
    python3.11 tools/retake.py play <scene> play a scene (SCENES) and lay its takes out: run/retake/<scene>/sheet_*.jpg
    python3.11 tools/retake.py do 'cmd ...' 'wait 20' 'shot x'     raw orders
"""
import glob, os, re, subprocess, sys, time
from PIL import Image, ImageDraw

HOME = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIR = os.path.join(HOME, 'run', 'retake')

UP = ['cmd gamemode creative', 'cmd time set 5000', 'cmd weather clear', 'cmd gamerule doDaylightCycle false', 'cmd gamerule doMobSpawning false',
      'cmd gamerule doWeatherCycle false', 'cmd gamerule sendCommandFeedback false', 'clear', 'cmd kill @e[type=!player,type=!papon:papon_boss]']
SAFE = ['cmd gamemode survival', 'cmd effect give @s minecraft:resistance infinite 4 true', 'cmd effect give @s minecraft:regeneration infinite 4 true',
        'cmd effect give @s minecraft:fire_resistance infinite 0 true', 'cmd effect give @s minecraft:saturation infinite 0 true']


def ground(x, z):
    return UP + [f'cmd tp @s {x} 200 {z}', 'wait 60', f'cmd execute positioned {x} 0 {z} positioned over motion_blocking_no_leaves run tp @s ~ ~ ~', 'wait 20'] + SAFE


BOSS = ['cmd execute at @s rotated 0 0 run papon boss']
def lot(x, z):
    r = f'cmd execute positioned {x} 0 {z} positioned over motion_blocking_no_leaves run '
    return UP + [f'cmd tp @s {x} 160 {z}', 'wait 80', r + 'tp @s ~ ~ ~', 'wait 5', 'cmd execute at @s run fill ~-24 ~-4 ~-24 ~24 ~-2 ~24 dirt',
                 'cmd execute at @s run fill ~-24 ~-1 ~-24 ~24 ~-1 ~24 grass_block', 'cmd execute at @s run fill ~-24 ~ ~-24 ~24 ~11 ~24 air',
                 'cmd execute at @s run fill ~-24 ~12 ~-24 ~24 ~22 ~24 air', 'cmd setworldspawn', 'wait 10']


STAGE = lambda n: ['cmd papon bossstate IDLE', 'wait 10', 'cmd data merge entity @e[type=papon:papon_boss,limit=1] {P4Stage:%d}' % n, 'wait 5']


# a fight with the coliseum up: his whole second phase first
ARENA = ground(-2585, -2375) + BOSS + ['wait 60', 'cmd papon bossstate IDLE', 'wait 10']
SCENES = {
    'lots': lot(-2585, -2305) + lot(-2585, -2375),   # once: two level clearings in the plains
    # the truck's window: the vendor found out, unmasked, out of the window and into the fight
    'truck': ground(-2585, -2305) + ['cmd papon escort true', 'cmd execute rotated 0 0 run papon tacoline', 'wait 60', 'cmd papon fraud', 'roll truck', 'until V_INSPECTING 2400', 'until V_EXPOSED 900', 'until ROAR 900', 'wait 60', 'cut'],
    'intro': ground(-2585, -2375) + ['roll intro'] + BOSS + ['until ROAR 600', 'wait 60', 'cut'],
    'p2': ARENA + ['roll p2', 'cmd papon bossstate P2_KNEEL', 'until P2_HYPE 4000', 'until END 900', 'cut'],
    'p3': ['roll p3', 'cmd papon bossstate P3_KNOCKBACK', 'until P3_DANCE 5000', 'until END 600', 'cut'],
    'p3car': ['roll p3car', 'cmd papon bossstate P3_TO_CAR', 'until P3_GO 1500', 'until END 300', 'cut'],
    'p4': ['roll p4', 'cmd papon bossstate P4_FALL', 'until P4_BOW 9000',
           # (the dead's coliseum stands from here on: a set, and a recording, of its own)
           'roll p4b', 'until P4_GOODTIME 5000', 'until END 600', 'cut'],
    # after p4, the fight on: his two breaks, and his end
    'rage': STAGE(2) + ['roll storm', 'cmd papon bossstate P4_RAGE', 'until P4_RAGE 60', 'until END 400', 'cut']
          + ['cmd papon bossstate IDLE', 'wait 10', 'roll end', 'cmd papon bossstate P4_JUICIO', 'until P4_RAGE 60', 'until END 400', 'cut', 'cmd papon bossstate IDLE'],
    'death': ['roll death', 'cmd kill @e[type=papon:papon_boss]', 'until DEATH 60', 'until END 700', 'cut'],
}


def busy():
    try:
        return open(os.path.join(DIR, 'done.txt')).read().strip()
    except OSError:
        return ''


def do(orders, timeout=560):
    os.makedirs(DIR, exist_ok=True)
    if os.path.exists(os.path.join(DIR, 'done.txt')): os.remove(os.path.join(DIR, 'done.txt'))
    tmp = os.path.join(DIR, 'ask.tmp')
    open(tmp, 'w').write('\n'.join(orders) + '\n')
    os.rename(tmp, os.path.join(DIR, 'ask.txt'))
    end = time.time() + timeout
    while time.time() < end:
        if busy(): return busy()
        time.sleep(0.4)
    return 'still at it'


def takes():
    cp = open(os.path.join(HOME, 'build', 'retake.classpath')).read()
    out = os.path.join(HOME, 'build', 'takes')
    os.makedirs(out, exist_ok=True)
    src = [os.path.join(HOME, 'src/main/java/com/groid/papon/client/fight', f) for f in ('FightTakes.java', 'Lens.java')]
    jdk = subprocess.run(['/usr/libexec/java_home', '-v', '17'], capture_output=True, text=True).stdout.strip()
    r = subprocess.run([os.path.join(jdk, 'bin/javac'), '-nowarn', '-proc:none', '-g', '-cp', cp, '-d', out] + src, capture_output=True, text=True)
    if r.returncode: sys.exit(r.stderr)


def sheet(name, cols=6, w=320, per=42):
    """Three pictures a take, two takes a row."""
    for f in glob.glob(os.path.join(DIR, name, 'sheet_*.jpg')): os.remove(f)
    files = sorted(glob.glob(os.path.join(DIR, name, '*.png')))
    rows, n = {}, 0
    for f in files: rows.setdefault(re.sub(r'_\d\.png$', '', os.path.basename(f)), []).append(f)
    h, cells = w * 9 // 16, []
    for k, l in rows.items(): cells += [(k, l[i] if i < len(l) else None) for i in range(3)]
    for i in range(0, len(cells), per):
        part = cells[i:i + per]
        im = Image.new('RGB', (cols * w, -(-len(part) // cols) * (h + 14)), 'white')
        d = ImageDraw.Draw(im)
        for j, (k, f) in enumerate(part):
            x, y = j % cols * w, j // cols * (h + 14)
            if f: im.paste(Image.open(f).convert('RGB').resize((w, h)), (x, y + 14))
            if j % 3 == 0: d.text((x + 3, y + 1), k, fill='black')
        n += 1
        im.save(os.path.join(DIR, name, f'sheet_{n}.jpg'), quality=82)
        print(os.path.join(DIR, name, f'sheet_{n}.jpg'))


def play(name):
    rolls = [o.split()[1] for o in SCENES[name] if o.startswith('roll ')]
    for r in rolls:
        for f in glob.glob(os.path.join(DIR, r, '*.*')): os.remove(f)
    print(do(SCENES[name], 900))
    time.sleep(1)
    for r in rolls:
        sheet(r)



if __name__ == '__main__':
    a = sys.argv[1:]
    if a[0] == 'takes':
        takes()
        print(do(['reload'], 20))
    elif a[0] == 'play':
        for n in a[1:]: play(n)
    elif a[0] == 'sheet': sheet(a[1])
    elif a[0] == 'do': print(do(a[1:]))
