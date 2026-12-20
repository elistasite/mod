package ru.kursovaya;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.List;

/** Rick Owens Ramones: чёрные высокие кеды. Бонусы: скорость и быстрее пишется курсовая. */
public class RamonesItem extends ArmorItem {
	public RamonesItem(Settings settings) {
		super(RamonesMaterial.INSTANCE, ArmorItem.Type.BOOTS, settings);
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.literal("§7Скорость I, курсовая пишется быстрее"));
		tooltip.add(Text.literal("§7и дедлайн не замедляет. Стиль решает."));
	}
}
