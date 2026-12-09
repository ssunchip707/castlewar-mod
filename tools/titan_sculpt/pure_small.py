"""소형 무구 거인 (pure_small) 모양: 키 64px(=4블럭).
애니메이션 속 4m급 거인: 큰 머리, 통통하고 구부정한 몸, 성별 없는 매끈한 몸, 귀까지 찢어진 미소, 초점 없는 큰 눈.
"""
import numpy as np
from sculpt import Sculpt, ellipsoid, ellipsoid_rot, sphere, cone, box, halfspace, rot, smax

S = Sculpt('pure_small')
S.mirror = {'right_arm': 'left_arm', 'right_hand': 'left_hand', 'right_leg': 'left_leg', 'body': 'body', 'head': 'head'}

# ------------------------------------------------------------------ 뼈 (애니메이션 피벗)
SH = np.array([9.1, 46.4, 0.8])     # 어깨 관절
EL = np.array([10.9, 35.4, 1.8])    # 팔꿈치
WR = np.array([11.8, 26.0, 0.4])    # 손목
HP = np.array([3.7, 30.5, 0.6])     # 고관절
KN = np.array([4.1, 16.0, -0.3])    # 무릎
AN = np.array([4.3, 3.4, 0.9])      # 발목
NECK = np.array([0, 50.6, 0.2])
JAWP = np.array([0, 54.4, -0.6])

S.bone('root', None, (0, 0, 0))
S.bone('body', 'root', (0, 30.5, 0.6))
S.bone('head', 'body', NECK)
S.bone('jaw', 'head', JAWP)
S.bone('nape', 'body', (0, 52.0, 3.2))
S.bone('right_arm', 'body', SH)
S.bone('right_hand', 'right_arm', WR)
S.bone('left_arm', 'body', SH * (-1, 1, 1))
S.bone('left_hand', 'left_arm', WR * (-1, 1, 1))
S.bone('right_leg', 'body', HP)
S.bone('left_leg', 'body', HP * (-1, 1, 1))

M = lambda s, v: np.asarray(v, float) * (s, 1, 1)

# ------------------------------------------------------------------ 몸통 (통통, 살짝 구부정)
S.add('pelvis', 'body', ellipsoid((0, 30.2, 0.6), (6.7, 4.6, 4.5)), k=1.5)
S.add('belly', 'body', ellipsoid((0, 35.0, -0.5), (6.5, 5.6, 5.0)), k=2.0)
S.add('ribs', 'body', ellipsoid((0, 41.8, 0.4), (7.0, 6.4, 4.6)), k=2.0)
S.add('chest', 'body', ellipsoid((0, 45.0, 0.6), (8.0, 3.7, 4.1)), k=1.6)
S.add_mirrored('pec', 'body', lambda s: ellipsoid_rot(M(s, (3.3, 44.6, -2.3)), (3.6, 2.3, 1.3), rot(-4, s * 12, 0)), k=1.4)
S.add_mirrored('butt', 'body', lambda s: sphere(M(s, (2.9, 29.2, 3.0)), 3.3), k=1.2)
S.add_mirrored('love', 'body', lambda s: ellipsoid(M(s, (5.0, 33.8, 0.4)), (1.6, 2.8, 3.4)), k=1.6)
S.add_mirrored('trap', 'body', lambda s: cone(M(s, (1.5, 50.0, 1.6)), M(s, (7.0, 47.4, 1.0)), 2.2, 1.8), k=1.4)
S.add_mirrored('delt', 'body', lambda s: ellipsoid(M(s, SH + (0.3, 0.4, -0.2)), (2.9, 3.0, 3.0)), k=1.0)
S.add_mirrored('lat', 'body', lambda s: ellipsoid_rot(M(s, (4.8, 42.0, 2.0)), (2.4, 4.2, 2.4), rot(0, 0, s * 12)), k=1.5)
S.add_mirrored('blade', 'body', lambda s: ellipsoid_rot(M(s, (3.0, 44.6, 3.6)), (2.6, 2.6, 1.2), rot(0, 0, s * 10)), k=1.2)
S.add('neck', 'body', cone((0, 46.5, 1.2), (0, 53.0, 0.0), 3.0, 2.6), k=1.2)
S.add_mirrored('sterno', 'body', lambda s: cone(M(s, (1.0, 47.4, -1.8)), M(s, (2.4, 52.0, 0.4)), 0.8, 0.7), k=0.8)

# ------------------------------------------------------------------ 머리 (몸에 비해 큼)
HC = np.array([0, 58.0, -0.6])
S.add('cranium', 'head', ellipsoid(HC + (0, 0.6, 0.9), (6.3, 6.3, 6.5)), k=1.0)
S.add('face', 'head', ellipsoid(HC + (0, -2.2, -1.9), (5.6, 5.0, 4.8)), k=1.6)
S.add('jawbone', 'jaw', ellipsoid(HC + (0, -5.2, -2.0), (4.9, 2.7, 3.9)), k=1.4)
S.add('chin', 'jaw', ellipsoid(HC + (0, -6.0, -4.6), (2.4, 1.6, 1.5)), k=1.0)
S.add_mirrored('cheek', 'head', lambda s: sphere(M(s, HC + (3.3, -2.0, -4.6)), 1.9), k=1.2)
S.add('brow', 'head', ellipsoid(HC + (0, 1.7, -5.7), (4.9, 1.05, 1.3)), k=1.0)
S.add('nose', 'head', cone(HC + (0, 0.9, -6.7), HC + (0, -1.7, -7.5), 0.7, 1.05), k=0.6)
S.add_mirrored('nostril', 'head', lambda s: sphere(M(s, HC + (0.95, -1.8, -7.1)), 0.8), k=0.4)
S.add_mirrored('ear', 'head', lambda s: ellipsoid_rot(M(s, HC + (6.1, -0.6, 0.8)), (0.8, 1.9, 1.3), rot(0, s * -15, 0)), k=0.6, line=True)
S.sub_mirrored('socket', 'head', lambda s: ellipsoid(M(s, HC + (2.3, 0.1, -7.0)), (1.5, 1.0, 1.4)), k=0.6)
# 머리카락: 정수리~뒤통수만 덮는 짧은 덥수룩한 머리
def hair_f(P):
    d = ellipsoid(HC + (0, 1.6, 1.3), (6.75, 5.9, 6.95))(P)
    ang = np.arctan2(P[:, 0], P[:, 2] - HC[2])
    rag = 0.9 * np.sin(ang * 9) + 0.5 * np.sin(ang * 21 + 1.0)       # 들쭉날쭉한 끝
    d = smax(d, (HC[1] - 0.6 + rag) - P[:, 1], 0.3)                    # 아래쪽 자르기
    bang = 0.8 * np.sin(P[:, 0] * 1.9) + 0.45 * np.sin(P[:, 0] * 4.3 + 0.5)
    d = smax(d, -(P[:, 2] - (HC[2] - 4.6)) - (P[:, 1] - HC[1] - 3.0 + bang) * 0.9, 0.3)  # 앞머리선
    return d
S.add('hair', 'head', hair_f, k=0.3, mat='hair')

# ------------------------------------------------------------------ 팔 (오른쪽, 왼쪽은 거울)
S.add_mirrored('uarm', 'right_arm', lambda s: cone(M(s, SH), M(s, EL), 2.7, 2.05), k=0.8)
S.add_mirrored('bicep', 'right_arm', lambda s: ellipsoid_rot(M(s, SH + (EL - SH) * 0.5 + (0, 0, -0.8)), (1.7, 3.6, 1.6), rot(0, 0, s * 9)), k=0.8)
S.add_mirrored('tricep', 'right_arm', lambda s: ellipsoid_rot(M(s, SH + (EL - SH) * 0.42 + (0.2, 0, 1.0)), (1.6, 3.6, 1.5), rot(0, 0, s * 9)), k=0.8)
S.add_mirrored('elbow', 'right_arm', lambda s: sphere(M(s, EL + (0, 0, 0.5)), 1.7), k=0.8, line=True)
S.add_mirrored('farm', 'right_arm', lambda s: cone(M(s, EL), M(s, WR), 2.05, 1.4), k=0.8)
S.add_mirrored('farm_m', 'right_arm', lambda s: ellipsoid_rot(M(s, EL + (WR - EL) * 0.3 + (0.3, 0, -0.3)), (1.5, 3.0, 1.6), rot(0, 0, s * 5)), k=0.8)
# 손: 손바닥이 몸쪽을 봄, 손가락 살짝 굽음
HD = np.array([0.06, -1, -0.05]); HD /= np.linalg.norm(HD)
PALM = WR + HD * 2.2
S.add_mirrored('wrist', 'right_hand', lambda s: ellipsoid(M(s, WR + HD * 0.4), (1.0, 1.0, 1.4)), k=0.6)
S.add_mirrored('palm', 'right_hand', lambda s: ellipsoid(M(s, PALM), (1.05, 2.1, 1.85)), k=0.6)
for i, zo in enumerate((-1.25, -0.42, 0.42, 1.2)):
    L = 3.1 - abs(i - 1.4) * 0.35
    a = PALM + HD * 1.7 + np.array([0, 0, zo])
    b = a + np.array([-0.55, -L, -0.1])
    S.add_mirrored(f'finger{i}', 'right_hand', (lambda a, b: (lambda s: cone(M(s, a), M(s, b), 0.5, 0.42)))(a, b), k=0.3, line=True)
TB = PALM + np.array([-0.6, 0.6, -1.5])
S.add_mirrored('thumb', 'right_hand', lambda s: cone(M(s, TB), M(s, TB + (-0.7, -2.4, -0.9)), 0.62, 0.48), k=0.4, line=True)

# ------------------------------------------------------------------ 다리
S.add_mirrored('thigh', 'right_leg', lambda s: cone(M(s, HP + (0, 1.0, 0)), M(s, KN), 3.9, 2.5), k=1.0)
S.add_mirrored('quad', 'right_leg', lambda s: ellipsoid(M(s, HP + (KN - HP) * 0.45 + (0.3, 0, -1.3)), (2.6, 5.2, 2.0)), k=1.0)
S.add_mirrored('inthigh', 'right_leg', lambda s: ellipsoid(M(s, HP + (KN - HP) * 0.35 + (-1.2, 0, 0.3)), (2.0, 4.8, 2.6)), k=1.0)
S.add_mirrored('knee', 'right_leg', lambda s: ellipsoid(M(s, KN + (0, 0.3, -1.3)), (1.5, 1.6, 1.0)), k=0.7, line=True)
S.add_mirrored('shin', 'right_leg', lambda s: cone(M(s, KN), M(s, AN), 2.4, 1.45), k=0.8)
S.add_mirrored('calf', 'right_leg', lambda s: ellipsoid(M(s, KN + (AN - KN) * 0.3 + (0, 0, 1.2)), (2.0, 3.6, 1.7)), k=0.9)
def foot(s):
    d = cone(M(s, AN + (0, -1.6, 0.4)), M(s, (4.7, 1.2, -5.6)), 1.8, 1.45, squash=('y', 0.75))
    d2 = ellipsoid(M(s, (4.3, 1.3, 1.4)), (1.5, 1.4, 1.7))
    d3 = ellipsoid(M(s, (4.75, 1.0, -6.0)), (2.1, 1.05, 1.5))
    def f(P):
        from sculpt import smin
        v = smin(smin(d(P), d2(P), 0.8), d3(P), 0.6)
        return smax(v, -P[:, 1], 0.2)   # 바닥 평평하게
    return f
S.add_mirrored('foot', 'right_leg', foot, k=0.8)
S.add_mirrored('ankle', 'right_leg', lambda s: ellipsoid(M(s, AN), (1.5, 1.4, 1.5)), k=0.6)


def bone_of(P, grp):
    """그룹 이름 → 뼈 이름. 턱은 입선 아래 앞쪽만."""
    grp = grp.copy()
    x, y, z = P[:, 0], P[:, 1], P[:, 2]
    mouth = JAWP[1] - 0.3 + 0.06 * x * x
    hd = (grp == 'head') | (grp == 'jaw')
    jaw = hd & (y < mouth) & (z < 1.2) & (y < 54.8)
    grp[hd] = 'head'
    grp[jaw] = 'jaw'
    return grp


BOUNDS = ((-17, 0, -11), (17, 66, 11))


# ================================================================== 색과 그림
from anime_shader import Palette, ellipse_val, poly_dist, curve, hexc
PAL = Palette(lit='#f2c7ab', shade='#c98a78', deep='#9a5c55', line='#5a2e2a', blush='#e8907e',
              hair_lit='#5a4032', hair_shade='#3a281f', hair_line='#1e130e')
WHITE = hexc('#efe6d2'); WHITE_SH = hexc('#c9bba4'); TEETH = hexc('#ece2c8'); TEETH_SH = hexc('#c4b496')
MOUTH_IN = hexc('#5c1f22'); PUPIL = hexc('#1a1210')
EYE = [(2.35, 58.05)]
GRIN_W = 4.7


def grin_mid(x):
    return JAWP[1] - 0.3 + 0.06 * x * x


def grin_h(x):
    return 0.95 * np.sqrt(np.clip(1 - (x / GRIN_W) ** 2, 0, 1)) ** 0.8


def paint(Q, n, col, c):
    x, y, z = Q[:, 0], Q[:, 1], Q[:, 2]
    ax = np.abs(x)
    lit = c['lit'][:, None]
    front = (z < HC[2] - 3.0) & (y > 50.5) & (y < 61) & ~c['hair']
    LINE = PAL.line[None]

    def put(mask, color, a=1.0):
        nonlocal col
        col = np.where(mask[:, None], np.asarray(color)[None] * a + col * (1 - a) if np.ndim(color) == 1 else color * a + col * (1 - a), col)

    # 볼/코/귀/관절 홍조
    blush = np.zeros(len(Q))
    for cx, cy, cz, r in ((3.4, 55.9, -5.6, 1.5), (0, 56.3, -7.6, 0.9), (6.1, 57.4, 0.2, 1.4), (10.5, 35.4, 2.6, 1.4), (4.1, 16.3, -2.2, 1.6), (11.6, 21.5, 0, 1.5)):
        dd = np.sqrt((ax - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2)
        blush = np.maximum(blush, np.clip(1 - dd / r, 0, 1))
    col = col * (1 - 0.35 * blush[:, None]) + PAL.blush[None] * 0.35 * blush[:, None]

    # ---- 눈: 크고 둥근 흰자, 아주 작은 눈동자, 굵은 윗눈꺼풀선, 눈 밑 다크서클
    ex, ey = EYE[0]
    e = ellipse_val(ax, y, ex, ey, 1.45, 0.95, ang=-0.08)
    eye_in = front & (e < 1.0)
    wcol = np.where(lit > 0.5, WHITE[None], WHITE_SH[None])
    # 위쪽은 눈꺼풀 그늘
    wcol = np.where(((y - ey) > 0.45)[:, None], WHITE_SH[None], wcol)
    put(eye_in, wcol)
    # 눈동자 (시선이 살짝 어긋남: 오른눈 바깥, 왼눈 정면)
    px = np.where(x > 0, ex + 0.25, ex - 0.05)
    pup = np.hypot(ax - px, y - (ey - 0.05))
    put(front & (pup < 0.36), PUPIL)
    put(front & (pup < 0.13) & (pup > 0.0) & (np.hypot(ax - px + 0.12, y - ey - 0.08) < 0.1), WHITE)
    # 테두리
    put(front & (e >= 0.92) & (e < 1.16) & (y > ey - 0.9), LINE)
    put(front & (e >= 1.0) & (e < 1.3) & (y > ey + 0.25), LINE)          # 윗눈꺼풀 굵게
    # 쌍꺼풀/눈 밑 주름
    e2 = ellipse_val(ax, y, ex, ey + 0.1, 1.75, 1.35, ang=-0.08)
    put(front & (np.abs(e2 - 1) < 0.06) & (y > ey + 0.6) & (ax > ex - 1.1), LINE, 0.8)
    e3 = ellipse_val(ax, y, ex + 0.1, ey - 0.15, 1.6, 1.45, ang=-0.1)
    put(front & (np.abs(e3 - 1) < 0.05) & (y < ey - 0.95) & (np.abs(ax - ex) < 1.1), LINE, 0.7)

    # ---- 코: 콧구멍과 콧방울
    for s in (1, -1):
        nos = ellipse_val(x, y, s * 0.75, 56.05, 0.36, 0.2, ang=s * 0.3)
        put(front & (nos < 1) & (n[:, 1] < 0.5), LINE)
    wing = poly_dist(ax, y, [(1.25, 56.9), (1.55, 56.4), (1.35, 55.95), (0.95, 55.85)])
    put(front & (wing < 0.09), LINE, 0.85)

    # ---- 귀까지 찢어진 미소: 이빨이 드러난 초승달 입
    mid = grin_mid(x); h = grin_h(x)
    up = mid + h * 0.95; lo = mid - h * 0.8
    in_mouth = (ax < GRIN_W) & (y < up) & (y > lo) & (z < HC[2] - 2.0)
    tcol = np.where(lit > 0.5, TEETH[None], TEETH_SH[None])
    put(in_mouth, tcol)
    # 이빨 사이 선: 가운데는 넓고 옆으로 갈수록 촘촘
    xi = np.sign(x) * np.sqrt(ax) * 2.3
    sep = np.abs(xi - np.round(xi)) < 0.07 * (1 + ax * 0.08)
    put(in_mouth & sep, LINE, 0.75)
    # 위아래 이 사이 (잇몸 그늘)
    put(in_mouth & (np.abs(y - mid) < 0.14), MOUTH_IN)
    # 입술 윤곽
    edge = (ax < GRIN_W + 0.25) & (z < HC[2] - 2.0) & (((y >= up) & (y < up + 0.2)) | ((y <= lo) & (y > lo - 0.22)))
    put(edge, LINE)
    # 입꼬리 끝과 볼 주름
    for s in (1, -1):
        cx = s * GRIN_W
        corner = poly_dist(x, y, [(s * (GRIN_W - 0.4), grin_mid(GRIN_W - 0.4)), (cx + s * 0.35, grin_mid(GRIN_W) + 0.15), (cx + s * 0.55, grin_mid(GRIN_W) + 0.75)])
        put((z < HC[2] - 1.0) & (corner < 0.1) & (y > 50), LINE)
        fold = poly_dist(x, y, [(s * 1.5, 56.6), (s * 2.6, 56.0), (s * 3.6, 55.6), (s * 4.3, 55.6)])
        put(front & (fold < 0.08), LINE, 0.8)
    # 턱 끝 선
    chin = ellipse_val(x, y, 0, 51.7, 1.6, 0.6)
    put(front & (np.abs(chin - 1) < 0.08) & (y < 51.8), LINE, 0.6)

    # ---- 몸 선: 쇄골, 배꼽, 갈비 살짝
    bodyf = (z < -1.0) & ~c['hair']
    for s in (1, -1):
        cl = poly_dist(x, y, [(s * 1.4, 49.3), (s * 3.5, 49.6), (s * 5.6, 49.3), (s * 6.8, 48.6)])
        put(bodyf & (cl < 0.12) & (y < 51), LINE, 0.7)
    nav = ellipse_val(x, y, 0, 34.6, 0.22, 0.42)
    put(bodyf & (nav < 1) & (z < -4), LINE)
    # 엉덩이 골 / 등뼈
    put((z > 2.5) & (ax < 0.1) & (y > 26.5) & (y < 31.2), LINE, 0.8)
    put((z > 3.0) & (ax < 0.08) & (y > 36) & (y < 46), LINE, 0.35)
    # 가슴 아래 선 (살짝)
    for s in (1, -1):
        pl = poly_dist(x, y, [(s * 0.8, 43.6), (s * 2.6, 42.6), (s * 4.6, 42.8), (s * 6.0, 43.8)])
        put(bodyf & (pl < 0.11), LINE, 0.55)
    return col


def interior(P, boxes):
    """뼈 사이 안쪽 면: 입 안은 검붉게, 나머지는 살 그늘색"""
    y, z = P[:, 1], P[:, 2]
    mouth = (np.abs(y - JAWP[1]) < 1.6) & (z < 1.5) & np.array([b.bone in ('jaw', 'head') for b in boxes])
    out = np.where(mouth[:, None], MOUTH_IN[None], PAL.deep[None] * 0.85)
    # 앞쪽 가장자리엔 이빨
    teeth = mouth & (z < HC[2] - 4.6)
    return np.where(teeth[:, None], TEETH_SH[None], out)


DENS = {'head': 6.0, 'jaw': 6.0}
DEFAULT_DENS = 3.0
