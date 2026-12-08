# 진격의 거인 모드: GPT용 에셋 규격 (v1)

GPT는 이 문서의 **파일 이름과 규격 그대로** 만들어 주세요. 코드가 이 이름으로 파일을 찾기 때문에 이름이 하나라도 다르면 게임에 안 나와요.

- 모드 ID: `aot`
- 게임 버전: Minecraft Java 1.21.1 (Fabric)
- 모델 도구: **Blockbench**, 프로젝트 형식 **"GeckoLib Animated Model"** (GeckoLib 플러그인 설치 필요)
- 내보내기: Blockbench 메뉴 File > Export > **Export GeckoLib Model** (모델 `.geo.json`) + **Export Animations** (`.animation.json`) + 텍스처 `.png`
- 원본 `.bbmodel` 파일도 같이 주세요(나중에 수정용).

---

## 1. 거인 (엔티티) 15종

### 1-1. 파일 이름 (kind 자리에 아래 표의 영문 ID)

| 종류 | 경로 |
|---|---|
| 모델 | `geo/entity/<kind>.geo.json` |
| 애니메이션 | `animations/entity/<kind>.animation.json` |
| 텍스처 | `textures/entity/titan/<kind>.png` |
| 원본 | `bbmodel/<kind>.bbmodel` |

예시: 진격의 거인은 `geo/entity/attack_titan.geo.json`, `animations/entity/attack_titan.animation.json`, `textures/entity/titan/attack_titan.png`

### 1-2. 거인 목록

| 영문 ID (kind) | 이름 | 게임 속 키 (블럭) | 모양 메모 | 텍스처 해상도 |
|---|---|---|---|---|
| `pure_small` | 소형 거인 | 4 | 평범한 알몸 인간형, 멍한 웃는 얼굴 | 128x128 |
| `pure_medium` | 중형 거인 | 7 | 마른 체형, 긴 팔 | 128x128 |
| `pure_large` | 대형 거인 | 12 | 근육질 중년 남성형 | 128x128 |
| `pure_fat` | 뚱보 거인 | 6 | 배가 크고 다리가 짧음 | 128x128 |
| `abnormal_runner` | 기행종 (달리는 거인) | 9 | 가늘고 긴 팔다리, 앞으로 숙인 자세 | 128x128 |
| `abnormal_crawler` | 기행종 (기어다니는 거인) | 키 3.5, 길이 8 | 네 발로 기는 자세 | 128x128 |
| `attack_titan` | 진격의 거인 | 15 | 긴 머리, 날카로운 이빨, 근육질 | 256x256 |
| `female_titan` | 여성형 거인 | 14 | 금발, 날씬한 근육질, 피부 결정 | 256x256 |
| `jaw_titan` | 턱 거인 | 5 | 작고 날렵, 단단한 턱과 발톱 | 256x256 |
| `cart_titan` | 차력 거인 | 키 4, 길이 7 | **네 발** 동물형, 등에 짐받이 | 256x256 |
| `warhammer_titan` | 전퇴 거인 | 15 | 하얀 결정 갑주, 가면 같은 얼굴 | 256x256 |
| `armored_titan` | 갑옷 거인 | 15 | 전신 하얀 갑옷판, 빛나는 눈 | 256x256 |
| `beast_titan` | 짐승 거인 | 17 | 털 많은 원숭이형, 팔이 매우 김 | 256x256 |
| `colossal_titan` | 초대형 거인 | 45 | 피부 없는 근육, 증기, 성벽(40블럭)보다 큼 | 256x256 |
| `founding_titan` | 시조 거인 | 50 | 거대한 뼈 몸통, 등뼈가 드러난 형태 | 256x256 |

### 1-3. 모델 크기 규칙
- **모든 거인은 키 32픽셀(=2블럭)로 모델링**해 주세요. 게임 속 키(위 표)로 키우는 건 코드가 해요.
  - 네 발 거인(`abnormal_crawler`, `cart_titan`)은 **길이 32픽셀** 기준.
- 발바닥이 Blockbench 바닥(Y=0), 몸 중앙이 X=0, Z=0. 얼굴은 **북쪽(-Z)** 을 봐요.
- 텍스처 UV는 **Per-face UV** 권장. 위 표 해상도로 만들어 주세요.

### 1-4. 뼈대(bone) 이름: 꼭 이 이름 그대로
코드가 이 이름으로 머리를 돌리고 뒷목 판정을 해요. 계층(부모 > 자식)도 지켜 주세요.

```
root
 └ body
    ├ head
    │  └ jaw            (입, 잡아먹기 애니메이션용)
    ├ nape              (빈 뼈 또는 작은 큐브. 뒷목 정확한 위치. 판정 기준점)
    ├ right_arm
    │  └ right_hand
    ├ left_arm
    │  └ left_hand
    ├ right_leg
    └ left_leg
```
- 네 발 거인은 다리를 `right_leg`, `left_leg`(뒷다리) + `right_arm`, `left_arm`(앞다리)로 써 주세요.
- 추가 뼈(머리카락, 꼬리, 증기 등)는 자유롭게 넣어도 돼요. 위 이름만 있으면 돼요.

### 1-5. 애니메이션 이름: `animation.<kind>.<동작>`
예: `animation.attack_titan.walk`

| 동작 | 반복 | 필수 대상 | 설명 |
|---|---|---|---|
| `idle` | 반복 | 전부 | 가만히 숨쉬기 |
| `walk` | 반복 | 전부 | 걷기 |
| `run` | 반복 | 전부 | 달리기 |
| `attack_grab` | 1회 (약 1초) | 전부 | 손을 뻗어 잡기 |
| `attack_swipe` | 1회 (약 0.8초) | 전부 | 팔 휘두르기 |
| `eat` | 1회 (약 1.5초) | 일반 거인 6종 | 잡은 사람 입에 넣기 |
| `roar` | 1회 (약 2초) | 지성 거인 9종 | 등장 포효 |
| `death` | 1회 (약 2초, 마지막 자세 유지) | 전부 | 쓰러지기 + 증기 |

`walk`, `run`은 **제자리 걷기**로 만들어 주세요(앞으로 이동하는 건 코드가 해요).

---

## 2. 아이템 텍스처 (16x16 PNG)

경로: `textures/item/<이름>.png`

| 파일 이름 | 내용 |
|---|---|
| `odm_gear.png` | 입체기동장치 |
| `ultrahard_blade.png` | 초경질 블레이드 (칼날) |
| `blade_handle.png` | 블레이드 손잡이 (칼날 없음) |
| `gas_canister.png` | 가스통 |
| `signal_flare.png` | 신호탄 |
| `thunder_spear.png` | 뇌창 |

### 착용 모델 (선택, 있으면 좋음)
- `geo/item/odm_gear_worn.geo.json` + `textures/item/odm_gear_worn.png` (64x64)
- 플레이어 허리에 차는 입체기동장치. 플레이어 모델 기준(키 32픽셀) 위치로 만들어 주세요. 뼈 이름: `root` > `belt`, `left_tank`, `right_tank`, `left_hook`, `right_hook`

---

## 3. UI / HUD (PNG, 배경 투명)

경로: `textures/gui/<이름>.png`

| 파일 이름 | 크기(px) | 내용 |
|---|---|---|
| `hud_gas_bar.png` | 182x10 | 가스 게이지 틀 + 채움 (위 5px 빈 틀, 아래 5px 채운 바) |
| `hud_blade_icon.png` | 16x16 | 칼날 개수 아이콘 |
| `hud_wave_banner.png` | 256x64 | 화면 위쪽 "STAGE 1 - 3" 글씨가 올라갈 배경 띠 (글씨는 코드가 씀) |
| `hud_boss_frame.png` | 256x32 | 보스 이름/체력 틀 |
| `stage_clear.png` | 512x128 | "STAGE CLEAR" 연출 이미지 |
| `stage_select_bg.png` | 512x288 | 스테이지 선택 화면 배경 (월 마리아 느낌) |
| `stage_icon_1.png` ~ `stage_icon_5.png` | 64x64 | 스테이지 1~5 아이콘 (각 스테이지 보스 얼굴) |

색감: 조사병단 느낌(진녹색, 갈색 가죽, 낡은 금속). 글씨 들어갈 자리는 비워 주세요.

---

## 4. 전달 방법
- 다 만든 파일은 위 경로 그대로 폴더 구조를 유지해서 zip으로 묶어 이 스레드에 올려 주세요.
- 한 번에 다 안 해도 돼요. **우선순위: `pure_small` → `pure_medium` → `attack_titan` → 나머지.** 모델이 없는 거인은 코드가 임시 사람 모양으로 보여줘요.
