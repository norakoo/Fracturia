package com.norako.fracturia.dimension.sift.forge;

import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaItems;
import com.norako.fracturia.registry.FracturiaMenus;
import com.norako.fracturia.registry.FracturiaParticles;
import com.norako.fracturia.registry.FracturiaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * La Forge d'âmes : une pièce, des éclats, et les âmes du joueur. Il maintient le bouton pour accorder la pièce ;
 * c'est le serveur qui compte le temps, et rien n'est dépensé avant la fin.
 */
public final class SoulForgeMenu extends AbstractContainerMenu {
	/** Combien de temps il faut maintenir le bouton, en ticks. */
	public static final int TUNING_TICKS = 40;
	public static final int START_BUTTON = 0;
	public static final int STOP_BUTTON = 1;

	/** Place des éléments, partagée avec l'écran. */
	public static final int WIDTH = 320;
	public static final int HEIGHT = 240;
	public static final int CENTER = WIDTH / 2;
	public static final int SHARDS_CENTER_X = CENTER + 120;
	public static final int SHARDS_CENTER_Y = 71;
	public static final int INVENTORY_X = CENTER - 80;
	public static final int INVENTORY_Y = 162;

	public static final int PIECE_SLOT = 0;
	public static final int SHARDS_SLOT = 1;
	private static final int INVENTORY_START = 2;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int INVENTORY_END = HOTBAR_START + 9;
	private static final long IDLE = -1L;

	private final Player player;
	private final ContainerLevelAccess access;
	private final SimpleContainer forge = new SimpleContainer(2) {
		@Override
		public void setChanged() {
			super.setChanged();
			// On a touché à la pièce ou aux éclats : l'accord en cours est perdu.
			tuningSince = IDLE;
		}
	};
	private long tuningSince = IDLE;

	public SoulForgeMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public SoulForgeMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(FracturiaMenus.SOUL_FORGE, containerId);
		this.player = inventory.player;
		this.access = access;
		addSlot(new PieceSlot(forge, PIECE_SLOT, CENTER - 8, 70));
		addSlot(new Slot(forge, SHARDS_SLOT, SHARDS_CENTER_X - 8, SHARDS_CENTER_Y - 8) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(FracturiaItems.SIFTITE_SHARD);
			}
		});
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
	}

	public ItemStack piece() {
		return forge.getItem(PIECE_SLOT);
	}

	public int shards() {
		return forge.getItem(SHARDS_SLOT).getCount();
	}

	/** Ce que la forge propose pour la pièce posée, ou null. */
	public @Nullable SoulForging forging() {
		return SoulForging.next(piece());
	}

	/** Vrai si le joueur a de quoi payer. En créatif, c'est gratuit. */
	public boolean canPay(SoulForging forging) {
		return player.hasInfiniteMaterials() || shards() >= forging.shards() && Souls.get(player).souls() >= forging.souls();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button == STOP_BUTTON) {
			tuningSince = IDLE;
			return true;
		}
		SoulForging forging = forging();
		if (button != START_BUTTON || forging == null || !canPay(forging)) {
			return false;
		}
		tuningSince = player.level().getGameTime();
		return true;
	}

	/** Appelé à chaque tick par le jeu, côté serveur. */
	@Override
	public void broadcastChanges() {
		if (tuningSince != IDLE && player instanceof ServerPlayer serverPlayer && player.level().getGameTime() - tuningSince >= TUNING_TICKS) {
			tuningSince = IDLE;
			tune(serverPlayer);
		}
		super.broadcastChanges();
	}

	private void tune(ServerPlayer player) {
		SoulForging forging = forging();
		if (forging == null || !canPay(forging)) {
			return;
		}
		if (!player.hasInfiniteMaterials()) {
			Souls.remove(player, forging.souls());
			forge.removeItem(SHARDS_SLOT, forging.shards());
		}
		forge.setItem(PIECE_SLOT, forging.result());
		access.execute((level, pos) -> celebrate(level, pos, forging.level()));
	}

	/** Plus l'accord est haut, plus la note est aiguë. */
	private static void celebrate(Level level, BlockPos pos, int tuning) {
		level.playSound(null, pos, FracturiaSounds.SOUL_FORGE_TUNED, SoundSource.BLOCKS, 1.0F, 0.8F + 0.15F * tuning);
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 12, 0.25, 0.2, 0.25, 0.04);
			serverLevel.sendParticles(FracturiaParticles.SIFT_MOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.0);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, FracturiaBlocks.SOUL_FORGE);
	}

	/** En partant, le joueur reprend ce qu'il a posé. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, forge));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		boolean moved;
		if (index < INVENTORY_START) {
			moved = moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true);
		} else {
			// D'abord dans la forge, sinon entre le sac et la barre d'objets.
			moved = moveItemStackTo(stack, PIECE_SLOT, INVENTORY_START, false)
				|| (index < HOTBAR_START ? moveItemStackTo(stack, HOTBAR_START, INVENTORY_END, false)
					: moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false));
		}
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if (stack.getCount() == original.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, stack);
		return original;
	}

	/** La pièce flotte dans le diapason : une seule à la fois, et l'écran la dessine lui-même en grand. */
	private static final class PieceSlot extends Slot {
		private PieceSlot(SimpleContainer container, int index, int x, int y) {
			super(container, index, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return SoulForging.accepts(stack);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean isHighlightable() {
			return false;
		}
	}
}
