package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * OP 指令：自定义护甲在基岩世界的高温等级。
 *
 *   /bedrockheat set <item> <tier>   tier = immune / iron / chain / gold / leather
 *   /bedrockheat remove <item>
 *   /bedrockheat list
 *
 * item 用完整 ID（如 somemod:my_armor）；设置结果保存在
 * config/bedrock_enhancement_armor_heat.json，重启后仍生效。
 */
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockHeatCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bedrockheat")
                .requires(ctx -> ctx.hasPermission(2))    // OP
                .then(Commands.literal("set")
                        .then(Commands.argument("item", StringArgumentType.string())
                                .then(Commands.argument("tier", StringArgumentType.word())
                                        .executes(BedrockHeatCommand::set))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("item", StringArgumentType.string())
                                .executes(BedrockHeatCommand::remove)))
                .then(Commands.literal("list")
                        .executes(BedrockHeatCommand::list)));
    }

    private static int set(CommandContext<CommandSourceStack> ctx) {
        String item = StringArgumentType.getString(ctx, "item");
        String tier = StringArgumentType.getString(ctx, "tier");
        if (!BedrockArmorHeatCompat.setCustom(item, tier)) {
            ctx.getSource().sendFailure(Component.literal(
                    "未知等级 " + tier + "，可用: immune / iron / chain / gold / leather"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
                "已设置 " + item + " 在基岩世界的高温等级为 " + tier), true);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) {
        String item = StringArgumentType.getString(ctx, "item");
        if (!BedrockArmorHeatCompat.removeCustom(item)) {
            ctx.getSource().sendFailure(Component.literal("没有找到自定义设置: " + item));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
                "已移除 " + item + " 的自定义高温等级"), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        StringBuilder sb = new StringBuilder("=== 自定义护甲高温等级 ===\n");
        if (BedrockArmorHeatCompat.customView().isEmpty()) {
            sb.append("(空 — 用 /bedrockheat set <item> <tier> 添加)\n");
        } else {
            BedrockArmorHeatCompat.customView().forEach((k, v) -> sb.append("  ").append(k)
                    .append(" = ").append(BedrockArmorHeatCompat.tierName(v)).append("\n"));
        }
        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString().trim()), false);
        return 1;
    }
}
