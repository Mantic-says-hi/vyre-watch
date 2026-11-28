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
import java.awt.Rectangle;
import java.awt.Stroke;

public class MeleePrayerOverlay extends Overlay {
	private static final String PRAYER_NAME = "Protect from Melee";
	private static final int[] PRAYER_TABS = {InterfaceID.Toplevel.STONE5, InterfaceID.ToplevelOsrsStretch.STONE5, InterfaceID.ToplevelPreEoc.STONE5};
	private static final Stroke LINE = new BasicStroke(2f);
	//The melee sound hits once every 4 game ticks
	private static final long PULSE_MS = 2400;
	private static final long RISE_MS = 80;
	//Two ticks to fade back down
	private static final long FALL_MS = 1200;

	private final Client client;
	private final VyreWatchPlugin plugin;
	private int prayerId;

	@Inject
	MeleePrayerOverlay(Client client, VyreWatchPlugin plugin) {
		this.client = client;
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		Settings settings = plugin.getSettings();
		if (!settings.warnMeleePrayer || !plugin.isInDarkmeyer() || plugin.isMeleePrayerOn()) return null;
		Widget target = prayer();
		for (int i = 0; target == null && i < PRAYER_TABS.length; i++) target = shown(client.getWidget(PRAYER_TABS[i]));
		if (target == null) return null;
		Rectangle bounds = target.getBounds();
		if (bounds == null || bounds.isEmpty()) return null;

		//Up with each hit of the sound and easing back down after it
		long since = Math.max(0, System.currentTimeMillis() - plugin.getMeleeOffSince()) % PULSE_MS;
		double fall = Math.max(0, 1 - (since - RISE_MS) / (double) FALL_MS);
		double pulse = since < RISE_MS ? since / (double) RISE_MS : fall * fall;
		Color colour = settings.meleePrayerColor;
		graphics.setColor(withAlpha(colour, 30 + 50 * pulse));
		graphics.fillRect(bounds.x + 1, bounds.y + 1, bounds.width - 2, bounds.height - 2);
		graphics.setStroke(LINE);
		graphics.setColor(withAlpha(colour, 170 + 85 * pulse));
		graphics.drawRect(bounds.x + 1, bounds.y + 1, bounds.width - 2, bounds.height - 2);
		return null;
	}

	//The prayer in the open prayer book, or null while the book is shut
	private Widget prayer() {
		if (prayerId != 0) return shown(client.getWidget(prayerId));
		Widget book = shown(client.getWidget(InterfaceID.Prayerbook.CONTAINER));
		Widget[] prayers = book == null ? null : book.getStaticChildren();
		if (prayers == null) return null;
		for (Widget prayer : prayers) {
			String name = prayer.getName();
			if (name == null || !name.contains(PRAYER_NAME)) continue;
			prayerId = prayer.getId();
			return shown(prayer);
		}
		return null;
	}

	private static Widget shown(Widget widget) {
		return widget == null || widget.isHidden() ? null : widget;
	}

	private static Color withAlpha(Color c, double alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.min(255, Math.round(alpha)));
	}
}
