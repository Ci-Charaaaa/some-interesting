package com.chara.some_interesting.api;

import com.chara.some_interesting.Menu.ForgeRecipe;
import com.chara.some_interesting.Menu.UpgradeForgeTableMenu;

/**
 * 升锻台配方的公开注册入口，供其他模组在自身初始化阶段调用。
 * <p>
 * 未安装本模组时不要引用本类；调用方应先用 FabricLoader#isModLoaded("some-interesting") 判断。
 * 注册是幂等的：同一条配方实例重复注册会被忽略。
 */
public final class ForgeRecipeApi {

    /** 接口版本，不兼容变更时递增；调用方可据此判断是否兼容。 */
    public static final int API_VERSION = 1;

    private ForgeRecipeApi() {
    }

    /** 追加一条升锻台配方（工具槽 + 3×3 材料格 → 产物）。 */
    public static void register(ForgeRecipe recipe) {
        if (recipe == null) {
            return;
        }
        UpgradeForgeTableMenu.addExternalRecipe(recipe);
    }
}
