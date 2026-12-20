package com.eewin.bedrock_enhancement.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

// ========================================
// 调试指令：基岩龙吐息测试开关
// 用法：/bedrockdragonbreath <on|off>    （不带参数 = 查询当前状态）
// 权限等级：2（管理员）
// 作用：开启后，场上所有基岩龙每 5 秒强制进入一次吐息阶段
//       （用于快速验证龙息粒子/伤害云效果，正式版可移除）
// ========================================

public class BedrockDragonBreathCommand {

    // 开关状态由 handler 持有（每帧读取）
    public static boolean enabled = false;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("bedrockdragonbreath")
                        .requires(source -> source.hasPermission(2))
                        // 不带参数：查询状态
                        .executes(context -> query(context.getSource()))
                        // on / off
                        .then(Commands.literal("on")
                                .executes(context -> set(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> set(context.getSource(), false)))
        );
    }

    private static int query(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
                "[基岩龙吐息测试] 当前状态：" + (enabled ? "已开启（每 5 秒吐息一次）" : "已关闭")), false);
        return 1;
    }

    private static int set(CommandSourceStack source, boolean value) {
        enabled = value;
        source.sendSuccess(() -> Component.literal(
                "[基岩龙吐息测试] 已" + (value ? "开启" : "关闭")
                        + (value ? "，场上的基岩龙将每 5 秒吐息一次" : "")), true);
        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/BreathTest")
                .info("[BedrockDragon] 吐息测试开关 -> {}", value ? "ON" : "OFF");
        return 1;
    }
}
