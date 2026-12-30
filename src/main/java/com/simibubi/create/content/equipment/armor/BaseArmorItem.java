package com.simibubi.create.content.equipment.armor;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

public class BaseArmorItem extends Item {
	protected final Identifier textureLoc;
	protected final ArmorMaterial material;
	protected final ArmorType type;

	public BaseArmorItem(ArmorMaterial armorMaterial, ArmorType type, Properties properties, Identifier textureLoc) {
		super(properties.humanoidArmor(armorMaterial, type).stacksTo(1));
		this.material = armorMaterial;
		this.type = type;
		this.textureLoc = textureLoc;
	}

	public ArmorMaterial getMaterial() {
		return material;
	}

	public ArmorType getType() {
		return type;
	}

	public Identifier getTextureLoc() {
		return textureLoc;
	}
}
