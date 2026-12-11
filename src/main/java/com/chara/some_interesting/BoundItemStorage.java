package com.chara.some_interesting;

import com.mojang.serialization.DataResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BoundItemStorage {

    private static final String LEGACY_COOLDOWNS_KEY = "__cooldowns__";
    private static final DateTimeFormatter BROKEN_SUFFIX_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final BoundItemStorage INSTANCE = new BoundItemStorage();
    private final Map<String, List<ItemStack>> boundItems = new HashMap<>();
    private boolean dirty = false;

    public static BoundItemStorage get() {
        return INSTANCE;
    }

    public static String getPlayerKey(ServerPlayer player) {
        MinecraftServer server = ((ServerLevel) player.level()).getServer();
        if (server.usesAuthentication()) {
            return player.getStringUUID();
        }
        return player.getScoreboardName();
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void addBoundItem(ServerPlayer player, ItemStack stack) {
        String key = getPlayerKey(player);
        boundItems.computeIfAbsent(key, k -> new ArrayList<>()).add(stack.copy());
        this.dirty = true;
    }

    public List<ItemStack> getBoundItems(ServerPlayer player) {
        return boundItems.getOrDefault(getPlayerKey(player), List.of());
    }

    public boolean removeBoundItem(ServerPlayer player, int index, Item expectedItem) {
        String key = getPlayerKey(player);
        List<ItemStack> items = boundItems.get(key);
        if (items == null || index < 0 || index >= items.size()) return false;
        if (!items.get(index).is(expectedItem)) return false;
        items.remove(index);
        if (items.isEmpty()) {
            boundItems.remove(key);
        }
        this.dirty = true;
        return true;
    }

    private Path getSavePath(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("some_interesting_bound_items.nbt");
    }

    public void save(MinecraftServer server) {
        Path path = getSavePath(server);
        if (!this.dirty && Files.exists(path)) return;

        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
        CompoundTag root = new CompoundTag();
        int totalItems = 0;

        for (Map.Entry<String, List<ItemStack>> entry : boundItems.entrySet()) {
            ListTag list = new ListTag();
            for (ItemStack stack : entry.getValue()) {
                DataResult<Tag> result = ItemStack.CODEC.encodeStart(ops, stack);
                result.ifSuccess(list::add)
                      .ifError(err -> SomeInteresting.LOGGER.warn("[BoundItems] Encode failed: {}", err.message()));
            }
            root.put(entry.getKey(), list);
            totalItems += list.size();
        }

        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            NbtIo.writeCompressed(root, tmp);
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            this.dirty = false;
            SomeInteresting.LOGGER.debug("[BoundItems] Saved {} items for {} players to {}", totalItems, boundItems.size(), path);
        } catch (IOException e) {
            SomeInteresting.LOGGER.error("[BoundItems] Failed to save to {}", path, e);
        }
    }

    public void load(MinecraftServer server) {
        Path path = getSavePath(server);
        if (!Files.exists(path)) {
            SomeInteresting.LOGGER.info("[BoundItems] No save file found at {}", path);
            return;
        }

        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
        CompoundTag root;

        try {
            root = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
        } catch (Exception e) {
            SomeInteresting.LOGGER.error("[BoundItems] Failed to read {} , keeping the original file for recovery", path, e);
            backupBrokenFile(path);
            return;
        }

        try {
            Map<String, List<ItemStack>> loaded = new HashMap<>();
            int totalItems = 0;

            for (String key : root.keySet()) {
                if (key.equals(LEGACY_COOLDOWNS_KEY)) continue;
                ListTag list = root.getListOrEmpty(key);
                List<ItemStack> items = new ArrayList<>();
                for (int i = 0; i < list.size(); i++) {
                    Tag tag = list.get(i);
                    DataResult<ItemStack> result = ItemStack.CODEC.parse(ops, tag);
                    result.ifSuccess(items::add)
                          .ifError(err -> SomeInteresting.LOGGER.warn("[BoundItems] Decode failed: {}", err.message()));
                }
                if (!items.isEmpty()) {
                    loaded.put(key, items);
                    totalItems += items.size();
                }
            }

            boundItems.clear();
            boundItems.putAll(loaded);
            this.dirty = false;
            SomeInteresting.LOGGER.info("[BoundItems] Loaded {} items for {} players from {}", totalItems, boundItems.size(), path);
        } catch (Exception e) {
            SomeInteresting.LOGGER.error("[BoundItems] Failed to parse {} , keeping the original file for recovery", path, e);
            backupBrokenFile(path);
        }
    }

    private void backupBrokenFile(Path path) {
        String suffix = BROKEN_SUFFIX_FMT.format(LocalDateTime.now());
        Path target = path.resolveSibling(path.getFileName() + ".broken-" + suffix);
        try {
            Files.move(path, target, StandardCopyOption.REPLACE_EXISTING);
            SomeInteresting.LOGGER.error("[BoundItems] Original file moved to {} , please check it manually", target);
        } catch (IOException e) {
            SomeInteresting.LOGGER.error("[BoundItems] Failed to move broken file {}", path, e);
        }
    }

    public void clear() {
        boundItems.clear();
        this.dirty = false;
    }
}
