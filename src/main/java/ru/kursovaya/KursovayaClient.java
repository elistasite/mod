package ru.kursovaya;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.Identifier;

public class KursovayaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.<ZombieEntity>register(KursovayaMod.DIRECTOR, ctx -> new TexturedZombieRenderer(
				ctx, new Identifier("kursovaya", "textures/entity/director.png"), KursovayaMod.BOSS_SCALE));
		EntityRendererFactoryHolder.registerAntiplagiat();
	}
}
