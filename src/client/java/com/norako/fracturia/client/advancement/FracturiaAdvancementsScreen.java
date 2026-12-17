package com.norako.fracturia.client.advancement;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.norako.fracturia.client.advancement.background.CategoryThemes;
import com.norako.fracturia.client.advancement.background.ParallaxBackground;
import com.norako.fracturia.client.advancement.camera.TreeCamera;
import com.norako.fracturia.client.advancement.category.AdvancementCategories;
import com.norako.fracturia.client.advancement.category.CategoryState;
import com.norako.fracturia.client.advancement.info.AdvancementDetails;
import com.norako.fracturia.client.advancement.info.AdvancementTooltip;
import com.norako.fracturia.client.advancement.progress.AnimatedProgressBar;
import com.norako.fracturia.client.advancement.progress.ClientAdvancementCounts;
import com.norako.fracturia.client.advancement.sound.AdvancementSounds;
import com.norako.fracturia.client.advancement.tree.AdvancementTreeModel;
import com.norako.fracturia.client.advancement.tree.AdvancementTreeRenderer;
import com.norako.fracturia.client.advancement.tree.TreeNode;
import com.norako.fracturia.client.advancement.ui.CategoryTabButton;
import com.norako.fracturia.client.advancement.ui.FracturiaButton;
import com.norako.fracturia.client.advancement.ui.FracturiaUiSprites;
import com.norako.fracturia.client.advancement.ui.ScreenTransition;
import com.norako.fracturia.client.advancement.ui.UiAnimation;
import com.norako.fracturia.client.advancement.ui.UiRect;
import com.norako.fracturia.client.advancement.ui.UiText;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;

/**
 * Menu des avancements de Fracturia, en plein écran. Il remplace l'écran vanilla
 * (voir {@code GuiSetScreenMixin}) et lit les vraies données d'avancements du client.
 */
public class FracturiaAdvancementsScreen extends Screen implements ClientAdvancements.Listener {
	private static final Component TITLE = Component.translatable("gui.fracturia.advancements.title");
	private static final Component SUBTITLE = Component.translatable("gui.fracturia.advancements.subtitle");
	private static final Component BACK = Component.translatable("gui.fracturia.advancements.back");
	private static final Component EMPTY = Component.translatable("gui.fracturia.advancements.empty");
	private static final Component UNDISCOVERED = Component.translatable("gui.fracturia.advancements.undiscovered");
	private static final Component RECENTER = Component.translatable("gui.fracturia.advancements.recenter");

	private static final int BACKGROUND_TOP = 0xFF110E22;
	private static final int BACKGROUND_BOTTOM = 0xFF06050C;
	private static final int TITLE_COLOR = 0xFFF1EDFF;
	private static final int SUBTITLE_COLOR = 0xFF9C94BC;
	private static final int SEPARATOR_COLOR = 0x66B28CFF;
	private static final int INFO_NAME_COLOR = 0xFFF1EDFF;
	private static final int INFO_TEXT_COLOR = 0xFF9C94BC;
	private static final int EMPTY_COLOR = 0xFF6F6890;
	/** Marge intérieure de la zone de l'arbre. */
	private static final int TREE_PADDING = 14;
	/** Bordure du cadre de la zone de l'arbre, que l'arbre ne recouvre jamais. */
	private static final int TREE_BORDER = 2;
	private static final float HOVER_SPEED = 18.0f;
	private static final int RECENTER_HEIGHT = 16;
	/** En dessous de ce déplacement (pixels d'interface), un appui-relâché est un clic, pas un glisser. */
	private static final double CLICK_TOLERANCE = 3.0;
	private static final int PROGRESS_BAR_MIN_WIDTH = 70;
	/** Changement de catégorie : durée d'apparition de l'arbre (secondes) et glissement (pixels). */
	private static final float TREE_REVEAL_DURATION = 0.25f;
	private static final int TREE_REVEAL_SLIDE = 10;
	/** Sélection d'un avancement : les coins dorés se resserrent depuis cet écart (pixels). */
	private static final int SELECTION_POP = 4;
	private static final float SELECTION_POP_SPEED = 14.0f;
	/** Ouverture et fermeture : l'écran grandit légèrement depuis cette échelle et remonte de quelques pixels. */
	private static final float OPEN_SCALE = 0.96f;
	private static final int OPEN_SLIDE = 8;

	/** Dernière catégorie ouverte, retrouvée à la prochaine ouverture du menu. */
	private static String lastSelectedKey;

	private final ClientAdvancements advancements;
	private final Screen lastScreen;
	private AdvancementsLayout layout;
	/** Zones dérivées de la mise en page, calculées une fois par init() (pas à chaque image). */
	private UiRect treeClip;
	private UiRect infoContent;
	private List<CategoryState> categories = List.of();
	private int selected;
	private boolean initializing;
	private AdvancementTreeModel treeModel = AdvancementTreeModel.EMPTY;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private Object hoveredId;
	private float hoverLift;
	private final TreeCamera camera = new TreeCamera();
	/** Catégorie pour laquelle la caméra a été placée : on la replace seulement si elle change. */
	private String cameraCategoryKey;
	/** Partie visible de l'arbre, réutilisée à chaque image (gauche, haut, droite, bas). */
	private final float[] visibleTree = new float[4];
	private FracturiaButton recenterButton;
	private final AdvancementTooltip tooltip = new AdvancementTooltip();
	private final AdvancementDetails details = new AdvancementDetails();
	/** Avancement sous le curseur, calculé pendant le dessin de l'arbre. */
	private TreeNode hoveredNode;
	/** Avancement sélectionné d'un clic : ses détails remplacent ceux de la catégorie en bas. */
	private TreeNode selectedNode;
	private float frameDt;
	/** Dernière position de l'avancement survolé à l'écran : l'infobulle y reste pendant son fondu de sortie. */
	private int tooltipLeft;
	private int tooltipTop;
	private int tooltipRight;
	private final AnimatedProgressBar progressBar = new AnimatedProgressBar();
	private final ParallaxBackground background = new ParallaxBackground();
	/** Faux jusqu'au premier choix d'ambiance : la première s'affiche sans fondu. */
	private boolean backgroundReady;
	private final ScreenTransition transition = new ScreenTransition();
	/** Apparition de l'arbre après un changement de catégorie, de 0 à 1. */
	private float treeReveal = 1.0f;
	/** Animation de sélection, de 1 (vient d'être sélectionné) à 0. */
	private float selectionPop;
	/** Le son d'ouverture ne joue qu'une fois (init() est rappelée quand la fenêtre change de taille). */
	private boolean openSoundPlayed;
	/** Textes de progression, recréés seulement quand les nombres changent (pas à chaque image). */
	private Component progressCount = Component.empty();
	private int progressCountObtained = -1;
	private int progressCountTotal = -1;
	private Component progressPercent = Component.empty();
	private int progressPercentValue = -1;
	private double pressX;
	private double pressY;

	public FracturiaAdvancementsScreen(ClientAdvancements advancements, Screen lastScreen) {
		super(TITLE);
		this.advancements = advancements;
		this.lastScreen = lastScreen;
	}

	@Override
	protected void init() {
		initializing = true;
		layout = AdvancementsLayout.compute(width, height);
		treeClip = layout.tree().inset(TREE_BORDER);
		infoContent = layout.info().inset(8);
		camera.setViewport(treeClip());
		camera.setGuiScale(minecraft.getWindow().getGuiScale());
		cameraCategoryKey = null;
		advancements.setListener(this);
		ClientAdvancementCounts.setListener(this::onAdvancementsUpdated);

		List<UiRect> tabs = layout.tabs(categories.size());
		for (int i = 0; i < categories.size(); i++) {
			int index = i;
			addRenderableWidget(new CategoryTabButton(tabs.get(i), () -> categories.get(index), () -> selected == index, () -> onTabPressed(index)));
		}
		addRenderableWidget(new FracturiaButton(layout.back(), BACK, this::onClose));
		int recenterWidth = font.width(RECENTER) + 14;
		UiRect clip = treeClip();
		recenterButton = addRenderableWidget(new FracturiaButton(
			new UiRect(clip.right() - recenterWidth - 4, clip.y() + 4, recenterWidth, RECENTER_HEIGHT), RECENTER, this::recenter));

		if (!openSoundPlayed) {
			openSoundPlayed = true;
			AdvancementSounds.play(AdvancementSounds.OPEN);
		}
		int remembered = indexOf(lastSelectedKey);
		select(remembered >= 0 ? remembered : selected);
		initializing = false;
	}

	/** Clic sur un onglet : son de sélection (seulement si la catégorie change), puis sélection. */
	private void onTabPressed(int index) {
		if (index != selected) {
			AdvancementSounds.play(AdvancementSounds.CATEGORY_SELECT);
		}
		select(index);
	}

	/** Sélectionne une catégorie et prévient le serveur, comme le fait l'écran vanilla. */
	private void select(int index) {
		if (index < 0 || index >= categories.size()) {
			return;
		}
		selected = index;
		refreshTree();
		CategoryState state = categories.get(index);
		lastSelectedKey = state.category().key();
		if (!state.isEmpty()) {
			advancements.setSelectedTab(state.root().holder(), true);
		}
	}

	/**
	 * Reconstruit l'arbre affiché (seulement quand les données ou la catégorie changent).
	 * La caméra est replacée sur la racine quand on change de catégorie, pas quand un avancement est obtenu.
	 */
	private void refreshTree() {
		treeModel = selected < categories.size()
			? AdvancementTreeModel.build(categories.get(selected), advancements.progress())
			: AdvancementTreeModel.EMPTY;
		selectedNode = treeModel.find(selectedNode);
		progressBar.setTarget(selected < categories.size() ? categories.get(selected).ratio() : 0.0f);
		if (layout == null || selected >= categories.size()) {
			return;
		}
		if (treeModel.isEmpty()) {
			updateBackground();
			return;
		}
		camera.setContent(treeModel.minX(), treeModel.minY(), treeModel.minX() + treeModel.width(), treeModel.minY() + treeModel.height());
		String key = categories.get(selected).category().key();
		if (!key.equals(cameraCategoryKey)) {
			cameraCategoryKey = key;
			selectedNode = null;
			if (backgroundReady) {
				treeReveal = 0.0f;
			}
			float[] home = homePosition();
			camera.placeAt(home[0], home[1]);
		}
		updateBackground();
	}

	/** Ambiance de la catégorie sélectionnée (fondu si elle change, sauf à l'ouverture). */
	private void updateBackground() {
		background.setTheme(CategoryThemes.forCategory(categories.get(selected).category().key()),
			camera.centerX(), camera.centerY(), !backgroundReady);
		backgroundReady = true;
	}

	/** Bouton « Recentrer » : retour en douceur sur la racine, au zoom 1. */
	private void recenter() {
		if (!treeModel.isEmpty()) {
			float[] home = homePosition();
			camera.recenterOn(home[0], home[1]);
		}
	}

	/**
	 * Position de départ de la caméra : l'arbre centré s'il tient dans la zone. Sinon, la racine
	 * est placée près du bord gauche et au milieu de la hauteur.
	 */
	private float[] homePosition() {
		UiRect clip = treeClip();
		TreeNode root = treeModel.nodes().getFirst();
		float centerX = treeModel.width() <= clip.width() - 2 * TREE_PADDING
			? treeModel.minX() + treeModel.width() / 2.0f
			: root.x() - TREE_PADDING + clip.width() / 2.0f;
		float centerY = treeModel.height() <= clip.height() - 2 * TREE_PADDING
			? treeModel.minY() + treeModel.height() / 2.0f
			: root.centerY();
		return new float[] {centerX, centerY};
	}

	/** Intérieur du cadre de l'arbre : l'arbre ne dessine jamais en dehors. Calculé dans init(). */
	private UiRect treeClip() {
		return treeClip;
	}

	private int indexOf(String key) {
		for (int i = 0; i < categories.size(); i++) {
			if (categories.get(i).category().key().equals(key)) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void removed() {
		advancements.setListener(null);
		ClientAdvancementCounts.setListener(null);
		ClientPacketListener connection = minecraft.getConnection();
		if (connection != null) {
			connection.send(ServerboundSeenAdvancementsPacket.closedScreen());
		}
	}

	/** Échap, Retour ou la touche des avancements : on joue la fermeture, puis on quitte (voir {@link #tick()}). */
	@Override
	public void onClose() {
		if (!transition.isClosing()) {
			AdvancementSounds.play(AdvancementSounds.CLOSE);
		}
		transition.startClosing();
	}

	@Override
	public void tick() {
		super.tick();
		if (transition.isClosed()) {
			minecraft.gui.setScreen(lastScreen);
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (minecraft.options.keyAdvancements.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fillGradient(0, 0, width, height, BACKGROUND_TOP, BACKGROUND_BOTTOM);
		extractHeader(graphics);
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.PANEL, layout.sidebar());
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.PANEL, layout.tree());
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.PANEL, layout.info());

		// L'arbre et les infos sont dessinés ici, sous les boutons (Recentrer reste par-dessus l'arbre).
		float dt = frameDt;
		treeReveal = Math.min(1.0f, treeReveal + dt / TREE_REVEAL_DURATION);
		selectionPop = UiAnimation.approach(selectionPop, 0.0f, SELECTION_POP_SPEED, dt);
		hoveredNode = null;
		camera.tick(dt);
		progressBar.tick(dt);
		background.tick(dt);
		recenterButton.visible = !treeModel.isEmpty();
		if (selected < categories.size()) {
			CategoryState state = categories.get(selected);
			extractTree(graphics, state, mouseX, mouseY, dt);
			extractInfo(graphics, state);
		}
		if (camera.isDragging()) {
			graphics.requestCursor(CursorTypes.RESIZE_ALL);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		frameDt = clock.tick();
		transition.tick(frameDt);
		float shown = transition.eased();

		// Ouverture / fermeture : tout l'écran grandit légèrement et remonte en sortant de l'ombre.
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		float scale = OPEN_SCALE + (1.0f - OPEN_SCALE) * shown;
		pose.translate(width / 2.0f, height / 2.0f + (1.0f - shown) * OPEN_SLIDE);
		pose.scale(scale, scale);
		pose.translate(-width / 2.0f, -height / 2.0f);
		extractContents(graphics, mouseX, mouseY, partialTick);
		pose.popMatrix();
		if (shown < 1.0f) {
			graphics.nextStratum();
			graphics.fill(0, 0, width, height, ARGB.color(1.0f - shown, BACKGROUND_BOTTOM));
		}
	}

	/** Tout l'écran, puis par-dessus (widgets compris) l'infobulle de l'avancement survolé. */
	private void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		TreeNode hovered = recenterButton.isHovered() ? null : hoveredNode;
		if (hovered != null) {
			tooltipLeft = camera.toScreenX(hovered.x());
			tooltipTop = camera.toScreenY(hovered.y());
			tooltipRight = camera.toScreenX(hovered.x() + TreeNode.SIZE);
		}
		tooltip.update(font, hovered, frameDt);
		tooltip.extract(graphics, font, tooltipLeft, tooltipTop, tooltipRight, width, height);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (transition.isClosing()) {
			return true;
		}
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && !treeModel.isEmpty() && treeClip().contains(event.x(), event.y())) {
			camera.startDrag(event.x(), event.y());
			pressX = event.x();
			pressY = event.y();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (camera.isDragging()) {
			camera.dragTo(event.x(), event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (camera.isDragging() && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			camera.endDrag();
			if (Math.abs(event.x() - pressX) < CLICK_TOLERANCE && Math.abs(event.y() - pressY) < CLICK_TOLERANCE) {
				selectAt(event.x(), event.y());
			}
			return true;
		}
		return super.mouseReleased(event);
	}

	/** Clic sur l'arbre : sélectionne l'avancement sous le curseur, ou désélectionne sur le vide. */
	private void selectAt(double mouseX, double mouseY) {
		float treeX = camera.toTreeX(mouseX);
		float treeY = camera.toTreeY(mouseY);
		TreeNode clicked = null;
		for (TreeNode node : treeModel.nodes()) {
			if (node.contains(treeX, treeY)) {
				clicked = node;
			}
		}
		selectedNode = clicked == selectedNode ? null : clicked;
		if (selectedNode != null) {
			selectionPop = 1.0f;
			AdvancementSounds.play(AdvancementSounds.ADVANCEMENT_SELECT);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!treeModel.isEmpty() && treeClip().contains(mouseX, mouseY)) {
			camera.zoomAt(mouseX, mouseY, scrollY);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void extractHeader(GuiGraphicsExtractor graphics) {
		UiRect header = layout.header();
		boolean large = header.height() >= 40;
		int titleScale = large ? 2 : 1;
		int titleHeight = font.lineHeight * titleScale;
		int x = header.x() + 4;
		int titleY = header.y() + (large ? 4 : 3);

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, titleY);
		pose.scale(titleScale, titleScale);
		graphics.text(font, TITLE, 0, 0, TITLE_COLOR, true);
		pose.popMatrix();

		graphics.text(font, SUBTITLE, x, titleY + titleHeight + 3, SUBTITLE_COLOR, false);
		graphics.horizontalLine(header.x(), header.right() - 1, header.bottom() - 1, SEPARATOR_COLOR);
	}

	/** Zone de l'arbre : dessinée à travers la caméra, uniquement à l'intérieur du cadre (clipping). */
	private void extractTree(GuiGraphicsExtractor graphics, CategoryState state, int mouseX, int mouseY, float dt) {
		UiRect tree = layout.tree();
		UiRect backgroundClip = treeClip();
		graphics.enableScissor(backgroundClip.x(), backgroundClip.y(), backgroundClip.right(), backgroundClip.bottom());
		background.extract(graphics, backgroundClip, camera.centerX(), camera.centerY());
		graphics.disableScissor();
		if (treeModel.isEmpty()) {
			boolean fracturia = state.category().root().equals(AdvancementCategories.FRACTURIA_ROOT);
			graphics.centeredText(font, fracturia ? EMPTY : UNDISCOVERED, tree.centerX(), tree.centerY() - font.lineHeight / 2, EMPTY_COLOR);
			return;
		}
		UiRect clip = treeClip();
		TreeNode hovered = null;
		if (!camera.isDragging() && clip.contains(mouseX, mouseY)) {
			float treeX = camera.toTreeX(mouseX);
			float treeY = camera.toTreeY(mouseY);
			List<TreeNode> nodes = treeModel.nodes();
			for (int i = 0; i < nodes.size(); i++) {
				if (nodes.get(i).contains(treeX, treeY)) {
					hovered = nodes.get(i);
				}
			}
		}
		Object id = hovered == null ? null : hovered.holder().id();
		if (id == null || !id.equals(hoveredId)) {
			hoverLift = 0.0f;
		}
		hoveredId = id;
		hoveredNode = hovered;
		hoverLift = UiAnimation.approach(hoverLift, hovered == null ? 0.0f : 1.0f, HOVER_SPEED, dt);

		visibleTree[0] = camera.visibleLeft();
		visibleTree[1] = camera.visibleTop();
		visibleTree[2] = camera.visibleRight();
		visibleTree[3] = camera.visibleBottom();

		graphics.enableScissor(clip.x(), clip.y(), clip.right(), clip.bottom());
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		// Changement de catégorie : l'arbre glisse de quelques pixels et sort du décor en fondu.
		float reveal = 1.0f - (1.0f - treeReveal) * (1.0f - treeReveal);
		pose.translate((1.0f - reveal) * TREE_REVEAL_SLIDE, 0.0f);
		camera.apply(pose);
		AdvancementTreeRenderer.extract(graphics, font, treeModel, 0, 0, hovered, hoverLift, selectedNode,
			Math.round(selectionPop * SELECTION_POP), visibleTree);
		pose.popMatrix();
		if (reveal < 1.0f) {
			background.extract(graphics, clip, camera.centerX(), camera.centerY(), 1.0f - reveal);
		}
		graphics.disableScissor();
	}

	/**
	 * Zone d'informations : les détails de l'avancement sélectionné, ou sinon la catégorie
	 * sélectionnée et son nombre d'avancements.
	 */
	private void extractInfo(GuiGraphicsExtractor graphics, CategoryState state) {
		UiRect info = infoContent;
		if (selectedNode != null) {
			details.extract(graphics, font, selectedNode, info);
			return;
		}
		int iconY = info.centerY() - 8;
		graphics.item(state.category().icon(), info.x(), iconY);

		int progressWidth = state.total() > 0 ? extractProgress(graphics, state, info) : 0;
		int textX = info.x() + 16 + 8;
		int textWidth = info.right() - progressWidth - 12 - textX;
		boolean withDescription = !state.category().description().getString().isEmpty();
		int nameY = withDescription ? info.centerY() - font.lineHeight - 1 : info.centerY() - font.lineHeight / 2;
		graphics.text(font, UiText.ellipsize(font, state.category().name(), textWidth), textX, nameY, INFO_NAME_COLOR, true);
		if (withDescription) {
			graphics.text(font, UiText.ellipsize(font, state.category().description(), textWidth), textX, nameY + font.lineHeight + 2, INFO_TEXT_COLOR, false);
		}
	}

	/**
	 * Progression de la catégorie, à droite de la zone d'informations :
	 * « Accomplis : 24 / 50 », puis la barre animée et le pourcentage.
	 *
	 * @return la largeur occupée
	 */
	private int extractProgress(GuiGraphicsExtractor graphics, CategoryState state, UiRect info) {
		if (state.obtained() != progressCountObtained || state.total() != progressCountTotal) {
			progressCountObtained = state.obtained();
			progressCountTotal = state.total();
			progressCount = Component.translatable("gui.fracturia.advancements.progress.obtained", state.obtained(), state.total());
		}
		// Arrondi vers le bas : « 100 % » seulement quand tout est vraiment accompli.
		int percent = (int) Math.floor(progressBar.shown() * 100.0f + 0.0001f);
		if (percent != progressPercentValue) {
			progressPercentValue = percent;
			progressPercent = Component.translatable("gui.fracturia.advancements.progress.percent", percent);
		}
		int percentSlot = font.width("100 %");
		int blockWidth = Math.max(font.width(progressCount), PROGRESS_BAR_MIN_WIDTH + 4 + percentSlot);
		int top = info.centerY() - (font.lineHeight + 3 + font.lineHeight) / 2;
		graphics.text(font, progressCount, info.right() - font.width(progressCount), top, INFO_NAME_COLOR, false);

		int lineY = top + font.lineHeight + 3;
		graphics.text(font, progressPercent, info.right() - font.width(progressPercent), lineY, INFO_TEXT_COLOR, false);
		int barRight = info.right() - percentSlot - 4;
		int barY = lineY + (font.lineHeight - FracturiaUiSprites.PROGRESS_HEIGHT) / 2;
		progressBar.extract(graphics, info.right() - blockWidth, barY, barRight - (info.right() - blockWidth), FracturiaUiSprites.PROGRESS_HEIGHT);
		return blockWidth;
	}

	@Override
	public void onAdvancementsUpdated() {
		List<CategoryState> updated = AdvancementCategories.compute(advancements);
		boolean structureChanged = !sameKeys(categories, updated);
		String selectedKey = selected < categories.size() ? categories.get(selected).category().key() : lastSelectedKey;
		categories = updated;
		int index = indexOf(selectedKey);
		selected = index >= 0 ? index : 0;
		refreshTree();
		if (structureChanged && !initializing && layout != null) {
			rebuildWidgets();
		}
	}

	private static boolean sameKeys(List<CategoryState> a, List<CategoryState> b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			if (!a.get(i).category().key().equals(b.get(i).category().key())) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void onAdvancementsCleared() {
		categories = List.of();
		treeModel = AdvancementTreeModel.EMPTY;
		selectedNode = null;
		hoveredNode = null;
	}

	@Override
	public void onSelectedTabChanged(AdvancementHolder tab) {
		if (tab == null) {
			return;
		}
		for (int i = 0; i < categories.size(); i++) {
			CategoryState state = categories.get(i);
			if (!state.isEmpty() && state.root().holder().id().equals(tab.id())) {
				if (selected != i) {
					selected = i;
					refreshTree();
				}
				return;
			}
		}
	}
}
