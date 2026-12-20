package com.eewin.bedrock_enhancement.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 熔核魔像（Molten Golem）—— 基岩世界的重型野怪。
 *
 * 基岩外壳 + 熔岩核心的石像，慢速、高血、高击退抗性、免疫火焰/岩浆。
 * 行为：主动追逐玩家，近身用双臂砸击（MeleeAttackGoal）。
 */
public class MoltenGolemEntity extends Monster {

    public MoltenGolemEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0F);   // 石像跨台阶
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ARMOR, 6.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 免疫火焰/岩浆（熔核魔像在基岩世界 2000°C 下生存） */
    @Override
    public boolean fireImmune() {
        return true;
    }

    /** 免疫爆炸（防炸） */
    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return super.isInvulnerableTo(source)
                || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
    }

    /** 不会因细雪/冰冻受伤 */
    @Override
    public boolean canFreeze() {
        return false;
    }

    /**
     * 刷新规则：只在**光照 ≤ 1** 的地方生成（黑暗处：洞穴、夜晚、遮光处），
     * 类似原版怪物的刷怪条件。
     */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level,
                                   net.minecraft.world.entity.MobSpawnType spawnType) {
        if (!super.checkSpawnRules(level, spawnType)) {
            return false;
        }
        return level.getMaxLocalRawBrightness(this.blockPosition()) <= 1;
    }
}
