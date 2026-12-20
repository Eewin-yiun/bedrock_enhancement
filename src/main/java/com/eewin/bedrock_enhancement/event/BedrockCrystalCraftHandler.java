package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩水晶的合成「龙蛋不消耗」
//
// 配方本身要求 1 个龙蛋（三行：基岩玻璃×3 / 末影水晶+龙蛋+末影水晶 / 基岩×3），
// 标准合成会消耗所有材料，这里在合成完成后把龙蛋返还给玩家（等价于"不消耗"）。
//
// 说明：
//  - 只在玩家背包里补回 1 个龙蛋，创造模式不返还（本就不消耗材料）
//  - 仅当合成产物是基岩水晶时生效，不影响其他配方
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockCrystalCraftHandler {

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        // 只处理基岩水晶
        if (!event.getCrafting().is(ModItems.BEDROCK_CRYSTAL.get())) {
            return;
        }

        // 创造模式不返还（创造模式本来就不消耗材料）
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return;
        }

        // 返还龙蛋（配方中那一格视为"不消耗"）
        ItemStack egg = new ItemStack(Items.DRAGON_EGG);
        if (!player.getInventory().add(egg)) {
            player.drop(egg, false);
        }

        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/CrystalCraft")
                .info("[BedrockDragon] 基岩水晶合成完成，已返还龙蛋给 {}", player.getName().getString());
    }
}
