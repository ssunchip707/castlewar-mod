package com.castlewar.game;

import net.minecraft.scoreboard.ScoreHolder;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** 코인은 스코어보드 "cw_coin" 에 저장되고 사이드바에 표시된다. */
public class Coins {
	public static final String OBJECTIVE = "cw_coin";

	public static ScoreboardObjective objective(ServerScoreboard sb) {
		ScoreboardObjective obj = sb.getNullableObjective(OBJECTIVE);
		if (obj == null) {
			obj = sb.addObjective(OBJECTIVE, ScoreboardCriterion.DUMMY, Text.literal("💰 코인").formatted(Formatting.GOLD, Formatting.BOLD),
					ScoreboardCriterion.RenderType.INTEGER, true, null);
		}
		return obj;
	}

	public static void showSidebar(ServerScoreboard sb) {
		sb.setObjectiveSlot(ScoreboardDisplaySlot.SIDEBAR, objective(sb));
	}

	/** 이름만 있는 점수 주인 (팀 머리말이 들어간 표시 이름을 점수에 저장하지 않기 위해) */
	private static ScoreHolder holder(ServerPlayerEntity p) {
		return ScoreHolder.fromName(p.getNameForScoreboard());
	}

	public static int get(ServerPlayerEntity p) {
		ServerScoreboard sb = p.getServer().getScoreboard();
		return sb.getOrCreateScore(holder(p), objective(sb)).getScore();
	}

	public static void set(ServerPlayerEntity p, int value) {
		ServerScoreboard sb = p.getServer().getScoreboard();
		var score = sb.getOrCreateScore(holder(p), objective(sb));
		score.setScore(Math.max(0, value));
		// 사이드바가 팀 머리말([레드])을 직접 붙이므로 표시 이름은 비워둔다 (안 그러면 [레드] [레드] 로 두 번 나옴)
		score.setDisplayText(null);
	}

	public static void add(ServerPlayerEntity p, int delta) {
		set(p, get(p) + delta);
	}

	public static boolean spend(ServerPlayerEntity p, int amount) {
		int c = get(p);
		if (c < amount) return false;
		set(p, c - amount);
		return true;
	}
}
