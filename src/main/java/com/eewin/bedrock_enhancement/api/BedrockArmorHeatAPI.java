package com.eewin.bedrock_enhancement.api;

import com.eewin.bedrock_enhancement.event.BedrockArmorHeatCompat;
import com.eewin.bedrock_enhancement.event.BedrockWorldHeatHandler;
import net.minecraft.world.item.Item;

/**
 * 基岩增强 · 基岩世界高温护甲 API（附属模组扩展入口）。
 *
 * <p>第三方模组可以依赖本模组（compileOnly），在自身初始化阶段（构造器 /
 * FMLCommonSetupEvent / 静态块）调用以下方法，把自己的护甲接入
 * 「基岩世界 2000°C 环境系统」的护甲分级。</p>
 *
 * <pre>{@code
 * // 给单件（精确物品 ID）
 * BedrockArmorHeatAPI.registerArmor("somemod:my_helmet", HeatTier.IMMUNE);
 *
 * // 给整套（前缀，modid:xxx_ 之后配任意护甲段）
 * BedrockArmorHeatAPI.registerPrefix("somemod:my_armor_", HeatTier.IRON);
 *
 * // 已注册 Item 实例（注册完成后可用）
 * BedrockArmorHeatAPI.registerArmor(MyItems.MY_CHESTPLATE.get(), HeatTier.LEATHER);
 * }</pre>
 *
 * <p>优先级：OP 指令（/bedrockheat set）&gt; 本 API &gt; 模组内置映射 &gt;
 * 物品标签（heat_immune / heat_metal / heat_leather）&gt; 原版材质 &gt; 默认金属级。</p>
 *
 * <p>无需编写混入，也无需 Mixin；注册信息在运行时保存在内存中，不写配置文件。</p>
 */
public final class BedrockArmorHeatAPI {

    private BedrockArmorHeatAPI() {
    }

    /**
     * 按物品 ID 注册一个护甲物品的高温等级（精确匹配）。
     *
     * @param itemId 完整物品 ID，如 {@code "somemod:my_helmet"}
     * @param tier   高温等级
     */
    public static void registerArmor(String itemId, HeatTier tier) {
        BedrockArmorHeatCompat.registerExternal(itemId, convert(tier));
    }

    /**
     * 按已注册的 {@link Item} 注册一个护甲物品的高温等级（精确匹配）。
     * 请在物品注册完成之后调用（FMLCommonSetupEvent 及以后）。
     *
     * @param item 护甲物品
     * @param tier 高温等级
     */
    public static void registerArmor(Item item, HeatTier tier) {
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
        if (id != null) {
            BedrockArmorHeatCompat.registerExternal(id.toString(), convert(tier));
        }
    }

    /**
     * 按物品 ID 前缀注册整套护甲（前缀匹配，越长的前缀优先）。
     * 例：{@code registerPrefix("somemod:my_armor_", HeatTier.IRON)}
     * 会命中 somemod:my_armor_helmet / _chestplate / _leggings / _boots。
     *
     * @param prefix 物品 ID 前缀
     * @param tier   高温等级
     */
    public static void registerPrefix(String prefix, HeatTier tier) {
        BedrockArmorHeatCompat.registerExternalPrefix(prefix, convert(tier));
    }

    /**
     * 移除此前通过本 API 注册的条目（精确或前缀）。
     *
     * @param key 之前注册用的 itemId / prefix
     * @return 是否成功移除
     */
    public static boolean unregister(String key) {
        return BedrockArmorHeatCompat.unregisterExternal(key);
    }

    private static BedrockWorldHeatHandler.Tier convert(HeatTier t) {
        if (t == null) {
            return null;
        }
        return switch (t) {
            case IMMUNE -> BedrockWorldHeatHandler.Tier.IMMUNE;
            case IRON -> BedrockWorldHeatHandler.Tier.IRON;
            case CHAIN -> BedrockWorldHeatHandler.Tier.CHAIN;
            case GOLD -> BedrockWorldHeatHandler.Tier.GOLD;
            case LEATHER -> BedrockWorldHeatHandler.Tier.LEATHER;
        };
    }
}
