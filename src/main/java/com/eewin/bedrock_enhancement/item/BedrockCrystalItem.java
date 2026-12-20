package com.eewin.bedrock_enhancement.item;

import com.eewin.bedrock_enhancement.entity.BedrockCrystalEntity;
import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.registry.ModEntities;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 基岩水晶物品 —— 手动放置。
 *
 * 放置规则参照原版末影水晶：
 *  - 只能放在【黑曜石】或【基岩】上
 *  - 上方必须是空气
 *  - 目标位置不能已有水晶
 */
public class BedrockCrystalItem extends Item {

    public BedrockCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clickedPos);

        // 必须放在黑曜石或基岩上
        if (!clickedState.is(Blocks.OBSIDIAN) && !clickedState.is(Blocks.BEDROCK)) {
            return InteractionResult.FAIL;
        }

        BlockPos placePos = clickedPos.above();
        if (!level.isEmptyBlock(placePos)) {
            return InteractionResult.FAIL;
        }

        double x = placePos.getX();
        double y = placePos.getY();
        double z = placePos.getZ();

        // 防止重叠放置
        AABB box = new AABB(x, y, z, x + 1.0D, y + 2.0D, z + 1.0D);
        if (!level.getEntitiesOfClass(BedrockCrystalEntity.class, box).isEmpty()) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            BedrockCrystalEntity crystal = new BedrockCrystalEntity(ModEntities.BEDROCK_CRYSTAL.get(), level);
            crystal.setPos(x + 0.5D, y, z + 0.5D);
            level.addFreshEntity(crystal);

            // 消耗物品
            ItemStack stack = context.getItemInHand();
            stack.shrink(1);

            // 与原版末影水晶一致：触发 ENTITY_PLACE 游戏事件（1.20.1 无专门的放置音效字段）
            level.gameEvent(context.getPlayer(),
                    net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE, placePos);

            if (context.getPlayer() instanceof ServerPlayer serverPlayer) {
                CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, placePos, stack);
            }

            // ★ 末地祭坛（原龙蛋位置）放置 → 启动召唤仪式
            tryStartSummonRitual(level, placePos, crystal);
        }

        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * 水晶放在末地返回传送门顶部（原龙蛋位置）时启动召唤仪式：
     *   ① 立即把末地各处的末影水晶"唤醒"为基岩水晶（柱顶那些原本治疗末影龙的水晶）
     *   ② 让这颗水晶进入 10 秒召唤状态（光束射向天空 + 末地烛粒子汇聚）
     *   ③ 仪式结束时由 BedrockCrystalEntity.finishSummon 召唤基岩龙
     */
    private static void tryStartSummonRitual(Level level, BlockPos placePos, BedrockCrystalEntity crystal) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!level.dimension().equals(Level.END)) {
            return;
        }

        // 原版龙蛋位置 = 祭坛中心 (0,0,0) 的高度图位置
        BlockPos eggPos = level.getHeightmapPos(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, BlockPos.ZERO);
        if (!placePos.equals(eggPos)) {
            return;
        }

        // ★ 双龙互斥（方向二）：末影龙还在场时不启动召唤仪式，避免两条龙同场
        for (net.minecraft.world.entity.Entity entity : serverLevel.getAllEntities()) {
            if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon
                    && !(dragon instanceof BedrockDragonEntity)
                    && dragon.isAlive()) {
                org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/CrystalCraft").info(
                        "[BedrockDragon] 末影龙仍在场，跳过基岩龙召唤仪式");
                return;
            }
        }

        // ① 先把现有的末影水晶就地换成基岩水晶（如果有残留的话）
        int converted = convertEndCrystals(serverLevel);

        // ② 收集 10 根黑曜石柱顶位置，交给水晶在仪式中"逐个点亮"
        java.util.List<BlockPos> spikeTops = new java.util.ArrayList<>();
        for (net.minecraft.world.level.levelgen.feature.SpikeFeature.EndSpike spike
                : net.minecraft.world.level.levelgen.feature.SpikeFeature.getSpikesForLevel(serverLevel)) {
            spikeTops.add(new BlockPos(spike.getCenterX(), spike.getHeight() + 1, spike.getCenterZ()));
        }

        // ③ 清空柱顶已有的基岩水晶（上次仪式残留），让本次从"全暗"开始逐个点亮
        int cleared = 0;
        for (BlockPos top : spikeTops) {
            AABB area = new AABB(top.getX() - 1.0D, top.getY() - 2.0D, top.getZ() - 1.0D,
                    top.getX() + 2.0D, top.getY() + 3.0D, top.getZ() + 2.0D);
            for (BedrockCrystalEntity old : serverLevel.getEntitiesOfClass(BedrockCrystalEntity.class, area)) {
                old.discard();
                cleared++;
            }
        }

        // ④ 启动召唤仪式（光束指向天空，柱子逐个点亮，10 秒后龙登场）
        int spawnY = net.minecraft.world.level.dimension.end.EndDragonFight.DRAGON_SPAWN_Y;
        crystal.startSummon(new BlockPos(0, spawnY, 0), spikeTops);

        // 仪式开始的音效
        serverLevel.playSound(null, placePos,
                net.minecraft.sounds.SoundEvents.ENDER_DRAGON_AMBIENT,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.6F);

        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/CrystalCraft").info(
                "[BedrockDragon] 末地祭坛激活：替换 {} 个末影水晶，清除 {} 个残留水晶，{} 根柱子将在 10 秒内依次点亮",
                converted, cleared, spikeTops.size());
    }

    /**
     * 把末地现有的普通末影水晶就地替换为基岩水晶（若有残留）。
     * 柱顶水晶的生成交给召唤仪式逐个点亮，这里不补生。
     *
     * @return 替换数量
     */
    private static int convertEndCrystals(ServerLevel level) {
        java.util.List<EndCrystal> victims = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            if (entity instanceof EndCrystal crystal && !(crystal instanceof BedrockCrystalEntity)) {
                victims.add(crystal);
            }
        }
        for (EndCrystal old : victims) {
            double px = old.getX();
            double py = old.getY();
            double pz = old.getZ();
            old.discard();  // 直接移除不会触发爆炸（爆炸在 hurt() 里）
            BedrockCrystalEntity replacement =
                    new BedrockCrystalEntity(ModEntities.BEDROCK_CRYSTAL.get(), level);
            replacement.moveTo(px, py, pz);
            level.addFreshEntity(replacement);
        }
        return victims.size();
    }
}
