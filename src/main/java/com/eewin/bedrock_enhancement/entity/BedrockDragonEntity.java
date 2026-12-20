package com.eewin.bedrock_enhancement.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;

/**
 * 基岩龙 - 末影龙的基岩强化变种，末地 Boss。
 *
 * 【要点 1】原版 EnderDragon 构造器把传入的 type 丢弃，硬编码 super(EntityType.ENDER_DRAGON, level)：
 * <pre>
 * public EnderDragon(EntityType&lt;? extends EnderDragon&gt; type, Level level) {
 *     super(EntityType.ENDER_DRAGON, level);
 * }
 * </pre>
 * 后果是子类 getType() 永远返回 minecraft:ender_dragon → 渲染走原版渲染器、属性取原版血量。
 * 解决（两手抓）：
 *   - 构造时保存真实 type 并覆写 getType() → 渲染器与网络同步都用基岩龙类型
 *   - 属性已在 super 阶段按原版末影龙初始化，构造器里手动覆盖为基岩龙数值
 *
 * 【要点 2】原版末影龙的 Boss 血条由末地 EnderDragonFight 管理，EnderDragon 自身没有血条字段，
 * 且 EnderDragonFight 只认 minecraft:ender_dragon。因此基岩龙自建一条【红色】Boss 血条，
 * 且仅在末地维度显示（基岩龙是末地 Boss，主世界/下界不显示）。
 */
public class BedrockDragonEntity extends EnderDragon {

    // 保存注册时传入的真实 EntityType（bedrock_enhancement:bedrock_dragon）
    private final EntityType<?> actualType;

    // 红色 Boss 血条（仅服务端创建与同步，且仅末地）
    private ServerBossEvent bossBar;

    public BedrockDragonEntity(EntityType<? extends EnderDragon> type, Level level) {
        super(type, level);
        this.actualType = type;

        // 覆盖属性基值：血量 500（原版末影龙 200）+ 完全免疫击退
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(500.0D);
        }
        AttributeInstance knockback = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.setBaseValue(1.0D);
        }

        // 以满血生成（Boss 血条按 maxHealth 显示）
        this.setHealth(this.getMaxHealth());

        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/DragonEntity").info(
                "[BedrockDragon] 实体已创建, actualType={}, getType={}, maxHealth={}",
                net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(this.actualType),
                net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(this.getType()),
                this.getMaxHealth());
    }

    // 覆写：绕开原版 EnderDragon 的类型硬编码，让渲染器 / 网络同步拿到基岩龙自己的 EntityType
    @Override
    public EntityType<?> getType() {
        return this.actualType != null ? this.actualType : super.getType();
    }

    /**
     * 懒创建红色 Boss 血条。
     * 仅在末地维度返回非 null —— 基岩龙是末地 Boss，主世界/下界用刷怪蛋测试时不显示血条。
     */
    private ServerBossEvent getBossBar() {
        if (!this.level().dimension().equals(Level.END)) {
            return null;
        }
        if (this.bossBar == null && !this.level().isClientSide()) {
            this.bossBar = new ServerBossEvent(
                    Component.translatable("entity.bedrock_enhancement.bedrock_dragon"),
                    BossEvent.BossBarColor.RED,          // 红色血条
                    BossEvent.BossBarOverlay.PROGRESS);  // 分段进度条（与原版末影龙一致）
            // 不压暗屏幕、不放 Boss 音乐、不生成世界迷雾，避免干扰末地原有玩法
            this.bossBar.setDarkenScreen(false);
            this.bossBar.setPlayBossMusic(false);
            this.bossBar.setCreateWorldFog(false);
            this.bossBar.setProgress(1.0F);
        }
        return this.bossBar;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }

        // 每 tick 同步血量进度（仅末地、仅服务端）
        ServerBossEvent bar = this.getBossBar();
        if (bar != null) {
            float max = this.getMaxHealth();
            bar.setProgress(max > 0.0F ? this.getHealth() / max : 0.0F);
        }

        // ★ 主动行为：原版末影龙的「降落/攻击」判定依赖 EndDragonFight.getCrystalsAlive()
        //   （只统计原版末影水晶，基岩水晶不算 → 恒为 0），导致基岩龙只会在空中盘旋。
        //   这里每 60 tick 检查一次：处于盘旋阶段且附近有玩家时，自行选择降落或冲刺。
        if (this.tickCount % 60 == 0) {
            ensureActiveBehavior();
        }
    }

    /** 处于「空中被动」阶段（盘旋 / 悬停）时，主动进入降落（坐柱 → 吐息）或冲刺玩家的阶段 */
    private void ensureActiveBehavior() {
        var phase = this.getPhaseManager().getCurrentPhase().getPhase();

        // HOVERING 才是关键：EnderDragonPhaseManager 构造器就 setPhase(HOVERING)，
        // 而 DragonHoverPhase 自身没有任何退出逻辑（只记录位置就 return），
        // 原版由 EndDragonFight 负责把它切走；基岩龙不在 fight 里，会永久卡在 Hover。
        boolean passive = (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN)
                || (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        if (!passive) {
            return;   // 已经在主动阶段（降落/冲刺/吐息），不去打断
        }

        // 不排除创造模式玩家 —— 原版末影龙也会攻击创造玩家
        net.minecraft.world.entity.player.Player player =
                this.level().getNearestPlayer(this, 128.0D);
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }

        // 一半概率飞向祭坛降落（随后坐柱扫描/吐息），一半概率直接冲刺玩家
        boolean land = this.random.nextBoolean();
        this.getPhaseManager().setPhase(land
                ? net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH
                : net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER);

        org.slf4j.LoggerFactory.getLogger("BedrockEnhancement/DragonAI").info(
                "[BedrockDragon] 阶段 {} → {}（目标玩家 {}，距离 {} 格）",
                phase,
                land ? "降落 LANDING_APPROACH" : "冲刺 STRAFE_PLAYER",
                player.getName().getString(),
                (int) Math.sqrt(this.distanceToSqr(player)));
    }

    // 玩家进入追踪范围 → 显示血条
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        ServerBossEvent bar = this.getBossBar();
        if (bar != null) {
            bar.addPlayer(player);
        }
    }

    // 玩家离开追踪范围 → 收起血条
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (this.bossBar != null) {
            this.bossBar.removePlayer(player);
        }
    }

    // 死亡/移除时清空血条订阅
    @Override
    public void remove(RemovalReason reason) {
        if (this.bossBar != null) {
            this.bossBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    // 属性定义（护甲与原版末影龙一致为 0，防御依靠 BedrockDragonEventHandler 的完全免疫）
    public static AttributeSupplier.Builder createAttributes() {
        return EnderDragon.createAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)           // 原版 200 → 500
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);  // 完全免疫击退
    }
}
