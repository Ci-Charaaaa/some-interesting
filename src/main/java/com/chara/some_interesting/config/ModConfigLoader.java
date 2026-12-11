package com.chara.some_interesting.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ModConfigLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger("some-interesting");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "some-interesting.json";

    public static void load() {
        Path path = getConfigPath();

        if (!Files.exists(path)) {
            ModConfig.set(new ModConfig());
            save();
            LOGGER.info("[Config] Generated default config at {}", path);
            return;
        }

        try {
            String json = Files.readString(path);
            ModConfig config = GSON.fromJson(json, ModConfig.class);
            if (config == null) throw new IllegalStateException("config file is empty");
            ModConfig.set(config);
            validate();
            LOGGER.info("[Config] Loaded config from {}", path);
        } catch (Exception e) {
            LOGGER.error("[Config] Failed to load config, file kept for inspection and defaults will be used", e);
            backupInvalid(path);
            ModConfig.set(new ModConfig());
            save();
        }
    }

    public static void validate() {
        ModConfig config = ModConfig.get();
        boolean changed = false;

        for (Field section : ModConfig.class.getFields()) {
            if (Modifier.isStatic(section.getModifiers())) continue;
            if (!ModConfig.class.isAssignableFrom(section.getType())) continue;
            try {
                Object value = section.get(config);
                if (value == null) {
                    value = section.getType().getDeclaredConstructor().newInstance();
                    section.set(config, value);
                    LOGGER.warn("[Config] Section '{}' was null, restored default values", section.getName());
                    changed = true;
                }
                Object defaults = section.getType().getDeclaredConstructor().newInstance();
                for (Field field : value.getClass().getFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    Class<?> type = field.getType();
                    if (type == int.class) {
                        int current = field.getInt(value);
                        int fallback = field.getInt(defaults);
                        if (current < 0) {
                            field.setInt(value, fallback);
                            LOGGER.warn("[Config] {}.{} = {} is negative, reset to {}", section.getName(), field.getName(), current, fallback);
                            changed = true;
                        }
                    } else if (type == double.class) {
                        double current = field.getDouble(value);
                        double fallback = field.getDouble(defaults);
                        boolean outOfRange = !Double.isFinite(current);
                        if (field.getName().endsWith("Durability")) {
                            outOfRange |= current < 1.0D || current > 100.0D;
                        } else {
                            outOfRange |= current < 0.0D;
                        }
                        if (outOfRange) {
                            field.setDouble(value, fallback);
                            LOGGER.warn("[Config] {}.{} = {} is out of range, reset to {}", section.getName(), field.getName(), current, fallback);
                            changed = true;
                        }
                    }
                }
            } catch (ReflectiveOperationException e) {
                LOGGER.error("[Config] Failed to validate section {}", section.getName(), e);
            }
        }

        if (changed) {
            save();
        }
    }

    private static void backupInvalid(Path path) {
        Path target = path.resolveSibling(FILE_NAME + ".invalid");
        try {
            Files.move(path, target, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("[Config] Invalid config moved to {}", target);
        } catch (IOException e) {
            LOGGER.error("[Config] Failed to move invalid config {}", path, e);
        }
    }

    public static void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(ModConfig.get()));
        } catch (IOException e) {
            LOGGER.error("[Config] Failed to save config", e);
        }
    }

    public static void reload() {
        load();
        LOGGER.info("[Config] Config reloaded");
    }

    private static Path getConfigPath() {        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }
}
