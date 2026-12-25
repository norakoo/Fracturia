package com.norako.fracturia.dimension.sift.entity.nester;

/** L'allure d'un Nester : elle décide de l'animation jouée quand il se déplace. */
public enum NesterGait {
	CALM,
	/** Il galope vers sa cible, gueule ouverte. */
	CHARGE,
	/** Tout près de sa cible, il claque des dents en galopant. */
	CHOMP,
	/** Entre deux attaques, il rôde autour de sa cible. */
	PROWL
}
