package com.castlewar.mob;

import com.castlewar.game.CwConfig;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.MobKind;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;

public class MobSetup {
	public static final String TAG_MOB = "cw_mob";
	public static final String TAG_RIDER = "cw_rider";
	public static final String TAG_TURRET = "cw_turret";
	public static final String TAG_SHOP = "cw_shop";
	public static final String TAG_TURRET_SHOP = "cw_turret_shop";
	public static final String KIND_PREFIX = "cw_kind_";

	public static ItemStack teamHelmet(CwTeam team) {
		ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
		helmet.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(team.rgb, false));
		return helmet;
	}

	private static void noDrops(MobEntity mob) {
		Arrays.fill(mob.armorDropChances, 0.0f);
		Arrays.fill(mob.handDropChances, 0.0f);
		mob.setCanPickUpLoot(false);
	}

	private static void setAttr(MobEntity mob, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attr, double value) {
		EntityAttributeInstance inst = mob.getAttributeInstance(attr);
		if (inst != null) inst.setBaseValue(value);
	}

	/** 공통: 팀 태그, 지속성, 체력 등 */
	private static void common(MobEntity mob, MobKind kind, CwTeam team, int hp) {
		mob.addCommandTag(TAG_MOB);
		mob.addCommandTag(team.tag());
		mob.addCommandTag(KIND_PREFIX + kind.id);
		mob.setPersistent();
		noDrops(mob);
		setAttr(mob, EntityAttributes.GENERIC_MAX_HEALTH, hp);
		setAttr(mob, EntityAttributes.GENERIC_FOLLOW_RANGE, 96.0);
		setAttr(mob, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3);
		mob.setHealth(hp);
		mob.setCustomName(Text.literal("[" + team.korean + "] " + kind.korean).formatted(team.formatting));
		mob.setCustomNameVisible(true);
	}

	public static final String EXPIRE_PREFIX = "cw_expire_";

	public static MobEntity spawn(ServerWorld world, MobKind kind, CwTeam team, BlockPos ground, float yaw) {
		CwConfig.MobStats stats = CwConfig.get().stats(kind);
		double x = ground.getX() + 0.5, y = ground.getY() + 1, z = ground.getZ() + 0.5;
		boolean helmet = true;
		MobEntity mob;
		switch (kind) {
			case ZOMBIE -> {
				mob = EntityType.ZOMBIE.create(world);
				if (mob == null) return null;
				mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
			}
			case HEAVY_ZOMBIE -> {
				mob = EntityType.ZOMBIE.create(world);
				if (mob == null) return null;
				setAttr(mob, EntityAttributes.GENERIC_SCALE, 1.35);
				mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
			}
			case SKELETON -> {
				mob = EntityType.SKELETON.create(world);
				if (mob == null) return null;
				mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			}
			case CREEPER -> {
				mob = EntityType.CREEPER.create(world);
				if (mob == null) return null;
				helmet = false;
			}
			case WITHER_SKELETON -> {
				mob = EntityType.WITHER_SKELETON.create(world);
				if (mob == null) return null;
				mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
			}
			case GHAST -> {
				mob = EntityType.GHAST.create(world);
				if (mob == null) return null;
				setAttr(mob, EntityAttributes.GENERIC_SCALE, CwConfig.get().ghastScale);
				y += 3;
				helmet = false;
			}
			case WARDEN -> {
				mob = EntityType.WARDEN.create(world);
				if (mob == null) return null;
				helmet = false;
			}
			case GOLEM, GUARD_GOLEM -> {
				IronGolemEntity g = EntityType.IRON_GOLEM.create(world);
				if (g == null) return null;
				g.setPlayerCreated(true);
				mob = g;
				helmet = false;
			}
			case SNOW_GOLEM -> {
				mob = EntityType.SNOW_GOLEM.create(world);
				if (mob == null) return null;
				helmet = false;
			}
			default -> {
				return null;
			}
		}
		common(mob, kind, team, stats.hp);
		if (helmet) mob.equipStack(EquipmentSlot.HEAD, teamHelmet(team));
		if (kind.lifetimeSeconds() > 0) mob.addCommandTag(EXPIRE_PREFIX + (world.getTime() + kind.lifetimeSeconds() * 20L));
		mob.refreshPositionAndAngles(x, y, z, yaw, 0.0f);
		mob.setHeadYaw(yaw);
		mob.setBodyYaw(yaw);
		world.spawnEntity(mob);
		return mob;
	}

	/** 지속 시간이 있는 몬스터가 사라지는 시각 (월드 시간), 없으면 -1 */
	public static long expireAt(Entity e) {
		for (String t : e.getCommandTags()) {
			if (t.startsWith(EXPIRE_PREFIX)) {
				try {
					return Long.parseLong(t.substring(EXPIRE_PREFIX.length()));
				} catch (NumberFormatException ignored) {
				}
			}
		}
		return -1;
	}

	public static MobKind kindOf(Entity e) {
		for (String t : e.getCommandTags()) {
			if (t.startsWith(KIND_PREFIX)) return MobKind.byId(t.substring(KIND_PREFIX.length()));
		}
		return null;
	}

	public static CwTeam teamOf(Entity e) {
		for (CwTeam t : CwTeam.values()) if (e.getCommandTags().contains(t.tag())) return t;
		return null;
	}

	/** 엔티티가 월드에 로드될 때마다 호출: 바닐라 AI를 지우고 성 전쟁 AI를 붙인다. */
	public static void onLoad(Entity entity) {
		if (!(entity instanceof MobEntity mob)) return;
		if (mob.getCommandTags().contains(TAG_MOB)) {
			MobKind kind = kindOf(mob);
			CwTeam team = teamOf(mob);
			if (kind == null || team == null) return;
			mob.goalSelector.clear(g -> true);
			mob.targetSelector.clear(g -> true);
			mob.goalSelector.add(0, kind.defender() ? new CwGuardGoal(mob, kind, team) : new CwAttackGoal(mob, kind, team));
			GameManager.joinScoreboardTeam(mob, team);
		} else if (mob.getCommandTags().contains(TAG_RIDER) || mob.getCommandTags().contains(TAG_TURRET)) {
			mob.goalSelector.clear(g -> true);
			mob.targetSelector.clear(g -> true);
			mob.setAiDisabled(true);
			CwTeam team = teamOf(mob);
			if (team != null) GameManager.joinScoreboardTeam(mob, team);
		} else if (mob.getCommandTags().contains(TAG_SHOP) || mob.getCommandTags().contains(TAG_TURRET_SHOP)) {
			mob.setAiDisabled(true);
		}
	}
}
