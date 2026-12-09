"""사람형 거인 공용 애니메이션 (GeckoLib/bedrock 형식).
부호 (bedrock 값 기준): 팔/다리 앞으로 = X 음수, 몸 앞으로 숙임 = X 양수, 턱 벌림 = X 양수, 오른팔 옆으로 들기 = Z 양수.
"""
import json, math


def loop_kf(length, fn, steps=8):
    out = {}
    for i in range(steps + 1):
        t = length * i / steps
        out[f"{t:.3f}".rstrip('0').rstrip('.') if t else "0.0"] = [round(v, 2) for v in fn(t / length * 2 * math.pi)]
    return out


def kf(*pairs):
    return {f"{t}": v for t, v in pairs}


def humanoid(name, walk_len=1.4, run_len=0.8, sway=1.0):
    A = {}
    p = f"animation.{name}."
    # 가만히: 숨쉬기 + 멍하게 고개 갸웃
    A[p + 'idle'] = {"loop": True, "animation_length": 4.0, "bones": {
        "body": {"rotation": loop_kf(4.0, lambda a: (2 + math.sin(a) * 1.2, 0, 0))},
        "head": {"rotation": loop_kf(4.0, lambda a: (math.sin(a) * 4, math.sin(a * 0.5) * 8 * sway, math.sin(a + 1) * 6 * sway))},
        "jaw": {"rotation": loop_kf(4.0, lambda a: (1 + math.sin(a) * 1, 0, 0))},
        "right_arm": {"rotation": loop_kf(4.0, lambda a: (-3 + math.sin(a) * 2, 0, 3 + math.sin(a) * 1.5))},
        "left_arm": {"rotation": loop_kf(4.0, lambda a: (-3 + math.sin(a + 0.5) * 2, 0, -3 - math.sin(a) * 1.5))},
    }}
    # 걷기: 어기적거리는 걸음, 몸이 좌우로 흔들림
    W = walk_len
    A[p + 'walk'] = {"loop": True, "animation_length": W, "bones": {
        "right_leg": {"rotation": loop_kf(W, lambda a: (math.sin(a) * 28, 0, 0))},
        "left_leg": {"rotation": loop_kf(W, lambda a: (-math.sin(a) * 28, 0, 0))},
        "right_arm": {"rotation": loop_kf(W, lambda a: (-math.sin(a) * 18 - 4, 0, 4))},
        "left_arm": {"rotation": loop_kf(W, lambda a: (math.sin(a) * 18 - 4, 0, -4))},
        "body": {"rotation": loop_kf(W, lambda a: (5, math.sin(a) * 5, math.cos(a) * 4 * sway)),
                 "position": loop_kf(W, lambda a: (0, abs(math.sin(a)) * 0.8, 0))},
        "head": {"rotation": loop_kf(W, lambda a: (-3, -math.sin(a) * 5, -math.cos(a) * 7 * sway))},
    }}
    R = run_len
    A[p + 'run'] = {"loop": True, "animation_length": R, "bones": {
        "right_leg": {"rotation": loop_kf(R, lambda a: (math.sin(a) * 50 - 5, 0, 0))},
        "left_leg": {"rotation": loop_kf(R, lambda a: (-math.sin(a) * 50 - 5, 0, 0))},
        "right_arm": {"rotation": loop_kf(R, lambda a: (-math.sin(a) * 45 - 20, 0, 8))},
        "left_arm": {"rotation": loop_kf(R, lambda a: (math.sin(a) * 45 - 20, 0, -8))},
        "body": {"rotation": loop_kf(R, lambda a: (18, math.sin(a) * 8, 0)),
                 "position": loop_kf(R, lambda a: (0, abs(math.sin(a)) * 1.6, 0))},
        "head": {"rotation": loop_kf(R, lambda a: (-14, -math.sin(a) * 6, 0))},
        "jaw": {"rotation": loop_kf(R, lambda a: (8 + math.sin(a * 2) * 4, 0, 0))},
    }}
    # 잡기: 오른손을 쭉 뻗어 움켜쥠
    A[p + 'attack_grab'] = {"animation_length": 1.0, "bones": {
        "right_arm": {"rotation": kf((0.0, [0, 0, 0]), (0.3, [-105, -10, 10]), (0.55, [-85, -5, 5]), (1.0, [0, 0, 0]))},
        "right_hand": {"rotation": kf((0.0, [0, 0, 0]), (0.3, [0, 0, -20]), (0.5, [0, 0, 25]), (1.0, [0, 0, 0]))},
        "body": {"rotation": kf((0.0, [0, 0, 0]), (0.3, [14, -12, 0]), (0.6, [10, -6, 0]), (1.0, [0, 0, 0]))},
        "head": {"rotation": kf((0.0, [0, 0, 0]), (0.3, [-10, 8, 0]), (1.0, [0, 0, 0]))},
        "jaw": {"rotation": kf((0.0, [0, 0, 0]), (0.3, [18, 0, 0]), (0.6, [4, 0, 0]), (1.0, [0, 0, 0]))},
    }}
    # 휘두르기
    A[p + 'attack_swipe'] = {"animation_length": 0.8, "bones": {
        "right_arm": {"rotation": kf((0.0, [0, 0, 0]), (0.25, [-60, 20, 75]), (0.45, [-85, -10, -25]), (0.8, [0, 0, 0]))},
        "body": {"rotation": kf((0.0, [0, 0, 0]), (0.25, [4, 18, 0]), (0.45, [8, -22, 0]), (0.8, [0, 0, 0]))},
        "head": {"rotation": kf((0.0, [0, 0, 0]), (0.25, [0, -10, 0]), (0.45, [0, 12, 0]), (0.8, [0, 0, 0]))},
    }}
    # 먹기: 두 손으로 입에 넣고 씹음
    A[p + 'eat'] = {"animation_length": 1.6, "bones": {
        "right_arm": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-125, 0, -28]), (1.2, [-125, 0, -28]), (1.6, [0, 0, 0]))},
        "left_arm": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-120, 0, 26]), (1.2, [-120, 0, 26]), (1.6, [0, 0, 0]))},
        "head": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-18, 0, 0]), (1.2, [-12, 0, 0]), (1.6, [0, 0, 0]))},
        "jaw": {"rotation": kf((0.0, [0, 0, 0]), (0.35, [32, 0, 0]), (0.6, [2, 0, 0]), (0.8, [24, 0, 0]), (1.0, [2, 0, 0]), (1.2, [20, 0, 0]), (1.4, [0, 0, 0]))},
        "body": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-4, 0, 0]), (1.6, [0, 0, 0]))},
    }}
    # 포효
    A[p + 'roar'] = {"animation_length": 2.0, "bones": {
        "head": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-30, 0, 0]), (1.6, [-28, 0, 0]), (2.0, [0, 0, 0]))},
        "jaw": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [38, 0, 0]), (1.6, [36, 0, 0]), (2.0, [0, 0, 0]))},
        "body": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-10, 0, 0]), (1.6, [-8, 0, 0]), (2.0, [0, 0, 0]))},
        "right_arm": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-20, 0, 35]), (1.6, [-20, 0, 35]), (2.0, [0, 0, 0]))},
        "left_arm": {"rotation": kf((0.0, [0, 0, 0]), (0.4, [-20, 0, -35]), (1.6, [-20, 0, -35]), (2.0, [0, 0, 0]))},
    }}
    # 죽음: 무릎 꺾이며 고개 떨굼 (몸이 옆으로 쓰러지는 건 마크 기본 연출)
    A[p + 'death'] = {"animation_length": 2.0, "loop": "hold_on_last_frame", "bones": {
        "head": {"rotation": kf((0.0, [0, 0, 0]), (0.8, [35, 0, 15]), (2.0, [40, 0, 20]))},
        "jaw": {"rotation": kf((0.0, [0, 0, 0]), (0.8, [25, 0, 0]), (2.0, [28, 0, 0]))},
        "right_arm": {"rotation": kf((0.0, [0, 0, 0]), (1.0, [-20, 0, 30]), (2.0, [-25, 0, 35]))},
        "left_arm": {"rotation": kf((0.0, [0, 0, 0]), (1.0, [-30, 0, -20]), (2.0, [-35, 0, -25]))},
        "right_leg": {"rotation": kf((0.0, [0, 0, 0]), (1.0, [-25, 0, 5]), (2.0, [-30, 0, 5]))},
        "body": {"rotation": kf((0.0, [0, 0, 0]), (1.0, [15, 0, 0]), (2.0, [18, 0, 0]))},
    }}
    return {"format_version": "1.8.0", "animations": A}


if __name__ == '__main__':
    import sys
    name, out = sys.argv[1], sys.argv[2]
    json.dump(humanoid(name), open(out, 'w'), indent=1)
