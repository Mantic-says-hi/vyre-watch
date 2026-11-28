package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.client.ui.overlay.infobox.InfoBox;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.util.AsyncBufferedImage;

import com.vyrewatch.HudRows.Row;
import com.vyrewatch.HudRows.Section;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.Map;

class HudInfoBoxes {
	private final VyreWatchPlugin plugin;
	private final HudRows rows;
	private final InfoBoxManager infoBoxManager;
	//Keyed as Row.key(), in the order added
	private final Map<Object, RowInfoBox> boxes = new LinkedHashMap<>();

	private class RowInfoBox extends InfoBox {
		private final Object key;
		private Row row;
		private Color accent;

		RowInfoBox(Object key, Row row, Color accent) {
			super(row.icon, plugin);
			this.key = key;
			this.row = row;
			this.accent = accent;
			setTooltip(row.tooltip);
		}

		void set(Row row, Color accent) {
			this.row = row;
			this.accent = accent;
			setTooltip(row.tooltip);
			if (row.icon != getImage()) {
				setImage(row.icon);
				infoBoxManager.updateInfoBoxImage(this);
				if (row.icon instanceof AsyncBufferedImage) ((AsyncBufferedImage) row.icon).onLoaded(() -> infoBoxManager.updateInfoBoxImage(this));
			}
		}

		@Override
		public String getText() {
			return row.value;
		}

		@Override
		public Color getTextColor() {
			return row.alert ? accent : row.color != null ? row.color : Color.WHITE;
		}

		@Override
		public String getName() {
			return "VyreWatch_" + key;
		}
	}

	@Inject
	HudInfoBoxes(VyreWatchPlugin plugin, HudRows rows, InfoBoxManager infoBoxManager) {
		this.plugin = plugin;
		this.rows = rows;
		this.infoBoxManager = infoBoxManager;
	}

	void update() {
		Settings settings = plugin.getSettings();
		if (!settings.infoBoxes || !plugin.isInDarkmeyer()) {
			clear();
			return;
		}
		Map<Object, Row> current = new LinkedHashMap<>();
		for (Section section : rows.build(settings)) {
			for (Row row : section.rows) current.put(row.key(), row);
		}
		for (Row row : rows.loot(settings)) current.put(row.key(), row);
		if (!current.keySet().equals(boxes.keySet())) clear();
		for (Map.Entry<Object, Row> entry : current.entrySet()) {
			RowInfoBox box = boxes.get(entry.getKey());
			if (box != null) {
				box.set(entry.getValue(), settings.rowColor(entry.getValue().kind));
				continue;
			}
			box = new RowInfoBox(entry.getKey(), entry.getValue(), settings.rowColor(entry.getValue().kind));
			boxes.put(entry.getKey(), box);
			infoBoxManager.addInfoBox(box);
		}
	}

	void clear() {
		for (RowInfoBox box : boxes.values()) infoBoxManager.removeInfoBox(box);
		boxes.clear();
	}
}
