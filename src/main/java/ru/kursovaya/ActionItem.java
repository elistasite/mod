package ru.kursovaya;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Расходник: при ПКМ выполняет действие; если оно вернуло true, предмет тратится. */
public class ActionItem extends Item {
	public interface Effect {
		boolean apply(ServerPlayerEntity player, KursovayaMod.State state);
	}

	private final Effect effect;

	public ActionItem(Settings settings, Effect effect) {
		super(settings);
		this.effect = effect;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!world.isClient && player instanceof ServerPlayerEntity sp) {
			if (effect.apply(sp, KursovayaMod.stateOf(sp.getUuid()))) {
				if (!sp.getAbilities().creativeMode) stack.decrement(1);
				world.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
						SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1f, 1f);
			}
		}
		return TypedActionResult.success(stack, world.isClient);
	}
}
