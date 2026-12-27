package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * La terre que remue un Humbler Burrower, chez le joueur seulement : le sillon derrière sa nageoire, les tas de mottes,
 * les gerbes. Chaque motte a la texture du sol d'où elle vient. Rien ne change dans le monde.
 */
public final class BurrowerDirt {
	private static final int MAX_CLODS = 500;
	private static final double GRAVITY = 0.055;
	/** On cherche le sol d'une motte à cette hauteur au-dessus et en dessous de lui. */
	private static final int SEARCH_UP = 3;
	private static final int SEARCH_DOWN = 4;
	/** Une motte tombée d'une paroi disparaît au plus tard après cette chute. */
	private static final double FALL = 8.0;

	/** Une motte. Elle grossit en sortant de terre et rapetisse en disparaissant. */
	public static final class Clod {
		private static final float GROW_TICKS = 2.0F;
		private static final float SHRINK = 0.35F;

		private final BlockState block;
		private final float size;
		private final float turn;
		private final float spin;
		private final int life;
		private final double floor;
		private Vec3 position;
		private Vec3 oldPosition;
		private Vec3 velocity;
		private int age;
		private int flown;

		private Clod(BlockState block, Vec3 position, Vec3 velocity, double floor, float size, int life, RandomSource random) {
			this.block = block;
			this.position = position;
			this.oldPosition = position;
			this.velocity = velocity;
			this.floor = floor;
			this.size = size;
			this.life = life;
			this.turn = random.nextFloat() * Mth.TWO_PI;
			this.spin = (random.nextFloat() - 0.5F) * 0.9F;
		}

		private boolean tick() {
			oldPosition = position;
			if (velocity != Vec3.ZERO) {
				flown++;
				velocity = velocity.subtract(0.0, GRAVITY, 0.0);
				position = position.add(velocity);
				if (position.y <= floor && velocity.y < 0.0) {
					position = new Vec3(position.x, floor, position.z);
					velocity = Vec3.ZERO;
				}
			}
			return ++age < life;
		}

		public BlockState block() {
			return block;
		}

		public Vec3 position(float partialTick) {
			return oldPosition.lerp(position, partialTick);
		}

		public float size(float partialTick) {
			float time = age + partialTick;
			float left = (life - time) / (life * SHRINK);
			return size * Mth.clamp(time / GROW_TICKS, 0.0F, 1.0F) * Mth.clamp(left, 0.0F, 1.0F);
		}

		public float turn(float partialTick) {
			return turn + spin * (velocity == Vec3.ZERO ? flown : flown + partialTick);
		}
	}

	private final Level level;
	private final RandomSource random = RandomSource.create();
	private final List<Clod> clods = new ArrayList<>();

	public BurrowerDirt(Level level) {
		this.level = level;
	}

	public List<Clod> clods() {
		return Collections.unmodifiableList(clods);
	}

	public void tick() {
		clods.removeIf(clod -> !clod.tick());
	}

	/** Le sillon : une motte de chaque côté de la nageoire, qui reste un moment derrière elle. */
	void furrow(Vec3 at, float yaw, Direction into) {
		Vec3 side = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
		for (int way = -1; way <= 1; way += 2) {
			double out = way * (0.28 + 0.3 * random.nextDouble());
			lay(at.add(side.scale(out)).add(jitter(0.12)), 0.2F + 0.2F * random.nextFloat(), 22 + random.nextInt(14), into);
		}
	}

	/** Un anneau de mottes autour d'un trou. */
	public void mound(Vec3 at, double radius, int count, int life) {
		for (int i = 0; i < count; i++) {
			float angle = Mth.TWO_PI * (i + random.nextFloat() * 0.7F) / count;
			double away = radius * (0.75 + 0.45 * random.nextDouble());
			lay(at.add(Mth.cos(angle) * away, 0.0, Mth.sin(angle) * away), 0.26F + 0.32F * random.nextFloat(), life + random.nextInt(12), Direction.DOWN);
		}
	}

	/** Une motte posée, à moitié enfoncée dans le sol ou dans la paroi. */
	private void lay(Vec3 at, float size, int life, Direction into) {
		BlockPos ground = ground(at, into);
		if (ground != null) {
			Vec3 on = surface(at, ground, into).subtract(into.getUnitVec3().scale(size * 0.1));
			add(new Clod(level.getBlockState(ground), on, Vec3.ZERO, 0.0, size, life, random));
		}
	}

	public void burst(Vec3 at, int count, double spread, double out, double up, float size) {
		burst(at, count, spread, out, up, size, Direction.DOWN);
	}

	/**
	 * Des mottes projetées hors du sol ou d'une paroi, qui retombent.
	 *
	 * @param out, up leur vitesse, sur les côtés et vers l'extérieur, en blocs par tick
	 * @param into    de quel côté est la terre
	 */
	void burst(Vec3 at, int count, double spread, double out, double up, float size, Direction into) {
		BlockPos ground = ground(at, into);
		if (ground == null) {
			return;
		}
		BlockState block = level.getBlockState(ground);
		for (int i = 0; i < count; i++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			double away = Math.sqrt(random.nextDouble());
			double speed = out * (0.25 + 0.75 * random.nextDouble());
			Vec3 side = around(angle, into);
			Vec3 from = surface(at.add(side.scale(spread * away)), ground, into);
			Vec3 velocity = side.scale(speed).subtract(into.getUnitVec3().scale(up * (0.35 + 0.75 * random.nextDouble())));
			double floor = into == Direction.DOWN ? from.y : height(from.subtract(into.getUnitVec3()), from.y - FALL);
			add(new Clod(block, from, velocity, floor, size * (0.5F + 0.9F * random.nextFloat()), 26 + random.nextInt(18), random));
		}
	}

	private void add(Clod clod) {
		if (clods.size() < MAX_CLODS) {
			clods.add(clod);
		}
	}

	private Vec3 jitter(double size) {
		return new Vec3((random.nextDouble() - 0.5) * 2.0 * size, 0.0, (random.nextDouble() - 0.5) * 2.0 * size);
	}

	/** Une direction le long de la surface du sol ou de la paroi. */
	private static Vec3 around(float angle, Direction into) {
		return switch (into.getAxis()) {
			case X -> new Vec3(0.0, Mth.cos(angle), Mth.sin(angle));
			case Y -> new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle));
			case Z -> new Vec3(Mth.cos(angle), Mth.sin(angle), 0.0);
		};
	}

	/** Hauteur du sol à cet endroit, ou otherwise s'il n'y en a pas tout près. */
	double height(Vec3 at, double otherwise) {
		BlockPos ground = ground(at, Direction.DOWN);
		return ground == null ? otherwise : surface(at, ground, Direction.DOWN).y;
	}

	/** Le premier bloc plein derrière une place libre, en allant dans cette direction. */
	private BlockPos ground(Vec3 at, Direction into) {
		BlockPos pos = BlockPos.containing(at.x, at.y + 0.1, at.z).relative(into, -SEARCH_UP);
		boolean open = false;
		for (int i = 0; i <= SEARCH_UP + SEARCH_DOWN; i++) {
			boolean solid = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
			if (solid && open) {
				return pos;
			}
			open = !solid;
			pos = pos.relative(into);
		}
		return null;
	}

	/** Ce point, ramené sur la face du bloc. */
	private Vec3 surface(Vec3 at, BlockPos ground, Direction into) {
		VoxelShape shape = level.getBlockState(ground).getCollisionShape(level, ground);
		Direction.Axis axis = into.getAxis();
		boolean far = into.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
		return at.with(axis, ground.get(axis) + (far ? shape.max(axis) : shape.min(axis)));
	}
}
