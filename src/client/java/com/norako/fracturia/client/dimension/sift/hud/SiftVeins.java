package com.norako.fracturia.client.dimension.sift.hud;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.block.SiftMembraneBlock;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PortalProcessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Traversée de la membrane du Sift : des veines de Sculk envahissent l'écran depuis ses bords,
 * puis le Sculk le recouvre. De l'autre côté, il se retire.
 */
public final class SiftVeins {
	private static final float GROWTH = 1.0f / SiftMembraneBlock.CROSSING_TICKS;
	private static final float RETREAT = 1.0f / 40.0f;
	/** Si le voyage commence avant que l'écran soit couvert, le Sculk finit vite de l'envahir. */
	private static final float LOADING_GROWTH = 0.1f;
	private static final int HEARTBEAT_INTERVAL = 20;

	private static final int TILE = 32;
	/** Part de la traversée pendant laquelle le Sculk avance des bords vers le centre. */
	private static final float SPREAD = 0.6f;
	private static final float JITTER = 0.12f;
	/** Retard du Sculk plein sur les veines. */
	private static final float SCULK_DELAY = 0.16f;
	private static final float VEINS_FADE = 0.05f;
	private static final float SCULK_FADE = 0.12f;

	private static float intensity;
	private static float previousIntensity;
	private static int ticksInside;

	private SiftVeins() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SiftVeins::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Fracturia.id("sift_veins"),
			(graphics, deltaTracker) -> extract(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
	}

	/** Vrai pendant la traversée : l'écran de chargement garde alors le Sculk comme décor. */
	public static boolean isCrossing() {
		return intensity > 0.0f;
	}

	/** Oublie tout (déconnexion). */
	public static void clear() {
		intensity = 0.0f;
		previousIntensity = 0.0f;
		ticksInside = 0;
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.isPaused()) {
			return;
		}
		previousIntensity = intensity;
		if (minecraft.gui.screen() instanceof LevelLoadingScreen) {
			if (isCrossing()) {
				intensity = Math.min(intensity + LOADING_GROWTH, 1.0f);
			}
		} else if (minecraft.player != null && isInMembrane(minecraft.player)) {
			if (ticksInside++ % HEARTBEAT_INTERVAL == 0) {
				minecraft.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.WARDEN_HEARTBEAT, 0.8f + 0.4f * intensity, 1.0f));
			}
			intensity = Math.min(intensity + GROWTH, 1.0f);
		} else {
			ticksInside = 0;
			intensity = Math.max(intensity - RETREAT, 0.0f);
		}
	}

	/** Faux aussi juste après l'arrivée : le jeu ignore le portail tant que le joueur n'en est pas sorti. */
	private static boolean isInMembrane(LocalPlayer player) {
		PortalProcessor portal = player.portalProcess;
		if (portal == null || !portal.isSamePortal(FracturiaBlocks.SIFT_MEMBRANE) || !portal.isInsidePortalThisTick()) {
			return false;
		}
		portal.setAsInsidePortalThisTick(false);
		return true;
	}

	public static void extract(GuiGraphicsExtractor graphics, float partialTick) {
		float shown = Mth.lerp(partialTick, previousIntensity, intensity);
		if (shown <= 0.0f) {
			return;
		}
		TextureAtlasSprite veins = sprite(Blocks.SCULK_VEIN);
		TextureAtlasSprite sculk = sprite(Blocks.SCULK);
		int columns = Mth.positiveCeilDiv(graphics.guiWidth(), TILE);
		int rows = Mth.positiveCeilDiv(graphics.guiHeight(), TILE);
		// Les carreaux débordent autant de chaque côté, pour que les bords restent symétriques.
		int left = (graphics.guiWidth() - columns * TILE) / 2;
		int top = (graphics.guiHeight() - rows * TILE) / 2;
		for (int column = 0; column < columns; column++) {
			for (int row = 0; row < rows; row++) {
				long seed = Mth.getSeed(column, row, 0) >> 16;
				float start = SPREAD * centerCloseness(column, columns, row, rows) + JITTER * Math.floorMod(seed, 16) / 15.0f;
				int turns = (int) Math.floorMod(seed >> 4, 4L);
				int x = left + column * TILE;
				int y = top + row * TILE;
				extractTile(graphics, veins, x, y, turns, (shown - start) / VEINS_FADE);
				extractTile(graphics, sculk, x, y, turns, (shown - start - SCULK_DELAY) / SCULK_FADE);
			}
		}
	}

	/** 0 au bord de l'écran, 1 au centre. */
	private static float centerCloseness(int column, int columns, int row, int rows) {
		float fromSides = Math.min(column, columns - 1 - column) / Math.max(1.0f, (columns - 1) / 2.0f);
		float fromEnds = Math.min(row, rows - 1 - row) / Math.max(1.0f, (rows - 1) / 2.0f);
		return Math.min(fromSides, fromEnds);
	}

	private static void extractTile(GuiGraphicsExtractor graphics, TextureAtlasSprite sprite, int x, int y, int turns, float alpha) {
		if (alpha <= 0.0f) {
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().rotateAbout(turns * Mth.HALF_PI, x + TILE / 2.0f, y + TILE / 2.0f);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, TILE, TILE, ARGB.white(Math.min(alpha, 1.0f)));
		graphics.pose().popMatrix();
	}

	private static TextureAtlasSprite sprite(Block block) {
		return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(block.defaultBlockState()).sprite();
	}
}
