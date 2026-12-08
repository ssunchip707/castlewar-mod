package com.aot.entity;

import com.aot.game.AotSettings;
import com.aot.registry.AotEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 거인. 몸은 거의 안 아프고 뒷목(목덜미)을 베야 한다.
 * 일반 거인은 뒷목 한 방에 죽고, 지성 거인은 뒷목에 큰 피해.
 */
public class TitanEntity extends HostileEntity implements GeoEntity {
	private int lastHitAge = -1000;
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	public TitanEntity(EntityType<? extends TitanEntity> type, World world) {
		super(type, world);
		this.setPersistent();
		this.experiencePoints = 10;
	}

	public TitanKind kind() {
		TitanKind k = AotEntities.kindOf(getType());
		return k == null ? TitanKind.PURE_SMALL : k;
	}

	public static DefaultAttributeContainer.Builder createAttributes(TitanKind k) {
		return HostileEntity.createHostileAttributes()
				.add(EntityAttributes.GENERIC_MAX_HEALTH, Math.min(1024, k.hp))
				.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, k.damage)
				.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, k.speed)
				.add(EntityAttributes.GENERIC_ARMOR, Math.min(30, k.armor))
				.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 96.0)
				.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
				.add(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 1.5)
				.add(EntityAttributes.GENERIC_STEP_HEIGHT, Math.min(8.0, Math.max(1.0, k.height * 0.35)))
				.add(EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 256.0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(1, new TitanGoal(this));
		this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, false));
	}

	/** 공격 사거리 (수평) */
	public double reach() {
		TitanKind k = kind();
		return k.width * 0.5 + k.height * 0.35 + 1.0;
	}

	/** 뒷목 판정: 공격자 눈높이가 거인 키의 62% 이상이고, 거인 등 뒤(또는 바로 위)에서 때렸을 때 */
	public boolean isNapeHit(LivingEntity attacker) {
		TitanKind k = kind();
		Vec3d eye = attacker.getEyePos();
		double relY = eye.y - getY();
		if (relY < k.height * 0.62) return false;
		double yaw = Math.toRadians(this.bodyYaw);
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double dx = eye.x - getX(), dz = eye.z - getZ();
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < k.width * 0.3) return true;
		double dot = (dx * fx + dz * fz) / len;
		return dot < -0.1;
	}

	@Override
	public boolean damage(DamageSource source, float amount) {
		Entity att = source.getAttacker();
		if (att instanceof LivingEntity le && !(att instanceof TitanEntity) && !getWorld().isClient) {
			AotSettings cfg = AotSettings.get();
			if (isNapeHit(le)) {
				if (!kind().shifter && cfg.pureNapeInstantKill) amount = getMaxHealth() * 4;
				else amount = (float) (amount * cfg.napeDamageMultiplier);
				ServerWorld sw = (ServerWorld) getWorld();
				Vec3d nape = getPos().add(0, kind().height * 0.85, 0);
				sw.spawnParticles(ParticleTypes.CRIT, nape.x, nape.y, nape.z, 30, 0.6, 0.6, 0.6, 0.3);
				sw.spawnParticles(ParticleTypes.CLOUD, nape.x, nape.y, nape.z, 20, 0.5, 0.5, 0.5, 0.05);
				sw.playSound(null, nape.x, nape.y, nape.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 2.0f, 0.7f);
				if (le instanceof ServerPlayerEntity sp) sp.sendMessage(Text.literal("뒷목 명중!").formatted(Formatting.GOLD, Formatting.BOLD), true);
			} else {
				amount = (float) (amount * cfg.bodyDamageMultiplier);
			}
		}
		boolean hit = super.damage(source, amount);
		if (hit) lastHitAge = this.age;
		return hit;
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && isAlive()) {
			// 재생: 5초간 안 맞으면 초당 최대체력 1% 회복 + 김
			if (AotSettings.get().titanRegen && age % 20 == 0 && age - lastHitAge > 100 && getHealth() < getMaxHealth()) {
				heal(getMaxHealth() * 0.01f);
				ServerWorld sw = (ServerWorld) getWorld();
				sw.spawnParticles(ParticleTypes.CLOUD, getX(), getY() + kind().height * 0.6, getZ(), 3, kind().width * 0.3, kind().height * 0.2, kind().width * 0.3, 0.01);
			}
		}
	}

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld sw) {
			TitanKind k = kind();
			sw.spawnParticles(ParticleTypes.CLOUD, getX(), getY() + k.height * 0.5, getZ(), 60 + (int) k.height * 6, k.width * 0.5, k.height * 0.4, k.width * 0.5, 0.04);
			sw.spawnParticles(ParticleTypes.POOF, getX(), getY() + k.height * 0.5, getZ(), 40, k.width * 0.5, k.height * 0.4, k.width * 0.5, 0.02);
			sw.playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, 3.0f, 0.5f);
		}
	}

	// ------------------------------------------------------------ 애니메이션 (GeckoLib)

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		String p = "animation." + kind().id + ".";
		RawAnimation idle = RawAnimation.begin().thenLoop(p + "idle");
		RawAnimation walk = RawAnimation.begin().thenLoop(p + "walk");
		RawAnimation run = RawAnimation.begin().thenLoop(p + "run");
		RawAnimation death = RawAnimation.begin().thenPlayAndHold(p + "death");
		controllers.add(new AnimationController<>(this, "main", 5, state -> {
			if (this.isDead()) return state.setAndContinue(death);
			if (state.isMoving()) return state.setAndContinue(state.getLimbSwingAmount() > 0.55f ? run : walk);
			return state.setAndContinue(idle);
		}));
		controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
				.triggerableAnim("attack_grab", RawAnimation.begin().thenPlay(p + "attack_grab"))
				.triggerableAnim("attack_swipe", RawAnimation.begin().thenPlay(p + "attack_swipe"))
				.triggerableAnim("eat", RawAnimation.begin().thenPlay(p + "eat"))
				.triggerableAnim("roar", RawAnimation.begin().thenPlay(p + "roar")));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return geoCache;
	}

	/** 모델이 있는 거인만 애니메이션 신호를 보냄 */
	public void playAction(String name) {
		if (kind().hasModel() && !getWorld().isClient) triggerAnim("action", name);
	}

	@Override
	public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return false;
	}

	@Override
	protected boolean isDisallowedInPeaceful() {
		return false;
	}
}
