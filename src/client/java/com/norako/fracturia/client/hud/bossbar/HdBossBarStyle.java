package com.norako.fracturia.client.hud.bossbar;

import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Apparence d'une barre de boss haute définition : ses textures et sa géométrie.
 *
 * <p>Une barre HD se compose de calques, tous à la même taille (en pixels de texture) :
 * <ol>
 *   <li>{@code back} (facultatif) : le fond du canal, dessiné sous le remplissage ;</li>
 *   <li>{@code fill} : le remplissage (la vie), transparent partout sauf dans le canal de la barre ;</li>
 *   <li>{@code frame} : le cadre et les ornements, avec le canal transparent, dessiné par-dessus le remplissage ;</li>
 *   <li>{@code glow} (facultatif) : l'éclat du cristal central, dessiné par-dessus avec une pulsation ;</li>
 *   <li>{@code gauge} (facultatif) : une petite jauge en hauteur, qui se vide de haut en bas.</li>
 * </ol>
 *
 * @param title        nom dessiné à la main, ou {@code null} pour un texte normal
 * @param back         texture du fond du canal, ou {@code null}
 * @param frame        texture du cadre (barre vide)
 * @param fill         texture du remplissage
 * @param glow         texture de l'éclat qui pulse, ou {@code null}
 * @param gauge        petite jauge, ou {@code null}
 * @param textureWidth largeur des textures, en pixels
 * @param textureHeight hauteur des textures, en pixels
 * @param fillLeft     abscisse (pixels de texture) où commence le canal de vie
 * @param fillRight    abscisse (pixels de texture) où finit le canal de vie
 * @param displayWidth largeur affichée du canal de vie, en pixels d'interface (182 = barre vanilla)
 * @param trailColor   couleur ARGB des dégâts différés (multipliée avec la texture de remplissage)
 * @param nameColor    couleur RGB du nom du boss
 * @param pulsePeriod  durée d'une pulsation du cristal, en secondes
 * @param beside       barre à droite de laquelle celle-ci se place, ou {@code null} pour qu'elle ait sa propre ligne
 */
public record HdBossBarStyle(
	@Nullable HdBossBarTitle title,
	@Nullable Identifier back,
	Identifier frame,
	Identifier fill,
	@Nullable Identifier glow,
	@Nullable Gauge gauge,
	int textureWidth,
	int textureHeight,
	int fillLeft,
	int fillRight,
	int displayWidth,
	int trailColor,
	int nameColor,
	float pulsePeriod,
	@Nullable HdBossBarStyle beside
) {
	/**
	 * Une petite jauge, distincte de la vie.
	 *
	 * @param full   texture quand elle est pleine
	 * @param empty  texture quand elle est vide
	 * @param top    ordonnée (pixels de texture) où elle commence
	 * @param bottom ordonnée (pixels de texture) où elle finit
	 */
	public record Gauge(Identifier full, Identifier empty, int top, int bottom) {
	}

	/** Facteur entre pixels de texture et pixels d'interface. */
	public float scale() {
		return (float) displayWidth / (fillRight - fillLeft);
	}

	/** Largeur totale affichée (ornements compris), en pixels d'interface. */
	public float displayedWidth() {
		return textureWidth * scale();
	}

	/** Hauteur totale affichée (ornements compris), en pixels d'interface. */
	public float displayedHeight() {
		return textureHeight * scale();
	}

	/** Style dont les textures sont rangées dans {@code textures/gui/boss_bar/NOM/} (frame, fill, glow). */
	public static Builder builder(Identifier id, int textureWidth, int textureHeight, int fillLeft, int fillRight) {
		return new Builder(id, textureWidth, textureHeight, fillLeft, fillRight);
	}

	public static final class Builder {
		private final Identifier id;
		private final int textureWidth;
		private final int textureHeight;
		private final int fillLeft;
		private final int fillRight;
		private @Nullable HdBossBarTitle title;
		private boolean back;
		private boolean glow = true;
		private @Nullable Gauge gauge;
		private int displayWidth = 182;
		private int trailColor = ARGB.color(170, 255, 255, 255);
		private int nameColor = 0xFFFFFF;
		private float pulsePeriod = 2.5f;
		private @Nullable HdBossBarStyle beside;

		private Builder(Identifier id, int textureWidth, int textureHeight, int fillLeft, int fillRight) {
			this.id = id;
			this.textureWidth = textureWidth;
			this.textureHeight = textureHeight;
			this.fillLeft = fillLeft;
			this.fillRight = fillRight;
		}

		/** Nom dessiné à la main ({@code title.png}), affiché tant que le boss s'appelle {@code text}. */
		public Builder title(String text, int textureWidth, int textureHeight, int displayWidth) {
			this.title = new HdBossBarTitle(texture("title"), text, textureWidth, textureHeight, displayWidth);
			return this;
		}

		/** Ajoute un fond sous la vie ({@code back.png}). */
		public Builder back() {
			this.back = true;
			return this;
		}

		/** Ajoute une petite jauge ({@code gauge.png}, et {@code gauge_empty.png} quand elle est vide). */
		public Builder gauge(int top, int bottom) {
			this.gauge = new Gauge(texture("gauge"), texture("gauge_empty"), top, bottom);
			return this;
		}

		public Builder noGlow() {
			this.glow = false;
			return this;
		}

		public Builder displayWidth(int displayWidth) {
			this.displayWidth = displayWidth;
			return this;
		}

		public Builder trailColor(int argb) {
			this.trailColor = argb;
			return this;
		}

		public Builder nameColor(int rgb) {
			this.nameColor = rgb;
			return this;
		}

		public Builder pulsePeriod(float seconds) {
			this.pulsePeriod = seconds;
			return this;
		}

		/** Place cette barre à droite d'une autre, tant que les deux sont affichées. */
		public Builder beside(HdBossBarStyle main) {
			this.beside = main;
			return this;
		}

		public HdBossBarStyle build() {
			return new HdBossBarStyle(
				title, back ? texture("back") : null,
				texture("frame"), texture("fill"), glow ? texture("glow") : null, gauge,
				textureWidth, textureHeight, fillLeft, fillRight,
				displayWidth, trailColor, nameColor, pulsePeriod, beside
			);
		}

		private Identifier texture(String layer) {
			return Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/gui/boss_bar/" + id.getPath() + "/" + layer + ".png");
		}
	}
}
