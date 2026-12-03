package com.castlewar.mob;

import com.castlewar.game.CastleData;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.GameState;
import com.castlewar.registry.CwEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 성 전쟁 가스트 화염구. 블럭을 부수지 않고, 성문/적에게만 피해를 준다.
 * 바닐라처럼 플레이어가 때리면 되받아칠 수 있고, 되받아친 화염구는 가스트를 한 방에 잡는다.
 */
public class CwFireballEntity extends FireballEntity {
	private CwTeam team;
	private float damage = 4.0f;

	public CwFireballEntity(EntityType<? extends FireballEntity> type, World world) {
		super(type, world);
	}

	public CwFireballEntity(World world, LivingEntity owner, CwTeam team, float damage) {
		this(CwEntities.FIREBALL, world);
		this.setOwner(owner);
		this.team = team;
		this.damage = damage;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.getWorld().isClient && this.age > 200) this.discard();
	}

	private boolean deflected() {
		return this.getOwner() instanceof PlayerEntity;
	}

	@Override
	protected void onCollision(HitResult hit) {
		if (!(this.getWorld() instanceof ServerWorld world)) return;
		if (hit.getType() == HitResult.Type.MISS) return;
		Entity owner = this.getOwner();
		GameState gs = GameState.get(world.getServer());
		if (hit instanceof EntityHitResult eh) {
			Entity target = eh.getEntity();
			if (deflected()) {
				// 되받아친 화염구: 맞은 대상에게 피해 (가스트는 바닐라 규칙대로 한 방)
				target.damage(world.getDamageSources().fireball(this, owner), damage);
			} else if (team != null && GameManager.isEnemyOf(team, target, gs)) {
				target.damage(world.getDamageSources().fireball(this, owner), damage);
			}
		} else if (hit instanceof BlockHitResult bh && team != null && !deflected()) {
			CwTeam enemy = team.opposite();
			CastleData c = gs.castle(enemy);
			if (c != null && gs.gate(enemy) > 0) {
				Box gate = c.gateBox().expand(2.0);
				if (gate.contains(Vec3d.ofCenter(bh.getBlockPos()))) {
					GameManager.damageGate(world, enemy, Math.max(1, Math.round(damage)));
				}
			}
		}
		Vec3d p = this.getPos();
		world.spawnParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		world.spawnParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 15, 0.4, 0.4, 0.4, 0.05);
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_GENERIC_BURN, SoundCategory.HOSTILE, 1.5f, 1.0f);
		this.discard();
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		if (team != null) nbt.putString("cwTeam", team.id);
		nbt.putFloat("cwDamage", damage);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		team = CwTeam.byId(nbt.getString("cwTeam"));
		if (nbt.contains("cwDamage")) damage = nbt.getFloat("cwDamage");
	}
}
