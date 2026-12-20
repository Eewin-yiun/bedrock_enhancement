package com.eewin.bedrock_enhancement.client.renderer.entity;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.entity.MoltenGolemEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * 熔核魔像模型：纯 Java 建模（无 Blockbench）。
 *
 * 64x64 贴图布局（类铁傀儡/石像）：
 *   头部、身体、左右臂、左右腿、熔岩核心。
 */
public class MoltenGolemModel extends EntityModel<MoltenGolemEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(BedrockEnhancement.MOD_ID, "molten_golem"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public MoltenGolemModel(ModelPart root) {
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 身体：宽厚的基岩躯干（含熔岩核心区域）
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-6.0F, -2.0F, -3.0F, 12.0F, 12.0F, 6.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        // 头部：较小的方块头
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // 右臂：粗大的石臂
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(36, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 14.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offset(-8.0F, 4.0F, 0.0F));

        // 左臂
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(36, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 14.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offset(8.0F, 4.0F, 0.0F));

        // 右腿
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-3.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offset(-3.0F, 12.0F, 0.0F));

        // 左腿
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-1.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offset(3.0F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(MoltenGolemEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float partialTick = ageInTicks - entity.tickCount;
        // 行走摆臂/摆腿
        float swing = (float) Math.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        this.rightLeg.xRot = swing;
        this.leftLeg.xRot = -swing;
        this.rightArm.xRot = -swing * 0.6F;
        this.leftArm.xRot = swing * 0.6F;

        // 攻击：双臂高举过头顶再砸下（用攻击进度 0→1→0）
        float attack = entity.getAttackAnim(partialTick);
        if (attack > 0.0F) {
            float f = net.minecraft.util.Mth.sin(attack * (float) Math.PI);
            this.rightArm.xRot = -2.5F * f;
            this.leftArm.xRot = -2.5F * f;
            this.rightArm.zRot = -0.3F * f;
            this.leftArm.zRot = 0.3F * f;
        } else {
            this.rightArm.zRot = 0.0F;
            this.leftArm.zRot = 0.0F;
        }

        this.head.yRot = netHeadYaw * 0.017453292F;
        this.head.xRot = headPitch * 0.017453292F;
    }

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack poseStack,
                               com.mojang.blaze3d.vertex.VertexConsumer buffer,
                               int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        body.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        head.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        rightArm.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        leftArm.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        rightLeg.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        leftLeg.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
