package com.norako.fracturia.client.advancement.camera;

import com.norako.fracturia.client.advancement.ui.UiAnimation;
import com.norako.fracturia.client.advancement.ui.UiRect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * Caméra de l'arbre des avancements : position, zoom, glisser-déplacer avec inertie et limites.
 *
 * <p>La position {@code (x, y)} est le point de l'arbre affiché au centre de la zone, en pixels
 * d'arbre. Toutes les animations utilisent le temps réel écoulé, pas le nombre d'images.
 *
 * <p>Les niveaux de zoom sont choisis pour que, au repos, chaque pixel des sprites tombe sur un
 * nombre entier de pixels de l'écran : le pixel art reste net quelle que soit l'échelle d'interface.
 */
public final class TreeCamera {
	private static final float MIN_ZOOM = 0.5f;
	private static final float MAX_ZOOM = 2.0f;
	private static final float ZOOM_SPEED = 14.0f;
	private static final float RECENTER_SPEED = 9.0f;
	/** Freinage de l'inertie, en 1/seconde. */
	private static final float FRICTION = 5.0f;
	/** En dessous de cette vitesse (pixels d'arbre par seconde), l'inertie s'arrête. */
	private static final float MIN_SPEED = 3.0f;
	/** Vitesse maximale de l'élan, en pixels d'interface par seconde. */
	private static final float MAX_FLING_SPEED = 1800.0f;
	/** Part de contenu (pixels d'interface) qui reste toujours visible au bord de la zone. */
	private static final float VISIBLE_MARGIN = 48.0f;

	private UiRect viewport = new UiRect(0, 0, 1, 1);
	private float minX;
	private float minY;
	private float maxX;
	private float maxY;

	private float x;
	private float y;
	private float zoom = 1.0f;
	private float targetZoom = 1.0f;
	private List<Float> zoomLevels = List.of(1.0f);

	private boolean dragging;
	private double lastMouseX;
	private double lastMouseY;
	private float pendingDx;
	private float pendingDy;
	private float vx;
	private float vy;

	private boolean anchored;
	private float anchorScreenX;
	private float anchorScreenY;
	private float anchorTreeX;
	private float anchorTreeY;

	private boolean recentering;
	private float recenterX;
	private float recenterY;

	/** Zone de l'écran où l'arbre est affiché. */
	public void setViewport(UiRect viewport) {
		this.viewport = viewport;
	}

	/** Limites du contenu de l'arbre, en pixels d'arbre. */
	public void setContent(float minX, float minY, float maxX, float maxY) {
		this.minX = minX;
		this.minY = minY;
		this.maxX = maxX;
		this.maxY = maxY;
	}

	/** Calcule les niveaux de zoom « pixel parfait » pour l'échelle d'interface actuelle. */
	public void setGuiScale(int guiScale) {
		List<Float> levels = new ArrayList<>();
		int scale = Math.max(1, guiScale);
		for (int k = 1; k <= Math.round(MAX_ZOOM * scale); k++) {
			float level = (float) k / scale;
			if (level >= MIN_ZOOM - 1.0e-4f && level <= MAX_ZOOM + 1.0e-4f) {
				levels.add(level);
			}
		}
		if (!levels.contains(1.0f)) {
			levels.add(1.0f);
		}
		levels.sort(Float::compare);
		zoomLevels = List.copyOf(levels);
	}

	/** Place immédiatement la caméra, zoom 1, sans mouvement en cours. */
	public void placeAt(float centerX, float centerY) {
		x = centerX;
		y = centerY;
		zoom = targetZoom = 1.0f;
		vx = vy = 0.0f;
		dragging = anchored = recentering = false;
		clamp();
	}

	/** Ramène en douceur la caméra sur un point, au zoom 1. */
	public void recenterOn(float centerX, float centerY) {
		recentering = true;
		recenterX = centerX;
		recenterY = centerY;
		targetZoom = 1.0f;
		anchored = false;
		vx = vy = 0.0f;
	}

	/** Début du glisser, à la position de la souris (pixels d'interface). */
	public void startDrag(double mouseX, double mouseY) {
		dragging = true;
		lastMouseX = mouseX;
		lastMouseY = mouseY;
		recentering = false;
		anchored = false;
		vx = vy = 0.0f;
		pendingDx = pendingDy = 0.0f;
	}

	/**
	 * La souris est maintenant en {@code mouseX, mouseY} : le contenu la suit exactement.
	 * On se base sur la position réelle de la souris, pas sur le déplacement cumulé par le jeu,
	 * pour ignorer tout mouvement fait avant le clic.
	 */
	public void dragTo(double mouseX, double mouseY) {
		float tx = (float) (mouseX - lastMouseX) / zoom;
		float ty = (float) (mouseY - lastMouseY) / zoom;
		lastMouseX = mouseX;
		lastMouseY = mouseY;
		x -= tx;
		y -= ty;
		pendingDx -= tx;
		pendingDy -= ty;
		clamp();
	}

	/** Fin du glisser : la caméra continue sur sa lancée puis ralentit. */
	public void endDrag() {
		dragging = false;
		float speed = (float) Math.hypot(vx, vy) * zoom;
		if (speed > MAX_FLING_SPEED) {
			vx *= MAX_FLING_SPEED / speed;
			vy *= MAX_FLING_SPEED / speed;
		}
	}

	public boolean isDragging() {
		return dragging;
	}

	/** Zoom d'un cran ({@code direction} positive = zoom avant), autour du point de l'écran donné. */
	public void zoomAt(double screenX, double screenY, double direction) {
		if (direction == 0.0) {
			return;
		}
		int index = nearestLevel(targetZoom);
		index = Mth.clamp(index + (direction > 0 ? 1 : -1), 0, zoomLevels.size() - 1);
		targetZoom = zoomLevels.get(index);
		anchored = true;
		recentering = false;
		anchorScreenX = (float) screenX;
		anchorScreenY = (float) screenY;
		anchorTreeX = toTreeX(screenX);
		anchorTreeY = toTreeY(screenY);
	}

	private int nearestLevel(float value) {
		int best = 0;
		for (int i = 1; i < zoomLevels.size(); i++) {
			if (Math.abs(zoomLevels.get(i) - value) < Math.abs(zoomLevels.get(best) - value)) {
				best = i;
			}
		}
		return best;
	}

	/** Avance les animations de {@code dt} secondes. */
	public void tick(float dt) {
		if (Math.abs(zoom - targetZoom) > 1.0e-4f) {
			zoom = UiAnimation.approach(zoom, targetZoom, ZOOM_SPEED, dt);
			if (Math.abs(zoom - targetZoom) < 1.0e-3f) {
				zoom = targetZoom;
			}
			if (anchored) {
				x = anchorTreeX - (anchorScreenX - viewport.centerX()) / zoom;
				y = anchorTreeY - (anchorScreenY - viewport.centerY()) / zoom;
			}
		} else {
			anchored = false;
		}

		if (dragging) {
			// Vitesse de la main, lissée : sert d'élan au relâchement.
			if (dt > 0.0f) {
				vx = Mth.lerp(0.5f, vx, pendingDx / dt);
				vy = Mth.lerp(0.5f, vy, pendingDy / dt);
			}
			pendingDx = pendingDy = 0.0f;
		} else if (recentering) {
			x = UiAnimation.approach(x, recenterX, RECENTER_SPEED, dt);
			y = UiAnimation.approach(y, recenterY, RECENTER_SPEED, dt);
			if (Math.abs(x - recenterX) < 0.2f && Math.abs(y - recenterY) < 0.2f) {
				x = recenterX;
				y = recenterY;
				recentering = false;
			}
		} else if (vx != 0.0f || vy != 0.0f) {
			x += vx * dt;
			y += vy * dt;
			float damping = (float) Math.exp(-FRICTION * dt);
			vx *= damping;
			vy *= damping;
			if (Math.hypot(vx, vy) < MIN_SPEED) {
				vx = vy = 0.0f;
			}
		}
		clamp();
	}

	/** Garde toujours une partie de l'arbre visible : impossible de se perdre dans le vide. */
	private void clamp() {
		float marginX = Math.min(VISIBLE_MARGIN, viewport.width() / 2.0f) / zoom;
		float marginY = Math.min(VISIBLE_MARGIN, viewport.height() / 2.0f) / zoom;
		float halfW = viewport.width() / 2.0f / zoom;
		float halfH = viewport.height() / 2.0f / zoom;
		float clampedX = clampAxis(x, minX - halfW + marginX, maxX + halfW - marginX);
		float clampedY = clampAxis(y, minY - halfH + marginY, maxY + halfH - marginY);
		if (clampedX != x) {
			vx = 0.0f;
			x = clampedX;
		}
		if (clampedY != y) {
			vy = 0.0f;
			y = clampedY;
		}
	}

	private static float clampAxis(float value, float low, float high) {
		if (low > high) {
			return (low + high) / 2.0f;
		}
		return Mth.clamp(value, low, high);
	}

	/** Applique la caméra : ensuite, on dessine l'arbre directement en pixels d'arbre. */
	public void apply(Matrix3x2fStack pose) {
		pose.translate(viewport.centerX(), viewport.centerY());
		pose.scale(zoom, zoom);
		pose.translate(-x, -y);
	}

	/** Point de l'arbre au centre de la zone, en pixels d'arbre. */
	public float centerX() {
		return x;
	}

	public float centerY() {
		return y;
	}

	/** Position à l'écran d'un point de l'arbre (l'inverse de {@link #toTreeX}). */
	public int toScreenX(float treeX) {
		return Math.round(viewport.centerX() + (treeX - x) * zoom);
	}

	public int toScreenY(float treeY) {
		return Math.round(viewport.centerY() + (treeY - y) * zoom);
	}

	public float toTreeX(double screenX) {
		return x + ((float) screenX - viewport.centerX()) / zoom;
	}

	public float toTreeY(double screenY) {
		return y + ((float) screenY - viewport.centerY()) / zoom;
	}

	/** Partie de l'arbre visible à l'écran, pour ne dessiner que ce qui se voit. */
	public float visibleLeft() {
		return toTreeX(viewport.x());
	}

	public float visibleTop() {
		return toTreeY(viewport.y());
	}

	public float visibleRight() {
		return toTreeX(viewport.right());
	}

	public float visibleBottom() {
		return toTreeY(viewport.bottom());
	}

	public float zoom() {
		return zoom;
	}
}
