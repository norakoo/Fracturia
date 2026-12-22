package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.ui.effect.breach.BreachStyle;
import com.norako.fracturia.client.ui.effect.breach.BreachStyle.Particles;
import com.norako.fracturia.client.ui.theme.UiTheme;
import org.jspecify.annotations.Nullable;

/**
 * Effets des neuf dimensions célestes, d'après les ambiances données par Norako_ pour leurs
 * planètes. Les sons sont {@code ui.effect.<clé>.*} dans sounds.json.
 */
final class CelestialEffects {
	private CelestialEffects() {
	}

	static @Nullable DimensionEffect create(UiTheme theme) {
		return switch (theme) {
			// Arkonia : End et Overworld violets. Cristaux d'améthyste, éclats verts.
			case ARKONIA -> new StyledEffect("arkonia",
				new BreachStyle().roughness(0.16f).glow(0xA05CFF, 0.35f, 22.0f).pulse(0.3f)
					.rim(0x2A0F4A, 0x8E4DE8, 0xE2C6FF).inside(0x07020F, 0x261047)
					.particles(Particles.TWINKLE, 0.12f, 0.2f, 0x9DFF7A, 0xCDA8FF, 0x6BE04A)
					.spikes(0x7A3FD1, 0xE8D2FF, 0.05f, 14.0f, false, false),
				new EffectStyle().tint(0x10041E, 0x241040).passage(0x07020F, 0x2A1050)
					.stars(1.0f, 0xCDA8FF, 0x9D6BFF, 0x9DFF7A, 0xFFFFFF)
					.flash(0xA45CFF, 0xE8FFD8, 1.0f).burst(0x9DFF7A, 0xB47CFF, 0xE2C6FF, 0x6BE04A));
			// Birunia : l'océan. Écume, profondeurs, bulles ; éclaboussure.
			case BIRUNIA -> new StyledEffect("birunia",
				new BreachStyle().roughness(0.08f).glow(0x5CC8FF, 0.3f, 18.0f).wave(2.5f)
					.rim(0x0A3A6B, 0x3A9BE0, 0xE8FBFF).inside(0x020B1E, 0x0A3C70)
					.particles(Particles.RISE, 0.16f, 0.35f, 0xBFEFFF, 0x7FD4FF, 0xFFFFFF),
				new EffectStyle().tint(0x020A18, 0x072648).passage(0x0A4F8F, 0x01142E)
					.drift(160, -0.3f, 3, 0xBFEFFF, 0x7FD4FF, 0xFFFFFF, 0x4FB0F0)
					.flash(0x4FB8FF, 0xFFFFFF, 0.9f).fall(0.6f, 0xBFEFFF, 0xFFFFFF, 0x7FD4FF));
			// Iceolia : la glace. Fissure anguleuse, givre, flocons ; tempête de neige.
			case ICEOLIA -> new StyledEffect("iceolia",
				new BreachStyle().roughness(0.05f).glow(0xBFF4FF, 0.35f, 20.0f)
					.rim(0x3A6A8C, 0xA8E6FF, 0xFFFFFF).inside(0x0C2033, 0x3C7DA6)
					.particles(Particles.FALL, 0.14f, 0.18f, 0xFFFFFF, 0xDDF6FF)
					.spikes(0xA8E6FF, 0xFFFFFF, 0.06f, 10.0f, false, false),
				new EffectStyle().tint(0x0A1A28, 0x234A66).passage(0x9FD8F5, 0x3C7DA6)
					.drift(220, 0.4f, 2, 0xFFFFFF, 0xEAF8FF, 0xC8ECFF)
					.flash(0xDDF6FF, 0xFFFFFF, 1.0f).burst(0xFFFFFF, 0xBFF4FF, 0x8FD8FF));
			// Iridia : le feu. Flammes qui lèchent les bords, plus orange et jaune que le Nether.
			case IRIDIA -> new StyledEffect("iridia",
				new BreachStyle().roughness(0.2f).glow(0xFF9A1A, 0.45f, 26.0f).pulse(0.4f)
					.rim(0x8A1E00, 0xFF7A00, 0xFFE45C).inside(0x1E0700, 0x6B2400)
					.particles(Particles.RISE, 0.22f, 0.5f, 0xFFE45C, 0xFFB020, 0xFF6A00)
					.spikes(0xFF8A00, 0xFFF08A, 0.12f, 12.0f, true, true),
				new EffectStyle().tint(0x200800, 0x4A1A00).passage(0x2A0A00, 0xC04A00)
					.drift(200, -0.6f, 3, 0xFFE45C, 0xFFB020, 0xFF7A00, 0xFF4A00)
					.flash(0xFFA21A, 0xFFF4B0, 1.0f).fall(-0.4f, 0xFFE45C, 0xFF9A1A));
			// Luminia : la lumière. Bords éclatants, étincelles ; éclat aveuglant.
			case LUMINIA -> new StyledEffect("luminia",
				new BreachStyle().roughness(0.1f).glow(0xFFF2B0, 0.55f, 30.0f).pulse(0.25f)
					.rim(0xC9A24A, 0xFFE9A0, 0xFFFFFF).inside(0x3A2E12, 0xFFF4D0)
					.particles(Particles.TWINKLE, 0.2f, 0.3f, 0xFFFFFF, 0xFFF2B0, 0xFFD86B)
					.spikes(0xFFF2B0, 0xFFFFFF, 0.04f, 18.0f, true, false),
				new EffectStyle().tint(0x2A2210, 0x5A4A20).passage(0xFFF8E0, 0xE8C870)
					.stars(1.2f, 0xFFFFFF, 0xFFF2B0, 0xFFD86B)
					.flash(0xFFFBEA, 0xFFFFFF, 1.1f).burst(0xFFFFFF, 0xFFF2B0, 0xFFD86B));
			// Stellaria : médiévale, chevaleresque. Acier liseré d'or, bleu royal étoilé.
			case STELLARIA -> new StyledEffect("stellaria",
				new BreachStyle().roughness(0.06f).glow(0xF3D68A, 0.3f, 18.0f)
					.rim(0x2A2E3A, 0xA9B2C3, 0xE8ECF4, 0xF3D68A).inside(0x040A24, 0x15286A)
					.particles(Particles.TWINKLE, 0.14f, 0.2f, 0xFFFFFF, 0xF3D68A, 0xBFD0FF),
				new EffectStyle().tint(0x050A1E, 0x101C48).passage(0x030820, 0x18307A)
					.stars(0.8f, 0xFFFFFF, 0xF3D68A, 0xBFD0FF)
					.flash(0xF3D68A, 0xFFF8E0, 0.95f).burst(0xF3D68A, 0xFFFFFF, 0xC9A24A));
			// Velia : marais et nature. Racines, feuilles, lucioles ; feuilles qui tombent.
			case VELIA -> new StyledEffect("velia",
				new BreachStyle().roughness(0.22f).glow(0x8ACB4A, 0.25f, 16.0f)
					.rim(0x2B1D0E, 0x4E3A1C, 0x3F7A2A, 0x6BAA3A).inside(0x061008, 0x1F3A1A)
					.particles(Particles.TWINKLE, 0.12f, 0.2f, 0xE8FF6B, 0xC8F04A)
					.spikes(0x3F7A2A, 0x8ACB4A, 0.07f, 8.0f, false, false),
				new EffectStyle().tint(0x071008, 0x1A2E14).passage(0x0A1A0C, 0x2E4A1E)
					.drift(90, -0.05f, 2, 0xE8FF6B, 0xC8F04A, 0xFFF59A)
					.flash(0x8ACB4A, 0xE8FFB0, 0.85f).fall(0.25f, 0x5A9A2E, 0x8ACB4A, 0x3F7A2A, 0xB0D85A));
			// Zyphia : le sculk, bleu nuit, battement de cœur du Warden ; onde sonique.
			case ZYPHIA -> new StyledEffect("zyphia",
				new BreachStyle().roughness(0.2f).glow(0x1FA8E0, 0.3f, 18.0f).pulse(0.7f)
					.rim(0x020C1E, 0x08284A, 0x1FA8E0).inside(0x000208, 0x041A33)
					.particles(Particles.RISE, 0.08f, 0.1f, 0x7FE8FF, 0x1FA8E0),
				new EffectStyle().tint(0x00040C, 0x02122A).passage(0x000208, 0x031A36)
					.drift(70, -0.05f, 2, 0x7FE8FF, 0x1FA8E0).rings(0x1FA8E0)
					.flash(0x0A5A9A, 0x7FE8FF, 0.85f).burst(0x7FE8FF, 0x1FA8E0, 0x0A5A9A));
			// Xylogia : féérique et rose. Bords roses lumineux, pétales ; poussière scintillante.
			case XYLOGIA -> new StyledEffect("xylogia",
				new BreachStyle().roughness(0.12f).glow(0xFF8AD8, 0.4f, 24.0f).pulse(0.3f)
					.rim(0x5A1A4A, 0xE85AB8, 0xFFD6F2).inside(0x14051A, 0x4A1650)
					.particles(Particles.FALL, 0.16f, 0.15f, 0xFFB6E8, 0xFFFFFF, 0xFFD86B),
				new EffectStyle().tint(0x18061A, 0x3A1240).passage(0x2A0A30, 0x8A3A8A)
					.drift(150, 0.12f, 3, 0xFFB6E8, 0xFF8AD8, 0xFFE0F4)
					.flash(0xFF9ADF, 0xFFF0FA, 0.95f).burst(0xFFD86B, 0xFFFFFF, 0xFFB6E8, 0xE85AB8));
			default -> null;
		};
	}
}
