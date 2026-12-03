package com.castlewar.game;

public enum MobKind {
	// id, 이름, 체력, 공격력, 코인, 에메랄드, 철, 알 색1, 알 색2
	ZOMBIE("zombie", "좀비", 20, 3, 15, 0, 0, 0x00AFAF, 0x799C65),
	SKELETON("skeleton", "스켈레톤", 20, 3, 25, 0, 0, 0xC1C1C1, 0x494949),
	CREEPER("creeper", "크리퍼", 20, 25, 35, 0, 0, 0x0DA70B, 0x000000),
	HEAVY_ZOMBIE("heavy_zombie", "헤비 좀비", 35, 3, 50, 0, 0, 0x2F5C2F, 0x6B6B6B),
	GHAST("ghast", "가스트", 20, 4, 60, 0, 0, 0xF9F9F9, 0xBCBCBC),
	WITHER_SKELETON("wither_skeleton", "위더 스켈레톤", 20, 8, 55, 0, 0, 0x141414, 0x474D4D),
	WARDEN("warden", "워든", 500, 30, 300, 2, 0, 0x0F4649, 0x39D6E0),
	GOLEM("golem", "골렘", 100, 15, 0, 1, 0, 0xDBCDC2, 0x74A332),
	SNOW_GOLEM("snow_golem", "눈사람", 10, 8.5, 70, 0, 0, 0xFFFFFF, 0x81A4A4),
	GUARD_GOLEM("guard_golem", "수비 철골렘", 100, 15, 0, 2, 20, 0xDBCDC2, 0xFFD700);

	public final String id;
	public final String korean;
	public final int defaultHp;
	public final double defaultAtk;
	public final int defaultPrice;
	public final int defaultEmeralds;
	public final int defaultIron;
	public final int eggPrimary;
	public final int eggSecondary;

	MobKind(String id, String korean, int hp, double atk, int price, int emeralds, int iron, int p, int s) {
		this.id = id;
		this.korean = korean;
		this.defaultHp = hp;
		this.defaultAtk = atk;
		this.defaultPrice = price;
		this.defaultEmeralds = emeralds;
		this.defaultIron = iron;
		this.eggPrimary = p;
		this.eggSecondary = s;
	}

	/** 내 성 안에 소환해서 나를 지키는 몬스터 */
	public boolean defender() {
		return this == GUARD_GOLEM;
	}

	/** 지속 시간(초). 0 = 죽을 때까지 */
	public int lifetimeSeconds() {
		return switch (this) {
			case GOLEM, SNOW_GOLEM -> 300;
			default -> 0;
		};
	}

	/** ticks between attacks */
	public int attackInterval() {
		return switch (this) {
			case ZOMBIE, HEAVY_ZOMBIE, WITHER_SKELETON, GOLEM, GUARD_GOLEM, SNOW_GOLEM -> 20;
			case SKELETON -> 30;
			case CREEPER -> 0;
			case GHAST -> 50;
			case WARDEN -> 18;
		};
	}

	public boolean ranged() {
		return this == SKELETON || this == GHAST || this == SNOW_GOLEM;
	}

	public double range() {
		return switch (this) {
			case SKELETON -> 14.0;
			case GHAST -> 18.0;
			case SNOW_GOLEM -> 7.0;
			case CREEPER -> 2.5;
			case WARDEN, GOLEM, GUARD_GOLEM -> 2.8;
			default -> 2.3;
		};
	}

	public String description() {
		return switch (this) {
			case ZOMBIE -> "기본 근접 몬스터";
			case SKELETON -> "멀리서 활을 쏘는 원거리 몬스터";
			case CREEPER -> "다가가서 자폭! 성문에 큰 피해";
			case HEAVY_ZOMBIE -> "체력이 많은 덩치 큰 좀비";
			case GHAST -> "하늘을 날며 화염구 발사. 화염구를 때려서 되받아칠 수 있음";
			case WITHER_SKELETON -> "칼을 든 강한 스켈레톤";
			case WARDEN -> "체력 500, 한 방이 엄청 센 최강 몬스터";
			case GOLEM -> "튼튼한 철골렘. 5분 뒤 사라짐";
			case SNOW_GOLEM -> "7칸 거리에서 눈덩이 공격. 5분 뒤 사라짐";
			case GUARD_GOLEM -> "내 성 안에 소환. 성에 들어온 적을 막아줌";
		};
	}

	public static MobKind byId(String id) {
		for (MobKind k : values()) if (k.id.equalsIgnoreCase(id)) return k;
		return null;
	}
}
