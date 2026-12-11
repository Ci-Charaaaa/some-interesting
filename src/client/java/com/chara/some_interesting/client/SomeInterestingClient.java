package com.chara.some_interesting.client;

import com.chara.some_interesting.BoundItemsSyncPayload;
import com.chara.some_interesting.Menu.ModMenuType;
import com.chara.some_interesting.Screens.SoulBindingScreen;
import com.chara.some_interesting.Screens.UpgradeForgeTableScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public class SomeInterestingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        registerScreen(ModMenuType.UPGRADE_FORGE_TABLE_MENU_TYPE, UpgradeForgeTableScreen::new);
        registerScreen(ModMenuType.SOUL_BINDING_MENU_TYPE, SoulBindingScreen::new);
        ModKeyBindings.initialize();

        ClientPlayNetworking.registerGlobalReceiver(BoundItemsSyncPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> ClientBoundItemData.setBoundItems(payload.items()));
        });
    }

    private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(
            MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> constructor) {
        Identifier id = BuiltInRegistries.MENU.getKey(type);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, id, constructor);
    }
}
