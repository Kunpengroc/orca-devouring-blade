# Orca Devouring Blade（虎鲸吞噬之剑）

一把会吃东西的近战武器。把食物放进**喂食盆**，按 `Q` 把剑扔向盆，它会飞过去把食物吞下去 —— 每吞下**一种新的食物**就永久变强一点，同时剑身变长变宽。

Minecraft **1.21.1** · NeoForge **21.1.x** · 需要 Java 21

---

## 它是什么

- 🗡️ **虎鲸之刃** — 基础攻击力等于下界合金剑，吞食物后永久加成
- 🥣 **喂食盆（四档）** — 放食物的容器，剑会自己飞过去吃
- 🎒 **营养袋** — 便携「剑的饱食度」补给，能存 2000 点
- 🐟 **虎鲸弹幕** — 史诗档之后长按右键蓄力射出去的大鱼

---

## 玩法

### 1. 造一把剑

3×3 合成：

```
海晶碎片
海晶碎片  海洋之心  海晶碎片
          下界合金剑
```

### 2. 造一个喂食盆

海晶砖围一圈 + 水桶：

```
海晶砖 海晶砖 海晶砖
海晶砖 水桶   海晶砖
海晶砖 海晶砖 海晶砖
```

### 3. 喂它

1. 右键喂食盆放入食物（空手右键取出）；
2. 手持剑按 `Q` 扔出去 —— 16 格内最近的喂食盆会被它锁定，剑会飞过去吞掉；
3. 吞下**没吃过的新食物** → 永久成长；吞下**吃过的同种食物** → 整堆转化成剑的饱食度。

### 4. 成长规则

| 项目 | 数值 |
|---|---|
| 每吞一种新食物 | 永久 +`0.015 × 营养值` 攻击力（最多累计 30 种） |
| 生命上限 | 永久 +`0.03 × 营养值`，**吞下去就加，不手持也保留** |
| 体积 | 每吞一种，剑身宽 +4%、长 +2.5%（纯视觉） |
| 品质 | 0 普通 → 9 稀有 → 21 史诗 |

数值刻意压得很低：吞 200 种食物（营养总值 1200）大约 +20 攻击、+36 生命上限。

### 5. 饱食度

剑有自己的一条饱食度（0–200），显示在物品耐久条的位置：

- 满 200 → 全额增益；
- 不满 → **攻击加成按一半结算**，附带效果（药水、风味）暂停；生命上限不受影响（已经加在身上了）；
- 每砍一刀 **−2**，每射一发弹幕 **−10**；
- 喂「已经吃过的食物」可以回满 —— 这也是它想让你反复喂同一个东西的原因。

### 6. 喂食盆四档

剑越强，盆越要高级（按**剑当前攻击力**判定，故意不看饱食度，避免门槛抖动）：

| 喂食盆 | 需要攻击力 | 材料 |
|---|---|---|
| 喂食盆 | — | 海晶砖 + 水桶 |
| 海晶喂食盆 | 15 | 海晶碎片 + 海晶碎片 + 基础盆 |
| 深渊喂食盆 | 30 | 暗海晶石 + 下界合金锭 + 二级盆 |
| 鲸落喂食盆 | 60 | 海洋之心 + 下界之星 + 三级盆 |

盆等级不够时，剑会拒绝并告诉你「换 XX 喂食盆再喂」。

### 7. 风味涌现

每吞一种食物会被打上风味标签（火 / 冰 / 甜 / 苦 / 水），按物品 id 关键词、食物自带药水效果、营养值三档猜：

- 火 ≥ 3：点燃目标
- 冰 ≥ 3：减速
- 甜 ≥ 3：小幅回血
- 苦 ≥ 3：中毒
- **火 + 冰**：蒸汽（伤害 ×1.15）
- **水 + 冰**：霜潮
- **甜 + 苦**：苦甜
- **五种各 ≥ 2**：五味调和，周期性对周围敌人造成魔法伤害

### 8. 战斗

- **三段连击**：40 tick 内连续命中，倍率 1.0 / 1.10 / 1.35，第三段带小范围溅射；
- **刀光**：纯客户端渲染的月牙拖尾，砍空气也有（不依赖命中判定）；
- **蓄力弹幕**：史诗档（吞满 21 种）之后，长按右键蓄力，松手射出「虎鲸弹幕」，射程 25 格，伤害 = 剑攻击力 + 生命加成。

---

## 安装

1. 装 **NeoForge 1.21.1**（21.1.x）；
2. 把 `orcasword-1.21.1-1.0.0.jar` 放进 `.minecraft/mods/`；
3. 单人游戏直接可用，无需额外依赖。

## 构建

本仓库的源码是**离线编译**出来的（本机没法访问 NeoForge 的 Maven 仓库），所以提供了两种方式：

### A. Gradle（推荐，未在本机验证）

```bash
./gradlew build
```

产物在 `build/libs/`。

> ⚠️ 诚实说明：`build.gradle` 是按 NeoForge 1.21.1 + ModDevGradle 的官方模板写的，但作者本机**无法联网拉取依赖，所以从未跑通过**。如果你用它构建成功了，欢迎提 PR 把版本号钉死。

### B. 直接 javac（作者实际使用的方式）

见 `build.ps1`：把 remap 后的 Minecraft 命名 jar 和 NeoForge jar 拼进 classpath，用 JDK 21 的 `javac` 配合 `@argfile` 编译（Windows 命令行长度有限，必须用 argfile）。资源打包见 `tools/pack_jar.py`。

这种方式不需要 Gradle，但需要你自己准备：
- 一份 remap 成 **named/mojmap** 的 Minecraft 1.21.1 jar（作者用 AutoRenamingTool 生成）
- `net.neoforged:neoforge:21.1.x` 的 jar

---

## 目录结构

```
src/main/java/com/orcasword/
  OrcaSwordMod.java            注册入口（物品/方块/实体/数据组件）
  OrcaBladeItem.java           剑：成长、饱食度、品质、蓄力
  FeedingBasinBlock.java       喂食盆（四档共用一个方块实体）
  FeedingBasinBlockEntity.java 盆里存的那一份食物
  ThrownOrcaBlade.java         扔出去飞向盆、吞食、飞回来
  FatFishProjectile.java       史诗档弹幕
  NutritionPouchItem.java      营养袋
  ModEvents.java               事件总线：拾取判定、伤害、生命上限、风味
  client/
    OrcaClientEvents.java      实体渲染器注册
    FeedingBasinRenderer.java  盆里悬浮旋转的食物
    OrcaHandAnim.java          第一人称三段挥砍动作
    SlashTrail.java            刀光
tools/
  gen_sword_flat.py            剑的 31 档模型 + 贴图缩放
  gen_fish_art.py              弹幕鱼的体块模型
  gen_basins.py                四档喂食盆的贴图/模型/配方
  gen_sword_art.py             早期按轮廓生成体块的版本（保留参考）
  pack_jar.py                  打包成 jar（正斜杠条目）
```

---

## 许可证

MIT。贴图由作者绘制，代码欢迎随意学习、修改、二次分发。

## 致谢

- 灵感来自虎鲸与「吞噬成长」类模组
- 刀光、连击、三段挥砍手感的参考：Noita 的涌现系统、拔刀剑的刀光

---

## English

**Orca Devouring Blade** — a sword that eats. Put food in a Feeding Basin, throw the blade at it (`Q`), and it flies over, swallows the food, and grows permanently. Each *distinct* food adds a small permanent damage bonus and max-health bonus; the blade also gets visibly longer and wider. Satiety, flavour combinations, four basin tiers, three-hit combos, a client-side slash effect, and a charged "orca danmaku" projectile at epic tier.

Requires **Minecraft 1.21.1**, **NeoForge 21.1.x**, **Java 21**. MIT licensed.
