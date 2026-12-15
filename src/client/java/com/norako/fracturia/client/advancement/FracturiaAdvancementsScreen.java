package com.norako.fracturia.client.advancement;

import com.norako.fracturia.client.advancement.ui.FracturiaButton;
import com.norako.fracturia.client.advancement.ui.FracturiaUiSprites;
import com.norako.fracturia.client.advancement.ui.UiRect;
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

	private static final int BACKGROUND_TOP = 0xFF110E22;
	private static final int BACKGROUND_BOTTOM = 0xFF06050C;
	private static final int TITLE_COLOR = 0xFFF1EDFF;
	private static final int SUBTITLE_COLOR = 0xFF9C94BC;
	private static final int SEPARATOR_COLOR = 0x66B28CFF;

	private final ClientAdvancements advancements;
	private final Screen lastScreen;
	private AdvancementsLayout layout;

	public FracturiaAdvancementsScreen(ClientAdvancements advancements, Screen lastScreen) {
		super(TITLE);
		this.advancements = advancements;
		this.lastScreen = lastScreen;
	}

	@Override
	protected void init() {
		layout = AdvancementsLayout.compute(width, height);
		addRenderableWidget(new FracturiaButton(layout.back(), BACK, this::onClose));
		advancements.setListener(this);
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
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		extractHeader(graphics);
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.PANEL, layout.sidebar());
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.PANEL, layout.tree());
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.PANEL, layout.info());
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

	@Override
	public void onAdvancementsUpdated() {
		// Branché aux catégories et à l'arbre dans les étapes suivantes.
	}

	@Override
	public void onAdvancementsCleared() {
	}

	@Override
	public void onSelectedTabChanged(AdvancementHolder tab) {
	}
}
