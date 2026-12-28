package com.norako.fracturia.client.dimension.sift.forge;

import com.mojang.blaze3d.platform.InputConstants;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.hud.SoulLantern;
import com.norako.fracturia.dimension.sift.forge.SoulForgeMenu;
import com.norako.fracturia.dimension.sift.forge.SoulForging;
import com.norako.fracturia.dimension.sift.item.SiftiteTuning;
import com.norako.fracturia.dimension.sift.soul.SoulReserve;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaSounds;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * L'écran de la Forge d'âmes : la pièce flotte dans un diapason géant, entre la lanterne à âmes et les éclats.
 * On maintient le bouton pour l'accorder ; lâcher avant la fin ne coûte rien.
 */
public final class SoulForgeScreen extends AbstractContainerScreen<SoulForgeMenu> {
	private static final Identifier SHEET = Fracturia.id("textures/gui/sift/soul_forge.png");
	private static final int SHEET_SIZE = 256;
	private static final Identifier GLOW = Fracturia.id("textures/gui/sift/soul_forge_glow.png");
	private static final int GLOW_SIZE = 128;

	private static final int GOLD = 0xFFF0BF5E;
	private static final int DARK_GOLD = 0xFF8A5426;
	private static final int CYAN = 0xFF8BE0EC;
	private static final int LILAC = 0xFFD6C4F0;
	private static final int RED = 0xFFE8606E;
	private static final int GRAY = 0xFF9688B0;
	private static final int VIOLET_GLOW = 0x7A48BE;
	private static final int WHITE = 0xFFFFFFFF;

	private static final int CENTER = SoulForgeMenu.CENTER;
	/** La pièce est dessinée trois fois plus grande qu'une case. */
	private static final int PIECE_SIZE = 48;
	private static final int PIECE_Y = 54;
	private static final int PIECE_CENTER_Y = 76;
	private static final int FORK_Y = 27;
	private static final int FORK_HEIGHT = 85;
	private static final int FORK_LEFT = 34;
	private static final int FORK_RIGHT = 26;
	private static final int ARC_Y = 112;
	private static final int[][] LEVEL_CRYSTALS = {{-20, 130}, {0, 136}, {20, 130}};
	private static final int LANTERN_X = CENTER - 146;
	private static final int LANTERN_Y = 36;
	private static final int LANTERN_TEXT_X = CENTER - 120;
	private static final int PRICE_Y = 109;
	private static final int SHARD_RING = 29;
	private static final int BUTTON_Y = 143;
	private static final int BUTTON_HEIGHT = 15;
	private static final int BUTTON_WIDTH = 118;
	private static final int GAINS_X = CENTER + 66;
	private static final int GAINS_Y = 118;
	private static final int GAINS_STEP = 9;

	private static final int CELEBRATION_TICKS = 24;
	private static final int HUM_INTERVAL = 8;

	private final Inventory inventory;
	private int age;
	/** Le joueur maintient le bouton. */
	private boolean holding;
	private int tuning;
	private int previousTuning;
	private int celebration;
	private float shownSouls = -1.0F;
	private float previousSouls;

	/** La pièce posée au dernier tick, et tout ce qu'on en a déduit. */
	private ItemStack piece = ItemStack.EMPTY;
	private @Nullable SoulForging forging;
	private List<ForgeGain> gains = List.of();
	private int[] outline = {};

	public SoulForgeScreen(SoulForgeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, SoulForgeMenu.WIDTH, SoulForgeMenu.HEIGHT);
		this.inventory = inventory;
	}

	// ---------- à chaque tick

	@Override
	protected void containerTick() {
		super.containerTick();
		age++;
		if (celebration > 0) {
			celebration--;
		}
		if (!ItemStack.matches(piece, menu.piece())) {
			pieceChanged();
		}
		if (holding && (forging == null || !menu.canPay(forging))) {
			release();
		}
		previousTuning = tuning;
		if (holding) {
			if (tuning % HUM_INTERVAL == 0 && tuning < SoulForgeMenu.TUNING_TICKS) {
				float pitch = 0.6F + 0.9F * tuning / SoulForgeMenu.TUNING_TICKS;
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(FracturiaSounds.SOUL_FORGE_TUNING, pitch, 0.7F));
			}
			tuning = Math.min(tuning + 1, SoulForgeMenu.TUNING_TICKS);
		}
		tickLantern();
	}

	private void pieceChanged() {
		if (holding && forging != null && ItemStack.matches(forging.result(), menu.piece())) {
			celebration = CELEBRATION_TICKS;
		}
		holding = false;
		tuning = 0;
		piece = menu.piece().copy();
		forging = menu.forging();
		gains = forging == null ? List.of() : ForgeGain.between(piece, forging.result(), minecraft.getLanguageManager().getSelected());
		outline = forging == null ? new int[0] : PieceOutline.of(forging.result(), PIECE_SIZE);
	}

	/** Pendant l'accord, la lanterne se vide pour de vrai. Si on lâche, elle se remplit de nouveau. */
	private void tickLantern() {
		float souls = Souls.get(inventory.player).souls();
		if (shownSouls < 0.0F) {
			shownSouls = souls;
		}
		previousSouls = shownSouls;
		if (holding && forging != null && !isFree()) {
			shownSouls = souls - (float) forging.souls() * tuning / SoulForgeMenu.TUNING_TICKS;
		} else {
			shownSouls += (souls - shownSouls) * 0.35F;
			if (Math.abs(souls - shownSouls) < 0.4F) {
				shownSouls = souls;
			}
		}
	}

	private boolean isFree() {
		return inventory.player.hasInfiniteMaterials();
	}

	// ---------- la souris

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && isOverButton(event.x(), event.y())) {
			if (!holding && forging != null && menu.canPay(forging)) {
				holding = true;
				tuning = 0;
				previousTuning = 0;
				celebration = 0;
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SoulForgeMenu.START_BUTTON);
			}
			return true;
		}
		// On ne touche à rien pendant l'accord.
		return holding || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (holding && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			release();
			return true;
		}
		return super.mouseReleased(event);
	}

	private void release() {
		holding = false;
		tuning = 0;
		previousTuning = 0;
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SoulForgeMenu.STOP_BUTTON);
	}

	private boolean isOverButton(double mouseX, double mouseY) {
		int width = buttonWidth(buttonText());
		double x = mouseX - leftPos - (CENTER - width / 2);
		double y = mouseY - topPos - BUTTON_Y;
		return x >= 0 && x < width && y >= 0 && y < BUTTON_HEIGHT;
	}

	/** On attrape la pièce n'importe où sur son grand dessin. */
	@Override
	protected boolean isHovering(int left, int top, int width, int height, double mouseX, double mouseY) {
		Slot slot = menu.getSlot(SoulForgeMenu.PIECE_SLOT);
		if (left == slot.x && top == slot.y) {
			return super.isHovering(CENTER - PIECE_SIZE / 2, PIECE_Y, PIECE_SIZE, PIECE_SIZE, mouseX, mouseY);
		}
		return super.isHovering(left, top, width, height, mouseX, mouseY);
	}

	// ---------- le dessin

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		// Les textes sont posés avec le décor.
	}

	@Override
	protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
		if (slot.index != SoulForgeMenu.PIECE_SLOT) {
			super.extractSlot(graphics, slot, mouseX, mouseY);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		extractBlurredBackground(graphics);
		graphics.fillGradient(0, 0, width, height, 0xB4110918, 0xD00B0612);
		graphics.pose().pushMatrix();
		graphics.pose().translate(leftPos, topPos);

		float time = (age + partialTick) / 20.0F;
		float progress = Mth.lerp(partialTick, previousTuning, tuning) / SoulForgeMenu.TUNING_TICKS;
		float joy = Math.max(0.0F, celebration - partialTick) / CELEBRATION_TICKS;

		glow(graphics, CENTER, 100, 380, 280, ARGB.color(150, VIOLET_GLOW));
		extractWaves(graphics, time, Math.max(progress, joy));
		if (progress > 0.0F || joy > 0.0F) {
			int size = 90 + Math.round(60 * Math.max(progress, joy));
			glow(graphics, CENTER, PIECE_CENTER_Y, size, size, ARGB.color(0.7F * Math.max(progress, joy), CYAN));
		}
		extractFork(graphics, time, progress, joy);
		sheet(graphics, CENTER - 88, SoulForgeMenu.INVENTORY_Y - 5, 0, 0, 176, 83);
		extractLantern(graphics, partialTick, progress);
		extractShards(graphics, progress);
		extractPiece(graphics, time, progress, joy);
		if (progress > 0.0F) {
			extractFlight(graphics, time);
		}
		if (joy > 0.0F) {
			extractSparks(graphics, joy);
		}
		extractTexts(graphics, progress);
		extractButton(graphics, mouseX, mouseY, progress);

		graphics.pose().popMatrix();
		minecraft.gui.hud.extractDeferredSubtitles();
	}

	private static void sheet(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, u, v, width, height, SHEET_SIZE, SHEET_SIZE);
	}

	private static void glow(GuiGraphicsExtractor graphics, int centerX, int centerY, int width, int height, int color) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, centerX - width / 2, centerY - height / 2, 0.0F, 0.0F, width, height,
			GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, color);
	}

	private static void dot(GuiGraphicsExtractor graphics, int x, int y, int color) {
		graphics.fill(x, y, x + 1, y + 1, color);
	}

	/** Les ondes du diapason, pendant l'accord et juste après. */
	private static void extractWaves(GuiGraphicsExtractor graphics, float time, float strength) {
		if (strength <= 0.0F) {
			return;
		}
		for (int wave = 0; wave < 5; wave++) {
			float radius = (time * 26.0F + wave * 17.0F) % 85.0F;
			int color = ARGB.color(0.47F * (1.0F - radius / 85.0F) * strength, CYAN);
			int points = 24 + Math.round(radius * 1.4F);
			for (int point = 0; point < points; point++) {
				float angle = Mth.TWO_PI * point / points;
				int y = PIECE_CENTER_Y + Math.round(Mth.sin(angle) * radius * 0.8F);
				if (y < BUTTON_Y) {
					dot(graphics, CENTER + Math.round(Mth.cos(angle) * radius * 1.5F), y, color);
				}
			}
		}
	}

	private void extractFork(GuiGraphicsExtractor graphics, float time, float progress, float joy) {
		int shake = progress > 0.0F && (int) (time * 22.0F) % 2 == 0 ? 1 : 0;
		int u = progress > 0.3F || joy > 0.3F ? 190 : 180;
		sheet(graphics, CENTER - FORK_LEFT - shake, FORK_Y, u, 0, 8, FORK_HEIGHT);
		sheet(graphics, CENTER + FORK_RIGHT + shake, FORK_Y, u, 0, 8, FORK_HEIGHT);
		sheet(graphics, CENTER - 36, ARC_Y, 0, 84, 72, 34);
		int level = SiftiteTuning.levelOf(piece);
		for (int i = 0; i < LEVEL_CRYSTALS.length; i++) {
			int look = i >= level ? 0 : joy > 0.0F ? 2 : 1;
			sheet(graphics, CENTER + LEVEL_CRYSTALS[i][0] - 5, LEVEL_CRYSTALS[i][1] - 5, 156 + look * 12, 90, 11, 11);
		}
	}

	private void extractLantern(GuiGraphicsExtractor graphics, float partialTick, float progress) {
		SoulReserve reserve = Souls.get(inventory.player);
		float souls = shownSouls < 0.0F ? reserve.souls() : Mth.lerp(partialTick, previousSouls, shownSouls);
		graphics.pose().pushMatrix();
		graphics.pose().translate(LANTERN_X, LANTERN_Y);
		graphics.pose().scale(2.0F, 2.0F);
		SoulLantern.extractLantern(graphics, 0, 0, souls / reserve.capacity(), age + partialTick);
		graphics.pose().popMatrix();

		graphics.centeredText(font, Math.round(souls) + " / " + reserve.capacity(), LANTERN_TEXT_X, PRICE_Y, CYAN);
		if (forging != null && celebration == 0) {
			boolean enough = isFree() || reserve.souls() >= forging.souls();
			graphics.centeredText(font, Component.literal("-").append(souls(forging.souls())), LANTERN_TEXT_X, PRICE_Y + 11, enough ? LILAC : RED);
		}
	}

	/** La case des éclats, et un losange par éclat demandé tout autour. */
	private void extractShards(GuiGraphicsExtractor graphics, float progress) {
		int x = SoulForgeMenu.SHARDS_CENTER_X;
		int y = SoulForgeMenu.SHARDS_CENTER_Y;
		sheet(graphics, x - SHARD_RING, y - SHARD_RING, 74, 84, 59, 59);
		sheet(graphics, x - 9, y - 9, 134, 84, 18, 18);
		if (forging == null || celebration > 0) {
			return;
		}
		int needed = forging.shards();
		int present = isFree() ? needed : menu.shards();
		for (int i = 0; i < needed; i++) {
			float angle = Mth.TWO_PI * i / needed - Mth.HALF_PI;
			boolean lit = i < present && progress * needed <= i;
			sheet(graphics, x + Math.round(Mth.cos(angle) * SHARD_RING) - 4, y + Math.round(Mth.sin(angle) * SHARD_RING) - 4, lit ? 166 : 156, 103, 9, 9);
		}
		graphics.centeredText(font, shards(needed), x, PRICE_Y, present >= needed ? CYAN : RED);
	}

	private void extractPiece(GuiGraphicsExtractor graphics, float time, float progress, float joy) {
		if (piece.isEmpty()) {
			sheet(graphics, CENTER - 9, 69, 134, 104, 18, 18);
			return;
		}
		int x = CENTER - PIECE_SIZE / 2;
		int y = PIECE_Y + Math.round(Mth.sin(time * 1.6F) * 2.0F) - Math.round(4.0F * progress);
		if (forging == null || progress <= 0.0F) {
			bigItem(graphics, piece, x, y);
			if (joy <= 0.0F) {
				int color = ARGB.color(0.65F + 0.35F * Mth.sin(time * 2.5F), CYAN);
				for (int pixel : outline) {
					dot(graphics, x + pixel % PIECE_SIZE, y + pixel / PIECE_SIZE, color);
				}
			}
			return;
		}
		// La nouvelle version remplace l'ancienne, du bas vers le haut.
		int line = y + PIECE_SIZE - Math.round(PIECE_SIZE * progress);
		graphics.enableScissor(x, y, x + PIECE_SIZE, line);
		bigItem(graphics, piece, x, y);
		graphics.disableScissor();
		graphics.enableScissor(x, line, x + PIECE_SIZE, y + PIECE_SIZE);
		bigItem(graphics, forging.result(), x, y);
		graphics.disableScissor();
		graphics.fill(x - 2, line, x + PIECE_SIZE + 2, line + 1, 0xDCEAFDFF);
	}

	private static void bigItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(PIECE_SIZE / 16.0F, PIECE_SIZE / 16.0F);
		graphics.item(stack, 0, 0);
		graphics.pose().popMatrix();
	}

	/** Les âmes quittent la lanterne et les éclats quittent leur cercle, vers la pièce. */
	private static void extractFlight(GuiGraphicsExtractor graphics, float time) {
		for (int soul = 0; soul < 9; soul++) {
			float way = Mth.frac(time * 0.55F + soul / 9.0F);
			if (way < 0.93F) {
				int x = Math.round(CENTER - 98 + 98 * way);
				int y = Math.round(62 - 34 * Mth.sin(way * Mth.PI) + 14 * way + 3 * Mth.sin(time * 5.0F + soul));
				SoulLantern.extractSoul(graphics, x, y);
				for (int trail = 0; trail < 3; trail++) {
					dot(graphics, x - 1 - 2 * trail, Math.round(y + 4 + trail * (0.6F - way)), ARGB.color(170 - 50 * trail, CYAN));
				}
			}
		}
		int start = SoulForgeMenu.SHARDS_CENTER_X - 14;
		for (int shard = 0; shard < 4; shard++) {
			float way = Mth.frac(time * 0.5F + shard / 4.0F);
			if (way < 0.9F) {
				sheet(graphics, Math.round(start - (start - CENTER) * way) - 2, Math.round(70 + 30 * Mth.sin(way * Mth.PI)) - 2, 178, 103, 5, 5);
			}
		}
	}

	/** La pièce est accordée : des éclats de lumière jaillissent. */
	private static void extractSparks(GuiGraphicsExtractor graphics, float joy) {
		float spread = 1.0F - joy;
		for (int spark = 0; spark < 26; spark++) {
			float angle = spark * 2.4F;
			float radius = 10 + spark * 37 % 30 + spread * 28 * (spark % 3 + 1) / 3.0F;
			int x = CENTER + Math.round(Mth.cos(angle) * radius);
			int y = PIECE_CENTER_Y + Math.round(Mth.sin(angle) * radius * 0.8F);
			int color = ARGB.color(joy, spark % 3 == 0 ? 0xFFE39A : 0xEAFDFF);
			graphics.fill(x - 1, y, x + 2, y + 1, color);
			graphics.fill(x, y - 1, x + 1, y + 2, color);
		}
	}

	// ---------- les textes

	private void extractTexts(GuiGraphicsExtractor graphics, float progress) {
		graphics.centeredText(font, title, CENTER, 3, GOLD);
		if (piece.isEmpty() || progress > 0.0F) {
			return;
		}
		graphics.centeredText(font, pieceText(), CENTER, 14, CYAN);
		if (celebration > 0) {
			return;
		}
		// Sur une petite fenêtre, on recule un peu pour que tout tienne.
		int rightEdge = SoulForgeMenu.WIDTH + leftPos - 2;
		int x = GAINS_X;
		for (ForgeGain gain : gains) {
			x = Math.min(x, rightEdge - gain.width(font));
		}
		for (int i = 0; i < gains.size(); i++) {
			gains.get(i).extract(graphics, font, x, GAINS_Y + i * GAINS_STEP, LILAC, GRAY, GOLD, CYAN);
		}
	}

	/** « Épée en Résonite → Épée en Siftite », puis « Épée en Siftite I → II ». */
	private Component pieceText() {
		int level = SiftiteTuning.levelOf(piece);
		MutableComponent text = Component.empty().append(piece.getHoverName().getString());
		if (level > 0) {
			text.append(" ").append(SiftiteTuning.numeral(level));
		}
		if (forging == null || celebration > 0) {
			return text;
		}
		text.append(" → ");
		return forging.level() == 0 ? text.append(forging.result().getHoverName().getString()) : text.append(SiftiteTuning.numeral(forging.level()));
	}

	private static Component souls(int count) {
		return Component.translatable("container.fracturia.soul_forge." + (count > 1 ? "souls" : "soul"), count);
	}

	private static Component shards(int count) {
		return Component.translatable("container.fracturia.soul_forge." + (count > 1 ? "shards" : "shard"), count);
	}

	// ---------- le bouton

	private boolean isReady() {
		return forging != null && celebration == 0 && menu.canPay(forging);
	}

	private Component buttonText() {
		if (celebration > 0) {
			return Component.translatable("container.fracturia.soul_forge.done");
		}
		if (piece.isEmpty()) {
			return Component.translatable("container.fracturia.soul_forge.empty");
		}
		if (forging == null) {
			return Component.translatable("container.fracturia.soul_forge.perfect");
		}
		if (holding) {
			return Component.translatable("container.fracturia.soul_forge.tuning");
		}
		if (menu.canPay(forging)) {
			return Component.translatable("container.fracturia.soul_forge.hold");
		}
		int souls = forging.souls() - Souls.get(inventory.player).souls();
		int shards = forging.shards() - menu.shards();
		if (souls > 0 && shards > 0) {
			return Component.translatable("container.fracturia.soul_forge.missing_both", souls(souls), shards(shards));
		}
		return Component.translatable("container.fracturia.soul_forge.missing", souls > 0 ? souls(souls) : shards(shards));
	}

	private int buttonWidth(Component text) {
		return Math.max(BUTTON_WIDTH, font.width(text) + 16);
	}

	private void extractButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float progress) {
		Component text = buttonText();
		int width = buttonWidth(text);
		int x = CENTER - width / 2;
		boolean bright = isReady() || celebration > 0 || forging == null && !piece.isEmpty();
		int fill = isReady() && !holding && isOverButton(mouseX, mouseY) ? 0xFF432B5C : 0xFF2C1A3C;
		int filled = Math.round(width * progress);
		for (int row = 0; row < BUTTON_HEIGHT; row++) {
			// Les coins sont coupés en biais.
			int inset = Math.max(0, 3 - Math.min(row, BUTTON_HEIGHT - 1 - row));
			int left = x + inset;
			int right = x + width - inset;
			int y = BUTTON_Y + row;
			int border = !bright ? 0xFF43316A : row < BUTTON_HEIGHT / 2 + 1 ? GOLD : DARK_GOLD;
			if (row == 0 || row == BUTTON_HEIGHT - 1) {
				graphics.fill(left, y, right, y + 1, border);
				continue;
			}
			graphics.fill(left, y, right, y + 1, fill);
			if (x + filled > left) {
				graphics.fill(left, y, Math.min(right, x + filled), y + 1, 0xFF2D7896);
			}
			dot(graphics, left, y, border);
			dot(graphics, right - 1, y, border);
		}
		boolean missing = forging != null && celebration == 0 && !menu.canPay(forging);
		graphics.centeredText(font, text, CENTER, BUTTON_Y + 4, missing ? RED : holding ? WHITE : bright ? GOLD : GRAY);
	}
}
