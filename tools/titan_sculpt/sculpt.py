"""
거인 모델 제작 도구 v2: "매끈하게 조각 → 블럭으로 변환 → 애니메 명암 굽기".

1) 모양: 타원체/둥근 기둥 같은 매끈한 도형(SDF)을 부드럽게 이어 붙여 몸을 조각한다.
2) 블럭화: 0.5px 격자로 채운 뒤 뼈(부위)별로 큐브를 크게 합친다. 안 보이는 면은 빼고 내보낸다.
3) 텍스처: 각 면의 텍셀 위치를 매끈한 표면에 투영해 법선을 구하고, 셀 셰이딩(2~3단 명암) + 선 + 얼굴 그림을 굽는다.
   그래서 계단 모양 블럭이어도 멀리서 보면 매끈한 애니메 그림처럼 보인다.

좌표: Blockbench 화면과 같음 (px, y 위, 정면 = -Z, 캐릭터 오른쪽 = +X).
GeckoLib 내보내기 규칙 (소스 검증): origin x = -(x+sx), pivot x 반전, json east = 내부 +x 면,
UV: north u=x큰→작은, south u=x작은→큰, east u=z큰→작은, west u=z작은→큰, up u=x큰→작은 v=z큰→작은, down u=x큰→작은 v=z작은→큰.
"""
import json, math
import numpy as np
from PIL import Image


# ================================================================== SDF 도형

def _len(v):
    return np.sqrt(np.sum(v * v, -1))


def ellipsoid(c, r):
    c = np.asarray(c, float); r = np.asarray(r, float)

    def f(P):
        q = (P - c) / r
        k0 = _len(q)
        k1 = _len((P - c) / (r * r))
        return k0 * (k0 - 1.0) / np.maximum(k1, 1e-6)
    return f


def ellipsoid_rot(c, r, R):
    """회전된 타원체. R: 로컬→월드 3x3"""
    c = np.asarray(c, float); r = np.asarray(r, float)

    def f(P):
        L = (P - c) @ R
        q = L / r
        k0 = _len(q)
        k1 = _len(L / (r * r))
        return k0 * (k0 - 1.0) / np.maximum(k1, 1e-6)
    return f


def sphere(c, r):
    c = np.asarray(c, float)
    return lambda P: _len(P - c) - r


def cone(a, b, ra, rb, squash=None):
    """a→b 둥근 기둥, 반지름 ra→rb. squash=(축, 비율): 단면을 납작하게 (예: ('x',0.8))"""
    a = np.asarray(a, float); b = np.asarray(b, float)
    ba = b - a
    bb = ba @ ba
    sq = None
    if squash:
        sq = np.ones(3); sq['xyz'.index(squash[0])] = 1.0 / squash[1]

    def f(P):
        pa = P - a
        h = np.clip(pa @ ba / bb, 0, 1)
        d = pa - h[:, None] * ba
        if sq is not None:
            d = d * sq
        return _len(d) - (ra + (rb - ra) * h)
    return f


def box(c, half, round_=0.0):
    c = np.asarray(c, float); half = np.asarray(half, float)

    def f(P):
        q = np.abs(P - c) - (half - round_)
        return _len(np.maximum(q, 0)) + np.minimum(np.max(q, -1), 0) - round_
    return f


def halfspace(n, d):
    """n·p > d 쪽이 안쪽 (값 음수)"""
    n = np.asarray(n, float); n = n / np.linalg.norm(n)
    return lambda P: d - P @ n


def smin(a, b, k):
    if k <= 0:
        return np.minimum(a, b)
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def smax(a, b, k):
    return -smin(-a, -b, k)


def rot(degx=0, degy=0, degz=0):
    ax, ay, az = map(math.radians, (degx, degy, degz))
    Rx = np.array([[1, 0, 0], [0, math.cos(ax), -math.sin(ax)], [0, math.sin(ax), math.cos(ax)]])
    Ry = np.array([[math.cos(ay), 0, math.sin(ay)], [0, 1, 0], [-math.sin(ay), 0, math.cos(ay)]])
    Rz = np.array([[math.cos(az), -math.sin(az), 0], [math.sin(az), math.cos(az), 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


# ================================================================== 조각

class Prim:
    def __init__(self, name, group, f, k, mat, line, sub, clip):
        self.name, self.group, self.f, self.k, self.mat, self.line, self.sub, self.clip = name, group, f, k, mat, line, sub, clip


class Sculpt:
    def __init__(self, name):
        self.name = name
        self.prims = []
        self.bones = []          # (name, parent, pivot)
        self.mirror = {}         # 오른쪽 그룹 -> 왼쪽 그룹
        self.detail = []         # 명암용 굴곡 (블럭 모양엔 안 들어가고, 그늘/선만 만듦): (f, k, 볼록=True/오목=False)

    def bone(self, name, parent, pivot):
        self.bones.append((name, parent, np.asarray(pivot, float)))

    def add(self, name, group, f, k=1.0, mat='skin', line=False):
        self.prims.append(Prim(name, group, f, k, mat, line, False, None))

    def sub(self, name, group, f, k=0.5):
        self.prims.append(Prim(name, group, f, k, None, False, True, None))

    def add_mirrored(self, name, group, make, k=1.0, mat='skin', line=False):
        """make(s) -> sdf, s=+1 오른쪽 / -1 왼쪽"""
        self.add(name + '_r', group, make(1), k, mat, line)
        self.add(name + '_l', self.mirror.get(group, group), make(-1), k, mat, line)

    def sub_mirrored(self, name, group, make, k=0.5):
        self.sub(name + '_r', group, make(1), k)
        self.sub(name + '_l', self.mirror.get(group, group), make(-1), k)

    # ----- 평가
    def eval(self, P, detail=False):
        """전체 거리. detail=True 면 (d, 그룹 이름 배열, 재질 배열, 도형별 거리 dict)"""
        d = None
        per = {}
        for p in self.prims:
            if p.sub:
                continue
            v = p.f(P)
            per[p.name] = v
            d = v if d is None else smin(d, v, p.k)
        for p in self.prims:
            if p.sub:
                v = p.f(P)
                per[p.name] = v
                d = smax(d, -v, p.k)
        if not detail:
            return d
        return d, per

    def labels(self, P, per):
        groups = sorted({p.group for p in self.prims if not p.sub})
        G = np.full((len(groups), len(P)), np.inf)
        mats = {}
        M = np.full(len(P), np.inf); matname = np.array(['skin'] * len(P), dtype=object)
        for p in self.prims:
            if p.sub:
                continue
            v = per[p.name]
            gi = groups.index(p.group)
            G[gi] = np.minimum(G[gi], v)
            better = v < M
            M = np.where(better, v, M)
            matname = np.where(better, p.mat, matname)
        return np.array(groups, dtype=object)[np.argmin(G, 0)], matname

    def bump(self, f, k=0.3, raised=True):
        self.detail.append((f, k, raised))

    def eval_shade(self, P):
        """명암 계산용 거리: 기본 모양 + 굴곡(갈비뼈, 근육 골 등)"""
        d = self.eval(P)
        for f, k, raised in self.detail:
            v = f(P)
            d = smin(d, v, k) if raised else smax(d, -v, k)
        return d

    def normal(self, P, eps=0.15, fn=None):
        fn = fn or self.eval
        e = np.eye(3) * eps
        n = np.stack([fn(P + e[i]) - fn(P - e[i]) for i in range(3)], -1)
        return n / np.maximum(_len(n), 1e-9)[:, None]

    def project(self, P, iters=3):
        """표면으로 투영"""
        Q = P.copy()
        for _ in range(iters):
            d = self.eval(Q)
            n = self.normal(Q)
            Q = Q - n * d[:, None]
        return Q


# ================================================================== 블럭화

class Box:
    __slots__ = ('bone', 'lo', 'hi', 'faces', 'uv', 'dens')

    def __init__(self, bone, lo, hi):
        self.bone, self.lo, self.hi = bone, np.asarray(lo, float), np.asarray(hi, float)
        self.faces = []
        self.uv = {}
        self.dens = 3.0


FACES = ['north', 'south', 'east', 'west', 'up', 'down']
FACE_N = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}


def voxelize(sc, lo, hi, vs, bone_of=None):
    """격자 채우기. 반환: solid(bool[x,y,z]), bone index 배열, bone 이름 목록, 원점, 크기"""
    lo = np.asarray(lo, float); hi = np.asarray(hi, float)
    n = np.ceil((hi - lo) / vs).astype(int)
    xs = lo[0] + (np.arange(n[0]) + 0.5) * vs
    ys = lo[1] + (np.arange(n[1]) + 0.5) * vs
    zs = lo[2] + (np.arange(n[2]) + 0.5) * vs
    X, Y, Z = np.meshgrid(xs, ys, zs, indexing='ij')
    P = np.stack([X.ravel(), Y.ravel(), Z.ravel()], -1)
    solid = np.zeros(len(P), bool)
    names = [b[0] for b in sc.bones]
    bidx = np.full(len(P), -1, int)
    CH = 400000
    for s in range(0, len(P), CH):
        Q = P[s:s + CH]
        d, per = sc.eval(Q, detail=True)
        inside = d < 0
        if not inside.any():
            continue
        grp, _ = sc.labels(Q[inside], {k: v[inside] for k, v in per.items()})
        if bone_of:
            grp = bone_of(Q[inside], grp)
        solid[s:s + CH] = inside
        bi = np.array([names.index(g) for g in grp])
        tmp = bidx[s:s + CH]
        tmp[inside] = bi
        bidx[s:s + CH] = tmp
    return solid.reshape(n), bidx.reshape(n), names, lo


def clean_voxels(solid, bidx):
    """한 칸짜리 튀어나온 점 정리: 이웃이 2개 이하인 칸 제거"""
    s = solid.astype(int)
    p = np.pad(s, 1)
    nb = (p[2:, 1:-1, 1:-1] + p[:-2, 1:-1, 1:-1] + p[1:-1, 2:, 1:-1] + p[1:-1, :-2, 1:-1] + p[1:-1, 1:-1, 2:] + p[1:-1, 1:-1, :-2])
    kill = solid & (nb <= 1)
    solid = solid & ~kill
    bidx = np.where(solid, bidx, -1)
    return solid, bidx


def greedy(solid, bidx, nb):
    """뼈별로 큐브 합치기. 반환 [(bone_i, (x0,y0,z0), (x1,y1,z1))] (격자 칸, 끝 미포함)"""
    out = []
    for b in range(nb):
        m = (bidx == b) & solid
        if not m.any():
            continue
        used = np.zeros_like(m)
        nx, ny, nz = m.shape
        idx = np.argwhere(m)
        # y, z, x 순서
        order = np.lexsort((idx[:, 0], idx[:, 2], idx[:, 1]))
        for x, y, z in idx[order]:
            if used[x, y, z]:
                continue
            avail = m & ~used
            x1 = x + 1
            while x1 < nx and avail[x1, y, z]:
                x1 += 1
            z1 = z + 1
            while z1 < nz and avail[x:x1, y, z1].all():
                z1 += 1
            y1 = y + 1
            while y1 < ny and avail[x:x1, y1, z:z1].all():
                y1 += 1
            used[x:x1, y:y1, z:z1] = True
            out.append((b, (x, y, z), (x1, y1, z1)))
    return out


def build_boxes(solid, bidx, names, origin, vs):
    raw = greedy(solid, bidx, len(names))
    pad = np.pad(solid, 1)
    padb = np.pad(bidx, 1, constant_values=-1)
    boxes = []
    for b, (x0, y0, z0), (x1, y1, z1) in raw:
        faces = []
        # 각 면 바로 바깥 칸: 비었거나 다른 뼈면 보이는 면
        def vis(sl):
            return (~pad[sl]).any() or (padb[sl] != b).any()
        X0, X1, Y0, Y1, Z0, Z1 = x0 + 1, x1 + 1, y0 + 1, y1 + 1, z0 + 1, z1 + 1
        if vis((slice(X0, X1), slice(Y0, Y1), Z0 - 1)): faces.append('north')
        if vis((slice(X0, X1), slice(Y0, Y1), Z1)): faces.append('south')
        if vis((X1, slice(Y0, Y1), slice(Z0, Z1))): faces.append('east')
        if vis((X0 - 1, slice(Y0, Y1), slice(Z0, Z1))): faces.append('west')
        if vis((slice(X0, X1), Y1, slice(Z0, Z1))): faces.append('up')
        if vis((slice(X0, X1), Y0 - 1, slice(Z0, Z1))): faces.append('down')
        if not faces:
            continue
        bx = Box(names[b], origin + np.array([x0, y0, z0]) * vs, origin + np.array([x1, y1, z1]) * vs)
        bx.faces = faces
        boxes.append(bx)
    return boxes


# ================================================================== 텍스처

def face_dims(bx, f):
    sx, sy, sz = bx.hi - bx.lo
    return {'north': (sx, sy), 'south': (sx, sy), 'east': (sz, sy), 'west': (sz, sy), 'up': (sx, sz), 'down': (sx, sz)}[f]


def face_points(bx, f, u, v):
    """u,v (0~1) → 월드 점 (GeckoLib UV 방향 규칙)"""
    lo, hi = bx.lo, bx.hi
    o = np.ones_like(u)
    if f == 'north':
        return np.stack([hi[0] - u * (hi[0] - lo[0]), hi[1] - v * (hi[1] - lo[1]), lo[2] * o], -1)
    if f == 'south':
        return np.stack([lo[0] + u * (hi[0] - lo[0]), hi[1] - v * (hi[1] - lo[1]), hi[2] * o], -1)
    if f == 'east':
        return np.stack([hi[0] * o, hi[1] - v * (hi[1] - lo[1]), hi[2] - u * (hi[2] - lo[2])], -1)
    if f == 'west':
        return np.stack([lo[0] * o, hi[1] - v * (hi[1] - lo[1]), lo[2] + u * (hi[2] - lo[2])], -1)
    if f == 'up':
        return np.stack([hi[0] - u * (hi[0] - lo[0]), hi[1] * o, hi[2] - v * (hi[2] - lo[2])], -1)
    return np.stack([hi[0] - u * (hi[0] - lo[0]), lo[1] * o, lo[2] + v * (hi[2] - lo[2])], -1)


def layout(boxes, tex_w):
    items = []
    for i, bx in enumerate(boxes):
        for f in bx.faces:
            w, h = face_dims(bx, f)
            tw, th = max(1, int(round(w * bx.dens))), max(1, int(round(h * bx.dens)))
            items.append((th, tw, i, f))
    items.sort(key=lambda t: (-t[0], -t[1]))
    x = y = rowh = 0
    for th, tw, i, f in items:
        if x + tw > tex_w:
            x = 0; y += rowh; rowh = 0
        boxes[i].uv[f] = (x, y, tw, th)
        x += tw
        rowh = max(rowh, th)
    H = y + rowh
    return 1 << int(math.ceil(math.log2(max(H, 16))))


def bake(boxes, tex_w, shader):
    tex_h = layout(boxes, tex_w)
    # 모든 텍셀을 한꺼번에 모아 셰이더 호출 (빠름)
    allP, allN, dst, meta = [], [], [], []
    for i, bx in enumerate(boxes):
        for f in bx.faces:
            x0, y0, tw, th = bx.uv[f]
            ii, jj = np.meshgrid(np.arange(tw), np.arange(th))
            u = ((ii + 0.5) / tw).ravel(); v = ((jj + 0.5) / th).ravel()
            P = face_points(bx, f, u, v)
            allP.append(P)
            allN.append(np.tile(np.array(FACE_N[f], float), (len(P), 1)))
            dst.append(np.stack([(y0 + jj).ravel(), (x0 + ii).ravel()], -1))
            meta.append(np.full(len(P), i))
    P = np.concatenate(allP); N = np.concatenate(allN); D = np.concatenate(dst); B = np.concatenate(meta)
    col = np.zeros((len(P), 3))
    CH = 150000
    for s in range(0, len(P), CH):
        col[s:s + CH] = shader(P[s:s + CH], N[s:s + CH], [boxes[k] for k in B[s:s + CH]])
    img = np.zeros((tex_h, tex_w, 4), np.float32)
    img[D[:, 0], D[:, 1], :3] = col
    img[D[:, 0], D[:, 1], 3] = 1
    return Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8), 'RGBA'), tex_h


# ================================================================== 내보내기

def export_geo(path, identifier, bones, boxes, tex_w, tex_h):
    out = []
    for name, parent, pivot in bones:
        b = {'name': name, 'pivot': [round(-pivot[0], 4), round(pivot[1], 4), round(pivot[2], 4)]}
        if parent:
            b['parent'] = parent
        cubes = []
        for bx in boxes:
            if bx.bone != name:
                continue
            s = bx.hi - bx.lo
            cube = {'origin': [round(-bx.hi[0], 4), round(bx.lo[1], 4), round(bx.lo[2], 4)],
                    'size': [round(v, 4) for v in s], 'uv': {}}
            for f in bx.faces:
                x0, y0, tw, th = bx.uv[f]
                cube['uv'][f] = {'uv': [x0, y0], 'uv_size': [tw, th]}
            cubes.append(cube)
        if cubes:
            b['cubes'] = cubes
        out.append(b)
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.' + identifier, 'texture_width': tex_w, 'texture_height': tex_h,
                        'visible_bounds_width': 6, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 2, 0]},
        'bones': out}]}
    with open(path, 'w') as fp:
        json.dump(geo, fp, separators=(',', ':'))


# ================================================================== 미리보기 (게임과 비슷한 면 밝기)

MC_SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}


def render(boxes, tex, yaw=30, pitch=8, size=900, scale=None, center=None, bg=(46, 44, 40), mc_light=True, height=None):
    T = np.asarray(tex.convert('RGBA'), np.float32) / 255.0
    a, b = math.radians(yaw), math.radians(pitch)
    Ry = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    Rx = np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]])
    Rv = Rx @ Ry
    lo = np.min([bx.lo for bx in boxes], 0); hi = np.max([bx.hi for bx in boxes], 0)
    if center is None:
        center = (lo + hi) / 2
    if scale is None:
        scale = size * 0.92 / (height or (hi[1] - lo[1]))
    img = np.zeros((size, size, 3), np.float32); img[:] = np.array(bg) / 255
    zb = np.full((size, size), np.inf, np.float32)
    for bx in boxes:
        for f in bx.faces:
            n = Rv @ np.array(FACE_N[f], float)
            if n[2] > 1e-6:
                continue
            w, h = face_dims(bx, f)
            nu, nv = max(2, int(w * scale * 1.5) + 1), max(2, int(h * scale * 1.5) + 1)
            uu, vv = np.meshgrid((np.arange(nu) + 0.5) / nu, (np.arange(nv) + 0.5) / nv)
            u, v = uu.ravel(), vv.ravel()
            P = face_points(bx, f, u, v)
            Q = (P - center) @ Rv.T
            sx = (size / 2 - Q[:, 0] * scale).astype(int)
            sy = (size / 2 - Q[:, 1] * scale).astype(int)
            z = Q[:, 2]
            ok = (sx >= 0) & (sy >= 0) & (sx < size) & (sy < size)
            x0, y0, tw, th = bx.uv[f]
            tx = np.minimum(x0 + (u * tw).astype(int), x0 + tw - 1)
            ty = np.minimum(y0 + (v * th).astype(int), y0 + th - 1)
            col = T[ty, tx, :3] * (MC_SHADE[f] * 0.35 + 0.65 if mc_light else 1.0)
            sx, sy, z, col = sx[ok], sy[ok], z[ok], col[ok]
            o = np.argsort(-z)
            sx, sy, z, col = sx[o], sy[o], z[o], col[o]
            c = z < zb[sy, sx]
            zb[sy[c], sx[c]] = z[c]
            img[sy[c], sx[c]] = col[c]
    return Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8))
