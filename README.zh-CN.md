# StrongerBeacon

`StrongerBeacon` 是一个适用于 **Minecraft 26.4.1 / NeoForge 26.4.1.7-beta** 的信标增强模组，没有前置模组。它在原版信标界面上加入翻页与第二页效果，并允许玩家用整层绿宝石块、钻石块或下界合金块继续提升信标等级。

- 当前版本：`1.0.1`
- 模组 ID：`strongerbeacon`
- 交付 JAR：`dist/strongerbeacon-neoforge-26.4.1-1.0.1.jar`（本地构建产物；GitHub Release 提供同名下载）
- 客户端与服务端都需要安装；单人游戏把 JAR 放进实例的 `mods` 即可
- 如之前装过旧版本，请只保留一个 `strongerbeacon-*.jar`
- 不需要新建世界，不需要额外配置，也不替换原版信标方块、方块实体类型或菜单类型

> 1.0.1 已在 `en_us` 英文环境完成界面验证，GUI 中无中文残留，玩法、数值与布局未改动。`assets/strongerbeacon/lang/` 同时保留 `.lang` 翻译模板，详见“翻译与资源包”。

![第一页：力量 II](verification/page1-strength-ii.png)

![第二页：真实力量 III（新布局：村庄英雄与飞行同排，真实力量在 8 级行）](verification/page2-true-strength-iii.png)

## 安装

1. 关闭游戏。
2. 从 GitHub Release 下载 `strongerbeacon-neoforge-26.4.1-1.0.1.jar`（或本地运行构建脚本生成），放进实例的 `mods/` 目录。
3. 启动游戏。已有信标和存档可以直接使用；旧的纯原版信标 NBT 会自动按原版含义读取。

> 本模组注册了自定义状态效果、界面和网络包，因此多人游戏中**客户端和服务端都要安装**。专用服务器尚未在本机单独搭建验证。

## 功能一：整层底座的最低档材质加成

信标必须仍然是有效的原版信标金字塔：底部至少有一整层 3×3 底座，并保持原版的有效付款与信标自身激活条件。原版 1～4 级基础等级不变；在此之上，每个完整底座层提供**该层所有方块中最低的一档材质加成**。一层允许混用不同材质，不再要求整层同色。

| 单块材质 | 该层的档位 |
| --- | ---: |
| 绿宝石块 | +0.25 级 |
| 钻石块 | +0.50 级 |
| 下界合金块 | +1.00 级 |
| 铁块、金块或其他原版合法底座方块 | +0 |

规则细节：

- 每一完整层（3×3、5×5、7×7、9×9）单独取最低档：先看这一层所有方块各自属于哪一档，然后只取最低的一档作为整层加成。
- 一层同时有**铁块、绿宝石块、钻石块**时，因为铁块是 0，这一层取 **+0**。
- 一层同时且仅有**钻石块和下界合金块**时，最低档是钻石块，这一层取 **+0.5**。
- 混合层不是按比例累计，也不是取平均或最高档；只看该层是否混入了更低档的方块。
- 铁块、金块以及其他原版合法底座方块都只贡献原版基础等级，没有额外等级；它们混入某层时会把该层拉到 +0。
- 未完成的金字塔仍按原版计算基础等级。已经完整的较低层独立计算最低档加成；未完成层及其上方不提供加成。
- 每层最多 4 个原版层，最大总等级为 **8 级**。要达到 8 级，每一完整层的最低档都必须是下界合金，也就是四层底座全部使用下界合金块。
- 等级以 1/4 级为单位精确存储，因此 `6.5`、`7.5` 这样的中间等级真实有效。

常见组合：

| 底座情况 | 原版基础等级 | 额外等级 | 最终等级 | 最终信标半径 |
| --- | ---: | ---: | ---: | ---: |
| 4 层铁块/金块 | 4 | 0 | 4.0 | 50 格 |
| 4 层绿宝石块 | 4 | +1.0 | 5.0 | 82 格 |
| 4 层钻石块 | 4 | +2.0 | 6.0 | 114 格 |
| 4 层下界合金块 | 4 | +4.0 | 8.0 | 178 格 |
| 3 层完整下界合金块、第 4 层缺失 | 3 | +3.0 | 6.0 | 136 格 |
| 上两层下界合金、下两层钻石（每层纯色） | 4 | +3.0 | 7.0 | 146 格 |
| 3 层下界合金 + 1 层钻石/下界合金混合 | 4 | +3.5 | 7.5 | 162 格 |
| 1 层含铁块/绿宝石/钻石混合，其余 3 层全钻石 | 4 | +1.5 | 5.5 | 98 格 |

## 功能二：等级、半径与效果持续时间

### 信标半径

在原版基础上，**每一点由底座机制提供的额外等级增加 32 格信标半径**；四分之一级的部分也会精确结算：

```text
最终半径 = 原版基础半径 + 额外等级 × 32
         = (10 + 基础等级 × 10) + 额外四分之一级数 × 8
```

所以绿宝石整层的 +0.25 级对应 +8 格，钻石整层的 +0.5 级对应 +16 格。实测 4 级为 50 格、4.25 级为 58 格、5 级为 82 格、6 级为 114 格、8 级为 178 格。半径判定使用与原版相同的玩家搜索 AABB，只是范围更大。

### 效果持续时间

信标仍每 80 游戏刻刷新一次效果。单次施加的持续时间为 `180 + 10 × 四分之一级数` 游戏刻，这正好等于把原版 `(9 + 2 × 等级) × 20` 公式继续用于新等级：4 级为 340 刻，5 级为 380 刻，6 级为 420 刻，8 级为 500 刻。离开信标范围后，效果仍会按这个持续时间自然结束。

## 功能三：翻页信标界面与跨页效果组合

信标界面顶部显示当前页码 `1/2` 或 `2/2`，物品栏格子左侧的空白处有竖排的上一页/下一页箭头。翻页只切换当前显示的一页，**不会发送确认包，也不会清空任何一栏的选择**。

### 各页按钮

| 位置 | 效果 | 解锁等级 | 说明 |
| --- | --- | ---: | --- |
| 第一页左栏 | 速度、急迫 | 1 | 原版 |
| 第一页左栏 | 抗性提升、跳跃提升 | 2 | 原版 |
| 第一页左栏 | 力量 | 3 | 原版 |
| 第一页右栏 | 生命恢复 | 4 | 与左栏主效果同时生效，各自 I 级 |
| 第一页右栏 | `II` 增幅切换 | 4 | 让左栏选择的主效果变为 II 级，按钮图标随当前主效果变化 |
| 第二页左栏 | 幸运 | 5 | 新主效果；单独一行居中 |
| 第二页右栏 | 饱和 | 6 | 与左栏主效果同时生效（主效果 I 级 + 饱和 I 级） |
| 第二页左栏 | 村庄英雄、飞行 | 7 | 两个主效果并排在同一行居中；布局与原版第一页的双按钮行一致 |
| 第二页左栏 | 真实力量 | 8 | 新主效果，取代原飞行的位置；见“真实力量”一节 |
| 第二页右栏 | `III` 增幅切换 | 8 | 让左栏选择的主效果变为 III 级 |

规则细节：

- 最多选择 **1 个左栏效果 + 1 个右栏效果**；两栏的已选状态在两个页面之间共享。
- 第二页左栏按原版第一页的居中行布局排列：5 级“幸运”单独一行，7 级“村庄英雄 / 飞行”两个按钮并排居中，8 级“真实力量”单独一行。
- 第二页右栏的 `III` 与第一页右栏的 `II` 是同一个右栏槽位的不同模式，不能同时选中；它们可以配合任意一页的主效果，包括 `幸运 II`、`村庄英雄 III`、`飞行 II`、`飞行 III`、`力量 III`、`真实力量 III` 等。
- 选择生命恢复或饱和不会改变左栏主效果的 I 级；选择 `II`/`III` 则是提升当前左栏主效果的等级。因此：
  - 左栏选飞行、右栏选第一页 `II` → **飞行 II**；
  - 左栏选力量、右栏选第二页 `III` → **力量 III**；
  - 左栏选真实力量、右栏选第二页 `III` → **真实力量 III**；
  - 左栏选幸运、右栏选饱和 → **幸运 I + 饱和 I**；
  - 生命恢复和饱和只出现在右栏；选择它们时，左栏主效果与右栏辅助效果各自以 I 级独立生效。
- 更换左栏主效果时，会清空已选的 `II`/`III` 增幅（与原版更换主效果时清空 `Level II` 的行为一致），但会保留生命恢复或饱和这类独立右栏效果。想组合 `飞行 + II`，先选飞行再点 `II` 即可。
- 所有翻页、选页、取消都不会修改服务器上的信标选择；只有点击确认才会把两栏选择一次性发给服务端并消耗 1 个原版信标付款物品。
- 服务端会按当前等级重新校验。等级不足的按钮显示为灰色禁用状态；已选但暂时被锁定的第二页新效果在降低底座后不会继续生效，底座恢复后会重新生效。第一页的五个原版主效果若在金字塔降低前已经选中，则按原版行为继续保留生效。
- 当信标总等级 **小于等于 4 级**时，第二页所有新效果与第二页右栏均未解锁，第一页按钮、解锁顺序、付款和效果组合与原版一致；只有范围按上面的新公式变大（若存在额外等级）。

![6 级时第二页的锁定状态](verification/page2-level6-locked.png)

![第一页选择生命恢复，第二页已选择的飞行在翻页后仍保留](verification/page1-regen-with-flight.png)

### 界面中的金字塔材质图标

界面顶部两栏里的金字塔插图现在不再使用背景图里烘焙的绿色版本，而是由独立透明图标绘制。图标的尺寸为 25×22 像素，金顶、光柱像素和各材质的明暗织纹均沿用原版风格。

| 位置 | 图标文件 | 含义 |
| --- | --- | --- |
| 第一页左列 | `iron_fill1.png` / `iron_fill2.png` / `iron_fill3.png` | 原版 1/2/3 层填充位置，绿色改为铁块银白，灰绿空层保持不变 |
| 第一页右栏 | `iron_fill4.png` | 4 层全部填充的铁块金字塔（4 级） |
| 第二页“幸运”左侧 | `emerald_level5.png` | 四层全绿宝石（5 级） |
| 第二页“村庄英雄 / 飞行”这一行左侧 | `netherite2_diamond2_level7.png` | 上两层下界合金紫灰、下两层钻石蓝（7 级）；该行两个按钮共用这一行的等级图案 |
| 第二页“真实力量”左侧 | `netherite_level8.png` | 四层全下界合金（8 级） |
| 第二页“饱和”上方 | `diamond_level6.png` | 四层全钻石蓝（6 级） |
| 第二页“III”上方 | `netherite_level8.png` | 与真实力量左侧相同的全下界合金图标（8 级） |

- 第二页右侧两枚独立图标分别位于按钮正上方，相对面板左上角的坐标是 **X=142、Y=21**（饱和）与 **X=166、Y=21**（III），比最初 mockup 各左移了 1 像素以获得视觉居中。
- 图标文件都保存在 `src/main/resources/assets/strongerbeacon/textures/gui/sprites/container/beacon/pyramids/`，打包进 JAR 的同一路径下。客户端通过 `BeaconPyramidSprite` 枚举直接按名称取用；以后新增页面只需复用该枚举和对应 PNG。
- 第一页的银白铁块灰阶、钻石蓝灰阶与下界合金紫灰灰阶分别沿用原版绿宝石的 5 级明暗位置，以保留砖块颗粒；空层继续使用原版灰绿色。
- 设计过程与透明图标原稿保存在 [`pyramid-icon-previews/`](pyramid-icon-previews/README.md)。

## 功能四：自定义“飞行”效果

`strongerbeacon:flight` 是注册在 `MobEffect` 注册表中的正常状态效果，因此信标、命令 `/effect`、牛奶桶、死亡清除、HUD 与效果同步都能识别它。

| 效果等级 | 名称 | 生存/冒险行为 | 飞行速度 |
| --- | --- | --- | --- |
| I | 飞行 | 允许双击空格切换创造式飞行，可正常行走，也可以悬停/升降；效果期间不受摔落伤害 | 与创造飞行相同 |
| II | 飞行 II | 同上 | 水平与垂直飞行速度变为 1.5 倍 |
| III | 飞行 III | 同上 | 水平与垂直飞行速度变为 2.0 倍 |
| 高于 III | 飞行 IV+ | 同上 | 封顶为 2.0 倍 |

实现细节：

- 信标在 **7 级**时解锁“飞行”；第一页的 `II` 可以让它变成飞行 II（7 级即可），第二页的 `III` 需要 8 级才能变成飞行 III。
- 获得效果时，服务端为生存/冒险玩家授予创造式飞行权限并同步到客户端，所以双击空格、行走、悬停和升降直接沿用原版创造飞行逻辑，不需要重写移动系统。
- 效果期间 `LivingFallEvent` 会被取消，同时原版“可飞行则不受摔落伤害”的判定也保留，确保生存玩家不会摔伤。
- 效果结束、被牛奶清除、死亡清除或手动移除时，由本模组授予的“可飞行”会被撤销并强制停止飞行；玩家原本的创造/旁观模式能力不会被本模组关闭。
- 飞行 II/III 的倍率同时作用于：
  - 水平飞行：`Player#getFlyingSpeed` 的返回值（飞行的水平移动、冲刺的 2 倍基准仍保留）；
  - 垂直飞行：客户端 `LocalPlayer.aiStep` 中“空格上升 / Shift 下降”调用的 `addDeltaMovement` 的 Y 分量。
- 水平与垂直使用同一倍率函数；等级超过 III 时与 III 相同。
- 效果图标位于 `assets/strongerbeacon/textures/mob_effect/flight.png`，是一对展开的白色/青色翅膀：

![HUD 中的飞行 III 图标](verification/hud-flight-iii-icon.png)

## 功能五：真实力量（True Strength）

`strongerbeacon:true_strength` 是新增的非原版主效果，在信标 **8 级**时于第二页左栏第三行解锁，正好位于原先“飞行”所在的位置；它不替换原版力量。信标中可选择真实力量 I、II、III。

- 图标直接采用 **Java 1.7 时期的力量效果精灵图**（18×18，保留原始配色、形状、透明边缘与黑色描边）；仅将提供的 180×180 十倍最近邻放大图无损还原到 18×18 的游戏贴图尺寸，不修改颜色、不增加血滴或其他装饰。资源文件：`assets/strongerbeacon/textures/mob_effect/true_strength.png`。
- 真实力量与原版力量作用于同一个 `ATTACK_DAMAGE` 属性，因此属于同一类伤害增益结算：
  - 原版力量是 `ADD_VALUE` 固定加值（每级 +3 攻击伤害），虚弱等固定加值也在这一阶段结算；
  - 真实力量是 `ADD_MULTIPLIED_TOTAL` 总倍率，属性系统保证它在固定加值之后结算，不受两个效果添加先后顺序影响；
  - 因此在同时拥有原版力量与真实力量时，总是先结算原版力量，再以真实力量的倍率结算。
- 计算公式：

```text
真实力量加成前的攻击伤害 = x
真实力量等级 = t（I = 1，II = 2，III = 3）
加成后的攻击伤害 = (1 + 1.3 × t) × x
```

| 真实力量等级 | 对 x 的倍率 | 示例：原版力量 I 后 x = 基础攻击伤害 + 3 |
| --- | ---: | --- |
| I | ×2.3 | `(基础攻击伤害 + 3) × 2.3` |
| II | ×3.6 | `(基础攻击伤害 + 3) × 3.6` |
| III | ×4.9 | `(基础攻击伤害 + 3) × 4.9` |

真实力量提升的是攻击伤害属性，随后的攻击冷却、暴击、附魔和护甲减伤等原版步骤照常进行。信标中最高为 III 级；命令给予更高等级时按同一公式线性增长（IV 级为 ×6.2）。它可与第一页的 `II`、第二页的 `III` 组合成真实力量 II/III。

图标预览（左：提供的 Java 1.7 力量精灵图；右：无损缩回 18×18 后的实际游戏贴图）：

![Java 1.7 力量精灵图与缩回 18×18 后的真实力量图标](verification/true-strength-icon-preview.png)

HUD 中的真实力量 III 图标：

![HUD 中的真实力量 III 图标（采用 Java 1.7 力量精灵图）](verification/hud-true-strength-iii-icon.png)

## 数据与兼容

- 不替换 `Blocks.BEACON`、`BlockEntityType.BEACON` 或 `MenuType.BEACON`；`/setblock`、命令、其他模组的信标相关逻辑仍能识别原版信标。
- 基础等级仍写入原来的 `levels` 字段；额外的四分之一级不写 NBT，而是在原版每 80 刻重算柱子时从实际金字塔重新计算，避免与方块状态脱节。
- 右栏模式保存为 `strongerbeacon:right_mode`（0 无、1 生命恢复、2 饱和、3 II、4 III）。主效果与右栏派生的辅助效果仍写入原版 `primary_effect` / `secondary_effect`，便于旧 NBT 迁移。
- 旧版仅有两个效果字段的 NBT 会自动迁移：`secondary == primary` 推断为 `II`，生命恢复推断为生命恢复，空值推断为无右栏效果。
- 在隔离测试实例中带着本实例现有的 19 个启用模组运行通过，包括 AnvilCraft、BubbleWorld、JEI、Sophisticated 系列等；没有观察到加载或运行冲突。
- 测试用模组 `qa-src/` **不会**打进正式 JAR，只用于验证。

## 翻译与资源包

- 当前游戏运行时读取标准 JSON 语言文件：`assets/strongerbeacon/lang/en_us.json` 与 `zh_cn.json`。
- 为方便查看和编辑非原版效果 `strongerbeacon:flight`、`strongerbeacon:true_strength` 以及自定义界面字符串，`assets/strongerbeacon/lang/` 下同时保留了旧式纯文本模板 `en_us.lang` 与 `zh_cn.lang`。其中包含 `effect.strongerbeacon.flight`、`effect.strongerbeacon.true_strength`、`gui.strongerbeacon.*` 与 `tooltip.strongerbeacon.requires_level` 等键。
- Minecraft 26.4.1 的资源包加载器实际读取 `.json`；`.lang` 文件仅作翻译编辑和旧式翻译工具参考。制作资源包修改翻译时，请在资源包中提供对应的 JSON 文件，例如 `assets/strongerbeacon/lang/zh_cn.json`（或其他语言代码），覆盖同名文件即可。

## 构建

从实例根目录运行：

```powershell
powershell -ExecutionPolicy Bypass -File .\StrongerBeacon\build.ps1
```

默认使用本机 NeoForge 26.4.1.7-beta 依赖与 Java 25，输出到 `StrongerBeacon/dist/`。可通过 `-JdkBin`、`-LibrariesDirectory`、`-OutputDirectory` 覆盖路径。构建脚本会清空并重建 `StrongerBeacon/build/classes`，不会修改任何已有模组或存档。

当前交付 JAR 的 SHA-256：

```text
E43F3C0A449B876406FADC56E6F1A0806308D470BDFD7EACDC35B0C3D53278CF
```

测试模组可另行构建（需要先构建正式 JAR）：

```powershell
powershell -ExecutionPolicy Bypass -File .\StrongerBeacon\qa-build.ps1
```

## 代码结构

| 路径 | 作用 |
| --- | --- |
| `src/main/java/com/strongerbeacon/StrongerBeacon.java` | 模组入口，注册效果、网络与事件 |
| `src/main/java/com/strongerbeacon/StrongerBeaconEffects.java` | 注册 `strongerbeacon:flight` 与 `strongerbeacon:true_strength`，并提供规范注册表 Holder 查询 |
| `src/main/java/com/strongerbeacon/beacon/RightMode.java` | 右栏模式及解锁阈值 |
| `src/main/java/com/strongerbeacon/beacon/StrongerBeaconRules.java` | 整层最低档加成、等级校验、范围、持续时间与效果施加 |
| `src/main/java/com/strongerbeacon/beacon/StrongerBeaconDataAccess.java` | 信标菜单三槽数据桥 |
| `src/main/java/com/strongerbeacon/effect/FlightMobEffect.java` | 自定义飞行效果本体 |
| `src/main/java/com/strongerbeacon/effect/TrueStrengthMobEffect.java` | 真实力量效果本体与攻击伤害总倍率修饰符 |
| `src/main/java/com/strongerbeacon/flight/FlightManager.java` | 生存飞行权限、自动停止、摔伤免疫与速度倍率 |
| `src/main/java/com/strongerbeacon/network/StrongerBeaconNetwork.java` | 确认双向包的服务端校验与提交 |
| `src/main/java/com/strongerbeacon/client/StrongerBeaconScreen.java` | 两页信标界面、翻页、跨页选择与所有按钮 |
| `src/main/java/com/strongerbeacon/client/BeaconPyramidSprite.java` | 独立金字塔材质图标的名称枚举与 1:1 绘制方法，供以后新增页面复用 |
| `src/main/java/com/strongerbeacon/client/StrongerBeaconClient.java` | 打开原版信标界面时替换为两页界面 |
| `src/main/java/com/strongerbeacon/mixin/BeaconBlockEntityMixin.java` | 等级读取、NBT、数据桥和效果施加接入 |
| `src/main/java/com/strongerbeacon/mixin/BeaconMenuMixin.java` | 菜单三槽数据布局与原有网络路径兼容 |
| `src/main/java/com/strongerbeacon/mixin/PlayerFlightSpeedMixin.java` | 水平飞行速度倍率 |
| `src/main/java/com/strongerbeacon/mixin/LocalPlayerFlightSpeedMixin.java` | 客户端垂直飞行速度倍率 |
| `src/main/resources/assets/strongerbeacon/` | 中英文 JSON 语言文件与 `.lang` 翻译模板、翅膀效果图标、Java 1.7 力量精灵图（真实力量）、翻页箭头、8 枚独立金字塔材质图标与模组图标 |

## 实机验证

验证环境：Minecraft 26.4.1、NeoForge 26.4.1.7-beta、Java 25.0.1，隔离客户端实例，使用现有启用模组副本；界面套件以 `lang:en_us` 运行。

### 逻辑自动测试：197 项通过，0 项失败

完整记录：[v1.0.1-logic-qa.txt](verification/v1.0.1-logic-qa.txt)

覆盖：

- 铁、金、绿宝石、钻石、下界合金整层；混合层取最低档（铁+绿宝石+钻石 → +0，钻石+下界合金 → +0.5，钻石+绿宝石 → +0.25）；缺失层/打孔；3 层下界合金；小数等级；
- 各级别实际半径边界（50/82/114/178 格）与小数半径；
- 4 级及以下原版按钮阈值、生命恢复、II 增幅、旧网络包路径、保留旧主效果的原版边界；
- 5 级幸运、6 级饱和、7 级村庄英雄/飞行（7.0 级混合底座）、8 级真实力量与 III 增幅；非法选择拒绝并保留付款；
- 真实力量伤害验证：与原版力量同时生效时，力量 +3 固定攻击伤害先结算，真实力量 I/II/III 分别把该值乘以 2.3 / 3.6 / 4.9；先施加真实力量再施加力量也得到相同结果；
- 跨等级锁定：降低底座后新效果不生效，恢复底座后重新生效；选择本身不丢失；
- 世界真实 80 刻刷新路径施加效果，而不只是直接调用规则；
- 选择 NBT 往返、旧 NBT 推断、主效果与右栏派生字段一致；
- 飞行权限授予/撤销（服务端和客户端）、停止飞行、摔伤免疫、水平速度五档倍率，包括高于 III 的封顶；
- 进入测试的客户端 Mixin 全部应用成功，无注入错误。

### 界面自动测试（英文环境）：56 项通过，0 项失败

完整记录：[v1.0.1-ui-qa.txt](verification/v1.0.1-ui-qa.txt)

覆盖：

- 原版 `BeaconScreen` 被两页界面替换，6 级时第二页的村庄英雄/飞行/真实力量/III 禁用、幸运/饱和可用；
- 第一页原版五个主效果全部可用，向下翻页与页码状态；
- 第二页沿用原版第一页的居中行布局：单按钮行居中，7 级的村庄英雄与飞行并排位于同一行；
- 英文环境（`en_us`）专项检查：当前语言确认为英文；标题、左右栏标签、页码、所有可见按钮文字和提示中均不含中日韩字符；`Flight`、`True Strength`、`Hero of the Village`、等级需求提示与 `True Strength III` 均显示为英文；
- 第一页选择力量 + II，翻到第二页后两栏原选择保持不变；
- 第二页选择飞行或真实力量会清空旧的 II（与换主效果的原版规则一致）；取消/翻页都不会提交或消耗付款；
- 第一页选择生命恢复、第二页选飞行，再跨页选择 II、III，最终确认 `飞行 + III`；选择真实力量后跨页选择 III，最终确认 `真实力量 + III`；
- 真实 C2S 确认包往返：服务端校验并保存 `真实力量 + III`、消耗付款、关闭界面，下一个 80 刻周期施加真实力量 III；
- 7 张英文环境游戏内截图（见 `verification/en_us/`），覆盖第一页、第二页新布局、第二页真实力量 III 与 6 级锁定状态，以及 HUD 中的 Java 1.7 力量图标；原有中文界面截图保留在 `verification/`。

![英文界面：第二页真实力量 III](verification/en_us/page2-true-strength-iii.png)

### 真实键盘飞行验收：通过（v1.0.0 记录）

记录：[v1.0.0-manual-flight.txt](verification/v1.0.0-manual-flight.txt)

在真实客户端窗口、游戏处于前台、中文输入法切换到英文状态后，使用桌面系统键盘输入进行验收（Windows 11；测试玩家为生存模式，施加与信标相同的 `strongerbeacon:flight` III）。关键过程：

| 日志采样 | 真实输入 | 结果 |
| --- | --- | --- |
| sample 68 → 69 | 双击空格 | `flying=false → true`，`onGround=true → false`，Y `240.0 → 242.60` |
| sample 69 → 70 | 按住空格上升 | Y `242.60 → 248.54` |
| sample 70 → 71 | 按住 `W` 前进 | Z `500.5 → 504.7`，同时上升至 Y `252.65` |
| sample 71 → 72 | 按住 `Shift` 下降 | Y `252.65 → 244.77`（下降约 7.9 格） |
| sample 73 | 下降到平台边缘并落地 | `flying=false`、`onGround=true`、`mayfly=true`，效果仍在——落地停飞遵循原版行为 |
| sample 83 → 84 | 再次双击空格起飞并悬停 | `flying=true`，保持 Y 约 `251.62` |
| sample 113 → 114 | 测试器移除飞行效果 | `flying=false`、`mayfly=false`、效果消失；玩家从 Y `251.62` 落到 `242.0` 并受到摔落伤害（生命 20 → 14，随后恢复），证明效果结束时飞行自动停止、摔落免疫随效果结束 |

实测中发现中文输入法会吞掉 `W` 和 `Shift`；切换到英文输入状态后两者均正常生效，这也解释了之前在中文输入法下的失败。截图如下（窗口截图包含标题栏，HUD 右上角为自定义翅膀图标）：

![真实双击空格起飞后悬停，HUD 显示翅膀图标](verification/manual-flight-takeoff.png)

### 未完成的验证项

- 未单独搭建专用服务器（dedicated server）做联机验收。本机实例只有客户端安装；尝试直接用现有客户端库启动 FML 专用服务端入口时，FML 在安装/版本校验阶段就退出（尚未进入模组加载），当前也无法连接 NeoForge 下载源来安装服务端。现有验证为单人集成服务端 + 真实客户端界面、网络往返和真实键盘输入。

界面截图均由测试客户端在真实游戏内渲染后截取（854×480 窗口、GUI 缩放 2），裁到完整 230×219 界面面板后用最近邻放大 2 倍以方便查看；裁去了面板外的聊天、通知和 JEI 叠加层，未修改面板像素内容。真实键盘验收截图是未裁切的客户端窗口截图。
