package com.aot.game;

import com.aot.AotMod;
import com.aot.entity.TitanKind;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 설정 + 스테이지 구성. config/aot.json 에 저장되고, 고친 뒤 /aot reload 로 다시 읽는다.
 * 스테이지 1~5, 각 10웨이브. 각 웨이브는 (거인 종류, 마리 수, 역할) 목록.
 */
public class AotSettings {
	public static final int CURRENT_VERSION = 1;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	public int version = CURRENT_VERSION;
	/** 웨이브 사이 쉬는 시간(초) */
	public int intermissionSeconds = 10;
	/** 거인이 한 마리씩 나오는 간격(틱, 20틱=1초) */
	public int spawnIntervalTicks = 20;
	/** 뒷목이 아닌 곳을 때렸을 때 피해 배율 */
	public double bodyDamageMultiplier = 0.25;
	/** 지성 거인 뒷목 피해 배율 */
	public double napeDamageMultiplier = 6.0;
	/** 일반 거인은 뒷목 한 방에 처치 */
	public boolean pureNapeInstantKill = true;
	/** 거인 재생 */
	public boolean titanRegen = true;
	public List<Stage> stages = defaultStages();

	public static class Stage {
		public String name;
		public List<Wave> waves = new ArrayList<>();

		public Stage() {}

		Stage(String name) {
			this.name = name;
		}
	}

	public static class Wave {
		public List<Spawn> spawns = new ArrayList<>();

		Wave add(TitanKind k, int count, String role) {
			if (count > 0) spawns.add(new Spawn(k.id, count, role));
			return this;
		}

		public int total() {
			int n = 0;
			for (Spawn s : spawns) n += s.count;
			return n;
		}
	}

	public static class Spawn {
		public String titan;
		public int count;
		/** normal / midboss / boss */
		public String role = "normal";

		public Spawn() {}

		Spawn(String titan, int count, String role) {
			this.titan = titan;
			this.count = count;
			this.role = role;
		}
	}

	public static AotSettings get() {
		return INSTANCE;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("aot.json");
	}

	public static String load() {
		Path p = path();
		try {
			if (Files.exists(p)) {
				try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
					AotSettings s = GSON.fromJson(r, AotSettings.class);
					if (s == null) throw new IllegalStateException("빈 파일");
					if (s.stages == null || s.stages.isEmpty()) s.stages = defaultStages();
					INSTANCE = s;
				}
			} else {
				INSTANCE = new AotSettings();
				save();
			}
			return null;
		} catch (Exception e) {
			AotMod.LOGGER.error("aot.json 읽기 실패", e);
			return e.getMessage();
		}
	}

	public static void resetToDefaults() {
		INSTANCE = new AotSettings();
		save();
	}

	public static void save() {
		try (Writer w = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
			GSON.toJson(INSTANCE, w);
		} catch (Exception e) {
			AotMod.LOGGER.error("aot.json 저장 실패", e);
		}
	}

	// ------------------------------------------------------------ 기본 스테이지

	private static final String[] NAMES = {"시간시나 구 방어전", "거대수의 숲", "트로스트 구 탈환", "월 마리아 최종 탈환전", "땅울림"};
	private static final TitanKind[] MID = {null, TitanKind.FEMALE_TITAN, TitanKind.CART_TITAN, TitanKind.ARMORED_TITAN, TitanKind.COLOSSAL_TITAN};
	private static final TitanKind[] BOSS = {TitanKind.ATTACK_TITAN, TitanKind.JAW_TITAN, TitanKind.WARHAMMER_TITAN, TitanKind.BEAST_TITAN, TitanKind.FOUNDING_TITAN};
	/** 스테이지별 일반 거인 비율: 소형, 중형, 대형, 뚱보, 달리기, 기어다니기 */
	private static final int[][] MIX = {
			{50, 30, 0, 20, 0, 0},
			{30, 35, 10, 15, 5, 5},
			{20, 30, 20, 10, 10, 10},
			{15, 25, 30, 10, 10, 10},
			{10, 20, 35, 10, 15, 10},
	};
	private static final TitanKind[] PURES = {TitanKind.PURE_SMALL, TitanKind.PURE_MEDIUM, TitanKind.PURE_LARGE, TitanKind.PURE_FAT, TitanKind.ABNORMAL_RUNNER, TitanKind.ABNORMAL_CRAWLER};
	// 주의: 위 표들(NAMES, MIX ...)보다 뒤에 있어야 함. 앞에 두면 기본값 만들 때 표가 아직 null 이라 서버가 켜지자마자 크래시.
	private static AotSettings INSTANCE = new AotSettings();

	public static List<Stage> defaultStages() {
		List<Stage> list = new ArrayList<>();
		for (int s = 1; s <= 5; s++) {
			Stage st = new Stage(s + "스테이지: " + NAMES[s - 1]);
			for (int w = 1; w <= 10; w++) {
				Wave wave = new Wave();
				int n = w == 10 ? 4 + s * 2 : 2 + w + (s - 1) * 2;
				addPures(wave, s, w, n);
				if (w == 5 && MID[s - 1] != null) wave.add(MID[s - 1], 1, "midboss");
				if (w == 10) wave.add(BOSS[s - 1], 1, "boss");
				st.waves.add(wave);
			}
			list.add(st);
		}
		return list;
	}

	private static void addPures(Wave wave, int s, int w, int n) {
		int[] mix = MIX[s - 1];
		int[] cnt = new int[PURES.length];
		int sum = 0;
		for (int i = 0; i < PURES.length; i++) {
			cnt[i] = (int) Math.floor(n * mix[i] / 100.0);
			sum += cnt[i];
		}
		cnt[0] += Math.max(0, n - sum);
		if (s == 1) {
			// 1스테이지: 뒤로 갈수록 기행종이 섞임
			if (w >= 6) cnt[4] += 1 + (w - 6) / 2;
			if (w >= 8) cnt[5] += 1;
		}
		for (int i = 0; i < PURES.length; i++) wave.add(PURES[i], cnt[i], "normal");
	}
}
