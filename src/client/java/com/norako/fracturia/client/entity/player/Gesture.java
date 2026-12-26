package com.norako.fracturia.client.entity.player;

/** Un geste : la pose du corps à chaque instant, en secondes. */
@FunctionalInterface
interface Gesture {
	GesturePose at(double time);
}
