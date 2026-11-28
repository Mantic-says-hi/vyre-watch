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
import net.runelite.client.util.ColorUtil;

import com.vyrewatch.HudRows.Row;
import com.vyrewatch.HudRows.Section;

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
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

public class HudOverlay extends Overlay {
	private static final Color PANEL = new Color(14, 13, 15, 228);
	private static final Color BORDER = new Color(255, 255, 255, 38);
	private static final Color HILITE = new Color(255, 255, 255, 16);
	static final Color BLOOD = new Color(132, 18, 30);
	private static final Color CAPTION = new Color(150, 142, 138);
	static final Color TEXT = new Color(236, 232, 226);
	private static final Color GAUGE_TRACK = new Color(255, 255, 255, 26);
	private static final Color GAUGE = new Color(220, 214, 206, 150);
	private static final Color SHADOW =new Color(0, 0, 0, 200);
	private static final Color HAIRLINE = new Color(255, 255, 255, 40);
	private static final Color HAIRLINE_CLEAR = ColorUtil.colorWithAlpha(HAIRLINE, 0);
	static final Color BLOOD_CLEAR = ColorUtil.colorWithAlpha(BLOOD, 0);
	private static final Stroke FRAME_STROKE = new BasicStroke(1f);
	private static final Stroke SHARD_STROKE = new BasicStroke(2f);
	private static final int MIN_WIDTH = 128;
	private static final int ROW = 34;
	private static final int CAPTION_HEIGHT = 16;
	private static final int CAPTION_BASELINE = 12;
	private static final int PADX = 10;
	private static final int PAD_TOP = 6;
	private static final int SECTION_GAP = 6;
	private static final int PAD_BOTTOM = 8;
	private static final int ARC = 6;
	private static final int ICON_WIDTH = 36;
	private static final int ICON_GAP = 6;
	private static final int WASH_ALPHA = 46;
	private static final int CELL_PAD = 6;
	private static final int DIVIDER_GAP = 10;
	private static final String DIGIT_SLOT = "000";
	private static final int INITIAL_IMAGE_WIDTH = 256;
	private static final int INITIAL_IMAGE_HEIGHT = 128;

	private final Client client;
	private final VyreWatchPlugin plugin;
	private final HudRows rows;
	private final TooltipManager tooltipManager;
	private final Font big;
	private final Font small;
	private List<Section> sections = Collections.emptyList();
	private BufferedImage image;
	private Dimension size;
	private RenderingHints hints;

	@Inject
	HudOverlay(Client client, VyreWatchPlugin plugin, HudRows rows, TooltipManager tooltipManager) {
		this.client = client;
		this.plugin = plugin;
		this.rows = rows;
		this.tooltipManager = tooltipManager;
		this.big = FontManager.getRunescapeBoldFont().deriveFont(24f);
		this.small = FontManager.getRunescapeSmallFont();
		setPosition(OverlayPosition.TOP_LEFT);
		//Over the minimap and the other interfaces
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	void update() {
		Settings settings = plugin.getSettings();
		if (settings.infoBoxes) {
			size = null;
			return;
		}
		sections = rows.build(settings);
		if (sections.isEmpty()) {
			size = null;
			return;
		}
		Dimension painted = paint(settings);
		if (painted.width > image.getWidth() || painted.height > image.getHeight()) {
			//Outgrew the image, so paint again on a larger one
			image = new BufferedImage(Math.max(painted.width, image.getWidth()), Math.max(painted.height, image.getHeight()),
				BufferedImage.TYPE_INT_ARGB);
			painted = paint(settings);
		}
		size = painted;
	}

	private Dimension paint(Settings settings) {
		if (image == null) image = new BufferedImage(INITIAL_IMAGE_WIDTH, INITIAL_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setComposite(AlphaComposite.Clear);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		g.setComposite(AlphaComposite.SrcOver);
		if (hints != null) g.setRenderingHints(hints);
		Dimension painted = settings.horizontalPanel ? drawStrip(g, settings) : drawColumn(g, settings);
		g.dispose();
		return painted;
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		if (!plugin.isInDarkmeyer()) return null;
		Dimension size = this.size;
		if (size == null) return null;
		if (hints == null) hints = graphics.getRenderingHints();

		graphics.drawImage(image, 0, 0, size.width, size.height, 0, 0, size.width, size.height, null);
		if (plugin.isShardOnGround()) {
			Color shard = plugin.getSettings().shardColor;
			paintShardFrame(graphics, size.width, size.height, ColorUtil.colorWithAlpha(shard, ShardPulse.alpha(System.currentTimeMillis())));
		}
		Rectangle bounds = getBounds();
		Point mouse = client.getMouseCanvasPosition();
		if (bounds == null || mouse == null) return size;
		int x = mouse.getX() - bounds.x;
		int y = mouse.getY() - bounds.y;
		for (Section section : sections) {
			for (Row row : section.rows) {
				if (row.area.contains(x, y)) tooltipManager.add(new Tooltip(row.tooltip));
			}
		}
		return size;
	}

	private Dimension drawColumn(Graphics2D g, Settings settings) {
		FontMetrics bigMetrics = g.getFontMetrics(big);
		FontMetrics smallMetrics = g.getFontMetrics(small);
		int w = MIN_WIDTH;
		int h = PAD_TOP + PAD_BOTTOM + SECTION_GAP * (sections.size() - 1);
		for (Section section : sections) {
			w = Math.max(w, PADX * 2 + smallMetrics.stringWidth(section.caption) + 6);
			h += CAPTION_HEIGHT + section.rows.size() * ROW;
			for (Row row : section.rows) w = Math.max(w, PADX * 2 + ICON_WIDTH + ICON_GAP + bigMetrics.stringWidth(row.value));
		}

		panelFrame(g, 0, 0, w, h);
		int y = PAD_TOP;
		for (Section section : sections) {
			y = caption(g, PADX, y, w - PADX, section.caption);
			for (Row row : section.rows) {
				row(g, settings.rowColor(row.kind), new Rectangle(0, y, w, ROW), PADX, w - PADX, row);
				y += ROW;
			}
			y += SECTION_GAP;
		}
		return new Dimension(w, h);
	}

	private Dimension drawStrip(Graphics2D g, Settings settings) {
		FontMetrics bigMetrics = g.getFontMetrics(big);
		FontMetrics smallMetrics = g.getFontMetrics(small);
		int slot = bigMetrics.stringWidth(DIGIT_SLOT);
		int[] widths = new int[sections.size()];
		int w = PADX * 2 + (DIVIDER_GAP * 2 + 1) * (sections.size() - 1);
		for (int i = 0; i < sections.size(); i++) {
			Section section = sections.get(i);
			int cells = 0;
			for (Row row : section.rows) cells += cellWidth(bigMetrics, slot, row);
			widths[i] = Math.max(cells, smallMetrics.stringWidth(section.caption) + 6 + 12);
			w += widths[i];
		}
		int h = PAD_TOP + CAPTION_HEIGHT + ROW + PAD_BOTTOM;

		panelFrame(g, 0, 0, w, h);
		int x = PADX;
		for (int i = 0; i < sections.size(); i++) {
			Section section = sections.get(i);
			if (i > 0) {
				x += DIVIDER_GAP;
				divider(g, x, PAD_TOP + 2, h - PAD_BOTTOM - 2);
				x += 1 + DIVIDER_GAP;
			}
			int y = caption(g, x, PAD_TOP, x + widths[i], section.caption);
			int cx = x;
			for (Row row : section.rows) {
				int cell = cellWidth(bigMetrics, slot, row);
				row(g, settings.rowColor(row.kind), new Rectangle(cx, y, cell, ROW), cx + CELL_PAD, cx + cell - CELL_PAD, row);
				cx += cell;
			}
			x += widths[i];
		}
		return new Dimension(w, h);
	}

	private static int cellWidth(FontMetrics bigMetrics, int slot, Row row) {
		return CELL_PAD + ICON_WIDTH + ICON_GAP + Math.max(slot, bigMetrics.stringWidth(row.value)) + CELL_PAD;
	}

	//Vertical hairline that fades out towards both ends
	private static void divider(Graphics2D g, int x, int top, int bottom) {
		int mid = (top + bottom) / 2;
		g.setPaint(new GradientPaint(0, top, HAIRLINE_CLEAR, 0, mid, HAIRLINE, true));
		g.fillRect(x, top, 1, bottom - top);
	}

	private static void panelFrame(Graphics2D g, int x, int y, int w, int h) {
		Object antialias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(PANEL);
		g.fill(new RoundRectangle2D.Float(x, y, w, h, ARC, ARC));
		g.setStroke(FRAME_STROKE);
		g.setColor(BORDER);
		g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, ARC, ARC));
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialias);
		//Blood rule along the top, fading out to the right
		g.setPaint(new GradientPaint(x + 4, 0, BLOOD, x + w - 4, 0, BLOOD_CLEAR));
		g.fillRect(x + 4, y + 1, w - 8, 2);
		g.setColor(HILITE);
		g.fillRect(x + 4, y + 3, w - 8, 1);
	}

	static void paintShardFrame(Graphics2D g, int w, int h, Color colour) {
		Object antialias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		Object strokeControl = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
		Stroke stroke = g.getStroke();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setStroke(SHARD_STROKE);
		g.setColor(colour);
		g.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, ARC, ARC));
		g.setStroke(stroke);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, strokeControl);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialias);
	}

	//Caption text at left, then a hairline fading out towards right
	private int caption(Graphics2D g, int left, int y, int right, String text) {
		g.setFont(small);
		FontMetrics metrics = g.getFontMetrics();
		int baseline = y + CAPTION_BASELINE;
		shadowText(g, text, left, baseline, CAPTION);
		int lineX = left + metrics.stringWidth(text) + 6;
		g.setPaint(new GradientPaint(lineX, 0, HAIRLINE, right, 0, HAIRLINE_CLEAR));
		g.fillRect(lineX, baseline - 4, right - lineX, 1);
		return y + CAPTION_HEIGHT;
	}

	private void row(Graphics2D g, Color accent, Rectangle area, int iconX, int right, Row row) {
		row.area = area;
		int y = area.y;
		if (row.alert) {
			g.setPaint(new GradientPaint(area.x, 0, ColorUtil.colorWithAlpha(accent, WASH_ALPHA), area.x + area.width, 0, ColorUtil.colorWithAlpha(accent, 0)));
			g.fillRect(area.x + 1, y, area.width - 2, ROW);
			g.setColor(accent);
			g.fillRect(area.x + 1, y + 2, 2, ROW - 4);
		}
		if (row.icon != null) g.drawImage(row.icon, iconX, y + (ROW - row.icon.getHeight()) / 2, null);

		g.setFont(big);
		FontMetrics metrics = g.getFontMetrics();
		boolean gauged = row.gauge >= 0;
		int baseline = y + (ROW + metrics.getAscent() - metrics.getDescent()) / 2 - (gauged ? 2 : 0);
		shadowText(g, row.value, right - metrics.stringWidth(row.value), baseline, row.alert ? accent : row.color != null ? row.color : TEXT);

		if (!gauged) return;
		int gaugeX = iconX + ICON_WIDTH + ICON_GAP;
		int gaugeW = right - gaugeX;
		int gaugeY = y + ROW - 5;
		g.setColor(GAUGE_TRACK);
		g.fillRect(gaugeX, gaugeY, gaugeW, 2);
		g.setColor(row.alert ? accent : GAUGE);
		g.fillRect(gaugeX, gaugeY, (int) Math.round(gaugeW * Math.max(0, Math.min(1, row.gauge))), 2);
	}

	static void shadowText(Graphics2D g, String text, int x, int y, Color colour) {
		g.setColor(SHADOW);
		g.drawString(text, x + 1, y + 1);
		g.setColor(colour);
		g.drawString(text, x, y);
	}
}
