"""소형 무구 거인 (pure_small): 키 약 64px(=4블럭).
애니메이션 속 무구 거인처럼 사람 비율이 아님: 몸의 1/3 쯤 되는 큰 머리, 길고 튀어나온 턱과 입, 큰 코,
움푹 꺼진 눈, 짧고 구부정한 몸통, 가늘고 긴 팔(무릎까지), 가는 다리, 큰 발. 덥수룩하게 늘어진 머리카락.
"""
import numpy as np
from sculpt import Sculpt, ellipsoid, ellipsoid_rot, sphere, cone, rot, smax, smin

S = Sculpt('pure_small')
S.mirror = {'right_arm': 'left_arm', 'right_hand': 'left_hand', 'right_leg': 'left_leg', 'body': 'body', 'head': 'head'}

# ------------------------------------------------------------------ 관절
SH = np.array([7.6, 36.6, 1.4])     # 어깨
EL = np.array([9.8, 24.4, 2.6])     # 팔꿈치
WR = np.array([10.5, 13.6, 0.4])    # 손목 (무릎 높이까지 늘어짐)
HP = np.array([3.0, 24.0, 1.2])     # 고관절
KN = np.array([3.5, 13.2, -0.9])    # 무릎 (살짝 굽음)
AN = np.array([3.7, 2.9, 0.9])      # 발목
HC = np.array([0, 51.0, -4.2])      # 머리 중심 (몸보다 앞으로 쑥 나옴)
NECK = np.array([0, 40.2, -1.6])
JAWP = np.array([0, 47.4, -2.6])    # 턱 회전축
MOUTH_Y = HC[1] - 4.2               # 입 가운데 높이

S.bone('root', None, (0, 0, 0))
S.bone('body', 'root', (0, 24.0, 1.2))
S.bone('head', 'body', NECK)
S.bone('jaw', 'head', JAWP)
S.bone('nape', 'body', (0, 44.0, 2.0))
S.bone('right_arm', 'body', SH)
S.bone('right_hand', 'right_arm', WR)
S.bone('left_arm', 'body', SH * (-1, 1, 1))
S.bone('left_hand', 'left_arm', WR * (-1, 1, 1))
S.bone('right_leg', 'body', HP)
S.bone('left_leg', 'body', HP * (-1, 1, 1))

M = lambda s, v: np.asarray(v, float) * (s, 1, 1)

# ------------------------------------------------------------------ 몸통: 짧고 마르고 등이 굽음
S.add('pelvis', 'body', ellipsoid((0, 24.2, 1.2), (5.0, 3.4, 3.7)), k=1.4)
S.add('belly', 'body', ellipsoid((0, 28.4, -0.2), (4.7, 3.8, 3.7)), k=1.6)
S.add('ribs', 'body', ellipsoid((0, 32.8, 0.6), (5.7, 4.6, 4.0)), k=1.6)
S.add('hump', 'body', ellipsoid((0, 36.4, 3.2), (6.0, 4.0, 3.6)), k=1.8)        # 굽은 등
S.add('chest', 'body', ellipsoid((0, 35.6, -0.8), (6.2, 2.8, 3.0)), k=1.4)
S.add_mirrored('pec', 'body', lambda s: ellipsoid_rot(M(s, (2.9, 35.0, -2.8)), (2.8, 1.7, 0.9), rot(-8, s * 10, 0)), k=1.2)
S.add_mirrored('butt', 'body', lambda s: sphere(M(s, (2.3, 23.2, 3.4)), 2.6), k=1.0)
S.add_mirrored('trap', 'body', lambda s: cone(M(s, (1.4, 39.4, 2.0)), M(s, (6.6, 37.6, 1.6)), 1.8, 1.5), k=1.2)
S.add_mirrored('delt', 'body', lambda s: ellipsoid(M(s, SH + (0.2, 0.3, -0.1)), (2.0, 2.2, 2.1)), k=0.9)
S.add_mirrored('clav', 'body', lambda s: cone(M(s, (0.9, 38.2, -2.0)), M(s, (6.6, 38.6, -0.2)), 0.55, 0.5), k=0.6, line=True)
S.add_mirrored('blade', 'body', lambda s: ellipsoid_rot(M(s, (2.8, 36.0, 5.4)), (2.2, 2.4, 0.9), rot(0, 0, s * 12)), k=1.0)
S.add('neck', 'body', cone((0, 37.0, 1.0), (0, 43.5, -3.2), 2.2, 1.9), k=1.0)
S.add_mirrored('sterno', 'body', lambda s: cone(M(s, (0.8, 38.2, -1.4)), M(s, (2.0, 42.6, -2.0)), 0.6, 0.5), k=0.6)

# ------------------------------------------------------------------ 머리: 몸의 1/3, 길쭉한 얼굴, 튀어나온 입과 턱
S.add('cranium', 'head', ellipsoid(HC + (0, 4.4, 2.6), (7.0, 7.4, 7.6)), k=1.2)
S.add('face', 'head', ellipsoid(HC + (0, -0.6, -2.4), (6.4, 7.6, 5.8)), k=1.6)
S.add_mirrored('cheekbone', 'head', lambda s: sphere(M(s, HC + (4.3, 0.4, -5.4)), 2.3), k=1.2)
S.add('muzzle', 'head', ellipsoid(HC + (0, -3.8, -6.3), (5.6, 3.3, 3.2)), k=1.4)
S.add('jawbone', 'jaw', ellipsoid(HC + (0, -6.9, -3.4), (6.0, 3.2, 5.4)), k=1.4)
S.add('chin', 'jaw', ellipsoid(HC + (0, -8.9, -6.9), (3.1, 2.3, 2.1)), k=1.2)
S.add('brow', 'head', ellipsoid(HC + (0, 3.1, -7.3), (5.8, 1.35, 1.7)), k=1.0, line=True)
S.add('nose', 'head', cone(HC + (0, 2.6, -8.4), HC + (0, -1.0, -11.2), 1.0, 1.9), k=0.8)
S.add_mirrored('nostril', 'head', lambda s: sphere(M(s, HC + (1.55, -1.2, -9.9)), 1.3), k=0.6)
S.add_mirrored('ear', 'head', lambda s: ellipsoid_rot(M(s, HC + (6.9, 1.0, 0.8)), (1.0, 2.8, 1.8), rot(0, s * -18, 0)), k=0.7, line=True)
S.sub_mirrored('socket', 'head', lambda s: ellipsoid(M(s, HC + (2.8, 1.3, -8.4)), (2.0, 1.4, 1.8)), k=0.7)


def hair_f(P):
    """덥수룩하게 늘어진 머리: 정수리를 덮고 뒤로는 목까지 내려옴, 끝은 가닥가닥"""
    d = ellipsoid(HC + (0, 3.0, 3.2), (7.9, 9.6, 8.4))(P)
    ang = np.arctan2(P[:, 0], P[:, 2] - HC[2] - 2.0)
    back = np.clip(np.cos(ang), 0, 1)          # 뒤(+z) 1, 앞 0
    rag = 1.1 * np.sin(ang * 13) + 0.6 * np.sin(ang * 29 + 1.3)
    cut = HC[1] + 1.2 - back ** 0.7 * 9.5 + rag * (1 + back)
    d = smax(d, cut - P[:, 1], 0.3)
    bang = 0.9 * np.sin(P[:, 0] * 1.7) + 0.6 * np.sin(P[:, 0] * 3.9 + 0.7)
    d = smax(d, -(P[:, 2] - (HC[2] - 3.0)) - (P[:, 1] - HC[1] - 4.6 + bang) * 0.8, 0.3)
    return d
S.add('hair', 'head', hair_f, k=0.3, mat='hair')

# ------------------------------------------------------------------ 팔: 가늘고 길다
S.add_mirrored('uarm', 'right_arm', lambda s: cone(M(s, SH), M(s, EL), 1.75, 1.3), k=0.7)
S.add_mirrored('bicep', 'right_arm', lambda s: ellipsoid_rot(M(s, SH + (EL - SH) * 0.45 + (0, 0, -0.5)), (1.2, 3.2, 1.2), rot(0, 0, s * 10)), k=0.6)
S.add_mirrored('elbow', 'right_arm', lambda s: sphere(M(s, EL + (0, 0, 0.4)), 1.35), k=0.6)
S.add_mirrored('farm', 'right_arm', lambda s: cone(M(s, EL), M(s, WR), 1.45, 0.95), k=0.6)
S.add_mirrored('farm_m', 'right_arm', lambda s: ellipsoid_rot(M(s, EL + (WR - EL) * 0.25 + (0.2, 0, -0.2)), (1.2, 2.8, 1.2), rot(0, 0, s * 4)), k=0.6)
HD = np.array([0.05, -1, -0.08]); HD /= np.linalg.norm(HD)
PALM = WR + HD * 2.0
S.add_mirrored('wrist', 'right_hand', lambda s: ellipsoid(M(s, WR + HD * 0.3), (0.8, 0.9, 1.1)), k=0.5)
S.add_mirrored('palm', 'right_hand', lambda s: ellipsoid(M(s, PALM), (0.9, 2.0, 1.7)), k=0.5)
for i, zo in enumerate((-1.15, -0.38, 0.38, 1.1)):
    L = 3.6 - abs(i - 1.4) * 0.4                         # 길고 앙상한 손가락
    a = PALM + HD * 1.6 + np.array([0, 0, zo])
    b = a + np.array([-0.7, -L, -0.15])
    S.add_mirrored(f'finger{i}', 'right_hand', (lambda a, b: (lambda s: cone(M(s, a), M(s, b), 0.45, 0.36)))(a, b), k=0.25, line=True)
TB = PALM + np.array([-0.5, 0.5, -1.4])
S.add_mirrored('thumb', 'right_hand', lambda s: cone(M(s, TB), M(s, TB + (-0.7, -2.6, -0.9)), 0.55, 0.42), k=0.35, line=True)

# ------------------------------------------------------------------ 다리: 가늘고 무릎이 굽음, 발은 큼
S.add_mirrored('thigh', 'right_leg', lambda s: cone(M(s, HP + (0, 0.8, 0)), M(s, KN), 2.6, 1.75), k=0.8)
S.add_mirrored('quad', 'right_leg', lambda s: ellipsoid(M(s, HP + (KN - HP) * 0.45 + (0.2, 0, -0.9)), (1.7, 3.8, 1.4)), k=0.8)
S.add_mirrored('knee', 'right_leg', lambda s: ellipsoid(M(s, KN + (0, 0.2, -0.9)), (1.3, 1.4, 0.9)), k=0.6)
S.add_mirrored('shin', 'right_leg', lambda s: cone(M(s, KN), M(s, AN), 1.7, 1.05), k=0.7)
S.add_mirrored('calf', 'right_leg', lambda s: ellipsoid(M(s, KN + (AN - KN) * 0.3 + (0, 0, 1.0)), (1.4, 2.8, 1.3)), k=0.7)


def foot(s):
    d = cone(M(s, AN + (0, -1.4, 0.4)), M(s, (4.1, 1.1, -5.6)), 1.6, 1.4, squash=('y', 0.7))
    d2 = ellipsoid(M(s, (3.7, 1.2, 1.4)), (1.4, 1.3, 1.6))
    d3 = ellipsoid(M(s, (4.15, 0.95, -6.1)), (2.0, 1.0, 1.5))

    def f(P):
        v = smin(smin(d(P), d2(P), 0.8), d3(P), 0.6)
        return smax(v, -P[:, 1], 0.2)
    return f
S.add_mirrored('foot', 'right_leg', foot, k=0.7)
S.add_mirrored('ankle', 'right_leg', lambda s: ellipsoid(M(s, AN), (1.2, 1.2, 1.2)), k=0.5)


# ------------------------------------------------------------------ 명암용 굴곡 (블럭 모양은 그대로, 그늘과 빛만 생김)
from sculpt import _len


def polyline(pts, r):
    pts = np.asarray(pts, float)
    def f(P):
        d = np.full(len(P), np.inf)
        for a, b in zip(pts[:-1], pts[1:]):
            ba = b - a
            h = np.clip((P - a) @ ba / (ba @ ba), 0, 1)
            d = np.minimum(d, _len(P - a - h[:, None] * ba))
        return d - r
    return f


def on_surface(pts):
    return S.project(np.asarray(pts, float), iters=5)


def rib_curve(s, yk, span, drop, n=9):
    th = np.radians(np.linspace(span[0], span[1], n))
    y = yk - drop * (th - th[0]) / (th[-1] - th[0])
    pts = np.stack([s * np.sin(th) * 8.0, y, 0.6 - np.cos(th) * 7.0], -1)
    return on_surface(pts)


for s in (1, -1):
    # 갈비뼈 6줄: 복장뼈에서 옆구리로 내려감 (가슴 근육 아래로 드러남)
    for k in range(6):
        yk = 34.2 - k * 1.3
        S.bump(polyline(rib_curve(s, yk, (max(14 + k * 3, 38 - k * 8), 112), 2.4 + k * 0.25), 0.3 - k * 0.015), k=0.22)
    # 갈비뼈 아래 활 (늑골궁)
    S.bump(polyline(on_surface([(s * 0.6, 31.0, -6), (s * 2.2, 29.9, -6), (s * 3.8, 28.6, -6), (s * 5.0, 27.6, -4)]), 0.38), k=0.35)
    # 골반뼈 돌출
    S.bump(polyline(on_surface([(s * 3.0, 25.0, -6), (s * 4.3, 26.0, -4), (s * 5.2, 26.4, -1)]), 0.45), k=0.35)
    # 견갑골 가장자리 (등)
    S.bump(polyline(on_surface([(s * 1.4, 38.2, 9), (s * 2.6, 35.4, 9), (s * 4.4, 33.8, 9), (s * 5.4, 36.4, 8)]), 0.4), k=0.3)
    # 쇄골 위 움푹 / 목 힘줄
    S.bump(polyline(on_surface([(s * 0.9, 38.4, -6), (s * 1.6, 41.6, -6)]), 0.35), k=0.25)
# 복장뼈 골, 배 가운데 골 (오목)
S.bump(polyline(on_surface([(0, 37.2, -6), (0, 31.2, -6)]), 0.32), k=0.3, raised=False)
S.bump(polyline(on_surface([(0, 30.0, -6), (0, 25.2, -6)]), 0.28), k=0.3, raised=False)
# 등뼈 마디 (굽은 등을 따라 튀어나옴)
for yv in np.arange(27.0, 41.5, 1.25):
    c = on_surface([(0, yv, 10)])[0]
    S.bump((lambda c: (lambda P: _len(P - c) - 0.5))(c), k=0.25)


def grin_mid(x):
    return MOUTH_Y + 0.045 * x * x


def bone_of(P, grp):
    grp = grp.copy()
    x, y, z = P[:, 0], P[:, 1], P[:, 2]
    hd = (grp == 'head') | (grp == 'jaw')
    jaw = hd & (y < grin_mid(x)) & (z < HC[2] + 2.0) & (y < MOUTH_Y + 1.5)
    grp[hd] = 'head'
    grp[jaw] = 'jaw'
    return grp


BOUNDS = ((-15, 0, -21), (15, 66, 13))


# ================================================================== 색과 그림
from anime_shader import Palette, ellipse_val, poly_dist, hexc
PAL = Palette(lit='#ecc8ad', shade='#b07e6c', deep='#74473f', line='#3b1f1c', blush='#d98a7a',
              hair_lit='#4a3a2e', hair_shade='#2c211a', hair_line='#140d0a')
WHITE = hexc('#e6dcc6'); WHITE_SH = hexc('#b8a990'); TEETH = hexc('#eee4ca'); TEETH_SH = hexc('#c0b092')
GUM = hexc('#c4646a'); GUM_SH = hexc('#8e3c44'); LIP = hexc('#b8746c')
MOUTH_IN = hexc('#4a1518'); PUPIL = hexc('#16100e')
GRIN_W = 6.4
EX, EY = 2.8, HC[1] + 1.1          # 눈 중심 (x 절댓값, y)


def paint(Q, n, col, c):
    x, y, z = Q[:, 0], Q[:, 1], Q[:, 2]
    ax = np.abs(x)
    lit = c['lit']
    hair = c['hair']
    front = (z < HC[2] - 2.0) & (y > HC[1] - 11) & (y < HC[1] + 8) & ~hair
    LINE = PAL.line

    def put(mask, color, a=1.0):
        nonlocal col
        color = np.asarray(color)
        if color.ndim == 1:
            color = color[None]
        col = np.where(mask[:, None], color * a + col * (1 - a), col)

    # 홍조 (코끝, 볼, 귀, 관절)
    blush = np.zeros(len(Q))
    for cx, cy, cz, r in ((0, HC[1] - 1.0, HC[2] - 10.6, 1.4), (4.2, HC[1] - 1.5, HC[2] - 5.8, 1.8),
                          (6.9, HC[1] + 1.0, HC[2] + 0.8, 1.6), (EL[0], EL[1], EL[2] + 1.2, 1.2), (KN[0], KN[1], KN[2] - 1.5, 1.3)):
        dd = np.sqrt((ax - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2)
        blush = np.maximum(blush, np.clip(1 - dd / r, 0, 1))
    col = col * (1 - 0.3 * blush[:, None]) + PAL.blush[None] * 0.3 * blush[:, None]

    # ---- 움푹 꺼진 눈: 넓은 어두운 눈두덩, 그 안에 작은 흰자와 점 같은 눈동자
    sock = ellipse_val(ax, y, EX, EY + 0.1, 2.5, 1.9, ang=-0.12)
    put(front & (sock < 1.0), PAL.deep, 0.75)
    put(front & (sock < 0.8), PAL.deep * 0.75, 0.8)
    e = ellipse_val(ax, y, EX, EY, 1.35, 0.72, ang=-0.12)
    eye_in = front & (e < 1.0)
    wc = np.where((lit > 0.5)[:, None], WHITE[None], WHITE_SH[None])
    wc = np.where(((y - EY) > 0.25)[:, None], WHITE_SH[None], wc)       # 윗눈꺼풀 그늘
    put(eye_in, wc)
    px = np.where(x > 0, EX - 0.15, EX + 0.2)                            # 살짝 사시
    pup = np.hypot(ax - px, y - EY)
    put(front & (pup < 0.33), PUPIL)
    put(front & (e >= 0.9) & (e < 1.2), LINE)
    put(front & (e >= 1.0) & (e < 1.45) & (y > EY + 0.15), LINE)        # 굵은 윗눈꺼풀
    # 눈 밑 주름 2줄 (다크서클)
    for off, a in ((0.55, 0.9), (1.05, 0.6)):
        e3 = ellipse_val(ax, y, EX + 0.15, EY - 0.1, 1.5 + off * 0.5, 0.75 + off, ang=-0.1)
        put(front & (np.abs(e3 - 1) < 0.045) & (y < EY - 0.5) & (np.abs(ax - EX) < 1.3), LINE, a)
    # 미간 주름
    put(front & (ax < 0.55) & (np.abs(ax - 0.35 - (y - EY - 1.2) * 0.25) < 0.07) & (y > EY + 0.6) & (y < EY + 2.2), LINE, 0.8)
    # 이마 주름
    for k in range(3):
        fy = HC[1] + 4.4 + k * 0.9
        put(front & (np.abs(y - fy - 0.15 * np.cos(x * 0.8)) < 0.07) & (ax < 3.2 - k * 0.5), LINE, 0.45)

    # ---- 큰 코: 콧구멍과 콧방울 선
    for s in (1, -1):
        nos = ellipse_val(x, y, s * 1.2, HC[1] - 1.95, 0.6, 0.3, ang=s * 0.35)
        put(front & (nos < 1) & (n[:, 1] < 0.6), LINE)
    wing = poly_dist(ax, y, [(1.9, HC[1] - 0.4), (2.55, HC[1] - 1.1), (2.4, HC[1] - 1.9), (1.7, HC[1] - 2.2)])
    put(front & (wing < 0.1), LINE, 0.9)
    bridge = poly_dist(ax, y, [(0.95, HC[1] + 2.4), (1.15, HC[1] + 0.6)])
    put(front & (bridge < 0.08), LINE, 0.5)

    # ---- 입: 넓게 벌어진 웃음, 윗잇몸까지 드러나고 이빨은 꽉 다묾
    mid = grin_mid(x)
    h = np.sqrt(np.clip(1 - (x / GRIN_W) ** 2, 0, 1))
    up = mid + 1.6 * h ** 0.7       # 윗입술 안쪽
    lo = mid - 1.15 * h ** 0.8
    mfront = z < HC[2] - 3.0
    in_mouth = (ax < GRIN_W) & (y < up) & (y > lo) & mfront
    gum_top = mid + 1.1 * h ** 0.7
    tc = np.where((lit > 0.5)[:, None], TEETH[None], TEETH_SH[None])
    gc = np.where((lit > 0.5)[:, None], GUM[None], GUM_SH[None])
    put(in_mouth, tc)
    xi = np.sign(x) * np.sqrt(ax) * 2.0
    scal = gum_top - 0.18 * np.abs(np.cos(xi * np.pi))      # 이빨 끝이 둥글게 (가리비 모양)
    gum = in_mouth & (y > scal)
    put(gum, gc)
    sep = np.abs(xi - np.round(xi)) < 0.075 * (1 + ax * 0.06)
    put(in_mouth & ~gum & sep, LINE, 0.8)
    put(in_mouth & (np.abs(y - mid) < 0.12), MOUTH_IN)
    # 입술
    lipu = (ax < GRIN_W + 0.3) & mfront & (y >= up) & (y < up + 0.55 * h ** 0.5 + 0.12)
    lipl = (ax < GRIN_W + 0.3) & mfront & (y <= lo) & (y > lo - 0.6 * h ** 0.5 - 0.12)
    put(lipu | lipl, LIP, 0.55)
    put((ax < GRIN_W + 0.3) & mfront & (((y >= up) & (y < up + 0.16)) | ((y <= lo) & (y > lo - 0.16))), LINE)
    put((ax < GRIN_W * 0.8) & mfront & (np.abs(y - (lo - 0.6 * h ** 0.5 - 0.2)) < 0.07), LINE, 0.6)
    for s in (1, -1):
        corner = poly_dist(x, y, [(s * (GRIN_W - 0.3), grin_mid(GRIN_W - 0.3)), (s * (GRIN_W + 0.5), grin_mid(GRIN_W) + 0.2), (s * (GRIN_W + 0.7), grin_mid(GRIN_W) + 1.2)])
        put(mfront & (corner < 0.1), LINE)
        fold = poly_dist(x, y, [(s * 2.4, HC[1] - 1.6), (s * 3.6, HC[1] - 2.4), (s * 4.9, HC[1] - 3.4), (s * 5.9, HC[1] - 4.4)])
        put(front & (fold < 0.09), LINE, 0.85)
    chin = ellipse_val(x, y, 0, HC[1] - 9.6, 2.0, 0.8)
    put(front & (np.abs(chin - 1) < 0.07) & (y < HC[1] - 9.4), LINE, 0.6)

    # ---- 몸 선: 갈비뼈 몇 줄, 배꼽, 엉덩이 골, 등뼈
    bodyf = (z < -1.2) & (y < 40) & ~hair
    nav = ellipse_val(x, y, 0, 27.4, 0.22, 0.4)
    put(bodyf & (nav < 1) & (z < -3), LINE)
    put((z > 3.0) & (ax < 0.1) & (y > 20.5) & (y < 25.0), LINE, 0.8)
    put((z > 4.0) & (ax < 0.08) & (y > 28) & (y < 39), LINE, 0.4)

    # ---- 애니메 빗금: 그늘 경계 근처에 사선
    hatch = (lit < 0.5) & (c['t'] > -0.1) & ~hair & (np.abs(((x + y * 1.3 + z * 0.4) * 1.6) % 1.0 - 0.5) < 0.07)
    put(hatch & ~front, PAL.deep, 0.65)
    return col


def interior(P, boxes):
    y, z = P[:, 1], P[:, 2]
    mouth = (np.abs(y - MOUTH_Y) < 2.0) & np.array([b.bone in ('jaw', 'head') for b in boxes])
    out = np.where(mouth[:, None], MOUTH_IN[None], PAL.deep[None] * 0.85)
    teeth = mouth & (z < HC[2] - 6.0)
    return np.where(teeth[:, None], TEETH_SH[None], out)


DENS = {'head': 8.0, 'jaw': 8.0}
DEFAULT_DENS = 6.0
TEX_W = 2048
FACE_VIEW = (HC + (0, -1.0, -4.0), 26)
