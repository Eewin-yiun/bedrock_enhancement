package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 双龙互斥（方向一）：基岩龙在场时，阻止原版末影龙出现。
//
// 原版复活末影龙的最终动作是「生成一条 EnderDragon 实体并加入世界」，
// 因此这里在实体加入世界的入口（EntityJoinLevelEvent）判断：
//   末地 + 实体是原版 EnderDragon（非基岩龙）+ 场上已有活着的基岩龙
//   → 直接取消这次加入，末影龙不会出现。
//
// 用事件而不是 Mixin：EndDragonFight.setRespawnStage 在映射表里查不到独立条目，
// Mixin 注入会编译失败（Unable to locate obfuscation mapping）。
//
// 另一方向（末影龙在场时不让召唤基岩龙）在 BedrockCrystalItem.tryStartSummonRitual。
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockDragonMutexHandler {

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // 仅处理末地
        if (!level.dimension().equals(Level.END)) {
            return;
        }
        // 仅处理原版末影龙（基岩龙本身放行）
        if (!(event.getEntity() instanceof EnderDragon dragon) || dragon instanceof BedrockDragonEntity) {
            return;
        }

        // 场上是否已有活着的基岩龙
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof BedrockDragonEntity bedrockDragon && bedrockDragon.isAlive()) {
                event.setCanceled(true);
                org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/MutexGuard").info(
                        "[BedrockDragon] 检测到基岩龙在场，已阻止末影龙生成（复活被取消）");
                return;
            }
        }
    }
}
