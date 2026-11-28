package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;

public class SpecOrbOverlay extends Overlay {
	private static final int ORB_OFFSET_X = 27;
	private static final double ORB_DIAMETER = 26;
	private static final float RIM_WIDTH = 1.5f;
	private static final Stroke RIM_STROKE = new BasicStroke(RIM_WIDTH);
	private static final float[] GLOW_STOPS = {0f, 0.55f, 1f};
	private static final long PULSE_MS = 1400;

	private final Client client;
	private final VyreWatchPlugin plugin;

	@Inject
	SpecOrbOverlay(Client client, VyreWatchPlugin plugin) {
		this.client = client;
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		Settings settings = plugin.getSettings();
		if (!settings.highlightSpecOrb || !plugin.isInDarkmeyer() || !plugin.isSpecReady()) return null;
		Widget orb = client.getWidget(InterfaceID.Orbs.ORB_SPECENERGY);
		if (orb == null || orb.isHidden()) return null;
		Rectangle bounds = orb.getBounds();
		if (bounds == null || bounds.isEmpty()) return null;

		double radius = ORB_DIAMETER / 2;
		double cx = bounds.x + ORB_OFFSET_X + radius;
		double cy = bounds.y + bounds.height / 2.0;

		//0..1..0 over each pulse so the glow breathes instead of blinking
		double phase = (System.currentTimeMillis() % PULSE_MS) / (double) PULSE_MS;
		float pulse = (float) (0.5 - 0.5 * Math.cos(phase * 2 * Math.PI));
		Color colour = settings.specColor;

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

		Paint previous = graphics.getPaint();
		graphics.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) radius, GLOW_STOPS,
			new Color[]{withAlpha(colour, 0), withAlpha(colour, 40 + 40 * pulse), withAlpha(colour, 120 + 90 * pulse)}));
		graphics.fill(new Ellipse2D.Double(cx - radius, cy - radius, ORB_DIAMETER, ORB_DIAMETER));
		graphics.setPaint(previous);

		//Inset by half the stroke so the rim stays inside the orb's frame
		double rim = radius - RIM_WIDTH / 2;
		graphics.setStroke(RIM_STROKE);
		graphics.setColor(withAlpha(colour, 170 + 85 * pulse));
		graphics.draw(new Ellipse2D.Double(cx - rim, cy - rim, rim * 2, rim * 2));
		return null;
	}

	private static Color withAlpha(Color c, float alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.min(255, Math.round(alpha)));
	}
}
