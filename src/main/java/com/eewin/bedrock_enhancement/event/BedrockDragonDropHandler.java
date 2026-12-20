package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩龙死亡掉落「基岩龙之心」
//
// 基岩龙被击杀后，在死亡位置掉落 1 个基岩龙之心（稀有材料）。
// 掉落瞬间带有「耀阳之光」效果：
//   · 物品实体发光（Glowing，远处/暗处也能看到轮廓）
//   · 向天空喷出末地烛光柱（END_ROD）+ 一次闪光（FLASH）
//   · 播放信标激活音效，提示玩家
//
// 只处理 BedrockDragonEntity，不影响原版末影龙。
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockDragonDropHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof BedrockDragonEntity dragon)) {
            return;
        }
        if (!(dragon.level() instanceof ServerLevel level)) {
            return;
        }

        double x = dragon.getX();
        double y = dragon.getY();
        double z = dragon.getZ();

        // 掉落物：发光 + 光柱 + 音效
        ItemEntity item = new ItemEntity(level, x, y + 0.5D, z,
                new ItemStack(ModItems.BEDROCK_DRAGON_HEART.get()));
        item.setGlowingTag(true);                 // 描边发光，隔着方块/在远处也能看见
        item.setExtendedLifetime();               // 延长存在时间，防止玩家找到时已消失
        item.setInvulnerable(true);               // 防火防爆：不会被岩浆/爆炸销毁
        level.addFreshEntity(item);

        // 耀阳光柱：从地面向上喷出一柱末地烛光点
        level.sendParticles(ParticleTypes.END_ROD,
                x, y + 1.0D, z,
                60, 0.25D, 3.0D, 0.25D, 0.04D);
        // 中心爆闪
        level.sendParticles(ParticleTypes.FLASH,
                x, y + 0.5D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);

        // 提示音效（信标激活，远处可闻）
        level.playSound(null, dragon.blockPosition(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);

        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Drop").info(
                "[BedrockDragon] 基岩龙被击杀，已掉落基岩龙之心（发光提醒）");
    }

    /**
     * 任何途径产生的「基岩龙之心」物品实体都设为无敌（防火防爆）。
     * 覆盖玩家手动扔出、容器掉落等非死亡掉落的情况。
     */
    @SubscribeEvent
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity item
                && item.getItem().is(ModItems.BEDROCK_DRAGON_HEART.get())) {
            item.setInvulnerable(true);
        }
    }
}
