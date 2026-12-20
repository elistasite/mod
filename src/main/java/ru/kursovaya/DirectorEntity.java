package ru.kursovaya;

import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.World;

/** Босс защиты: гуманоид с собственным скином (логика как у зомби). */
public class DirectorEntity extends ZombieEntity {
	public DirectorEntity(EntityType<? extends ZombieEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected float getActiveEyeHeight(EntityPose pose, EntityDimensions dimensions) {
		return 1.74f * KursovayaMod.BOSS_SCALE;
	}
}
