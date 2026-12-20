package com.eewin.bedrock_enhancement.client.renderer.entity;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.entity.MoltenGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 熔核魔像渲染器（自定义 Java 模型 + 基岩色贴图） */
public class MoltenGolemRenderer extends MobRenderer<MoltenGolemEntity, MoltenGolemModel> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BedrockEnhancement.MOD_ID, "textures/entity/molten_golem.png");

    public MoltenGolemRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MoltenGolemModel(ctx.bakeLayer(MoltenGolemModel.LAYER_LOCATION)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(MoltenGolemEntity entity) {
        return TEXTURE;
    }
}
