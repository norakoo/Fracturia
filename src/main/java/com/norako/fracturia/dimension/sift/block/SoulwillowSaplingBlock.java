package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaBlocks;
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
 * Pousse de Saulâme. Seule, elle donne un petit arbre ou un moyen. Quatre pousses en carré donnent un géant.
 */
public final class SoulwillowSaplingBlock extends SaplingBlock {
	private static final TreeGrower GROWER = new TreeGrower(
		"fracturia:soulwillow",
		WeightedList.of(new Weighted<>(tree("small_soulwillow"), 2), new Weighted<>(tree("soulwillow"), 1)),
		WeightedList.of(tree("giant_soulwillow")),
		WeightedList.of(),
		null
	);

	public SoulwillowSaplingBlock(BlockBehaviour.Properties properties) {
		super(GROWER, properties);
	}

	/** Elle pousse sur le sol du Sift, en plus des terres habituelles. */
	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(FracturiaBlocks.DREAMMOSS) || state.is(FracturiaBlocks.ECHORITE) || super.mayPlaceOn(state, level, pos);
	}

	private static ResourceKey<Feature> tree(String name) {
		return ResourceKey.create(Registries.FEATURE, Fracturia.id("sift/" + name));
	}
}
