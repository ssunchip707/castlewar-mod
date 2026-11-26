package com.castlewar.game;

import net.minecraft.util.Formatting;

public enum CwTeam {
	RED("red", "레드", Formatting.RED, 0xE03030),
	BLUE("blue", "블루", Formatting.BLUE, 0x3060E0);

	public final String id;
	public final String korean;
	public final Formatting formatting;
	public final int rgb;

	CwTeam(String id, String korean, Formatting formatting, int rgb) {
		this.id = id;
		this.korean = korean;
		this.formatting = formatting;
		this.rgb = rgb;
	}

	public CwTeam opposite() {
		return this == RED ? BLUE : RED;
	}

	public String tag() {
		return "cw_" + id;
	}

	public String scoreboardTeam() {
		return "cw_" + id;
	}

	public static CwTeam byId(String id) {
		for (CwTeam t : values()) if (t.id.equalsIgnoreCase(id)) return t;
		return null;
	}
}
