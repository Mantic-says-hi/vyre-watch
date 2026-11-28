package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.GameObject;
import net.runelite.api.Point;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;

public class AltarOverlay extends Overlay {
	static final Color BADGE_FILL = new Color(18, 18, 20, 200);
	private static final Color BADGE_BORDER = new Color(255, 255, 255, 70);
	private static final Color TEXT = new Color(235, 235, 235);
	private static final Stroke THIN = new BasicStroke(1f);
	private static final Stroke THICK = new BasicStroke(2f);
	private static final int TEXT_HEIGHT = 240;
	private static final int PAD_X = 10;
	private static final int PAD_Y = 5;
	private static final int ARC = 14;

	private final VyreWatchPlugin plugin;
	private final Font font;
	private long lastSeconds = Long.MIN_VALUE;
	private int lastPoints = -1;
	private boolean lastLow;
	private boolean lastRegen;
	private String lastText = "";

	@Inject
	AltarOverlay(VyreWatchPlugin plugin) {
		this.plugin = plugin;
		this.font = FontManager.getRunescapeBoldFont().deriveFont(22f);
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		Settings settings = plugin.getSettings();
		if (!settings.showPrayerTimer || !plugin.isInDarkmeyer()) return null;
		GameObject altar = plugin.getAltar();
		if (altar == null) return null;

		boolean regen = plugin.isRegenSipDue();
		boolean low = plugin.isPrayerLow() || regen;
		Color accent = settings.altarColor;
		String text = text(plugin.getPrayerSecondsLeft(), plugin.getPrayerPoints(), low, regen);

		if (low && !regen) {
			Shape hull = altar.getConvexHull();
			if (hull != null) OverlayUtil.renderPolygon(graphics, hull, accent, settings.prayerHullFill, THICK);
		}

		graphics.setFont(font);
		Point anchor = altar.getCanvasTextLocation(graphics, text, TEXT_HEIGHT);
		if (anchor == null) return null;

		FontMetrics metrics = graphics.getFontMetrics();
		int textWidth = metrics.stringWidth(text);
		int boxX = anchor.getX() - PAD_X;
		int boxY = anchor.getY() - metrics.getAscent() - PAD_Y;
		int boxW = textWidth + PAD_X * 2;
		int boxH = metrics.getAscent() + metrics.getDescent() + PAD_Y * 2;
		RoundRectangle2D badge = new RoundRectangle2D.Float(boxX, boxY, boxW, boxH, ARC, ARC);

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(low ? settings.prayerBadgeFill : BADGE_FILL);
		graphics.fill(badge);
		graphics.setStroke(low ? THICK : THIN);
		graphics.setColor(low ? accent : BADGE_BORDER);
		graphics.draw(badge);

		graphics.setColor(Color.BLACK);
		graphics.drawString(text, anchor.getX() + 1, anchor.getY() + 1);
		graphics.setColor(low ? accent : TEXT);
		graphics.drawString(text, anchor.getX(), anchor.getY());
		return null;
	}

	private String text(double seconds, int points, boolean low, boolean regen) {
		long s = seconds >= 0 ? (long) Math.ceil(seconds) : -1;
		if (s != lastSeconds || points != lastPoints || low != lastLow || regen != lastRegen) {
			lastSeconds = s;
			lastPoints = points;
			lastLow = low;
			lastRegen = regen;
			String time = s >= 0 ? formatSeconds(seconds) : points + " pts";
			lastText = !low ? time : regen ? "Sip regen " + time : "Pray " + time;
		}
		return lastText;
	}

	static String formatSeconds(double seconds) {
		long s = (long) Math.ceil(seconds);
		return String.format("%d:%02d", s / 60, s % 60);
	}
}
