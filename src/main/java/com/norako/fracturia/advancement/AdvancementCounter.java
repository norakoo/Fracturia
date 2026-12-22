package com.norako.fracturia.advancement;

import com.norako.fracturia.network.payload.AdvancementCountsPayload;
import com.norako.fracturia.network.payload.AdvancementCountsPayload.RootCount;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.server.level.ServerPlayer;

/**
 * Compte, côté serveur, la vraie progression d'un joueur dans chaque arbre d'avancements
 * (selon {@link AdvancementCountRules}) et l'envoie à son client.
 */
public final class AdvancementCounter {
	private AdvancementCounter() {
	}

	/** Envoie la progression au joueur, seulement si son client a Fracturia. */
	public static void send(ServerPlayer player, AdvancementTree tree, Map<AdvancementHolder, AdvancementProgress> progress) {
		if (!ServerPlayNetworking.canSend(player, AdvancementCountsPayload.TYPE)) {
			return;
		}
		ServerPlayNetworking.send(player, new AdvancementCountsPayload(count(tree, progress)));
	}

	public static List<RootCount> count(AdvancementTree tree, Map<AdvancementHolder, AdvancementProgress> progress) {
		List<RootCount> counts = new ArrayList<>();
		Deque<AdvancementNode> pending = new ArrayDeque<>();
		for (AdvancementNode root : tree.roots()) {
			if (root.advancement().display().isEmpty()) {
				continue;
			}
			int total = 0;
			int obtained = 0;
			pending.push(root);
			while (!pending.isEmpty()) {
				AdvancementNode node = pending.pop();
				for (AdvancementNode child : node.children()) {
					pending.push(child);
				}
				if (node == root && !AdvancementCountRules.countRoots()) {
					continue;
				}
				DisplayInfo display = node.advancement().display().orElse(null);
				if (display == null) {
					continue;
				}
				AdvancementProgress nodeProgress = progress.get(node.holder());
				boolean done = nodeProgress != null && nodeProgress.isDone();
				if (display.hidden() && !counts(done)) {
					continue;
				}
				total++;
				if (done) {
					obtained++;
				}
			}
			counts.add(new RootCount(root.holder().id(), obtained, total));
		}
		return counts;
	}

	/** Un avancement secret est-il compté ? */
	private static boolean counts(boolean done) {
		return switch (AdvancementCountRules.secretCounting()) {
			case ALWAYS -> true;
			case NEVER -> false;
			case OBTAINED_ONLY -> done;
		};
	}
}
