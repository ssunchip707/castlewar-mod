package com.castlewar.game;

public enum MobKind {
	ZOMBIE("zombie", "좀비", 20, 3, 10, 0x00AFAF, 0x799C65),
	SKELETON("skeleton", "스켈레톤", 16, 2, 15, 0xC1C1C1, 0x494949),
	CREEPER("creeper", "크리퍼", 20, 25, 25, 0x0DA70B, 0x000000),
	WITHER_SKELETON("wither_skeleton", "위더 스켈레톤", 40, 7, 35, 0x141414, 0x474D4D),
	GHAST("ghast", "가스트", 20, 4, 40, 0xF9F9F9, 0xBCBCBC),
	SPEAR_ZOMBIE("spear_zombie", "창 기병", 30, 2, 30, 0x6A6A54, 0x00AFAF);

	public final String id;
	public final String korean;
	public final int defaultHp;
	public final int defaultAtk;
	public final int defaultPrice;
	public final int eggPrimary;
	public final int eggSecondary;

	MobKind(String id, String korean, int hp, int atk, int price, int p, int s) {
		this.id = id;
		this.korean = korean;
		this.defaultHp = hp;
		this.defaultAtk = atk;
		this.defaultPrice = price;
		this.eggPrimary = p;
		this.eggSecondary = s;
	}

	/** 구매 시 필요한 다이아몬드 기본값 (센 몬스터만) */
	public int defaultDiamonds() {
		return switch (this) {
			case WITHER_SKELETON, SPEAR_ZOMBIE -> 1;
			case GHAST -> 2;
			default -> 0;
		};
	}

	/** ticks between attacks */
	public int attackInterval() {
		return switch (this) {
			case ZOMBIE -> 20;
			case SKELETON -> 30;
			case CREEPER -> 0;
			case WITHER_SKELETON -> 20;
			case GHAST -> 50;
			case SPEAR_ZOMBIE -> 8;
		};
	}

	public boolean ranged() {
		return this == SKELETON || this == GHAST;
	}

	public double range() {
		return switch (this) {
			case SKELETON -> 14.0;
			case GHAST -> 18.0;
			case SPEAR_ZOMBIE -> 2.8;
			case CREEPER -> 2.5;
			default -> 2.3;
		};
	}

	public String description() {
		return switch (this) {
			case ZOMBIE -> "기본 근접 몬스터";
			case SKELETON -> "멀리서 활을 쏘는 원거리 몬스터";
			case CREEPER -> "다가가서 자폭! 성문에 큰 피해";
			case WITHER_SKELETON -> "칼을 든 강한 스켈레톤";
			case GHAST -> "하늘을 날아다님. 원거리 공격으로만 맞출 수 있음";
			case SPEAR_ZOMBIE -> "좀비말을 타고 성문으로 돌진. 공격 속도 빠름";
		};
	}

	public static MobKind byId(String id) {
		for (MobKind k : values()) if (k.id.equalsIgnoreCase(id)) return k;
		return null;
	}
}
