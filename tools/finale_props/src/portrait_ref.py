"""The portrait's reference: Ascended Papon (papon_ascended, rest pose, wings open) rendered by Blockbench from the front,
a little above, for tools/finale_props/src/portrait.js (codixel) to turn into the photo on his ofrenda."""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', '..'))
import bb_preview as b

b.ANIM_FILES['papon_ascended'] = None
# his props and phase-four parts stay out of the photo (the animations pin them away in game)
os.environ['BB_HIDE'] = ','.join(['blush', 'sweat', 'tears', 'blood', 'hand_blood', 'bottle', 'handle', 'big_spatula', 'molotov',
                                  'comal', 'cleaver_r', 'cleaver_l', 'tortilla', 'brick', 'tot', 'potato_gun', 'lighter', 'keys',
                                  'torch', 'salt_shaker', 'giant_shaker', 'p3_guitar', 'p3_guitar_carry', 'spirit_hammer', 'scar',
                                  'lid_r', 'lid_l'])
b.open_model('papon_ascended')
vid = b.ensure_view(w=900, h=900)
im = b.shot(vid, [0, 22, -118], [0, 18, 0])
out = os.path.join(HERE, '..', 'portrait_ref.png')
im.save(out)
print(out)
