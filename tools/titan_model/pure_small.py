"""소형 거인 (pure_small): 키 64px(=4블럭). 멍한 작은 눈, 귀까지 찢어진 미소, 마른 근육질 남성 체형."""
import math, sys, os
import numpy as np
from geo import Model, euler, align_y, ry, rx, rz, render
import shading

OUT = sys.argv[1] if len(sys.argv) > 1 else '/tmp/titan'
os.makedirs(OUT, exist_ok=True)

m = Model('pure_small', tex_w=512, dens=3.0)
HEADD = 6.0   # 머리 텍셀 밀도 (얼굴 디테일)

# ------------------------------------------------------------ 뼈대
m.bone('root', None, (0, 0, 0))
m.bone('body', 'root', (0, 30, 0.5))
m.bone('head', 'body', (0, 50.5, -0.2))
m.bone('jaw', 'head', (0, 54.6, -0.5))
m.bone('nape', 'body', (0, 51.5, 2.8))
m.bone('right_arm', 'body', (7.6, 47.8, 0.4))
m.bone('right_hand', 'right_arm', (10.1, 27.6, -0.4))
m.bone('left_arm', 'body', (-7.6, 47.8, 0.4))
m.bone('left_hand', 'left_arm', (-10.1, 27.6, -0.4))
m.bone('right_leg', 'body', (3.4, 30.5, 0.5))
m.bone('left_leg', 'body', (-3.4, 30.5, 0.5))

# ------------------------------------------------------------ 몸통 (살짝 앞으로 숙임)
lean = -0.06  # y 가 올라갈수록 z 가 앞으로(-)
def tz(y, z=0.0):
    return z + (y - 30) * lean

torso = [  # (y0, y1, 반폭, 반깊이, z오프셋)
    (26.8, 31.5, 5.6, 3.6, 0.6),
    (31.0, 35.5, 5.3, 3.8, 0.2),   # 아랫배
    (35.0, 39.0, 5.0, 3.5, 0.3),   # 허리
    (38.5, 43.5, 5.8, 3.8, 0.3),   # 갈비
    (43.0, 47.6, 6.6, 3.7, 0.4),   # 가슴
    (47.0, 49.4, 5.4, 3.0, 0.7),   # 어깨 윗부분
]
for y0, y1, hw, hd, zo in torso:
    A = (0, y0, tz(y0, zo)); B = (0, y1, tz(y1, zo))
    m.round_seg('body', A, B, (hw, hd), (hw, hd), slices=1)
# 목
m.round_seg('body', (0, 48.6, tz(48.6, 0.9)), (0, 53.0, tz(53, 0.6)), (2.3, 2.3), (2.0, 2.1), slices=1)
# 승모근 (목→어깨 경사)
for sx in (1, -1):
    m.box('body', (sx * 3.9, 48.9, tz(48.9, 1.1)), (5.6, 2.2, 3.8), euler(0, 0, -sx * 20))
# 가슴 근육
for sx in (1, -1):
    m.blob('body', (sx * 3.1, 44.8, tz(44.8, -3.0)), (2.9, 1.9, 1.0), euler(8, sx * 10, sx * 6))
    m.mark('nipple', (sx * 3.4, 44.0, tz(44, -4.05)), 0.45)
# 배 (살짝 볼록)
m.blob('body', (0, 33.6, tz(33.6, -3.1)), (4.0, 2.6, 0.9))
m.mark('navel', (0, 34.6, tz(34.6, -4.05)), 0.4)
# 견갑골 / 엉덩이
for sx in (1, -1):
    m.blob('body', (sx * 3.2, 44.3, tz(44.3, 3.6)), (2.4, 2.6, 0.7), euler(-6, 0, sx * 8))
    m.blob('body', (sx * 2.7, 28.8, 3.7), (2.7, 2.6, 1.2))
# 사타구니 (단순한 덮개, 불룩하지 않게)
m.box('body', (0, 27.6, -2.6), (4.2, 2.6, 2.0), euler(-8, 0, 0))

# ------------------------------------------------------------ 머리
H = 'head'
J = 'jaw'
FACE = 10.0
fz = -5.6   # 얼굴 앞면
MOUTH_W = 3.9
def mouth_y(x):
    return 54.6 + 0.95 * (x / MOUTH_W) ** 2
m.face = {'fz': fz, 'mouth_w': MOUTH_W, 'mouth_y': mouth_y, 'eyes': [(1.85, 57.6), (-1.85, 57.6)]}
# 두개골: 앞은 평평한 얼굴, 뒤/위는 둥글게
m.box(H, (0, 58.2, -1.0), (9.0, 7.2, 9.2), dens=FACE)
m.box(H, (0, 58.8, -0.65), (7.6, 8.4, 9.5), dens=HEADD)
m.box(H, (0, 58.4, -0.4), (8.4, 6.4, 9.8), dens=HEADD)
# 광대 / 눈썹뼈 / 코
for sx in (1, -1):
    m.box(H, (sx * 3.0, 56.2, fz - 0.22), (2.3, 1.3, 0.7), dens=FACE)
m.box(H, (0, 58.65, fz - 0.3), (7.6, 0.9, 0.9), euler(-10, 0, 0), dens=FACE)
for sx in (1, -1):
    m.box(H, (sx * 1.85, 57.6, fz - 0.06), (1.4, 0.8, 0.2), dens=14, mat='eye')
m.box(H, (0, 57.05, fz - 0.45), (1.1, 2.1, 1.0), euler(-14, 0, 0), dens=FACE)
m.box(H, (0, 55.85, fz - 0.75), (1.7, 1.0, 1.2), euler(-5, 0, 0), dens=FACE, tag='nose')
m.mark('red', (0, 55.9, fz - 1.3), 1.0)
for sx in (1, -1):
    m.mark('red', (sx * 2.9, 55.7, fz - 0.4), 1.4)
# 귀
for sx in (1, -1):
    m.box(H, (sx * 4.75, 57.0, -0.4), (0.8, 2.4, 1.7), euler(0, sx * 12, 0), dens=HEADD, tag='ear')
    m.mark('red', (sx * 4.9, 57.0, -0.4), 1.2)
# 입 안 (턱 벌리면 보임)
m.box(H, (0, 54.4, -4.2), (7.2, 1.8, 2.6), mat='mouth', dens=HEADD)
# 입술: 입선을 따라 (윗입술은 머리, 아랫입술은 턱)
segs = 8
for i in range(segs):
    x0 = -MOUTH_W - 0.2 + i * (2 * MOUTH_W + 0.4) / segs
    x1 = x0 + (2 * MOUTH_W + 0.4) / segs
    xm = (x0 + x1) / 2
    slope = math.degrees(math.atan2(mouth_y(x1) - mouth_y(x0), x1 - x0))
    w = (x1 - x0) / math.cos(math.radians(slope)) + 0.08
    m.box(H, (xm, mouth_y(xm) + 0.95, fz - 0.12), (w, 0.42, 0.3), euler(0, 0, slope), dens=FACE, tag='lip')
    m.box(J, (xm, mouth_y(xm) - 0.98, fz - 0.12), (w, 0.42, 0.3), euler(0, 0, slope), dens=FACE, tag='lip')
# 아래턱
m.box(J, (0, 52.6, -1.6), (8.2, 4.0, 8.0), dens=FACE)
m.box(J, (0, 51.5, fz - 0.25), (3.6, 2.2, 0.9), euler(8, 0, 0), dens=FACE)
for sx in (1, -1):
    m.box(J, (sx * 3.3, 52.2, -2.6), (1.6, 2.6, 5.4), euler(0, -sx * 10, sx * 6), dens=HEADD)
# 머리카락 (짧고 부스스)
HAIR = 'hair'
m.box(H, (0, 61.9, -0.5), (8.3, 2.7, 10.5), mat=HAIR, dens=HEADD)
m.box(H, (0, 62.7, -0.4), (6.6, 1.4, 8.6), mat=HAIR, dens=HEADD)
m.box(H, (0, 59.2, 4.1), (8.1, 5.6, 1.0), mat=HAIR, dens=HEADD)
for sx in (1, -1):
    m.box(H, (sx * 4.55, 60.2, 0.2), (0.6, 2.6, 7.6), mat=HAIR, dens=HEADD)
for (x, y, z, a, b, c) in [(-2.2, 62.9, -4.2, 25, -8, 12), (1.6, 63.1, -3.6, 20, 10, -10), (-3.9, 62.2, 1.8, -20, 0, 18), (3.9, 62.4, 0.8, -15, 0, -20), (0.5, 63.5, 1.8, -25, 20, 0), (-1.5, 61.5, 4.4, -35, 0, 8)]:
    m.box(H, (x, y, z), (2.6, 1.3, 1.4), euler(a, b, c), mat=HAIR, dens=HEADD)

# ------------------------------------------------------------ 팔 (오른쪽 만들고 거울)
RA, RH = 'right_arm', 'right_hand'
sh = np.array([7.6, 47.6, 0.6]); el = np.array([9.5, 37.4, 1.0]); wr = np.array([10.1, 27.8, -0.2])
m.blob(RA, sh + (0.3, -0.6, -0.2), (2.4, 2.6, 2.4), euler(0, 0, -12))            # 어깨 삼각근
m.round_seg(RA, sh + (0, -1.2, 0), el, (2.0, 2.1), (1.55, 1.65), slices=2)       # 위팔
m.blob(RA, sh + (el - sh) * 0.45 + (0, 0, -1.0), (1.4, 2.6, 1.0), align_y(el - sh))  # 이두
m.blob(RA, el + (0, 0, 0.2), (1.6, 1.4, 1.6))                                    # 팔꿈치
m.mark('red', el + (0, 0, 1.4), 1.3)
m.round_seg(RA, el, wr, (1.65, 1.6), (1.15, 0.95), slices=2)                      # 아래팔
m.blob(RA, el + (wr - el) * 0.28 + (0.3, 0, -0.5), (1.5, 2.2, 1.2), align_y(wr - el))  # 아래팔 근육
# 손: 손바닥이 몸쪽(-x)을 봄
hand_dir = np.array([0.08, -1, -0.12]); hand_dir /= np.linalg.norm(hand_dir)
Rh = align_y(-hand_dir)  # 로컬 +y = 팔 쪽(위), 로컬 -y = 손끝
palm_c = wr + hand_dir * 1.9
m.box(RH, palm_c, (1.1, 3.5, 2.7), Rh)
m.mark('red', palm_c + (0.4, -1.2, 0), 1.4)
for k in range(4):
    zoff = -1.0 + k * 0.68
    base = palm_c + hand_dir * 1.7 + Rh @ np.array([0.0, 0.0, zoff])
    l1 = 1.55 - abs(k - 1.3) * 0.18
    d1 = hand_dir + np.array([-0.18, 0, 0]); d1 /= np.linalg.norm(d1)
    m.box(RH, base + d1 * l1 / 2, (0.62, l1 + 0.2, 0.58), align_y(-d1))
    d2 = hand_dir + np.array([-0.55, 0, 0]); d2 /= np.linalg.norm(d2)
    p2 = base + d1 * l1
    l2 = l1 * 0.85
    m.box(RH, p2 + d2 * l2 / 2, (0.56, l2 + 0.15, 0.52), align_y(-d2), tag='fingertip')
# 엄지
tb = palm_c + Rh @ np.array([-0.3, 0.6, -1.4])
td = np.array([-0.45, -0.7, -0.55]); td /= np.linalg.norm(td)
m.box(RH, tb + td * 0.9, (0.7, 1.9, 0.7), align_y(-td))
m.box(RH, tb + td * 2.2, (0.62, 1.1, 0.62), align_y(-(td + np.array([-0.3, 0, 0]))), tag='fingertip')

# ------------------------------------------------------------ 다리
RL = 'right_leg'
hp = np.array([3.3, 30.0, 0.5]); kn = np.array([3.7, 16.4, -0.4]); an = np.array([3.9, 3.0, 0.9])
m.round_seg(RL, hp + (0, 1.5, 0), kn, (2.9, 3.1), (2.0, 2.2), slices=2)              # 허벅지
m.blob(RL, hp + (kn - hp) * 0.42 + (0.2, 0, -1.5), (2.1, 3.6, 1.1), align_y(kn - hp))  # 대퇴사두
m.blob(RL, hp + (kn - hp) * 0.45 + (-1.3, 0, 0.2), (1.1, 3.4, 1.8), align_y(kn - hp))  # 안쪽 허벅지
m.blob(RL, kn + (0, 0.2, -1.4), (1.3, 1.3, 0.8))                                       # 무릎뼈
m.mark('red', kn + (0, 0.2, -2.0), 1.6)
m.round_seg(RL, kn, an, (2.0, 2.1), (1.2, 1.3), slices=2)                               # 정강이
m.blob(RL, kn + (an - kn) * 0.3 + (0, 0, 1.3), (1.7, 3.0, 1.3), align_y(an - kn))       # 종아리
# 발
m.blob(RL, an + (0, -0.2, 0), (1.2, 1.1, 1.3))                                          # 발목
m.box(RL, (3.9, 1.0, -1.4), (3.2, 2.0, 7.6), euler(3, 0, 0))                            # 발등
m.box(RL, (3.9, 0.7, 2.0), (2.6, 1.4, 1.8))                                             # 뒤꿈치
m.box(RL, (4.0, 0.6, -5.6), (3.5, 1.2, 1.6), tag='toes')                                # 발가락
m.mark('red', (4.0, 0.6, -6.3), 1.0)

m.mirror_x({'right_arm': 'left_arm', 'right_hand': 'left_hand', 'right_leg': 'left_leg'})
for name in list(m.marks):
    pass

print('cubes', len(m.cubes))
m.bake(shading.make_shader(skin=(214, 158, 128), hair=(70, 46, 32), seed=7))
m.texture.save(os.path.join(OUT, 'pure_small.png'))
m.export_geo(os.path.join(OUT, 'pure_small.geo.json'), 'pure_small')
print('tex', m.tex_w, m.tex_h)
import pickle
m.face = None
with open(os.path.join(OUT, 'pure_small.pkl'), 'wb') as fp:
    pickle.dump(m, fp)
