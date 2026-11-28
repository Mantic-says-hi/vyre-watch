package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;

import com.vyrewatch.HudRows.Row;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

public class LootOverlay extends Overlay {
	private static final Color PANEL = new Color(14, 13, 15, 120);
	private static final Color BORDER = new Color(255, 255, 255, 26);
	private static final Color MORE = new Color(190, 184, 178);
	private static final int ICON_WIDTH = 36;
	private static final int ICON_GAP = 2;
	private static final int ROW = 32;
	private static final int PADX = 4;
	private static final int PAD_TOP = 4;
	private static final int PAD_BOTTOM = 2;
	private static final int MORE_HEIGHT = 13;
	private static final int ARC = 6;
	private static final String DIGIT_SLOT = "00";
	private static final int INITIAL_IMAGE_WIDTH = 96;
	private static final int INITIAL_IMAGE_HEIGHT = 192;

	private final Client client;
	private final VyreWatchPlugin plugin;
	private final HudRows hudRows;
	private final TooltipManager tooltipManager;
	private final Font big;
	private final Font small;
	private List<Row> rows = Collections.emptyList();
	private int overflow;
	private BufferedImage image;
	private Dimension size;
	private RenderingHints hints;

	@Inject
	LootOverlay(Client client, VyreWatchPlugin plugin, HudRows hudRows, TooltipManager tooltipManager) {
		this.client = client;
		this.plugin = plugin;
		this.hudRows = hudRows;
		this.tooltipManager = tooltipManager;
		this.big = FontManager.getRunescapeBoldFont();
		this.small = FontManager.getRunescapeSmallFont();
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	void update() {
		Settings settings = plugin.getSettings();
		rows = settings.infoBoxes ? Collections.emptyList() : hudRows.loot(settings);
		if (rows.isEmpty()) {
			size = null;
			return;
		}
		overflow = hudRows.lootOverflow();
		Dimension painted = paint();
		if (painted.width > image.getWidth() || painted.height > image.getHeight()) {
			//Outgrew the image, so paint again on a larger one
			image = new BufferedImage(Math.max(painted.width, image.getWidth()), Math.max(painted.height, image.getHeight()),
				BufferedImage.TYPE_INT_ARGB);
			painted = paint();
		}
		size = painted;
	}

	private Dimension paint() {
		if (image == null) image = new BufferedImage(INITIAL_IMAGE_WIDTH, INITIAL_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setComposite(AlphaComposite.Clear);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		g.setComposite(AlphaComposite.SrcOver);
		if (hints != null) g.setRenderingHints(hints);

		FontMetrics metrics = g.getFontMetrics(big);
		int number = metrics.stringWidth(DIGIT_SLOT);
		for (Row row : rows) number = Math.max(number, metrics.stringWidth(row.value));
		int w = PADX * 2 + ICON_WIDTH + ICON_GAP + number;
		int h = PAD_TOP + rows.size() * ROW + (overflow > 0 ? MORE_HEIGHT : 0) + PAD_BOTTOM;

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(PANEL);
		g.fill(new RoundRectangle2D.Float(0, 0, w, h, ARC, ARC));
		g.setStroke(new BasicStroke(1f));
		g.setColor(BORDER);
		g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, ARC, ARC));
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		//The panel's blood rule along the top, fading out to the right
		g.setPaint(new GradientPaint(4, 0, HudOverlay.BLOOD, w - 4, 0, HudOverlay.BLOOD_CLEAR));
		g.fillRect(4, 1, w - 8, 2);

		g.setFont(big);
		int baseline = (ROW + metrics.getAscent() - metrics.getDescent()) / 2;
		int y = PAD_TOP;
		for (Row row : rows) {
			row.area = new Rectangle(0, y, w, ROW);
			if (row.icon != null) g.drawImage(row.icon, PADX, y + (ROW - row.icon.getHeight()) / 2, null);
			HudOverlay.shadowText(g, row.value, w - PADX - metrics.stringWidth(row.value), y + baseline, HudOverlay.TEXT);
			y += ROW;
		}
		if (overflow > 0) {
			g.setFont(small);
			String more = "+" + overflow;
			HudOverlay.shadowText(g, more, w - PADX - g.getFontMetrics().stringWidth(more), y + MORE_HEIGHT - 3, MORE);
		}
		g.dispose();
		return new Dimension(w, h);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		if (!plugin.isInDarkmeyer()) return null;
		Dimension size = this.size;
		if (size == null) return null;
		if (hints == null) hints = graphics.getRenderingHints();

		graphics.drawImage(image, 0, 0, size.width, size.height, 0, 0, size.width, size.height, null);
		Rectangle bounds = getBounds();
		Point mouse = client.getMouseCanvasPosition();
		if (bounds == null || mouse == null) return size;
		int x = mouse.getX() - bounds.x;
		int y = mouse.getY() - bounds.y;
		for (Row row : rows) {
			if (row.area != null && row.area.contains(x, y)) tooltipManager.add(new Tooltip(row.tooltip));
		}
		return size;
	}
}
