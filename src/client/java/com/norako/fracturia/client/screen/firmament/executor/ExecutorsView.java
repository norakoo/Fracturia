package com.norako.fracturia.client.screen.firmament.executor;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.progression.ClientPlayerProgress;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.text.GalacticText;
import com.norako.fracturia.progression.PlayerProgress;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * Onglet Exécuteurs Célestes : les neuf Exécuteurs sur une rangée de cartes, du rang 9 au rang 1
 * (sur deux rangées si l'écran est étroit).
 *
 * <ul>
 *   <li>inconnu : silhouette noire, nom codé en alphabet galactique ;</li>
 *   <li>découvert (dans le lore) : silhouette à sa couleur, nom, rang et dimension ;</li>
 *   <li>vaincu : en plus, un sceau doré « Vaincu ».</li>
 * </ul>
 * Les portraits sont temporaires (une même silhouette teintée) en attendant les vraies images.
 */
public final class ExecutorsView {
	private static final Identifier SILHOUETTE = Fracturia.id("textures/gui/firmament/executor_silhouette.png");
	private static final int SILHOUETTE_WIDTH = 32;
	private static final int SILHOUETTE_HEIGHT = 48;
	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_SIZE = 64;

	private static final int CARD_WIDTH = 62;
	private static final int CARD_HEIGHT = 118;
	private static final int CARD_GAP = 6;
	private static final int ROW_GAP = 10;
	private static final int NAME_COLOR = 0xFFE6E1F5;
	private static final int UNKNOWN_NAME_COLOR = 0xFF8070B0;
	private static final int RANK_COLOR = 0xFF9C95BA;
	private static final int GOLD = 0xFFF3D68A;
	private static final int GOLD_DARK = 0xFFC9A24A;
	private static final int UNKNOWN_SILHOUETTE = 0xFF0C0716;
	private static final int TOOLTIP_TITLE_COLOR = 0xFFF1EDFF;
	private static final int DISCOVERED_COLOR = 0xFFB79CFF;
	private static final int UNKNOWN_COLOR = 0xFF8F88AE;
	private static final int DESCRIPTION_COLOR = 0xFFB3ADCC;
	private static final int TOOLTIP_PADDING = 6;
	private static final int TOOLTIP_WIDTH = 160;
	private static final float HOVER_SPEED = 12.0f;
	/** Les cartes apparaissent l'une après l'autre, avec ce décalage (en secondes). */
	private static final float APPEAR_DELAY = 0.045f;
	private static final float APPEAR_DURATION = 0.25f;

	private final List<ExecutorCard> cards = ExecutorCard.ALL;
	private final int count = cards.size();
	private final Component[] codedNames = new Component[count];
	private final float[] hover = new float[count];
	private final int[] cardX = new int[count];
	private final int[] cardY = new int[count];
	/** Échelle de la grille : réduite seulement si elle ne tient pas dans la zone (petits écrans). */
	private float scale = 1.0f;
	private float originX;
	private float originY;
	private float time;
	private int hovered = -1;

	private int tooltipCard = -1;
	private float tooltipAlpha;
	private List<FormattedCharSequence> tooltipLines = List.of();

	public ExecutorsView() {
		for (int i = 0; i < count; i++) {
			String id = cards.get(i).executor().id();
			codedNames[i] = GalacticText.coded(id, 4 + id.length() % 4);
		}
	}

	/** À appeler quand l'onglet s'ouvre : les cartes rejouent leur apparition. */
	public void restartAppear() {
		time = 0.0f;
	}

	public void tick(float dt) {
		time += dt;
		for (int i = 0; i < count; i++) {
			hover[i] = UiAnimation.approach(hover[i], i == hovered ? 1.0f : 0.0f, HOVER_SPEED, dt);
		}
		tooltipAlpha = UiAnimation.approach(tooltipAlpha, hovered >= 0 ? 1.0f : 0.0f, HOVER_SPEED + 4.0f, dt);
	}

	public void extract(GuiGraphicsExtractor graphics, Font font, UiRect area, int mouseX, int mouseY, float alpha) {
		PlayerProgress progress = ClientPlayerProgress.get();
		layout(area);
		// Position de la souris dans la grille (qui peut être réduite).
		float localX = (mouseX - originX) / scale;
		float localY = (mouseY - originY) / scale;
		hovered = -1;
		if (alpha > 0.5f) {
			for (int i = 0; i < count; i++) {
				if (localX >= cardX[i] && localX < cardX[i] + CARD_WIDTH && localY >= cardY[i] && localY < cardY[i] + CARD_HEIGHT) {
					hovered = i;
				}
			}
		}
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(originX, originY);
		pose.scale(scale, scale);
		for (int i = 0; i < count; i++) {
			float appear = Mth.clamp((time - i * APPEAR_DELAY) / APPEAR_DURATION, 0.0f, 1.0f);
			appear = 1.0f - (1.0f - appear) * (1.0f - appear);
			card(graphics, font, progress, i, alpha * appear, (1.0f - appear) * 10.0f);
		}
		pose.popMatrix();
		tooltip(graphics, font, progress, area, mouseX, mouseY, alpha);
	}

	/**
	 * Une rangée de neuf si la place le permet, sinon deux rangées (5 + 4). La grille est centrée
	 * dans la zone, et réduite si elle ne tient pas en hauteur ou en largeur.
	 * Les positions des cartes sont calculées dans le repère de la grille (avant réduction).
	 */
	private void layout(UiRect area) {
		int fullRow = count * (CARD_WIDTH + CARD_GAP) - CARD_GAP;
		int perRow = area.width() >= fullRow || area.height() < CARD_HEIGHT * 2 + ROW_GAP ? count : (count + 1) / 2;
		int rows = (count + perRow - 1) / perRow;
		int gridWidth = perRow * (CARD_WIDTH + CARD_GAP) - CARD_GAP;
		int gridHeight = rows * CARD_HEIGHT + (rows - 1) * ROW_GAP;
		scale = Math.min(1.0f, Math.min(area.width() / (float) gridWidth, area.height() / (float) gridHeight));
		originX = area.x() + (area.width() - gridWidth * scale) / 2.0f;
		originY = area.y() + (area.height() - gridHeight * scale) / 2.0f;
		for (int i = 0; i < count; i++) {
			int row = i / perRow;
			int inRow = Math.min(perRow, count - row * perRow);
			int rowWidth = inRow * CARD_WIDTH + (inRow - 1) * CARD_GAP;
			cardX[i] = (gridWidth - rowWidth) / 2 + (i % perRow) * (CARD_WIDTH + CARD_GAP);
			cardY[i] = row * (CARD_HEIGHT + ROW_GAP);
		}
	}

	private void card(GuiGraphicsExtractor graphics, Font font, PlayerProgress progress, int i, float alpha, float slide) {
		if (alpha <= 0.02f) {
			return;
		}
		ExecutorCard card = cards.get(i);
		boolean defeated = progress.hasDefeated(card.executor());
		boolean known = progress.hasDiscovered(card.executor());
		int x = cardX[i];
		int y = Math.round(cardY[i] + slide - hover[i] * 3.0f);
		int textAlpha = Math.max(4, Math.round(alpha * 255));

		// Cadre, puis le cadre survolé (bordure dorée) en fondu.
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x, y, CARD_WIDTH, CARD_HEIGHT, alpha);
		if (hover[i] > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, x, y, CARD_WIDTH, CARD_HEIGHT, alpha * hover[i]);
		}

		// Rang en haut.
		graphics.centeredText(font, Component.translatable("firmament.fracturia.executor.rank", card.executor().rank()), x + CARD_WIDTH / 2, y + 6,
			ARGB.color(textAlpha, RANK_COLOR));

		// Portrait : halo à sa couleur, puis la silhouette (noire si inconnu).
		int portraitWidth = SILHOUETTE_WIDTH + 8;
		int portraitHeight = SILHOUETTE_HEIGHT + 12;
		int px = x + (CARD_WIDTH - portraitWidth) / 2;
		int py = y + 18;
		if (known) {
			float pulse = 0.5f + 0.5f * Mth.sin(time * 1.8f + i);
			float glowStrength = (0.35f + 0.15f * pulse + 0.3f * hover[i]) * alpha;
			int glowSize = portraitWidth + 36;
			graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, x + CARD_WIDTH / 2 - glowSize / 2, py + portraitHeight / 2 - glowSize / 2,
				0.0f, 0.0f, glowSize, glowSize, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, ARGB.color(glowStrength, card.color()));
		}
		int silhouetteColor = known ? ARGB.color(Math.round(alpha * 255), card.color()) : ARGB.multiplyAlpha(UNKNOWN_SILHOUETTE, alpha);
		graphics.blit(RenderPipelines.GUI_TEXTURED, SILHOUETTE, px + 4, py + 6, 0.0f, 0.0f, SILHOUETTE_WIDTH, SILHOUETTE_HEIGHT,
			SILHOUETTE_WIDTH, SILHOUETTE_HEIGHT, SILHOUETTE_WIDTH, SILHOUETTE_HEIGHT, silhouetteColor);
		if (!known) {
			graphics.centeredText(font, "?", x + CARD_WIDTH / 2, py + portraitHeight / 2 - 4, ARGB.color(textAlpha, UNKNOWN_NAME_COLOR));
		}

		// Nom (codé si inconnu).
		Component name = known ? card.name() : codedNames[i];
		int nameY = py + portraitHeight + 4;
		graphics.centeredText(font, name, x + CARD_WIDTH / 2, nameY, ARGB.color(textAlpha, known ? NAME_COLOR : UNKNOWN_NAME_COLOR));

		// Sceau « Vaincu » : un petit bandeau doré en bas de la carte.
		if (defeated) {
			Component seal = Component.translatable("firmament.fracturia.executor.defeated");
			int sealWidth = font.width(seal) + 8;
			int sx = x + (CARD_WIDTH - sealWidth) / 2;
			int sy = y + CARD_HEIGHT - 16;
			graphics.fill(sx, sy, sx + sealWidth, sy + 11, ARGB.multiplyAlpha(GOLD_DARK, alpha));
			graphics.fill(sx + 1, sy + 1, sx + sealWidth - 1, sy + 10, ARGB.multiplyAlpha(0xFF3A2A10, alpha));
			graphics.centeredText(font, seal, x + CARD_WIDTH / 2, sy + 2, ARGB.color(textAlpha, GOLD));
		}
	}

	private void tooltip(GuiGraphicsExtractor graphics, Font font, PlayerProgress progress, UiRect area, int mouseX, int mouseY, float alpha) {
		if (hovered >= 0 && hovered != tooltipCard) {
			tooltipCard = hovered;
			ExecutorCard card = cards.get(hovered);
			tooltipLines = new ArrayList<>();
			if (progress.hasDiscovered(card.executor())) {
				if (card.executor().domain() != null) {
					tooltipLines.addAll(font.split(Component.translatable("firmament.fracturia.executor.domain", card.executor().domain()), TOOLTIP_WIDTH));
				}
				card.dimension().ifPresent(dimension -> tooltipLines.addAll(font.split(Component.translatable("firmament.fracturia.executor.dimension",
					Component.translatable("firmament.fracturia.dimension." + dimension.id())), TOOLTIP_WIDTH)));
				tooltipLines.add(FormattedCharSequence.EMPTY);
				tooltipLines.addAll(font.split(card.description(), TOOLTIP_WIDTH));
			} else {
				tooltipLines.addAll(font.split(Component.translatable("firmament.fracturia.executor.unknown.description"), TOOLTIP_WIDTH));
			}
		}
		float shown = tooltipAlpha * alpha;
		if (tooltipCard < 0 || shown <= 0.02f) {
			return;
		}
		ExecutorCard card = cards.get(tooltipCard);
		boolean defeated = progress.hasDefeated(card.executor());
		boolean known = progress.hasDiscovered(card.executor());
		int lineHeight = font.lineHeight + 1;
		int width = TOOLTIP_WIDTH + TOOLTIP_PADDING * 2;
		int height = TOOLTIP_PADDING * 2 + lineHeight * 2 + 4 + tooltipLines.size() * lineHeight - 1;
		int x = mouseX + 12;
		int y = mouseY - 8;
		if (x + width > area.right()) {
			x = mouseX - 12 - width;
		}
		y = Mth.clamp(y, area.y(), area.bottom() - height);

		graphics.nextStratum();
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.TOOLTIP, x, y, width, height, shown);
		int textAlpha = Math.max(4, Math.round(shown * 255));
		int cx = x + TOOLTIP_PADDING;
		int cy = y + TOOLTIP_PADDING;
		graphics.text(font, known ? card.name() : codedNames[tooltipCard], cx, cy, ARGB.color(textAlpha, TOOLTIP_TITLE_COLOR), true);
		cy += lineHeight;
		String stateKey = defeated ? "firmament.fracturia.executor.defeated" : known ? "firmament.fracturia.executor.discovered" : "firmament.fracturia.executor.unknown";
		int stateColor = defeated ? GOLD : known ? DISCOVERED_COLOR : UNKNOWN_COLOR;
		Component state = Component.translatable("firmament.fracturia.executor.rank", card.executor().rank()).append(" · ").append(Component.translatable(stateKey));
		graphics.text(font, state, cx, cy, ARGB.color(textAlpha, stateColor), false);
		cy += lineHeight + 4;
		for (FormattedCharSequence line : tooltipLines) {
			graphics.text(font, line, cx, cy, ARGB.color(textAlpha, DESCRIPTION_COLOR), false);
			cy += lineHeight;
		}
	}
}
