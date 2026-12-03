package com.castlewar.game;

import com.castlewar.shop.PlayerShop;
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
				+ "§7조약돌§r 70%\n"
				+ "§f철§r 15%\n"
				+ "§e금§r 10%\n"
				+ "§b다이아몬드§r 5%\n\n"
				+ "캔 돌은 " + cfg.oreRespawnSeconds + "초 뒤에 다시 생겨요.\n"
				+ "§l행운§r 곡괭이면 광물이 더 나와요!");
		pages.add("§2§l💰 상점§r\n\n"
				+ "상점 NPC를 우클릭!\n\n"
				+ "§l[판매]§r 광물 → 코인\n"
				+ "조약돌 32개 " + cfg.sellCobblestone + " / 철 " + cfg.sellIron + "\n"
				+ "금 " + cfg.sellGold + " / 다이아 " + cfg.sellDiamond + "\n\n"
				+ "§l[몬스터]§r 스폰알\n"
				+ "§l[플레이어]§r 철 장비, 돌 곡괭이, 음식, §a에메랄드§r 물약\n"
				+ "에메랄드는 " + PlayerShop.ENTRIES.stream().filter(e -> e.id().equals("emerald")).findFirst().map(PlayerShop.Entry::price).orElse(150) + "코인에 1개\n"
				+ "§l[강화]§r 인챈트 뽑기");
		StringBuilder prices = new StringBuilder("§5§l👾 몬스터 가격§r\n\n");
		for (MobKind k : MobKind.values()) {
			CwConfig.MobStats s = cfg.stats(k);
			prices.append("§l").append(k.korean).append("§r ").append(s.priceText()).append("\n");
		}
		pages.add(prices.toString());
		pages.add("§5§l👾 몬스터 특징§r\n\n"
				+ "§l크리퍼§r 다가가서 자폭\n"
				+ "§l가스트§r 날면서 화염구! 화염구를 때리면 되받아칠 수 있어요\n"
				+ "§l워든§r 체력 500 최강\n"
				+ "§l골렘/눈사람§r 5분 뒤 사라져요\n"
				+ "§l눈사람§r 7칸 거리 공격\n"
				+ "§l수비 철골렘§r 내 성 땅을 우클릭해 소환, 성에 들어온 적을 막아줘요");
		pages.add("§9§l🪄 몬스터 소환§r\n\n"
				+ "스폰알을 우클릭하면 하늘 시점으로 바뀌어요.\n\n"
				+ "§a초록§r = 소환 가능\n§c빨강§r = 소환 불가\n\n"
				+ "좌클릭: 소환\nWASD: 화면 이동\n휠: 확대/축소\n§lShift: 취소§r\n\n"
				+ "상대 성 바깥 주변에만 소환돼요.");
		pages.add("§c§l⚔ 공격 규칙§r\n\n"
				+ "1. 성문은 투명해서 §l플레이어는 지나갈 수 있지만§r 몬스터는 못 지나가요.\n\n"
				+ "2. 성문이 있으면 몬스터는 §l성문만§r 공격해요. 부서지면 플레이어를 공격!\n\n"
				+ "3. 몬스터는 코어를 때리지 않아요. 코어는 §l직접§r 부숴야 해요. (PVP!)");
		pages.add("§3§l🏹 포탑§r\n\n"
				+ "탑 4개에 1단계 스켈레톤이 1마리씩 기본으로 있어요.\n\n"
				+ "포탑 상점에서 §e코인§r으로 업그레이드:\n"
				+ "2단계 " + cfg.turretPrice(2) + "코인 (2마리)\n"
				+ "3단계 " + cfg.turretPrice(3) + "코인 (3마리)\n"
				+ "4단계 " + cfg.turretPrice(4) + "코인 (4마리)\n\n"
				+ "한 마리 공격력 " + cfg.turretAtk);
		pages.add("§d§l✨ 강화§r\n\n"
				+ "강화할 아이템을 손에 들고 상점 §l강화§r 탭에서 클릭!\n\n"
				+ "§l효율/행운§r 곡괭이\n§l보호§r 갑옷\n§l날카§r 검/도끼\n\n"
				+ "1~5단계, 단계가 높을수록 확률이 낮아요.\n§c실패하면 아이템이 부서질 수 있어요!§r\n(효율/행운 1단계는 안전)");

		List<RawFilteredPair<Text>> list = new ArrayList<>();
		for (String p : pages) list.add(RawFilteredPair.of(Text.literal(p)));
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponentTypes.WRITTEN_BOOK_CONTENT, new WrittenBookContentComponent(
				RawFilteredPair.of("성 전쟁 룰북"), "성 전쟁", 0, list, true));
		return book;
	}
}
