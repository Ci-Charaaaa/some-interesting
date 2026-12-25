package com.chara.some_interesting.mixin;

import com.chara.some_interesting.EventCallBack.RangedEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ProjectileWeaponItem.class)
public class BowProficiencyMixin {

    // 在真实武器栈上计数；箭实体保存的是武器副本。
    @Inject(method = "shoot", at = @At("HEAD"))
    private void someInteresting$onBowShot(ServerLevel level, LivingEntity shooter, InteractionHand hand,
                                           ItemStack weapon, List<ItemStack> projectiles, float velocity,
                                           float inaccuracy, boolean isCritical, LivingEntity target,
                                           CallbackInfo ci) {
        if (!weapon.is(Items.BOW) || !(shooter instanceof Player player) || projectiles.isEmpty()) {
            return;
        }
        RangedEvent.onBowShot(player, weapon);
    }
}
