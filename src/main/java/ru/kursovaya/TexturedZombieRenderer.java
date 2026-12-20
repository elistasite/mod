package ru.kursovaya;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.ZombieEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.Identifier;

/** Зомби-модель со своей текстурой и масштабом (одинаковым по всем осям). */
public class TexturedZombieRenderer extends ZombieEntityRenderer {
	private final Identifier texture;
	private final float scale;

	public TexturedZombieRenderer(EntityRendererFactory.Context ctx, Identifier texture, float scale) {
		super(ctx);
		this.texture = texture;
		this.scale = scale;
	}

	@Override
	public Identifier getTexture(ZombieEntity entity) {
		return texture;
	}

	@Override
	protected void scale(ZombieEntity entity, MatrixStack matrices, float amount) {
		super.scale(entity, matrices, amount);
		matrices.scale(scale, scale, scale);
	}
}
