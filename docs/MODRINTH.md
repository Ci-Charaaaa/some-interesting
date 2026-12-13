## Modrinth 短简介（Summary）

> 上限 256 字符，当前 248 字符。直接粘贴到 Modrinth 项目设置里的 Summary 字段。

Adds emerald gear & proficiency (items grow with use). Upgrade Forge swaps materials (stone→iron). K-key UI & Binding Stones/Powder track bound items with timestamps. Each binding gives one free full-durability copy; rebind to renew. Early testing.

---

# 📖 简介 | Introduction

这是一款为 Minecraft (Fabric) 设计的模组。

它不仅加入了一套完整的绿宝石系列工具与盔甲，更带来了一套贯穿整个游玩过程的熟练度系统。

从你第一次握住工具开始，一段无声的羁绊便已建立。

挥剑、挖矿、耕种、拉弓、甚至滑翔与格挡——你的每一次操作，都在让装备真正「活过来」。

随着熟练度提升，工具不仅会改变名字颜色与光效，更会获得实实在在的属性成长。

**在最新的 Beta 阶段更新中，我们引入了「K 键 UI 与灵魂绑定系统」。你可以随时按 K 键呼出专属面板，查看、管理并记录每一件绑定物品及其精确的绑定时间，并通过面板内的「绑定合成」重现它——每次绑定可免费取回一次满耐久的全新副本，取回后记录自动移除，重新绑定即可再次获得保障。**

---

A Fabric mod for Minecraft that adds a full set of emerald tools & armor, along with a proficiency system that grows with you.

From your first swing, a silent bond forms. Every action — mining, fighting, farming, gliding, blocking — makes your gear truly "alive".

As proficiency rises, tools change color, gain visual effects, and earn real stat upgrades.

**In the latest Beta updates, we have introduced the "K-Key UI & Soul-Binding System". Press K at any time to open a dedicated panel where you can view, manage and track every bound item with a precise binding timestamp, and rebuild it through the built-in Binding Craft. Each binding grants one free, full-durability copy; the record is removed once claimed, and re-binding restores the protection.**

---

# 🛠️ 添加内容 | Content

**绿宝石工具 & 盔甲**（剑、镐、斧、铲、锄、全套盔甲）

铁级挖掘等级，耐久与附魔亲和力优秀，可用绿宝石修复。

**Emerald Tools & Armor** (sword, pickaxe, axe, shovel, hoe, full set) – Iron mining tier, good durability & enchantability, repairable with emeralds.

---

**升锻台 | Upgrade Forge**

可将工具/护甲升级至更高级材质（例如石 → 铁，铁 → 钻石等），且熟练度等级与积累经验完全保留。

Upgrade your tool/armor material (e.g., stone → iron, iron → diamond, etc.) while keeping all proficiency progress and experience.

---

**K 键 UI 界面 & 灵魂绑定系统 | K-Key UI & Soul-Binding System**

* **K 键面板**：按下 K 键呼出专属 UI，直观展示已绑定的灵魂物品，并附带详细的「绑定时间记录」，支持收藏置顶与列表滚动。
* **绑定石 & 绑定粉**：用绿宝石、紫水晶碎片与钻石合成绑定粉，主手持绑定粉、副手持灵魂相通的装备即可完成绑定。
* **一次性复制保障**：在面板内用原版材料即可重新合成该绑定物品，产出一件满耐久的全新副本，保留附魔、名称与熟练度；**每次绑定只能取回一次**，取回后该记录从列表移除，重新绑定即可再次获得保障。

---

* **K-Key Panel**: Press K to open a dedicated UI listing all bound soul-linked items with detailed binding timestamps; favourites pin to the top and the list scrolls.
* **Binding Stone & Powder**: Craft binding powder from emeralds, amethyst shards and a diamond, then hold it in your main hand with a soul-linked item in the off hand to bind.
* **One-Shot Rebuild**: Re-craft the bound item inside the panel using vanilla materials to receive a brand-new, full-durability copy that keeps enchantments, name and proficiency. **Each binding can be claimed exactly once**; the record disappears after claiming, and re-binding restores the protection.

---

**特殊物品 | Special Items**

* 跳跃苹果（赋予跳跃提升）| Jump Apple (Jump Boost)
* 所有树叶均可食用（金合欢树叶带中毒效果）| All leaves are edible (acacia leaves give poison – a risky snack)

---

# ⚔️ 熟练度系统 | Proficiency System

共 4 个阶段 | 4 stages:

**初识（深灰）→ 粗通（绿）→ 默契（蓝）→ 灵魂相通（金）**

**Novice (Dark Gray) → Familiar (Green) → Harmonious (Blue) → Soulbound (Gold)**

支持的装备与成长方式（共 16 类）| Supported gear (16 types):

剑(Sword) / 镐(Pickaxe) / 斧(Axe) / 铲(Shovel) / 锄(Hoe) / 弓(Bow) / 弩(Crossbow) / 钓鱼竿(Fishing Rod) / 打火石(Flint & Steel) / 剪刀(Shears) / 盔甲(受击成长 | taking hits) / 盾牌(格挡成长 | blocking) / 三叉戟(近战与投掷 | melee & throwing) / 重锤(Mace) / 长矛(Spear) / 鞘翅(滑翔时长 | distance flown)

每类装备有独立的触发条件与成长曲线，例如：

- **弓 / 弩**：按实际发射的武器计数，箭矢伤害随等级提升（最高 ×1.8）
- **镐**：普通方块与稀有矿石分开计数，钻石/绿宝石/下界合金残骸单独累计
- **护甲**：任意部位受击即给该部位 +1，护甲值与韧性同步提升
- **盾牌**：举盾且耐久下降才计数，击退抗性随等级提升
- **鞘翅**：滑翔每秒 +1，滑翔速度 +5% / +15% / +30%
- **打火石**：点火累计 30 / 90 / 250 次；默契额外需点燃 1 只苦力怕，灵魂相通需 3 只

---

# ✨ 特色机制 | Features

* 阶段提升时：专属升级音效 + 聊天栏详细提示
* 提示内容包括：惩罚重置、耐久提升、属性加成、下一阶段需求
* 真正意义上的「用得多，就变强」—— 不依赖附魔或替换装备
* **全面的装备保障：K 键 UI 完整记录绑定时间，并提供一次性满耐久复制，为你肝出来的极品装备保驾护航。**

---

* Rank-up with custom sound + chat message (penalty reset, durability boost, stat bonus, next requirement)
* Pure usage-based progression – no RNG, no full replacement needed
* **Ultimate Gear Insurance: the K-key UI tracks binding history and grants a one-shot full-durability rebuild, keeping your hard-earned gear safe.**

---

# 📦 依赖与环境 | Dependencies

* Minecraft **26.1 / 26.2 / 26.3 / 26.4**（每个版本有独立构建，请下载对应文件）
* Fabric Loader ≥ 0.19.2（26.4 构建需 ≥ 0.20.1）
* Fabric API
* Java ≥ 25

---

# 🌐 本地化 | Localization

简体中文 / 繁體中文 / English / 日本語

---

# 🧪 测试说明 | Early Testing

这是我的第一个 Mod，目前处于早期测试阶段（beta-0.3.4）。

如果你发现了 Bug 或有任何建议，欢迎在 GitHub 上提交 Issue。

This is my first mod, currently in early testing (beta-0.3.4). Please open issues on GitHub for bugs or suggestions.
