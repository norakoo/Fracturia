package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;

/**
 * Tout ce qui, à la mort et à la réapparition, est propre à une dimension :
 * <ul>
 *   <li>l'ouverture ({@link Breach}) où se trouvent les boutons de l'écran de mort, et qui annonce
 *       aussi les succès en haut de l'écran ;</li>
 *   <li>la traversée plein écran après la plongée dans l'ouverture ;</li>
 *   <li>le flash de la réapparition ;</li>
 *   <li>les sons et la teinte qui assombrit le monde.</li>
 * </ul>
 * Une instance par mort (elle garde ses particules) ; voir {@link DimensionEffects}.
 */
public abstract class DimensionEffect {
	private final SoundEvent crack;
	private final SoundEvent open;
	private final SoundEvent dive;
	private final SoundEvent flash;
	private final SoundEvent notifyOpen;
	private final SoundEvent notifyClose;

	/** Sons nommés {@code ui.effect.<clé>.crack|open|dive|flash|notify_open|notify_close} dans sounds.json. */
	protected DimensionEffect(String key) {
		this("ui.effect." + key + ".crack", "ui.effect." + key + ".open", "ui.effect." + key + ".dive",
			"ui.effect." + key + ".flash", "ui.effect." + key + ".notify_open", "ui.effect." + key + ".notify_close");
	}

	protected DimensionEffect(String crack, String open, String dive, String flash, String notifyOpen, String notifyClose) {
		this.crack = UiSounds.event(crack);
		this.open = UiSounds.event(open);
		this.dive = UiSounds.event(dive);
		this.flash = UiSounds.event(flash);
		this.notifyOpen = UiSounds.event(notifyOpen);
		this.notifyClose = UiSounds.event(notifyClose);
	}

	/** Une nouvelle ouverture, à construire avec {@link Breach#build}. */
	public abstract Breach newBreach();

	/** Teinte du monde derrière l'écran de mort, en haut et en bas (RVB). */
	public abstract int tintTop();

	public abstract int tintBottom();

	/**
	 * Fait avancer la traversée.
	 *
	 * @param progress avancement de la traversée, de 0 à 1
	 */
	public abstract void tickPassage(float dt, float progress);

	/** La traversée, sur tout l'écran ; {@code alpha} la fait apparaître à la fin de la plongée. */
	public abstract void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time);

	/**
	 * Le flash de réapparition, par-dessus le jeu.
	 *
	 * @param strength intensité, de 0 à 1 (monte vite puis s'efface)
	 * @param lineY    hauteur (part de l'écran) où l'ouverture s'est refermée
	 * @param time     secondes depuis le début du flash
	 */
	public abstract void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time);

	public SoundEvent crackSound() {
		return crack;
	}

	public SoundEvent openSound() {
		return open;
	}

	public SoundEvent diveSound() {
		return dive;
	}

	public SoundEvent flashSound() {
		return flash;
	}

	/** Sons de l'annonce des succès (ouverture, fermeture). */
	public SoundEvent notifyOpenSound() {
		return notifyOpen;
	}

	public SoundEvent notifyCloseSound() {
		return notifyClose;
	}

	/** Flash commun : un voile de couleur, plus clair autour de la ligne où l'ouverture s'est refermée. */
	protected static void veil(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, int color, int core) {
		graphics.fill(0, 0, width, height, ARGB.color(0.85f * strength, color));
		int cy = Math.round(height * lineY);
		int glow = Math.round(height * 0.18f);
		graphics.fillGradient(0, cy - glow, width, cy, ARGB.color(0.0f, core), ARGB.color(0.5f * strength, core));
		graphics.fillGradient(0, cy, width, cy + glow, ARGB.color(0.5f * strength, core), ARGB.color(0.0f, core));
	}
}
