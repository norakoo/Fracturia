package com.norako.fracturia.client.screen.firmament;

import com.norako.fracturia.client.ui.UiSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Passage de la fracture : une fissure traverse l'écran, s'ouvre sur le vide, le vide remplit
 * l'écran, on change de vue, puis le vide se retire.
 *
 * <ol>
 *   <li>la fissure se propage d'un point à un autre (avec quelques branches) et l'écran tremble ;</li>
 *   <li>elle s'élargit et le vide envahit l'écran ;</li>
 *   <li>au plus noir, on change de vue ({@code onSwitch}) ;</li>
 *   <li>le vide se dissipe et la fissure se referme.</li>
 * </ol>
 * Le chemin de la fissure est tiré une seule fois au lancement ; rien n'est créé pendant le rendu.
 */
public final class FractureTransition {
	private static final float CRACK_DURATION = 0.42f;
	private static final float OPEN_DURATION = 0.3f;
	private static final float REVEAL_DURATION = 0.5f;
	private static final int SEGMENTS = 16;
	private static final int BRANCHES = 4;
	private static final int BRANCH_SEGMENTS = 4;
	private static final int CORE_COLOR = 0xF0DCFF;
	private static final int EDGE_COLOR = 0x8B4DFF;
	private static final int GLOW_COLOR = 0xB07CFF;
	private static final int VOID_COLOR = 0x07030F;
	/** Largeur de la fissure ouverte par rapport au plus grand côté de l'écran : elle finit par tout recouvrir. */
	private static final float OPEN_SCALE = 1.4f;
	/** Largeur de la fissure quand elle vient de se propager, en pixels d'interface. */
	private static final float THIN_WIDTH = 1.5f;
	/** La lueur ne dépasse jamais la fissure de plus de ce nombre de pixels. */
	private static final float MAX_GLOW = 40.0f;

	private static final SoundEvent CRACK_SOUND = UiSounds.event("ui.firmament.fracture_crack");
	private static final SoundEvent ENTER_SOUND = UiSounds.event("ui.firmament.fracture_enter");
	private static final SoundEvent EXIT_SOUND = UiSounds.event("ui.firmament.fracture_exit");

	private final float[] pathX = new float[SEGMENTS + 1];
	private final float[] pathY = new float[SEGMENTS + 1];
	/** Branches : point de départ sur le chemin principal, puis leurs propres points. */
	private final int[] branchStart = new int[BRANCHES];
	private final float[][] branchX = new float[BRANCHES][BRANCH_SEGMENTS + 1];
	private final float[][] branchY = new float[BRANCHES][BRANCH_SEGMENTS + 1];
	private final RandomSource random = RandomSource.create();

	private boolean active;
	private boolean entering;
	private boolean switched;
	private float time;
	private Runnable onSwitch;

	public boolean isActive() {
		return active;
	}

	/**
	 * Lance le passage.
	 *
	 * @param entering vrai pour entrer dans la fracture, faux pour en sortir
	 * @param onSwitch appelé une fois, quand l'écran est entièrement recouvert : c'est là qu'on change de vue
	 */
	public void start(boolean entering, float fromX, float fromY, float toX, float toY, Runnable onSwitch) {
		this.active = true;
		this.entering = entering;
		this.switched = false;
		this.time = 0.0f;
		this.onSwitch = onSwitch;
		buildPath(fromX, fromY, toX, toY);
		UiSounds.play(CRACK_SOUND);
	}

	/** Un chemin en zigzag d'un point à l'autre, et quelques branches courtes qui en partent. */
	private void buildPath(float fromX, float fromY, float toX, float toY) {
		float dx = toX - fromX;
		float dy = toY - fromY;
		float length = Mth.sqrt(dx * dx + dy * dy);
		float nx = -dy / length;
		float ny = dx / length;
		for (int i = 0; i <= SEGMENTS; i++) {
			float t = i / (float) SEGMENTS;
			float offset = (i == 0 || i == SEGMENTS) ? 0.0f : (random.nextFloat() - 0.5f) * length * 0.09f;
			pathX[i] = fromX + dx * t + nx * offset;
			pathY[i] = fromY + dy * t + ny * offset;
		}
		for (int b = 0; b < BRANCHES; b++) {
			int start = 2 + random.nextInt(SEGMENTS - 4);
			branchStart[b] = start;
			float side = random.nextBoolean() ? 1.0f : -1.0f;
			float bx = pathX[start];
			float by = pathY[start];
			float step = length / SEGMENTS * 0.8f;
			for (int i = 0; i <= BRANCH_SEGMENTS; i++) {
				branchX[b][i] = bx;
				branchY[b][i] = by;
				float angle = (random.nextFloat() - 0.5f) * 0.9f;
				bx += (dx / length * 0.5f + nx * side) * step + angle * step * nx;
				by += (dy / length * 0.5f + ny * side) * step + angle * step * ny;
			}
		}
	}

	public void tick(float dt) {
		if (!active) {
			return;
		}
		time += dt;
		if (!switched && time >= CRACK_DURATION + OPEN_DURATION) {
			switched = true;
			UiSounds.play(entering ? ENTER_SOUND : EXIT_SOUND);
			onSwitch.run();
		}
		if (time >= CRACK_DURATION + OPEN_DURATION + REVEAL_DURATION) {
			active = false;
		}
	}

	/** Tremblement de l'écran à appliquer au contenu (en pixels), le plus fort pendant l'ouverture. */
	public float shake() {
		if (!active) {
			return 0.0f;
		}
		float strength = time < CRACK_DURATION + OPEN_DURATION ? Mth.clamp(time / CRACK_DURATION, 0.0f, 1.0f) : 0.0f;
		return Mth.sin(time * 70.0f) * 1.6f * strength;
	}

	public void extract(GuiGraphicsExtractor graphics, int width, int height) {
		if (!active) {
			return;
		}
		float growth = Mth.clamp(time / CRACK_DURATION, 0.0f, 1.0f);
		float open = Mth.clamp((time - CRACK_DURATION) / OPEN_DURATION, 0.0f, 1.0f);
		float reveal = Mth.clamp((time - CRACK_DURATION - OPEN_DURATION) / REVEAL_DURATION, 0.0f, 1.0f);

		// La fissure : fine pendant la propagation, puis elle s'ouvre jusqu'à recouvrir tout l'écran
		// (lentement d'abord, puis d'un coup), et se referme pendant la révélation.
		float openWidth = Math.max(width, height) * OPEN_SCALE;
		float opening = open * open * open;
		float crackWidth = switched ? openWidth * (1.0f - smooth(reveal)) * (1.0f - smooth(reveal)) : THIN_WIDTH + (openWidth - THIN_WIDTH) * opening;
		float crackAlpha = switched ? 1.0f - smooth(reveal) : 1.0f;
		// Le vide plein écran ne sert qu'à garantir le noir total au moment du changement de vue.
		float voidAlpha = switched ? 1.0f - smooth(Math.min(1.0f, reveal * 3.0f)) : Mth.clamp((open - 0.85f) / 0.15f, 0.0f, 1.0f);

		if (crackAlpha > 0.01f && crackWidth > 0.5f) {
			float drawn = switched ? 1.0f : smooth(growth);
			// Lueur, bord violet, puis l'intérieur : blanc quand la fissure est fine, le vide quand elle s'ouvre.
			int interior = ARGB.srgbLerp(switched ? 1.0f : smooth(Math.min(1.0f, open * 4.0f)), ARGB.opaque(CORE_COLOR), ARGB.opaque(VOID_COLOR));
			float glow = Math.min(crackWidth * 1.2f + 6.0f, MAX_GLOW);
			crack(graphics, drawn, crackWidth + glow, ARGB.color(crackAlpha * 0.22f, GLOW_COLOR));
			crack(graphics, drawn, crackWidth + 3.0f, ARGB.color(crackAlpha, EDGE_COLOR));
			crack(graphics, drawn, crackWidth + 1.0f, ARGB.color(crackAlpha, CORE_COLOR));
			if (crackWidth > 3.0f) {
				crack(graphics, drawn, crackWidth - 1.0f, ARGB.color(crackAlpha, interior));
			}
		}
		if (voidAlpha > 0.01f) {
			graphics.fill(0, 0, width, height, ARGB.color(voidAlpha, VOID_COLOR));
		}
	}

	/** Dessine la fissure (et ses branches) jusqu'à la fraction {@code drawn} de sa longueur. */
	private void crack(GuiGraphicsExtractor graphics, float drawn, float thickness, int color) {
		float segmentsShown = drawn * SEGMENTS;
		for (int i = 0; i < SEGMENTS; i++) {
			float part = Mth.clamp(segmentsShown - i, 0.0f, 1.0f);
			if (part <= 0.0f) {
				break;
			}
			// Les extrémités sont plus fines que le milieu.
			float taper = 0.35f + 0.65f * Mth.sin(Mth.PI * (i + 0.5f) / SEGMENTS);
			line(graphics, pathX[i], pathY[i], Mth.lerp(part, pathX[i], pathX[i + 1]), Mth.lerp(part, pathY[i], pathY[i + 1]), thickness * taper, color);
		}
		for (int b = 0; b < BRANCHES; b++) {
			float branchShown = (segmentsShown - branchStart[b]) * 1.5f;
			for (int i = 0; i < BRANCH_SEGMENTS; i++) {
				float part = Mth.clamp(branchShown - i, 0.0f, 1.0f);
				if (part <= 0.0f) {
					break;
				}
				float taper = 0.45f * (1.0f - i / (float) BRANCH_SEGMENTS);
				line(graphics, branchX[b][i], branchY[b][i], Mth.lerp(part, branchX[b][i], branchX[b][i + 1]),
					Mth.lerp(part, branchY[b][i], branchY[b][i + 1]), thickness * taper, color);
			}
		}
	}

	/** Un trait épais : une suite de petits carrés le long du segment. */
	private static void line(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1, float thickness, int color) {
		int size = Math.max(1, Math.round(thickness));
		int half = size / 2;
		float dx = x1 - x0;
		float dy = y1 - y0;
		int steps = Math.max(1, Math.round(Math.max(Math.abs(dx), Math.abs(dy)) / Math.max(1.0f, size * 0.2f)));
		for (int s = 0; s <= steps; s++) {
			int x = Math.round(x0 + dx * s / steps) - half;
			int y = Math.round(y0 + dy * s / steps) - half;
			graphics.fill(x, y, x + size, y + size, color);
		}
	}

	private static float smooth(float t) {
		return t * t * (3.0f - 2.0f * t);
	}
}
