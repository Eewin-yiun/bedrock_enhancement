package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 基岩世界 · 高温护甲分级的外部模组适配层。
 *
 * 查找顺序：
 *   1. 自定义（OP 指令 /bedrockheat set 设置，存 config/bedrock_enhancement_armor_heat.json）
 *   2. 内置前缀映射（常见 mod 护甲）
 *   3. 写死的精确 ID
 *   4. 都没有 → null（交回 BedrockWorldHeatHandler 走 标签/材质/默认金属级）
 */
public final class BedrockArmorHeatCompat {

    /** 等级名（指令输入 / JSON 值） */
    public static final Map<String, BedrockWorldHeatHandler.Tier> TIERS = new LinkedHashMap<>();
    static {
        TIERS.put("immune", BedrockWorldHeatHandler.Tier.IMMUNE);
        TIERS.put("iron", BedrockWorldHeatHandler.Tier.IRON);
        TIERS.put("chain", BedrockWorldHeatHandler.Tier.CHAIN);
        TIERS.put("gold", BedrockWorldHeatHandler.Tier.GOLD);
        TIERS.put("leather", BedrockWorldHeatHandler.Tier.LEATHER);
    }

    /** 内置：精确 ID → 等级 */
    private static final Map<String, BedrockWorldHeatHandler.Tier> EXACT = new HashMap<>();

    /** 内置：前缀 → 等级（越长的前缀越优先匹配） */
    private static final Map<String, BedrockWorldHeatHandler.Tier> PREFIX = new HashMap<>();

    /** 自定义（可持久化） */
    private static final Map<String, BedrockWorldHeatHandler.Tier> CUSTOM = new HashMap<>();

    /** 第三方模组通过 API（BedrockArmorHeatAPI）注册的条目（运行时，不落盘） */
    private static final Map<String, BedrockWorldHeatHandler.Tier> EXTERNAL_EXACT = new HashMap<>();
    private static final Map<String, BedrockWorldHeatHandler.Tier> EXTERNAL_PREFIX = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File FILE = new File("config/bedrock_enhancement_armor_heat.json");

    static {
        // ================= 常见模组（前缀覆盖整套护甲） =================

        // ---- Ice and Fire（冰与火）----
        immune("iceandfire:dragonsteel_fire_");
        immune("iceandfire:dragonsteel_ice_");
        immune("iceandfire:dragonsteel_lightning_");
        iron("iceandfire:silver_");
        chain("iceandfire:copper_");
        iron("iceandfire:dragonbone_");
        iron("iceandfire:scale_");
        iron("iceandfire:deathworm_");
        iron("iceandfire:sea_serpent_");
        iron("iceandfire:myrmex_");
        leather("iceandfire:troll_");

        // ---- Mekanism（通用机械）----
        leather("mekanism:hazmat_");
        leather("mekanism:free_runners");

        // ---- Twilight Forest（暮色森林）----
        immune("twilightforest:fiery_");
        immune("twilightforest:arctic_");
        iron("twilightforest:steeleaf_");
        iron("twilightforest:knightmetal_");
        iron("twilightforest:phantom_");
        leather("twilightforest:ironwood_");
        leather("twilightforest:yeti_");
        leather("twilightforest:herbal_");

        // ---- Botania（植物魔法）----
        iron("botania:manasteel_");
        iron("botania:elementium_");
        immune("botania:terrasteel_");

        // ---- Thermal（热力系列）----
        iron("thermal_extra:diving_");
        leather("thermal:beekeeper_");

        // ---- Mystical Agriculture（神秘农业）----
        leather("mysticalagriculture:inferium_");
        chain("mysticalagriculture:prudentium_");
        iron("mysticalagriculture:tertium_");
        iron("mysticalagriculture:imperium_");
        immune("mysticalagriculture:supremium_");
        immune("mysticalagriculture:awakened_supremium_");
        immune("mysticalagradditions:");

        // ---- Draconic Evolution（龙之进化）----
        immune("draconicevolution:draconic_");
        immune("draconicevolution:wyvern_");
        immune("draconicevolution:chaotic_");

        // ---- ProjectE（等价交换）----
        immune("projecte:dark_matter_");
        immune("projecte:red_matter_");

        // ---- Avaritia（无尽贪婪）----
        immune("avaritia:infinity_");
        immune("avaritia:crystal_matrix_");

        // ---- Enigmatic Legacy（神秘遗物）----
        immune("enigmaticlegacy:etherium_");

        // ---- Iron's Spells 'n Spellbooks（铁魔法）----
        leather("irons_spellbooks:wandering_magician_");
        iron("irons_spellbooks:brightslate_");
        iron("irons_spellbooks:scarlet_");
        leather("irons_spellbooks:cryomancer_");
        immune("irons_spellbooks:pyromancer_");
        leather("irons_spellbooks:electromancer_");
        leather("irons_spellbooks:archevoker_");
        leather("irons_spellbooks:priest_");
        immune("irons_spellbooks:dead_king_");
        iron("irons_spellbooks:cryptic_");

        // ---- Deeper and Darker（更深更深）----
        immune("deeperdarker:warden_");
        iron("deeperdarker:resonarium_");

        // ---- Cataclysm（灾变）----
        immune("cataclysm:ignitium_");

        // ---- Aquamirae（海灵）----
        iron("aquamirae:abyssal_");
        iron("aquamirae:sea_");

        // ---- Ars Nouveau（新生魔艺）----
        leather("ars_nouveau:mage_");
        leather("ars_nouveau:arcanist_");
        leather("ars_nouveau:sorcerer_");
        iron("ars_nouveau:battlemage_");

        // ---- Blood Magic（血魔法）----
        iron("bloodmagic:living_");
        immune("bloodmagic:sentient_");

        // ---- Goety（诡厄巫法）----
        iron("goety:dark_");
        iron("goety:cursed_");
        leather("goety:necro_");

        // ---- Aether（天界）----
        iron("aether:zanite_");
        iron("aether:neptune_");
        iron("aether:sentry_");
        immune("aether:gravitite_");
        immune("aether:valkyrie_");
        immune("aether:phoenix_");
        immune("aether:obsidian_");

        // ---- PneumaticCraft（气动工艺）----
        iron("pneumaticcraft:pneumatic_");

        // ---- Immersive Armors（沉浸护甲）----
        iron("immersive_armors:");

        // ================= 本整合包（E:\1.20.1\.minecraft\mods） =================

        // ChangedAddon：防化服 / 苦土石甲 / 饰品胸甲
        leather("changed_addon:hazmat_suit_");
        leather("changed_addon:hazard_suit_");
        iron("changed_addon:painite_armor_");
        leather("changed_addon:accessories_chestplate");

        // GeckoLib 示例护甲
        leather("geckolib:gecko_armor_");
        leather("geckolib:wolf_armor_");
    }

    private BedrockArmorHeatCompat() {
    }

    private static void immune(String prefixOrId) {
        add(prefixOrId, BedrockWorldHeatHandler.Tier.IMMUNE);
    }

    private static void iron(String prefixOrId) {
        add(prefixOrId, BedrockWorldHeatHandler.Tier.IRON);
    }

    private static void chain(String prefixOrId) {
        add(prefixOrId, BedrockWorldHeatHandler.Tier.CHAIN);
    }

    private static void leather(String prefixOrId) {
        add(prefixOrId, BedrockWorldHeatHandler.Tier.LEATHER);
    }

    private static void add(String prefixOrId, BedrockWorldHeatHandler.Tier tier) {
        if (prefixOrId.endsWith("_") || prefixOrId.endsWith("*")) {
            PREFIX.put(prefixOrId.endsWith("*") ? prefixOrId.substring(0, prefixOrId.length() - 1) : prefixOrId, tier);
        } else if (prefixOrId.contains("*")) {
            PREFIX.put(prefixOrId.replace("*", ""), tier);
        } else {
            EXACT.put(prefixOrId, tier);
        }
    }

    // ---------------- 查询 ----------------

    /** 返回 null = 没有外部适配，交回默认逻辑（标签 / 材质 / 默认金属级） */
    public static BedrockWorldHeatHandler.Tier lookup(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) {
            return null;
        }
        String name = id.toString();

        // 1. 自定义（OP 指令）
        BedrockWorldHeatHandler.Tier t = CUSTOM.get(name);
        if (t != null) {
            return t;
        }
        // 1.5 第三方模组 API 注册（精确 → 最长前缀）
        t = EXTERNAL_EXACT.get(name);
        if (t != null) {
            return t;
        }
        String extPrefix = null;
        for (String p : EXTERNAL_PREFIX.keySet()) {
            if (name.startsWith(p) && (extPrefix == null || p.length() > extPrefix.length())) {
                extPrefix = p;
            }
        }
        if (extPrefix != null) {
            return EXTERNAL_PREFIX.get(extPrefix);
        }
        // 2. 精确内置
        t = EXACT.get(name);
        if (t != null) {
            return t;
        }
        // 3. 前缀内置（取最长匹配）
        String bestPrefix = null;
        for (String p : PREFIX.keySet()) {
            if (name.startsWith(p) && (bestPrefix == null || p.length() > bestPrefix.length())) {
                bestPrefix = p;
            }
        }
        return bestPrefix != null ? PREFIX.get(bestPrefix) : null;
    }

    // ---------------- 第三方模组 API ----------------

    /** 附属模组 API：注册精确物品 ID */
    public static void registerExternal(String itemId, BedrockWorldHeatHandler.Tier tier) {
        if (itemId == null || tier == null) {
            return;
        }
        EXTERNAL_EXACT.put(itemId, tier);
        EXTERNAL_PREFIX.remove(itemId);
    }

    /** 附属模组 API：注册前缀（整套护甲） */
    public static void registerExternalPrefix(String prefix, BedrockWorldHeatHandler.Tier tier) {
        if (prefix == null || tier == null) {
            return;
        }
        EXTERNAL_PREFIX.put(prefix, tier);
    }

    public static boolean unregisterExternal(String key) {
        boolean a = EXTERNAL_EXACT.remove(key) != null;
        boolean b = EXTERNAL_PREFIX.remove(key) != null;
        return a || b;
    }

    // ---------------- 自定义设置（OP 指令） ----------------

    public static boolean setCustom(String itemId, String tierName) {
        BedrockWorldHeatHandler.Tier t = TIERS.get(tierName.toLowerCase());
        if (t == null) {
            return false;
        }
        CUSTOM.put(itemId, t);
        save();
        return true;
    }

    public static boolean removeCustom(String itemId) {
        boolean removed = CUSTOM.remove(itemId) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    public static Map<String, BedrockWorldHeatHandler.Tier> customView() {
        return CUSTOM;
    }

    public static Map<String, BedrockWorldHeatHandler.Tier> builtinView() {
        Map<String, BedrockWorldHeatHandler.Tier> all = new LinkedHashMap<>(EXACT);
        PREFIX.forEach((k, v) -> all.put(k + "*", v));
        return all;
    }

    // ---------------- 持久化 ----------------

    private static void save() {
        try {
            Map<String, String> out = new LinkedHashMap<>();
            CUSTOM.forEach((k, v) -> out.put(k, tierName(v)));
            FILE.getParentFile().mkdirs();
            try (FileWriter w = new FileWriter(FILE)) {
                GSON.toJson(out, w);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Heat").warn(
                    "[BedrockWorld] 保存护甲温度配置失败: {}", e.toString());
        }
    }

    public static void load() {
        CUSTOM.clear();
        if (!FILE.exists()) {
            return;
        }
        try (FileReader r = new FileReader(FILE)) {
            Type type = new TypeToken<Map<String, String>>() {
            }.getType();
            Map<String, String> in = GSON.fromJson(r, type);
            if (in == null) {
                return;
            }
            in.forEach((k, v) -> {
                BedrockWorldHeatHandler.Tier t = TIERS.get(String.valueOf(v).toLowerCase());
                if (t != null) {
                    CUSTOM.put(k, t);
                }
            });
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/Heat").warn(
                    "[BedrockWorld] 读取护甲温度配置失败: {}", e.toString());
        }
    }

    public static String tierName(BedrockWorldHeatHandler.Tier t) {
        for (Map.Entry<String, BedrockWorldHeatHandler.Tier> e : TIERS.entrySet()) {
            if (e.getValue() == t) {
                return e.getKey();
            }
        }
        return "iron";
    }
}
