package com.norako.fracturia.client.hud.bossbar;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.harmonizer.HarmonizerBossBar;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrowerBossBar;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchBossBar;
import com.norako.fracturia.dimension.sift.entity.warden.WardenBossBar;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * Catalogue côté client des styles de barre de boss HD, par identifiant de style.
 * Chaque boss qui a sa propre barre y déclare la sienne.
 */
public final class HdBossBarStyles {
	private static final Map<Identifier, HdBossBarStyle> STYLES = new HashMap<>();

	private HdBossBarStyles() {
	}

	public static void register(Identifier id, HdBossBarStyle style) {
		STYLES.put(id, style);
	}

	public static HdBossBarStyle get(Identifier id) {
		return id == null ? null : STYLES.get(id);
	}

	/** Styles fournis par Fracturia. */
	public static void registerDefaults() {
		Identifier testBoss = Fracturia.id("test_boss");
		register(testBoss, HdBossBarStyle.builder(testBoss, 2167, 298, 164, 2003).build());
		register(WardenBossBar.STYLE, HdBossBarStyle.builder(WardenBossBar.STYLE, 206, 23, 12, 194)
			.title(WardenBossBar.NAME, 112, 13, 112)
			.back()
			.nameColor(0x9FF4EE)
			// Vie perdue : la même sève, éteinte.
			.trailColor(0xD0586C74)
			// Le rythme de son cœur au repos.
			.pulsePeriod(2.0f)
			.build());
		register(HarmonizerBossBar.STYLE, HdBossBarStyle.builder(HarmonizerBossBar.STYLE, 206, 28, 12, 194)
			.title(HarmonizerBossBar.NAME, 132, 13, 132)
			.back()
			.nameColor(0xE59CFF)
			.trailColor(0xD07A5C8C)
			.build());
		// La jauge est sa nageoire, au-dessus de la tête : elle se vide quand on abîme son épine.
		register(HumblerBurrowerBossBar.STYLE, HdBossBarStyle.builder(HumblerBurrowerBossBar.STYLE, 206, 40, 12, 194)
			.title(HumblerBurrowerBossBar.NAME, 136, 13, 136)
			.back()
			.gauge(0, 17)
			.nameColor(0xFFCB80)
			.trailColor(0xD0806058)
			.build());
		register(HumblerImago.BAR_STYLE, HdBossBarStyle.builder(HumblerImago.BAR_STYLE, 206, 40, 12, 194)
			.title(HumblerImago.NAME, 120, 13, 120)
			.back()
			.nameColor(0xFFB45A)
			.trailColor(0xD0806058)
			.build());
		HdBossBarStyle monarch = HdBossBarStyle.builder(MonarchBossBar.MONARCH.style(), 206, 34, 12, 194)
			.title(MonarchBossBar.MONARCH.name(), 104, 13, 104)
			.back()
			.nameColor(0x96F0CD)
			.trailColor(0xD0586C74)
			.build();
		register(MonarchBossBar.MONARCH.style(), monarch);
		// Son reflet a une barre plus petite, juste à côté de la sienne
		register(MonarchBossBar.ECHO.style(), HdBossBarStyle.builder(MonarchBossBar.ECHO.style(), 122, 29, 10, 112)
			.title(MonarchBossBar.ECHO.name(), 60, 13, 60)
			.back()
			.displayWidth(102)
			.nameColor(0x54E2D6)
			.trailColor(0xD0586C74)
			.beside(monarch)
			.build());
	}
}
