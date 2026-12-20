package com.eewin.bedrock_enhancement;

import com.eewin.bedrock_enhancement.client.renderer.entity.BedrockArrowRenderer;
import com.eewin.bedrock_enhancement.client.renderer.entity.BedrockDragonRenderer;
import com.eewin.bedrock_enhancement.registry.ModBlocks;
import com.eewin.bedrock_enhancement.registry.ModEntities;
import com.eewin.bedrock_enhancement.registry.ModItems;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * 客户端设置类 - 处理需要仅在客户端运行的初始化逻辑
 * 例如：设置透明方块的渲染层
 */
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // 设置基岩玻璃为透明渲染层（方块 + 物品）
        ItemBlockRenderTypes.setRenderLayer(ModBlocks.BEDROCK_GLASS.get(), RenderType.translucent());

        // 设置基岩门为 cutout 渲染层（否则透明区域不透明）
        ItemBlockRenderTypes.setRenderLayer(ModBlocks.BEDROCK_DOOR.get(), RenderType.cutout());

        // 注册基岩弓的拉弓动画属性（pull / pulling）
        ItemProperties.register(ModItems.BEDROCK_BOW.get(),
                new ResourceLocation("pull"),
                (stack, level, entity, seed) -> {
                    if (entity == null) return 0.0F;
                    return entity.getUseItem() != stack ? 0.0F
                            : (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F;
                });
        ItemProperties.register(ModItems.BEDROCK_BOW.get(),
                new ResourceLocation("pulling"),
                (stack, level, entity, seed) -> {
                    if (entity == null) return 0.0F;
                    return entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F;
                });

        // 调试输出
        System.out.println("[BedrockEnhancement] ClientSetup: 已设置基岩玻璃为透明渲染层，基岩门为 cutout 渲染层，基岩弓动画属性已注册");
    }

    /**
     * 用 Forge 官方的 EntityRenderersEvent.RegisterRenderers 注册实体渲染器。
     * 该事件由 Forge 保证在 EntityRenderDispatcher 重建渲染器表之前触发，
     * 比在 FMLClientSetupEvent 里直接调 EntityRenderers.register 更可靠
     * （后者若晚于资源加载，则新注册不会进入 renderers 表，导致渲染器不生效）。
     */
    @SubscribeEvent
    public static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BEDROCK_ARROW.get(), BedrockArrowRenderer::new);
        event.registerEntityRenderer(ModEntities.BEDROCK_DRAGON.get(), BedrockDragonRenderer::new);
        event.registerEntityRenderer(ModEntities.MOLTEN_GOLEM.get(),
                com.eewin.bedrock_enhancement.client.renderer.entity.MoltenGolemRenderer::new);
        // 基岩水晶复用原版末影水晶渲染器；贴图由 BedrockCrystalRendererMixin 在渲染时切换
        event.registerEntityRenderer(ModEntities.BEDROCK_CRYSTAL.get(),
                net.minecraft.client.renderer.entity.EndCrystalRenderer::new);
        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/ClientSetup")
                .info("[BedrockDragon] RegisterRenderers 事件已触发, 注册的 EntityType={}",
                        net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(ModEntities.BEDROCK_DRAGON.get()));
    }

    /**
     * 注册熔核魔像的模型层定义（纯 Java 模型）。
     */
    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(
                com.eewin.bedrock_enhancement.client.renderer.entity.MoltenGolemModel.LAYER_LOCATION,
                com.eewin.bedrock_enhancement.client.renderer.entity.MoltenGolemModel::createBodyLayer);
    }

    /**
     * 注册基岩龙专属龙息粒子的客户端渲染器。
     * 复用原版 FlameParticle（火焰粒子）的渲染逻辑，贴图由
     * assets/bedrock_enhancement/particles/bedrock_breath.json 指定（岩浆/火焰）。
     */
    @SubscribeEvent
    public static void onRegisterParticleProviders(net.minecraftforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(com.eewin.bedrock_enhancement.registry.ModParticles.BEDROCK_BREATH.get(),
                net.minecraft.client.particle.FlameParticle.Provider::new);
        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/ClientSetup")
                .info("[BedrockDragon] 基岩龙龙息粒子 provider 已注册");
    }
}
