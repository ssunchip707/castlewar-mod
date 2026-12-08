"""텍스처 굽기용 셰이더: AO(다른 큐브에 가려진 정도) + 부드러운 빛 + 부위 색 + 그린 듯한 디테일."""
import math
import numpy as np


def _c(rgb):
    return np.array(rgb, np.float32) / 255.0


def lerp(a, b, t):
    t = np.clip(t, 0, 1)[:, None] if np.ndim(t) else t
    return a * (1 - t) + b * t


def tangents(n):
    a = np.array([0, 1, 0]) if abs(n[1]) < 0.9 else np.array([1, 0, 0])
    t1 = np.cross(n, a); t1 /= np.linalg.norm(t1)
    t2 = np.cross(n, t1)
    return t1, t2


def smooth_noise(P, seed):
    r = np.random.RandomState(seed)
    v = np.zeros(len(P), np.float32)
    for k in range(6):
        d = r.normal(size=3); d /= np.linalg.norm(d)
        f = r.uniform(0.15, 0.5)
        ph = r.uniform(0, 6.28)
        v += np.sin(P @ d * f + ph)
    return v / 6.0


def make_shader(skin=(214, 158, 128), hair=(70, 46, 32), seed=1, skin_shadow_mul=(0.60, 0.45, 0.47), lit_mul=(1.07, 1.05, 1.0)):
    SK = _c(skin)
    SH = SK * np.array(skin_shadow_mul, np.float32)
    LT = np.minimum(SK * np.array(lit_mul, np.float32), 1)
    HA = _c(hair)
    L = np.array([-0.35, 0.8, -0.5]); L /= np.linalg.norm(L)

    def shader(model, cube, ci, face, P, N, pl, u, v):
        n = N[0]
        t1, t2 = tangents(n)
        # ---------- AO
        samples = [(0.35, 0, 0, 1.0), (0.9, 0, 0, 1.0), (1.8, 0, 0, 0.8), (3.2, 0, 0, 0.5)]
        for s in (0.8, -0.8):
            samples += [(0.7, s, 0, 0.6), (0.7, 0, s, 0.6)]
        for a, b in ((1.6, 1.6), (1.6, -1.6), (-1.6, 1.6), (-1.6, -1.6)):
            samples.append((1.6, a, b, 0.35))
        occ = np.zeros(len(P), np.float32)
        wsum = 0
        for d, a, b, w in samples:
            Q = P + n * d + t1 * a + t2 * b
            occ += model.inside_any(Q, exclude=ci) * w
            wsum += w
        occ /= wsum
        ao = 1 - 0.95 * occ
        lam = np.clip(N @ L, -1, 1)
        light = 0.42 + 0.58 * np.clip(lam * 0.5 + 0.5, 0, 1)
        hgt = 0.88 + 0.12 * np.clip(P[:, 1] / 50.0, 0, 1)
        t = np.clip(ao * light * hgt, 0, 1)
        mot = smooth_noise(P, seed)

        mat = cube.mat
        if mat == 'eye':
            col = np.tile(_c((222, 212, 186)), (len(P), 1))
            if face == 'north':
                px, py = pl[:, 0], pl[:, 1]
                r = np.sqrt(px ** 2 + (py * 1.2) ** 2)
                col = np.where((r < 0.24)[:, None], _c((30, 22, 18)), col)
                col = np.where(((px + 0.1) ** 2 + (py - 0.12) ** 2 < 0.006)[:, None], _c((250, 250, 245)), col)
                col = col * (0.78 + 0.22 * np.clip((0.4 - py) / 0.8, 0, 1))[:, None]  # 윗눈꺼풀 그림자
            return col * (0.6 + 0.4 * ao)[:, None]
        if mat == 'tooth':
            col = np.tile(_c((236, 226, 196)), (len(P), 1))
            edge = np.minimum(u, 1 - u) if face in ('north', 'south') else np.ones_like(u)
            col = col * (0.72 + 0.28 * np.clip(edge * 6, 0, 1))[:, None]
            col = col * (0.55 + 0.45 * ao)[:, None]
            return col
        if mat == 'mouth':
            return np.tile(_c((70, 18, 20)), (len(P), 1)) * (0.5 + 0.5 * ao)[:, None]
        if mat == 'hair':
            dirv = np.array([0.15, 0.2, 1.0])
            stripe = np.sin(P @ np.array([3.3, 0.6, 0.4]) + 2.0 * np.sin(P[:, 2] * 0.9) + mot * 3)
            col = HA[None, :] * (0.85 + 0.15 * stripe)[:, None]
            col = col * (0.45 + 0.55 * t)[:, None]
            col += _c((40, 25, 15))[None, :] * 0.15 * np.clip(lam, 0, 1)[:, None]
            return col

        # ---------- 피부
        col = lerp(SH, LT, t ** 1.15)
        col = col * (1 + 0.04 * mot)[:, None]
        Pa = P.copy()
        Pa[:, 0] = np.abs(Pa[:, 0])
        for name, lst in model.marks.items():
            for pos, rad in lst:
                pm = pos.copy(); pm[0] = abs(pm[0])
                d = np.linalg.norm(Pa - pm, axis=1)
                if name == 'red':
                    w = np.clip(1 - d / rad, 0, 1) ** 1.5 * 0.45
                    col = lerp(col, col * np.array([1.0, 0.78, 0.74]), w)
                elif name == 'nipple':
                    w = (d < rad).astype(np.float32)
                    col = lerp(col, col * np.array([0.78, 0.6, 0.58]), w * 0.9)
                elif name == 'navel':
                    w = np.clip(1 - d / rad, 0, 1)
                    col = lerp(col, col * 0.55, w)
        if cube.tag == 'lip':
            col = col * np.array([0.92, 0.72, 0.68])
        if cube.tag == 'fingertip' and face not in ('up',):
            # 손톱: 손끝쪽 아래 1/3, 바깥면
            tip = v > 0.62
            col = np.where(tip[:, None], lerp(col, _c((236, 196, 176)), np.full(len(P), 0.6)), col)
        if cube.tag == 'toes' and face in ('north', 'up'):
            sep = (np.abs(((pl[:, 0] + 1.75) / 0.7) % 1 - 0.0) < 0.12) | (np.abs(((pl[:, 0] + 1.75) / 0.7) % 1 - 1.0) < 0.12)
            col = np.where(sep[:, None], col * 0.7, col)
        # 얼굴: 눈두덩 그림자, 팔자 주름
        if cube.bone == 'head' or cube.bone == 'jaw':
            for sx in (1, -1):
                d = np.sqrt((P[:, 0] - sx * 1.85) ** 2 + ((P[:, 1] - 57.6) * 1.3) ** 2)
                front = P[:, 2] < -4.5
                w = np.clip(1 - d / 1.9, 0, 1) * front * 0.6
                col = lerp(col, col * np.array([0.62, 0.5, 0.52]), w)
                # 팔자주름: 코 옆 → 입꼬리
                a = np.array([sx * 1.1, 56.0]); b = np.array([sx * 3.2, 54.6])
                q = np.stack([P[:, 0], P[:, 1]], 1)
                ab = b - a
                tt = np.clip(((q - a) @ ab) / (ab @ ab), 0, 1)
                dd = np.linalg.norm(q - (a + tt[:, None] * ab), axis=1)
                w2 = np.clip(1 - dd / 0.28, 0, 1) * front * 0.35
                col = lerp(col, col * 0.7, w2)
            # 이마 주름 (가볍게)
            fr = (P[:, 2] < -4.6) & (P[:, 1] > 59.0) & (P[:, 1] < 60.6)
            wr = (np.abs(np.sin(P[:, 1] * 6.0)) > 0.93) & fr
            col = np.where(wr[:, None], col * 0.9, col)
        # 이빨/잇몸 그리기 (얼굴 앞면)
        fc = getattr(model, 'face', None)
        if fc is not None and cube.bone in ('head', 'jaw') and face == 'north' and cube.tag != 'lip':
            Wm = fc['mouth_w']
            x, y = P[:, 0], P[:, 1]
            ly = fc['mouth_y'](x)
            d = y - ly
            on = (np.abs(x) <= Wm + 0.15) & (P[:, 2] < fc['fz'] + 0.15)
            ax = np.abs(x)
            gap = on & (np.abs(d) < 0.08)
            up = on & (d >= 0.08) & (d < 0.8)
            lo = on & (d <= -0.08) & (d > -0.74)
            gum_u = on & (d >= 0.8) & (d < 1.0)
            gum_l = on & (d <= -0.74) & (d > -0.95)
            corner = on & (ax > Wm - 0.35) & (np.abs(d) < 1.0)
            tooth_col = _c((238, 228, 200))
            wcol = np.tile(tooth_col, (len(P), 1))
            fu = ((x + 0.3) / 0.62) % 1.0
            fl = ((x + 0.0) / 0.58) % 1.0
            sep_u = (fu < 0.13) | (fu > 0.95)
            sep_l = (fl < 0.14) | (fl > 0.95)
            vgrad_u = 0.78 + 0.22 * np.clip((0.8 - d) / 0.7, 0, 1)
            vgrad_l = 0.8 + 0.2 * np.clip((d + 0.74) / 0.6, 0, 1)
            side = 1 - 0.35 * np.clip((ax - 1.5) / 2.4, 0, 1)
            colu = wcol * (vgrad_u * side)[:, None]
            colu = np.where(sep_u[:, None], _c((120, 80, 62)) * side[:, None], colu)
            coll = wcol * (vgrad_l * side * 0.95)[:, None]
            coll = np.where(sep_l[:, None], _c((110, 72, 58)) * side[:, None], coll)
            col = np.where(up[:, None], colu, col)
            col = np.where(lo[:, None], coll, col)
            col = np.where((gum_u | gum_l)[:, None], _c((168, 78, 74)), col)
            col = np.where(gap[:, None], _c((45, 14, 14)), col)
            col = np.where((corner & (up | lo | gap))[:, None], _c((70, 22, 22)), col)
        # 몸통 앞 정중선 / 갈비
        if cube.bone == 'body':
            mid = (np.abs(P[:, 0]) < 0.22) & (P[:, 1] > 32.5) & (P[:, 1] < 43) & (N[:, 2] < -0.5)
            col = np.where(mid[:, None], col * 0.86, col)
            ribs = (np.abs(P[:, 0]) > 3.8) & (P[:, 1] > 37.5) & (P[:, 1] < 43.5) & (np.abs(np.sin(P[:, 1] * 2.1)) > 0.9)
            col = np.where(ribs[:, None], col * 0.9, col)
            # 쇄골
            cl = (np.abs(P[:, 1] - (48.2 - np.abs(P[:, 0]) * 0.12)) < 0.22) & (np.abs(P[:, 0]) > 1.0) & (np.abs(P[:, 0]) < 5.5) & (N[:, 2] < -0.3)
            col = np.where(cl[:, None], col * 0.82, col)
        return np.clip(col, 0, 1)

    return shader
