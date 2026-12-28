package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.advancement.FracturiaAdvancementsScreen;
import com.norako.fracturia.client.screen.death.FracturiaDeathScreen;
import com.norako.fracturia.client.screen.options.FracturiaOptionsScreen;
import com.norako.fracturia.client.screen.options.OptionsCategory;
import com.norako.fracturia.client.screen.options.OptionsFrame;
import com.norako.fracturia.client.screen.pause.FracturiaPauseScreen;
import com.norako.fracturia.client.screen.title.FracturiaTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Remplace des écrans de Minecraft par ceux de Fracturia, quelle que soit la façon de les ouvrir :
 * le menu des avancements (touche, menu pause...), le menu principal (hors version démo) et le
 * menu pause (sauf F3 + Échap, qui met en pause sans afficher de menu), le menu Options et
 * l'écran de mort.
 * Gère aussi la navigation entre les catégories du menu Options ({@link OptionsFrame#redirect}).
 */
@Mixin(Gui.class)
public abstract class GuiSetScreenMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen fracturia$replaceAdvancementsScreen(Screen screen) {
		Screen redirected = OptionsFrame.redirect(((Gui) (Object) this).screen(), screen);
		if (redirected != null) {
			screen = redirected;
		}
		if (screen != null && screen.getClass() == OptionsScreen.class) {
			return new FracturiaOptionsScreen(((OptionsScreen) screen).getLastScreen(), Minecraft.getInstance().options, OptionsCategory.GENERAL);
		}
		if (screen != null && screen.getClass() == AdvancementsScreen.class) {
			AdvancementsScreenAccessor vanilla = (AdvancementsScreenAccessor) screen;
			return new FracturiaAdvancementsScreen(vanilla.fracturia$getAdvancements(), vanilla.fracturia$getLastScreen());
		}
		if (screen != null && screen.getClass() == TitleScreen.class && !Minecraft.getInstance().isDemo()) {
			// Fondu depuis le noir seulement au lancement du jeu (aucun écran avant).
			return new FracturiaTitleScreen(((Gui) (Object) this).screen() == null);
		}
		if (screen == null && Minecraft.getInstance().level == null && !Minecraft.getInstance().isDemo()) {
			// Minecraft crée lui-même le menu principal quand on ferme un écran hors d'un monde (création du premier monde annulée...).
			return new FracturiaTitleScreen(false);
		}
		if (screen instanceof PauseScreen pause && screen.getClass() == PauseScreen.class && pause.showsPauseMenu()) {
			return new FracturiaPauseScreen();
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (screen == null && minecraft.level != null && minecraft.player != null && minecraft.player.isDeadOrDying()
			&& minecraft.player.shouldShowDeathScreen()) {
			// Minecraft crée lui-même l'écran de mort quand on ferme un écran en étant mort (monde rechargé...).
			return new FracturiaDeathScreen(null, minecraft.level.getLevelData().isHardcore(), minecraft.player);
		}
		if (screen != null && screen.getClass() == DeathScreen.class) {
			DeathScreenAccessor vanilla = (DeathScreenAccessor) screen;
			return new FracturiaDeathScreen(vanilla.fracturia$getCauseOfDeath(), vanilla.fracturia$isHardcore(), vanilla.fracturia$getPlayer());
		}
		return screen;
	}
}
