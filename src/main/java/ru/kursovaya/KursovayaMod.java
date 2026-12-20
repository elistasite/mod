package ru.kursovaya;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class KursovayaMod implements ModInitializer {
	public static final String ID = "kursovaya";
	/** Время до дедлайна: 20 минут реального времени. Поменяй под себя. */
	public static final int DEADLINE_TICKS = 20 * 60 * 20;
	/** Время на защиту: 4 минуты. */
	public static final int DEFENSE_TICKS = 20 * 60 * 4;
	/** Здоровье и урон босса-директора. */
	public static final double BOSS_HEALTH = 100.0;
	public static final double BOSS_DAMAGE = 6.0;
	/** Размер босса: 1.0 = обычный человек, 1.5 = крупный. Масштаб одинаковый по всем осям. */
	public static final float BOSS_SCALE = 1.5f;

	private static final String TAG = "antiplagiat";
	private static final String BOSS_TAG = "pashnanov";

	private static final String[] THEMES = {
			"Защита информации от утечки по акустическим каналам",
			"Заградительные конструкции для въезда спецтехники",
			"Автоматизация работы пункта выдачи заказов",
			"Веб-приложение для учёта личных финансов",
			"Оптимизация автоматической фермы железа",
			"Влияние Нижнего мира на психику студента",
			"Анализ рисков при добыче алмазов на уровне Y=-59"
	};
	private static final Random RNG = new Random();

	public static class State {
		public double progress = 0;
		public int ticksLeft = DEADLINE_TICKS;
		public boolean done = false;
		public boolean defense = false;
		public int defenseTicks = 0;
		public UUID bossId = null;
		public String theme = THEMES[RNG.nextInt(THEMES.length)];
		public int spawnIn = 60 * 20 + RNG.nextInt(60 * 20);
	}

	private static final Map<UUID, State> STATES = new HashMap<>();
	private static final Map<UUID, ServerBossBar> BARS = new HashMap<>();
	/** id босса -> id игрока, который на защите. */
	private static final Map<UUID, UUID> BOSS_OWNER = new HashMap<>();

	public static Item TETRAD, SHPARGALKA, ENERGY, SPRAVKA, RAMONES;
	public static Block OZON_PVZ;
	public static EntityType<DirectorEntity> DIRECTOR;
	public static EntityType<AntiplagiatEntity> ANTIPLAGIAT;

	public static State stateOf(UUID id) {
		return STATES.computeIfAbsent(id, u -> new State());
	}

	private static Item reg(String name, Item item) {
		return Registry.register(Registries.ITEM, new Identifier(ID, name), item);
	}

	@Override
	public void onInitialize() {
		TETRAD = reg("tetrad", new CourseworkItem(new FabricItemSettings().maxCount(1)));

		// Шпаргалка: +10% сразу, но с шансом 30% препод заметит
		SHPARGALKA = reg("shpargalka", new ActionItem(new FabricItemSettings().maxCount(16), (p, st) -> {
			if (st.done || st.defense || st.progress >= 100) {
				p.sendMessage(Text.literal("§7Поздно списывать. Пора защищаться."), true);
				return false;
			}
			if (RNG.nextFloat() < 0.30f) {
				st.progress = Math.max(0, st.progress - 5);
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 200, 0));
				p.sendMessage(Text.literal("§cПрепод заметил шпаргалку! -5% и стыд."), true);
			} else {
				st.progress = Math.min(100, st.progress + 10);
				p.sendMessage(Text.literal("§aСписано незаметно: +10% (" + (int) st.progress + "%)"), true);
			}
			return true;
		}));

		// Энергетик: сбрасывает кулдаун тетради, скорость и спешка, немного еды
		ENERGY = reg("energy", new ActionItem(new FabricItemSettings().maxCount(16), (p, st) -> {
			p.getItemCooldownManager().remove(TETRAD);
			p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 1));
			p.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 600, 1));
			p.getHungerManager().add(4, 0.5f);
			p.sendMessage(Text.literal("§bЭнергетик выпит. Сон — это миф."), true);
			return true;
		}));

		// Справка: +3 минуты к дедлайну (максимум двойной срок)
		SPRAVKA = reg("spravka", new ActionItem(new FabricItemSettings().maxCount(4), (p, st) -> {
			if (st.done || st.defense) return false;
			st.ticksLeft = Math.min(st.ticksLeft + 3 * 60 * 20, DEADLINE_TICKS * 2);
			p.sendMessage(Text.literal("§aСправка принята: дедлайн продлён на 3 минуты."), true);
			return true;
		}));

		RAMONES = reg("ramones", new RamonesItem(new FabricItemSettings()));

		OZON_PVZ = Registry.register(Registries.BLOCK, new Identifier(ID, "ozon_pvz"),
				new OzonPvzBlock(FabricBlockSettings.create().strength(2.0f).sounds(BlockSoundGroup.WOOD)));
		Registry.register(Registries.ITEM, new Identifier(ID, "ozon_pvz"), new BlockItem(OZON_PVZ, new FabricItemSettings()));

		DIRECTOR = Registry.register(Registries.ENTITY_TYPE, new Identifier(ID, "director"),
				EntityType.Builder.create(DirectorEntity::new, SpawnGroup.MONSTER)
						.setDimensions(0.6f * BOSS_SCALE, 1.95f * BOSS_SCALE).makeFireImmune().build("director"));
		ANTIPLAGIAT = Registry.register(Registries.ENTITY_TYPE, new Identifier(ID, "antiplagiat"),
				EntityType.Builder.create(AntiplagiatEntity::new, SpawnGroup.MONSTER)
						.setDimensions(0.6f, 1.95f).makeFireImmune().build("antiplagiat"));
		FabricDefaultAttributeRegistry.register(ANTIPLAGIAT, ZombieEntity.createZombieAttributes());
		FabricDefaultAttributeRegistry.register(DIRECTOR, ZombieEntity.createZombieAttributes()
				.add(EntityAttributes.GENERIC_MAX_HEALTH, BOSS_HEALTH)
				.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, BOSS_DAMAGE)
				.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
			e.add(TETRAD); e.add(SHPARGALKA); e.add(ENERGY); e.add(SPRAVKA); e.add(RAMONES); e.add(OZON_PVZ.asItem());
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayerEntity p = handler.player;
			boolean first = !STATES.containsKey(p.getUuid());
			State st = stateOf(p.getUuid());
			if (first) {
				p.giveItemStack(new ItemStack(Items.EMERALD, 8));
				p.giveItemStack(new ItemStack(OZON_PVZ.asItem()));
				p.sendMessage(Text.literal("§9Ozon: выдана стипендия (8 изумрудов) и пункт выдачи. Каталог: /ozon"), false);
			}
			if (!p.getInventory().contains(new ItemStack(TETRAD))) {
				p.giveItemStack(new ItemStack(TETRAD));
			}
			p.sendMessage(Text.literal("§6Курсовая или смерть: напиши 100% курсовой (ПКМ тетрадью) до дедлайна, потом защити её!"), false);
			p.sendMessage(Text.literal("§7Тема: §f" + st.theme), false);
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUuid();
			removeBar(id);
			State st = STATES.get(id);
			if (st != null && st.defense) {
				// защита начнётся заново при следующем входе
				cleanupBoss(server, st);
				st.defense = false;
				st.bossId = null;
			}
		});

		ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> {
			UUID id = newP.getUuid();
			removeBar(id);
			State old = STATES.get(id);
			if (old != null) cleanupBoss(newP.getServer(), old);
			State st = new State();
			STATES.put(id, st);
			newP.giveItemStack(new ItemStack(TETRAD));
			newP.giveItemStack(new ItemStack(Items.EMERALD, 5));
			newP.sendMessage(Text.literal("§7Новая попытка. Новая тема: §f" + st.theme), false);
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			// Антиплагиат дропает шпаргалки и иногда справки
			if (entity.getCommandTags().contains(TAG)) {
				entity.dropStack(new ItemStack(SHPARGALKA, 1 + RNG.nextInt(2)));
				entity.dropStack(new ItemStack(Items.EMERALD, 1 + RNG.nextInt(3)));
				if (RNG.nextFloat() < 0.25f) entity.dropStack(new ItemStack(SPRAVKA));
				if (RNG.nextFloat() < 0.05f) entity.dropStack(new ItemStack(ENERGY));
			}
			// Победа над директором = курсовая защищена
			if (entity.getCommandTags().contains(BOSS_TAG)) {
				UUID pid = BOSS_OWNER.remove(entity.getUuid());
				MinecraftServer server = entity.getServer();
				if (pid != null && server != null) {
					ServerPlayerEntity pl = server.getPlayerManager().getPlayer(pid);
					State st = STATES.get(pid);
					if (pl != null && st != null && st.defense) {
						st.defense = false;
						st.bossId = null;
						finish(pl, st);
					}
				}
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			registerCommands(dispatcher);
			Ozon.register(dispatcher);
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTicks() % 20 != 0) return;
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				Ozon.tick(p);
				tickPlayer(p);
			}
		});
	}

	private static void registerCommands(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("kursovaya")
				.then(CommandManager.literal("status").executes(ctx -> {
					ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
					State st = stateOf(p.getUuid());
					String txt;
					if (st.done) {
						txt = "§aКурсовая защищена!";
					} else if (st.defense) {
						int sec = Math.max(0, st.defenseTicks / 20);
						txt = "§cИдёт защита! Осталось " + String.format("%02d:%02d", sec / 60, sec % 60);
					} else {
						int sec = Math.max(0, st.ticksLeft / 20);
						txt = "§eПрогресс " + (int) st.progress + "%, дедлайн " + String.format("%02d:%02d", sec / 60, sec % 60);
					}
					ctx.getSource().sendFeedback(() -> Text.literal(txt + "\n§7Тема: §f" + st.theme), false);
					return 1;
				}))
				.then(CommandManager.literal("tema").executes(ctx -> {
					ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
					State st = stateOf(p.getUuid());
					if (st.done || st.defense || st.progress >= 100) {
						ctx.getSource().sendFeedback(() -> Text.literal("§aУже написано, тему менять поздно."), false);
						return 0;
					}
					st.theme = THEMES[RNG.nextInt(THEMES.length)];
					st.progress = st.progress / 2;
					ctx.getSource().sendFeedback(() -> Text.literal("§cТема сменена, прогресс упал вдвое. Новая тема: §f" + st.theme), false);
					return 1;
				})));
	}

	private static boolean isStylish(ServerPlayerEntity p) {
		return p.getEquippedStack(EquipmentSlot.FEET).isOf(RAMONES);
	}

	private static void removeBar(UUID id) {
		ServerBossBar b = BARS.remove(id);
		if (b != null) b.clearPlayers();
	}

	private static ServerBossBar barFor(ServerPlayerEntity p) {
		ServerBossBar bar = BARS.computeIfAbsent(p.getUuid(),
				u -> new ServerBossBar(Text.empty(), BossBar.Color.GREEN, BossBar.Style.NOTCHED_10));
		bar.addPlayer(p);
		return bar;
	}

	private static void cleanupBoss(MinecraftServer server, State st) {
		if (st.bossId == null || server == null) return;
		BOSS_OWNER.remove(st.bossId);
		for (ServerWorld w : server.getWorlds()) {
			Entity e = w.getEntity(st.bossId);
			if (e != null) e.discard();
		}
		st.bossId = null;
	}

	private static void finish(ServerPlayerEntity p, State st) {
		st.done = true;
		removeBar(p.getUuid());
		p.addExperienceLevels(10);
		p.giveItemStack(new ItemStack(Items.DIAMOND, 5));
		p.giveItemStack(new ItemStack(Items.EMERALD, 10));
		p.sendMessage(Text.literal("§a§lКурсовая защищена! Зачёт. Вы остаётесь в живых."), false);
	}

	private static void tickPlayer(ServerPlayerEntity p) {
		if (p.isSpectator() || !p.isAlive()) return;
		State st = stateOf(p.getUuid());
		boolean stylish = isStylish(p);
		if (stylish) p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, true, false));
		if (st.done) return;

		if (st.defense) {
			tickDefense(p, st);
			return;
		}
		if (st.progress >= 100) {
			startDefense(p, st);
			return;
		}

		st.ticksLeft -= 20;
		int sec = Math.max(0, st.ticksLeft / 20);
		String left = String.format("%02d:%02d", sec / 60, sec % 60);

		ServerBossBar bar = barFor(p);
		bar.setPercent((float) Math.min(1.0, st.progress / 100.0));
		bar.setColor(sec < 180 ? BossBar.Color.RED : sec < 420 ? BossBar.Color.YELLOW : BossBar.Color.GREEN);
		bar.setName(Text.literal("Курсовая " + (int) st.progress + "%  |  Дедлайн " + left));

		if (sec == 300 || sec == 60 || sec == 10) {
			p.sendMessage(Text.literal("§cДо дедлайна " + left + "! Пиши курсовую!"), false);
		}
		if (sec < 180 && sec > 0) {
			if (!stylish) p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0, true, false));
			if (sec < 60) p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0, true, false));
		}

		if (st.progress >= 30) {
			st.spawnIn -= 20;
			if (st.spawnIn <= 0) {
				spawnAntiplagiat(p);
				st.spawnIn = 40 * 20 + RNG.nextInt(40 * 20);
			}
		}

		if (st.ticksLeft <= 0) {
			p.sendMessage(Text.literal("§4Дедлайн прошёл. Вы отчислены."), false);
			removeBar(p.getUuid());
			STATES.put(p.getUuid(), new State());
			p.kill();
		}
	}

	private static void startDefense(ServerPlayerEntity p, State st) {
		ServerWorld world = p.getServerWorld();
		BlockPos pos = findFreePos(world, p.getBlockPos(), 5, 20);
		if (pos == null) return; // попробуем снова через секунду
		DirectorEntity boss = DIRECTOR.create(world);
		if (boss == null) return;
		boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
		boss.setHealth((float) BOSS_HEALTH);
		boss.setCustomName(Text.literal("§4Директор Пашнанов"));
		boss.setCustomNameVisible(true);
		boss.addCommandTag(BOSS_TAG);
		boss.setPersistent();
		boss.setTarget(p);
		world.spawnEntity(boss);

		st.defense = true;
		st.defenseTicks = DEFENSE_TICKS;
		st.bossId = boss.getUuid();
		BOSS_OWNER.put(boss.getUuid(), p.getUuid());
		p.sendMessage(Text.literal("§6§lКурсовая написана! Начинается защита."), false);
		p.sendMessage(Text.literal("§cПредседатель комиссии — Директор Пашнанов. Победи его за 4 минуты, иначе отчисление."), false);
	}

	private static void tickDefense(ServerPlayerEntity p, State st) {
		st.defenseTicks -= 20;
		int sec = Math.max(0, st.defenseTicks / 20);

		ServerBossBar bar = barFor(p);
		bar.setStyle(BossBar.Style.PROGRESS);
		bar.setColor(BossBar.Color.PURPLE);
		Entity e = st.bossId == null ? null : p.getServerWorld().getEntity(st.bossId);
		if (e instanceof LivingEntity le) {
			bar.setPercent(Math.max(0f, Math.min(1f, le.getHealth() / le.getMaxHealth())));
		}
		bar.setName(Text.literal("Защита курсовой: Директор Пашнанов  |  "
				+ String.format("%02d:%02d", sec / 60, sec % 60)));

		if (st.defenseTicks <= 0) {
			p.sendMessage(Text.literal("§4Защита провалена. Вы отчислены."), false);
			cleanupBoss(p.getServer(), st);
			removeBar(p.getUuid());
			STATES.put(p.getUuid(), new State());
			p.kill();
		}
	}

	private static BlockPos findFreePos(ServerWorld w, BlockPos origin, int minDist, int tries) {
		for (int i = 0; i < tries; i++) {
			BlockPos pos = origin.add(RNG.nextInt(13) - 6, 0, RNG.nextInt(13) - 6);
			if (pos.isWithinDistance(origin, minDist)) continue;
			if (w.getBlockState(pos).isAir() && w.getBlockState(pos.up()).isAir() && w.getBlockState(pos.up(2)).isAir()) {
				return pos;
			}
		}
		return null;
	}

	private static void spawnAntiplagiat(ServerPlayerEntity p) {
		ServerWorld world = p.getServerWorld();
		long near = world.getEntitiesByClass(AntiplagiatEntity.class, p.getBoundingBox().expand(32),
				z -> z.getCommandTags().contains(TAG)).size();
		if (near >= 2) return;
		BlockPos pos = findFreePos(world, p.getBlockPos(), 4, 12);
		if (pos == null) return;
		AntiplagiatEntity z = ANTIPLAGIAT.create(world);
		if (z == null) return;
		z.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
		z.setCustomName(Text.literal("§cАнтиплагиат"));
		z.setCustomNameVisible(true);
		z.addCommandTag(TAG);
		z.setTarget(p);
		world.spawnEntity(z);
		p.sendMessage(Text.literal("§cПоявился Антиплагиат! Убей его, пока не отчислил."), false);
	}
}
