# StrongerBeacon

Minecraft 26.4.1 · NeoForge 26.4.1.7-beta · MIT License

**Download:** [v1.0.1 — strongerbeacon-neoforge-26.4.1-1.0.1.jar](https://github.com/wandmagic276/StrongerBeacon/releases/tag/v1.0.1)

[English](#english) · [简体中文](#简体中文) · [Technical documentation](README.zh-CN.md)

---

## English

**Push vanilla beacons beyond level 4 — up to level 8 — with mixed-material pyramids, a second page of effects, survival flight, and a new attack boost called True Strength.**

Another AIGC garbage of Minecraft but i don't care.Just for testing the quality of AIGC.

StrongerBeacon keeps the familiar beacon pyramid, payment and UI conventions, then adds mixed-material layers, a second page of effects, survival flight, and a new attack boost called True Strength. Your beacon works the way you remember — it simply goes further.
It is not breaking the balance of the game somehow because the most broken effect is too expensive for vanilla.
Time to mine 6k+ ancient debris for an useless "Extreme" power!

### Highlights

- **Beacons up to level 8**, with a maximum range of **178 blocks**.
- **A second beacon page** with Luck, Saturation, Hero of the Village, Flight and True Strength.
- **Survival and Adventure flight** at level 7.
- **True Strength**, a new level-8 primary effect.
- **No extra mod dependencies**; existing worlds and beacons can be used right away.

### Pyramid levels

Vanilla levels 1–4 still work exactly as before. Above that, each complete 3×3, 5×5, 7×7 or 9×9 layer grants a bonus based on the lowest-tier material in that layer:

| Lowest block in the layer | Bonus |
| --- | ---: |
| Emerald Block | +0.25 level |
| Diamond Block | +0.5 level |
| Netherite Block | +1 level |
| Iron Block, Gold Block or any other valid vanilla base block | +0 |

Examples:

- A layer containing iron, emerald and diamond blocks gets **+0**, because iron is the lowest tier.
- A layer containing only diamond and netherite blocks gets **+0.5**, because diamond is the lowest tier.
- A layer containing only diamond and emerald blocks gets **+0.25**.
- All four layers must be entirely netherite to reach **level 8**.

Each extra level adds 32 blocks of beacon range, including quarter levels. A level-4 beacon reaches 50 blocks, an emerald pyramid reaches level 5 / 82 blocks, a diamond pyramid reaches level 6 / 114 blocks, and a full netherite pyramid reaches level 8 / 178 blocks.

### New beacon effects

The second page adds new primary effects in the same centered button style as vanilla:

| Unlock level | Effect |
| ---: | --- |
| 5 | Luck |
| 6 | Saturation (secondary) |
| 7 | Hero of the Village, Flight |
| 8 | True Strength, Amplifier III (secondary) |

Page one still offers Speed, Haste, Resistance, Jump Boost, Strength, Regeneration and Amplifier II. You can choose one primary effect and one option from the right column: Regeneration, Saturation, or Amplifier II/III. Amplifiers raise the selected primary effect, while Regeneration and Saturation work as independent level-I effects. Changing the primary effect clears any selected II/III amplifier, but keeps Regeneration or Saturation. Paging or cancelling costs nothing and sends nothing; only confirming applies the selection and consumes one valid payment item.

### Flight

Flight unlocks at **beacon level 7**. In Survival or Adventure, the effect lets you double-tap Space to toggle creative-style flight, hover, ascend and descend, while walking normally when landed. You take no fall damage while the effect is active, and flight stops automatically when the effect ends.

- Flight I: same speed as creative flight.
- Flight II: 1.5× horizontal and vertical flight speed. At level 7, pair Flight with Amplifier II.
- Flight III: 2.0× speed, requiring a level-8 beacon with Amplifier III.

### True Strength

True Strength is the level-8 primary effect, using the classic Java Edition 1.7 Strength sprite. It does not replace vanilla Strength, and both can be active at once.

With True Strength level `t` and damage before it is applied equal to `x`, the final damage is:

`(1 + 1.3 × t) × x`

| Tier | Damage multiplier |
| --- | ---: |
| I | ×2.3 |
| II | ×3.6 |
| III | ×4.9 |

If you have both vanilla Strength and True Strength, vanilla Strength's flat attack-damage bonus is applied first, then True Strength multiplies the result. For example, with Strength I adding 3 damage, True Strength I gives `(base attack damage + 3) × 2.3`.

Yeah it is what Strength looks like in 1.7,so it calls TRUE STRENGTH.Unbalance for sure,but expensive.

### Requirements & compatibility

- Minecraft **26.4.1**, NeoForge **26.4.1.7-beta**, Java **25**.It only fits in 26.4.1 for the latest version of Anvilcraft, if you want this mod in another versions, just pull request! Feel free to change it or feed the code for AIGC, it's just an AIGC garbage i don't really care. 
- Drop the JAR into `mods/`; no extra mod dependencies or configuration are required.
- Works in singleplayer; for multiplayer, install it on both the client and the server.
- Does not replace the vanilla beacon block, block entity type or menu type, so existing beacons in your world keep working.

---

## 简体中文

**让信标突破 4 级限制，最高成长到 8 级**

更强大的信标（StrongerBeacon） 在保留原版信标金字塔的基础上，加入翻页效果界面、在生存模式飞行的能力和全新的攻击增益“真实力量”。你仍然可以像以前一样搭建信标，只是这次，更好的底座不是毫无意义的，是时候花6k残骸做满级下界合金信标和你的好友装逼了。

这确实是AI生成的垃圾。我不在乎，本来就是测试和调教ai用的，mc也不差这一个ai生成的垃圾。

### 主要内容

- **更高等级**：信标最高 8 级，最大范围 178 格。
- **两页信标界面**：幸运、饱和、村庄英雄、飞行、真实力量与 III 级增幅。
- **生存飞行**：7 级解锁，可双击空格切换创造式飞行。
- **真实力量**：8 级主效果，提供独立的攻击伤害倍率。
- **无额外前置模组**：安装后即可使用，已有信标和存档可直接继续游玩。

### 底座等级

原版 1～4 级基础等级不变。在此之上，每个完整的 3×3、5×5、7×7 或 9×9 底座层，都会根据该层中**最低档的方块**提供额外等级：

| 该层最低档的方块 | 该层加成 |
| --- | ---: |
| 绿宝石块 | +0.25 级 |
| 钻石块 | +0.5 级 |
| 下界合金块 | +1 级 |
| 铁块、金块或其他原版合法底座方块 | +0 |

几个例子：

- 一层同时有铁块、绿宝石块和钻石块：因为最低档是铁块，该层 **+0**。
- 一层只有钻石块和下界合金块：最低档是钻石块，该层 **+0.5 级**。
- 一层只有钻石块和绿宝石块：最低档是绿宝石块，该层 **+0.25 级**。
- 四层全部为下界合金块才能达到 **8 级**。

每一点额外等级增加 32 格信标范围，四分之一级的小数部分也会生效。4 级信标范围为 50 格，4 层绿宝石为 5 级 / 82 格，4 层钻石为 6 级 / 114 格，4 层下界合金为 8 级 / 178 格。

### 第二页效果

第二页提供新的主效果，并保持原版风格的居中按钮布局：

| 解锁等级 | 效果 |
| ---: | --- |
| 5 | 幸运 |
| 6 | 饱和（辅助效果） |
| 7 | 村庄英雄、飞行 |
| 8 | 真实力量、III 级增幅（辅助效果） |

第一页仍然可以选择速度、急迫、抗性提升、跳跃提升、力量、生命恢复与 II 级增幅。最多选择一个主效果，以及右栏的一项：生命恢复、饱和或 II / III 增幅。II / III 会提升当前主效果，生命恢复和饱和则作为独立的 I 级效果生效。更换主效果会清空已选的 II / III，但保留生命恢复或饱和。翻页和取消不会消耗信标格的物品，只有点击确认才会生效。

### 飞行

信标达到 **7 级**后解锁飞行。获得效果时，生存和冒险模式的玩家可以像创造模式一样双击空格起飞、悬停和升降，正常行走不受影响；效果持续期间不会受到摔落伤害，效果结束后会自动停止飞行。

- 飞行 I：与创造飞行相同的速度。
- 飞行 II：水平与垂直飞行速度 ×1.5；在 7 级时配合第一页的 II 级增幅即可获得。
- 飞行 III：水平与垂直飞行速度 ×2.0，需要 8 级信标与 III 级增幅。

### 真实力量

真实力量是 8 级解锁的新主效果，使用经典 Java 1.7 力量精灵图。它不会替换原版力量，两者可以同时存在。

当真实力量等级为 `t`、加成前伤害为 `x` 时，结算后的伤害为：

`(1 + 1.3 × t) × x`

| 等级 | 伤害倍率 |
| --- | ---: |
| I | ×2.3 |
| II | ×3.6 |
| III | ×4.9 |

如果同时拥有原版力量和真实力量，会先结算原版力量的固定攻击伤害加成，再乘以真实力量的倍率。例如原版力量 I 使基础攻击伤害增加 3 点，那么真实力量 I 的最终伤害为 `(基础攻击伤害 + 3) × 2.3`。

是的，你知道这是什么，这就是低版本的力量效果。它需要8级信标是因为它真的很超模。

### 安装与兼容

- Minecraft **26.4.1**、NeoForge **26.4.1.7-beta**、Java **25**。目前只支持26.4.1，为了能和最新版本铁砧工艺共存。如果有想要降版本的，完全可以提出或者自行pull request，不过无论如何，这个模组是开源的ai垃圾，你完全可以再把他重新喂回ai，我没意见。
- 将 JAR 放入 `mods/` 即可，无需额外前置模组或配置。
- 单人游戏可直接使用；多人游戏中客户端和服务端都需要安装。
- 不替换原版信标方块、方块实体类型或菜单类型，已有存档中的信标可以继续使用。


---

## Documentation / 文档

- [Technical documentation (中文)](README.zh-CN.md) — detailed mechanics, compatibility, build steps, verification records and test coverage.
- [Modrinth / CurseForge description — English](PLATFORM_DESCRIPTION.en-US.md)
- [Modrinth / CurseForge description — 简体中文](PLATFORM_DESCRIPTION.zh-CN.md)
- [English screenshots](verification/en_us/)
- [License](LICENSE)
