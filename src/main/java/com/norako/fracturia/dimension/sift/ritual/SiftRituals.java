package com.norako.fracturia.dimension.sift.ritual;

import com.mojang.serialization.Codec;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.block.SonorousDeepslateBlock;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolem;
import com.norako.fracturia.dimension.sift.entity.warden.SiftWarden;
import com.norako.fracturia.dimension.sift.portal.SiftGate;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Instruments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.InstrumentComponent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/**
 * Les rituels de toutes les Ancient Cities d'une dimension, sauvegardés avec le monde.
 */
public final class SiftRituals extends SavedData {
	/** Distance entre l'Echo Golem et les ardoises. */
	private static final double GOLEM_DISTANCE = 2.0;
	/** Les Wardens sortent du sol autour d'un point situé devant l'autel. */
	private static final double WARDEN_DISTANCE = 7.0;
	private static final int WARDEN_SPREAD = 3;
	private static final int WARDEN_SPREAD_HEIGHT = 6;
	private static final int WARDEN_ATTEMPTS = 40;
	/** Distance à laquelle les joueurs subissent l'Obscurité quand la mélodie est fausse, et en sont libérés pour un indice. */
	private static final int DARKNESS_RANGE = 24;
	/** Distance maximale entre l'autel et une colonne de son portail. */
	private static final int PORTAL_RANGE = 32;
	/** Temps entre deux nuages d'âmes au-dessus des notes déjà jouées. */
	private static final int PLAYED_NOTE_INTERVAL = 10;

	private static final Codec<SiftRituals> CODEC = SiftRitual.CODEC.listOf()
		.xmap(SiftRituals::new, rituals -> rituals.rituals)
		.fieldOf("rituals").codec();
	private static final SavedDataType<SiftRituals> TYPE =
		new SavedDataType<>(Fracturia.id("sift_rituals"), SiftRituals::new, CODEC, null);

	private final List<SiftRitual> rituals;
	/** Les indices en train d'être joués. Ils durent quelques secondes : inutile de les sauvegarder. */
	private final List<SiftClue> clues = new ArrayList<>();

	private SiftRituals() {
		this(List.of());
	}

	private SiftRituals(List<SiftRitual> rituals) {
		this.rituals = new ArrayList<>(rituals);
	}

	public static void register() {
		UseItemCallback.EVENT.register(SiftRituals::onUseItem);
		ServerTickEvents.END_LEVEL_TICK.register(level -> get(level).tick(level));
	}

	private static SiftRituals get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	private static InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel serverLevel && !player.isSpectator()
			&& isSingHorn(stack) && !player.getCooldowns().isOnCooldown(stack)) {
			SiftAltar.find(level, player.blockPosition()).ifPresent(slots -> get(serverLevel).onHorn(serverLevel, slots));
		}
		// La corne sonne normalement dans tous les cas.
		return InteractionResult.PASS;
	}

	/** Vrai pour une corne de chèvre « Sing ». */
	public static boolean isSingHorn(ItemStack stack) {
		InstrumentComponent instrument = stack.get(DataComponents.INSTRUMENT);
		return instrument != null && instrument.instrument().is(Instruments.SING_GOAT_HORN);
	}

	/**
	 * L'Echo Golem vient au premier appel, et quand l'autel s'est éteint après une erreur.
	 * Sinon, un Warden sort s'il manque des blocs musicaux.
	 */
	private void onHorn(ServerLevel level, List<BlockPos> slots) {
		Optional<SiftRitual> ritual = rituals.stream().filter(known -> known.slots().equals(slots)).findFirst();
		if (ritual.isEmpty()) {
			rituals.add(SiftRitual.create(slots, level.getRandom()));
			setDirty();
			callGolem(level, slots);
		} else if (ritual.get().silenced()) {
			replace(ritual.get(), ritual.get().recall());
			callGolem(level, slots);
		} else {
			callWarden(level, ritual.get());
		}
	}

	private void replace(SiftRitual before, SiftRitual after) {
		rituals.set(rituals.indexOf(before), after);
		setDirty();
	}

	/** Fait sortir l'Echo Golem devant l'autel, dos aux blocs musicaux et face aux joueurs. */
	private static void callGolem(ServerLevel level, List<BlockPos> slots) {
		level.playSound(null, slots.get(slots.size() / 2), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 2.0F, 0.6F);
		Vec3 forward = forward(slots);
		Vec3 pos = inFront(slots, GOLEM_DISTANCE);

		EchoGolem golem = new EchoGolem(FracturiaEntities.ECHO_GOLEM, level);
		float yaw = (float) Math.toDegrees(Math.atan2(forward.x, -forward.z));
		golem.snapTo(pos.x, pos.y, pos.z, yaw, 0.0F);
		level.addFreshEntity(golem);
		SiftAltarDiscovery.onAwakened(level, slots.getFirst());
	}

	/** Fait sortir un Warden du sol, sauf s'il y en a déjà un pour cet autel, si les 8 blocs sont posés ou si le portail est ouvert. */
	private static void callWarden(ServerLevel level, SiftRitual ritual) {
		BlockPos altar = ritual.slots().getFirst();
		if (ritual.isRevealing() || ritual.isSolved() || isComplete(level, ritual)
			|| !level.getEntities(FracturiaEntities.SIFT_WARDEN, warden -> warden.isAlive() && warden.belongsTo(altar)).isEmpty()) {
			return;
		}
		SpawnUtil.trySpawnMob(FracturiaEntities.SIFT_WARDEN, EntitySpawnReason.TRIGGERED, level,
			BlockPos.containing(inFront(ritual.slots(), WARDEN_DISTANCE)), WARDEN_ATTEMPTS, WARDEN_SPREAD, WARDEN_SPREAD_HEIGHT,
			SpawnUtil.Strategy.ON_TOP_OF_COLLIDER, true).ifPresent(warden -> warden.setAltar(altar));
	}

	private static boolean isComplete(ServerLevel level, SiftRitual ritual) {
		return ritual.slots().stream().allMatch(slot -> hasNote(level, slot));
	}

	private static boolean hasNote(ServerLevel level, BlockPos slot) {
		return level.getBlockState(slot.above()).is(FracturiaBlocks.SOUL_NOTE_BLOCK);
	}

	/** La direction du cadre, vue depuis les ardoises : un quart de tour depuis l'axe gauche-droite. */
	private static Vec3 forward(List<BlockPos> slots) {
		Vec3 along = Vec3.atLowerCornerOf(slots.getLast().subtract(slots.getFirst())).normalize();
		return new Vec3(along.z, 0.0, -along.x);
	}

	/** Le point situé devant le milieu de l'autel, du côté des joueurs. */
	private static Vec3 inFront(List<BlockPos> slots, double distance) {
		return Vec3.atBottomCenterOf(slots.getFirst()).add(Vec3.atBottomCenterOf(slots.getLast())).scale(0.5)
			.subtract(forward(slots).scale(distance));
	}

	private void tick(ServerLevel level) {
		for (int i = 0; i < rituals.size(); i++) {
			SiftRitual ritual = rituals.get(i);
			if (!ritual.slots().stream().allMatch(level::isLoaded)) {
				continue;
			}
			if (level.getGameTime() % PLAYED_NOTE_INTERVAL == 0) {
				ritual.played().forEach(slot -> soulsAbove(level, ritual.slots().get(slot), 1));
			}
			if (ritual.isRevealing()) {
				int slot = ritual.slotToReveal();
				if (slot >= 0) {
					reveal(level, ritual, slot);
				}
				rituals.set(i, ritual.tick());
				setDirty();
			}
			if (ritual.isOpening() && SiftOpening.grow(level, ritual.slots(), ritual.opening())) {
				rituals.set(i, ritual.open());
				setDirty();
				if (ritual.opening() == SiftOpening.DURATION) {
					level.playSound(null, center(ritual), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.6F);
				}
			}
		}
		tickClues(level);
	}

	private void tickClues(ServerLevel level) {
		for (SiftClue clue : clues) {
			int slot = clue.slotToPlay();
			if (slot >= 0) {
				BlockPos pos = clue.slots().get(slot);
				playNote(level, pos, slot);
				soulsAbove(level, pos, 25);
			}
		}
		clues.replaceAll(SiftClue::tick);
		clues.removeIf(SiftClue::isFinished);
	}

	/** Un Warden du rituel meurt : l'autel joue un morceau de la mélodie, que les joueurs doivent retenir. */
	public static void onWardenKilled(ServerLevel level, BlockPos altar) {
		SiftRituals rituals = get(level);
		rituals.ritualAt(altar).ifPresent(ritual -> {
			int placed = (int) ritual.slots().stream().filter(slot -> hasNote(level, slot)).count();
			rituals.clues.add(SiftClue.create(ritual, placed));
			// L'Obscurité du Warden cacherait les blocs qui résonnent.
			level.getPlayers(player -> player.blockPosition().closerThan(altar, DARKNESS_RANGE))
				.forEach(player -> player.removeEffect(MobEffects.DARKNESS));
		});
	}

	private static void reveal(ServerLevel level, SiftRitual ritual, int slot) {
		BlockPos pos = ritual.slots().get(slot);
		setActivated(level, pos, true);
		if (ritual.given().contains(slot)) {
			level.destroyBlock(pos.above(), true);
			level.setBlockAndUpdate(pos.above(), FracturiaBlocks.SOUL_NOTE_BLOCK.defaultBlockState());
		}
		if (hasNote(level, pos)) {
			playNote(level, pos, slot);
		} else {
			level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6F, 1.4F);
		}
	}

	private static BlockPos center(SiftRitual ritual) {
		return ritual.slots().get(ritual.slots().size() / 2);
	}

	private static void setActivated(ServerLevel level, BlockPos slot, boolean activated) {
		BlockState state = level.getBlockState(slot);
		if (state.is(FracturiaBlocks.SONOROUS_DEEPSLATE)) {
			level.setBlockAndUpdate(slot, state.setValue(SonorousDeepslateBlock.ACTIVATED, activated));
		}
	}

	private Optional<SiftRitual> ritualAt(BlockPos slot) {
		return rituals.stream().filter(ritual -> ritual.slots().contains(slot)).findFirst();
	}

	/** Un joueur vient de poser un bloc musical : sa note résonne, et le Warden suivant sort s'il manque encore des blocs. */
	public static void onNotePlaced(ServerLevel level, BlockPos slot) {
		get(level).ritualAt(slot).ifPresent(ritual -> {
			playNote(level, slot, ritual.slots().indexOf(slot));
			if (isComplete(level, ritual)) {
				level.playSound(null, slot, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 2.0F, 0.6F);
			} else {
				callWarden(level, ritual);
			}
		});
	}

	/** Un joueur touche un bloc musical : sa note résonne, et compte dans la mélodie si l'autel est complet. */
	public static void onNotePlayed(ServerLevel level, BlockPos slot) {
		SiftRituals rituals = get(level);
		rituals.ritualAt(slot).ifPresent(ritual -> {
			if (!level.getBlockState(slot).getValue(SonorousDeepslateBlock.ACTIVATED)) {
				level.playSound(null, slot, SoundEvents.SCULK_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 0.5F);
				return;
			}
			int index = ritual.slots().indexOf(slot);
			playNote(level, slot, index);
			// Chaque bloc ne compte qu'une fois : le toucher à nouveau fait seulement résonner sa note.
			if (!ritual.isRevealing() && !ritual.played().contains(index) && isComplete(level, ritual)) {
				rituals.addToMelody(level, ritual, index);
			}
		});
	}

	/** La mélodie n'est jugée qu'à la dernière note : on ne peut pas la deviner note par note. */
	private void addToMelody(ServerLevel level, SiftRitual ritual, int index) {
		SiftRitual next = ritual.play(index);
		BlockPos center = center(ritual);
		if (next.played().size() < next.melody().size()) {
			replace(ritual, next);
		} else if (next.isSolved()) {
			replace(ritual, next);
			next.slots().forEach(slot -> soulsAbove(level, slot, 20));
			level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0F, 0.6F);
		} else {
			replace(ritual, ritual.silence());
			ritual.slots().forEach(slot -> setActivated(level, slot, false));
			level.playSound(null, center, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 3.0F, 0.6F);
			Warden.applyDarknessAround(level, Vec3.atCenterOf(center), null, DARKNESS_RANGE);
		}
	}

	/** La mélodie de l'autel le plus proche, si son rituel a commencé. */
	public static Optional<List<Integer>> melodyNear(ServerLevel level, BlockPos center) {
		return SiftAltar.find(level, center).flatMap(slots -> get(level).ritualAt(slots.getFirst())).map(SiftRitual::melody);
	}

	/** L'ouverture du portail déjà ouvert qui passe par cette colonne, quelle que soit sa hauteur. On en sort face à l'autel. */
	public static Optional<SiftGate> openGateAt(ServerLevel level, BlockPos column) {
		for (SiftRitual ritual : get(level).rituals) {
			if (!ritual.isSolved() || !center(ritual).atY(column.getY()).closerThan(column, PORTAL_RANGE)) {
				continue;
			}
			// Personne n'est peut-être encore là-bas : il faut charger la cité pour y chercher le cadre.
			ChunkPos.rangeClosed(ChunkPos.containing(center(ritual)), 2).forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
			BoundingBox frame = SiftAltar.frame(level, ritual.slots()).orElse(null);
			if (frame != null && frame.isInside(column.atY(frame.minY()))) {
				Direction front = Direction.getApproximateNearest(forward(ritual.slots()).reverse());
				Direction along = front.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
				return Optional.of(new SiftGate(
					new BlockPos(frame.minX(), frame.minY() + 1, frame.minZ()).relative(along),
					new BlockPos(frame.maxX(), frame.minY() + 1, frame.maxZ()).relative(along, -1), front));
			}
		}
		return Optional.empty();
	}

	private static void playNote(ServerLevel level, BlockPos slot, int index) {
		level.playSound(null, slot.above(), FracturiaSounds.SIFT_NOTES.get(index), SoundSource.RECORDS, 2.0F, 1.0F);
		soulsAbove(level, slot, 8);
	}

	private static void soulsAbove(ServerLevel level, BlockPos slot, int count) {
		level.sendParticles(ParticleTypes.SCULK_SOUL, slot.getX() + 0.5, slot.getY() + 2.1, slot.getZ() + 0.5, count, 0.2, 0.2, 0.2, 0.03);
	}
}
