package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.Rectangle;
import java.awt.font.GlyphVector;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryHighlightOverlay extends WidgetItemOverlay {
	private static final int BOTTOM_INSET = 2;
	private static final int CENTRE_INSET = 3;
	private static final int SPRITE_SHADOW = 0x302020;
	private final VyreWatchPlugin plugin;
	private final ItemManager itemManager;
	//Keyed by item id and colour so the potion and ring tints never mix
	private final Map<Long, Image> fillCache = new ConcurrentHashMap<>();
	private final Set<Long> loading = ConcurrentHashMap.newKeySet();
	private final Map<Integer, Integer> inkCentres = new ConcurrentHashMap<>();

	@Inject
	InventoryHighlightOverlay(VyreWatchPlugin plugin, ItemManager itemManager) {
		this.plugin = plugin;
		this.itemManager = itemManager;
		showOnInventory();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem) {
		if (!plugin.isInDarkmeyer()) return;

		Settings settings = plugin.getSettings();
		Color colour;
		Color fill;
		String label = null;
		VyreWatchConfig.LabelPosition position;
		if (Potion.doses(itemId) > 0) {
			if (!settings.highlightPotions || !plugin.isSipDue()) return;
			colour = settings.sipColor;
			fill = settings.sipFill;
			position = settings.potionLabelPosition;
			int ticks = plugin.getTicksUntilDrain();
			if (ticks >= 0) label = String.valueOf(ticks);
		} else if (VyreWatchPlugin.regenDosesIn(itemId) > 0) {
			if (!settings.highlightPotions || !plugin.isRegenSipDue()) return;
			colour = settings.altarColor;
			fill = settings.prayerFill;
			position = settings.potionLabelPosition;
		} else if (itemId == VyreWatchPlugin.EFARITAYS_AID) {
			if (!settings.highlightRings) return;
			if (plugin.isRingLow()) {
				label = String.valueOf(plugin.getWornRingCharges());
			} else if (plugin.isWearingEfaritaysAid()) {
				return;
			}
			colour = settings.ringColor;
			fill = settings.ringFill;
			position = settings.ringLabelPosition;
		} else {
			return;
		}

		Rectangle bounds = widgetItem.getCanvasBounds();
		long key = ((long) itemId << 32) | (fill.getRGB() & 0xFFFFFFFFL);
		Image tint = fillCache.get(key);
		if (tint != null) {
			graphics.drawImage(tint, bounds.x, bounds.y, null);
		} else if (loading.add(key)) {
			AsyncBufferedImage image = itemManager.getImage(itemId);
			image.onLoaded(() -> {
				fillCache.put(key, ImageUtil.fillImage(image, fill));
				inkCentres.putIfAbsent(itemId, inkCentre2(image));
				loading.remove(key);
			});
		}
		graphics.drawImage(itemManager.getItemOutline(itemId, widgetItem.getQuantity(), colour), bounds.x, bounds.y, null);
		if (label != null) drawLabel(graphics, label, bounds, position, inkCentres.getOrDefault(itemId, bounds.width));
	}

	private static int inkCentre2(BufferedImage image) {
		int left = -1;
		int right = -1;
		for (int x = 0; x < image.getWidth(); x++) {
			for (int y = 0; y < image.getHeight(); y++) {
				int argb = image.getRGB(x, y);
				if ((argb >>> 24) == 0 || (argb & 0xFFFFFF) == SPRITE_SHADOW) continue;
				if (left < 0) left = x;
				right = x;
				break;
			}
		}
		return left < 0 ? image.getWidth() : left + right + 1;
	}

	private static void drawLabel(Graphics2D graphics, String label, Rectangle bounds, VyreWatchConfig.LabelPosition position, int inkCentre2) {
		graphics.setFont(FontManager.getRunescapeSmallFont());
		FontMetrics metrics = graphics.getFontMetrics();
		int width = metrics.stringWidth(label);
		int top = bounds.y + metrics.getAscent();
		int bottom = bounds.y + bounds.height - BOTTOM_INSET;
		int left = bounds.x;
		int right = bounds.x + bounds.width - width;
		int x;
		int y;
		switch (position) {
			case TOP_LEFT:
				x = left;
				y = top;
				break;
			case TOP_RIGHT:
				x = right;
				y = top;
				break;
			case BOTTOM_LEFT:
				x = left;
				y = bottom;
				break;
			case BOTTOM_RIGHT:
				x = right;
				y = bottom;
				break;
			default:
				GlyphVector glyphs = graphics.getFont().createGlyphVector(graphics.getFontRenderContext(), label);
				Rectangle ink = glyphs.getPixelBounds(null, 0, 0);
				x = bounds.x + (int) Math.round(inkCentre2 / 2.0 - ink.x - ink.width / 2.0);
				y = bounds.y + bounds.height - CENTRE_INSET;
				break;
		}
		graphics.setColor(Color.BLACK);
		graphics.drawString(label, x + 1, y + 1);
		graphics.setColor(Color.WHITE);
		graphics.drawString(label, x, y);
	}
}
