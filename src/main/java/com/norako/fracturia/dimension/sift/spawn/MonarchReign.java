package com.norako.fracturia.dimension.sift.spawn;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.Fracturia;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ce que le monde retient des Monarchs : s'il en est déjà tombé un, et les nids qui n'ont plus le leur. */
public final class MonarchReign extends SavedData {
	private static final Codec<MonarchReign> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.BOOL.fieldOf("beaten").forGetter(reign -> reign.beaten),
		BlockPos.CODEC.listOf().fieldOf("empty_nests").forGetter(reign -> List.copyOf(reign.emptyNests))
	).apply(instance, MonarchReign::new));
	private static final SavedDataType<MonarchReign> TYPE =
		new SavedDataType<>(Fracturia.id("monarch_reign"), MonarchReign::new, CODEC, null);

	private boolean beaten;
	private final Set<BlockPos> emptyNests;

	private MonarchReign() {
		this(false, List.of());
	}

	private MonarchReign(boolean beaten, List<BlockPos> emptyNests) {
		this.beaten = beaten;
		this.emptyNests = new HashSet<>(emptyNests);
	}

	public static MonarchReign get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Vrai dès qu'un Monarch a été vaincu dans ce monde : d'autres peuvent alors tomber n'importe où. */
	public boolean isBeaten() {
		return beaten;
	}

	public boolean isEmpty(BlockPos nest) {
		return emptyNests.contains(nest);
	}

	/** @param nest le nid de celui qui vient de mourir, s'il en avait un */
	public void fall(@Nullable BlockPos nest) {
		beaten = true;
		if (nest != null) {
			emptyNests.add(nest);
		}
		setDirty();
	}
}
