package ru.kursovaya;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Маркетплейс Ozon: заказ командой /ozon, получение заказа в блоке «Пункт выдачи Ozon». Оплата - изумруды. */
public final class Ozon {
	private Ozon() {}

	/** Время доставки: 45 секунд. */
	public static final int DELIVERY_TICKS = 45 * 20;

	public record Product(String name, Supplier<ItemStack> stack, int price) {}

	public static final Product[] PRODUCTS = {
			new Product("Тетрадь курсовой", () -> new ItemStack(KursovayaMod.TETRAD), 2),
			new Product("Шпаргалка ×2", () -> new ItemStack(KursovayaMod.SHPARGALKA, 2), 3),
			new Product("Энергетик", () -> new ItemStack(KursovayaMod.ENERGY), 5),
			new Product("Справка от врача", () -> new ItemStack(KursovayaMod.SPRAVKA), 12),
			new Product("Железный меч (к защите)", () -> new ItemStack(Items.IRON_SWORD), 8),
			new Product("Щит (к защите)", () -> new ItemStack(Items.SHIELD), 6),
			new Product("Золотые яблоки ×2", () -> new ItemStack(Items.GOLDEN_APPLE, 2), 10),
			new Product("Rick Owens Ramones", () -> new ItemStack(KursovayaMod.RAMONES), 30)
	};

	private static final class Order {
		final int product;
		int ticksLeft = DELIVERY_TICKS;
		boolean ready = false;
		Order(int product) { this.product = product; }
	}

	/** Заказы не сбрасываются при смерти: оплаченное не пропадает. */
	private static final Map<UUID, List<Order>> ORDERS = new HashMap<>();

	public static void register(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("ozon")
				.executes(ctx -> { catalog(ctx.getSource().getPlayerOrThrow()); return 1; })
				.then(CommandManager.literal("catalog").executes(ctx -> { catalog(ctx.getSource().getPlayerOrThrow()); return 1; }))
				.then(CommandManager.literal("orders").executes(ctx -> { orders(ctx.getSource().getPlayerOrThrow()); return 1; }))
				.then(CommandManager.literal("buy")
						.then(CommandManager.argument("number", IntegerArgumentType.integer(1, PRODUCTS.length))
								.executes(ctx -> buy(ctx.getSource().getPlayerOrThrow(), IntegerArgumentType.getInteger(ctx, "number"))))));
	}

	private static void catalog(ServerPlayerEntity p) {
		p.sendMessage(Text.literal("§9§lOzon §r§7— оплата изумрудами, доставка в ПВЗ ~45 сек"), false);
		for (int i = 0; i < PRODUCTS.length; i++) {
			Product pr = PRODUCTS[i];
			final int number = i + 1;
			MutableText line = Text.literal("§b" + number + ". " + pr.name() + " §e" + pr.price() + " изум. ");
			line.append(Text.literal("§a[Купить]").styled(st ->
					st.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/ozon buy " + number))));
			p.sendMessage(line, false);
		}
		p.sendMessage(Text.literal("§7Заказ забирают в блоке «Пункт выдачи Ozon» (ПКМ). Статус: /ozon orders"), false);
	}

	private static int buy(ServerPlayerEntity p, int number) {
		Product pr = PRODUCTS[number - 1];
		int removable = Inventories.remove(p.getInventory(), s -> s.isOf(Items.EMERALD), pr.price(), true);
		if (removable < pr.price()) {
			p.sendMessage(Text.literal("§cНе хватает изумрудов: нужно " + pr.price() + ", у вас " + removable + "."), false);
			return 0;
		}
		Inventories.remove(p.getInventory(), s -> s.isOf(Items.EMERALD), pr.price(), false);
		ORDERS.computeIfAbsent(p.getUuid(), u -> new ArrayList<>()).add(new Order(number - 1));
		p.sendMessage(Text.literal("§9Ozon: §fзаказ «" + pr.name() + "» оформлен. Доставка в ПВЗ ~45 сек."), false);
		return 1;
	}

	private static void orders(ServerPlayerEntity p) {
		List<Order> list = ORDERS.get(p.getUuid());
		if (list == null || list.isEmpty()) {
			p.sendMessage(Text.literal("§7Активных заказов нет. Каталог: /ozon"), false);
			return;
		}
		for (Order o : list) {
			String status = o.ready ? "§aготов к выдаче" : "§eв пути, ~" + Math.max(1, o.ticksLeft / 20) + " сек";
			p.sendMessage(Text.literal("§b" + PRODUCTS[o.product].name() + " §7— " + status), false);
		}
	}

	/** Вызывается раз в секунду для каждого игрока. */
	public static void tick(ServerPlayerEntity p) {
		List<Order> list = ORDERS.get(p.getUuid());
		if (list == null) return;
		for (Order o : list) {
			if (o.ready) continue;
			o.ticksLeft -= 20;
			if (o.ticksLeft <= 0) {
				o.ready = true;
				p.sendMessage(Text.literal("§9Ozon: §fзаказ «" + PRODUCTS[o.product].name() + "» прибыл в ПВЗ! Забирайте."), false);
			}
		}
	}

	/** ПКМ по пункту выдачи. */
	public static void pickup(ServerPlayerEntity p) {
		List<Order> list = ORDERS.get(p.getUuid());
		if (list == null || list.isEmpty()) {
			p.sendMessage(Text.literal("§7Для вас заказов нет. Оформить: /ozon"), true);
			return;
		}
		int given = 0;
		for (Iterator<Order> it = list.iterator(); it.hasNext(); ) {
			Order o = it.next();
			if (!o.ready) continue;
			p.getInventory().offerOrDrop(PRODUCTS[o.product].stack().get());
			it.remove();
			given++;
		}
		if (given > 0) {
			p.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
			p.sendMessage(Text.literal("§9Ozon: §fвыдано заказов: " + given + ". Спасибо, что выбрали нас!"), false);
		} else {
			p.sendMessage(Text.literal("§eЗаказ ещё в пути. Статус: /ozon orders"), true);
		}
	}
}
