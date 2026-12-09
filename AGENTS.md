# AGENTS.md

This file provides context for AI coding assistants working on this project.

## Project Overview
- **Type**: Minecraft Fabric Mod
- **Minecraft Version**: 26.1.1 (main branch), 26.2 (branch26.2), 26.3 (branch26.3), 26.4 (branch26.4)
- **Java Version**: 25
- **Fabric Loader**: 0.19.2
- **Fabric Loom**: 1.16-SNAPSHOT
- **Mod ID**: `some-interesting`

## Build & Run

```bash
./gradlew build              # Compile and package
./gradlew clean build         # Clean rebuild
./gradlew runClient           # Launch test client
```

## Key Directories

```
src/main/java/        # Shared code (client + server)
src/client/java/      # Client-only code (screens, keybindings)
src/main/resources/   # Assets, lang files, recipes, mod metadata
src/client/resources/  # Client mixin config
```

## Important Conventions

- Split source sets: `src/main/` (shared) vs `src/client/` (client-only)
- No code comments (project convention)
- `build.gradle` uses `filteringCharset = 'UTF-8'` for resource processing
- Language files: always update all four (zh_cn, en_us, zh_tw, ja_jp)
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
- MC 26.4: requires Loom 1.20+ (Gradle >= 9.9)
- Run configs: `.idea/runConfigurations/` use `$PROJECT_DIR$` for paths

## Architecture Notes

- 16 EnhanceComponent types (one per equipment), all follow the same record pattern
- BoundItemStorage: manual NBT file I/O with RegistryOps (not SavedData)
- Networking: 3 custom payloads (BoundItemsSync, OpenSoulBinding, SelectBoundItem)
- SoulBindingMenu: Container Menu with vanilla recipe matching, filtered to damageable items only
