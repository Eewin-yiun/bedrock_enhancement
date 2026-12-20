package com.eewin.bedrock_enhancement.block;

import com.eewin.bedrock_enhancement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 基岩传送门方块（末地传送门的血红色变体，2x2 大小）。
 *
 * 由「往 2x2 岩浆里扔基岩龙之心」激活生成（见 BedrockPortalActivationHandler）。
 * 玩家走进来即传送到「基岩世界」维度。
 */
public class BedrockPortalBlock extends Block {

    /** 基岩世界维度 key */
    public static final ResourceKey<Level> BEDROCK_WORLD =
            ResourceKey.create(Registries.DIMENSION,
                    new ResourceLocation("bedrock_enhancement", "bedrock_world"));

    /** 基岩世界出生点 */
    public static final BlockPos SPAWN = new BlockPos(0, 5, 0);

    public BedrockPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide()) {
            return;
        }
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        if (player.getPortalCooldown() > 0) {
            return;
        }

        // ★ 双向传送：主世界 → 基岩世界；基岩世界 → 主世界
        if (level.dimension().equals(Level.OVERWORLD)) {
            ServerLevel target = player.server.getLevel(BEDROCK_WORLD);
            if (target == null) {
                org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal")
                        .warn("[BedrockDragon] 基岩世界维度未加载（检查 datapack 是否生效）");
                return;
            }

            // ★ 落点：先强制生成出生点区块，再取 WORLD_SURFACE 地表（避免落在地下/洞穴）
            target.getChunk(SPAWN);
            BlockPos surface = target.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, SPAWN);
            player.setPortalCooldown(120);
            player.teleportTo(target, surface.getX() + 0.5D, surface.getY() + 1.0D, surface.getZ() + 0.5D,
                    player.getYRot(), player.getXRot());
            target.playSound(null, surface, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 1.0F);

            // ★ 到达基岩世界后：在距玩家 3 格处生成一个嵌入地面的返回传送门
            spawnReturnPortal(target, surface);

            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal")
                    .info("[BedrockDragon] {} 已传送进入基岩世界（返回门已生成）", player.getName().getString());
            return;
        }

        // 基岩世界 → 主世界
        if (level.dimension().equals(BEDROCK_WORLD)) {
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            BlockPos safe = overworld.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn);

            player.setPortalCooldown(120);
            player.teleportTo(overworld, safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D,
                    player.getYRot(), player.getXRot());
            overworld.playSound(null, safe, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 1.0F);

            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal")
                    .info("[BedrockDragon] {} 已从基岩世界返回主世界", player.getName().getString());
        }
    }

    /**
     * 在基岩世界生成「返回传送门」——结构同主世界激活的 4x4，但**嵌入地面**（与地表平齐）。
     *
     * @param surface 玩家落点（heightmap 求出的地表位置）
     */
    public static void spawnReturnPortal(ServerLevel level, BlockPos surface) {
        // 4x4 左上角（y=地表层，与地面平齐 = 嵌入地面）
        BlockPos corner = new BlockPos(surface.getX() + 2, surface.getY(), surface.getZ() - 1);

        // 中心 2x2：传送门方块
        for (int dx = 1; dx <= 2; dx++) {
            for (int dz = 1; dz <= 2; dz++) {
                level.setBlockAndUpdate(corner.offset(dx, 0, dz),
                        ModBlocks.BEDROCK_PORTAL.get().defaultBlockState());
            }
        }
        // 四周 8 个基岩（十字环绕，四角保留原样）
        for (int dz = 1; dz <= 2; dz++) {
            level.setBlockAndUpdate(corner.offset(0, 0, dz), Blocks.BEDROCK.defaultBlockState());
            level.setBlockAndUpdate(corner.offset(3, 0, dz), Blocks.BEDROCK.defaultBlockState());
        }
        for (int dx = 1; dx <= 2; dx++) {
            level.setBlockAndUpdate(corner.offset(dx, 0, 0), Blocks.BEDROCK.defaultBlockState());
            level.setBlockAndUpdate(corner.offset(dx, 0, 3), Blocks.BEDROCK.defaultBlockState());
        }
    }

    /** 是否是可燃/可被破坏的方块：传送门框架本体不可破坏、无掉落 */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            // 传送门消失时不做额外处理（保持简单）
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    /** 生成 2x2 传送门（由激活逻辑调用） */
    public static void spawnPortal(ServerLevel level, BlockPos corner) {
        for (int dx = 0; dx < 2; dx++) {
            for (int dz = 0; dz < 2; dz++) {
                level.setBlockAndUpdate(corner.offset(dx, 0, dz),
                        ModBlocks.BEDROCK_PORTAL.get().defaultBlockState());
            }
        }
        level.playSound(null, corner, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                corner.getX() + 1.0D, corner.getY() + 0.5D, corner.getZ() + 1.0D,
                60, 0.6D, 0.6D, 0.6D, 1.0D);
    }

    /** 检测 2x2 岩浆 + 环绕基岩 + 下方基岩，返回 2x2 的左上角；不匹配返回 null */
    public static BlockPos findPortalCorner(Level level, BlockPos lavaPos) {
        int[][] offsets = {{0, 0}, {0, -1}, {-1, 0}, {-1, -1}};
        for (int[] off : offsets) {
            BlockPos corner = lavaPos.offset(off[0], 0, off[1]);
            if (checkFrame(level, corner)) {
                return corner;
            }
        }
        return null;
    }

    private static boolean checkFrame(Level level, BlockPos corner) {
        // 2x2 岩浆 + 下方基岩
        for (int dx = 0; dx < 2; dx++) {
            for (int dz = 0; dz < 2; dz++) {
                if (!level.getBlockState(corner.offset(dx, 0, dz)).is(Blocks.LAVA)) {
                    return false;
                }
                if (!level.getBlockState(corner.offset(dx, -1, dz)).is(Blocks.BEDROCK)) {
                    return false;
                }
            }
        }
        // 四周环绕 8 个基岩（十字形，四个角不检查）
        for (int dz = 0; dz < 2; dz++) {
            if (!level.getBlockState(corner.offset(-1, 0, dz)).is(Blocks.BEDROCK)) return false;
            if (!level.getBlockState(corner.offset(2, 0, dz)).is(Blocks.BEDROCK)) return false;
        }
        for (int dx = 0; dx < 2; dx++) {
            if (!level.getBlockState(corner.offset(dx, 0, -1)).is(Blocks.BEDROCK)) return false;
            if (!level.getBlockState(corner.offset(dx, 0, 2)).is(Blocks.BEDROCK)) return false;
        }
        return true;
    }
}
