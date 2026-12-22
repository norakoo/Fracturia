package com.norako.fracturia.client.screen.firmament.dimension;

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

/**
 * Un petit système de planètes cubiques : une planète au centre, les autres tournent lentement
 * autour sur leurs orbites. Sert aux deux vues de l'onglet Dimensions (les dimensions « vanilla »,
 * puis les neuf dimensions célestes derrière la fracture).
 *
 * <p>Une dimension où le joueur n'est jamais entré reste une silhouette sombre, avec un nom codé
 * dans l'alphabet galactique. Au survol, une infobulle donne le nom, l'état et la description.
 */
public final class DimensionSystemView {
	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_SIZE = 64;
	private static final int NAME_COLOR = 0xFFE6E1F5;
	private static final int UNKNOWN_NAME_COLOR = 0xFF8070B0;
	private static final int ORBIT_COLOR = 0xB79CFF;
	private static final int TOOLTIP_TITLE_COLOR = 0xFFF1EDFF;
	private static final int VISITED_COLOR = 0xFFF3D68A;
	private static final int UNKNOWN_COLOR = 0xFF8F88AE;
	private static final int SEALED_COLOR = 0xFFB07CFF;
	private static final int DESCRIPTION_COLOR = 0xFFB3ADCC;
	private static final float UNKNOWN_LIGHT = 0.16f;
	/** Rapport hauteur / largeur des orbites (vues de biais). */
	private static final float ORBIT_TILT = 0.36f;
	private static final int ORBIT_DOTS = 120;
	private static final float HOVER_SPEED = 12.0f;
	private static final int TOOLTIP_PADDING = 6;
	private static final int TOOLTIP_WIDTH = 150;

	private final List<FirmamentPlanet> planets;
	private final int count;
	/** Rayons d'orbite distincts (une orbite partagée par plusieurs planètes n'est dessinée qu'une fois). */
	private final float[] orbits;
	private final Component[] codedNames;
	private final float[] hover;
	/** Position de chaque planète à l'image en cours (centre, haut, demi-largeur, profondeur). */
	private final float[] centerX;
	private final float[] top;
	private final float[] halfWidth;
	private final float[] depth;
	private final int[] drawOrder;
	private float time;
	private int hovered = -1;

	// Infobulle : recalculée seulement quand la planète survolée change.
	private int tooltipPlanet = -1;
	private float tooltipAlpha;
	private List<FormattedCharSequence> tooltipLines = List.of();

	/** @param planets la planète centrale en premier, puis celles qui tournent autour */
	public DimensionSystemView(List<FirmamentPlanet> planets) {
		this.planets = planets;
		this.count = planets.size();
		this.codedNames = new Component[count];
		this.hover = new float[count];
		this.centerX = new float[count];
		this.top = new float[count];
		this.halfWidth = new float[count];
		this.depth = new float[count];
		this.drawOrder = new int[count];
		List<Float> distinct = new ArrayList<>();
		for (FirmamentPlanet planet : planets) {
			if (planet.orbit() > 0.0f && !distinct.contains(planet.orbit())) {
				distinct.add(planet.orbit());
			}
		}
		this.orbits = new float[distinct.size()];
		for (int i = 0; i < orbits.length; i++) {
			orbits[i] = distinct.get(i);
		}
		for (int i = 0; i < count; i++) {
			FirmamentPlanet planet = planets.get(i);
			codedNames[i] = GalacticText.coded(planet.key(), 5 + planet.key().length() % 4);
		}
	}

	public void tick(float dt) {
		time += dt;
		for (int i = 0; i < count; i++) {
			hover[i] = UiAnimation.approach(hover[i], i == hovered ? 1.0f : 0.0f, HOVER_SPEED, dt);
		}
		tooltipAlpha = UiAnimation.approach(tooltipAlpha, hovered >= 0 ? 1.0f : 0.0f, HOVER_SPEED + 4.0f, dt);
	}

	private boolean isKnown(PlayerProgress progress, FirmamentPlanet planet) {
		return planet.alwaysKnown() || progress.hasVisited(planet.dimension());
	}

	public void extract(GuiGraphicsExtractor graphics, Font font, UiRect area, int mouseX, int mouseY, float alpha) {
		PlayerProgress progress = ClientPlayerProgress.get();
		layout(area);
		hovered = alpha > 0.5f ? findHovered(mouseX, mouseY) : -1;

		float cx = area.x() + area.width() / 2.0f;
		float cy = centerY(area);
		float maxRadius = maxOrbitRadius(area);

		// Moitié arrière des orbites, planètes de derrière, planète centrale, puis l'avant.
		for (float orbit : orbits) {
			orbit(graphics, cx, cy, maxRadius * orbit, false, alpha);
		}
		for (int k = 0; k < count; k++) {
			int i = drawOrder[k];
			if (depth[i] < 0.0f) {
				planet(graphics, font, progress, i, alpha);
			}
		}
		for (float orbit : orbits) {
			orbit(graphics, cx, cy, maxRadius * orbit, true, alpha);
		}
		for (int k = 0; k < count; k++) {
			int i = drawOrder[k];
			if (depth[i] >= 0.0f) {
				planet(graphics, font, progress, i, alpha);
			}
		}
		tooltip(graphics, font, progress, area, mouseX, mouseY, alpha);
	}

	private float centerY(UiRect area) {
		return area.y() + area.height() * 0.47f;
	}

	private float maxOrbitRadius(UiRect area) {
		return Math.min(area.width() * 0.42f, area.height() * 1.1f);
	}

	/** Calcule la position de chaque planète à cet instant, et l'ordre d'affichage (du fond vers l'avant). */
	private void layout(UiRect area) {
		float cx = area.x() + area.width() / 2.0f;
		float cy = centerY(area);
		float maxRadius = maxOrbitRadius(area);
		float baseHalf = Mth.clamp(area.height() * 0.17f, 18.0f, 60.0f);
		for (int i = 0; i < count; i++) {
			FirmamentPlanet planet = planets.get(i);
			float angle = planet.startAngle() + time * planet.orbitSpeed();
			float radius = maxRadius * planet.orbit();
			float x = cx + Mth.cos(angle) * radius;
			float y = cy + Mth.sin(angle) * radius * ORBIT_TILT;
			depth[i] = planet.orbit() == 0.0f ? 0.0f : Mth.sin(angle);
			// Un peu plus grande devant, un peu plus petite derrière ; elle flotte doucement.
			float half = baseHalf * planet.size() * (0.9f + 0.1f * depth[i]) * (1.0f + 0.06f * hover[i]);
			float bob = Mth.sin(time * 1.3f + i * 1.7f) * 1.5f;
			halfWidth[i] = half;
			centerX[i] = x;
			top[i] = y - CubeRenderer.height(half) / 2.0f + bob;
			drawOrder[i] = i;
		}
		// Tri par profondeur (une dizaine d'éléments : un tri par insertion suffit, sans rien allouer).
		for (int a = 1; a < count; a++) {
			int value = drawOrder[a];
			int b = a - 1;
			while (b >= 0 && depth[drawOrder[b]] > depth[value]) {
				drawOrder[b + 1] = drawOrder[b];
				b--;
			}
			drawOrder[b + 1] = value;
		}
	}

	private int findHovered(int mouseX, int mouseY) {
		for (int k = count - 1; k >= 0; k--) {
			int i = drawOrder[k];
			float half = halfWidth[i];
			if (mouseX >= centerX[i] - half && mouseX <= centerX[i] + half && mouseY >= top[i] && mouseY <= top[i] + CubeRenderer.height(half)) {
				return i;
			}
		}
		return -1;
	}

	/** La moitié avant ou arrière d'une orbite, en pointillés. */
	private void orbit(GuiGraphicsExtractor graphics, float cx, float cy, float radius, boolean front, float alpha) {
		int color = ARGB.color(alpha * (front ? 0.32f : 0.14f), ORBIT_COLOR);
		for (int d = 0; d < ORBIT_DOTS; d++) {
			float angle = d * Mth.TWO_PI / ORBIT_DOTS;
			float sin = Mth.sin(angle);
			if (front != (sin >= 0.0f)) {
				continue;
			}
			int x = Math.round(cx + Mth.cos(angle) * radius);
			int y = Math.round(cy + sin * radius * ORBIT_TILT);
			graphics.fill(x, y, x + 1, y + 1, color);
		}
	}

	private void planet(GuiGraphicsExtractor graphics, Font font, PlayerProgress progress, int i, float alpha) {
		FirmamentPlanet planet = planets.get(i);
		boolean known = isKnown(progress, planet);
		float half = halfWidth[i];
		float height = CubeRenderer.height(half);
		float x = centerX[i];
		float y = top[i];
		// Plus sombre derrière, comme dans l'ombre de la planète centrale.
		float distanceLight = 0.82f + 0.18f * (depth[i] + 1.0f) / 2.0f;

		// Halo (« atmosphère ») derrière la planète, plus fort au survol.
		float glowStrength = (known ? 0.6f : 0.18f) + 0.35f * hover[i];
		if (planet.sealed()) {
			glowStrength += 0.25f * Mth.sin(time * 2.4f);
		}
		int glowSize = Math.round(half * 4.2f);
		graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, Math.round(x - glowSize / 2.0f), Math.round(y + height / 2.0f - glowSize / 2.0f),
			0.0f, 0.0f, glowSize, glowSize, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, ARGB.color(alpha * glowStrength, planet.glowColor()));

		CubeRenderer.draw(graphics, planet.style(), x, y, half, known ? distanceLight : UNKNOWN_LIGHT, alpha);

		// Nom sous la planète (codé si la dimension est inconnue).
		Component name = known ? planet.name() : codedNames[i];
		int nameAlpha = Math.max(4, Math.round(alpha * (0.65f + 0.35f * (depth[i] + 1.0f) / 2.0f) * 255));
		int color = known ? NAME_COLOR : UNKNOWN_NAME_COLOR;
		graphics.centeredText(font, name, Math.round(x), Math.round(y + height + 5), ARGB.color(nameAlpha, color));
	}

	private void tooltip(GuiGraphicsExtractor graphics, Font font, PlayerProgress progress, UiRect area, int mouseX, int mouseY, float alpha) {
		if (hovered >= 0 && hovered != tooltipPlanet) {
			tooltipPlanet = hovered;
			FirmamentPlanet planet = planets.get(hovered);
			Component description = isKnown(progress, planet) ? planet.description() : Component.translatable("firmament.fracturia.dimension.unknown.description");
			tooltipLines = font.split(description, TOOLTIP_WIDTH);
		}
		float shown = tooltipAlpha * alpha;
		if (tooltipPlanet < 0 || shown <= 0.02f) {
			return;
		}
		FirmamentPlanet planet = planets.get(tooltipPlanet);
		boolean known = isKnown(progress, planet);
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
		graphics.text(font, known ? planet.name() : codedNames[tooltipPlanet], cx, cy, ARGB.color(textAlpha, TOOLTIP_TITLE_COLOR), true);
		cy += lineHeight;
		String stateKey = planet.sealed() ? "firmament.fracturia.dimension.sealed"
			: known ? "firmament.fracturia.dimension.visited" : "firmament.fracturia.dimension.unknown";
		int stateColor = planet.sealed() ? SEALED_COLOR : known ? VISITED_COLOR : UNKNOWN_COLOR;
		graphics.text(font, Component.translatable(stateKey), cx, cy, ARGB.color(textAlpha, stateColor), false);
		cy += lineHeight + 4;
		for (FormattedCharSequence line : tooltipLines) {
			graphics.text(font, line, cx, cy, ARGB.color(textAlpha, DESCRIPTION_COLOR), false);
			cy += lineHeight;
		}
	}
}
