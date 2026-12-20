package com.eewin.bedrock_enhancement.mixin;

import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.registry.ModParticles;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 基岩龙的吐息云 → 火焰伤害 + 点燃。
 *
 * 目标：AreaEffectCloud.tick()（SRG: m_8119_）
 * 只在「云的 owner 是基岩龙」时生效，原版末影龙的吐息云不受影响。
 *
 * 注意：m_8119_ 为运行时名，故 remap = false 直接匹配（与 BedrockBreathMixin 同理）。
 */
@Mixin(AreaEffectCloud.class)
public abstract class BedrockBreathFireMixin {

    @Inject(method = "m_8119_", at = @At("TAIL"), remap = false)
    private void bedrock$igniteNearby(CallbackInfo ci) {
        AreaEffectCloud cloud = (AreaEffectCloud) (Object) this;

        // 仅服务端处理，且仅基岩龙的云
        if (cloud.level().isClientSide()) return;
        if (!(cloud.getOwner() instanceof BedrockDragonEntity)) return;
        // 前 10 tick（等待期）不生效，避免刚生成就烧人
        if (cloud.tickCount < 10) return;

        float radius = cloud.getRadius();
        if (radius <= 0.0F) return;

        // 双保险：无论云通过哪条路径创建，只要 owner 是基岩龙，粒子一律纠正为岩浆红
        //（原版 AreaEffectCloud 默认粒子是 ENTITY_EFFECT，紫色药水粒子）
        if (cloud.getParticle().getType() != ModParticles.BEDROCK_BREATH.get()) {
            cloud.setParticle(ModParticles.BEDROCK_BREATH.get());
        }

        AABB area = cloud.getBoundingBox().inflate(radius);
        for (LivingEntity target : cloud.level().getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == cloud.getOwner()) continue;
            if (target.fireImmune()) continue;          // 火焰免疫生物不点燃

            // 持续着火（5 秒）
            target.setSecondsOnFire(5);

            // 每 20 tick（1 秒）造成一次火焰伤害
            if (cloud.tickCount % 20 == 0) {
                target.hurt(cloud.damageSources().onFire(), 2.0F);
            }
        }
    }
}
