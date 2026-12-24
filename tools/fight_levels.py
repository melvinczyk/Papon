"""Loudness of each layer of the clip, second by second (dB): the stadium alone, the music, his voice, all of it.
    python3.11 tools/fight_levels.py [god]"""
import json,sys; sys.path.insert(0,'tools'); scene=(sys.argv+['apology'])[1]
import numpy as np, fight_sound as S, finale_animatic as F
d=json.load(open('build/fight/draw/%s.json'%scene)); n=len(d['camera'])
def m(keep,beds):
    q=dict(d,cues=[c for c in d['cues'] if keep(c)],beds=d['beds'] if beds else [])
    json.dump(q,open('build/fight/draw/%sx.json'%scene,'w'))
    return S.mix(scene+'x',0,n-1)
db=lambda y:[int(round(20*np.log10(np.sqrt((y[i:i+F.SR]**2).mean())+1e-6))) for i in range(0,len(y)-F.SR//2,F.SR)]
v=lambda c:'boss2' in c['sound']; mu=lambda c:c.get('music')
for name,y in (('stadium',m(lambda c:False,True)),('music',m(mu,False)),('voice',m(v,False)),('effects',m(lambda c:not v(c) and not mu(c),False)),('all',m(lambda c:True,True))): print('%-8s'%name,' '.join('%4d'%x if x>-90 else '   .' for x in db(y)), ' peak %.2f'%np.abs(y).max())
