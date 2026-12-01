package com.castlewar.game;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WrittenBookContentComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** 게임 시작 시 지급되는 룰북 (현재 설정값이 반영됨). */
public class RuleBook {
	public static ItemStack create() {
		CwConfig cfg = CwConfig.get();
		List<String> pages = new ArrayList<>();
		pages.add("§4§l⚔ 성 전쟁 룰북 ⚔§r\n\n"
				+ "두 명이 각자의 성을 지키고, §c상대 성의 코어§r를 먼저 부수면 승리!\n\n"
				+ "§l성의 구성§r\n"
				+ "· 성문 (체력 " + cfg.gateHp + ")\n"
				+ "· 코어 - 중앙 타워 꼭대기 (체력 " + cfg.coreHp + ")\n"
				+ "· 포탑 - 네 꼭짓점의 탑 4개");
		pages.add("§6§l⛏ 광물 캐기§r\n\n"
				+ "성 안의 §8특수 돌§r을 캐면 광물이 나와요.\n\n"
				+ "§7조약돌§r 55%\n"
				+ "§f철§r 20%\n"
				+ "§e금§r 15%\n"
				+ "§b다이아몬드§r 10%\n\n"
				+ "캔 돌은 " + cfg.oreRespawnSeconds + "초 뒤에 다시 생겨요.");
		pages.add("§2§l💰 상점§r\n\n"
				+ "상점 NPC를 우클릭하면 상점이 열려요.\n\n"
				+ "§l[판매]§r 광물을 코인으로\n"
				+ "조약돌 " + cfg.sellCobblestone + " / 철 " + cfg.sellIron + "\n"
				+ "금 " + cfg.sellGold + " / 다이아 " + cfg.sellDiamond + "\n"
				+ "'전부 팔기' 버튼으로 한 번에!\n\n"
				+ "§l[몬스터]§r 스폰알 구매\n"
				+ "§l[플레이어]§r 철 장비, 방패, 활, 음식\n"
				+ "물약은 §a에메랄드§r로 구매\n(에메랄드는 코인으로 교환)");
		StringBuilder prices = new StringBuilder("§5§l👾 몬스터 가격§r\n\n");
		for (MobKind k : MobKind.values()) {
			CwConfig.MobStats s = cfg.stats(k);
			prices.append("§l").append(k.korean).append("§r ").append(s.price).append("코인").append(s.diamonds > 0 ? "§b+다이아" + s.diamonds + "§r" : "").append("\n§7 체력").append(s.hp)
					.append(" 공격").append(s.atk).append("§r\n");
		}
		pages.add(prices.toString());
		pages.add("§5§l👾 몬스터 특징§r\n\n"
				+ "§l크리퍼§r 다가가서 자폭\n"
				+ "§l스켈레톤§r 원거리 공격\n"
				+ "§l위더 스켈레톤§r 칼 든 강한 스켈레톤\n"
				+ "§l가스트§r 하늘을 날아요! 활이나 포탑으로만 맞출 수 있어요\n"
				+ "§l창 기병§r 좀비말을 타고 성문으로 돌진, 공격이 빨라요");
		pages.add("§9§l🪄 몬스터 소환§r\n\n"
				+ "스폰알을 우클릭하면 하늘 시점으로 바뀌어요.\n\n"
				+ "§a초록§r = 소환 가능\n§c빨강§r = 소환 불가\n\n"
				+ "좌클릭: 소환\nWASD: 화면 이동\n휠: 확대/축소\n§lShift: 취소§r\n\n"
				+ "상대 성 바깥 주변에만 소환돼요.");
		pages.add("§c§l⚔ 공격 규칙§r\n\n"
				+ "1. 성문이 있으면 몬스터는 §l성문만§r 공격해요.\n\n"
				+ "2. 성문이 부서지면 몬스터는 상대 §l플레이어§r를 공격해요.\n\n"
				+ "3. 몬스터는 코어를 때리지 않아요! 코어는 §l직접 들어가서§r 때려 부숴야 해요. (PVP!)");
		pages.add("§3§l🏹 포탑§r\n\n"
				+ "포탑 상점에서 §b다이아몬드§r로 탑 위에 스켈레톤을 설치해요.\n\n"
				+ "설치(1렙) 다이아 1\n2렙 다이아 2\n3렙 다이아 4\n4렙 다이아 8\n5렙 다이아 16\n\n"
				+ "공격력 = 레벨\n탑 4개에 각각 설치 가능!");

		List<RawFilteredPair<Text>> list = new ArrayList<>();
		for (String p : pages) list.add(RawFilteredPair.of(Text.literal(p)));
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponentTypes.WRITTEN_BOOK_CONTENT, new WrittenBookContentComponent(
				RawFilteredPair.of("성 전쟁 룰북"), "성 전쟁", 0, list, true));
		return book;
	}
}
