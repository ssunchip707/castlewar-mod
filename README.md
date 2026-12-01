# 성 전쟁 (Castle War) 모드

마인크래프트 **Fabric 1.21.1** 용 2인 클래시로얄형 성 전쟁 미니게임 모드.

## 설치
1. Fabric Loader 1.21.1 + Fabric API 설치
2. [Releases → latest](../../releases/tag/latest) 에서 `castlewar-x.x.x.jar` 다운로드
3. `mods` 폴더에 넣기 (서버/클라이언트 둘 다 필요)

## 빠른 시작
```
/cw build                 # 성 2개 생성 (레드=서쪽, 블루=동쪽, 간격 150). 코어는 나선계단 중앙 타워 꼭대기, 특수 돌은 직접 배치 (/cw give <p> ore)
/cw start <레드> <블루>    # 게임 시작 (룰북, 상점 스폰알 2개, 곡괭이 지급)
```
난이도가 **평화로움**이면 몬스터가 사라지니 쉬움 이상으로 해주세요.

## 명령어 (OP 필요)
| 명령어 | 설명 |
|---|---|
| `/cw build` | 성 2개 + 경기장 생성 |
| `/cw start <red> <blue>` | 게임 시작 |
| `/cw stop` | 게임 중지, 몬스터/포탑 정리 |
| `/cw team <player> red\|blue` | 팀 지정 |
| `/cw give <player> ore [개수]` | 특수 돌 지급 |
| `/cw give <player> shop` / `turretshop` | 상점 / 포탑 상점 스폰알 |
| `/cw give <player> rulebook` | 룰북 |
| `/cw give <player> egg <종류> [개수]` | 몬스터 스폰알 |
| `/cw gatehp <값>` / `/cw corehp <값>` | 성문 / 코어 체력 |
| `/cw mob <종류> hp\|atk\|price <값>` | 몬스터 체력 / 공격력 / 가격 |
| `/cw mob <종류> diamonds <값>` | 몬스터 구매 시 필요한 다이아몬드 |
| `/cw shopprice <상품> <값>` | 플레이어 탭 상품 가격 (예: `iron_sword`, `potion_healing`, `cobble_to_diamond`) |
| `/cw sell cobblestone\|iron\|gold\|diamond <값>` | 광물 판매가 |
| `/cw coins <player> set\|add <값>` | 코인 조절 |
| `/cw orerespawn <초>` | 특수 돌 재생 시간 |
| `/cw turretrange <값>` / `/cw ghastscale <값>` / `/cw startcoins <값>` / `/cw gap <값>` | 기타 |
| `/cw settings` | 현재 설정 보기 |

몬스터 종류: `zombie`, `skeleton`, `creeper`, `wither_skeleton`, `ghast`, `spear_zombie`

설정은 `config/castlewar.json` 에 저장됩니다.
