package ru.kursovaya;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.World;

/** Моб «Антиплагиат»: логика зомби, свой скин. */
public class AntiplagiatEntity extends ZombieEntity {
	public AntiplagiatEntity(EntityType<? extends ZombieEntity> type, World world) {
		super(type, world);
	}
}
