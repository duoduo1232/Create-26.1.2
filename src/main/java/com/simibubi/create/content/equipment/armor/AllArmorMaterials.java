package com.simibubi.create.content.equipment.armor;

import java.util.EnumMap;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.Create;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;

import org.jetbrains.annotations.ApiStatus.Internal;

public class AllArmorMaterials {
	private static final TagKey<Item> CARDBOARD_REPAIR = TagKey.create(Registries.ITEM, Create.asResource("cardboard"));

	public static final ArmorMaterial COPPER = create(
		"copper",
		15,
		new int[] { 2, 4, 3, 1, 4 },
		7,
		AllSoundEvents.COPPER_ARMOR_EQUIP.getMainEventHolder(),
		0.0F,
		0.0F,
		ItemTags.COPPER_TOOL_MATERIALS
	);

	public static final ArmorMaterial CARDBOARD = create(
		"cardboard",
		5,
		new int[] { 1, 1, 1, 1, 2 },
		4,
		SoundEvents.ARMOR_EQUIP_LEATHER,
		0.0F,
		0.0F,
		CARDBOARD_REPAIR
	);

	private static ArmorMaterial create(
		String name,
		int durability,
		int[] defense,
		int enchantmentValue,
		net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> equipSound,
		float toughness,
		float knockbackResistance,
		TagKey<Item> repairIngredient
	) {
		EnumMap<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
		ArmorType[] values = ArmorType.values();
		for (int i = 0; i < values.length && i < defense.length; i++) {
			map.put(values[i], defense[i]);
		}
		ResourceKey<EquipmentAsset> assetKey = ResourceKey.create(EquipmentAssets.ROOT_ID, Create.asResource(name));
		return new ArmorMaterial(durability, map, enchantmentValue, equipSound, toughness, knockbackResistance, repairIngredient, assetKey);
	}

	@Internal
	public static void register(IEventBus eventBus) {
		// ArmorMaterial is no longer a registered object in MC 26.1.2.
	}
}
