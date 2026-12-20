package ru.kursovaya;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.Identifier;

/** Отдельный класс, чтобы регистрация второго моба не засоряла KursovayaClient. */
final class EntityRendererFactoryHolder {
	private EntityRendererFactoryHolder() {}

	static void registerAntiplagiat() {
		EntityRendererRegistry.<ZombieEntity>register(KursovayaMod.ANTIPLAGIAT, ctx -> new TexturedZombieRenderer(
				ctx, new Identifier("kursovaya", "textures/entity/antiplagiat.png"), 1.0f));
	}
}
