package ru.kursovaya;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class CourseworkItem extends Item {
	public CourseworkItem(Settings settings) { super(settings); }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!world.isClient) {
			KursovayaMod.State st = KursovayaMod.stateOf(player.getUuid());
			if (st.done) {
				player.sendMessage(Text.literal("§aКурсовая уже сдана. Живи спокойно."), true);
			} else if (st.defense || st.progress >= 100) {
				player.sendMessage(Text.literal("§6Курсовая написана. Иди защищаться!"), true);
			} else if (player.getHungerManager().getFoodLevel() < 6) {
				player.sendMessage(Text.literal("§cГолодный студент курсовую не пишет. Поешь!"), true);
			} else {
				boolean stylish = player.getEquippedStack(EquipmentSlot.FEET).isOf(KursovayaMod.RAMONES);
				st.progress = Math.min(100.0, st.progress + (stylish ? 3.5 : 2.5));
				player.getHungerManager().addExhaustion(6.0f);
				player.getItemCooldownManager().set(this, 40);
				player.sendMessage(Text.literal("§eНаписан кусок курсовой: " + (int) st.progress + "%"), true);
			}
		}
		return TypedActionResult.success(stack, world.isClient);
	}
}
