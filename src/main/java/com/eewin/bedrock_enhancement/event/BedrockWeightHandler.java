package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.item.BedrockArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩装备「重量」物理效果
//   全套基岩甲穿戴时，在水中无法上浮、直接沉底（压掉一切向上速度）。
//   玩家移动由客户端权威，故只在本端（客户端）处理。
// =================================================================

@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID)
public class BedrockWeightHandler {

    // 全套甲在水中的强制下沉速度（每 tick，负值）
    private static final double SINK_SPEED = -0.06D;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;
        // 玩家移动由客户端计算，只在客户端处理（服务端跟随客户端位置）
        if (!player.level().isClientSide()) return;
        // 仅全套基岩甲
        if (!isWearingFullBedrockSet(player)) return;
        // 仅在水中
        if (!player.isInWater()) return;

        // 压制任何向上的速度，强制向下沉底（连按跳跃也无法上浮）
        Vec3 motion = player.getDeltaMovement();
        if (motion.y > SINK_SPEED) {
            player.setDeltaMovement(motion.x, SINK_SPEED, motion.z);
        }
    }

    // 检测是否穿满全套基岩护甲
    private static boolean isWearingFullBedrockSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof BedrockArmorItem
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof BedrockArmorItem
                && player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof BedrockArmorItem
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof BedrockArmorItem;
    }
}
