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
		public int atk;
		public int price;
		/** 구매 시 코인과 함께 필요한 다이아몬드 개수 */
		public int diamonds;

		public MobStats() {}

		public MobStats(int hp, int atk, int price, int diamonds) {
			this.hp = hp;
			this.atk = atk;
			this.price = price;
			this.diamonds = diamonds;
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
	public int castleGap = 150;
	public int sellCobblestone = 1;
	public int sellIron = 4;
	public int sellGold = 8;
	public int sellDiamond = 15;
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
			s = new MobStats(kind.defaultHp, kind.defaultAtk, kind.defaultPrice, kind.defaultDiamonds());
			mobs.put(kind, s);
		}
		return s;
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
		if (cfg.shopPrices == null) cfg.shopPrices = new java.util.HashMap<>();
		for (MobKind k : MobKind.values()) cfg.stats(k);
		if (cfg.configVersion < 2) {
			for (MobKind k : MobKind.values()) cfg.stats(k).diamonds = k.defaultDiamonds();
			cfg.configVersion = 2;
		}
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
