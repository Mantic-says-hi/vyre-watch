package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;

public class ShardOverlay extends Overlay {
	private static final Stroke OUTLINE = new BasicStroke(1.5f);
	//Fill alpha at the brightest point of the pulse
	private static final int FILL_ALPHA = 50;

	private final Client client;
	private final VyreWatchPlugin plugin;

	@Inject
	ShardOverlay(Client client, VyreWatchPlugin plugin) {
		this.client = client;
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		if (!plugin.isInDarkmeyer()) return null;
		LocalPoint[] tiles = plugin.getShardTiles();
		LocalPoint[] loot = plugin.getLootTiles();
		if (tiles.length == 0 && loot.length == 0) return null;
		Settings settings = plugin.getSettings();
		int alpha = ShardPulse.alpha(System.currentTimeMillis());
		for (LocalPoint tile : loot) {
			if (tile == null || has(tiles, tile)) continue;
			Polygon poly = Perspective.getCanvasTilePoly(client, tile);
			if (poly != null) paintTile(graphics, poly, settings.lootColor, alpha);
		}
		Color colour = settings.shardColor;
		for (LocalPoint tile : tiles) {
			if (tile == null) continue;
			Polygon poly = Perspective.getCanvasTilePoly(client, tile);
			if (poly != null) paintTile(graphics, poly, colour, alpha);
		}
		return null;
	}

	private static boolean has(LocalPoint[] tiles, LocalPoint tile) {
		for (LocalPoint other : tiles) {
			if (tile.equals(other)) return true;
		}
		return false;
	}

	//One tile's polygon, outlined and lightly filled at the pulse's alpha
	static void paintTile(Graphics2D g, Shape tile, Color colour, int alpha) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), alpha * FILL_ALPHA / 255));
		g.fill(tile);
		g.setStroke(OUTLINE);
		g.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), alpha));
		g.draw(tile);
	}
}
