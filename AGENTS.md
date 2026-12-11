# AGENTS.md

This file provides context for AI coding assistants working on this project.

## Project Overview
- **Type**: Minecraft Fabric Mod
- **Minecraft Version**: 26.4 on `branch26.4` (current development branch); `master` = 26.1.1, `branch26.2` = 26.2, `branch26.3` = 26.3
- **Java Version**: 25 (build fails on Java 21 during dependency resolution)
- **Fabric Loader**: 0.20.1
- **Fabric Loom**: 1.20.0-alpha.37 (Gradle 9.9)
- **Fabric API**: 0.169.3+26.4
- **Mod ID**: `some-interesting`
- **Current version**: beta-0.3.3

## Build & Run

```bash
./gradlew build              # Compile and package
./gradlew clean build         # Clean rebuild
./gradlew runClient           # Launch test client
```

Set `JAVA_HOME` to a Java 25 JDK before running; the toolchain check fails early otherwise.

## Key Directories

```
src/main/java/         # Shared code (client + server)
src/client/java/       # Client-only code (screens, keybindings)
src/main/resources/    # Assets, lang files, recipes, mod metadata
src/client/resources/  # Client mixin config
docs/                  # Design notes, functional spec, code review
```

## Important Conventions

- Split source sets: `src/main/` (shared) vs `src/client/` (client-only)
- Comments: newer code carries short Chinese comments; legacy files (`ModItems`, older components) contain long tutorial-style comments. Keep new comments short and factual, do not add tutorial prose.
- `build.gradle` uses `filteringCharset = 'UTF-8'` for resource processing
- Language files: always update all four (zh_cn, en_us, zh_tw, ja_jp). `en_us`, `zh_cn`, `zh_tw` are UTF-8 **with BOM**, `ja_jp` has no BOM — preserve this when editing or the diff becomes noisy
- MC 26.x rendering: use `GuiGraphicsExtractor` with `extractRenderState()`/`extractBackground()`
- MC 26.x input: `KeyEvent`/`MouseButtonEvent` record classes
- MC 26.x colors: text rendering requires ARGB format (e.g., `0xFFFFFFFF` not `0xFFFFFF`)
- MC 26.3: block codecs removed (`Block.CODEC`, `codec()`, `simpleCodec` no longer exist)
- MC 26.3: GLFW replaced by SDL; use `InputConstants.KEY_*` instead of `org.lwjgl.glfw.GLFW`
- MC 26.4: `SoundType` removed; use `Properties.sound(BlockSoundSets.WOOD)` (`net.minecraft.world.level.block.sounds.BlockSoundSets`)
- MC 26.4: `Slot` ctor needs a `Slot.Section` (INPUT/RESULT/INVENTORY/HOTBAR/...)
- MC 26.4: GUI blit uses `GuiPipeline.TEXTURED` (was `RenderPipelines.GUI_TEXTURED`)
- MC 26.4: `extractBackground`/`extractRenderState` take only `GuiGraphicsExtractor`; mouse via `graphics.mouseX()/mouseY()`
- MC 26.4: menu screens register via `Registry.register(BuiltInClientRegistries.MENU_SCREEN, menuTypeId, ctor)`
- MC 26.4: `Block.onRemove` no longer exists; block-entity side effects go in `BlockEntity.preRemoveSideEffects(BlockPos, BlockState)` (called only when the block is actually replaced, not on chunk unload)
- MC 26.4: requires Loom 1.20+ (Gradle >= 9.9)
- Run configs: `.idea/runConfigurations/` use `$PROJECT_DIR$` for paths

## Architecture Notes

- 16 `*EnhanceComponent` record types (one per equipment kind), each with its own `DataComponentType`; all follow the pattern `(counts..., is_adept, is_synchronized, is_soulbound)`
- Proficiency tiers: `adept`(粗通) → `synchronized`(精通/默契) → `soulbound`(灵魂相通)
- Upgrade logic lives in `EventCallBack/*` and `mixin/*`; each call site repeats the same "read component → +1 → threshold → set flags → multiply durability → reset repair cost → rebuild modifiers → send message" flow. `AttackEvent.upgrade_text` / `out_sound` / `Attack_damage_add` are the shared helpers.
- `BindingStoneItem`: three data components (`soul_bound`, `bind_time`, `favorited`); binding requires an offhand item whose proficiency component is at soulbound tier
- `BoundItemStorage`: manual NBT file I/O with `RegistryOps` (not `SavedData`); atomically saved via temp file + `Files.move`, corrupt files are renamed to `.broken-<timestamp>`
- Binding copy rule: one binding = one copy. Taking the crafted copy from `SoulBindingMenu` deletes the storage entry, so the item must be bound again before it can be copied again. The produced copy has `soul_bound`/`bind_time`/`favorited` cleared so it can be rebound.
- `UpgradeForgeTableEntity`: 11 slots (0-8 materials, 9 tool, 10 result); result slot is derived and never persisted/dropped
- Networking: 4 custom payloads (`BoundItemsSync`, `OpenSoulBinding`, `SelectBoundItem`, `ToggleFavorite`); all server-bound handlers validate `containerMenu` first
- `ModConfig`: static singleton, Gson-loaded, validated on load (`ModConfigLoader.validate()` resets out-of-range thresholds and durability multipliers)
- Config is client-local only. On dedicated servers the server keeps its own values and the client GUI edits have no effect (client-side config screen is a known limitation)
- `SoulBindingMenu`: container menu with vanilla recipe matching, filtered to damageable items only
