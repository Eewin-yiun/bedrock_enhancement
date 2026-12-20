package com.eewin.bedrock_enhancement.client;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.block.BedrockPortalBlock;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 基岩世界 · 红色迷雾（客户端渲染事件）。
 * 玩家处于基岩世界时把雾色染成血红色，营造 2000°C 的灼热氛围。
 */
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class BedrockWorldFogHandler {

    private static long lastLog = 0L;

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera() == null || event.getCamera().getEntity() == null) {
            return;
        }
        if (event.getCamera().getEntity().level().dimension().equals(BedrockPortalBlock.BEDROCK_WORLD)) {
            long now = System.currentTimeMillis();
            if (now - lastLog > 2000L) {
                lastLog = now;
                org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Fog").info(
                        "[BedrockFog] 基岩世界 ComputeFogColor 已触发 → 染红（原色 r={} g={} b={}）",
                        event.getRed(), event.getGreen(), event.getBlue());
            }
            event.setRed(0.62F);
            event.setGreen(0.05F);
            event.setBlue(0.02F);
        }
    }

    /**
     * 雾距拉近：默认雾只在视距最远处（一条红线），近处完全透明。
     * 压到 0~8 格（地狱级浓雾），并打日志确认事件有没有被触发。
     */
    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getCamera() == null || event.getCamera().getEntity() == null) {
            return;
        }
        if (event.getCamera().getEntity().level().dimension().equals(BedrockPortalBlock.BEDROCK_WORLD)) {
            long now = System.currentTimeMillis();
            if (now - lastLog > 2000L) {
                lastLog = now;
                org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Fog").info(
                        "[BedrockFog] RenderFog 触发 mode={} type={} 原near={} 原far={}",
                        event.getMode(), event.getType(),
                        event.getNearPlaneDistance(), event.getFarPlaneDistance());
            }
            // 复刻下界（ultraWarm）雾参数：
            //   fogStart = renderDistance * 0.05
            //   fogEnd   = min(renderDistance, 192) * 0.5
            float renderDistance = net.minecraft.client.Minecraft.getInstance()
                    .options.getEffectiveRenderDistance() * 16.0F;
            float fogStart = renderDistance * 0.05F;
            float fogEnd = Math.min(renderDistance, 192.0F) * 0.5F;
            event.setNearPlaneDistance(fogStart);
            event.setFarPlaneDistance(fogEnd);
            // ★ 关键：Forge 只有 canceled 时才应用我们改的雾距（post 返回 isCanceled）
            event.setCanceled(true);
        }
    }
}
