package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.block.BedrockPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩世界 · 水/冰/含水方块 2000°C 瞬间蒸发
//
// · 水桶：右键 → 取消放置，水桶变空桶，冒蒸汽
// · 冰（冰/浮冰/蓝冰）：放置 → 取消，直接蒸发
// · 含水方块：放置后把 waterlogged 置 false（方块留下，水蒸发）
// · 流动水（FluidPlaceBlockEvent）：取消，蒸发
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockWorldEvaporationHandler {

    private static boolean inBedrockWorld(LevelAccessor level) {
        // 注意：客户端(ClientLevel) 也要识别 —— 客户端预测也需要拦截，
        // 否则创造模式放水时客户端本地先放了方块，服务端拒绝后客户端不会回滚。
        return level instanceof net.minecraft.world.level.Level lv
                && lv.dimension().equals(BedrockPortalBlock.BEDROCK_WORLD);
    }

    // ---------------- 水桶 / 冰（右键放置） ----------------

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!inBedrockWorld(event.getLevel())) {
            return;
        }
        Player player = event.getEntity();
        if (player.isSpectator()) {
            return;
        }

        ItemStack held = event.getItemStack();
        BlockPos pos = event.getPos().relative(event.getFace());

        // 判断手上是否「会被蒸发的容器/方块」：
        //   · 非岩浆液体桶（原版水桶 + 模组液体桶）
        //   · 实体桶（细雪桶）
        //   · 冰类物品
        boolean evaporating =
                (held.getItem() instanceof BucketItem b && !b.getFluid().is(FluidTags.LAVA))
                        || held.getItem() instanceof net.minecraft.world.item.SolidBucketItem
                        || held.is(Items.ICE) || held.is(Items.PACKED_ICE) || held.is(Items.BLUE_ICE);
        if (!evaporating) {
            return;
        }

        // ★ 客户端 + 服务端都拦截：客户端预测立即取消，服务端正式拒绝
        event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
        event.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
        event.setCanceled(true);

        // 仅服务端：实际消耗 + 蒸发效果
        if (event.getLevel() instanceof ServerLevel level) {
            if (!player.isCreative()) {
                Item remainder = held.getItem().getCraftingRemainingItem();
                player.setItemInHand(event.getHand(),
                        new ItemStack(remainder != null ? remainder : Items.BUCKET));
            }
            evaporate(level, pos);
        }
    }

    // ---------------- 方块放置：冰 / 含水方块 ----------------

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!inBedrockWorld(event.getLevel())) {
            return;
        }

        BlockState placed = event.getPlacedBlock();
        BlockPos pos = event.getPos();

        // 冰 / 雪类（冰/浮冰/蓝冰/雪/雪块/细雪/霜冰）→ 瞬间蒸发
        if (placed.is(Blocks.ICE) || placed.is(Blocks.PACKED_ICE) || placed.is(Blocks.BLUE_ICE)
                || placed.is(Blocks.SNOW) || placed.is(Blocks.SNOW_BLOCK)
                || placed.is(Blocks.POWDER_SNOW) || placed.is(Blocks.FROSTED_ICE)) {
            // 客户端 + 服务端都取消（阻止客户端预测放置）
            event.setCanceled(true);
            if (event.getLevel() instanceof ServerLevel level) {
                evaporate(level, pos);
            }
            return;
        }

        // 含水方块：方块留下，水被蒸干（仅服务端执行）
        if (placed.hasProperty(BlockStateProperties.WATERLOGGED)
                && placed.getValue(BlockStateProperties.WATERLOGGED)
                && event.getLevel() instanceof ServerLevel level) {
            level.setBlock(pos, placed.setValue(BlockStateProperties.WATERLOGGED, false), 3);
            evaporate(level, pos);
        }
    }

    // ---------------- 流动流体（原版水 + 任意模组液体） ----------------

    @SubscribeEvent
    public static void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!inBedrockWorld(level)) {
            return;
        }
        // 任何非岩浆流体（水 / 模组液体）在 2000°C 环境下瞬间蒸发
        var fluidState = event.getNewState().getFluidState();
        if (!fluidState.isEmpty() && !fluidState.is(FluidTags.LAVA)) {
            event.setCanceled(true);
            evaporate(level, event.getPos());
        }
    }

    private static void evaporate(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                12, 0.3D, 0.3D, 0.3D, 0.05D);
    }
}
