# 성 전쟁 (Castle War) 모드

마인크래프트 **Fabric 1.21.1** 용 2인 클래시로얄형 성 전쟁 미니게임 모드.

## 설치
1. Fabric Loader 1.21.1 + Fabric API 설치
2. [Releases → latest](../../releases/tag/latest) 에서 `castlewar-x.x.x.jar` 다운로드
3. `mods` 폴더에 넣기 (서버/클라이언트 둘 다 필요)

## 빠른 시작
```
/cw build                 # 성 2개 생성 (레드=서쪽, 블루=동쪽, 간격 150). 코어는 나선계단 중앙 타워 꼭대기, 특수 돌은 직접 배치 (/cw give <p> ore)
/cw start <레드> <블루>    # 게임 시작 (룰북, 상점 스폰알 2개, 돌 곡괭이 지급)
```
난이도가 **평화로움**이면 몬스터가 사라지니 쉬움 이상으로 해주세요.

## 명령어 (OP 필요)
| 명령어 | 설명 |
|---|---|
| `/cw build` | 성 2개 + 경기장 생성 |
| `/cw start <red> <blue>` | 게임 시작 |
| `/cw stop` | 게임 중지, 몬스터/포탑 정리 |
| `/cw reset` | 플레이 기록 초기화 (팀, 코인, 성 체력 보스바, 포탑, 몬스터). 성 건물/설정은 유지 |
| `/cw team <player> red\|blue` | 팀 지정 |
| `/cw give <player> ore [개수]` | 특수 돌 지급 |
| `/cw give <player> shop` / `turretshop` | 상점 / 포탑 상점 스폰알 |
| `/cw give <player> rulebook` | 룰북 |
| `/cw give <player> egg <종류> [개수]` | 몬스터 스폰알 |
| `/cw gatehp <값>` / `/cw corehp <값>` | 성문 / 코어 체력 |
| `/cw mob <종류> hp\|atk\|price <값>` | 몬스터 체력 / 공격력 / 코인 가격 |
| `/cw mob <종류> emeralds\|iron <값>` | 몬스터 구매 시 필요한 에메랄드 / 철 |
| `/cw shopprice <상품> <값>` | 플레이어 탭 상품 가격 (예: `iron_sword`, `stone_pickaxe`, `potion_healing`, `emerald`) |
| `/cw sell cobblestone\|iron\|gold\|diamond <값>` | 광물 판매가 (조약돌은 32개당) |
| `/cw turretatk <값>` / `/cw turretprice 2\|3\|4 <값>` | 포탑 공격력 / 단계별 업그레이드 코인 |
| `/cw coins <player> set\|add <값>` | 코인 조절 |
| `/cw orerespawn <초>` | 특수 돌 재생 시간 |
| `/cw turretrange <값>` / `/cw ghastscale <값>` / `/cw startcoins <값>` / `/cw gap <값>` | 기타 |
| `/cw settings` | 현재 설정 보기 |

몬스터 종류: `zombie`, `skeleton`, `creeper`, `heavy_zombie`, `ghast`, `wither_skeleton`, `warden`, `golem`, `snow_golem`

## 밸런스 (v0.6.1 기본값)
- 특수 돌: 조약돌 70% / 철 15% / 금 10% / 다이아 5%
- 판매: 철 3 / 금 5 / 다이아 8 / 조약돌 32개 3 코인
- 몬스터: 좀비 15, 스켈레톤 25, 크리퍼 35, 헤비 좀비 50(체력 40, 포탑이 먼저 노림), 가스트 60, 위더 스켈레톤 55, 워든 300+에메랄드 2, 철골렘 에메랄드 1(5분, 체력 150·공격력 22.5), 눈사람 70(5분)
- 포탑: 탑마다 1단계(스켈레톤 1마리, 공격력 4) 기본, 2/3/4단계 50/80/120 코인 (단계 = 마리 수)
- 강화 탭: 효율·행운(곡괭이), 보호(갑옷), 날카(검/도끼) 1~5단계, 실패 시 파괴
- 성문: 투명, 플레이어는 통과 / 몬스터는 부서지기 전까지 막힘

설정은 `config/castlewar.json` 에 저장됩니다.
