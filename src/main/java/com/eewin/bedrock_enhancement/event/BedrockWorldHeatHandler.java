package com.eewin.bedrock_enhancement.event;

import com.eewin.bedrock_enhancement.BedrockEnhancement;
import com.eewin.bedrock_enhancement.block.BedrockPortalBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// =================================================================
// 基岩世界 · 2000°C 高温环境系统（服务端）
//
// 护甲分级（取 4 件里最耐热的一件）：
//   NONE    无甲         立即着火 → 3 秒烧死；死亡消息「XXX 热死了」
//   LEATHER 皮革         被点燃：玩家着火 + 每秒每件 -3 耐久，烧光变无甲 → 热死
//   CHAIN   锁链         40 秒烫伤 → 再 20 秒掉耐久；死亡「XXX 被锁链烫死了」
//   IRON    铁           30 秒烫伤 → 再 15 秒掉耐久；死亡「XXX 被铁套烫死了」
//   GOLD    金           20 秒烫伤 → 再 10 秒掉耐久；死亡「XXX 被金套烫死了」
//   IMMUNE  钻石/下界合金/基岩   完全免疫
//
// 数值按 MC 游戏节奏放缓（不是现实秒表），金 < 铁 < 锁链 的先后顺序保留。
// 创造/旁观不受影响；离开基岩世界立即重置计时。
// 死亡消息由 DamageType 的 message_id 自动生成（Forge 1.20.1 无 PlayerDeathEvent）。
// =================================================================
@Mod.EventBusSubscriber(modid = BedrockEnhancement.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BedrockWorldHeatHandler {

    private static final String KEY_TICKS = "be_heat_ticks";

    static {
        // 读取 config/bedrock_enhancement_armor_heat.json（OP 指令的自定义护甲等级）
        BedrockArmorHeatCompat.load();
    }

    // ==== 护甲分类标签（模组/数据包可给任意护甲打标） ====
    public static final TagKey<Item> HEAT_IMMUNE = TagKey.create(Registries.ITEM,
            new ResourceLocation("bedrock_enhancement", "heat_immune"));
    public static final TagKey<Item> HEAT_METAL = TagKey.create(Registries.ITEM,
            new ResourceLocation("bedrock_enhancement", "heat_metal"));
    public static final TagKey<Item> HEAT_LEATHER = TagKey.create(Registries.ITEM,
            new ResourceLocation("bedrock_enhancement", "heat_leather"));

    private static final ResourceKey<DamageType> HEAT =
            key("bedrock_heat");
    private static final ResourceKey<DamageType> HEAT_CHAIN =
            key("bedrock_heat_chain");
    private static final ResourceKey<DamageType> HEAT_IRON =
            key("bedrock_heat_iron");
    private static final ResourceKey<DamageType> HEAT_GOLD =
            key("bedrock_heat_gold");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE,
                new ResourceLocation("bedrock_enhancement", name));
    }

    public enum Tier {NONE, LEATHER, CHAIN, IRON, GOLD, IMMUNE}

    // ---------------- 每 tick ----------------

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        // 只在基岩世界生效
        if (!level.dimension().equals(BedrockPortalBlock.BEDROCK_WORLD)) {
            resetHeat(player);
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            resetHeat(player);
            return;
        }

        Tier tier = getTier(player);
        if (tier == Tier.IMMUNE) {
            resetHeat(player);
            return;
        }

        var data = player.getPersistentData();
        int ticks = data.getInt(KEY_TICKS) + 1;
        data.putInt(KEY_TICKS, ticks);

        if (ticks % 20 == 0) {   // 每秒结算一次
            applyHeat(player, tier, ticks);
        }
    }

    private static void applyHeat(ServerPlayer player, Tier tier, int ticks) {
        switch (tier) {
            case NONE -> {
                // 立即着火（3 秒），3 秒（60 tick）到直接烧死
                if (player.getRemainingFireTicks() <= 20) {
                    player.setSecondsOnFire(3);
                }
                if (ticks >= 60) {
                    player.hurt(heatSource(player, tier), 100.0F);
                }
            }
            case LEATHER -> {
                // 皮革会被点燃：玩家着火 + 每秒每件 -3 耐久，烧光变无甲 → 热死
                if (player.getRemainingFireTicks() <= 20) {
                    player.setSecondsOnFire(3);
                }
                for (ItemStack stack : player.getArmorSlots()) {
                    if (isLeather(stack)) {
                        damageArmor(player, stack, 3);
                    }
                }
            }
            case CHAIN -> applyMetalHeat(player, tier, ticks, 800, 20);  // 40s 烫伤 / 再 20s 掉耐久
            case IRON -> applyMetalHeat(player, tier, ticks, 600, 15);   // 30s 烫伤 / 再 15s 掉耐久
            case GOLD -> applyMetalHeat(player, tier, ticks, 400, 10);   // 20s 烫伤 / 再 10s 掉耐久
            default -> {
            }
        }
    }

    private static void applyMetalHeat(ServerPlayer player, Tier tier, int ticks,
                                       int burnDelayTicks, int armorDelaySeconds) {
        if (ticks >= burnDelayTicks && ticks % 20 == 0) {
            player.hurt(heatSource(player, tier), 1.0F);   // 每秒 1 点烫伤
        }
        if (ticks >= burnDelayTicks + armorDelaySeconds * 20 && ticks % 20 == 0) {
            for (ItemStack stack : player.getArmorSlots()) {
                if (isMetal(stack)) {
                    damageArmor(player, stack, 3);   // 每秒 -3 耐久
                }
            }
        }
    }

    // ---------------- 工具 ----------------

    private static void resetHeat(ServerPlayer player) {
        player.getPersistentData().putInt(KEY_TICKS, 0);
    }

    private static DamageSource heatSource(ServerPlayer player, Tier tier) {
        ServerLevel level = (ServerLevel) player.level();
        ResourceKey<DamageType> key = switch (tier) {
            case CHAIN -> HEAT_CHAIN;
            case IRON -> HEAT_IRON;
            case GOLD -> HEAT_GOLD;
            default -> HEAT;
        };
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(key));
    }

    /**
     * 护甲分级：
     *   1) 物品标签（模组/数据包声明，最准确）
     *   2) 原版材质 ArmorMaterials
     *   3) 都不认识的 mod 护甲 → 统一按「金属级」处理（不会被烧死，也不按护甲值猜）
     *   真正没穿护甲（4 件全空）→ 无甲（烧死）
     */
    private static Tier getTier(ServerPlayer player) {
        Tier best = null;
        boolean hasArmor = false;
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.isEmpty()) {
                continue;
            }
            hasArmor = true;
            Tier t = tierOf(stack);
            if (t != null && (best == null || rank(t) > rank(best))) {
                best = t;
            }
        }
        if (best != null) {
            return best;
        }
        // 未知 mod 护甲：统一金属级（魔法甲等请用标签声明）
        return hasArmor ? Tier.IRON : Tier.NONE;
    }

    private static int rank(Tier t) {
        return switch (t) {
            case NONE -> 0;
            case LEATHER -> 1;
            case CHAIN -> 2;
            case IRON -> 3;
            case GOLD -> 4;
            case IMMUNE -> 5;
        };
    }

    /** 返回 null = 无法识别的 mod 护甲 */
    private static Tier tierOf(ItemStack stack) {
        // 0) 外部模组适配（OP 指令自定义 → 内置常见 mod 前缀）
        Tier ext = BedrockArmorHeatCompat.lookup(stack.getItem());
        if (ext != null) {
            return ext;
        }

        // 1) 标签（模组/数据包可给任意护甲打标）
        if (stack.is(HEAT_IMMUNE)) {
            return Tier.IMMUNE;
        }
        if (stack.is(HEAT_METAL)) {
            return Tier.IRON;
        }
        if (stack.is(HEAT_LEATHER)) {
            return Tier.LEATHER;
        }

        // 2) 原版材质
        if (stack.getItem() instanceof ArmorItem armor) {
            ArmorMaterial mat = armor.getMaterial();
            if (mat == ArmorMaterials.DIAMOND || mat == ArmorMaterials.NETHERITE) {
                return Tier.IMMUNE;
            }
            if (mat == ArmorMaterials.CHAIN) {
                return Tier.CHAIN;
            }
            if (mat == ArmorMaterials.IRON) {
                return Tier.IRON;
            }
            if (mat == ArmorMaterials.GOLD) {
                return Tier.GOLD;
            }
            if (mat == ArmorMaterials.LEATHER) {
                return Tier.LEATHER;
            }
        }
        return null;
    }

    private static boolean isLeather(ItemStack stack) {
        return tierOf(stack) == Tier.LEATHER;
    }

    private static boolean isMetal(ItemStack stack) {
        Tier t = tierOf(stack);
        return t == Tier.CHAIN || t == Tier.IRON || t == Tier.GOLD;
    }

    private static void damageArmor(ServerPlayer player, ItemStack stack, int amount) {
        stack.hurtAndBreak(amount, player, e -> {
        });
    }
}
