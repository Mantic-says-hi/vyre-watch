package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.GameObject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.util.ColorUtil;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;

public class BankOverlay extends Overlay {
	private static final Stroke STROKE = new BasicStroke(2f);
	private static final int FILL_ALPHA = 50;

	private final VyreWatchPlugin plugin;
	private Color fillFor;
	private Color fill;

	@Inject
	BankOverlay(VyreWatchPlugin plugin) {
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		if (!plugin.isInDarkmeyer()) return null;
		Settings settings = plugin.getSettings();
		if (!settings.outlineBank || !(settings.alwaysOutlineBank || plugin.isBankDue())) return null;
		Color colour = settings.sipColor;
		if (colour != fillFor) {
			fillFor = colour;
			fill = ColorUtil.colorWithAlpha(colour, FILL_ALPHA);
		}
		for (GameObject bank : plugin.getBanks()) {
			Shape hull = bank.getConvexHull();
			if (hull != null) OverlayUtil.renderPolygon(graphics, hull, colour, fill, STROKE);
		}
		return null;
	}
}
