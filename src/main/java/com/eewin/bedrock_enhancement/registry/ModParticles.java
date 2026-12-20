package com.eewin.bedrock_enhancement.registry;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 粒子类型注册
 * bedrock_breath：基岩龙专属龙息粒子（岩浆红色），只用于 BedrockDragonEntity，
 * 原版末影龙仍使用 minecraft:dragon_breath（紫白），互不影响。
 */
public class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, BedrockEnhancement.MOD_ID);

    // 基岩龙龙息粒子（SimpleParticleType，无参数）
    public static final RegistryObject<SimpleParticleType> BEDROCK_BREATH =
            PARTICLES.register("bedrock_breath", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
