package com.castlewar.command;

import com.castlewar.game.CastleBuilder;
import com.castlewar.game.Coins;
import com.castlewar.game.CwConfig;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.GameState;
import com.castlewar.game.MobKind;
import com.castlewar.game.RuleBook;
import com.castlewar.registry.CwItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiConsumer;
import java.util.function.Function;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class CwCommands {
	public static void register(CommandDispatcher<ServerCommandSource> d) {
		LiteralArgumentBuilder<ServerCommandSource> root = literal("cw").requires(s -> s.hasPermissionLevel(2));

		root.then(literal("build").executes(ctx -> {
			ServerCommandSource src = ctx.getSource();
			ok(src, "성을 짓는 중... (몇 초 걸릴 수 있어요)");
			CastleBuilder.buildArena(src.getWorld(), BlockPos.ofFloored(src.getPosition()));
			ok(src, "레드 성(서쪽)과 블루 성(동쪽)을 지었어요! 성벽 사이 간격: " + CwConfig.get().castleGap + "블럭");
			return 1;
		}));

		root.then(literal("start")
				.then(argument("red", EntityArgumentType.player())
						.then(argument("blue", EntityArgumentType.player()).executes(ctx -> {
							ServerPlayerEntity red = EntityArgumentType.getPlayer(ctx, "red");
							ServerPlayerEntity blue = EntityArgumentType.getPlayer(ctx, "blue");
							String err = GameManager.startGame(red, blue);
							if (err != null) return fail(ctx.getSource(), err);
							ok(ctx.getSource(), "게임 시작! 레드: " + red.getName().getString() + " / 블루: " + blue.getName().getString());
							return 1;
						}))));

		root.then(literal("stop").executes(ctx -> {
			GameManager.stopGame();
			ok(ctx.getSource(), "게임을 멈추고 몬스터/포탑을 정리했어요.");
			return 1;
		}));

		root.then(literal("reset").executes(ctx -> {
			GameManager.resetGame();
			ok(ctx.getSource(), "플레이 기록을 지웠어요. (팀, 코인, 성 체력 보스바, 포탑, 몬스터) 성 건물과 설정은 그대로예요.");
			return 1;
		}));

		for (CwTeam t : CwTeam.values()) {
			root.then(literal("team").then(argument("player", EntityArgumentType.player()).then(literal(t.id).executes(ctx -> {
				ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
				GameManager.setPlayerTeam(p, t);
				ok(ctx.getSource(), p.getName().getString() + " → " + t.korean + "팀");
				return 1;
			}))));
		}

		// /cw give <player> ...
		var give = argument("player", EntityArgumentType.player());
		give.then(literal("ore")
				.executes(ctx -> giveItem(ctx, CwItems.ORE_STONE, 64))
				.then(argument("count", IntegerArgumentType.integer(1, 6400)).executes(ctx -> giveItem(ctx, CwItems.ORE_STONE, IntegerArgumentType.getInteger(ctx, "count")))));
		give.then(literal("shop").executes(ctx -> giveItem(ctx, CwItems.SHOP_EGG, 1)));
		give.then(literal("turretshop").executes(ctx -> giveItem(ctx, CwItems.TURRET_SHOP_EGG, 1)));
		give.then(literal("rulebook").executes(ctx -> {
			EntityArgumentType.getPlayer(ctx, "player").giveItemStack(RuleBook.create());
			ok(ctx.getSource(), "룰북을 지급했어요.");
			return 1;
		}));
		give.then(literal("gate").executes(ctx -> giveItem(ctx, CwItems.CASTLE_GATE, 64)));
		give.then(literal("core").executes(ctx -> giveItem(ctx, CwItems.CASTLE_CORE, 27)));
		var egg = literal("egg");
		for (MobKind k : MobKind.values()) {
			egg.then(literal(k.id)
					.executes(ctx -> giveItem(ctx, CwItems.egg(k), 1))
					.then(argument("count", IntegerArgumentType.integer(1, 640)).executes(ctx -> giveItem(ctx, CwItems.egg(k), IntegerArgumentType.getInteger(ctx, "count")))));
		}
		give.then(egg);
		root.then(literal("give").then(give));

		// 수치 조절
		root.then(intSetting("gatehp", 1, c -> c.gateHp, (c, v) -> {
			c.gateHp = v;
			GameState gs = GameState.get(GameManager.server());
			for (CwTeam t : CwTeam.values()) if (!gs.running || gs.gate(t) > v) gs.gateHp.put(t, gs.gate(t) > 0 || !gs.running ? v : 0);
			gs.markDirty();
		}, "성문 체력"));
		root.then(intSetting("corehp", 1, c -> c.coreHp, (c, v) -> {
			c.coreHp = v;
			GameState gs = GameState.get(GameManager.server());
			for (CwTeam t : CwTeam.values()) if (!gs.running || gs.core(t) > v) gs.coreHp.put(t, v);
			gs.markDirty();
		}, "코어 체력"));
		root.then(intSetting("startcoins", 0, c -> c.startCoins, (c, v) -> c.startCoins = v, "시작 코인"));
		root.then(intSetting("orerespawn", 0, c -> c.oreRespawnSeconds, (c, v) -> c.oreRespawnSeconds = v, "특수 돌 재생 시간(초, 0=재생 안 함)"));
		root.then(intSetting("turretrange", 4, c -> c.turretRange, (c, v) -> c.turretRange = v, "포탑 사거리"));
		root.then(intSetting("turretatk", 0, c -> c.turretAtk, (c, v) -> c.turretAtk = v, "포탑 스켈레톤 한 마리 공격력"));
		var tp = literal("turretprice");
		for (int lv = 2; lv <= GameManager.TURRET_MAX; lv++) {
			int level = lv;
			tp.then(intSetting(String.valueOf(level), 0, c -> c.turretPrice(level), (c, v) -> {
				c.turretPrice(level);
				c.turretPrices[level - 2] = v;
			}, "포탑 " + level + "단계 업그레이드 가격"));
		}
		root.then(tp);
		root.then(intSetting("gap", 20, c -> c.castleGap, (c, v) -> c.castleGap = v, "성 사이 간격 (다음 /cw build 부터 적용)"));
		root.then(literal("ghastscale").then(argument("value", DoubleArgumentType.doubleArg(0.1, 2.0)).executes(ctx -> {
			CwConfig.get().ghastScale = DoubleArgumentType.getDouble(ctx, "value");
			CwConfig.save();
			ok(ctx.getSource(), "가스트 크기 = " + CwConfig.get().ghastScale + " (새로 소환되는 가스트부터 적용)");
			return 1;
		})));

		var mob = literal("mob");
		for (MobKind k : MobKind.values()) {
			var km = literal(k.id);
			km.then(literal("hp").then(argument("value", IntegerArgumentType.integer(1)).executes(ctx -> {
				CwConfig.get().stats(k).hp = IntegerArgumentType.getInteger(ctx, "value");
				CwConfig.save();
				ok(ctx.getSource(), k.korean + " 체력 = " + CwConfig.get().stats(k).hp);
				return 1;
			})));
			km.then(literal("atk").then(argument("value", DoubleArgumentType.doubleArg(0)).executes(ctx -> {
				CwConfig.get().stats(k).atk = DoubleArgumentType.getDouble(ctx, "value");
				CwConfig.save();
				ok(ctx.getSource(), k.korean + " 공격력 = " + CwConfig.num(CwConfig.get().stats(k).atk));
				return 1;
			})));
			km.then(literal("price").then(argument("value", IntegerArgumentType.integer(0)).executes(ctx -> {
				CwConfig.get().stats(k).price = IntegerArgumentType.getInteger(ctx, "value");
				CwConfig.save();
				ok(ctx.getSource(), k.korean + " 코인 가격 = " + CwConfig.get().stats(k).price);
				return 1;
			})));
			km.then(literal("emeralds").then(argument("value", IntegerArgumentType.integer(0)).executes(ctx -> {
				CwConfig.get().stats(k).emeralds = IntegerArgumentType.getInteger(ctx, "value");
				CwConfig.save();
				ok(ctx.getSource(), k.korean + " 필요 에메랄드 = " + CwConfig.get().stats(k).emeralds);
				return 1;
			})));
			km.then(literal("iron").then(argument("value", IntegerArgumentType.integer(0)).executes(ctx -> {
				CwConfig.get().stats(k).iron = IntegerArgumentType.getInteger(ctx, "value");
				CwConfig.save();
				ok(ctx.getSource(), k.korean + " 필요 철 = " + CwConfig.get().stats(k).iron);
				return 1;
			})));
			mob.then(km);
		}
		root.then(mob);

		var shop = literal("shopprice");
		for (com.castlewar.shop.PlayerShop.Entry e : com.castlewar.shop.PlayerShop.ENTRIES) {
			shop.then(literal(e.id())
					.executes(ctx -> {
						ok(ctx.getSource(), e.korean() + " 가격 = " + e.priceText());
						return 1;
					})
					.then(argument("value", IntegerArgumentType.integer(0)).executes(ctx -> {
						CwConfig.get().shopPrices.put(e.id(), IntegerArgumentType.getInteger(ctx, "value"));
						CwConfig.save();
						ok(ctx.getSource(), e.korean() + " 가격 = " + e.priceText());
						return 1;
					})));
		}
		root.then(shop);

		var sell = literal("sell");
		sell.then(intSetting("cobblestone", 0, c -> c.sellCobblestone, (c, v) -> c.sellCobblestone = v, "조약돌 반 세트(32개) 판매가"));
		sell.then(intSetting("iron", 0, c -> c.sellIron, (c, v) -> c.sellIron = v, "철 판매가"));
		sell.then(intSetting("gold", 0, c -> c.sellGold, (c, v) -> c.sellGold = v, "금 판매가"));
		sell.then(intSetting("diamond", 0, c -> c.sellDiamond, (c, v) -> c.sellDiamond = v, "다이아 판매가"));
		root.then(sell);

		root.then(literal("coins").then(argument("player", EntityArgumentType.player())
				.then(literal("set").then(argument("value", IntegerArgumentType.integer(0)).executes(ctx -> {
					ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
					Coins.set(p, IntegerArgumentType.getInteger(ctx, "value"));
					ok(ctx.getSource(), p.getName().getString() + " 코인 = " + Coins.get(p));
					return 1;
				})))
				.then(literal("add").then(argument("value", IntegerArgumentType.integer()).executes(ctx -> {
					ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
					Coins.add(p, IntegerArgumentType.getInteger(ctx, "value"));
					ok(ctx.getSource(), p.getName().getString() + " 코인 = " + Coins.get(p));
					return 1;
				})))));

		root.then(literal("settings").executes(ctx -> {
			CwConfig c = CwConfig.get();
			ServerCommandSource s = ctx.getSource();
			s.sendFeedback(() -> Text.literal("===== 성 전쟁 설정 =====").formatted(Formatting.GOLD), false);
			line(s, "성문 체력 (gatehp)", c.gateHp);
			line(s, "코어 체력 (corehp)", c.coreHp);
			line(s, "시작 코인 (startcoins)", c.startCoins);
			line(s, "특수 돌 재생 초 (orerespawn)", c.oreRespawnSeconds);
			line(s, "포탑 사거리 (turretrange)", c.turretRange);
			line(s, "포탑 공격력 (turretatk)", c.turretAtk);
			s.sendFeedback(() -> Text.literal("포탑 업그레이드 가격 (turretprice): 2단계 " + c.turretPrice(2) + " / 3단계 " + c.turretPrice(3) + " / 4단계 " + c.turretPrice(4)), false);
			line(s, "성 간격 (gap)", c.castleGap);
			s.sendFeedback(() -> Text.literal("가스트 크기 (ghastscale): " + c.ghastScale), false);
			s.sendFeedback(() -> Text.literal("판매가: 조약돌 32개 " + c.sellCobblestone + " / 철 " + c.sellIron + " / 금 " + c.sellGold + " / 다이아 " + c.sellDiamond), false);
			for (MobKind k : MobKind.values()) {
				CwConfig.MobStats st = c.stats(k);
				s.sendFeedback(() -> Text.literal(k.korean + " (" + k.id + "): 체력 " + st.hp + " / 공격력 " + CwConfig.num(st.atk) + " / 가격 " + st.priceText()).formatted(Formatting.AQUA), false);
			}
			GameState gs = GameState.get(GameManager.server());
			for (CwTeam t : CwTeam.values()) {
				s.sendFeedback(() -> Text.literal(t.korean + "팀 현재: 성문 " + gs.gate(t) + " / 코어 " + gs.core(t)).formatted(t.formatting), false);
			}
			return 1;
		}));

		root.then(literal("reload").executes(ctx -> {
			CwConfig.load();
			ok(ctx.getSource(), "config/castlewar.json 을 다시 불러왔어요.");
			return 1;
		}));

		d.register(root);
	}

	private static LiteralArgumentBuilder<ServerCommandSource> intSetting(String name, int min, Function<CwConfig, Integer> getter,
																		  BiConsumer<CwConfig, Integer> setter, String label) {
		return literal(name)
				.executes(ctx -> {
					ok(ctx.getSource(), label + " = " + getter.apply(CwConfig.get()));
					return 1;
				})
				.then(argument("value", IntegerArgumentType.integer(min)).executes(ctx -> {
					int v = IntegerArgumentType.getInteger(ctx, "value");
					setter.accept(CwConfig.get(), v);
					CwConfig.save();
					GameManager.updateBars();
					ok(ctx.getSource(), label + " = " + v);
					return 1;
				}));
	}

	private static int giveItem(CommandContext<ServerCommandSource> ctx, Item item, int count) throws CommandSyntaxException {
		ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
		int left = count;
		while (left > 0) {
			int n = Math.min(left, item.getMaxCount());
			ItemStack st = new ItemStack(item, n);
			if (!p.giveItemStack(st)) p.dropItem(st, false);
			left -= n;
		}
		ok(ctx.getSource(), p.getName().getString() + "에게 " + new ItemStack(item).getName().getString() + " " + count + "개 지급");
		return 1;
	}

	private static void line(ServerCommandSource s, String k, int v) {
		s.sendFeedback(() -> Text.literal(k + ": " + v), false);
	}

	private static void ok(ServerCommandSource s, String msg) {
		s.sendFeedback(() -> Text.literal("[성 전쟁] ").formatted(Formatting.GOLD).append(Text.literal(msg).formatted(Formatting.WHITE)), true);
	}

	private static int fail(ServerCommandSource s, String msg) {
		s.sendError(Text.literal(msg));
		return 0;
	}
}
