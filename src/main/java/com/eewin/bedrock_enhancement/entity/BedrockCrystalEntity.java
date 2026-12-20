package com.eewin.bedrock_enhancement.entity;

import com.eewin.bedrock_enhancement.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EndDragonFight;

/**
 * 基岩水晶实体。
 *
 * 行为参照原版末影水晶（EndCrystal）：
 *  - 原版回血由末地 EndDragonFight 统一处理；基岩水晶自建回血逻辑，直接治疗【基岩龙】
 *  - 回血速率沿用原版：每 tick 1 点（20 点/秒），范围 32 格
 *  - 被攻击爆炸（威力 12.0F，为原版末影水晶 6.0F 的 2 倍）
 *
 * 另外承载「末地祭坛召唤仪式」：
 *  放在祭坛龙蛋位置的水晶会进入召唤状态 —— 先唤醒柱上末影水晶，随后 10 秒能量汇聚
 *  （光束指向祭坛 + 末地烛粒子），最后基岩龙破空而出。流程仿照原版复活末影龙。
 */
public class BedrockCrystalEntity extends EndCrystal {

    /** 治疗半径（格） */
    private static final double HEAL_RANGE = 32.0D;

    /** 召唤仪式时长（tick）—— 10 秒，仿原版复活末影龙的能量汇聚阶段 */
    private static final int SUMMON_DURATION = 200;

    /** >= 0 表示正在召唤仪式中，倒计时到 0 时召唤基岩龙 */
    private int summonTicks = -1;

    /** 召唤时光束的指向位置（祭坛中心） */
    private BlockPos summonTarget = null;

    /** 召唤仪式要逐个点亮的柱子顶位置 */
    private java.util.List<BlockPos> summonSpikeTops = null;

    /** 当前点亮到第几根柱子 */
    private int spikeIndex = 0;

    public BedrockCrystalEntity(EntityType<? extends EndCrystal> type, Level level) {
        super(type, level);
    }

    /** 开始一次召唤仪式（服务端调用）：target 为光束指向，spikeTops 为待逐个点亮的柱子顶位置 */
    public void startSummon(BlockPos target, java.util.List<BlockPos> spikeTops) {
        this.summonTicks = SUMMON_DURATION;
        this.summonTarget = target;
        this.summonSpikeTops = spikeTops;
        this.spikeIndex = 0;
        this.setBeamTarget(target);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide()) {
            return;
        }

        if (this.summonTicks >= 0) {
            tickSummon();
        } else {
            tickHeal();
        }
    }

    /** 召唤仪式：光束指向祭坛 + 末地烛粒子汇聚 + 逐个点亮柱子，结束时召唤基岩龙 */
    private void tickSummon() {
        if (this.summonTarget != null) {
            this.setBeamTarget(this.summonTarget);
        }

        // 能量汇聚粒子（每 5 tick 一小簇）
        if (this.summonTicks % 5 == 0 && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.END_ROD,
                    this.getX(), this.getY() + 0.7D, this.getZ(),
                    2, 0.15D, 0.15D, 0.15D, 0.02D);
        }

        // 逐个点亮柱子：每 20 tick（1 秒）点亮一根
        if (this.summonSpikeTops != null
                && this.spikeIndex < this.summonSpikeTops.size()
                && this.summonTicks % 20 == 0
                && this.summonTicks > 0) {
            BlockPos top = this.summonSpikeTops.get(this.spikeIndex);
            this.lightUpSpike(top);
            this.spikeIndex++;
        }

        if (this.summonTicks == 0) {
            finishSummon();
            return;
        }

        this.summonTicks--;
    }

    /** 在柱子顶生成一颗基岩水晶（带粒子/音效），作为逐个唤醒的效果 */
    private void lightUpSpike(BlockPos top) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BedrockCrystalEntity crystal = new BedrockCrystalEntity(ModEntities.BEDROCK_CRYSTAL.get(), serverLevel);
        crystal.moveTo(top.getX() + 0.5D, top.getY(), top.getZ() + 0.5D);
        serverLevel.addFreshEntity(crystal);

        // 点亮特效：末地烛粒子爆开 + 紫水晶音效
        serverLevel.sendParticles(
                net.minecraft.core.particles.ParticleTypes.END_ROD,
                top.getX() + 0.5D, top.getY() + 0.5D, top.getZ() + 0.5D,
                20, 0.6D, 0.6D, 0.6D, 0.12D);
        serverLevel.playSound(null, top,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, 1.2F);
    }

    /** 仪式完成：基岩龙登场 */
    private void finishSummon() {
        this.summonTicks = -1;
        this.summonTarget = null;
        this.summonSpikeTops = null;
        this.setBeamTarget(null);

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BedrockDragonEntity dragon = new BedrockDragonEntity(ModEntities.BEDROCK_DRAGON.get(), serverLevel);
        int spawnY = EndDragonFight.DRAGON_SPAWN_Y;
        dragon.moveTo(0.5D, spawnY, 0.5D, serverLevel.random.nextFloat() * 360.0F, 0.0F);
        serverLevel.addFreshEntity(dragon);

        // 登场特效：龙吼 + 爆炸粒子
        serverLevel.playSound(null, BlockPos.ZERO,
                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.0F, 1.0F);
        serverLevel.sendParticles(
                net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER,
                0.5D, spawnY, 0.5D, 3, 1.0D, 1.0D, 1.0D, 0.0D);

        // 召唤用的这颗水晶完成使命 → 爆炸消失（威力 12.0F，与基岩水晶被击碎时一致）
        // 先移除实体再爆炸，避免爆炸伤害自己触发 hurt() 造成递归
        double ex = this.getX();
        double ey = this.getY();
        double ez = this.getZ();
        this.discard();
        serverLevel.explode(null, ex, ey, ez,
                12.0F, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);

        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Crystal")
                .info("[BedrockDragon] 召唤仪式完成，基岩龙已在祭坛上方生成 (y={})，召唤水晶已爆炸消失", spawnY);
    }

    /** 常态：治疗范围内最近的基岩龙 */
    private void tickHeal() {
        BedrockDragonEntity target = null;
        double bestDistance = Double.MAX_VALUE;
        for (BedrockDragonEntity dragon : this.level().getEntitiesOfClass(
                BedrockDragonEntity.class, this.getBoundingBox().inflate(HEAL_RANGE))) {
            if (!dragon.isAlive()) continue;
            double distance = dragon.distanceToSqr(this);
            if (distance < bestDistance) {
                bestDistance = distance;
                target = dragon;
            }
        }

        if (target != null) {
            if (target.getHealth() < target.getMaxHealth()) {
                target.heal(1.0F);
            }
            this.setBeamTarget(target.blockPosition().above(2));
        } else {
            this.setBeamTarget(null);
        }
    }

    /**
     * 被攻击 → 爆炸并销毁。
     * 威力为原版末影水晶的 2 倍（原版 6.0F → 基岩水晶 12.0F），不点燃（与原版一致）。
     */
    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) {
            return false;
        }
        if (this.level().isClientSide()) {
            return true;
        }
        if (!this.isRemoved()) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(),
                    12.0F, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
            this.kill();
            return true;
        }
        return false;
    }
}
