package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Pousse de Saulâme, commun ou pâle. Seule, elle donne un petit arbre ou un moyen. Quatre pousses en carré donnent un géant.
 */
public final class SoulwillowSaplingBlock extends SaplingBlock {
	public static final TreeGrower COMMON = grower("soulwillow", "small_soulwillow", "soulwillow", "giant_soulwillow");
	public static final TreeGrower PALE = grower("pale_soulwillow", "pale_soulwillow_small", "pale_soulwillow_medium", "pale_soulwillow_giant");

	public SoulwillowSaplingBlock(TreeGrower grower, BlockBehaviour.Properties properties) {
		super(grower, properties);
	}

	/** Elle pousse sur le sol du Sift, en plus des terres habituelles. */
	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(FracturiaTags.SIFT_GROUND) || super.mayPlaceOn(state, level, pos);
	}

	private static TreeGrower grower(String name, String small, String medium, String giant) {
		return new TreeGrower(
			"fracturia:" + name,
			WeightedList.of(new Weighted<>(tree(small), 2), new Weighted<>(tree(medium), 1)),
			WeightedList.of(tree(giant)),
			WeightedList.of(),
			null
		);
	}

	private static ResourceKey<Feature> tree(String name) {
		return ResourceKey.create(Registries.FEATURE, Fracturia.id("sift/" + name));
	}
}
