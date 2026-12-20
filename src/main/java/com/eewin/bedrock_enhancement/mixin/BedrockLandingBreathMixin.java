package com.eewin.bedrock_enhancement.mixin;

import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 着陆阶段的龙息粒子替换（基岩龙 → 岩浆红，原版末影龙不变）。
 *
 * 原版 DragonLandingPhase.doClientTick 会在龙头前方循环生成 8 个 ParticleTypes.DRAGON_BREATH 粒子，
 * 也就是龙从空中降落时那串紫色烟雾。之前只改了 DragonSittingFlamingPhase（吐息阶段），
 * 漏了这个阶段，所以玩家仍能看到紫烟。
 *
 * 说明：doClientTick = m_6991_（接口方法实现，无映射条目），
 *       Level.addParticle = m_7106_（抽象方法，无映射条目）
 *       → 必须用运行时名 + remap = false（与 BedrockBreathMixin 同理）。
 */
@Mixin(DragonLandingPhase.class)
public abstract class BedrockLandingBreathMixin {

    @Unique
    private EnderDragon bedrock$dragon;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void bedrock$captureDragon(EnderDragon dragon, CallbackInfo ci) {
        this.bedrock$dragon = dragon;
    }

    @Redirect(
            method = "m_6991_",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;m_7106_(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
            ),
            remap = false
    )
    private void bedrock$redirectLandingParticle(net.minecraft.world.level.Level level,
                                                 ParticleOptions particle,
                                                 double x, double y, double z,
                                                 double dx, double dy, double dz) {
        level.addParticle(
                (this.bedrock$dragon instanceof BedrockDragonEntity)
                        ? ModParticles.BEDROCK_BREATH.get()
                        : particle,
                x, y, z, dx, dy, dz);
    }
}
