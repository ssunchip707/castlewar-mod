"""사용: python3 build.py <모델모듈> <출력폴더> [격자크기]
출력: <id>.geo.json, <id>.png, <id>.animation.json, preview.png"""
import sys, os, time, json, importlib
import numpy as np
from PIL import Image, ImageDraw
from sculpt import voxelize, clean_voxels, build_boxes, bake, export_geo, render
from anime_shader import make_shader
import anims  # 같은 폴더

name, out = sys.argv[1], sys.argv[2]
vs = float(sys.argv[3]) if len(sys.argv) > 3 else 0.5
os.makedirs(out, exist_ok=True)
mod = importlib.import_module(name)
S = mod.S
t = time.time()
solid, bidx, names, org = voxelize(S, *mod.BOUNDS, vs, mod.bone_of)
solid, bidx = clean_voxels(solid, bidx)
boxes = build_boxes(solid, bidx, names, org, vs)
for b in boxes:
    b.dens = mod.DENS.get(b.bone, mod.DEFAULT_DENS)
print('boxes', len(boxes), 'faces', sum(len(b.faces) for b in boxes), f'{time.time()-t:.1f}s')
tex, th = bake(boxes, getattr(mod, 'TEX_W', 1024), make_shader(S, mod.PAL, mod.paint, interior=mod.interior))
print('tex', getattr(mod, 'TEX_W', 1024), th, f'{time.time()-t:.1f}s')
tex.save(os.path.join(out, name + '.png'))
export_geo(os.path.join(out, name + '.geo.json'), name, S.bones, boxes, getattr(mod, 'TEX_W', 1024), th)
json.dump(anims.humanoid(name), open(os.path.join(out, name + '.animation.json'), 'w'), indent=1)
# 미리보기
views = [render(boxes, tex, yaw=y, size=800, mc_light=False) for y in (0, 35, 90, 160)]
lo = np.min([b.lo for b in boxes], 0); hi = np.max([b.hi for b in boxes], 0)
fc, fh = mod.FACE_VIEW
face = render(boxes, tex, yaw=20, pitch=4, size=800, center=np.asarray(fc, float), height=fh, mc_light=False)
sheet = Image.new('RGB', (800 * 5, 800))
for i, im in enumerate(views + [face]):
    sheet.paste(im, (i * 800, 0))
sheet.save(os.path.join(out, 'preview.png'))
import pickle
pickle.dump((boxes, tex), open(os.path.join(out, 'boxes.pkl'), 'wb'))
