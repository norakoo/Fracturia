package com.norako.fracturia.client.dimension.sift.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Poussière lumineuse du Sift : elle monte lentement en ondulant, apparaît et s'efface en douceur.
 */
public final class SiftMoteParticle extends SingleQuadParticle {
	private static final float SWAY = 0.0012F;
	private final float phase;
	private boolean spark;

	private SiftMoteParticle(ClientLevel level, double x, double y, double z, double rise, TextureAtlasSprite sprite, RandomSource random) {
		super(level, x, y, z, 0.0, 0.0, 0.0, sprite);
		phase = random.nextFloat() * Mth.TWO_PI;
		friction = 0.97F;
		hasPhysics = false;
		lifetime = random.nextIntBetweenInclusive(80, 180);
		quadSize = 0.05F + random.nextFloat() * 0.07F;
		setParticleSpeed((random.nextFloat() - 0.5F) * 0.03F, rise + random.nextFloat() * 0.01F, (random.nextFloat() - 0.5F) * 0.03F);
		if (random.nextInt(3) == 0) {
			setColor(0.96F, 0.62F, 1.0F);
		} else {
			setColor(0.55F, 0.95F, 1.0F);
		}
		setAlpha(0.0F);
	}

	/** Une étincelle : plus grosse, plus vive et plus brève qu'une poussière, visible tout de suite. */
	private void becomeSpark() {
		spark = true;
		lifetime = 14 + random.nextInt(12);
		quadSize *= 1.4F;
		xd *= 3.0;
		zd *= 3.0;
		setAlpha(1.0F);
	}

	@Override
	public void tick() {
		super.tick();
		xd += Mth.sin(phase + age * 0.08F) * SWAY;
		zd += Mth.cos(phase + age * 0.06F) * SWAY;
		yd += SWAY / 4.0F;
		float life = (float) age / lifetime;
		setAlpha(spark ? 1.0F - life * life : Mth.sin(life * Mth.PI));
	}

	@Override
	protected int getLightCoords(float partialTick) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	/** Sans élan vers le haut, c'est une poussière ; avec, c'est une étincelle. */
	public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
			double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			SiftMoteParticle mote = new SiftMoteParticle(level, x, y, z, ySpeed, sprites.get(random), random);
			if (ySpeed > 0.0) {
				mote.becomeSpark();
			}
			return mote;
		}
	}
}
