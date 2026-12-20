package com.eewin.bedrock_enhancement.client.renderer.entity;

import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * 基岩龙渲染器
 * 复用原版 EnderDragonRenderer.DragonModel（身体分部件动画完全一致），
 * 自己实现 render：复制原版的姿态变换（延迟位置插值 + 朝向 + 翻转校正），
 * 主体与眼睛发光层换成基岩龙专属贴图。
 * 不含原版的"死亡爆炸闪电"与"末地水晶光束"（基岩龙无水晶）。
 */
public class BedrockDragonRenderer extends EntityRenderer<BedrockDragonEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("bedrock_enhancement", "textures/entity/bedrock_dragon.png");
    private static final ResourceLocation EYES_TEXTURE =
            new ResourceLocation("bedrock_enhancement", "textures/entity/bedrock_dragon_eyes.png");

    private static final RenderType BODY_RENDER_TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final RenderType EYES_RENDER_TYPE = RenderType.eyes(EYES_TEXTURE);

    private final EnderDragonRenderer.DragonModel model;
    private static boolean renderLogged = false;
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/DragonRenderer");

    public BedrockDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new EnderDragonRenderer.DragonModel(ctx.bakeLayer(ModelLayers.ENDER_DRAGON));
        this.shadowRadius = 4.0F;
        LOGGER.info("[BedrockDragon] BedrockDragonRenderer 已创建, bodyTex={}, eyesTex={}", TEXTURE, EYES_TEXTURE);
    }

    @Override
    public void render(BedrockDragonEntity dragon, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        if (!renderLogged) {
            renderLogged = true;
            LOGGER.info("[BedrockDragon] render 已被调用, 实体类={}, 主体贴图={}", dragon.getClass().getName(), TEXTURE);
        }

        // ---- 原版龙的姿态变换 ----
        float yaw = (float) dragon.getLatencyPos(7, partialTicks)[0];
        float pitch = (float) (dragon.getLatencyPos(5, partialTicks)[1] - dragon.getLatencyPos(10, partialTicks)[1]);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch * 10.0F));
        poseStack.translate(0.0F, 0.0F, 1.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        boolean hurt = dragon.hurtTime > 0;
        this.model.prepareMobModel(dragon, 0.0F, 0.0F, partialTicks);

        // ---- 主体 ----
        VertexConsumer body = buffer.getBuffer(BODY_RENDER_TYPE);
        this.model.renderToBuffer(poseStack, body, packedLight,
                OverlayTexture.pack(0.0F, hurt), 1.0F, 1.0F, 1.0F, 1.0F);

        // ---- 眼睛发光层（叠加，自发光）----
        VertexConsumer eyes = buffer.getBuffer(EYES_RENDER_TYPE);
        this.model.renderToBuffer(poseStack, eyes, packedLight,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BedrockDragonEntity entity) {
        return TEXTURE;
    }
}
