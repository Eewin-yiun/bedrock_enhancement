package com.eewin.bedrock_enhancement.registry;

import com.eewin.bedrock_enhancement.entity.BedrockArrowEntity;
import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.entity.MoltenGolemEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

/**
 * 实体注册类
 */
public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "bedrock_enhancement");

    // 基岩箭实体
    public static final Supplier<EntityType<BedrockArrowEntity>> BEDROCK_ARROW =
            ENTITIES.register("bedrock_arrow",
                    () -> EntityType.Builder.<BedrockArrowEntity>of(BedrockArrowEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("bedrock_arrow"));

    // 基岩龙（末影龙的基岩变种，独立实体）
    public static final Supplier<EntityType<BedrockDragonEntity>> BEDROCK_DRAGON =
            ENTITIES.register("bedrock_dragon",
                    () -> EntityType.Builder.<BedrockDragonEntity>of(BedrockDragonEntity::new, MobCategory.MONSTER)
                            .fireImmune()
                            .sized(16.0F, 8.0F)
                            .clientTrackingRange(10)
                            .build("bedrock_dragon"));

    // 基岩水晶（末影水晶的基岩变种，可手动放置、给基岩龙回血）
    public static final Supplier<EntityType<com.eewin.bedrock_enhancement.entity.BedrockCrystalEntity>> BEDROCK_CRYSTAL =
            ENTITIES.register("bedrock_crystal",
                    () -> EntityType.Builder.<com.eewin.bedrock_enhancement.entity.BedrockCrystalEntity>of(
                                    com.eewin.bedrock_enhancement.entity.BedrockCrystalEntity::new, MobCategory.MISC)
                            .fireImmune()
                            .sized(2.0F, 2.0F)
                            .clientTrackingRange(16)
                            .updateInterval(10)
                            .build("bedrock_crystal"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }

    // 熔核魔像（基岩世界野怪）
    public static final Supplier<EntityType<MoltenGolemEntity>> MOLTEN_GOLEM =
            ENTITIES.register("molten_golem",
                    () -> EntityType.Builder.<MoltenGolemEntity>of(MoltenGolemEntity::new, MobCategory.MONSTER)
                            .fireImmune()
                            .sized(1.2F, 2.6F)
                            .clientTrackingRange(10)
                            .build("molten_golem"));

    // 实体属性注册（在 EntityAttributeCreationEvent 中调用）
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(BEDROCK_DRAGON.get(), BedrockDragonEntity.createAttributes().build());
        event.put(MOLTEN_GOLEM.get(), MoltenGolemEntity.createAttributes().build());
    }
}
