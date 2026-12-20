package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.command.BedrockDragonBreathCommand;
import com.eewin.bedrock_enhancement.entity.BedrockDragonEntity;
import com.eewin.bedrock_enhancement.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩龙吐息测试驱动器
//
// 由 /bedrockdragonbreath on 开启后，每隔 5 秒（100 tick）
// 直接以「基岩龙龙头位置」为原点生成：
//   ① 岩浆红龙息粒子（bedrock_breath）
//   ② 一片岩浆红伤害云（AreaEffectCloud，其上粒子同样是 bedrock_breath）
//
// 【为什么不走 phase】
//   原版 DragonSittingFlamingPhase 的粒子与云只在 flameTicks == 10 这一 tick 生成，
//   整轮要 200 tick（10 秒）才结束；靠 setPhase 反复触发极易被重置，
//   永远到不了第 10 tick，导致「看起来只吐了一次 / 一直是紫色」。
//   因此测试指令直接绕过 phase，直接生成，所见即所得。
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockDragonBreathTestHandler {

    // 5 秒 = 100 tick
    private static final int INTERVAL_TICKS = 100;

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!BedrockDragonBreathCommand.enabled) {
            tickCounter = 0;
            return;
        }

        if (++tickCounter < INTERVAL_TICKS) return;
        tickCounter = 0;

        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof BedrockDragonEntity dragon)) continue;
                breath(level, dragon);
            }
        }
    }

    /** 在龙头前方生成一次红色龙息（粒子 + 伤害云） */
    private static void breath(ServerLevel level, BedrockDragonEntity dragon) {
        // 龙头位置
        double hx = dragon.head.getX();
        double hy = dragon.head.getY();
        double hz = dragon.head.getZ();

        // 龙头朝向（用龙头相对龙身的方向，退化时用视线方向）
        Vec3 dir = new Vec3(hx - dragon.getX(), 0.0D, hz - dragon.getZ());
        if (dir.lengthSqr() < 1.0E-4) {
            dir = dragon.getLookAngle();
        }
        dir = dir.normalize();

        // 吐息落点：龙头前方 5 格
        double tx = hx + dir.x * 5.0D;
        double tz = hz + dir.z * 5.0D;

        // ① 嘴里的粒子（岩浆红），沿前方喷出
        level.sendParticles(ModParticles.BEDROCK_BREATH.get(),
                hx, hy, hz, 40, 0.4D, 0.4D, 0.4D, 0.08D);
        // 沿路径补一段，形成"喷流"观感
        for (int i = 1; i <= 5; i++) {
            double px = hx + dir.x * i;
            double pz = hz + dir.z * i;
            level.sendParticles(ModParticles.BEDROCK_BREATH.get(),
                    px, hy - 0.2D * i, pz, 6, 0.25D, 0.25D, 0.25D, 0.02D);
        }

        // ② 地面的伤害云（岩浆红）—— 用射线向下找真实地面，避免云悬在半空
        net.minecraft.world.phys.Vec3 start = new Vec3(tx, hy, tz);
        net.minecraft.world.phys.Vec3 end = new Vec3(tx, hy - 24.0D, tz);
        net.minecraft.world.phys.BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(
                start, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                dragon));
        double cy = (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS)
                ? (hy - 1.0D) : (hit.getLocation().y + 0.25D);

        AreaEffectCloud cloud = new AreaEffectCloud(level, tx, cy, tz);
        cloud.setOwner(dragon);
        cloud.setParticle(ModParticles.BEDROCK_BREATH.get());
        cloud.setRadius(3.0F);
        cloud.setRadiusPerTick(-0.005F);
        cloud.setDuration(200);          // 约 10 秒
        cloud.setWaitTime(0);
        level.addFreshEntity(cloud);
    }
}
