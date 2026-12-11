package com.chara.some_interesting;

import com.chara.some_interesting.EventCallBack.AttackEvent;
import com.chara.some_interesting.EventCallBack.ArmorEvent;
import com.chara.some_interesting.EventCallBack.BreakEvent;
import com.chara.some_interesting.EventCallBack.RangedEvent;
import com.chara.some_interesting.EventCallBack.RightEvent;
import com.chara.some_interesting.EventCallBack.ShearsEvent;
import com.chara.some_interesting.EventCallBack.ElytraEvent;
import com.chara.some_interesting.component.*;
import com.chara.some_interesting.config.ModConfigLoader;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.chara.some_interesting.ModBlockEntities.UpgradeForgeTableEntity;

import java.util.Set;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SomeInteresting implements ModInitializer {
	public static final String MOD_ID = "some-interesting";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Hello Fabric world!");
		ModConfigLoader.load();
		ModItems.initialize();
		GuiditeArmorMaterial.initialize();
		ModBlocks.initialize();

		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
				Identifier.fromNamespaceAndPath(MOD_ID, "upgrade_forge_table"),
				new BlockEntityType<>(UpgradeForgeTableEntity::new, Set.of(ModBlocks.UPGRADE_FORGE_TABLE)));

		AttackEvent.initialize();
		RangedEvent.initialize();
		BreakEvent.initialize();
		RightEvent.initialize();
		ArmorEvent.initialize();
		ShearsEvent.initialize();
		ElytraEvent.initialize();

		ModNetworking.initialize();

		PickaxeEnhanceComponent.initialize();
		SwordsEnhanceComponent.initialize();
		AxeEnhanceComponent.initialize();
		ShovelEnhanceComponent.initialize();
		HoeEnhanceComponent.initialize();
		BowEnhanceComponent.initialize();
		CrossbowEnhanceComponent.initialize();
		ArmorEnhanceComponent.initialize();
		ShieldEnhanceComponent.initialize();
		TridentEnhanceComponent.initialize();
		MaceEnhanceComponent.initialize();
		SpearEnhanceComponent.initialize();
		FishingRodEnhanceComponent.initialize();
		ShearsEnhanceComponent.initialize();
		FlintAndSteelEnhanceComponent.initialize();
		ElytraEnhanceComponent.initialize();


		//对原版的树叶添加食物的属性
		//金合欢树叶添加食用后中毒的效果，单独处理
		DefaultItemComponentEvents.MODIFY.register(context -> {
			for (Item leaf : LEAVES) {
				context.modify(leaf, builder -> {
					builder.set(DataComponents.FOOD, new FoodProperties(1, 0.4f, false));
					builder.set(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD);
				});
			}
			context.modify(Items.ACACIA_LEAVES, builder -> {
				builder.set(DataComponents.FOOD, new FoodProperties(1, 0.4f, false));
				builder.set(DataComponents.CONSUMABLE, Consumable.builder()
						.consumeSeconds(1.6f)
						.animation(ItemUseAnimation.EAT)
						.sound(SoundEvents.GENERIC_EAT)
						.hasConsumeParticles(true)
						.onConsume(new ApplyStatusEffectsConsumeEffect(
								new MobEffectInstance(MobEffects.POISON, 200, 0), 1.0f))
						.build());
			});
		});
	}

	private static final Item[] LEAVES = {
			Items.OAK_LEAVES,
			Items.SPRUCE_LEAVES,
			Items.BIRCH_LEAVES,
			Items.JUNGLE_LEAVES,
			Items.CHERRY_LEAVES,
			Items.MANGROVE_LEAVES,
			Items.DARK_OAK_LEAVES,
			Items.PALE_OAK_LEAVES,
			Items.AZALEA_LEAVES,
			Items.FLOWERING_AZALEA_LEAVES
	};
}