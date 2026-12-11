# Some Interesting 项目现状说明

- 生成日期：2026-12-11
- 对应分支：`branch26.4`（Minecraft 26.4）
- 用途：帮助重新熟悉项目的人快速建立整体认识；配合 `docs/FUNCTIONAL_SPEC.md`（玩法规格）、`docs/DESIGN.md`（设计意图）、`docs/FIX_LOG_2026-12-11.md`（本次修改记录）阅读。

## 1. 一句话概括

这是一个 Fabric 装备成长模组：每件原版或模组装备都有一个"熟练度组件"，玩家通过实际使用（攻击、挖掘、射击、格挡、受伤、飞行、钓鱼等）累积计数，到达阈值后升级为 粗通 → 精通 → 灵魂相通，逐级提升耐久上限、伤害、挖掘效率等属性；灵魂相通的物品可以用"绑定粉"绑定，之后在专用界面里花材料重新合成一件满耐久副本；另有一个"升锻台"方块，用材料把工具升级到更高材质等级。

## 2. 构建与运行

| 项目 | 值 |
| --- | --- |
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 |
| Fabric Loom | 1.20.0-alpha.37 |
| Fabric API | 0.169.3+26.4 |
| Java | 25（`JAVA_HOME` 必须指向 JDK 25，JDK 21 会在依赖解析阶段失败） |
| Gradle | 9.9 |
| 模组版本 | beta-0.3.3 |

```bash
export JAVA_HOME="C:/Program Files/Java/jdk-25.0.3"
./gradlew build          # 打包到 build/libs/
./gradlew runClient      # 开发客户端
```

四个分支对应四个 MC 版本：`master`=26.1.1、`branch26.2`=26.2、`branch26.3`=26.3、`branch26.4`=26.4（当前活跃分支）。四个版本的 API 差异主要在于渲染、输入、方块声音、槽位与菜单注册（见 `AGENTS.md`）。

## 3. 目录结构

```
some-interesting-26.1.1/
├── AGENTS.md                      # 给 AI/协作者的工程约定（已按 26.4 现状更新）
├── build.gradle / settings.gradle / gradle.properties
├── gradle/wrapper/
├── .github/workflows/             # build.yml（PR 构建）、release.yml（tag 发布）
├── docs/
│   ├── FUNCTIONAL_SPEC.md         # 玩法规格与验收清单
│   ├── DESIGN.md                  # 设计意图
│   ├── CODE_REVIEW_2026-12-11.md  # 代码审查报告（26 项）
│   └── FIX_LOG_2026-12-11.md      # 本次修复记录
└── src/
    ├── main/java/com/chara/some_interesting/   # 共通逻辑（服务端权威）
    ├── main/resources/                          # 资源、数据包、mixin 配置
    ├── client/java/com/chara/some_interesting/  # 客户端界面与按键
    └── client/resources/                        # 客户端 mixin 配置
```

### 3.1 服务端与共通代码（`src/main/java`，约 4.3k 行）

| 文件 | 行数 | 职责 |
| --- | --- | --- |
| `SomeInteresting.java` | 131 | 模组入口：注册方块实体类型、调用各子系统初始化、给 10 种树叶加食物属性（金合欢额外中毒） |
| `ModItems.java` | 141 | 物品注册、创造模式标签页（绿宝石工具一套 + 无用物品 + 跳跃苹果 + 升锻台 + 绑定粉） |
| `ModBlocks.java` | 67 | 升锻台方块与方块实体类型注册 |
| `GuiditeArmorMaterial.java` | 76 | 绿宝石盔甲材质与四件套注册 |
| `BindingStoneItem.java` | 151 | 绑定粉：三个数据组件（`soul_bound`/`bind_time`/`favorited`）、绑定流程、`isSoulbound` 判定 |
| `BoundItemStorage.java` | 180 | 玩家绑定物品表 + NBT 手工读写（非 SavedData），原子保存、损坏文件隔离 |
| `ModNetworking.java` | 93 | 4 个自定义包注册与处理器、加入时同步、服务器生命周期钩子 |
| `BoundItemsSyncPayload.java` / `OpenSoulBindingPayload.java` / `SelectBoundItemPayload.java` / `ToggleFavoritePayload.java` | 20~26 | 包定义（S2C 同步、C2S 打开界面/选中/收藏） |
| `Blocks/UpgradeForgeTableBlock.java` | 41 | 升锻台方块：`newBlockEntity`、右键打开菜单 |
| `ModBlockEntities/UpgradeForgeTableEntity.java` | 89 | 升锻台方块实体：11 格容器、NBT 存取、`setChanged`、移除时掉落内容物 |
| `ModBlockEntities/ImplementedContainer.java` | 68 | `Container` 的默认实现（getItem/setItem/removeItem/clearContent） |
| `Menu/ForgeRecipe.java` | 65 | 升锻台配方的"材料位置 + 来源工具 + 目标产物"三元组匹配 |
| `Menu/UpgradeForgeTableMenu.java` | 285 | 升锻台菜单：槽位布局、配方表（工具链 + 盔甲链）、结果计算、材料消耗 |
| `Menu/SoulBindingMenu.java` | 161 | 绑定界面菜单：3×3 合成格、原版配方匹配、满耐久副本产出、取走后消耗绑定记录 |
| `Menu/ModMenuType.java` | 22 | 两个菜单类型的注册 |
| `config/ModConfig.java` | 290 | 16 组装备配置（阈值、耐久倍率、各类加成），Gson 直接反射读写 |
| `config/ModConfigLoader.java` | 127 | 配置加载/保存/校验（越界回退默认值、非法文件改名为 `.invalid`） |

### 3.2 事件回调（`EventCallBack/`）

| 文件 | 覆盖的装备 | 触发来源 |
| --- | --- | --- |
| `AttackEvent.java` (440) | 剑、重锤、斧、三叉戟（近战） | `AttackEntityCallback` |
| `BreakEvent.java` (393) | 镐、斧、铲、锄 | `PlayerBlockBreakEvents` |
| `RightEvent.java` (204) | 锄（耕地）、打火石 | `UseBlockCallback` |
| `RangedEvent.java` (180) | 三叉戟（投掷）、弩、弓（升级流程 `processBowUpgrade`/`processCrossbowUpgrade`） | `UseItemCallback` + 弹射物回调 |
| `ArmorEvent.java` (208) | 四件护甲、盾牌 | 每 tick 比较生命值 / 盾牌耐久 |
| `ElytraEvent.java` (88) | 鞘翅 | 每 tick 统计飞行时间（每 20 tick 记 1 次） |
| `ShearsEvent.java` (106) | 剪刀 | 对实体右键 |

`AttackEvent` 同时是公共工具库：`upgrade_text()`（聊天提示）、`out_sound()`（升级音效）、`Attack_damage_add()`（属性修饰符）、`copy_original_data()`、`is_Crit()`、`get_name()`、`grantAdvancement()`。所有升级流程都调用这些方法，改动它们会影响全部 16 种装备。

### 3.3 Mixin（`mixin/`）

| 文件 | 注入目标 | 作用 |
| --- | --- | --- |
| `ArrowDamageMixin` + `ArrowDamageAccessor` | `Projectile.applyOnProjectileSpawned` | 按发射武器（弓/弩/三叉戟）的熟练度放大箭矢基础伤害；弓、弩在此计数 |
| `FishingMixin` + `FishingHookAccessor` | `FishingHook.<init>` / `retrieve` | 调整诱饵速度与幸运值；只在真正钓到东西（`retrieve` 返回值 > 0）时计数 |
| `SpearMixin` | `Item.postHurtEnemy` | 长矛命中后计数（归因最准确的写法，可作为其他近战改法的模板） |
| `ElytraSpeedMixin` | 鞘翅飞行 | 按熟练度提升飞行速度 |

### 3.4 客户端（`src/client/java`）

| 文件 | 职责 |
| --- | --- |
| `SomeInterestingClient.java` | 客户端入口：注册菜单界面、按键、配置界面 |
| `client/ModKeyBindings.java` | K 键（默认 `KEY_K`）打开绑定界面 |
| `client/ClientBoundItemData.java` | 服务端下发的绑定列表缓存 |
| `client/ModMenuIntegration.java` / `client/ModConfigScreen.java` | Cloth Config 配置界面（**只改本机配置**，专用服务器无效） |
| `Screens/SoulBindingScreen.java` | 绑定界面：左侧列表（收藏置顶/滚动/选中高亮/绑定时间）、右侧合成格 |
| `Screens/UpgradeForgeTableScreen.java` | 升锻台界面（沿用原版工作台贴图，仅槽位重排） |

### 3.5 资源与数据包

```
assets/some-interesting/
├── blockstates/ models/ items/ textures/     # 升锻台（方块模型）、13 个物品模型、绿宝石盔甲穿戴贴图
├── equipment/emerald.json                    # 盔甲穿戴层定义
├── lang/{en_us,zh_cn,zh_tw,ja_jp}.json       # 各 373 个键，已对齐
├── icon.png                                  # 模组图标
└── loot_table/blocks/upgrade_forge_table.json  # 空文件，位置也不对（保留未删，见第 6 节）

data/some-interesting/
├── advancement/{root,proficiency/*,side/*}.json   # 进度树
├── loot_table/blocks/upgrade_forge_table.json     # 真正的方块掉落表
├── recipe/{binding_stone,upgrade_forge_table}.json
└── tags/item/emerald_repair_tag.json              # 绿宝石修复材料标签
```

## 4. 三条主数据流

### 4.1 熟练度升级（以剑为例）

```
玩家左键攻击生物
  → AttackEntityCallback（服务端，world.isClientSide() 为假）
  → 读 SwordsEnhanceComponent(normal_count, super_count, adept, sync, soulbound)
  → 暴击则 super_count+1，否则 normal_count+1，写回组件
  → 判定阈值（config.sword.adeptNormal/adeptSuper 等）
  → 到阈值：置标志位 → 耐久上限 ×倍率 → 修复费用清零 → 重建属性修饰符
  → out_sound + upgrade_text（4~5 行聊天提示）+ 授予进度
```

所有装备都是这套流程的复制品，16 种装备 × 3 个等级 ≈ 数十份重复代码（审查文档 C5）。修改阈值或提示格式时，必须同步检查 16 个组件与 4 个语言文件。

### 4.2 灵魂绑定

```
主手绑定粉 + 副手灵魂相通物品，右键
  → 副手物品打上 soul_bound / bind_time
  → BoundItemStorage.addBoundItem(玩家键, 物品副本)
  → syncBoundItems 推送整份列表到客户端
K 键 → OpenSoulBindingPayload → 打开 SoulBindingMenu
  → 选中条目（SelectBoundItemPayload）→ 3×3 放原版配方材料
  → slotsChanged 用 RecipeManager 匹配，产物 = 选中物品的满耐久副本
  → 取出产物：删除该绑定记录、清空选中、重新同步
```

玩家键：正版验证用 UUID，离线模式用玩家名（`BoundItemStorage.getPlayerKey`）。存档文件：`<世界>/data/some_interesting_bound_items.nbt`。

### 4.3 升锻台

```
右键方块 → UpgradeForgeTableMenu（11 格容器：0-8 材料、9 工具、10 结果）
  → 每次槽位变化重算结果：ForgeRecipe 逐个匹配（材料位置 + 来源物品 + 目标物品）
  → 取出结果：材料每格 -1、工具 -1，结果槽清空
  → 方块被破坏：preRemoveSideEffects 先把结果槽清空，再把其余内容物掉落
```

配方是硬编码的（`UpgradeForgeTableMenu.createRecipes()`），不是数据包，所以不能通过 JSON 增改。

## 5. 关键状态存在哪里

| 状态 | 载体 | 备注 |
| --- | --- | --- |
| 熟练度计数 / 等级 | 物品的 `DataComponentType` | 随物品保存，物品丢失即丢失；组件字段名不可改，否则老存档解码失败 |
| 绑定 / 绑定时间 / 收藏 | 物品组件 + `BoundItemStorage` | 存储里保存的是副本，组件变化不会回写原物品 |
| 绑定列表 | `data/some_interesting_bound_items.nbt` | 手工 NBT，临时文件 + 原子替换 |
| 冷却（已移除） | 旧字段 `__cooldowns__` | 现在读取时跳过，不再写入；保留是为了兼容老存档 |
| 配置 | `config/some-interesting.json` | 客户端本地文件；服务端用自己的那份 |
| 鞘翅飞行计时 / 护甲血量基线 / 盾牌耐久基线 | 内存 Map（`UUID` → 状态） | 玩家断线时清理，重启丢失（重新累计，影响极小） |

## 6. 已知限制与未处理项

| 项 | 现状 | 影响 |
| --- | --- | --- |
| B1 升级提示键 | 已核实**不存在**该问题：所有调用都传字面量 `"max_level"`，键都存在 | 无需修改；`next_goal` 键已补齐，将来做"下一级目标"提示可直接用 |
| B4 判定物品与修改物品不一致 | 保留未改（主手判定 + 主手读写，副手攻击的极少场景） | 副手持剑攻击时计数会记到主手物品上 |
| B6 配置界面只改客户端 | 保留未改（服务端尚未适配） | 专用服务器上客户端配置不生效 |
| C4 计数时机 | 暴击判定已加蓄力门槛（`getAttackStrengthScale > 0.9`）；斧/三叉戟近战、锄/打火石/剪刀仍在"尝试动作"时计数 | 快速空挥会多计；要彻底修需改用 `Item.postHurtEnemy` 或成功返回路径注入 |
| C5 升级逻辑重复 | 未重构（约 20 处重复） | 改一处易漏其他，是后续最大的维护成本 |
| C7 自动化测试 | 无 `src/test` | 语言键一致性、配方匹配等只能手工验证 |
| 配置线程共享 | 未处理 | 客户端界面保存时与服务端读取存在理论竞态 |
| 绑定配方输入校验 | 只校验"原版配方产物与选中物品是同一物品" | 具体材料由原版配方决定，未额外限制材料来源 |

## 7. 资源现状（未删除，仅登记）

| 资源 | 情况 | 说明 |
| --- | --- | --- |
| `assets/some-interesting/loot_table/blocks/upgrade_forge_table.json` | 0 字节，且位置错误（应在 `data/`） | 真正的掉落表在 `data/` 下，这个空文件不影响运行 |
| `textures/item/upgrade-forge_table.png` | 无模型引用 | 物品模型指向方块模型，这张贴图目前用不到 |
| `models/item/binding_stone.json` | 贴图借用 `item/useless_item` | 占位，等专用贴图 |
| `screen.some-interesting.cooldown` 语言键 | 冷却机制移除后不再使用 | 四个语言文件里都还留着，可复用 |
| `fabric.mod.json` 的 `contact` | 指向 Fabric 示例仓库 | 元数据，建议改成项目仓库地址 |

除以上条目外，所有 `models/`、`textures/`、`equipment/` 文件都被正常引用。

## 8. 修改时的建议顺序

1. 先 `./gradlew build` 确认基线可编译。
2. 改数值/文案：只动 `ModConfig` 默认值 + 4 个语言文件。
3. 改升级流程：改一处后，用 `grep -rn "<type>.<tier>"` 找到同类型的其他副本，避免只改一半。
4. 改存档结构：注意 `BoundItemStorage` 的键名与组件字段名都是兼容性契约。
5. 每次改动后至少在开发客户端里跑一遍：升锻台存取 → 绑定→复制→再绑定 → 触发一次升级。
