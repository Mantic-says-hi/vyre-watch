package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

import java.awt.Dimension;
import java.awt.Graphics2D;

public class PlayerOutlineOverlay extends Overlay {
	private final Client client;
	private final VyreWatchPlugin plugin;
	private final ModelOutlineRenderer outlineRenderer;

	@Inject
	PlayerOutlineOverlay(Client client, VyreWatchPlugin plugin, ModelOutlineRenderer outlineRenderer) {
		this.client = client;
		this.plugin = plugin;
		this.outlineRenderer = outlineRenderer;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		if (!plugin.isInDarkmeyer()) return null;
		Settings settings = plugin.getSettings();
		if (!settings.outlinePlayers) return null;
		Player local = client.getLocalPlayer();
		for (Player player : client.getTopLevelWorldView().players()) {
			if (player == null || player == local) continue;
			outlineRenderer.drawOutline(player, settings.playerOutlineWidth, settings.playerOutlineColor, 0);
		}
		return null;
	}
}
