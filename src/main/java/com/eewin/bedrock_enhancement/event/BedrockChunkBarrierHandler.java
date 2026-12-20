package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 维度最底层铺屏障方块（防止挖穿底部后掉入虚空）
//
// 处理维度：主世界（y = -64）、下界（y = 0）
// 监听 ChunkEvent.Load：区块加载时，把该区块最底层 16x16 的位置
// 若不是屏障方块（barrier），就替换为屏障。
//
// 说明：
//  - 只处理单层（getMinBuildHeight），不破坏更高层地形
//  - setBlockState 第三个参数传 false，不触发邻居/光照更新（屏障不发光，无副作用）
//  - 已存在的非屏障方块（例如原版基岩）会被替换成屏障，因此即使基岩被挖穿也依然挡住
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockChunkBarrierHandler {

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        // 只处理主世界与下界
        if (!level.dimension().equals(Level.OVERWORLD) && !level.dimension().equals(Level.NETHER)) {
            return;
        }

        ChunkAccess chunk = event.getChunk();
        int minY = chunk.getMinBuildHeight();
        ChunkPos cp = chunk.getPos();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                pos.set(cp.getMinBlockX() + x, minY, cp.getMinBlockZ() + z);
                if (!chunk.getBlockState(pos).is(Blocks.BARRIER)) {
                    chunk.setBlockState(pos, Blocks.BARRIER.defaultBlockState(), false);
                    changed = true;
                }
            }
        }

        if (changed) {
            chunk.setUnsaved(true);
        }
    }
}
