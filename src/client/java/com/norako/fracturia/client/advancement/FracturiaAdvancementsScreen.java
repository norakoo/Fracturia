package com.norako.fracturia.client.advancement;

import com.norako.fracturia.client.advancement.category.AdvancementCategories;
import com.norako.fracturia.client.advancement.category.CategoryState;
import com.norako.fracturia.client.advancement.tree.AdvancementTreeModel;
import com.norako.fracturia.client.advancement.tree.AdvancementTreeRenderer;
import com.norako.fracturia.client.advancement.tree.TreeNode;
import com.norako.fracturia.client.advancement.ui.CategoryTabButton;
import com.norako.fracturia.client.advancement.ui.FracturiaButton;
import com.norako.fracturia.client.advancement.ui.FracturiaUiSprites;
import com.norako.fracturia.client.advancement.ui.UiAnimation;
import com.norako.fracturia.client.advancement.ui.UiRect;
import com.norako.fracturia.client.advancement.ui.UiText;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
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

	/** Dernière catégorie ouverte, retrouvée à la prochaine ouverture du menu. */
	private static String lastSelectedKey;

	private final ClientAdvancements advancements;
	private final Screen lastScreen;
	private AdvancementsLayout layout;
	private List<CategoryState> categories = List.of();
	private int selected;
	private boolean initializing;
	private AdvancementTreeModel treeModel = AdvancementTreeModel.EMPTY;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private Object hoveredId;
	private float hoverLift;

	public FracturiaAdvancementsScreen(ClientAdvancements advancements, Screen lastScreen) {
		super(TITLE);
		this.advancements = advancements;
		this.lastScreen = lastScreen;
	}

	@Override
	protected void init() {
		initializing = true;
		layout = AdvancementsLayout.compute(width, height);
		advancements.setListener(this);

		List<UiRect> tabs = layout.tabs(categories.size());
		for (int i = 0; i < categories.size(); i++) {
			int index = i;
			addRenderableWidget(new CategoryTabButton(tabs.get(i), () -> categories.get(index), () -> selected == index, () -> select(index)));
		}
		addRenderableWidget(new FracturiaButton(layout.back(), BACK, this::onClose));

		int remembered = indexOf(lastSelectedKey);
		select(remembered >= 0 ? remembered : selected);
		initializing = false;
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

	/** Reconstruit l'arbre affiché (seulement quand les données ou la catégorie changent). */
	private void refreshTree() {
		treeModel = selected < categories.size()
			? AdvancementTreeModel.build(categories.get(selected), advancements.progress())
			: AdvancementTreeModel.EMPTY;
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
		ClientPacketListener connection = minecraft.getConnection();
		if (connection != null) {
			connection.send(ServerboundSeenAdvancementsPacket.closedScreen());
		}
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(lastScreen);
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
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		float dt = clock.tick();
		if (selected < categories.size()) {
			CategoryState state = categories.get(selected);
			extractTree(graphics, state, mouseX, mouseY, dt);
			extractInfo(graphics, state);
		}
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

	/** Zone de l'arbre : l'arbre est dessiné uniquement à l'intérieur du cadre (clipping). */
	private void extractTree(GuiGraphicsExtractor graphics, CategoryState state, int mouseX, int mouseY, float dt) {
		UiRect tree = layout.tree();
		if (treeModel.isEmpty()) {
			boolean fracturia = state.category().root().equals(AdvancementCategories.FRACTURIA_ROOT);
			graphics.centeredText(font, fracturia ? EMPTY : UNDISCOVERED, tree.centerX(), tree.centerY() - font.lineHeight / 2, EMPTY_COLOR);
			return;
		}
		UiRect clip = tree.inset(TREE_BORDER);
		TreeNode root = treeModel.nodes().getFirst();
		int originX = treeOrigin(clip.x(), clip.width(), treeModel.minX(), treeModel.width(), root.x(), false);
		int originY = treeOrigin(clip.y(), clip.height(), treeModel.minY(), treeModel.height(), root.y(), true);

		TreeNode hovered = null;
		if (clip.contains(mouseX, mouseY)) {
			for (TreeNode node : treeModel.nodes()) {
				if (node.contains(mouseX - originX, mouseY - originY)) {
					hovered = node;
				}
			}
		}
		Object id = hovered == null ? null : hovered.holder().id();
		if (id == null || !id.equals(hoveredId)) {
			hoverLift = 0.0f;
		}
		hoveredId = id;
		hoverLift = UiAnimation.approach(hoverLift, hovered == null ? 0.0f : 1.0f, HOVER_SPEED, dt);

		graphics.enableScissor(clip.x(), clip.y(), clip.right(), clip.bottom());
		AdvancementTreeRenderer.extract(graphics, font, treeModel, originX, originY, hovered, hoverLift);
		graphics.disableScissor();
	}

	/**
	 * Position de l'arbre sur un axe. S'il tient dans la zone, il est centré. Sinon, la racine est
	 * placée au début de l'axe horizontal et au milieu de l'axe vertical (la navigation à la souris
	 * arrive à l'étape suivante).
	 */
	private static int treeOrigin(int areaStart, int areaSize, int contentMin, int contentSize, int rootPos, boolean centerRoot) {
		int available = areaSize - 2 * TREE_PADDING;
		if (contentSize <= available) {
			return areaStart + TREE_PADDING + (available - contentSize) / 2 - contentMin;
		}
		if (centerRoot) {
			return areaStart + areaSize / 2 - TreeNode.SIZE / 2 - rootPos;
		}
		return areaStart + TREE_PADDING - rootPos;
	}

	/** Zone d'informations : la catégorie sélectionnée et son nombre d'avancements. */
	private void extractInfo(GuiGraphicsExtractor graphics, CategoryState state) {
		UiRect info = layout.info().inset(8);
		int iconY = info.centerY() - 8;
		graphics.item(state.category().icon(), info.x(), iconY);

		Component count = state.isEmpty()
			? Component.empty()
			: Component.translatable("gui.fracturia.advancements.count", state.obtained(), state.total());
		int countWidth = font.width(count);
		int textX = info.x() + 16 + 8;
		int textWidth = info.right() - countWidth - 12 - textX;
		boolean withDescription = !state.category().description().getString().isEmpty();
		int nameY = withDescription ? info.centerY() - font.lineHeight - 1 : info.centerY() - font.lineHeight / 2;
		graphics.text(font, UiText.ellipsize(font, state.category().name(), textWidth), textX, nameY, INFO_NAME_COLOR, true);
		if (withDescription) {
			graphics.text(font, UiText.ellipsize(font, state.category().description(), textWidth), textX, nameY + font.lineHeight + 2, INFO_TEXT_COLOR, false);
		}
		graphics.text(font, count, info.right() - countWidth, info.centerY() - font.lineHeight / 2, INFO_TEXT_COLOR, false);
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
