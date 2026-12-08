"""
거인 모델 제작 도구.
- 모델은 Blockbench 화면 좌표계(px, y 위, 정면 = -Z, 캐릭터 오른쪽 = +X)로 만든다.
- 큐브마다 중심/크기/회전행렬/재질을 갖는다. 회전은 GeckoLib 방식 (v' = Rz Ry Rx v, 피벗 기준).
- 내보내기: GeckoLib(bedrock) .geo.json (x 반전, 회전 [-rx,-ry,rz])
- 텍스처: 큐브 면마다 UV 영역을 잡고, 각 텍셀의 3D 위치에서 명암(AO/빛/부위색/그림)을 계산해 "구워" 넣는다.
- 미리보기: numpy 래스터라이저로 텍스처 입힌 모델을 렌더링.
"""
import json, math
import numpy as np
from PIL import Image


# ------------------------------------------------------------------ 회전

def rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def euler(degx=0, degy=0, degz=0):
    return rz(math.radians(degz)) @ ry(math.radians(degy)) @ rx(math.radians(degx))


def decompose(M):
    """M = Rz(c) Ry(b) Rx(a) -> (a,b,c) 도 단위"""
    b = math.asin(max(-1, min(1, -M[2, 0])))
    if abs(M[2, 0]) < 0.9999:
        a = math.atan2(M[2, 1], M[2, 2])
        c = math.atan2(M[1, 0], M[0, 0])
    else:
        a = math.atan2(-M[1, 2], M[1, 1])
        c = 0.0
    return math.degrees(a), math.degrees(b), math.degrees(c)


def align_y(d, twist=0.0):
    """로컬 +Y 를 방향 d 로 돌리는 회전 (+ 축 둘레 비틀기 twist 도)"""
    d = np.asarray(d, float)
    d = d / np.linalg.norm(d)
    a = math.asin(max(-1, min(1, d[2])))
    c = math.atan2(-d[0], d[1])
    return rz(c) @ rx(a) @ ry(math.radians(twist))


# ------------------------------------------------------------------ 모델

class Cube:
    def __init__(self, bone, center, size, R=None, mat='skin', dens=None, tag=None):
        self.bone = bone
        self.c = np.asarray(center, float)
        self.s = np.asarray(size, float)
        self.R = np.eye(3) if R is None else R
        self.mat = mat
        self.dens = dens
        self.tag = tag
        self.uv = {}


class Model:
    def __init__(self, name, tex_w=512, dens=3.0):
        self.name = name
        self.bones = []  # (name, parent, pivot)
        self.cubes = []
        self.tex_w = tex_w
        self.dens = dens
        self.marks = {}   # 부위 색 기준점 이름 -> (pos, radius)

    def bone(self, name, parent, pivot):
        self.bones.append((name, parent, list(map(float, pivot))))
        return name

    def box(self, bone, center, size, R=None, mat='skin', dens=None, tag=None):
        if min(size) <= 0.01:
            return None
        c = Cube(bone, center, size, R, mat, dens, tag)
        self.cubes.append(c)
        return c

    def round_seg(self, bone, A, B, ra, rb, slices=2, mat='skin', twist=0.0, dens=None, tag=None, over=0.25):
        """A→B 둥근 기둥 (십자 2개 + 마름모 1개 = 슬라이스당 3큐브). ra/rb = (반폭x, 반깊이z)"""
        A = np.asarray(A, float)
        B = np.asarray(B, float)
        L = np.linalg.norm(B - A)
        R = align_y(B - A, twist)
        for i in range(slices):
            t0, t1 = i / slices, (i + 1) / slices
            tm = (t0 + t1) / 2
            hx = ra[0] + (rb[0] - ra[0]) * tm
            hz = ra[1] + (rb[1] - ra[1]) * tm
            c = A + (B - A) * tm
            ln = L / slices + over * 2
            self.box(bone, c, (hx * 2, ln, hz * 2 * 0.72), R, mat, dens, tag)
            self.box(bone, c, (hx * 2 * 0.72, ln, hz * 2), R, mat, dens, tag)
            # 마름모 (45도) : 꼭짓점이 축 끝에 닿게
            s = min(hx, hz) * 0.707 * 2 * 1.0
            self.box(bone, c, (s * (hx / min(hx, hz)) ** 0.5, ln - 0.05, s * (hz / min(hx, hz)) ** 0.5), R @ ry(math.radians(45)), mat, dens, tag)

    def blob(self, bone, center, half, R=None, mat='skin', dens=None, tag=None):
        """둥근 덩어리 (근육 볼록): 세 방향 십자 + 마름모"""
        hx, hy, hz = half
        R = np.eye(3) if R is None else R
        self.box(bone, center, (hx * 2, hy * 2 * 0.7, hz * 2 * 0.7), R, mat, dens, tag)
        self.box(bone, center, (hx * 2 * 0.7, hy * 2, hz * 2 * 0.7), R, mat, dens, tag)
        self.box(bone, center, (hx * 2 * 0.7, hy * 2 * 0.7, hz * 2), R, mat, dens, tag)

    def mark(self, name, pos, radius):
        self.marks.setdefault(name, []).append((np.asarray(pos, float), radius))

    def mirror_x(self, bone_map):
        """오른쪽(+x) 큐브를 왼쪽으로 복사. bone_map: 오른쪽 뼈 -> 왼쪽 뼈"""
        F = np.diag([-1.0, 1.0, 1.0])
        new = []
        for c in self.cubes:
            if c.bone in bone_map:
                n = Cube(bone_map[c.bone], F @ c.c, c.s.copy(), F @ c.R @ F, c.mat, c.dens, c.tag)
                new.append(n)
        self.cubes += new

    # -------------------------------------------------------------- UV 배치
    FACES = ['north', 'south', 'east', 'west', 'up', 'down']

    def face_dims(self, c, f):
        sx, sy, sz = c.s
        return {'north': (sx, sy), 'south': (sx, sy), 'east': (sz, sy), 'west': (sz, sy), 'up': (sx, sz), 'down': (sx, sz)}[f]

    def layout(self):
        items = []
        for ci, c in enumerate(self.cubes):
            d = c.dens or self.dens
            for f in self.FACES:
                w, h = self.face_dims(c, f)
                tw, th = max(1, int(math.ceil(w * d))), max(1, int(math.ceil(h * d)))
                items.append((th, tw, ci, f))
        items.sort(key=lambda t: (-t[0], -t[1]))
        W = self.tex_w
        x = y = rowh = 0
        for th, tw, ci, f in items:
            if x + tw > W:
                x = 0
                y += rowh
                rowh = 0
            self.cubes[ci].uv[f] = (x, y, tw, th)
            x += tw
            rowh = max(rowh, th)
        H = y + rowh
        self.tex_h = 1 << int(math.ceil(math.log2(max(H, 16))))
        if self.tex_h < self.tex_w:
            self.tex_h = max(self.tex_h, 16)
        return W, self.tex_h

    # -------------------------------------------------------------- 텍셀 → 3D
    @staticmethod
    def face_local(f, s, u, v):
        """u,v in [0,1] (배열) → 로컬 점, 로컬 법선"""
        sx, sy, sz = s
        hx, hy, hz = sx / 2, sy / 2, sz / 2
        o = np.ones_like(u)
        if f == 'north':
            p = np.stack([hx - u * sx, hy - v * sy, -hz * o], -1); n = (0, 0, -1)
        elif f == 'south':
            p = np.stack([-hx + u * sx, hy - v * sy, hz * o], -1); n = (0, 0, 1)
        elif f == 'east':
            p = np.stack([hx * o, hy - v * sy, hz - u * sz], -1); n = (1, 0, 0)
        elif f == 'west':
            p = np.stack([-hx * o, hy - v * sy, -hz + u * sz], -1); n = (-1, 0, 0)
        elif f == 'up':
            p = np.stack([hx - u * sx, hy * o, hz - v * sz], -1); n = (0, 1, 0)
        else:
            p = np.stack([hx - u * sx, -hy * o, -hz + v * sz], -1); n = (0, -1, 0)
        return p, np.array(n, float)

    def inside_any(self, P, exclude=None, shrink=0.02):
        """P (N,3) 가 다른 큐브 안에 있는지"""
        res = np.zeros(len(P), bool)
        for i, c in enumerate(self.cubes):
            if i == exclude or c.mat in ('eye',):
                continue
            L = (P - c.c) @ c.R  # 역회전 (R^T 곱)
            h = c.s / 2 - shrink
            res |= (np.abs(L[:, 0]) < h[0]) & (np.abs(L[:, 1]) < h[1]) & (np.abs(L[:, 2]) < h[2])
        return res

    def bake(self, shader):
        W, H = self.layout()
        img = np.zeros((H, W, 4), np.float32)
        for ci, c in enumerate(self.cubes):
            for f in self.FACES:
                x0, y0, tw, th = c.uv[f]
                ii, jj = np.meshgrid(np.arange(tw), np.arange(th))
                u = (ii + 0.5) / tw
                v = (jj + 0.5) / th
                pl, nl = self.face_local(f, c.s, u.ravel(), v.ravel())
                P = pl @ c.R.T + c.c
                N = np.tile(c.R @ nl, (len(P), 1))
                col = shader(self, c, ci, f, P, N, pl, u.ravel(), v.ravel())
                img[y0:y0 + th, x0:x0 + tw, :3] = col.reshape(th, tw, 3)
                img[y0:y0 + th, x0:x0 + tw, 3] = 1.0
        self.texture = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')
        return self.texture

    # -------------------------------------------------------------- 내보내기
    def export_geo(self, path, identifier):
        bones = []
        for name, parent, pivot in self.bones:
            b = {'name': name, 'pivot': [-pivot[0], pivot[1], pivot[2]]}
            if parent:
                b['parent'] = parent
            cubes = []
            for c in self.cubes:
                if c.bone != name:
                    continue
                a, bb, cc = decompose(c.R)
                origin = [-(c.c[0] + c.s[0] / 2), c.c[1] - c.s[1] / 2, c.c[2] - c.s[2] / 2]
                cube = {'origin': [round(v, 4) for v in origin], 'size': [round(v, 4) for v in c.s]}
                if abs(a) > 1e-3 or abs(bb) > 1e-3 or abs(cc) > 1e-3:
                    cube['pivot'] = [round(-c.c[0], 4), round(c.c[1], 4), round(c.c[2], 4)]
                    cube['rotation'] = [round(-a, 3), round(-bb, 3), round(cc, 3)]
                uv = {}
                for f in self.FACES:
                    x0, y0, tw, th = c.uv[f]
                    # GeckoLib: json 'east' = 내부 +x 면 (BakedModelFactory 확인)
                    uv[f] = {'uv': [x0, y0], 'uv_size': [tw, th]}
                cube['uv'] = uv
                cubes.append(cube)
            if cubes:
                b['cubes'] = cubes
            bones.append(b)
        geo = {
            'format_version': '1.12.0',
            'minecraft:geometry': [{
                'description': {
                    'identifier': 'geometry.' + identifier,
                    'texture_width': self.tex_w,
                    'texture_height': self.tex_h,
                    'visible_bounds_width': 6,
                    'visible_bounds_height': 6,
                    'visible_bounds_offset': [0, 2, 0],
                },
                'bones': bones,
            }]
        }
        with open(path, 'w') as fp:
            json.dump(geo, fp, indent=1)


# ------------------------------------------------------------------ 미리보기 렌더러

def render(model, yaw_deg=30, pitch_deg=10, size=900, scale=None, bg=(38, 36, 32), center=None, crop=None):
    tex = np.asarray(model.texture.convert('RGBA'), np.float32) / 255.0
    TH, TW = tex.shape[:2]
    Rv = rx(math.radians(pitch_deg)) @ ry(math.radians(yaw_deg))
    pts = np.array([c.c for c in model.cubes])
    lo = np.min([c.c - np.max(c.s) / 2 for c in model.cubes], 0)
    hi = np.max([c.c + np.max(c.s) / 2 for c in model.cubes], 0)
    if center is None:
        center = (lo + hi) / 2
    if scale is None:
        scale = size * 0.9 / (hi[1] - lo[1])
    img = np.zeros((size, size, 3), np.float32)
    img[:] = np.array(bg) / 255.0
    zb = np.full((size, size), np.inf, np.float32)
    L0 = np.array([0.2, 1.0, -0.7]); L0 /= np.linalg.norm(L0)
    L1 = np.array([-0.2, 1.0, 0.7]); L1 /= np.linalg.norm(L1)

    def proj(P):
        Q = (P - center) @ Rv.T
        # 화면: x 오른쪽, y 아래. 카메라는 -Z 쪽에서 +Z 를 봄 → 정면(-Z)이 보이게
        sx = size / 2 - Q[:, 0] * scale
        sy = size / 2 - Q[:, 1] * scale
        return sx, sy, Q[:, 2]

    for c in model.cubes:
        for f in Model.FACES:
            x0, y0, tw, th = c.uv[f]
            nl = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}[f]
            n = c.R @ np.array(nl, float)
            nv = Rv @ n
            if nv[2] > 0.0:   # 카메라 반대쪽
                continue
            shade = min(1.0, 0.4 + 0.6 * (max(0, n @ L0) * 0.6 + max(0, n @ L1) * 0.6) + 0.15)
            # 면을 텍셀보다 촘촘히 샘플링해 점으로 찍기 (단순하지만 충분)
            w, h = model.face_dims(c, f)
            ns = max(2, int(max(w, h) * scale * 1.6))
            nu, nvv = max(2, int(w * scale * 1.6)), max(2, int(h * scale * 1.6))
            uu, vv = np.meshgrid((np.arange(nu) + 0.5) / nu, (np.arange(nvv) + 0.5) / nvv)
            u, v = uu.ravel(), vv.ravel()
            pl, _ = Model.face_local(f, c.s, u, v)
            P = pl @ c.R.T + c.c
            sx, sy, z = proj(P)
            ix, iy = sx.astype(int), sy.astype(int)
            ok = (ix >= 0) & (iy >= 0) & (ix < size) & (iy < size)
            ix, iy, z, u, v = ix[ok], iy[ok], z[ok], u[ok], v[ok]
            tx = np.minimum(x0 + (u * tw).astype(int), x0 + tw - 1)
            ty = np.minimum(y0 + (v * th).astype(int), y0 + th - 1)
            col = tex[ty, tx, :3] * shade
            # z-test (같은 픽셀 여러 점: 가까운 것)
            order = np.argsort(-z)
            ix, iy, z, col = ix[order], iy[order], z[order], col[order]
            closer = z < zb[iy, ix]
            ix, iy, z, col = ix[closer], iy[closer], z[closer], col[closer]
            zb[iy, ix] = z
            img[iy, ix] = col
    out = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8))
    return out
