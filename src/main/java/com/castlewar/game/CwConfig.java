package com.castlewar.game;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/** 명령어로 조절 가능한 모든 수치. config/castlewar.json 에 저장된다. */
public class CwConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static CwConfig instance;

	public static class MobStats {
		public int hp;
		public double atk;
		/** 코인 가격 */
		public int price;
		/** 코인과 함께 필요한 에메랄드 개수 */
		public int emeralds;
		/** 코인과 함께 필요한 철 개수 */
		public int iron;

		public MobStats() {}

		public MobStats(int hp, double atk, int price, int emeralds, int iron) {
			this.hp = hp;
			this.atk = atk;
			this.price = price;
			this.emeralds = emeralds;
			this.iron = iron;
		}

		public String priceText() {
			StringBuilder b = new StringBuilder();
			if (price > 0) b.append(price).append(" 코인");
			if (emeralds > 0) b.append(b.length() > 0 ? " + " : "").append("에메랄드 ").append(emeralds).append("개");
			if (iron > 0) b.append(b.length() > 0 ? " + " : "").append("철 ").append(iron).append("개");
			return b.length() > 0 ? b.toString() : "무료";
		}
	}

	/** 설정 파일 버전 (옛 설정 자동 업그레이드용) */
	public int configVersion = 0;
	public int gateHp = 500;
	public int coreHp = 200;
	public int startCoins = 0;
	public int oreRespawnSeconds = 3;
	public double ghastScale = 0.5;
	public int turretRange = 28;
	/** 포탑 스켈레톤 한 마리 공격력 */
	public int turretAtk = 4;
	/** 포탑 2, 3, 4단계 업그레이드 가격 (코인) */
	public int[] turretPrices = {50, 80, 120};
	public int castleGap = 150;
	/** 조약돌 반 세트(32개)당 판매가 */
	public int sellCobblestone = 3;
	public int sellIron = 3;
	public int sellGold = 5;
	public int sellDiamond = 8;
	public Map<MobKind, MobStats> mobs = new EnumMap<>(MobKind.class);
	/** 플레이어 탭 상품 가격 (없으면 기본값) */
	public Map<String, Integer> shopPrices = new java.util.HashMap<>();

	public int shopPrice(String id, int def) {
		if (shopPrices == null) shopPrices = new java.util.HashMap<>();
		Integer v = shopPrices.get(id);
		return v != null ? v : def;
	}

	public MobStats stats(MobKind kind) {
		MobStats s = mobs.get(kind);
		if (s == null) {
			s = defaults(kind);
			mobs.put(kind, s);
		}
		return s;
	}

	/** 8.0 → "8", 8.5 → "8.5" */
	public static String num(double v) {
		return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
	}

	public static MobStats defaults(MobKind k) {
		return new MobStats(k.defaultHp, k.defaultAtk, k.defaultPrice, k.defaultEmeralds, k.defaultIron);
	}

	public int turretPrice(int nextLevel) {
		if (turretPrices == null || turretPrices.length < 3) turretPrices = new int[]{50, 80, 120};
		return turretPrices[Math.max(0, Math.min(2, nextLevel - 2))];
	}

	public static CwConfig get() {
		if (instance == null) load();
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("castlewar.json");
	}

	public static void load() {
		CwConfig cfg = null;
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				cfg = GSON.fromJson(r, CwConfig.class);
			} catch (Exception e) {
				com.castlewar.CastleWar.LOGGER.error("castlewar.json 읽기 실패", e);
			}
		}
		if (cfg == null) cfg = new CwConfig();
		if (cfg.mobs == null) cfg.mobs = new EnumMap<>(MobKind.class);
		cfg.mobs.remove(null);
		if (cfg.shopPrices == null) cfg.shopPrices = new java.util.HashMap<>();
		for (MobKind k : MobKind.values()) cfg.stats(k);
		if (cfg.configVersion < 3) {
			// v3 밸런스 패치: 몬스터/판매가/상점 가격을 새 기본값으로
			CwConfig d = new CwConfig();
			for (MobKind k : MobKind.values()) cfg.mobs.put(k, defaults(k));
			cfg.sellCobblestone = d.sellCobblestone;
			cfg.sellIron = d.sellIron;
			cfg.sellGold = d.sellGold;
			cfg.sellDiamond = d.sellDiamond;
			cfg.turretAtk = d.turretAtk;
			cfg.turretPrices = d.turretPrices;
			cfg.shopPrices.clear();
			cfg.configVersion = 3;
		}
		if (cfg.configVersion < 4) {
			// v4: 돌 곡괭이 10코인, 철골렘 1.5배, 헤비 좀비 체력 40
			cfg.shopPrices.remove("stone_pickaxe");
			cfg.mobs.put(MobKind.GOLEM, defaults(MobKind.GOLEM));
			cfg.stats(MobKind.HEAVY_ZOMBIE).hp = MobKind.HEAVY_ZOMBIE.defaultHp;
			cfg.configVersion = 4;
		}
		if (cfg.turretPrices == null || cfg.turretPrices.length < 3) cfg.turretPrices = new int[]{50, 80, 120};
		instance = cfg;
		save();
	}

	public static void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer w = Files.newBufferedWriter(path())) {
				GSON.toJson(instance, w);
			}
		} catch (Exception e) {
			com.castlewar.CastleWar.LOGGER.error("castlewar.json 저장 실패", e);
		}
	}
}
