# Bedrock Enhancement

> Minecraft Forge 1.20.1 模组 —— 把「基岩」做成完整的装备体系，并打开通往 **基岩世界** 的大门

---

## 中文

### 简介

基岩增强（Bedrock Enhancement）是一个围绕**基岩**展开的 Minecraft Forge 1.20.1 模组：

- 挖掘稀有矿石、锻造**基岩装备**（工具 / 盔甲 / 弓 / 建材 / 唱片）
- 挑战 **基岩龙**，夺取它的心脏
- 用龙心在岩浆中打开通往 **基岩世界** 的传送门——一个 2000°C、红雾弥漫、黑暗永驻的世界之核
- 在高温与熔核魔像的威胁下，靠护甲分级生存并开采更丰富的基岩残骸

### 全部内容

**基岩装备线**
- **基岩残骸**：主世界深板岩层（y -64~5）的矿脉，需下界合金镐 / 基岩镐挖掘
- 残骸 → 碎渣 → 基岩粉末 → 粉末锭 → 基岩锭 → **基岩块**
- 用**下界合金装备 + 基岩块 + 下界升级模板**升级为基岩装备

**基岩装备与物品**
- 工具：基岩镐 / 剑 / 斧 / 锹 / 锄（可挖原版基岩）
- 盔甲：基岩头盔 / 胸甲 / 护腿 / 靴子
- 武器：基岩弓 / 基岩箭
- 建材：基岩块 / 砖 / 沙 / 砂岩 / 黏土 / 门 / 楼梯 / 台阶 / 玻璃
- 其他：基岩苹果、基岩木棍等

**附魔**
- 基岩破坏者（基岩镐挖基岩加速）
- 基岩挖掘者（用镐开采基岩）
- 轻裾凛云（靴子移速提升）

**基岩龙与传送门**
- **基岩龙**：末地祭坛召唤的 Boss（500 血）
- **基岩水晶**：召唤所需（3 基岩玻璃 + 2 末影水晶 + 龙蛋 + 3 真基岩）
- **基岩龙之心**：击杀掉落；**扔进 2×2 岩浆** → 闪电 → 岩浆变成血红传送门
- 主世界传送门结构：4×4（8 基岩环绕 2×2 岩浆，岩浆下方也是基岩）
- 进出**双向传送**；进入基岩世界后在落地附近生成**嵌入地面的返回门**

**基岩世界维度**
- 2000°C 的熔炉，**暗红色迷雾**，**永远黑暗**（无日夜循环）
- 地形：noise 起伏 + 分层材质（表层基岩沙 → 中层混合砂岩 → 深层原版基岩）、岩浆裂隙、残骸矿脉
- **高温生存**（按护甲分级）：无甲 3 秒烧死；皮革着火掉耐久；金 / 铁 / 锁链 20s / 30s / 40s 后烫伤；钻石 / 下界合金 / 基岩套完全免疫
- **蒸发**：水、冰、雪、含水方块、模组液体瞬间蒸发（岩浆除外）
- **熔核魔像**：基岩 + 熔岩裂缝的石像，防火防爆，黑暗处成群游荡，掉落基岩残骸
- 模组护甲适配：20+ 模组护甲的耐热分级（内置映射 / 物品标签 / OP 指令 `/bedrockheat` / 第三方 API）

**成就**
- 龙陨（击败基岩龙）
- 基岩龙之心（获得龙心）
- 世界之核（进入基岩世界）
- 以及基岩装备线、防爆玻璃等既有成就

**其他**
- 自定义音乐唱片（「好想变成毛毛」等）

### 安装

1. 安装 Minecraft Forge 1.20.1
2. 把 `bedrock_enhancement-x.x.x.jar` 放进 `mods` 文件夹
3. 启动游戏（**维度 / 地形改动建议新建世界**）

### 兼容性

- Minecraft Forge 1.20.1
- 无必需前置（Curios / GeckoLib / Cloth Config 均为可选）

### 链接

- [GitHub Releases](https://github.com/Eewin-yiun/bedrock_enhancement/releases)
- Modrinth：待上传

---

## English

### About

**Bedrock Enhancement** is a Minecraft Forge 1.20.1 mod built around **Bedrock**:

- Mine rare ore and forge **bedrock gear** (tools / armor / bow / building blocks / music disc)
- Challenge the **Bedrock Dragon** and take its heart
- Throw the heart into lava to open a portal to the **Bedrock World** — a 2000°C, crimson-fog, eternally dark core of the world
- Survive the heat and the Molten Golems, and mine richer Bedrock Debris veins

### Everything in the Mod

**Bedrock gear progression**
- **Bedrock Debris**: ore veins in the Overworld deep slate layer (y -64~5), requires a Netherite Pickaxe / Bedrock Pickaxe
- Debris → scraps → Bedrock Powder → Powder Ingot → Bedrock Ingot → **Bedrock Block**
- Upgrade **Netherite gear + Bedrock Block + Netherite Upgrade Template** into bedrock gear

**Bedrock gear & items**
- Tools: Bedrock Pickaxe / Sword / Axe / Shovel / Hoe (can mine vanilla bedrock)
- Armor: Bedrock Helmet / Chestplate / Leggings / Boots
- Weapons: Bedrock Bow / Bedrock Arrow
- Building: Bedrock Block / Bricks / Sand / Sandstone / Clay / Door / Stairs / Slab / Glass
- Others: Bedrock Apple, Bedrock Stick, etc.

**Enchantments**
- Bedrock Breaker (faster bedrock mining on the Bedrock Pickaxe)
- Bedrock Miner (mine bedrock with a pickaxe)
- Cloud Stride (boots movement speed)

**Bedrock Dragon & portal**
- **Bedrock Dragon**: a 500 HP boss summoned at the End altar
- **Bedrock Crystal**: summoning item (3 Bedrock Glass + 2 End Crystals + Dragon Egg + 3 Bedrock)
- **Bedrock Dragon Heart**: drops on kill; **throw it into a 2×2 lava pool** → lightning → the lava becomes a blood-red portal
- Overworld portal frame: 4×4 (8 bedrock framing a 2×2 lava pool, bedrock under the lava)
- **Two-way travel**; a return portal spawns embedded in the ground near where you land

**Bedrock World dimension**
- A 2000°C molten forge with **dark crimson fog**, **eternally dark** (no day/night cycle)
- Terrain: noise-based landscape with layered materials (Bedrock Sand surface → mixed Sandstone mid-layer → Bedrock at depth), lava rifts, Bedrock Debris veins
- **Heat survival** (armor tiers): no armor burns to death in 3s; leather catches fire; gold / iron / chainmail scald after 20s / 30s / 40s; diamond / netherite / bedrock are fully immune
- **Evaporation**: water, ice, snow, waterlogged blocks and modded fluids instantly evaporate (lava is allowed)
- **Molten Golem**: a bedrock golem with magma cracks, immune to fire and explosions, hunts in packs in the dark, drops Bedrock Debris
- Mod armor compatibility: heat tiers for 20+ mods (built-in mapping / item tags / OP command `/bedrockheat` / public API)

**Advancements**
- The Dragon Falls (defeat the Bedrock Dragon)
- Heart of the Bedrock Dragon (obtain the Dragon Heart)
- The World's Core (enter the Bedrock World)
- Plus existing bedrock-gear and blast-proof glass advancements

**Others**
- Custom music discs

### Installation

1. Install Minecraft Forge 1.20.1
2. Put `bedrock_enhancement-x.x.x.jar` into the `mods` folder
3. Launch the game (create a **new world** for the dimension / terrain changes)

### Compatibility

- Minecraft Forge 1.20.1
- No required dependencies (Curios / GeckoLib / Cloth Config are optional)

### Links

- [GitHub Releases](https://github.com/Eewin-yiun/bedrock_enhancement/releases)
- Modrinth: coming soon

---

## License / 许可协议

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

本项目基于 MIT 协议开源 — 详见 [LICENSE](LICENSE) 文件。
