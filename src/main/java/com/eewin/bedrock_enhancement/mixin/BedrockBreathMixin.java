package com.eewin.bedrock_enhancement.mixin;

import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingFlamingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 基岩龙专属龙息粒子（岩浆红），原版末影龙保持紫白不变。
 *
 * 原版吐息两处都用 ParticleTypes.DRAGON_BREATH：
 *   ① doClientTick = m_6991_：flameTicks % 2 == 0 && flameTicks < 10 时，龙头前方每 2 tick 冒 8 个粒子
 *      （就是「准备吐息时那团紫烟」）
 *   ② doServerTick = m_6989_：flameTicks == 10 时创建 AreaEffectCloud 并 setParticle(DRAGON_BREATH)
 *
 * ======================= 三个必须知道的原因（都已踩过） =======================
 * 1) dragon 字段在父类 AbstractDragonPhaseInstance：
 *      @Shadow 只查目标类自身 → 父类字段找不到，Mixin 应用失败；
 *      @Accessor 的字段重映射不进 refmap → 运行时 SRG 名定位不到。
 *      ☑ 改为在构造器注入点捕获构造器参数，存进自己的 @Unique 字段。
 *
 * 2) 这里的方法名/目标方法名必须写「运行时名（SRG）」并用 remap = false：
 *      - doClientTick / doServerTick 是接口方法 DragonPhaseInstance 的实现，
 *      - Level.addParticle 是抽象方法，
 *      这两类方法在 Mojang 映射表里都没有独立条目，Mixin AP 无法生成映射
 *      （编译期会报 "Unable to locate obfuscation mapping"），
 *      只能用 SRG 名 m_6991_ / m_6989_ / m_7106_ / m_19724_ + remap = false 直接匹配运行时。
 *
 * 3) 因此本 Mixin 对 1.20.1 生产环境（SRG）有效；
 *    若在 ForgeGradle 开发环境（mojmap）跑 runClient，这些名字不存在，需临时改回 mojmap 名。
 * ===========================================================================
 */
@Mixin(DragonSittingFlamingPhase.class)
public abstract class BedrockBreathMixin {

    // 本 Mixin 私有字段，保存该阶段实例所属的龙
    @Unique
    private EnderDragon bedrock$dragon;

    @Unique
    private static boolean bedrock$loggedBreath = false;

    @Unique
    private static boolean bedrock$loggedCloud = false;

    // 构造器末尾捕获 dragon 参数（此时 this 已初始化，可用实例方法）
    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void bedrock$captureDragon(EnderDragon dragon, CallbackInfo ci) {
        this.bedrock$dragon = dragon;
    }

    // ① 客户端：替换「准备吐息」阶段龙头前方的粒子（原版每 2 tick 冒 8 个）
    //    doClientTick = m_6991_，Level.addParticle = m_7106_
    @Redirect(
            method = "m_6991_",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;m_7106_(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
            ),
            remap = false
    )
    private void bedrock$redirectBreathParticle(net.minecraft.world.level.Level level,
                                                ParticleOptions particle,
                                                double x, double y, double z,
                                                double dx, double dy, double dz) {
        if (!bedrock$loggedBreath) {
            bedrock$loggedBreath = true;
            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/BreathMixin").info(
                    "[BedrockDragon] 准备吐息粒子替换已触发(客户端), dragon={}, 原粒子={}",
                    this.bedrock$dragon, particle);
        }
        level.addParticle(
                (this.bedrock$dragon instanceof BedrockDragonEntity)
                        ? ModParticles.BEDROCK_BREATH.get()
                        : particle,
                x, y, z, dx, dy, dz);
    }

    // ② 服务端：替换吐息伤害云（那个"球"）的粒子
    //    doServerTick = m_6989_，AreaEffectCloud.setParticle = m_19724_
    @Redirect(
            method = "m_6989_",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/AreaEffectCloud;m_19724_(Lnet/minecraft/core/particles/ParticleOptions;)V"
            ),
            remap = false
    )
    private void bedrock$redirectCloudParticle(AreaEffectCloud cloud, ParticleOptions original) {
        if (!bedrock$loggedCloud) {
            bedrock$loggedCloud = true;
            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/BreathMixin").info(
                    "[BedrockDragon] 吐息云粒子替换已触发(服务端), phase.dragon={}, cloud.owner={}, 原粒子={}",
                    this.bedrock$dragon, cloud.getOwner(), original);
        }
        boolean isBedrock = this.bedrock$dragon instanceof BedrockDragonEntity
                || cloud.getOwner() instanceof BedrockDragonEntity;
        cloud.setParticle(isBedrock
                ? ModParticles.BEDROCK_BREATH.get()
                : original);
    }
}
