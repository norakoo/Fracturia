package com.norako.fracturia.client.dimension.sift.entity.warden.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Le sol autour d'un impact : les fissures suivent le relief, et ses blocs sautent au passage de l'onde.
 * Rien ne change dans le monde.
 *
 * @param center impact, dans le monde
 * @param origin position du Warden, dans le monde
 */
record ShakenGround(Vec3 center, Vec3 origin, List<Cell> cells) {
	private static final int PIXELS_PER_BLOCK = 16;
	private static final int STEP_UP = 2;
	private static final int STEP_DOWN = 3;
	/** Durée du saut d'un bloc, en ticks. */
	private static final float JUMP_TICKS = 7.0F;

	/** Un bloc visible depuis le dessus. */
	private record Cell(BlockPos pos, float distance, MovingBlockRenderState block) {
	}

	/**
	 * L'onde qui soulève les blocs, partie de {@code core} blocs du centre.
	 *
	 * @param since  ticks depuis l'impact
	 * @param speed  en blocs par tick
	 * @param reach  distance où elle s'arrête
	 * @param height saut des blocs près du centre
	 */
	record Wave(float since, float core, float speed, float reach, float height) {
		private float lift(Cell cell) {
			float progress = (since - Math.max(0.0F, cell.distance - core) / speed) / JUMP_TICKS;
			if (cell.distance > reach || progress <= 0.0F || progress >= 1.0F || cell.block.blockState.getRenderShape() != RenderShape.MODEL) {
				return 0.0F;
			}
			return 4.0F * progress * (1.0F - progress) * height * (1.0F - 0.6F * cell.distance / reach);
		}
	}

	static ShakenGround scan(ClientLevel level, Vec3 center, Vec3 origin, int radius) {
		List<Cell> cells = new ArrayList<>();
		BlockPos middle = BlockPos.containing(center);
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				for (int y = STEP_UP; y >= -STEP_DOWN; y--) {
					BlockPos pos = middle.offset(x, y, z);
					BlockState state = level.getBlockState(pos);
					if (state.isCollisionShapeFullBlock(level, pos)) {
						if (y < STEP_UP) {
							cells.add(cell(level, pos, state, center));
						}
						break;
					}
				}
			}
		}
		return new ShakenGround(center, origin, cells);
	}

	private static Cell cell(ClientLevel level, BlockPos pos, BlockState state, Vec3 center) {
		MovingBlockRenderState block = new MovingBlockRenderState();
		block.randomSeedPos = pos;
		// Éclairé comme l'air au-dessus.
		block.blockPos = pos.above();
		block.blockState = state;
		block.biome = level.getBiome(pos);
		block.cardinalLighting = level.cardinalLighting();
		block.lightEngine = level.getLightEngine();
		float distance = (float) Math.hypot(pos.getX() + 0.5 - center.x, pos.getZ() + 0.5 - center.z);
		return new Cell(pos, distance, block);
	}

	/** @param size taille de l'image, en pixels ; {@code yaw} l'oriente comme le Warden */
	void crack(PoseStack pose, SubmitNodeCollector collector, Identifier texture, int size, float yaw, float alpha, Wave wave) {
		if (alpha <= 0.0F) {
			return;
		}
		float blocks = (float) size / PIXELS_PER_BLOCK;
		float cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
		float sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
		int color = ARGB.white(alpha);
		collector.submitCustomGeometry(pose, RenderTypes.eyes(texture), (last, buffer) -> {
			EffectBrush brush = new EffectBrush(last, buffer);
			for (Cell cell : cells) {
				if (cell.distance > blocks / 2.0F - 0.5F) {
					continue;
				}
				float y = (float) (cell.pos.getY() + 1.0 - origin.y) + wave.lift(cell) + 0.015F;
				for (int corner = 0; corner < 4; corner++) {
					// Dans cet ordre, la face visible est celle du dessus.
					int dx = corner >= 2 ? 1 : 0;
					int dz = corner == 1 || corner == 2 ? 1 : 0;
					float x = (float) (cell.pos.getX() + dx - center.x);
					float z = (float) (cell.pos.getZ() + dz - center.z);
					brush.vertex((float) (cell.pos.getX() + dx - origin.x), y, (float) (cell.pos.getZ() + dz - origin.z),
						0.5F + (x * cos + z * sin) / blocks, 0.5F + (z * cos - x * sin) / blocks, color);
				}
			}
		});
	}

	void jump(PoseStack pose, SubmitNodeCollector collector, Wave wave) {
		for (Cell cell : cells) {
			float lift = wave.lift(cell);
			if (lift <= 0.0F) {
				continue;
			}
			pose.pushPose();
			pose.translate(cell.pos.getX() - origin.x, cell.pos.getY() - origin.y + lift, cell.pos.getZ() - origin.z);
			collector.submitMovingBlock(pose, cell.block, 0);
			pose.popPose();
		}
	}
}
