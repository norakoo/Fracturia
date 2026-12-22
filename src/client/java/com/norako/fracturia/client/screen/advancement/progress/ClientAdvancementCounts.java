package com.norako.fracturia.client.screen.advancement.progress;

import com.norako.fracturia.network.payload.AdvancementCountsPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * Progression réelle de chaque arbre, reçue du serveur ({@link AdvancementCountsPayload}).
 *
 * <p>Si le serveur n'a pas Fracturia, rien n'est reçu : le menu compte alors lui-même les
 * avancements que Minecraft lui a montrés.
 */
public final class ClientAdvancementCounts {
	private static final Map<Identifier, AdvancementCountsPayload.RootCount> COUNTS = new HashMap<>();
	private static Runnable listener;

	private ClientAdvancementCounts() {
	}

	public static void update(AdvancementCountsPayload payload) {
		COUNTS.clear();
		for (AdvancementCountsPayload.RootCount count : payload.counts()) {
			COUNTS.put(count.root(), count);
		}
		if (listener != null) {
			listener.run();
		}
	}

	/** La progression d'un arbre envoyée par le serveur, ou {@code null} s'il n'en a pas envoyé. */
	public static AdvancementCountsPayload.RootCount get(Identifier root) {
		return COUNTS.get(root);
	}

	/** Appelé à chaque nouvelle réception (un seul écouteur : l'écran des avancements ouvert). */
	public static void setListener(Runnable newListener) {
		listener = newListener;
	}

	public static void clear() {
		COUNTS.clear();
	}
}
