package com.vyrewatch;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.client.config.FlashNotification;
import net.runelite.client.ui.ClientUI;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;

@Singleton
class EdgeFlashOverlay extends Overlay {
	private static final long MIN_MILLIS = 2000;
	private static final long CLICK_MILLIS = 600;
	private static final int MIN_CLIENT_TICKS = 100;
	private static final float BAND = 0.06f;
	private static final int MIN_BAND = 16;
	private static final int STRENGTH = 3;
	private static final Flash[] NONE = {};

	private final Client client;
	private final ClientUI clientUI;
	private volatile Flash[] flashes = NONE;

	private static final class Flash {
		final Alert alert;
		final Color colour;
		final FlashNotification style;
		final long start;
		final long pressedBefore;
		//Render thread. A click since it started, kept so leaving the window does not lose it
		boolean clicked;

		Flash(Alert alert, Color colour, FlashNotification style, long start, long pressedBefore) {
			this.alert = alert;
			this.colour = colour;
			this.style = style;
			this.start = start;
			this.pressedBefore = pressedBefore;
		}
	}

	@Inject
	EdgeFlashOverlay(Client client, ClientUI clientUI) {
		this.client = client;
		this.clientUI = clientUI;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(PRIORITY_HIGHEST);
	}

	void start(Alert alert, Color colour, FlashNotification style) {
		Color strong = new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), Math.min(255, colour.getAlpha() * STRENGTH));
		replace(alert, new Flash(alert, strong, style, System.currentTimeMillis(), client.getMouseLastPressedMillis()));
	}

	void stop() {
		flashes = NONE;
	}

	private synchronized void replace(Alert alert, Flash with) {
		Flash[] slots = new Flash[Alert.values().length];
		for (Flash flash : flashes) slots[flash.alert.ordinal()] = flash;
		slots[alert.ordinal()] = with;
		int count = 0;
		for (Flash flash : slots) {
			if (flash != null) count++;
		}
		Flash[] next = new Flash[count];
		int i = 0;
		for (Flash flash : slots) {
			if (flash != null) next[i++] = flash;
		}
		flashes = next;
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		Flash[] flashes = this.flashes;
		if (flashes.length == 0) return null;
		long now = System.currentTimeMillis();
		boolean dark = client.getGameCycle() % 40 >= 20;
		int width = client.getCanvasWidth();
		int height = client.getCanvasHeight();
		int band = band(width, height);
		Color before = graphics.getColor();
		for (int i = 0; i < flashes.length; i++) {
			Flash flash = flashes[i];
			if (!flash.clicked && client.getMouseLastPressedMillis() > flash.pressedBefore) flash.clicked = true;
			if (isOver(flash, now - flash.start)) {
				if (this.flashes == flashes || contains(flash)) replace(flash.alert, null);
				continue;
			}
			boolean blinks = flash.style == FlashNotification.FLASH_TWO_SECONDS || flash.style == FlashNotification.FLASH_UNTIL_CANCELLED;
			if (!(blinks && dark)) paint(graphics, width, height, i * band, band, flash.colour);
		}
		graphics.setColor(before);
		return null;
	}

	private boolean contains(Flash flash) {
		for (Flash other : flashes) {
			if (other == flash) return true;
		}
		return false;
	}

	private boolean isOver(Flash flash, long shown) {
		if (flash.style == FlashNotification.FLASH_TWO_SECONDS || flash.style == FlashNotification.SOLID_TWO_SECONDS) return shown >= MIN_MILLIS;
		if (flash.clicked) return shown >= CLICK_MILLIS;
		return shown >= MIN_MILLIS && (client.getMouseIdleTicks() < MIN_CLIENT_TICKS || client.getKeyboardIdleTicks() < MIN_CLIENT_TICKS) && clientUI.isFocused();
	}

	static int band(int width, int height) {
		return Math.max(MIN_BAND, Math.round(Math.min(width, height) * BAND));
	}

	static void paint(Graphics2D graphics, int width, int height, int inset, int band, Color colour) {
		for (int i = 0; i < band; i++) {
			int at = inset + i;
			int w = width - 1 - at * 2;
			int h = height - 1 - at * 2;
			if (w <= 0 || h <= 0) return;
			double left = 1 - i / (double) band;
			graphics.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), (int) Math.round(colour.getAlpha() * left * left)));
			graphics.drawRect(at, at, w, h);
		}
	}
}
