package com.eewin.bedrock_enhancement.mixin;

import com.eewin.bedrock_enhancement.entity.BedrockCrystalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让 EndCrystalRenderer 在渲染「基岩水晶」时改用基岩水晶贴图，完全复用原版渲染逻辑。
 *
 * 背景：EndCrystalRenderer.render 内直接使用静态写死的 RENDER_TYPE（指向末影水晶贴图），
 *      getTextureLocation 不参与渲染，所以继承/覆写 getTextureLocation 无效。
 *
 * 做法：
 *   1. render 入口用 ThreadLocal 记下当前实体
 *   2. @Redirect 拦截 buffer.getBuffer(RenderType)：当前实体是 BedrockCrystalEntity 时换贴图
 *
 * 【为什么用 SRG 名 + remap=false】
 *   render 覆写了 EntityRenderer.render、getBuffer 是接口方法，这两类在 Mojang 映射表里
 *   都没有独立条目，AP 无法生成映射（remap=true 会直接编译报错）。故直接写运行时名：
 *     EndCrystalRenderer.render(...EndCrystal...) = m_7392_
 *     MultiBufferSource.getBuffer(RenderType)     = m_6299_
 *   描述符里带上 EndCrystal 参数，避免匹配到 Entity 桥接重载。
 */
@Mixin(EndCrystalRenderer.class)
public abstract class BedrockCrystalRendererMixin {

    @Unique
    private static final ThreadLocal<EndCrystal> BEDROCK$CURRENT = new ThreadLocal<>();

    @Unique
    private static final RenderType BEDROCK$RENDER_TYPE = RenderType.entityCutoutNoCull(
            new ResourceLocation("bedrock_enhancement", "textures/entity/bedrock_crystal.png"));

    @Inject(
            method = "m_7392_(Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            remap = false
    )
    private void bedrock$captureEntity(EndCrystal entity, float yaw, float partialTicks,
                                       PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                       CallbackInfo ci) {
        BEDROCK$CURRENT.set(entity);
    }

    @Redirect(
            method = "m_7392_(Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource;m_6299_(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            ),
            remap = false
    )
    private VertexConsumer bedrock$replaceTexture(MultiBufferSource buffer, RenderType originalType) {
        EndCrystal current = BEDROCK$CURRENT.get();
        if (current instanceof BedrockCrystalEntity) {
            return buffer.getBuffer(BEDROCK$RENDER_TYPE);
        }
        return buffer.getBuffer(originalType);
    }
}
