package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.entity.boss.test.TestBoss;
import com.norako.fracturia.entity.projectile.CorruptedWeb;
import com.norako.fracturia.entity.sift.EchoGolem;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registre des entités de Fracturia.
 */
public final class FracturiaEntities {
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

	/** Golem qui danse devant l'autel du Sift pendant que le rituel commence. */
	public static final EntityType<EchoGolem> ECHO_GOLEM = register(
		"echo_golem",
		EntityType.Builder.<EchoGolem>of(EchoGolem::new, MobCategory.MISC).noLootTable().noSave().fireImmune().sized(1.4f, 2.6f).clientTrackingRange(8)
	);

	private FracturiaEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Fracturia.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(TEST_BOSS, TestBoss.createAttributes());
	}
}
