package com.eewin.bedrock_enhancement.api;

/**
 * 基岩世界 · 高温护甲等级（附属模组 API）。
 *
 * 与 /bedrockheat 指令的 tier 名一一对应：
 *   immune  ↔ IMMUNE
 *   iron    ↔ IRON
 *   chain   ↔ CHAIN
 *   gold    ↔ GOLD
 *   leather ↔ LEATHER
 */
public enum HeatTier {

    /** 完全免疫（钻石 / 下界合金 / 基岩级） */
    IMMUNE,

    /** 铁级：进入 30 秒后开始烫伤（1 点/秒），再 15 秒后护甲掉耐久 */
    IRON,

    /** 锁链级：进入 40 秒后开始烫伤，再 20 秒后护甲掉耐久 */
    CHAIN,

    /** 金级：进入 20 秒后开始烫伤（最先），再 10 秒后护甲掉耐久 */
    GOLD,

    /** 皮革级：被点燃持续着火 + 每秒每件 -3 耐久，烧光后变无甲 → 热死 */
    LEATHER
}
