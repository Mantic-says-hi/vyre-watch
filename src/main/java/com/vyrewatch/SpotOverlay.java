package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Path2D;

public class SpotOverlay extends Overlay {
	//Half a tile in local units
	private static final int HALF = Perspective.LOCAL_HALF_TILE_SIZE;
	private static final double QUARTER_TURN = Math.PI / 2;
	private static final double EIGHTH_TURN = Math.PI / 4;
	static final double REACH = 0.78;
	private static final double CLEAR_PX = 5;
	private static final double MIN_DIAMOND_REACH = 0.45;

	static final int CYCLE_TICKS = 3;
	static final double COLLAPSE_END = 0.78;
	static final double TURN_START = 0.27;
	private static final double TURN_LATEST = 0.8;
	static final double DOT_SCALE = 0.1;
	//How far the diamond's points reach at that size
	private static final double DOT_REACH = DOT_SCALE * Math.sqrt(2);
	private static final double ROUND_DOUBLINGS = 14;
	private static final double ROUND_RANGE = Math.pow(2, ROUND_DOUBLINGS) - 1;
	//How long the dot holds before shrinking away
	private static final double DOT_HOLD = 0.05;
	//Points along each rounded corner
	private static final int ARC_POINTS = 6;
	//Afterimages behind the closing square, as fractions of a cycle
	private static final double[] TRAIL_LAG = {0.04, 0.08};
	private static final float[] TRAIL_ALPHA = {0.35f, 0.14f};

	//Stepping onto a spot locks it in over one tick
	static final int LOCK_TICKS = 1;
	private static final double MAX_INTO_TICK = 0.999;
	private static final double LOCKED_DOT_RADIUS = 5;
	private static final int CIRCLE_POINTS = 16;

	private static final Color SHADOW = new Color(0, 0, 0, 110);
	private static final Stroke FRAME = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke FRAME_SHADOW = new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke IDLE = new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke IDLE_SHADOW = new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke MOVER = new BasicStroke(2.25f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke MOVER_SHADOW = new BasicStroke(4.25f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke MOVER_BENT = new BasicStroke(2.25f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke MOVER_BENT_SHADOW = new BasicStroke(4.25f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final double SHARP_BELOW = 0.05;
	private static final Stroke DIAMOND = new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);
	private static final Stroke DIAMOND_SHADOW = new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER);

	interface Projector {
		Point project(double dx, double dy);
	}

	private final Client client;
	private final VyreWatchPlugin plugin;

	private double animStart;
	private double animEnd = Double.NEGATIVE_INFINITY;
	private int lockedSpot = -1;
	private double lockedAt = Double.NEGATIVE_INFINITY;

	@Inject
	SpotOverlay(Client client, VyreWatchPlugin plugin) {
		this.client = client;
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_LOW);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		Settings settings = plugin.getSettings();
		if (!settings.showSpots || !plugin.isInDarkmeyer()) return null;
		WorldView view = client.getTopLevelWorldView();
		if (view == null) return null;

		double now = tickTime();
		int standing = plugin.getStandingSpot();
		if (standing != lockedSpot) {
			lockedSpot = standing;
			lockedAt = Math.floor(now);
		} else if (now < lockedAt) {
			lockedAt = Math.floor(now) - LOCK_TICKS;
		}
		//With animations off the spots are only ever their outline, or locked
		double t = settings.stillSpots ? -1 : cycleTime(standing < 0 && plugin.isInCombat(), standing >= 0, now);
		double lock = settings.stillSpots ? 1 : Math.min(1, (now - lockedAt) / LOCK_TICKS);

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		for (int i = 0; i < VyreWatchPlugin.SPOTS.length; i++) {
			LocalPoint centre = LocalPoint.fromWorld(view, VyreWatchPlugin.SPOTS[i]);
			if (centre == null) continue;
			int plane = VyreWatchPlugin.SPOTS[i].getPlane();
			int x = centre.getX();
			int y = centre.getY();
			int id = view.getId();
			Projector projector = (dx, dy) ->
				Perspective.localToCanvas(client, new LocalPoint((int) Math.round(x + dx), (int) Math.round(y + dy), id), plane);
			if (i == standing) {
				paintLocked(graphics, projector, settings.onSpotColor, lock);
			} else {
				//The other spot steps back while you stand on one
				paintSpot(graphics, projector, settings.spotColor, standing >= 0 ? -1 : t, standing >= 0);
			}
		}
		return null;
	}

	private double tickTime() {
		double into = (System.currentTimeMillis() - plugin.getLastTickMillis()) / (double) Constants.GAME_TICK_LENGTH;
		return client.getTickCount() + Math.max(0, Math.min(MAX_INTO_TICK, into));
	}

	private double cycleTime(boolean wanted, boolean onSpot, double now) {
		//The tick count can start over after a hop
		if (onSpot || now < animStart) animEnd = Double.NEGATIVE_INFINITY;
		if (onSpot) {
			return -1;
		} else if (wanted && animEnd != Double.POSITIVE_INFINITY) {
			if (now >= animEnd) animStart = Math.floor(now);
			animEnd = Double.POSITIVE_INFINITY;
		} else if (!wanted && animEnd == Double.POSITIVE_INFINITY) {
			animEnd = animStart + (Math.floor((now - animStart) / CYCLE_TICKS) + 1) * CYCLE_TICKS;
		}
		if (now >= animEnd) return -1;
		return ((now - animStart) % CYCLE_TICKS) / CYCLE_TICKS;
	}

	static void paintSpot(Graphics2D g, Projector p, Color colour, double t, boolean dimmed) {
		Path2D frame = square(p, 0, 1);
		if (frame == null) return;
		boolean active = t >= 0;
		double turnStart = active ? turnStartFor(clearReach(p)) : TURN_START;
		float strength = dimmed ? 0.4f : active ? 1f : 0.75f;
		g.setColor(withAlpha(colour, (active ? 34 : 20) * strength));
		g.fill(frame);
		stroke(g, frame, active ? FRAME_SHADOW : IDLE_SHADOW, active ? FRAME : IDLE, colour, strength);
		if (!active) return;

		//Afterimages first so the square itself sits on top
		for (int i = 0; i < TRAIL_LAG.length; i++) {
			double lagged = t - TRAIL_LAG[i];
			if (lagged >= COLLAPSE_END || angleAt(lagged, turnStart) <= 0) continue;
			double bend = roundAt(lagged);
			Path2D ghost = roundedSquare(p, angleAt(lagged, turnStart), scaleAt(lagged, turnStart), bend);
			if (ghost != null) stroke(g, ghost, null, bend < SHARP_BELOW ? MOVER : MOVER_BENT, colour, TRAIL_ALPHA[i]);
		}

		Path2D mover;
		double fill;
		double round = 1;
		float alpha = 1f;
		if (t < COLLAPSE_END) {
			double scale = scaleAt(t, turnStart);
			round = roundAt(t);
			mover = roundedSquare(p, angleAt(t, turnStart), scale, round);
			double gather = 20 + 70 * (1 - scale);
			fill = gather + (255 - gather) * round;
		} else {
			double dot = dotAt(t);
			mover = dot > 0 ? roundedSquare(p, EIGHTH_TURN, dot, 1) : null;
			fill = 255;
			alpha = dotAlpha(t);
		}
		if (mover != null) {
			boolean sharp = round < SHARP_BELOW;
			g.setStroke(sharp ? MOVER_SHADOW : MOVER_BENT_SHADOW);
			g.setColor(withAlpha(SHADOW, SHADOW.getAlpha() * alpha));
			g.draw(mover);
			g.setColor(withAlpha(colour, fill * alpha));
			g.fill(mover);
			stroke(g, mover, null, sharp ? MOVER : MOVER_BENT, colour, alpha);
		}
	}

	static void paintLocked(Graphics2D g, Projector p, Color colour, double lock) {
		Path2D frame = square(p, 0, 1);
		if (frame == null) return;
		double settle = easeOutCubic(lock);
		g.setColor(withAlpha(colour, 44 + 60 * (1 - settle)));
		g.fill(frame);
		stroke(g, frame, FRAME_SHADOW, FRAME, colour, 1f);

		//Pulled in further when zoomed out, so it never runs into the outline
		double reach = Math.min(REACH, clearReach(p));
		if (reach >= MIN_DIAMOND_REACH) {
			Path2D diamond = square(p, QUARTER_TURN - EIGHTH_TURN * settle, reach * Math.sqrt(0.5) * settle);
			if (diamond != null) stroke(g, diamond, DIAMOND_SHADOW, DIAMOND, colour, 0.9f);
		}
		Path2D dot = circle(p, LOCKED_DOT_RADIUS * settle);
		if (dot != null) {
			g.setColor(colour);
			g.fill(dot);
		}
	}

	static double angleAt(double t) {
		return angleAt(t, TURN_START);
	}

	static double angleAt(double t, double turnStart) {
		double turn = (closing(t) - turnStart) / (1 - turnStart);
		return turn <= 0 ? 0 : EIGHTH_TURN * easeInOutSine(turn);
	}

	static double turnStartFor(double clear) {
		double eased = (1 - clear) / (1 - DOT_REACH);
		if (eased <= 0) return TURN_START;
		double start = Math.acos(1 - 2 * Math.min(1, eased)) / Math.PI;
		return Math.min(TURN_LATEST, Math.max(TURN_START, start));
	}

	static double reachAt(double t) {
		return 1 - (1 - DOT_REACH) * easeInOutSine(closing(t));
	}

	static double scaleAt(double t) {
		return scaleAt(t, TURN_START);
	}

	static double scaleAt(double t, double turnStart) {
		double angle = angleAt(t, turnStart);
		return reachAt(t) / (Math.cos(angle) + Math.sin(angle));
	}

	static double roundAt(double t) {
		return (Math.pow(2, ROUND_DOUBLINGS * closing(t)) - 1) / ROUND_RANGE;
	}

	private static double closing(double t) {
		return Math.min(1, t / COLLAPSE_END);
	}

	static double dotAt(double t) {
		if (t < COLLAPSE_END) return 0;
		double hold = COLLAPSE_END + DOT_HOLD;
		if (t < hold) return DOT_SCALE;
		return DOT_SCALE * (1 - easeInCubic((t - hold) / (1 - hold)));
	}

	private static float dotAlpha(double t) {
		double hold = COLLAPSE_END + DOT_HOLD;
		if (t < hold) return 1f;
		return (float) (1 - 0.5 * (t - hold) / (1 - hold));
	}

	private static double clearReach(Projector p) {
		Point centre = p.project(0, 0);
		if (centre == null) return 0;
		Point[] corners = new Point[4];
		for (int i = 0; i < 4; i++) {
			corners[i] = p.project(i == 0 || i == 3 ? HALF : -HALF, i < 2 ? HALF : -HALF);
			if (corners[i] == null) return 0;
		}
		double nearest = Double.MAX_VALUE;
		for (int i = 0; i < 4; i++) {
			Point a = corners[i];
			Point b = corners[(i + 1) % 4];
			double ex = b.getX() - a.getX();
			double ey = b.getY() - a.getY();
			double length = Math.hypot(ex, ey);
			if (length == 0) return 0;
			double cross = ex * (centre.getY() - a.getY()) - ey * (centre.getX() - a.getX());
			nearest = Math.min(nearest, Math.abs(cross) / length);
		}
		return 1 - CLEAR_PX / nearest;
	}

	private static Path2D square(Projector p, double angle, double scale) {
		double cos = Math.cos(angle) * HALF * scale;
		double sin = Math.sin(angle) * HALF * scale;
		Path2D path = new Path2D.Double();
		//The corners (1,1), (-1,1), (-1,-1), (1,-1) turned by angle
		for (int i = 0; i < 4; i++) {
			int sx = i == 0 || i == 3 ? 1 : -1;
			int sy = i < 2 ? 1 : -1;
			Point point = p.project(sx * cos - sy * sin, sx * sin + sy * cos);
			if (point == null) return null;
			if (i == 0) path.moveTo(point.getX(), point.getY());
			else path.lineTo(point.getX(), point.getY());
		}
		path.closePath();
		return path;
	}

	private static Path2D roundedSquare(Projector p, double angle, double scale, double round) {
		if (round < SHARP_BELOW) return square(p, angle, scale);
		double half = HALF * scale;
		double radius = half * Math.min(1, round);
		double inset = half - radius;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		Path2D path = new Path2D.Double();
		int lastX = Integer.MIN_VALUE;
		int lastY = Integer.MIN_VALUE;
		for (int i = 0; i < 4; i++) {
			int sx = i == 0 || i == 3 ? 1 : -1;
			int sy = i < 2 ? 1 : -1;
			for (int j = 0; j <= ARC_POINTS; j++) {
				double a = (i + j / (double) ARC_POINTS) * Math.PI / 2;
				double x = sx * inset + Math.cos(a) * radius;
				double y = sy * inset + Math.sin(a) * radius;
				Point point = p.project(x * cos - y * sin, x * sin + y * cos);
				if (point == null) return null;
				//A small arc lands several points on the same pixel
				if (point.getX() == lastX && point.getY() == lastY) continue;
				if (lastX == Integer.MIN_VALUE) path.moveTo(point.getX(), point.getY());
				else path.lineTo(point.getX(), point.getY());
				lastX = point.getX();
				lastY = point.getY();
			}
		}
		path.closePath();
		return path;
	}

	//A circle lying flat on the ground, radius in local units
	private static Path2D circle(Projector p, double radius) {
		if (radius <= 0) return null;
		Path2D path = new Path2D.Double();
		for (int i = 0; i < CIRCLE_POINTS; i++) {
			double a = 2 * Math.PI * i / CIRCLE_POINTS;
			Point point = p.project(Math.cos(a) * radius, Math.sin(a) * radius);
			if (point == null) return null;
			if (i == 0) path.moveTo(point.getX(), point.getY());
			else path.lineTo(point.getX(), point.getY());
		}
		path.closePath();
		return path;
	}

	private static void stroke(Graphics2D g, Path2D shape, Stroke under, Stroke over, Color colour, float alpha) {
		if (under != null) {
			g.setStroke(under);
			g.setColor(withAlpha(SHADOW, SHADOW.getAlpha() * alpha));
			g.draw(shape);
		}
		g.setStroke(over);
		g.setColor(withAlpha(colour, colour.getAlpha() * alpha));
		g.draw(shape);
	}

	private static Color withAlpha(Color c, double alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, Math.round(alpha))));
	}

	private static double easeInOutSine(double x) {
		return -(Math.cos(Math.PI * x) - 1) / 2;
	}

	private static double easeInCubic(double x) {
		return x * x * x;
	}

	private static double easeOutCubic(double x) {
		double inv = 1 - x;
		return 1 - inv * inv * inv;
	}
}
