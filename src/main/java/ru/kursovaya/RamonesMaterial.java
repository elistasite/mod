package ru.kursovaya;

import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Материал кроссовок. Текстура на ногах: assets/minecraft/textures/models/armor/kursovaya_ramones_layer_1.png */
public enum RamonesMaterial implements ArmorMaterial {
	INSTANCE;

	@Override public int getDurability(ArmorItem.Type type) { return 120; }
	@Override public int getProtection(ArmorItem.Type type) { return type == ArmorItem.Type.BOOTS ? 1 : 0; }
	@Override public int getEnchantability() { return 15; }
	@Override public SoundEvent getEquipSound() { return SoundEvents.ITEM_ARMOR_EQUIP_LEATHER; }
	@Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(Items.LEATHER); }
	@Override public String getName() { return "kursovaya_ramones"; }
	@Override public float getToughness() { return 0f; }
	@Override public float getKnockbackResistance() { return 0f; }
}
