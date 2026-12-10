"""애니메 명암 셰이더: 셀 셰이딩(밝음/그늘/깊은 그늘) + 근육 주름선 + 얼굴 그림.
얼굴/몸 그림은 함수 paint(Q, n, ctx) 로 모델마다 넘긴다 (Q = 표면 위 점, n = 매끈한 법선).
"""
import numpy as np


def hexc(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], float) / 255


class Palette:
    def __init__(self, lit, shade, deep, line, blush, hair_lit, hair_shade, hair_line):
        self.lit, self.shade, self.deep, self.line, self.blush = map(hexc, (lit, shade, deep, line, blush))
        self.hair_lit, self.hair_shade, self.hair_line = map(hexc, (hair_lit, hair_shade, hair_line))


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def make_shader(S, pal, paint=None, light=(0.62, 0.62, -0.48), line_w=0.13, interior=None):
    L = np.asarray(light, float); L /= np.linalg.norm(L)
    lined = [p.name for p in S.prims if p.line and not p.sub]
    adds = [p for p in S.prims if not p.sub]

    def shader(P, Nface, boxes):
        d0 = S.eval(P)
        Q = S.project(P, 3)
        n0 = S.normal(Q)
        n = S.normal(Q, eps=0.08, fn=S.eval_shade) if S.detail else n0
        d, per = S.eval(Q, detail=True)
        _, mat = S.labels(Q, per)
        hair = mat == 'hair'

        # ---- 셀 셰이딩
        t = n @ L
        ao = np.ones(len(Q))
        for dist, w in ((0.5, 0.9), (1.2, 0.6), (2.2, 0.35)):
            ao -= w * np.maximum(0, dist - S.eval(Q + n0 * dist)) / dist
        ao = np.clip(ao, 0, 1)
        lit = (t > 0.12).astype(float)
        # 경계를 아주 살짝 부드럽게 (한 텍셀)
        lit = smoothstep(0.26, 0.34, t)
        deep = (ao < 0.55) | (t < -0.55)
        col = pal.shade[None] * (1 - lit[:, None]) + pal.lit[None] * lit[:, None]
        # 밝은 쪽 안에서도 위→아래 살짝 어두워지는 그라데이션 (애니메 채색 느낌)
        col = col * (0.97 + 0.03 * np.clip(n[:, 1], -1, 1))[:, None]
        col = np.where(deep[:, None], pal.deep[None] * 0.5 + col * 0.5, col)
        col = np.where(((ao < 0.4))[:, None], pal.deep[None], col)

        # ---- 머리카락
        if hair.any():
            hc = pal.hair_shade[None] * (1 - lit[:, None]) + pal.hair_lit[None] * lit[:, None]
            # 가닥 선: 정수리에서 퍼지는 방향의 줄무늬
            ang = np.arctan2(Q[:, 0], Q[:, 2] - 1.0)
            stripe = np.sin(ang * 23 + np.sin(ang * 7) * 1.6 + Q[:, 1] * 0.25)
            hc = np.where((stripe > 0.9)[:, None], pal.hair_line[None] * 0.6 + hc * 0.4, hc)
            hc = np.where((ao < 0.7)[:, None], pal.hair_line[None], hc)
            col = np.where(hair[:, None], hc, col)

        # ---- 주름선 (근육/관절 경계): 줄 표시된 도형과 다른 도형의 거리가 거의 같은 곳
        if lined:
            line = np.zeros(len(Q), bool)
            allv = np.stack([per[p.name] for p in adds], 0)
            names = [p.name for p in adds]
            for nm in lined:
                i = names.index(nm)
                di = allv[i]
                others = np.delete(allv, i, 0).min(0)
                k = adds[i].k
                band = (np.abs(di - others) < line_w) & (di < k * 0.45) & (others < k * 0.45) & (ao < 0.93)
                line |= band
            col = np.where((line & ~hair)[:, None], pal.line[None] * 0.75 + col * 0.25, col)

        # ---- 모델별 그림 (얼굴 등)
        if paint is not None:
            col = paint(Q, n, col, dict(lit=lit, t=t, ao=ao, hair=hair, pal=pal, P=P, d0=d0, boxes=boxes))

        # ---- 안쪽 면 (뼈 사이 경계, 평소엔 안 보이고 움직일 때 보임)
        inner = d0 < -0.45
        if interior is not None:
            col = np.where(inner[:, None], interior(P, boxes), col)
        else:
            col = np.where(inner[:, None], pal.deep[None] * 0.8, col)
        return col
    return shader


# ------------------------------------------------------------------ 2D 그리기 도우미 (얼굴 정면 x,y 평면)

def ellipse_val(x, y, cx, cy, rx, ry, ang=0.0):
    c, s = np.cos(ang), np.sin(ang)
    dx, dy = x - cx, y - cy
    u = dx * c + dy * s
    v = -dx * s + dy * c
    return np.sqrt((u / rx) ** 2 + (v / ry) ** 2)


def poly_dist(x, y, pts):
    """점 (x,y) 에서 꺾은선까지 거리"""
    pts = np.asarray(pts, float)
    best = np.full(x.shape, np.inf)
    for (ax, ay), (bx, by) in zip(pts[:-1], pts[1:]):
        vx, vy = bx - ax, by - ay
        t = np.clip(((x - ax) * vx + (y - ay) * vy) / (vx * vx + vy * vy), 0, 1)
        best = np.minimum(best, np.hypot(x - ax - t * vx, y - ay - t * vy))
    return best


def curve(fn, x0, x1, n=24):
    xs = np.linspace(x0, x1, n)
    return [(x, fn(x)) for x in xs]
