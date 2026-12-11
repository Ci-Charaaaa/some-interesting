# Some Interesting 代码审查与优化执行文档

> **状态更新（2026-12-11 晚）**：本报告中的修复项已按用户反馈处置，结果见 `docs/FIX_LOG_2026-12-11.md`。其中 **B1 经复核不成立**（所有调用都传字面量 `"max_level"`，不存在缺键路径）；B4、B6、C5、C7 保留未改；A2 的实际修复改用 26.4 的 `BlockEntity.preRemoveSideEffects`（26.4 已无 `Block.onRemove`）。下文保留原始分析，执行前请先看修复记录。

- 审查日期：2026-12-11
- 审查分支：`branch26.4`（提交 `eb9c5b9`）
- 目标版本：Minecraft 26.4 / Fabric Loader 0.20.1 / Loom 1.20.0-alpha.37 / Java 25
- 审查方式：静态阅读全部 Java 源码、资源 JSON、构建脚本与 CI 配置；对关键结论用 26.4 的 `minecraft-common` jar 做了字节码（`javap`）核实。
- 本文只做分析，**未修改任何业务代码**。本文面向负责执行的 agent，每一条都给出文件定位、修复步骤和验收标准。

## 0. 执行前必读

### 0.1 验证限制

1. **本机无法编译。** 本机默认 Java 为 21，而项目要求 Java 25，`./gradlew build` 在依赖解析阶段即停止。本文所有结论均来自静态阅读和字节码核实，**没有经过编译和游戏内运行验证**。
2. 执行任何修改前，请先在 Java 25 下跑通 `./gradlew build`，建立"修改前可编译"的基线。
3. 标注为"已核实"的结论有代码或字节码证据；标注为"待运行验证"的结论依赖游戏内行为，需要执行者用游戏内测试确认后再改。

### 0.2 优先级定义

| 级别 | 含义 |
| --- | --- |
| P0 | 会造成物品或数据丢失、服务器崩溃 |
| P1 | 功能性错误：玩家可见的错误行为或错误信息 |
| P2 | 健壮性、性能或可维护性缺陷，目前没有直接暴露但容易在改动后出问题 |
| P3 | 清理、一致性、文档类问题 |

### 0.3 执行约定

- 每个批次独立提交，批次内每个条目可以单独回滚。
- 语言文件四个（`zh_cn`、`en_us`、`zh_tw`、`ja_jp`）必须同步修改。
- 改动事件计数逻辑时，必须同时检查 16 个 `*EnhanceComponent` 的提示文本是否仍然与实际阈值一致。
- 不要改动 `DataComponentType` 的 Identifier 和 Codec 字段名，否则玩家存档中的物品数据会解码失败。

## 1. 问题总览

| ID | 级别 | 类别 | 位置 | 问题 |
| --- | --- | --- | --- | --- |
| A1 | P0 | 数据丢失 | `ModBlockEntities/ImplementedContainer.java:68-70` | 升锻台内物品不会被保存到存档 |
| A2 | P0 | 数据丢失 | `Blocks/UpgradeForgeTableBlock.java` | 破坏升锻台时内部物品直接消失 |
| A3 | P1 | 数据丢失 | `BoundItemStorage.java:76-166` | 绑定存档非原子写入，损坏后无法恢复 |
| A4 | P1 | 数据丢失 | `BoundItemStorage.java:138` | 冷却表解析未捕获异常，可能导致服务器启动失败 |
| B1 | P1 | 功能错误 | `EventCallBack/AttackEvent.java:375-378` | 升级提示最后一行显示原始翻译键 |
| B2 | P1 | 资源 | `lang/zh_cn.json`、`lang/zh_tw.json` | 语言键缺失，部分文本显示原始键 |
| B3 | P1 | 功能错误 | `component/Bow/Crossbow/ElytraEnhanceComponent.java` | 提示文本写死数值，鞘翅默认就错了十倍 |
| B4 | P1 | 功能错误 | `EventCallBack/AttackEvent.java:43-45、126-128、209、301` | 判定的物品与被修改的物品不一致 |
| B5 | P1 | 健壮性 | `config/ModConfigLoader.java`、`ModConfig.java` | 配置缺少校验，异常值会写入存档中的物品 |
| B6 | P1 | 误导 | `client/ModConfigScreen.java:17-23` | 配置界面只改客户端，专用服务器上不生效 |
| C1 | P2 | 逻辑 | `mixin/FishingMixin.java:48-104` | 钓鱼竿每次收竿都计数，空竿也计 |
| C2 | P2 | 逻辑 | `mixin/ArrowDamageMixin.java:42、70` | 弓弩按"当前主手物品"判定，而不是按实际武器 |
| C3 | P2 | 逻辑 | `EventCallBack/ArmorEvent.java:45-65` | 护甲与盾牌计数归因不准确 |
| C4 | P2 | 逻辑 | `EventCallBack/AttackEvent.java:41`、`RightEvent`、`ShearsEvent` | 多处在"尝试动作"时计数，动作失败也计 |
| C5 | P2 | 可维护性 | `EventCallBack/*`、`mixin/*` | 升级逻辑复制了 16 次以上 |
| C6 | P2 | 可维护性 | `Menu/UpgradeForgeTableMenu.java:168-187、210-228` | 材料消耗逻辑重复两份 |
| C7 | P2 | 工程 | 项目根 | 没有任何自动化测试 |
| C8 | P2 | 文档 | `AGENTS.md` | 版本信息与实际分支不符 |
| D1 | P3 | 清理 | `mixin/BlockEntityTypeMixin.java` 等 | 模板残留与死代码 |
| D2 | P3 | 资源 | `assets/` | 空的战利品表文件、未使用贴图 |
| D3 | P3 | 性能 | `AttackEvent.java:412-424` | 属性修饰符重复构建 |
| D4 | P3 | 泄漏 | `EventCallBack/ElytraEvent.java:20` | 飞行计时表在玩家退出后不清理 |
| D5 | P3 | 健壮性 | `ModNetworking.java:80-89` | 收藏包没有校验当前界面 |
| D6 | P3 | 设计 | `Menu/SoulBindingMenu.java:99-107` | 绑定物品可被反复复制，原物品不作废 |

## 2. 详细问题

### A1 升锻台内物品不会保存（P0，已核实）

**位置**：`src/main/java/com/chara/some_interesting/ModBlockEntities/ImplementedContainer.java:68-70`

```java
@Override
default void setChanged() {
}
```

**现象**：往升锻台里放入工具和材料后退出游戏再进入，方块实体里的物品会回滚到上一次因其他原因保存时的状态，通常是空的。

**根因**：
- `ImplementedContainer` 把 `setChanged()` 实现为空。
- `UpgradeForgeTableEntity` 没有覆盖这个方法，所以物品变动时 `BlockEntity.setChanged()` 从未被调用。
- 已用字节码核实：`BlockEntity.setChanged()` 的唯一作用是调用 `Level.blockEntityChanged()`，后者执行 `LevelChunk.markUnsaved()`；而 `ChunkMap.saveChunkIfNeeded()` 在 `chunk.isUnsaved()` 为假时直接跳过保存。
- 因此，只要玩家没有在同一个区块内做其他会标记区块变更的操作，升锻台内的物品就永远不会写入存档。

**同一文件中的连带隐患**：
- `ImplementedContainer.java:64-66` 的 `clearContent()` 直接调用 `getItems().clear()`。对 `NonNullList` 调用 `clear()` 会把列表长度变成 0，之后任何 `getItem(i)` 都会抛 `IndexOutOfBoundsException`。目前没有调用方，属于潜在问题。
- `setChanged()` 为空还跳过了 `updateNeighbourForOutputSignal`，比较器无法读取升锻台状态。影响很小。

**修复步骤**：
1. 在 `UpgradeForgeTableEntity` 中覆盖 `setChanged()`，调用 `super.setChanged()`。
2. 把 `ImplementedContainer.clearContent()` 改为用 `ItemStack.EMPTY` 重新填充，保持列表长度不变。
3. 把 `ImplementedContainer.setChanged()` 的空实现改为调用 `BlockEntity.setChanged()`；或者至少在接口上说明"方块实体实现类必须自行覆盖"。

**验收标准**：
- 放入铁镐和 3 个钻石，退出世界，重新进入，物品仍在。
- 退出前不放置任何方块、不做任何其他操作，用来排除区块被其他原因标记保存的情况。

### A2 破坏升锻台时内部物品丢失（P0，已核实）

**位置**：`src/main/java/com/chara/some_interesting/Blocks/UpgradeForgeTableBlock.java:15-41`

**现象**：升锻台内还留着工具、材料或产物时破坏方块，这些物品全部消失。战利品表 `data/some-interesting/loot_table/blocks/upgrade_forge_table.json` 只掉落方块本身。

**根因**：`UpgradeForgeTableBlock` 继承 `BaseEntityBlock`，但没有覆盖 `onRemove`，方块被移除时没有把容器内容物掉落出来。

**修复步骤**：
1. 覆盖 `onRemove(BlockState, Level, BlockPos, BlockState, boolean)`。
2. 新方块状态与旧状态相同时直接返回，避免回调掉落。
3. 否则取出方块实体，调用 `Containers.dropContents(level, pos, entity)`。
4. 结果槽（索引 10）是派生物品，建议在掉落前清空，避免多掉一份产物。

**验收标准**：
- 放入物品后用镐挖掉升锻台，内部所有物品掉落，方块本身也掉落。
- 用活塞推动或爆炸破坏时表现一致。

### A3 绑定存档非原子写入（P1，已核实）

**位置**：`src/main/java/com/chara/some_interesting/BoundItemStorage.java:76-166`

**现象与风险**：
- `save()`（第 105-111 行）用 `NbtIo.writeCompressed(root, path)` 直接覆盖目标文件。写入过程中崩溃或断电会留下损坏或截断的文件。
- `load()`（第 163-165 行）遇到 `IOException` 只记录日志，内存保持为空。
- 下一次 `save()` 会用这份空数据（或新绑定的数据）覆盖掉已损坏的文件，玩家的绑定记录和冷却时间永久丢失。
- `save()` 在每次世界保存时都执行，并输出一条 INFO 日志（第 108 行），会刷屏。

**修复步骤**：
1. 先写入同目录下的临时文件（例如 `some_interesting_bound_items.nbt.tmp`），成功后再用 `Files.move(path, target, ATOMIC_MOVE, REPLACE_EXISTING)` 替换。
2. 加载失败时把损坏文件改名为 `.broken-<时间戳>` 保留，并阻止下一次 `save()` 覆盖，直到管理员处理。
3. `save()` 仅在数据有变化时写入。增加一个 `dirty` 标志，在 `addBoundItem`、`setCooldown` 和收藏切换时置位。
4. 把成功保存的日志降为 DEBUG。

**验收标准**：
- 手动把存档文件截断为一半，重启服务器：服务器能启动，原文件被改名保留，日志给出明确的错误说明。
- 绑定物品、合成一次（触发冷却）、重启服务器，冷却剩余时间仍然正确。

### A4 冷却表解析未捕获异常（P1，已核实）

**位置**：`src/main/java/com/chara/some_interesting/BoundItemStorage.java:137-139`

```java
cdMap.put(Integer.parseInt(idx), playerCd.getLong(idx).orElse(0L));
```

**现象**：`load()` 的 `try` 只捕获 `IOException`。文件里只要有一个非数字的键，`Integer.parseInt` 就会抛出 `NumberFormatException`。这个异常发生在 `SERVER_STARTED` 事件回调中，并且此时 `boundItems` 已被清空（第 125 行），玩家绑定记录在内存中全部丢失。

**修复步骤**：
1. 在 `try` 中改为捕获 `Exception`。
2. 解析单个键时单独 `try/catch`，跳过格式错误的条目并输出 WARN。
3. 把"清空内存"移到文件成功读取之后。

**验收标准**：
- 用 NBT 编辑工具把一个冷却键改成 `abc`，重启服务器：服务器正常启动，其余玩家的绑定记录和冷却保留。

### B1 升级提示最后一行显示原始翻译键（P1，已核实）

**位置**：`src/main/java/com/chara/some_interesting/EventCallBack/AttackEvent.java:375-378`

```java
public static void upgrade_text(Player player,String type,String level,String name,String max_level,int max_damage,Object... bonusArgs){
    upgrade_text(player, type, level, name, max_damage, bonusArgs);
    player.sendSystemMessage(Component.translatable("item.some-interesting." + type + "." + level +"." + max_level));
}
```

**现象**：
- 粗通和精通两级升级时，调用方传入的 `max_level` 是一个整数（升级后的耐久上限，例如 `390`）。
- 拼出来的键是 `item.some-interesting.swords.adept.390`，语言文件中不存在。
- 玩家在聊天栏看到的是这串原始键。
- 语言文件里为这一行准备的键名是 `.next_goal`，但代码没有使用。
- 这个重载方法被所有升级逻辑调用，`AttackEvent`、`BreakEvent`、`RightEvent`、`RangedEvent`、`ArmorEvent`、`ElytraEvent`、`ShearsEvent`、`FishingMixin`、`SpearMixin` 中所有传整数 `max_level` 的调用都受影响。
- 只有 `trident`、`bow`、`crossbow`、`armor`、`shield` 五种装备定义了 `.adept.next_goal` 和 `.synchronized.next_goal`（`en_us`、`zh_tw`、`ja_jp` 有，`zh_cn` 缺失）。其余 11 种装备没有任何 `next_goal` 键。

**修复步骤**：
1. 把重载的签名改为接收"下一级所需次数"而不是耐久值。耐久值已经由 `durability_up` 那一行显示。
2. 粗通和精通时发送 `item.some-interesting.<type>.<level>.next_goal`，参数为下一级的阈值。
3. 为缺少 `next_goal` 的 11 种装备在四个语言文件中补齐条目。
4. 没有下一级（灵魂相通）时继续发送 `.max_level`。

**验收标准**：触发任意一种装备的粗通和精通升级，聊天栏五行提示全部是正常文本，没有任何 `item.some-interesting.` 开头的原始键。

### B2 语言键缺失（P1，已核实）

用脚本对比四个语言文件，结果如下：

| 文件 | 键数量 | 相对 `en_us` 缺失 |
| --- | --- | --- |
| `en_us` | 373 | 无 |
| `ja_jp` | 373 | 无 |
| `zh_cn` | 363 | 10 个 |
| `zh_tw` | 357 | 16 个 |

**`zh_cn` 缺失**：`armor`、`bow`、`crossbow`、`shield`、`trident` 五种装备的 `.adept.next_goal` 和 `.synchronized.next_goal`。

**`zh_tw` 缺失**：`zh_cn` 缺失的 10 个，加上 16 个进度相关的键：
- `advancements.some-interesting.proficiency.{adept,bound,soul,sync}.{title,description}`
- `advancements.some-interesting.root.{title,description}`
- `advancements.some-interesting.side.{eat_acacia,eat_leaves,jump_apple}.{title,description}`

繁体中文客户端上这些进度的标题和描述会显示为原始键。

**另外发现**：`swords.synchronized.durability_up` 写的是 `+20%`，而剑的精通耐久倍率默认是 1.5，应为 `+50%`。其他装备的这一行都是正确的，只有剑写错，四个语言文件都需要核对。

**修复步骤**：
1. 补齐 `zh_cn` 和 `zh_tw` 的缺失键。
2. 修正 `synchronized.durability_up` 的百分比。
3. 在构建中增加语言键一致性检查（见 C7）。

### B3 提示文本写死数值（P1，已核实）

**位置**：
- `component/BowEnhanceComponent.java:30、34、38`：写死 `+80%`、`+50%`、`+20%`
- `component/CrossbowEnhanceComponent.java:30、34、38`：同上
- `component/ElytraEnhanceComponent.java:30、34、38`：写死 `30%`、`20%`、`10%`

**现象**：
- 鞘翅配置的默认值是 `soulSpeedBonus = 0.03`、`sync = 0.02`、`adept = 0.01`，实际加速是 3%、2%、1%。提示却写的是 30%、20%、10%，默认配置下就错了十倍。
- 弓和弩在玩家修改配置后，提示与实际加成不一致。

**修复步骤**：改为从 `ModConfig.get()` 读取并格式化，例如传入 `String.format(java.util.Locale.ROOT, "+%.0f%%", cfg.soulArrowBonus * 100)`。其他组件的 `damage_up` 已经是这样做的，保持一致即可。

**验收标准**：默认配置下鞘翅提示显示 +3%、+2%、+1%；修改配置后提示随之变化。

### B4 判定的物品与被修改的物品不一致（P1，已核实）

**位置**：`src/main/java/com/chara/some_interesting/EventCallBack/AttackEvent.java`

| 监听器 | 判定用 | 读取和写入用 | 问题 |
| --- | --- | --- | --- |
| 剑（第 43-45 行） | `player.getItemInHand(hand)` | `player.getMainHandItem()` | 副手持剑攻击时，判定通过，但熟练度写到主手物品上 |
| 重锤（第 126-128 行） | 同上 | 同上 | 同上 |
| 斧（第 209-210 行） | `heldstack`（主手） | 主手 | 不检查 `hand`，副手攻击时也会给主手的斧计数 |
| 三叉戟（第 301-302 行） | 同上 | 同上 | 同上 |

**修复步骤**：统一写法，只用一个栈：

```java
ItemStack heldstack = player.getItemInHand(hand);
if (!heldstack.is(ItemTags.SWORDS)) return InteractionResult.PASS;
```

并确认 `hand == InteractionHand.MAIN_HAND`。

**验收标准**：副手持剑、主手持其他物品攻击生物，主手物品不出现熟练度组件。

### B5 配置缺少校验（P1，待运行验证具体表现）

**位置**：`src/main/java/com/chara/some_interesting/config/ModConfigLoader.java:19-39`、`config/ModConfig.java`

**问题**：
1. **没有范围校验。** 阈值可以为负数，耐久倍率可以小于等于 0。所有升级逻辑都是 `heldstack.set(DataComponents.MAX_DAMAGE, (int)(max_damage * cfg.xxxDurability))`，倍率为 0 时最大耐久会变成 0 并写入玩家存档中的物品。倍率为负数时结果更糟。
2. **解析失败时静默回退默认值。** 第 35-38 行捕获所有异常后直接使用默认配置。如果玩家之后打开配置界面并保存，他的配置文件会被默认值覆盖。
3. **显式的 `null` 段会触发空指针。** 如果配置文件中某个段写成 `"spear": null`，`ModConfig.get().spear` 为 `null`，`SpearMixin` 等处的 `ModConfig.get().spear.adeptThreshold` 会在服务端事件回调中抛出空指针。
4. **配置在两个线程间共享。** 客户端线程保存时会直接修改 `ModConfig` 单例的字段，而服务端线程同时在读取。

**修复步骤**：
1. 在 `ModConfigLoader.load()` 末尾增加 `validate()`：阈值为非负整数，倍率在 `[1.0, 100.0]` 之间，伤害加成不小于 0。不合法的值回退默认值并输出 WARN。
2. 校验中检查每个子配置对象是否为 `null`，是则重建默认值。
3. 解析失败时把原文件改名为 `.invalid` 保留，再生成默认配置。
4. 在所有升级逻辑中增加保护：计算后的 `MAX_DAMAGE` 必须大于 0，否则不写入。

**验收标准**：
- 把 `soulDurability` 改成 0 并触发升级，物品耐久不会变成 0，日志中有警告。
- 把配置文件写成非法 JSON 后启动，原文件被保留为备份。

### B6 配置界面只修改客户端（P1，已核实）

**位置**：`src/client/java/com/chara/some_interesting/client/ModConfigScreen.java:17-23`

**现象**：
- 配置界面通过 `setSaveConsumer` 直接修改 JVM 内的 `ModConfig` 实例，并由 `ModConfigLoader::save` 写到本机磁盘。
- 所有阈值判定和数值计算都在服务端执行（事件回调和 Mixin 中的 `ModConfig.get()`）。
- 单人游戏时客户端与内置服务器在同一个 JVM 中，修改立即生效。
- 加入专用服务器时，界面修改的只是客户端本机配置。服务器上的升级阈值不变，而客户端提示文本中的阈值会变，两边不一致，玩家会被误导。

**修复步骤**（二选一）：
- 方案一：连接远程服务器时隐藏配置入口或显示"仅对单人游戏有效"的提示。实现简单。
- 方案二：服务端在玩家加入时通过自定义包下发配置，客户端用它渲染提示，并在服务端校验包大小上限。实现完整，但要新增网络包。

建议先做方案一。

**验收标准**：加入专用服务器后打开配置界面，界面能明确说明配置是否生效。

### C1 钓鱼竿计数时机（P2，已核实）

**位置**：`src/main/java/com/chara/some_interesting/mixin/FishingMixin.java:48-104`

**问题**：
- 注入点在 `retrieve` 的 HEAD，每次收竿都计数。没有钓到任何东西也计。
- 第 73-74 行的组件写入不在 `ServerLevel` 判断之内，客户端也会修改本地物品栈，随后被服务端同步覆盖。
- `luck` 加成在每次 `retrieve` 时叠加一次 `this.luck + luckBonus`。同一根钓竿连续收竿时，需要确认 `luck` 是否会被重复累加。

**修复步骤**：
1. 把注入点改到 `RETURN`，只在返回值表示钓到物品或实体时计数。
2. 所有写入都放到服务端判断之后。
3. 用"基础幸运值 + 当前等级加成"覆盖 `luck`，不要用 `this.luck + bonus`。

**验收标准**：空竿收竿 10 次计数不变；钓到鱼后计数加 1。

### C2 弓弩按主手物品判定（P2，已核实）

**位置**：`src/main/java/com/chara/some_interesting/mixin/ArrowDamageMixin.java:42、70`

**问题**：
- `applyOnProjectileSpawned` 的参数 `stack` 就是发射所用的武器。
- 弓和弩的分支却读取 `player.getMainHandItem()`，只有三叉戟分支用了 `stack`。
- 副手持弓射击时弓不计数，主手恰好拿着另一把弓时会给错误的物品计数。
- 弩的判定没有检查 `stack` 是否是弩。用弓射箭时如果主手是弩（实际不会同时出现，但逻辑上不严谨），会套用弩的倍率。

**修复步骤**：三个分支统一改为使用 `stack`。

**验收标准**：副手持弓射箭，弓的计数增加，箭矢伤害倍率正确。

### C3 护甲与盾牌的计数归因（P2，待运行验证）

**位置**：`src/main/java/com/chara/some_interesting/EventCallBack/ArmorEvent.java:45-65`

**问题**：
- 护甲：每个服务器 tick 比较生命值，只要下降就给四件护甲各加 1。摔落、火焰、中毒、虚空等不经过护甲减免的伤害也会计数。四件护甲总是同步升级，阈值配置因此对单件护甲没有区分意义。
- 盾牌：`shieldDura` 以玩家 UUID 为键，而不是以物品为键。玩家在两把盾之间切换，或换上一把耐久更高的盾时，`curDura > prevDura` 成立，会被误判为一次格挡。

**修复步骤**：
1. 盾牌：把上一把盾的标识（物品实例）和耐久一起记录，物品变化时重置基线而不计数。
2. 护甲：这是设计取舍。建议在功能文档中明确"任何受伤都计数"，或者改为只统计实际装备了护甲的槽位。

### C4 在"尝试动作"时计数（P2，已核实的代码事实，影响待运行验证）

以下位置在动作是否成功尚未确定时就计数：

| 位置 | 触发时机 | 可能的误计 |
| --- | --- | --- |
| `AttackEvent.java:41、124、207、299` | `AttackEntityCallback` | 攻击冷却未结束时的点击也会触发回调 |
| `AttackEvent.java:404-410`（`is_Crit`） | 自行实现的暴击判定 | 条件比原版暴击宽松，攻击未蓄力时也会被计为暴击 |
| `RangedEvent.java:22-68` | 三叉戟开始蓄力 | 没有投掷也会计一次 |
| `RightEvent.java:38-124` | 锄头右键 | 耕地失败也计数 |
| `RightEvent.java:129-183` | 打火石右键 | 没有点燃任何东西也计数 |
| `ShearsEvent.java:46-58` | 对生物右键 | 羊已剪过毛也计数 |

**修复建议**：
1. 暴击判定改为用 `player.getAttackStrengthScale(0.5F)` 大于 0.9 作为前提，再判断下落条件。
2. 斧和三叉戟的近战计数改用 `SpearMixin` 的方式，注入 `Item.postHurtEnemy`。这个方法只在命中并造成伤害后调用，归因准确。
3. 锄头、打火石、剪刀的计数移到动作成功的返回路径上。具体可用的注入点需要在 26.4 源码中确认后再定。

**验收标准**：连续快速左键点击 10 次一个生物，计数增量不大于实际造成伤害的次数。

### C5 升级逻辑重复（P2，可维护性）

**现状**：
- "读取组件，计数加 1，判断阈值，设置标志位，乘耐久，清修复费用，重建属性修饰符，发送消息"这一整套流程，在 `AttackEvent`、`BreakEvent`、`RightEvent`、`RangedEvent`、`ArmorEvent`、`ElytraEvent`、`ShearsEvent`、`FishingMixin`、`SpearMixin` 中重复了 20 次以上。
- 重复带来的实际问题：
  - B1 的翻译键问题在 20 多处重复出现。
  - 鞘翅升级时没有播放音效，其他都有。
  - 三叉戟在 `AttackEvent` 与 `RangedEvent` 中的写法不同，历史上已经出过重复计数的缺陷（提交 `018fddd`、`ccaf167`）。
  - 斧和三叉戟的标志位推进方式不同。斧逐级推进，三叉戟在越过最高阈值时一次性把三个标志位全部置为真。

**修复步骤**（建议放在所有缺陷修复之后进行，一次只重构一种装备并回归测试）：
1. 新建 `component/ProficiencyUpgrade` 工具类，集中提供以下能力：
   - `int nextTier(boolean adept, boolean sync, boolean soul, int count, int normalThreshold, int syncThreshold, int soulThreshold)`
   - `void applyDurability(ItemStack, double multiplier)`
   - `void setAttribute(ItemStack, Identifier, Attribute, double, Operation, EquipmentSlotGroup)`
   - `void sendMessage(Player, String type, String tier, String name, ...)`
2. 为 16 个组件抽取公共接口（`is_adept`、`is_synchronized`、`is_soulbound`、`withTier(...)`），让工具类可以泛化处理。
3. 按装备逐个迁移到工具类，每迁移一个就做一次对应的游戏内测试。

**验收标准**：每种装备的三级升级消息、音效、耐久值、属性加成与重构前一致。

### C6 升锻台材料消耗逻辑重复（P2，已核实）

**位置**：`src/main/java/com/chara/some_interesting/Menu/UpgradeForgeTableMenu.java:168-187` 与 `210-228`

**问题**：结果槽的 `onTake` 和 `quickMoveStack` 各写了一遍"材料每格减 1，工具减 1"。`quickMoveStack` 不调用 `onTake`，以后修改其中一处时很容易漏掉另一处。

**修复步骤**：
1. 抽取私有方法 `consumeInputs()`。
2. `onTake` 和 `quickMoveStack` 都调用它。
3. `consumeInputs` 开头重新校验当前是否匹配某个配方，匹配时才消耗。

**验收标准**：普通点击和 Shift 点击取出产物，材料和工具的消耗数量一致。

### C7 没有自动化测试（P2）

**现状**：项目没有 `src/test` 目录，CI 只执行 `./gradlew build`。

**修复步骤**：
1. 增加语言键一致性测试：用脚本或 Gradle 任务比较四个语言文件的键集合，有任何差异时构建失败。本次审查用的检查逻辑见附录 A。
2. 为纯逻辑代码补充单元测试（不依赖 Minecraft 运行时）：
   - `ForgeRecipe.matches()` 的匹配与排除规则
   - 升级阈值判定（C5 重构后的 `nextTier`）
   - `BoundItemStorage` 的编码与解码往返
3. 把语言键检查加入 `.github/workflows/build.yml`。

### C8 AGENTS.md 与实际不符（P2，已核实）

| 项目 | AGENTS.md 的描述 | 实际情况（`gradle.properties`、`build.gradle`、`fabric.mod.json`） |
| --- | --- | --- |
| Minecraft 版本 | 26.1.1（主分支） | 当前分支为 `branch26.4`，`minecraft_version=26.4` |
| Fabric Loader | 0.19.2 | 0.20.1 |
| Fabric Loom | 1.16-SNAPSHOT | 1.20.0-alpha.37 |
| 网络包数量 | 3 个 | 4 个（多一个 `ToggleFavoritePayload`） |
| 代码注释 | 无注释（项目约定） | 源码中有大量中文教学式注释 |

其他 agent 会把 AGENTS.md 作为上下文，过时的信息会导致它使用错误的 API 和版本。

**修复步骤**：按上表更新 AGENTS.md；如果四个版本分支的 AGENTS.md 内容不同，在各分支分别维护。

### D1 模板残留与死代码（P3，已核实）

| 文件 | 问题 | 建议 |
| --- | --- | --- |
| `mixin/BlockEntityTypeMixin.java` | 没有登记在 `some-interesting.mixins.json` 中，从未生效。它通过反射和 `Proxy` 调用私有构造器，并注册与 `SomeInteresting.java:67-69` 相同的 Identifier，一旦启用会重复注册。 | 删除 |
| `mixin/ExampleMixin.java` | 模板示例，注入 `MinecraftServer.loadLevel`，已登记并生效。方法名变化会导致启动失败。 | 从 mixins.json 和源码中删除 |
| `client/mixin/ExampleClientMixin.java` | 同上 | 删除 |
| `client/Screens/BlankScreen.java` | 没有引用，已被 `SoulBindingScreen` 取代 | 删除 |
| `client/SomeInterestingScreen.java` | 空类 | 删除 |
| `component/ModComponent.java` | 保留组件 `RESERVE_COMPONENT_TYPE` 没有读写方 | 删除注册，或者补上注释说明用途 |
| `config/ModConfigLoader.reload()` | 没有调用方 | 删除 |
| `GuiditeArmorMaterial.java:83-91` | 注释掉的代码 | 删除 |
| `SomeInteresting.java:57、99-144` | `//test` 与大段教学注释 | 按项目约定清理 |
| `SomeInteresting.java:101-119`、`146-161` | `Food_in` 每种树叶各注册一次回调，共 10 次 | 合并为一次回调 |

**注意**：Mixins 配置中 `"defaultRequire": 1`，删除 Mixin 类时必须同步修改对应的 `*.mixins.json`，否则启动时会因为找不到类而失败。

### D2 资源清理（P3，已核实）

| 文件 | 问题 | 建议 |
| --- | --- | --- |
| `assets/some-interesting/loot_table/blocks/upgrade_forge_table.json` | 空文件（0 字节），位置也不对。战利品表应在 `data/` 下，且那里已有一份正常的。 | 删除 |
| `textures/item/upgrade-forge_table.png` | 没有模型引用它（物品模型用的是方块模型），文件名还用了连字符 | 确认后删除 |
| `models/item/binding_stone.json` | 贴图用的是 `useless_item` | 如为占位，补上专用贴图 |
| `fabric.mod.json` 的 `contact` | 指向 Fabric 示例模组仓库 | 改为项目自己的仓库地址 |

### D3 属性修饰符重复构建（P3，已核实）

**位置**：`src/main/java/com/chara/some_interesting/EventCallBack/AttackEvent.java:412-424`

**问题**：`Attack_damage_add` 在方法内部执行一次 `heldstack.set(ATTRIBUTE_MODIFIERS, builder.build())`，调用方在它返回之后又执行一次。斧的分支调用了两次这个方法，总共构建了三次。每次都分配新的对象。

**修复步骤**：让 `Attack_damage_add` 只向 builder 添加条目，由调用方统一执行一次 `set`。这项工作可以在 C5 的重构中一并完成。

### D4 飞行计时表不清理（P3，已核实）

**位置**：`src/main/java/com/chara/some_interesting/EventCallBack/ElytraEvent.java:20、28-33`

**问题**：`flightTicks` 只在玩家停止飞行时移除。玩家在飞行中退出服务器时条目会保留下来，重新进入后飞行计数从上次的数值继续。`ArmorEvent` 已经注册了断开连接时清理的逻辑，这里没有。

**修复步骤**：照 `ArmorEvent.java:35-39` 注册 `ServerPlayConnectionEvents.DISCONNECT`，在其中移除玩家。顺便为鞘翅升级补上音效。

### D5 收藏包缺少界面校验（P3，已核实）

**位置**：`src/main/java/com/chara/some_interesting/ModNetworking.java:80-89`

**问题**：`SelectBoundItemPayload` 的处理器会检查 `player.containerMenu instanceof SoulBindingMenu`。`ToggleFavoritePayload` 的处理器没有这项检查，客户端在任何时刻都能发送。越界索引已经被正确拒绝，所以实际风险很低，这里属于一致性问题。

**修复步骤**：补上相同的检查。

**另外**：`shownIntro`（第 18、42 行）以玩家名为键，而 `BoundItemStorage.getPlayerKey` 在正版验证模式下使用 UUID。两处应统一使用同一个键。

### D6 绑定物品可以被反复复制（P3，设计确认）

**位置**：`src/main/java/com/chara/some_interesting/Menu/SoulBindingMenu.java:99-107`

**现状**：绑定后原物品不作废。玩家每 24 小时可以消耗一份合成材料，再得到一件满耐久、保留全部附魔和熟练度的相同物品。

**说明**：`docs/FUNCTIONAL_SPEC.md` §3.4 把"合成产出满耐久副本"列为设计目标。本条不是缺陷，只是提醒：
- 带有高级附魔的物品可以定期复制。
- 如果设计意图是"丢失后补发"，建议在取出产物时检查玩家背包中是否还有原物品；如果有，则提示而不产出。

请维护者确认设计意图后决定是否修改。

## 3. 建议的执行批次

| 批次 | 内容 | 依赖与说明 |
| --- | --- | --- |
| 批次 0 | 在 Java 25 下跑通构建 | 后续所有批次的前提 |
| 批次 1 | A1、A2 | 改动最小，收益最大，各自独立提交 |
| 批次 2 | A3、A4、D5 | 都在存档与网络层，可以合并为一个提交 |
| 批次 3 | B1、B2、B3 | B1 依赖 `next_goal` 语言键，必须和 B2 一起完成并同步修改四个语言文件 |
| 批次 4 | B4、C1、C2 | 计数归因修正，每项都需要游戏内验证 |
| 批次 5 | B5、B6 | 配置系统 |
| 批次 6 | C6、D3、D4、D1、D2 | 低风险清理 |
| 批次 7 | C3、C4 | 需要先在 26.4 源码中确认注入点，改动面较大 |
| 批次 8 | C5 | 大规模重构，放在所有缺陷修复之后，按装备逐步进行 |
| 批次 9 | C7、C8 | 测试与文档，语言键检查可以提前到批次 3 之前完成 |

## 4. 回归测试清单

每个批次完成后，至少执行以下与该批次相关的检查：

**存档**
1. 升锻台放入物品，保存并退出，重新进入，物品还在。
2. 破坏升锻台，内部物品掉落。
3. 绑定物品，合成一次，重启服务器，绑定记录和冷却都还在。

**熟练度**
4. 剑、镐、斧、铲、锄、弓、弩、三叉戟、重锤、长矛、钓鱼竿、剪刀、打火石、护甲、盾牌、鞘翅各触发一次粗通升级，聊天栏文本全部正常。
5. 物品提示中的当前次数和目标阈值与配置一致。
6. 副手持武器攻击或使用时，熟练度记在正确的物品上。

**升锻台**
7. 普通点击和 Shift 点击取出产物，消耗一致。
8. 不满足配方的摆放不产出结果；多余格子里有物品时不匹配。

**配置**
9. 把各项数值改成非法值，服务端不崩溃，物品数据不被破坏。

**多语言**
10. 切换到简体中文、繁体中文、日文，检查升级提示和进度标题都不显示原始键。

## 附录 A：语言键检查脚本

在项目根目录执行。任何一个语言文件的键集合与 `en_us` 不同时会列出差异。

```python
import json, pathlib
lang_dir = pathlib.Path("src/main/resources/assets/some-interesting/lang")
langs = {p.stem: json.loads(p.read_text(encoding="utf-8-sig")) for p in lang_dir.glob("*.json")}
base = set(langs["en_us"])
ok = True
for name, data in sorted(langs.items()):
    missing = sorted(base - set(data))
    extra = sorted(set(data) - base)
    if missing or extra:
        ok = False
        print(name, "missing:", missing, "extra:", extra)
print("OK" if ok else "LANG MISMATCH")
```

## 附录 B：代码中用到、需要确认存在的动态键

`upgrade_text` 通过字符串拼接生成键，静态检查无法覆盖。执行 B1 时请核对以下模式在四个语言文件中都有对应条目：

- `item.some-interesting.<type>.<tier>.text.info`
- `item.some-interesting.<type>.<tier>.repair_reset`
- `item.some-interesting.<type>.<tier>.durability_up`
- `item.some-interesting.<type>.<tier>.damage_up`
- `item.some-interesting.<type>.<tier>.max_level`
- `item.some-interesting.<type>.<tier>.next_goal`

其中 `<type>` 取值为 `swords`、`mace`、`axe`、`pickaxe`、`shovel`、`hoe`、`trident`、`bow`、`crossbow`、`armor`、`shield`、`elytra`、`fishing`、`shears`、`fs`、`spear`，`<tier>` 取值为 `adept`、`synchronized`、`soulbound`。

已知的缺口：
- 只有 `trident`、`bow`、`crossbow`、`armor`、`shield` 五种装备有 `next_goal`，其余 11 种装备在所有语言中都没有。
- `zh_cn` 缺少上述五种装备的 `next_goal`。
- 所有装备的 `<type>.adept.max_level` 和 `<type>.synchronized.max_level` 都不存在，这是正常的，因为 `max_level` 只在灵魂相通一级使用。修复 B1 时不要在粗通和精通两级发送这个键。
