package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolem;
import com.norako.fracturia.dimension.sift.entity.echo_golem.WildEchoGolem;
import com.norako.fracturia.dimension.sift.entity.harmonizer.Harmonizer;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.PoisonClod;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.PoisonCloud;
import com.norako.fracturia.dimension.sift.entity.humbler_grub.AcidPuddle;
import com.norako.fracturia.dimension.sift.entity.humbler_grub.AcidSpit;
import com.norako.fracturia.dimension.sift.entity.humbler_grub.HumblerGrub;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.CarapaceTurret;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.FireWave;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.ImagoBolt;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.ImagoCrystal;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.ImagoPart;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.SporeBreath;
import com.norako.fracturia.dimension.sift.entity.humbler_mite.HumblerMite;
import com.norako.fracturia.dimension.sift.entity.humbler_mite.SporeCloud;
import com.norako.fracturia.dimension.sift.entity.humbler_nymph.HumblerNymph;
import com.norako.fracturia.dimension.sift.entity.hunter.Hunter;
import com.norako.fracturia.dimension.sift.entity.hunter.SoulWave;
import com.norako.fracturia.dimension.sift.entity.monarch.Monarch;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchEcho;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchFeather;
import com.norako.fracturia.dimension.sift.entity.nester.Nester;
import com.norako.fracturia.dimension.sift.entity.pollinator.Pollinator;
import com.norako.fracturia.dimension.sift.entity.pollinator.SeedGlobe;
import com.norako.fracturia.dimension.sift.entity.pollinator.SeedShard;
import com.norako.fracturia.dimension.sift.entity.scavenger.Scavenger;
import com.norako.fracturia.dimension.sift.entity.scavenger.ScavengerAfterimage;
import com.norako.fracturia.dimension.sift.entity.scavenger.SoulProjectile;
import com.norako.fracturia.dimension.sift.entity.scavenger.SoulsicknessPool;
import com.norako.fracturia.dimension.sift.entity.seedling.Seedling;
import com.norako.fracturia.dimension.sift.entity.sentinel.Sentinel;
import com.norako.fracturia.dimension.sift.entity.sentinel.SentinelDart;
import com.norako.fracturia.dimension.sift.entity.sprout.Sprout;
import com.norako.fracturia.dimension.sift.entity.singer.Singer;
import com.norako.fracturia.dimension.sift.entity.soul.WanderingSoul;
import com.norako.fracturia.dimension.sift.entity.stalker.Stalker;
import com.norako.fracturia.dimension.sift.entity.stalker.StalkerAfterimage;
import com.norako.fracturia.dimension.sift.entity.trapper.MagicPillar;
import com.norako.fracturia.dimension.sift.entity.trapper.Trapper;
import com.norako.fracturia.dimension.sift.entity.trapper.TrapperAfterimage;
import com.norako.fracturia.dimension.sift.entity.warden.SiftWarden;
import com.norako.fracturia.entity.boss.test.TestBoss;
import com.norako.fracturia.entity.projectile.CorruptedWeb;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Registre des entités de Fracturia, rangées par dimension.
 */
public final class FracturiaEntities {
	// ===== COMMUN =====

	/** Boss de test temporaire (étape 6). */
	public static final EntityType<TestBoss> TEST_BOSS = register(
		"test_boss",
		EntityType.Builder.of(TestBoss::new, MobCategory.MONSTER).sized(0.6f, 1.95f)
	);

	/** Toile tirée par les araignées corrompues. */
	public static final EntityType<CorruptedWeb> CORRUPTED_WEB = register(
		"corrupted_web",
		EntityType.Builder.<CorruptedWeb>of(CorruptedWeb::new, MobCategory.MISC).noLootTable().sized(0.4f, 0.4f).clientTrackingRange(4).updateInterval(10)
	);

	// ===== OVERWORLD =====

	// ===== NETHER =====

	// ===== END =====

	// ===== THE SIFT =====

	/** Golem qui danse devant l'autel du Sift pendant que le rituel commence. */
	public static final EntityType<EchoGolem> ECHO_GOLEM = register(
		"echo_golem",
		EntityType.Builder.<EchoGolem>of(EchoGolem::new, MobCategory.MISC).noLootTable().noSave().fireImmune().sized(1.6f, 3.0f).clientTrackingRange(8)
	);

	/** Echo Golem qui vit dans l'Echo Den, plus petit que celui du rituel. */
	public static final EntityType<WildEchoGolem> WILD_ECHO_GOLEM = register(
		"wild_echo_golem",
		EntityType.Builder.of(WildEchoGolem::new, MobCategory.AMBIENT).noLootTable().fireImmune().sized(1.2f, 2.25f).eyeHeight(1.2f).clientTrackingRange(8)
	);

	/** Le créateur des Echo Golems, qui vit avec eux. */
	public static final EntityType<Singer> SINGER = register(
		"singer",
		EntityType.Builder.of(Singer::new, MobCategory.AMBIENT).noLootTable().sized(1.0f, 3.0f).eyeHeight(2.65f).clientTrackingRange(8)
	);

	/** Warden du rituel du Sift, avec la taille et les réglages de celui de base. */
	public static final EntityType<SiftWarden> SIFT_WARDEN = register(
		"sift_warden",
		EntityType.Builder.of(SiftWarden::new, MobCategory.MONSTER).noLootTable().noSave().fireImmune().notInPeaceful().sized(0.9f, 2.9f)
			.passengerAttachments(3.15f).attach(EntityAttachment.WARDEN_CHEST, 0.0f, 1.6f, 0.0f).clientTrackingRange(16)
	);

	/** Âme à ramasser, sauvage ou laissée par un joueur mort. */
	public static final EntityType<WanderingSoul> SOUL = register(
		"soul",
		EntityType.Builder.<WanderingSoul>of(WanderingSoul::new, MobCategory.MISC).noLootTable().fireImmune().sized(0.5f, 0.8f)
			.clientTrackingRange(6).updateInterval(2)
	);

	/** Le plus faible des Sifteurs. */
	public static final EntityType<Seedling> SEEDLING = register(
		"seedling",
		EntityType.Builder.of(Seedling::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.75f, 0.8f).eyeHeight(0.55f).clientTrackingRange(8)
	);

	/** L'évolution du Seedling, qui crache des globes de graines. */
	public static final EntityType<Pollinator> POLLINATOR = register(
		"pollinator",
		EntityType.Builder.of(Pollinator::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.8f, 1.45f).eyeHeight(1.2f).clientTrackingRange(8)
	);
	public static final EntityType<SeedGlobe> SEED_GLOBE = register(
		"seed_globe",
		EntityType.Builder.<SeedGlobe>of(SeedGlobe::new, MobCategory.MISC).noLootTable().sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(5)
	);
	/** Les éclats d'un globe, qui ne vivent qu'un instant. */
	public static final EntityType<SeedShard> SEED_SHARD = register(
		"seed_shard",
		EntityType.Builder.<SeedShard>of(SeedShard::new, MobCategory.MISC).noLootTable().noSave().sized(0.15f, 0.15f).clientTrackingRange(4).updateInterval(20)
	);

	/** Le chasseur de la famille, qui galope, s'élance et mord. */
	public static final EntityType<Nester> NESTER = register(
		"nester",
		EntityType.Builder.of(Nester::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.9f, 2.2f).eyeHeight(1.9f).clientTrackingRange(8)
	);

	/** Le tireur de la famille, dont les feuilles s'envolent vers sa cible. */
	public static final EntityType<Sentinel> SENTINEL = register(
		"sentinel",
		EntityType.Builder.of(Sentinel::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.9f, 1.65f).eyeHeight(1.4f).clientTrackingRange(8)
	);
	public static final EntityType<SentinelDart> SENTINEL_DART = register(
		"sentinel_dart",
		EntityType.Builder.<SentinelDart>of(SentinelDart::new, MobCategory.MISC).noLootTable().noSave().sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(5)
	);
	/** Le soutien de la famille, qui flotte près des autres et les renforce. */
	public static final EntityType<Sprout> SPROUT = register(
		"sprout",
		EntityType.Builder.of(Sprout::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.95f, 3.3f).eyeHeight(2.9f).clientTrackingRange(8)
	);
	/** Le mini-boss de la famille. */
	public static final EntityType<Harmonizer> HARMONIZER = register(
		"harmonizer",
		EntityType.Builder.of(Harmonizer::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(1.8f, 5.8f).eyeHeight(5.1f).clientTrackingRange(10)
	);

	/** Le kamikaze des Fredonneurs, qui explose en laissant un nuage de spores. */
	public static final EntityType<HumblerMite> HUMBLER_MITE = register(
		"humbler_mite",
		EntityType.Builder.of(HumblerMite::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.85f, 0.9f).eyeHeight(0.4f).clientTrackingRange(8)
	);
	public static final EntityType<SporeCloud> SPORE_CLOUD = register(
		"spore_cloud",
		EntityType.Builder.<SporeCloud>of(SporeCloud::new, MobCategory.MISC).noLootTable().fireImmune().sized(SporeCloud.RADIUS * 2.0f, 1.5f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le plus lent des Fredonneurs, qui crache de l'acide de loin. */
	public static final EntityType<HumblerGrub> HUMBLER_GRUB = register(
		"humbler_grub",
		EntityType.Builder.of(HumblerGrub::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.85f, 1.4f).eyeHeight(1.0f).clientTrackingRange(8)
	);
	public static final EntityType<AcidSpit> ACID_SPIT = register(
		"acid_spit",
		EntityType.Builder.<AcidSpit>of(AcidSpit::new, MobCategory.MISC).noLootTable().sized(0.35f, 0.35f).clientTrackingRange(6).updateInterval(2)
	);
	public static final EntityType<AcidPuddle> ACID_PUDDLE = register(
		"acid_puddle",
		EntityType.Builder.<AcidPuddle>of(AcidPuddle::new, MobCategory.MISC).noLootTable().fireImmune().sized(AcidPuddle.RADIUS * 2.0f, 0.5f).clientTrackingRange(6).updateInterval(20)
	);

	/** Fredonneur rapide, qui tourne sur lui-même pour trancher avec ses bras-lames. */
	public static final EntityType<HumblerNymph> HUMBLER_NYMPH = register(
		"humbler_nymph",
		EntityType.Builder.of(HumblerNymph::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.8f, 2.3f).eyeHeight(1.6f).clientTrackingRange(8)
	);

	/** Le mini-boss des Fredonneurs, qui nage sous la terre. Il change de taille quand seule sa nageoire dépasse. */
	public static final EntityType<HumblerBurrower> HUMBLER_BURROWER = register(
		"humbler_burrower",
		EntityType.Builder.of(HumblerBurrower::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(2.2f, 1.9f).eyeHeight(1.2f).clientTrackingRange(10)
	);
	public static final EntityType<PoisonClod> POISON_CLOD = register(
		"poison_clod",
		EntityType.Builder.<PoisonClod>of(PoisonClod::new, MobCategory.MISC).noLootTable().sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(2)
	);
	public static final EntityType<PoisonCloud> POISON_CLOUD = register(
		"poison_cloud",
		EntityType.Builder.<PoisonCloud>of(PoisonCloud::new, MobCategory.MISC).noLootTable().fireImmune().sized(PoisonCloud.RADIUS * 2.0f, 1.4f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le boss des Fredonneurs. Sa boîte est celle de son abdomen ; le reste de son corps est fait de HUMBLER_IMAGO_PART. */
	public static final EntityType<HumblerImago> HUMBLER_IMAGO = register(
		"humbler_imago",
		EntityType.Builder.of(HumblerImago::new, MobCategory.MONSTER).noLootTable().notInPeaceful().fireImmune().sized(6.4f, 5.2f).eyeHeight(4.0f).clientTrackingRange(7)
	);
	public static final EntityType<ImagoPart> HUMBLER_IMAGO_PART = register(
		"humbler_imago_part",
		EntityType.Builder.<ImagoPart>of(ImagoPart::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(2.0f, 4.0f).clientTrackingRange(7).updateInterval(20)
	);
	public static final EntityType<CarapaceTurret> CARAPACE_TURRET = register(
		"carapace_turret",
		EntityType.Builder.of(CarapaceTurret::new, MobCategory.MONSTER).noLootTable().notInPeaceful().fireImmune().sized(1.4f, 1.4f).eyeHeight(1.0f).clientTrackingRange(6)
	);
	public static final EntityType<ImagoBolt> IMAGO_BOLT = register(
		"imago_bolt",
		EntityType.Builder.<ImagoBolt>of(ImagoBolt::new, MobCategory.MISC).noLootTable().sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(2)
	);
	public static final EntityType<ImagoCrystal> IMAGO_CRYSTAL = register(
		"imago_crystal",
		EntityType.Builder.<ImagoCrystal>of(ImagoCrystal::new, MobCategory.MISC).noLootTable().fireImmune().sized(1.2f, 2.0f).clientTrackingRange(6).updateInterval(20)
	);
	public static final EntityType<FireWave> FIRE_WAVE = register(
		"fire_wave",
		EntityType.Builder.<FireWave>of(FireWave::new, MobCategory.MISC).noLootTable().fireImmune().sized(1.0f, 1.0f).clientTrackingRange(6).updateInterval(20)
	);
	public static final EntityType<SporeBreath> SPORE_BREATH = register(
		"spore_breath",
		EntityType.Builder.<SporeBreath>of(SporeBreath::new, MobCategory.MISC).noLootTable().fireImmune().sized(1.0f, 1.0f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le premier Sculker : rapide, il enferme sa cible entre des piliers et file dès qu'il a griffé. */
	public static final EntityType<Trapper> TRAPPER = register(
		"trapper",
		EntityType.Builder.of(Trapper::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.8f, 1.8f).eyeHeight(1.35f).clientTrackingRange(8).updateInterval(1)
	);
	public static final EntityType<MagicPillar> MAGIC_PILLAR = register(
		"magic_pillar",
		EntityType.Builder.<MagicPillar>of(MagicPillar::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(MagicPillar.WIDTH, MagicPillar.HEIGHT).clientTrackingRange(6).updateInterval(20)
	);
	public static final EntityType<TrapperAfterimage> TRAPPER_AFTERIMAGE = register(
		"trapper_afterimage",
		EntityType.Builder.<TrapperAfterimage>of(TrapperAfterimage::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(0.8f, 1.8f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le deuxième Sculker : il attrape sa cible avec une chaîne magique, puis lui bondit dessus. */
	public static final EntityType<Hunter> HUNTER = register(
		"hunter",
		EntityType.Builder.of(Hunter::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.9f, 2.1f).eyeHeight(1.6f).clientTrackingRange(8).updateInterval(1)
	);
	public static final EntityType<SoulWave> SOUL_WAVE = register(
		"soul_wave",
		EntityType.Builder.<SoulWave>of(SoulWave::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(1.0f, 0.5f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le troisième Sculker : il garde ses distances et lance des projectiles d'âme qui suivent leur cible. */
	public static final EntityType<Scavenger> SCAVENGER = register(
		"scavenger",
		EntityType.Builder.of(Scavenger::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(1.2f, 1.75f).eyeHeight(1.4f).clientTrackingRange(8).updateInterval(1)
	);
	public static final EntityType<SoulProjectile> SOUL_PROJECTILE = register(
		"soul_projectile",
		EntityType.Builder.<SoulProjectile>of(SoulProjectile::new, MobCategory.MISC).noLootTable().noSave().sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(2)
	);
	public static final EntityType<SoulsicknessPool> SOULSICKNESS_POOL = register(
		"soulsickness_pool",
		EntityType.Builder.<SoulsicknessPool>of(SoulsicknessPool::new, MobCategory.MISC).noLootTable().noSave().fireImmune().sized(SoulsicknessPool.RADIUS * 2.0f, 0.5f).clientTrackingRange(6).updateInterval(20)
	);
	public static final EntityType<ScavengerAfterimage> SCAVENGER_AFTERIMAGE = register(
		"scavenger_afterimage",
		EntityType.Builder.<ScavengerAfterimage>of(ScavengerAfterimage::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(1.2f, 1.75f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le quatrième Sculker, et le plus rapide : de longues griffes, et une course qui laisse des images spectrales. */
	public static final EntityType<Stalker> STALKER = register(
		"stalker",
		EntityType.Builder.of(Stalker::new, MobCategory.MONSTER).noLootTable().notInPeaceful().sized(0.9f, 2.25f).eyeHeight(1.95f).clientTrackingRange(8).updateInterval(1)
	);
	public static final EntityType<StalkerAfterimage> STALKER_AFTERIMAGE = register(
		"stalker_afterimage",
		EntityType.Builder.<StalkerAfterimage>of(StalkerAfterimage::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(0.9f, 2.25f).clientTrackingRange(6).updateInterval(20)
	);

	/** Le dernier Sculker, boss ultime du Sift : il tombe du ciel sur son nid, et se bat avec son reflet. */
	public static final EntityType<Monarch> MONARCH = register(
		"monarch",
		EntityType.Builder.of(Monarch::new, MobCategory.MONSTER).noLootTable().notInPeaceful().fireImmune().sized(1.8f, 5.0f).eyeHeight(4.4f).clientTrackingRange(10).updateInterval(1)
	);
	public static final EntityType<MonarchEcho> MONARCH_ECHO = register(
		"monarch_echo",
		EntityType.Builder.<MonarchEcho>of(MonarchEcho::new, MobCategory.MONSTER).noLootTable().noSave().noSummon().notInPeaceful().fireImmune().sized(1.8f, 5.0f).eyeHeight(4.4f).clientTrackingRange(10).updateInterval(1)
	);
	public static final EntityType<MonarchFeather> MONARCH_FEATHER = register(
		"monarch_feather",
		EntityType.Builder.<MonarchFeather>of(MonarchFeather::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(2)
	);

	public static final EntityType<Boat> SOULWILLOW_BOAT = register("soulwillow_boat",
		boat((type, level) -> new Boat(type, level, () -> FracturiaItems.SOULWILLOW_BOAT)));
	public static final EntityType<ChestBoat> SOULWILLOW_CHEST_BOAT = register("soulwillow_chest_boat",
		boat((type, level) -> new ChestBoat(type, level, () -> FracturiaItems.SOULWILLOW_CHEST_BOAT)));

	public static final EntityType<Boat> PALE_SOULWILLOW_BOAT = register("pale_soulwillow_boat",
		boat((type, level) -> new Boat(type, level, () -> FracturiaItems.PALE_SOULWILLOW_BOAT)));
	public static final EntityType<ChestBoat> PALE_SOULWILLOW_CHEST_BOAT = register("pale_soulwillow_chest_boat",
		boat((type, level) -> new ChestBoat(type, level, () -> FracturiaItems.PALE_SOULWILLOW_CHEST_BOAT)));

	// ===== ARKONIA =====

	// ===== BIRUNIA =====

	// ===== ICEOLIA =====

	// ===== IRIDIA =====

	// ===== LUMINIA =====

	// ===== STELLARIA =====

	// ===== VELIA =====

	// ===== ZYPHIA =====

	// ===== XYLOGIA =====

	private FracturiaEntities() {
	}

	/** Les mesures de tous les bateaux du jeu. */
	private static <T extends AbstractBoat> EntityType.Builder<T> boat(EntityType.EntityFactory<T> factory) {
		return EntityType.Builder.of(factory, MobCategory.MISC).noLootTable().sized(1.375f, 0.5625f).eyeHeight(0.5625f).clientTrackingRange(10);
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Fracturia.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(TEST_BOSS, TestBoss.createAttributes());
		FabricDefaultAttributeRegistry.register(SIFT_WARDEN, SiftWarden.createAttributes());
		FabricDefaultAttributeRegistry.register(WILD_ECHO_GOLEM, WildEchoGolem.createAttributes());
		SpawnPlacements.register(WILD_ECHO_GOLEM, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildEchoGolem::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(SINGER, Singer.createAttributes());
		SpawnPlacements.register(SINGER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Singer::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(SEEDLING, Seedling.createAttributes());
		SpawnPlacements.register(SEEDLING, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Seedling::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(POLLINATOR, Pollinator.createAttributes());
		SpawnPlacements.register(POLLINATOR, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Pollinator::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(NESTER, Nester.createAttributes());
		SpawnPlacements.register(NESTER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Nester::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(SENTINEL, Sentinel.createAttributes());
		SpawnPlacements.register(SENTINEL, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Sentinel::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(SPROUT, Sprout.createAttributes());
		SpawnPlacements.register(SPROUT, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Sprout::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(HARMONIZER, Harmonizer.createAttributes());
		FabricDefaultAttributeRegistry.register(HUMBLER_MITE, HumblerMite.createAttributes());
		SpawnPlacements.register(HUMBLER_MITE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HumblerMite::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(HUMBLER_GRUB, HumblerGrub.createAttributes());
		SpawnPlacements.register(HUMBLER_GRUB, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HumblerGrub::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(HUMBLER_NYMPH, HumblerNymph.createAttributes());
		SpawnPlacements.register(HUMBLER_NYMPH, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HumblerNymph::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(HUMBLER_BURROWER, HumblerBurrower.createAttributes());
		FabricDefaultAttributeRegistry.register(HUMBLER_IMAGO, HumblerImago.createAttributes());
		FabricDefaultAttributeRegistry.register(CARAPACE_TURRET, CarapaceTurret.createAttributes());
		FabricDefaultAttributeRegistry.register(TRAPPER, Trapper.createAttributes());
		SpawnPlacements.register(TRAPPER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Trapper::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(HUNTER, Hunter.createAttributes());
		SpawnPlacements.register(HUNTER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Hunter::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(SCAVENGER, Scavenger.createAttributes());
		SpawnPlacements.register(SCAVENGER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Scavenger::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(STALKER, Stalker.createAttributes());
		SpawnPlacements.register(STALKER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Stalker::checkSpawnRules);
		FabricDefaultAttributeRegistry.register(MONARCH, Monarch.createAttributes());
		FabricDefaultAttributeRegistry.register(MONARCH_ECHO, MonarchEcho.createAttributes());
	}
}
