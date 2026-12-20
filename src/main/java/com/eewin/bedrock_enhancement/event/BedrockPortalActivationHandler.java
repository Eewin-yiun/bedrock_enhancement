package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.block.BedrockPortalBlock;
import com.eewin.bedrock_enhancement.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// =================================================================
// 基岩传送门激活：往 2x2 岩浆里扔「基岩龙之心」
//
// 结构（俯视，4x4）：
//   [任意] [基岩] [基岩] [任意]
//   [基岩] [岩浆] [岩浆] [基岩]
//   [基岩] [岩浆] [岩浆] [基岩]
//   [任意] [基岩] [基岩] [任意]
//   岩浆下方也是基岩
//
// 实现：玩家扔出基岩龙之心时登记该 ItemEntity（PlayerEvent.ItemTossEvent.getEntity()
//       直接返回 ItemEntity），之后每 tick 检查它是否落进岩浆；落进后校验结构，
//       匹配则把 2x2 岩浆替换为基岩传送门。（和暮色森林扔钻石的玩法一致，不是右键）
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockPortalActivationHandler {

    /** 待检测的、被扔出的基岩龙之心物品实体 */
    private static final List<ItemEntity> TRACKED = new ArrayList<>();

    @SubscribeEvent(receiveCanceled = true)
    public static void onItemToss(ItemTossEvent event) {
        ItemEntity item = event.getEntity();   // ItemTossEvent 的 getEntity() 就是被扔出的 ItemEntity
        String id = (item != null && item.getItem() != null)
                ? String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem().getItem()))
                : "null";
        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                "[BedrockDragon] ItemToss 触发: cancelled={} item={}", event.isCanceled(), id);

        if (event.isCanceled() || item == null) {
            return;   // 被其他模组取消，物品不会真正掉出
        }
        track(item, "Q扔出");
    }

    /**
     * 兜底：任何途径生成的龙心物品实体都纳入跟踪。
     * 覆盖创造模式从物品栏拖出、容器掉落、发射器等不经过 ItemTossEvent 的情况。
     */
    @SubscribeEvent(receiveCanceled = true)
    public static void onEntityJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity item) {
            // 全量打印（诊断用）：任何新生成的物品实体都记录 ID
            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                    "[BedrockDragon] 物品实体现身: {} @ {} 匹配龙心={} cancelled={}",
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem().getItem()),
                    item.blockPosition(),
                    item.getItem().is(ModItems.BEDROCK_DRAGON_HEART.get()),
                    event.isCanceled());
            track(item, "生成");
        }
    }

    private static void track(ItemEntity item, String reason) {
        if (item == null || !item.getItem().is(ModItems.BEDROCK_DRAGON_HEART.get())) {
            return;
        }
        if (TRACKED.contains(item)) {
            return;
        }
        TRACKED.add(item);
        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                "[BedrockDragon] 登记基岩龙之心物品实体（{}）@ {}",
                reason, item.blockPosition());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.level instanceof ServerLevel level)) {
            return;
        }
        // ★ 传送门只在主世界生效：其他维度的岩浆不参与激活
        if (!level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
            return;
        }
        if (TRACKED.isEmpty()) {
            // 存活心跳：只在主世界打，避免 4 个维度刷屏
            if (level == event.level && level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
                    && level.getGameTime() % 200 == 0) {
                org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                        "[BedrockDragon] LevelTick 心跳，TRACKED 为空（等待龙心）");
            }
            return;
        }

        Iterator<ItemEntity> it = TRACKED.iterator();
        while (it.hasNext()) {
            ItemEntity item = it.next();

            // 真正失效（被拾取/销毁）才停止跟踪
            if (item.isRemoved() || !item.isAlive()) {
                it.remove();
                continue;
            }
            // ★ 关键：LevelTickEvent 每个维度都会触发一次。
            //   物品不在当前维度时只是「跳过本次」，绝不能删除 —— 否则先 tick 的维度会把它清掉。
            if (item.level() != level) {
                continue;
            }
            if (!item.getItem().is(ModItems.BEDROCK_DRAGON_HEART.get())) {
                it.remove();
                continue;
            }

            BlockPos pos = item.blockPosition();
            if (!level.getBlockState(pos).is(Blocks.LAVA)) {
                // 每隔一段时间提示一次当前位置，方便确认物品到底在哪
                if (level.getGameTime() % 20 == 0) {
                    org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                            "[BedrockDragon] 龙心位置 {} 方块={}（还没进入岩浆）",
                            pos, level.getBlockState(pos).getBlock());
                }
                continue;
            }

            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                    "[BedrockDragon] 龙心已落入岩浆 @ {}，开始校验结构", pos);

            BlockPos corner = BedrockPortalBlock.findPortalCorner(level, pos);
            if (corner == null) {
                logFrameDebug(level, pos);
                it.remove();   // 落进普通岩浆，不再重复刷日志
                continue;
            }

            // ★ 闪电劈下来（在龙心所在位置），先把基岩龙之心摧毁
            net.minecraft.world.entity.LightningBolt lightning =
                    net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
            if (lightning != null) {
                lightning.moveTo(item.getX(), item.getY(), item.getZ());
                level.addFreshEntity(lightning);
            }
            item.discard();   // 龙心被闪电摧毁

            // ★ 然后 2x2 岩浆变成传送门
            BedrockPortalBlock.spawnPortal(level, corner);
            it.remove();

            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(
                    "[BedrockDragon] 闪电劈中基岩龙之心，2x2 岩浆已化为基岩传送门 @ {}", corner);
        }
    }

    /** 结构不匹配时打印 4x4 区域的方块，方便对照搭建 */
    private static void logFrameDebug(ServerLevel level, BlockPos lavaPos) {
        StringBuilder sb = new StringBuilder("[BedrockDragon] 结构不匹配，落点附近 5x5 (y=")
                .append(lavaPos.getY()).append(") :\n");
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = lavaPos.offset(dx, 0, dz);
                var b = level.getBlockState(p).getBlock();
                sb.append(String.format("  (%d,%d)=%s", dx, dz,
                        net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b)));
            }
            sb.append("\n");
        }
        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Portal").info(sb.toString());
    }
}
