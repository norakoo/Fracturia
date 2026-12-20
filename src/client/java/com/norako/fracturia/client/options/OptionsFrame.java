package com.norako.fracturia.client.options;

import com.norako.fracturia.client.mixin.OptionsSubScreenAccessor;
import com.norako.fracturia.client.ui.SideTabButton;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.StarField;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Le cadre commun du menu Options : décor, barre latérale des catégories à gauche, et contenu de
 * la catégorie dans un panneau à droite.
 *
 * <p>Il s'applique à {@link FracturiaOptionsScreen} et à tous les écrans de réglages de Minecraft
 * ouverts depuis lui (directement ou non). Les écrans de Minecraft ne sont pas réécrits : après
 * leur mise en page, leurs éléments sont simplement déplacés dans le panneau de droite (voir
 * {@code ScreenOptionsFrameMixin}). Changer de catégorie ferme proprement l'écran en cours
 * (les réglages sont appliqués comme avec « Terminé ») puis ouvre la nouvelle catégorie.
 */
public final class OptionsFrame {
	private static final int MARGIN = 6;
	private static final int SIDEBAR_WIDTH = 116;
	private static final int COMPACT_SIDEBAR_WIDTH = 28;
	/** Largeur minimale du panneau : les listes de Minecraft font jusqu'à 340 px, plus la barre de défilement. */
	private static final int MIN_PANEL_WIDTH = 360;
	private static final int TITLE_HEIGHT = 22;
	private static final int TAB_GAP = 2;
	private static final int MAX_TAB_HEIGHT = 22;
	private static final int MIN_TAB_HEIGHT = 16;
	/** Marge entre le bord du panneau et les listes. */
	private static final int LIST_PADDING = 4;
	private static final int TITLE_COLOR = 0xFFF3D68A;
	private static final int LINE_COLOR = 0x9C7BEA;
	private static final int SKY_TOP = 0x05030C;
	private static final int SKY_BOTTOM = 0x170A2C;
	private static final int VEIL_TOP = 0x07040F;
	private static final int VEIL_BOTTOM = 0x1A0D30;
	private static final Component TITLE = Component.translatable("options.title");

	private static final StarField STARS = new StarField(0x0F7105L);
	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();

	/** Écran qui porte les onglets actuels, et ces onglets (retirés à chaque nouvelle mise en page). */
	private static @Nullable Screen owner;
	private static List<AbstractWidget> tabs = List.of();
	private static Layout layout = new Layout(new UiRect(0, 0, 0, 0), new UiRect(0, 0, 0, 0), false, MAX_TAB_HEIGHT);
	/** Écran à ouvrir à la place du prochain changement d'écran (changement de catégorie). */
	private static @Nullable Screen pending;

	private OptionsFrame() {
	}

	/** Position de la barre latérale et du panneau de contenu. */
	public record Layout(UiRect sidebar, UiRect panel, boolean compact, int tabHeight) {
	}

	public static Layout layout(int width, int height) {
		boolean compact = width - SIDEBAR_WIDTH - MARGIN * 3 < MIN_PANEL_WIDTH;
		int sidebarWidth = compact ? COMPACT_SIDEBAR_WIDTH : SIDEBAR_WIDTH;
		UiRect sidebar = new UiRect(MARGIN, MARGIN, sidebarWidth, height - MARGIN * 2);
		UiRect panel = new UiRect(sidebar.right() + MARGIN, MARGIN, width - sidebar.right() - MARGIN * 2, height - MARGIN * 2);
		int count = OptionsCategory.values().length;
		int top = compact ? 4 : TITLE_HEIGHT;
		int tabHeight = (sidebar.height() - top - 4) / count - TAB_GAP;
		return new Layout(sidebar, panel, compact, Math.clamp(tabHeight, MIN_TAB_HEIGHT, MAX_TAB_HEIGHT));
	}

	/** Le menu Options auquel se rattache cet écran, ou {@code null} s'il n'en fait pas partie. */
	public static @Nullable FracturiaOptionsScreen rootOf(@Nullable Screen screen) {
		int guard = 0;
		while (screen instanceof OptionsSubScreen sub && guard++ < 16) {
			if (screen instanceof FracturiaOptionsScreen root) {
				return root;
			}
			screen = ((OptionsSubScreenAccessor) sub).fracturia$getLastScreen();
		}
		return null;
	}

	/** Vrai si l'écran affiché est un écran du menu Options (ses widgets prennent alors le style Fracturia). */
	public static boolean isShowing() {
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen != null && screen == owner && isFramed(screen);
	}

	public static boolean isFramed(@Nullable Screen screen) {
		return rootOf(screen) != null;
	}

	/** Catégorie à mettre en avant pour cet écran : celle de l'écran juste sous le menu Options. */
	public static @Nullable OptionsCategory categoryOf(Screen screen) {
		FracturiaOptionsScreen root = rootOf(screen);
		if (root == null) {
			return null;
		}
		Screen top = screen;
		while (top instanceof OptionsSubScreen sub && !(top instanceof FracturiaOptionsScreen)) {
			Screen last = ((OptionsSubScreenAccessor) sub).fracturia$getLastScreen();
			if (last == root) {
				break;
			}
			top = last;
		}
		return top instanceof FracturiaOptionsScreen hub ? hub.category() : OptionsCategory.of(top);
	}

	/**
	 * Place l'écran dans le cadre, juste après sa propre mise en page : ses éléments vont dans le
	 * panneau de droite, et les onglets de la barre latérale sont (re)créés.
	 */
	public static void arrange(Screen screen, Consumer<AbstractWidget> add, Consumer<GuiEventListener> remove) {
		if (!(screen instanceof OptionsSubScreen sub) || !isFramed(screen)) {
			return;
		}
		if (owner == screen) {
			tabs.forEach(remove);
		}
		owner = screen;
		layout = layout(screen.width, screen.height);
		UiRect panel = layout.panel();
		int dx = panel.centerX() - screen.width / 2;
		// Repartir de la mise en page de Minecraft, pour ne jamais décaler deux fois.
		sub.layout.arrangeElements();
		sub.layout.visitWidgets(widget -> widget.setX(widget.getX() + dx));
		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractSelectionList<?> list) {
				list.updateSizeAndPosition(panel.width() - LIST_PADDING * 2, list.getHeight(), panel.x() + LIST_PADDING, list.getY());
			}
		}

		OptionsCategory selected = categoryOf(screen);
		List<AbstractWidget> created = new ArrayList<>();
		UiRect sidebar = layout.sidebar();
		int y = sidebar.y() + (layout.compact() ? 4 : TITLE_HEIGHT);
		for (OptionsCategory category : OptionsCategory.values()) {
			UiRect rect = new UiRect(sidebar.x() + 3, y, sidebar.width() - 6, layout.tabHeight());
			created.add(new SideTabButton(rect, category.title(), category.icon(), category == selected, layout.compact(), () -> select(screen, category)));
			y += layout.tabHeight() + TAB_GAP;
		}
		tabs = created;
		tabs.forEach(add);
	}

	/** Ouvre une autre catégorie : l'écran actuel se ferme comme avec « Terminé », puis la catégorie s'ouvre. */
	private static void select(Screen current, OptionsCategory category) {
		FracturiaOptionsScreen root = rootOf(current);
		if (root == null) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		Screen target = category.create(root, minecraft.options);
		pending = target;
		current.onClose();
		if (pending != null) {
			// L'écran ne s'est pas fermé de lui-même : on ouvre la catégorie directement.
			pending = null;
			minecraft.gui.setScreen(target);
		}
	}

	/**
	 * Appelé à chaque changement d'écran : renvoie l'écran à ouvrir à la place, ou {@code null} pour
	 * garder celui demandé. Gère le changement de catégorie, et la sortie du menu : fermer une
	 * catégorie ramène à l'écran d'où l'on a ouvert les options, pas à la catégorie Général.
	 */
	public static @Nullable Screen redirect(@Nullable Screen current, @Nullable Screen requested) {
		if (pending != null) {
			Screen target = pending;
			pending = null;
			return target;
		}
		if (requested instanceof FracturiaOptionsScreen root && current instanceof OptionsSubScreen sub
			&& !(current instanceof FracturiaOptionsScreen) && ((OptionsSubScreenAccessor) sub).fracturia$getLastScreen() == root) {
			return root.parent();
		}
		return null;
	}

	/** Décalage horizontal à appliquer aux lignes des listes de Minecraft qui se centrent sur l'écran. */
	public static int contentShift() {
		Screen screen = Minecraft.getInstance().gui.screen();
		if (screen == null || screen != owner) {
			return 0;
		}
		return layout.panel().centerX() - screen.width / 2;
	}

	/** Bord gauche des listes, pour les lignes de Minecraft qui supposent une liste collée au bord de l'écran. */
	public static int listShift() {
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen != null && screen == owner ? layout.panel().x() + LIST_PADDING : 0;
	}

	/** Vrai si la liste appartient à l'écran affiché dans le cadre (son fond est alors le nôtre). */
	public static boolean ownsList(AbstractSelectionList<?> list) {
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen != null && screen == owner && screen.children().contains(list);
	}

	/**
	 * Décor de tous les écrans du menu : le jeu flouté et assombri en partie, ou un ciel étoilé depuis
	 * le menu principal ; puis les panneaux de la barre latérale et du contenu.
	 *
	 * @param blur floute le jeu derrière l'écran (une seule fois par image)
	 */
	public static void extractBackground(Screen screen, GuiGraphicsExtractor graphics, Runnable blur) {
		Minecraft minecraft = Minecraft.getInstance();
		float dt = CLOCK.tick();
		int width = screen.width;
		int height = screen.height;
		if (minecraft.level != null) {
			blur.run();
			graphics.fillGradient(0, 0, width, height, ARGB.color(0.6f, VEIL_TOP), ARGB.color(0.8f, VEIL_BOTTOM));
		} else {
			STARS.tick(dt);
			graphics.fillGradient(0, 0, width, height, ARGB.color(1.0f, SKY_TOP), ARGB.color(1.0f, SKY_BOTTOM));
			STARS.extract(graphics, new UiRect(0, 0, width, height), 1.0f);
		}
		Layout current = screen == owner ? layout : layout(width, height);
		UiSprites.draw(graphics, UiSprites.PANEL, current.sidebar());
		UiSprites.draw(graphics, UiSprites.PANEL, current.panel());
		if (!current.compact()) {
			extractTitle(graphics, minecraft.font, current.sidebar());
		}
	}

	/** « Options » en doré en haut de la barre latérale, souligné d'un trait. */
	private static void extractTitle(GuiGraphicsExtractor graphics, Font font, UiRect sidebar) {
		int titleY = sidebar.y() + 7;
		graphics.centeredText(font, TITLE, sidebar.centerX(), titleY, TITLE_COLOR);
		int lineY = titleY + font.lineHeight + 2;
		int half = Math.min(sidebar.width() / 2 - 10, font.width(TITLE) / 2 + 12);
		graphics.fill(sidebar.centerX() - half, lineY, sidebar.centerX() + half, lineY + 1, ARGB.color(0.6f, LINE_COLOR));
	}
}
