package com.norako.fracturia.dimension.sift.entity.monarch;

/** Ce que fait un Monarch, ou son Echo, en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum MonarchAction {
	NONE(0),
	/** Il tombe du ciel, s'écrase, puis se met en garde. */
	SPAWN(94),
	/** Il hurle, et des Sculkers sortent du sol. */
	SUMMON(66),
	/** Monarch Echo : son reflet s'arrache de lui. */
	ECHO(64),
	/** Le reflet, juste après s'être arraché. */
	EMERGE(44),
	/** Heel Stomp : un coup de talon, puis un tour sur lui-même. */
	HEEL_STOMP(44),
	/** Dash Strike : il fonce tout droit dans un tourbillon. */
	DASH_STRIKE(54),
	/** Hover Loop : il tournoie vers sa cible, sans toucher le sol. */
	HOVER_LOOP(64),
	/** Calamity Combo : il tranche, fonce en tournoyant, tranche encore, puis récupère. */
	CALAMITY_COMBO(112),
	STUN(60),
	DEATH(92);

	private final int ticks;

	MonarchAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}

	public boolean isAttack() {
		return this == HEEL_STOMP || this == DASH_STRIKE || this == HOVER_LOOP || this == CALAMITY_COMBO;
	}
}
