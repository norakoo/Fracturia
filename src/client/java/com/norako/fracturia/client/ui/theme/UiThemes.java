package com.norako.fracturia.client.ui.theme;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.config.FracturiaClientConfig;
import com.norako.fracturia.client.dimension.sift.forge.SoulForgeScreen;
import com.norako.fracturia.client.progression.ClientPlayerProgress;
import com.norako.fracturia.client.screen.death.FracturiaDeathScreen;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Le thème d'interface en cours, et ce qu'il change à l'écran.
 *
 * <p>Le thème s'applique aux écrans de la partie : inventaire, créatif, coffres, fours, stations et
 * écran de mort. Le HUD garde le style de Fracturia, sauf les cœurs qui prennent la couleur du
 * thème. Les menus (pause, options, Firmament, avancements, menu principal) restent violets.
 *
 * <p>Les fractures dessinées hors de ces écrans (annonce des succès, flash de réapparition) prennent
 * aussi le thème, grâce à {@link #begin(UiTheme)}.
 *
 * <p>Pendant le dessin d'un de ces écrans, chaque sprite {@code fracturia:<chemin>} est remplacé par
 * {@code fracturia:theme/<thème>/<chemin>} s'il existe, et les couleurs de la palette de Fracturia
 * passées aux fonctions de dessin sont transformées ({@link ThemeColors}).
 */
public final class UiThemes {
	private static final String HEART_PREFIX = "hud/heart/";
	private static final Map<UiTheme, ThemeColors> COLORS = new EnumMap<>(UiTheme.class);
	private static final Map<UiTheme, Map<Identifier, Identifier>> SPRITES = new EnumMap<>(UiTheme.class);
	private static @Nullable TextureAtlasSprite cachedMissing;

	/** Vrai pendant le dessin d'un écran de la partie qui suit le thème. */
	private static boolean screenScope;
	/** Thème calculé au début du dessin de l'écran (évite de le recalculer à chaque appel). */
	private static UiTheme scopeTheme = UiTheme.FRACTURIA;

	static {
		for (UiTheme theme : UiTheme.values()) {
			if (!theme.isOriginal()) {
				COLORS.put(theme, new ThemeColors(theme));
				SPRITES.put(theme, new HashMap<>());
			}
		}
	}

	private UiThemes() {
	}

	/** Thème de la partie en cours : le choix du joueur s'il est débloqué, sinon celui de la dimension. */
	public static UiTheme current() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null) {
			return UiTheme.FRACTURIA;
		}
		UiTheme chosen = FracturiaClientConfig.uiTheme();
		if (chosen != UiTheme.AUTO && isUnlocked(chosen)) {
			return chosen;
		}
		return UiTheme.forDimension(minecraft.level.dimension().identifier());
	}

	/** Fracturia est toujours disponible ; les autres thèmes se débloquent en visitant leur dimension. */
	public static boolean isUnlocked(UiTheme theme) {
		Identifier dimension = theme.dimension();
		if (theme.isOriginal() || dimension == null) {
			return true;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != null && dimension.equals(minecraft.level.dimension().identifier())) {
			return true;
		}
		return ClientPlayerProgress.get().hasVisited(dimension);
	}

	/** Choix proposés dans les options : Automatique, puis les thèmes débloqués (et le choix actuel). */
	public static List<UiTheme> choices() {
		List<UiTheme> choices = new ArrayList<>();
		UiTheme configured = FracturiaClientConfig.uiTheme();
		for (UiTheme theme : UiTheme.values()) {
			if (theme == UiTheme.AUTO || theme == configured || isUnlocked(theme)) {
				choices.add(theme);
			}
		}
		return choices;
	}

	/** Les écrans de la partie qui prennent le thème. La Forge d'âmes garde ses propres couleurs. */
	public static boolean isThemed(Screen screen) {
		return screen instanceof AbstractContainerScreen<?> && !(screen instanceof SoulForgeScreen) || screen instanceof FracturiaDeathScreen;
	}

	public static void beginScreen(Screen screen) {
		screenScope = isThemed(screen);
		scopeTheme = screenScope ? current() : UiTheme.FRACTURIA;
	}

	/**
	 * Applique un thème à ce qui est dessiné ensuite hors d'un écran (faille d'annonce des succès,
	 * flash de réapparition), jusqu'à {@link #endScreen()}.
	 */
	public static void begin(UiTheme theme) {
		screenScope = true;
		scopeTheme = theme;
	}

	/**
	 * Suspend le thème pour un dessin qui a déjà ses propres couleurs (effets des dimensions), puis
	 * {@link #resume(boolean)} avec la valeur rendue.
	 */
	public static boolean suspend() {
		boolean was = screenScope;
		screenScope = false;
		return was;
	}

	public static void resume(boolean was) {
		screenScope = was;
	}

	public static void endScreen() {
		screenScope = false;
		scopeTheme = UiTheme.FRACTURIA;
	}

	/** Couleur passée à une fonction de dessin, transformée si un écran à thème est en cours de dessin. */
	public static int color(int argb) {
		if (!screenScope || scopeTheme.isOriginal()) {
			return argb;
		}
		return COLORS.get(scopeTheme).apply(argb);
	}

	/** Sprite à dessiner à la place de {@code id} : sa version du thème si elle existe. */
	public static Identifier sprite(TextureAtlas atlas, Identifier id) {
		if (!Fracturia.MOD_ID.equals(id.getNamespace())) {
			return id;
		}
		UiTheme theme;
		if (screenScope) {
			theme = scopeTheme;
		} else if (id.getPath().startsWith(HEART_PREFIX)) {
			// Les cœurs du HUD suivent le thème, le reste du HUD non.
			theme = current();
		} else {
			return id;
		}
		if (theme.isOriginal()) {
			return id;
		}
		TextureAtlasSprite missing = atlas.missingSprite();
		if (missing != cachedMissing) {
			// Ressources rechargées (F3 + T, pack de ressources) : on oublie ce qu'on savait.
			cachedMissing = missing;
			SPRITES.values().forEach(Map::clear);
		}
		return SPRITES.get(theme).computeIfAbsent(id, original -> {
			Identifier themed = Fracturia.id("theme/" + theme.key() + "/" + original.getPath());
			return atlas.getSprite(themed) != missing ? themed : original;
		});
	}
}
