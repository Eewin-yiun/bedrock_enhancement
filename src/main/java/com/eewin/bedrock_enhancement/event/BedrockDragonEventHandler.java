package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.entity.BedrockArrowEntity;
import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩龙伤害免疫
//   1. 完全免疫火焰（火焰 / 着火 / 岩浆 / 岩浆块）
//   2. 完全免疫爆炸（含玩家爆炸）
//   3. 完全免疫弹射物（箭 / 生物弹射物 / 三叉戟 / 烟花）—— 基岩箭除外
//
// 注：龙受击时伤害会先经过分部件（EnderDragonPart）再转回本体 hurt，
//     因此 LivingAttackEvent 的实体即为 BedrockDragonEntity。
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockDragonEventHandler {

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof BedrockDragonEntity)) return;

        DamageSource source = event.getSource();

        // 1. 免疫火焰类伤害
        if (source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.LAVA)
                || source.is(DamageTypes.HOT_FLOOR)) {
            event.setCanceled(true);
            return;
        }

        // 2. 免疫爆炸伤害
        if (source.is(DamageTypes.EXPLOSION)
                || source.is(DamageTypes.PLAYER_EXPLOSION)) {
            event.setCanceled(true);
            return;
        }

        // 3. 免疫弹射物，但基岩箭可以打伤它
        if (source.is(DamageTypes.ARROW)
                || source.is(DamageTypes.MOB_PROJECTILE)
                || source.is(DamageTypes.TRIDENT)
                || source.is(DamageTypes.FIREWORKS)) {
            if (source.getDirectEntity() instanceof BedrockArrowEntity) {
                return;  // 基岩箭例外，正常造成伤害
            }
            event.setCanceled(true);
        }
    }
}
