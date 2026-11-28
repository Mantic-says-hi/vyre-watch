package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Path2D;

public class GuideOverlay extends Overlay {
	private static final int TILE = Perspective.LOCAL_TILE_SIZE;
	//A chevron's half length and half width on the ground
	private static final double LENGTH = TILE * 0.2;
	private static final double WIDTH = TILE * 0.3;
	private static final int MAX_CHEVRONS = 40;
	private static final float FAR_ALPHA = 0.45f;
	private static final int EDGE = 26;
	private static final int LABEL_BACK = 24;
	private static final double[][] ARROW = {{10, 0}, {-7, -8}, {-3, 0}, {-7, 8}};
	private static final Color SHADOW = new Color(0, 0, 0, 150);
	private static final Stroke LINE = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke LINE_SHADOW = new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);

	private final Client client;
	private final VyreWatchPlugin plugin;
	private double[] xs = new double[MAX_CHEVRONS + 1];
	private double[] ys = new double[MAX_CHEVRONS + 1];

	@Inject
	GuideOverlay(Client client, VyreWatchPlugin plugin) {
		this.client = client;
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_LOW);
	}

	@Override
	public Dimension render(Graphics2D g) {
		int spot = plugin.getGuideSpot();
		Settings settings = plugin.getSettings();
		if (spot < 0 || !settings.showGuide) return null;
		Player local = client.getLocalPlayer();
		WorldView view = client.getTopLevelWorldView();
		if (local == null || view == null) return null;
		LocalPoint to = LocalPoint.fromWorld(view, VyreWatchPlugin.SPOTS[spot]);
		if (to == null) return null;
		int steps = route(plugin.getGuidePath(), local.getLocalLocation(), to);
		if (steps < 1) return null;
		int plane = VyreWatchPlugin.SPOTS[spot].getPlane();
		Color colour = settings.spotColor;

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		double flow = settings.stillSpots ? 0
			: Math.max(0, Math.min(1, (System.currentTimeMillis() - plugin.getLastTickMillis()) / (double) Constants.GAME_TICK_LENGTH));
		for (int i = 1; i <= steps && i <= MAX_CHEVRONS; i++) {
			double back = i - flow;
			double ahead = steps - back;
			if (ahead < 0.5) break;
			int at = steps - i;
			double stepX = xs[at + 1] - xs[at];
			double stepY = ys[at + 1] - ys[at];
			double step = Math.hypot(stepX, stepY);
			if (step == 0) continue;
			double ux = stepX / step;
			double uy = stepY / step;
			double x = xs[at] + stepX * flow;
			double y = ys[at] + stepY * flow;
			double fade = Math.min(1, Math.min(back, ahead - 0.5));
			Point tip = project(view, x + ux * LENGTH, y + uy * LENGTH, plane);
			Point left = project(view, x - ux * LENGTH - uy * WIDTH, y - uy * LENGTH + ux * WIDTH, plane);
			Point right = project(view, x - ux * LENGTH + uy * WIDTH, y - uy * LENGTH - ux * WIDTH, plane);
			if (tip == null || left == null || right == null) continue;
			Path2D chevron = new Path2D.Double();
			chevron.moveTo(left.getX(), left.getY());
			chevron.lineTo(tip.getX(), tip.getY());
			chevron.lineTo(right.getX(), right.getY());
			float alpha = (float) (fade * (FAR_ALPHA + (1 - FAR_ALPHA) * (1 - back / steps)));
			g.setStroke(LINE_SHADOW);
			g.setColor(withAlpha(SHADOW, alpha));
			g.draw(chevron);
			g.setStroke(LINE);
			g.setColor(withAlpha(colour, alpha));
			g.draw(chevron);
		}

		Rectangle screen = new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(), client.getViewportWidth(), client.getViewportHeight());
		Point target = project(view, to.getX(), to.getY(), plane);
		if (target != null && screen.contains(target.getX(), target.getY())) return null;
		screen.grow(-EDGE, -EDGE);
		Point here = null;
		Point next = null;
		for (int i = 0; i < steps; i++) {
			Point tile = project(view, xs[i], ys[i], plane);
			if (tile == null || !screen.contains(tile.getX(), tile.getY())) break;
			Point on = project(view, xs[i + 1], ys[i + 1], plane);
			if (on == null) break;
			here = tile;
			next = on;
		}
		if (here == null) return null;
		double sx = next.getX() - here.getX();
		double sy = next.getY() - here.getY();
		double reach = Double.MAX_VALUE;
		if (sx != 0) reach = Math.min(reach, ((sx > 0 ? screen.getMaxX() : screen.getMinX()) - here.getX()) / sx);
		if (sy != 0) reach = Math.min(reach, ((sy > 0 ? screen.getMaxY() : screen.getMinY()) - here.getY()) / sy);
		if (reach == Double.MAX_VALUE) return null;
		double px = here.getX() + sx * reach;
		double py = here.getY() + sy * reach;
		double pixels = Math.hypot(sx, sy);
		double cos = sx / pixels;
		double sin = sy / pixels;

		Path2D arrow = new Path2D.Double();
		for (int i = 0; i < ARROW.length; i++) {
			double ax = px + ARROW[i][0] * cos - ARROW[i][1] * sin;
			double ay = py + ARROW[i][0] * sin + ARROW[i][1] * cos;
			if (i == 0) arrow.moveTo(ax, ay);
			else arrow.lineTo(ax, ay);
		}
		arrow.closePath();
		g.setStroke(LINE_SHADOW);
		g.setColor(SHADOW);
		g.draw(arrow);
		g.setColor(colour);
		g.fill(arrow);

		String tiles = String.valueOf(steps);
		g.setFont(FontManager.getRunescapeBoldFont());
		FontMetrics metrics = g.getFontMetrics();
		int tx = (int) Math.round(px - cos * LABEL_BACK - metrics.stringWidth(tiles) / 2.0);
		int ty = (int) Math.round(py - sin * LABEL_BACK + metrics.getAscent() / 2.0);
		g.setColor(Color.BLACK);
		g.drawString(tiles, tx + 1, ty + 1);
		g.setColor(colour);
		g.drawString(tiles, tx, ty);
		return null;
	}

	private int route(int[] path, LocalPoint from, LocalPoint to) {
		int steps;
		if (path != null) {
			steps = path.length - 1;
		} else if (from != null) {
			steps = (int) Math.round(Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getY() - from.getY())) / (double) TILE);
		} else {
			return 0;
		}
		if (steps < 1) return 0;
		if (xs.length <= steps) {
			xs = new double[steps + 1];
			ys = new double[steps + 1];
		}
		for (int i = 0; i <= steps; i++) {
			if (path != null) {
				xs[i] = SpotPath.x(path[i]) * TILE + TILE / 2.0;
				ys[i] = SpotPath.y(path[i]) * TILE + TILE / 2.0;
			} else {
				xs[i] = from.getX() + (to.getX() - from.getX()) * i / (double) steps;
				ys[i] = from.getY() + (to.getY() - from.getY()) * i / (double) steps;
			}
		}
		return steps;
	}

	private Point project(WorldView view, double x, double y, int plane) {
		return Perspective.localToCanvas(client, new LocalPoint((int) Math.round(x), (int) Math.round(y), view.getId()), plane);
	}

	private static Color withAlpha(Color c, float alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(c.getAlpha() * Math.max(0, Math.min(1, alpha))));
	}

	public static class Minimap extends Overlay {
		private static final double RIM = 16 * TILE;

		private final Client client;
		private final VyreWatchPlugin plugin;

		@Inject
		Minimap(Client client, VyreWatchPlugin plugin) {
			this.client = client;
			this.plugin = plugin;
			setPosition(OverlayPosition.DYNAMIC);
			setLayer(OverlayLayer.ABOVE_WIDGETS);
		}

		@Override
		public Dimension render(Graphics2D g) {
			int spot = plugin.getGuideSpot();
			Settings settings = plugin.getSettings();
			if (spot < 0 || !settings.showGuide) return null;
			Player local = client.getLocalPlayer();
			WorldView view = client.getTopLevelWorldView();
			if (local == null || view == null) return null;
			LocalPoint from = local.getLocalLocation();
			LocalPoint to = LocalPoint.fromWorld(view, VyreWatchPlugin.SPOTS[spot]);
			if (from == null || to == null) return null;
			double dx = to.getX() - from.getX();
			double dy = to.getY() - from.getY();
			double pull = Math.min(1, RIM / Math.max(1, Math.hypot(dx, dy)));
			Point dot = Perspective.localToMinimap(client,
				new LocalPoint((int) Math.round(from.getX() + dx * pull), (int) Math.round(from.getY() + dy * pull), view.getId()));
			if (dot != null) OverlayUtil.renderMinimapLocation(g, dot, settings.spotColor);
			return null;
		}
	}
}
