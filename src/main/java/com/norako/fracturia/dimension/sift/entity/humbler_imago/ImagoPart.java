package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Un morceau d'Humbler Imago que l'on peut frapper : invisible, il suit son corps et lui transmet les coups. */
public final class ImagoPart extends Entity {
	private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(ImagoPart.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(ImagoPart.class, EntityDataSerializers.INT);

	/** Places des morceaux au repos, en blocs. Son abdomen est la boîte du boss lui-même. */
	enum Shape {
		HEAD(0.0, 10.0, 1.2, 2.8F, 2.8F),
		CHEST(0.0, 7.3, 1.8, 3.8F, 3.8F),
		THORAX(0.0, 4.2, 1.0, 5.2F, 5.4F),
		RIGHT_FRONT_LEG(7.8, 5.1, 0.0, 2.0F, 4.4F),
		LEFT_FRONT_LEG(-7.8, 5.1, 0.0, 2.0F, 4.4F),
		RIGHT_MIDDLE_LEG(8.4, 1.4, 0.0, 2.0F, 4.6F),
		LEFT_MIDDLE_LEG(-8.4, 1.4, 0.0, 2.0F, 4.6F),
		RIGHT_BACK_LEG(7.7, -3.8, 0.0, 2.0F, 4.0F),
		LEFT_BACK_LEG(-7.7, -3.8, 0.0, 2.0F, 4.0F);

		private final double right;
		private final double ahead;
		private final double height;
		private final EntityDimensions size;

		Shape(double right, double ahead, double height, float width, float tall) {
			this.right = right;
			this.ahead = ahead;
			this.height = height;
			this.size = EntityDimensions.fixed(width, tall);
		}
	}

	public ImagoPart(EntityType<? extends ImagoPart> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static ImagoPart attach(ServerLevel level, HumblerImago imago, Shape shape) {
		ImagoPart part = new ImagoPart(FracturiaEntities.HUMBLER_IMAGO_PART, level);
		part.entityData.set(OWNER, imago.getId());
		part.entityData.set(SHAPE, shape.ordinal());
		part.follow(imago);
		level.addFreshEntity(part);
		return part;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(OWNER, -1);
		entityData.define(SHAPE, 0);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (SHAPE.equals(data)) {
			refreshDimensions();
		}
	}

	private Shape shape() {
		return Shape.values()[entityData.get(SHAPE)];
	}

	private HumblerImago owner() {
		return level().getEntity(entityData.get(OWNER)) instanceof HumblerImago imago ? imago : null;
	}

	/** Chacun des deux côtés le place d'après le corps : il ne prend aucun retard. */
	@Override
	public void tick() {
		super.tick();
		HumblerImago imago = owner();
		if (imago != null && imago.isAlive()) {
			follow(imago);
		} else if (!level().isClientSide()) {
			discard();
		}
	}

	private void follow(HumblerImago imago) {
		Shape shape = shape();
		Vec3 at = imago.point(shape.right, shape.ahead + imago.crawl());
		setPos(at.x, at.y + Math.max(0.0, shape.height - imago.slump()), at.z);
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		return shape().size;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	/** Un joueur ne peut pas le traverser sans être un peu repoussé. */
	@Override
	public boolean isPushable() {
		return true;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		HumblerImago imago = owner();
		return imago != null && imago.hurtServer(level, source, damage);
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}
}
