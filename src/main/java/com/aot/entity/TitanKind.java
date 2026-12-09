package com.aot.entity;

/**
 * 거인 종류. id 는 GPT 에셋 파일 이름과 같다 (geo/entity/&lt;id&gt;.geo.json 등).
 * 크기 단위는 블럭. 체력은 마크 상한(1024) 이하.
 */
public enum TitanKind {
	// ---- 일반 거인 (뒷목 한 방이면 죽음)
	PURE_SMALL("pure_small", "소형 거인", 4.0f, 1.3f, 30, 6, 0.26, 0, false, 0xE8B89A),
	PURE_MEDIUM("pure_medium", "중형 거인", 7.0f, 2.1f, 50, 8, 0.27, 0, false, 0xD9A385),
	PURE_LARGE("pure_large", "대형 거인", 12.0f, 3.6f, 90, 12, 0.28, 2, false, 0xC98F72),
	PURE_FAT("pure_fat", "뚱보 거인", 6.0f, 3.0f, 70, 8, 0.22, 0, false, 0xF0C2A8),
	ABNORMAL_RUNNER("abnormal_runner", "기행종 (달리는 거인)", 9.0f, 2.4f, 60, 10, 0.42, 0, false, 0xD8A890),
	ABNORMAL_CRAWLER("abnormal_crawler", "기행종 (기어다니는 거인)", 3.5f, 3.0f, 50, 9, 0.38, 0, false, 0xCFA088),
	// ---- 지성 거인 (보스)
	ATTACK_TITAN("attack_titan", "진격의 거인", 15.0f, 4.2f, 400, 18, 0.33, 4, true, 0xB9785C),
	FEMALE_TITAN("female_titan", "여성형 거인", 14.0f, 3.8f, 380, 16, 0.36, 4, true, 0xE6B9A0),
	JAW_TITAN("jaw_titan", "턱 거인", 5.0f, 2.0f, 250, 14, 0.48, 6, true, 0xA8735A),
	CART_TITAN("cart_titan", "차력 거인", 4.0f, 3.0f, 300, 10, 0.42, 4, true, 0x9C7A64),
	WARHAMMER_TITAN("warhammer_titan", "전퇴 거인", 15.0f, 4.2f, 500, 20, 0.30, 8, true, 0xDDD6CC),
	ARMORED_TITAN("armored_titan", "갑옷 거인", 15.0f, 4.6f, 600, 20, 0.30, 20, true, 0xD8D2C4),
	BEAST_TITAN("beast_titan", "짐승 거인", 17.0f, 5.0f, 600, 22, 0.28, 6, true, 0x8A6A4E),
	COLOSSAL_TITAN("colossal_titan", "초대형 거인", 45.0f, 11.0f, 1000, 40, 0.20, 10, true, 0xB0453A),
	FOUNDING_TITAN("founding_titan", "시조 거인", 50.0f, 14.0f, 1024, 40, 0.18, 12, true, 0xE0D8C8);

	public final String id;
	public final String korean;
	public final float height, width;
	public final int hp;
	public final int damage;
	public final double speed;
	public final int armor;
	/** 지성 거인 (보스용, 뒷목도 한 방에 안 죽음) */
	public final boolean shifter;
	/** 임시 모델 피부색 */
	public final int skin;

	TitanKind(String id, String korean, float height, float width, int hp, int damage, double speed, int armor, boolean shifter, int skin) {
		this.id = id;
		this.korean = korean;
		this.height = height;
		this.width = width;
		this.hp = hp;
		this.damage = damage;
		this.speed = speed;
		this.armor = armor;
		this.shifter = shifter;
		this.skin = skin;
	}

	/** 직접 만든 GeckoLib 모델이 있는 거인 → 모델 키(블럭). 없으면 0 (임시 사람 모델) */
	public float modelHeight() {
		return switch (this) {
			case PURE_SMALL -> 65.5f / 16f; // 모델 키 65.5px
			default -> 0f;
		};
	}

	public boolean hasModel() {
		return modelHeight() > 0;
	}

	public static TitanKind byId(String id) {
		for (TitanKind k : values()) if (k.id.equals(id)) return k;
		return null;
	}
}
