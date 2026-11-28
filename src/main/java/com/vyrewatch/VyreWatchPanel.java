package com.vyrewatch;

import javax.inject.Inject;

import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.AsyncBufferedImage;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

class VyreWatchPanel extends PluginPanel {
	private static final int COLUMNS = 5;
	static final int CARD_ARC = 10;
	private static final int CELL_ARC = 6;
	//The vertical gap PluginPanel's grid puts between its components
	private static final int GRID_GAP = 3;

	static final Color CARD = ColorScheme.DARKER_GRAY_COLOR;
	private static final Color CELL_OFF = new Color(30, 30, 30);
	private static final Color CELL_ON = new Color(54, 54, 54);
	private static final Color CELL_HOVER_BORDER = new Color(95, 95, 95);
	static final Color DIVIDER = new Color(52, 52, 52);
	static final Color MUTED = new Color(150, 150, 150);
	private static final Color TEXT = ColorScheme.TEXT_COLOR;
	static final Color ACCENT = ColorScheme.BRAND_ORANGE;
	private static final Color BUTTON = new Color(48, 48, 48);
	private static final Color BUTTON_HOVER = new Color(62, 62, 62);
	private static final Color BUTTON_PRESSED = new Color(74, 74, 74);
	private static final Color THUMB = new Color(70, 70, 70);
	private static final Color THUMB_HOVER = new Color(96, 96, 96);

	private static final String[] ROWS = {"Kills/hr rolling", "Kills/hr active", "Kills/hr session", "Session time",
		"Active time", "GP", "GP/hr", "Shards", "Last shard", "Lifetime", "Ring charges", "Spare rings", "Potions"};

	private final VyreWatchPlugin plugin;
	private final ItemManager itemManager;
	private final Alerter alerter;
	private final Map<String, JLabel> stats = new LinkedHashMap<>();
	private final Map<Drop, DropCell> cells = new EnumMap<>(Drop.class);
	private final List<FoldSection> sections = new ArrayList<>();
	private final Map<Alert, AlertRow> alertRows = new EnumMap<>(Alert.class);
	private FoldSection soundsSection;
	private final Set<Drop> selection = EnumSet.noneOf(Drop.class);
	private final Timer statsTimer = new Timer(1000, e -> updateStats());
	private final Font small = FontManager.getRunescapeSmallFont();
	private final Font caption = small.deriveFont(Collections.singletonMap(TextAttribute.TRACKING, 0.08));
	private JLabel heroRate;
	private JLabel heroKills;
	private JLabel heroDry;
	private JComponent sessionSection;
	private JComponent dropsSection;
	private Boolean dragShows;

	@Inject
	VyreWatchPanel(VyreWatchPlugin plugin, ItemManager itemManager, Alerter alerter) {
		this.plugin = plugin;
		this.itemManager = itemManager;
		this.alerter = alerter;
		styleScrollBar();

		JLabel title = new JLabel("Vyre Watch");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		title.setBorder(new EmptyBorder(2, 2, 6, 0));
		JPanel header = transparent(new BorderLayout());
		header.add(title, BorderLayout.WEST);
		add(header);

		List<JComponent> drops = new ArrayList<>();
		JLabel dropsCaption = caption("DROPS ON THE GROUND");
		dropsCaption.setBorder(new EmptyBorder(8 + GRID_GAP, 2, 2, 0));
		drops.add(dropsCaption);
		JLabel help = new JLabel("<html><body style='width:160px'>Pick the drops you want. Click or drag. The rest are hidden.</body></html>");
		help.setFont(small);
		help.setForeground(MUTED);
		help.setBorder(new EmptyBorder(0, 2, 4, 0));
		drops.add(help);

		MouseAdapter dragHandler = new DragHandler();
		for (Drop.Group group : Drop.Group.values()) {
			FoldSection section = dropSection(group, dragHandler);
			sections.add(section);
			drops.add(section);
		}

		JPanel footer = transparent(new GridLayout(1, 3, 6, 0));
		footer.setBorder(new EmptyBorder(8, 0, 4, 0));
		footer.add(new FlatButton("Show all", "Show every drop", () -> setAll(EnumSet.allOf(Drop.class))));
		footer.add(new FlatButton("Hide all", "Hide all but blood shards", () -> setAll(EnumSet.of(Drop.BLOOD_SHARD))));
		footer.add(new FlatButton("Defaults", "Back to the defaults", () -> setAll(Drop.defaults())));
		drops.add(footer);

		JPanel body = column();
		sessionSection = left(column(caption("SESSION"), sessionCard()));
		body.add(sessionSection);
		dropsSection = left(column(drops.toArray(new JComponent[0])));
		body.add(dropsSection);
		add(body);

		add(caption("ALERTS"));
		JLabel soundHelp = new JLabel("<html><body style='width:160px'>Click Sound, Flash or Popup to turn it on or off. "
			+ "Volume and flash style are in the config.</body></html>");
		soundHelp.setFont(small);
		soundHelp.setForeground(MUTED);
		soundHelp.setBorder(new EmptyBorder(0, 2, 4, 0));
		add(soundHelp);
		add(soundsSection());
	}

	private FoldSection dropSection(Drop.Group group, MouseAdapter dragHandler) {
		List<Drop> drops = new ArrayList<>();
		JPanel grid = transparent(new GridLayout(0, COLUMNS, 3, 3));
		for (Drop drop : Drop.values()) {
			if (drop.group != group) continue;
			drops.add(drop);
			DropCell cell = new DropCell(drop);
			cell.addMouseListener(dragHandler);
			cell.addMouseMotionListener(dragHandler);
			cells.put(drop, cell);
			grid.add(cell);
		}
		return new FoldSection(group.displayName, grid, group.collapsedByDefault,
			() -> shownCount(drops) + " / " + drops.size(), () -> shownCount(drops) > 0);
	}

	private int shownCount(List<Drop> drops) {
		int count = 0;
		for (Drop drop : drops) {
			if (selection.contains(drop)) count++;
		}
		return count;
	}

	private FoldSection soundsSection() {
		JPanel rows = column();
		for (Alert alert : Alert.values()) {
			AlertRow row = new AlertRow(alert);
			alertRows.put(alert, row);
			rows.add(left(row));
		}
		JPanel footer = transparent(new GridLayout(1, 1));
		footer.setBorder(new EmptyBorder(2, 0, 2, 0));
		footer.add(new FlatButton("Reset all alerts", "Put every alert back to its default", () -> {
			int answer = JOptionPane.showConfirmDialog(this, "Put every alert back to its default?",
				"Vyre Watch", JOptionPane.YES_NO_OPTION);
			if (answer == JOptionPane.YES_OPTION) alerter.resetAll();
		}));
		rows.add(left(footer));
		soundsSection = new FoldSection("Alerts", rows, true, () -> alertsOn() + " of " + Alert.values().length + " on", () -> alertsOn() > 0);
		return soundsSection;
	}

	private int alertsOn() {
		Settings settings = plugin.getSettings();
		if (settings == null) return 0;
		int count = 0;
		for (Alert alert : Alert.values()) {
			if (settings.alertOn(alert)) count++;
		}
		return count;
	}

	void showSounds() {
		soundsSection.expand();
		//After the unfold has been laid out, so the bounds are the open ones
		SwingUtilities.invokeLater(() -> soundsSection.scrollRectToVisible(new Rectangle(0, 0, soundsSection.getWidth(), soundsSection.getHeight())));
	}

	void refreshSounds() {
		Settings settings = plugin.getSettings();
		if (settings == null) return;
		for (AlertRow row : alertRows.values()) row.refresh(settings);
		soundsSection.header.repaint();
	}

	private void styleScrollBar() {
		JScrollPane scrollPane = getScrollPane();
		if (scrollPane == null) return;
		scrollPane.setBorder(BorderFactory.createEmptyBorder());
		JScrollBar bar = scrollPane.getVerticalScrollBar();
		bar.setUI(new SlimScrollBarUI());
		bar.setPreferredSize(new Dimension(10, 0));
		bar.setUnitIncrement(16);
		bar.setOpaque(true);
		bar.setBackground(ColorScheme.DARK_GRAY_COLOR);
	}

	private JComponent sessionCard() {
		Card card = new Card();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

		JPanel hero = transparent(new GridLayout(1, 3, 6, 0));
		heroRate = heroValue();
		heroKills = heroValue();
		heroDry = heroValue();
		hero.add(heroTile(heroRate, "KILLS/HR"));
		hero.add(heroTile(heroKills, "KILLS"));
		hero.add(heroTile(heroDry, "DRY"));
		card.add(left(hero));

		card.add(left(divider()));

		JPanel rows = transparent(new GridLayout(0, 2, 4, 3));
		for (String name : ROWS) {
			JLabel label = new JLabel(name);
			label.setFont(small);
			label.setForeground(MUTED);
			JLabel value = new JLabel("-", SwingConstants.RIGHT);
			value.setFont(small);
			value.setForeground(Color.WHITE);
			rows.add(label);
			rows.add(value);
			stats.put(name, value);
		}
		stats.get("Shards").setToolTipText("Your blood shards this session");
		stats.get("Lifetime").setToolTipText("Blood shards / kills on this character");
		stats.get("GP").setToolTipText("<html>Drops you picked up this session.<br>Adamant, rune and dragon gear at alch value, the rest at GE price.<br>Ironman: all at alch value.</html>");
		card.add(left(rows));

		JPanel resets = transparent(new GridLayout(1, 2, 6, 0));
		resets.setBorder(new EmptyBorder(10, 0, 0, 0));
		resets.add(new FlatButton("Reset session", "Restart the session kills, timers and GP", plugin::resetSession));
		resets.add(new FlatButton("Reset dry streak", "Dry streak back to 0", plugin::resetDryStreak));
		card.add(left(resets));
		return card;
	}

	private JLabel heroValue() {
		JLabel value = new JLabel("-", SwingConstants.CENTER);
		value.setFont(FontManager.getRunescapeBoldFont());
		value.setForeground(Color.WHITE);
		return value;
	}

	private JComponent heroTile(JLabel value, String name) {
		JPanel tile = transparent(new BorderLayout(0, 1));
		JLabel label = new JLabel(name, SwingConstants.CENTER);
		label.setFont(caption);
		label.setForeground(MUTED);
		tile.add(value, BorderLayout.CENTER);
		tile.add(label, BorderLayout.SOUTH);
		return tile;
	}

	private JComponent divider() {
		JComponent line = new JComponent() {
			@Override
			protected void paintComponent(Graphics g) {
				g.setColor(DIVIDER);
				g.fillRect(0, getHeight() / 2, getWidth(), 1);
			}
		};
		line.setPreferredSize(new Dimension(0, 17));
		line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 17));
		return line;
	}

	private static JComponent left(JComponent component) {
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		return component;
	}

	private static JPanel transparent(LayoutManager layout) {
		JPanel panel = new JPanel(layout);
		panel.setOpaque(false);
		return panel;
	}

	//A see-through column, its children spaced like the panel's own grid
	private static JPanel column(JComponent... parts) {
		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setOpaque(false);
		for (int i = 0; i < parts.length; i++) {
			if (i > 0) column.add(Box.createVerticalStrut(GRID_GAP));
			column.add(left(parts[i]));
		}
		return column;
	}

	private JLabel caption(String text) {
		JLabel label = new JLabel(text);
		label.setFont(caption);
		label.setForeground(MUTED);
		label.setBorder(new EmptyBorder(8, 2, 2, 0));
		return label;
	}

	@Override
	public void onActivate() {
		updateStats();
		refreshSounds();
		statsTimer.start();
	}

	@Override
	public void onDeactivate() {
		statsTimer.stop();
	}

	private void updateStats() {
		if (!sessionSection.isVisible()) return;
		KillTracker tracker = plugin.getKillTracker();
		Settings settings = plugin.getSettings();
		long now = System.currentTimeMillis();
		long breakMillis = settings.breakMillis;
		int dry = plugin.getKillsSinceShard();

		heroRate.setText(rate(plugin.getKillRate()));
		heroKills.setText(String.valueOf(tracker.getKills()));
		heroDry.setText(String.valueOf(dry));
		heroDry.setForeground(dry >= VyreWatchPlugin.BLOOD_SHARD_RATE ? ACCENT : Color.WHITE);

		set("Kills/hr rolling", rate(tracker.rollingRate(now, settings.rollingMillis)));
		set("Kills/hr active", rate(tracker.activeRate(now, breakMillis)));
		set("Kills/hr session", rate(tracker.sessionRate(now)));
		set("Session time", duration(tracker.getSessionMillis(now)));
		set("Active time", duration(tracker.getActiveMillis(now, breakMillis)));
		long gpPerHour = plugin.getGpPerHour();
		set("GP", String.format("%,d", plugin.getGp()));
		set("GP/hr", gpPerHour < 0 ? "-" : String.format("%,d", gpPerHour));
		set("Shards", String.valueOf(plugin.getSessionShards()));
		set("Last shard", String.format("%d (%.2fx rate)", dry, dry / (double) VyreWatchPlugin.BLOOD_SHARD_RATE));
		set("Lifetime", plugin.getTotalShards() + " / " + plugin.getTotalKills());
		int worn = plugin.getWornRingCharges();
		set("Ring charges", !plugin.isWearingEfaritaysAid() ? "not worn" : worn < 0 ? "?" : String.valueOf(worn));
		set("Spare rings", plugin.getSpareRings() + String.format(" (%,d)", plugin.getTotalRingCharges()));
		set("Potions", potions());
	}

	//Doses of each kind you carry, such as "4 attack, 4 strength"
	private String potions() {
		StringBuilder text = new StringBuilder();
		for (Potion potion : Potion.ALL) {
			int doses = plugin.getPotionDoses(potion);
			if (doses == 0) continue;
			if (text.length() > 0) text.append(", ");
			text.append(doses).append(' ').append(potion.shortName);
		}
		return text.length() == 0 ? "none" : text.toString();
	}

	private void set(String name, String value) {
		stats.get(name).setText(value);
	}

	private static String rate(double rate) {
		return rate <= 0 ? "-" : String.valueOf(Math.round(rate));
	}

	private static String duration(long millis) {
		long s = millis / 1000;
		return String.format("%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
	}

	void refreshDrops(Set<Drop> shown) {
		if (dragShows != null) return;
		selection.clear();
		selection.addAll(shown);
		repaintPicker();
	}

	private void repaintPicker() {
		cells.values().forEach(Component::repaint);
		sections.forEach(s -> s.header.repaint());
	}

	private void setAll(Set<Drop> drops) {
		selection.clear();
		selection.addAll(drops);
		selection.add(Drop.BLOOD_SHARD);
		repaintPicker();
		plugin.setShownDrops(EnumSet.copyOf(selection));
	}

	private void apply(DropCell cell) {
		if (cell.drop.isLocked()) return;
		boolean changed = dragShows ? selection.add(cell.drop) : selection.remove(cell.drop);
		if (changed) {
			cell.repaint();
			sections.forEach(s -> s.header.repaint());
		}
	}

	private DropCell cellAt(MouseEvent e) {
		Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), this);
		Component c = SwingUtilities.getDeepestComponentAt(this, p.x, p.y);
		return c instanceof DropCell ? (DropCell) c : null;
	}

	static Graphics2D smooth(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		return g2;
	}

	private class DragHandler extends MouseAdapter {
		@Override
		public void mousePressed(MouseEvent e) {
			if (!SwingUtilities.isLeftMouseButton(e)) return;
			DropCell cell = cellAt(e);
			if (cell == null) return;
			dragShows = !selection.contains(cell.drop);
			apply(cell);
		}

		@Override
		public void mouseDragged(MouseEvent e) {
			if (dragShows == null) return;
			DropCell cell = cellAt(e);
			if (cell != null) apply(cell);
		}

		@Override
		public void mouseReleased(MouseEvent e) {
			if (dragShows == null) return;
			dragShows = null;
			plugin.setShownDrops(EnumSet.copyOf(selection));
		}

		@Override
		public void mouseEntered(MouseEvent e) {
			if (e.getComponent() instanceof DropCell) ((DropCell) e.getComponent()).setHovered(true);
		}

		@Override
		public void mouseExited(MouseEvent e) {
			if (e.getComponent() instanceof DropCell) ((DropCell) e.getComponent()).setHovered(false);
		}
	}

	private class FoldSection extends JPanel {
		private final String title;
		private final JComponent body;
		private final Supplier<String> trailing;
		private final BooleanSupplier lit;
		final JComponent header;
		private boolean collapsed;

		FoldSection(String title, JComponent body, boolean collapsed, Supplier<String> trailing, BooleanSupplier lit) {
			super(new BorderLayout(0, 4));
			this.title = title;
			this.body = body;
			this.trailing = trailing;
			this.lit = lit;
			this.collapsed = collapsed;
			setOpaque(false);
			setBorder(new EmptyBorder(2, 0, 4, 0));
			//Built after the fields are set, since the header reads them
			header = new FoldHeader();
			add(header, BorderLayout.NORTH);
			add(body, BorderLayout.CENTER);
			body.setVisible(!collapsed);
		}

		void expand() {
			if (collapsed) toggle();
		}

		private void toggle() {
			collapsed = !collapsed;
			body.setVisible(!collapsed);
			header.setToolTipText(collapsedTip());
			header.repaint();
			revalidate();
			VyreWatchPanel.this.revalidate();
		}

		private String collapsedTip() {
			return (collapsed ? "Show " : "Hide ") + title.toLowerCase();
		}

		private class FoldHeader extends JComponent {
			private boolean hovered;

			FoldHeader() {
				setPreferredSize(new Dimension(0, 22));
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				setToolTipText(collapsedTip());
				addMouseListener(new MouseAdapter() {
					@Override
					public void mouseClicked(MouseEvent e) {
						if (SwingUtilities.isLeftMouseButton(e)) toggle();
					}

					@Override
					public void mouseEntered(MouseEvent e) {
						hovered = true;
						repaint();
					}

					@Override
					public void mouseExited(MouseEvent e) {
						hovered = false;
						repaint();
					}
				});
			}

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = smooth(g);
				int h = getHeight();
				if (hovered) {
					g2.setColor(new Color(255, 255, 255, 12));
					g2.fillRoundRect(0, 0, getWidth(), h, CELL_ARC, CELL_ARC);
				}

				//Chevron: points right when folded, down when open
				int cx = 9;
				int cy = h / 2;
				g2.setColor(hovered ? TEXT : MUTED);
				if (collapsed) {
					g2.fillPolygon(new int[]{cx - 2, cx + 2, cx - 2}, new int[]{cy - 4, cy, cy + 4}, 3);
				} else {
					g2.fillPolygon(new int[]{cx - 4, cx + 4, cx}, new int[]{cy - 2, cy - 2, cy + 2}, 3);
				}

				g2.setFont(small);
				FontMetrics metrics = g2.getFontMetrics();
				int baseline = (h + metrics.getAscent() - metrics.getDescent()) / 2;
				g2.setColor(hovered ? Color.WHITE : TEXT);
				g2.drawString(title, 20, baseline);

				String count = trailing.get();
				g2.setColor(lit.getAsBoolean() ? ACCENT : MUTED);
				g2.drawString(count, getWidth() - metrics.stringWidth(count) - 4, baseline);
				g2.dispose();
			}
		}
	}

	private class AlertRow extends JPanel {
		private static final String POPUP_TIP = "<html>Show a desktop notification.<br>"
			+ "Windows hides it while Do not disturb is on, or if Java's notifications are off.</html>";
		private final Alert alert;
		private final JLabel name;
		private final JLabel sound = new JLabel();
		private final FlatButton test;
		private final Chip soundChip;
		private final Chip flashChip;
		private final Chip popupChip;
		private final FlatButton defaultButton;
		private FlatButton choose;

		AlertRow(Alert alert) {
			this.alert = alert;
			setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
			setOpaque(false);
			setBorder(new EmptyBorder(2, 0, 8, 0));

			JPanel top = transparent(new BorderLayout(6, 0));
			name = new JLabel(alert.displayName);
			name.setFont(small);
			name.setForeground(TEXT);
			test = new FlatButton("Test", "Fire this alert now", () -> alerter.test(alert, plugin.getSettings()));
			test.setPreferredSize(new Dimension(44, 22));
			test.setEnabled(false);
			top.add(name, BorderLayout.CENTER);
			top.add(test, BorderLayout.EAST);
			top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
			add(left(top));
			add(gap(4));

			JPanel chips = transparent(new FlowLayout(FlowLayout.LEFT, 4, 0));
			soundChip = new Chip("Sound", "Play a sound", on -> alerter.setSound(alert, on));
			flashChip = new Chip("Flash", "Flash the screen. Click again for only its edges",
				on -> alerter.cycleFlash(alert, plugin.getSettings()));
			popupChip = new Chip("Popup", POPUP_TIP, on -> alerter.setPopup(alert, on));
			chips.add(soundChip);
			chips.add(flashChip);
			chips.add(popupChip);
			chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
			add(left(chips));
			add(gap(4));

			JPanel bottom = transparent(new BorderLayout(6, 0));
			sound.setFont(small);
			sound.setForeground(MUTED);
			JPanel buttons = transparent(new GridLayout(1, 2, 4, 0));
			choose = new FlatButton("Choose", "Pick a .wav from the sounds folder",
				() -> alerter.rescan(() -> SwingUtilities.invokeLater(this::showSoundMenu)));
			defaultButton = new FlatButton("Default", "Back to this alert's own sound", () -> alerter.useDefault(alert));
			buttons.add(choose);
			buttons.add(defaultButton);
			buttons.setPreferredSize(new Dimension(108, 22));
			bottom.add(sound, BorderLayout.CENTER);
			bottom.add(buttons, BorderLayout.EAST);
			bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
			add(left(bottom));
		}

		void refresh(Settings settings) {
			String path = settings.sounds.get(alert);
			boolean on = settings.alertOn(alert);
			name.setForeground(on ? TEXT : MUTED);
			name.setToolTipText(on ? null : "Sound, flash and popup are off");
			test.setEnabled(on);
			soundChip.setOn(path != null);
			boolean flashes = settings.flash.contains(alert);
			flashChip.setOn(flashes);
			flashChip.setText(flashes && settings.edges.contains(alert) ? "Edges" : "Flash");
			popupChip.setOn(settings.popup.contains(alert));
			boolean popups = alerter.popupPossible();
			popupChip.setEnabled(popups);
			popupChip.setToolTipText(popups ? POPUP_TIP : "No system tray, so no popups");
			defaultButton.setEnabled(!Alert.DEFAULT.equals(path));
			if (path == null) {
				sound.setText("No sound");
				sound.setToolTipText(null);
			} else if (Alert.DEFAULT.equals(path)) {
				sound.setText("Built-in sound");
				sound.setToolTipText("Built-in sound");
			} else if (BuiltInSound.isKey(path)) {
				sound.setText("Built-in: " + alert.builtIn(path).label);
				sound.setToolTipText(null);
			} else {
				List<String> files = alerter.getSoundFiles();
				boolean missing = files != null && !files.contains(path);
				sound.setText(missing ? "Missing: " + path : path);
				sound.setToolTipText(missing ? "Missing from the sounds folder" : "From the sounds folder");
			}
		}

		private void showSoundMenu() {
			Settings settings = plugin.getSettings();
			if (settings == null || !choose.isShowing()) return;
			List<String> files = alerter.getSoundFiles();
			String folder = alerter.getFolderPath();
			String current = settings.sounds.get(alert);
			JPopupMenu menu = new JPopupMenu();
			JMenuItem heading = new JMenuItem("Built-in sounds");
			heading.setEnabled(false);
			menu.add(heading);
			BuiltInSound using = current == null ? null : alert.builtIn(current);
			for (BuiltInSound builtIn : BuiltInSound.values()) {
				JCheckBoxMenuItem item = new JCheckBoxMenuItem(builtIn.label, builtIn == using);
				item.addActionListener(e -> alerter.useBuiltIn(alert, builtIn));
				menu.add(item);
			}
			menu.addSeparator();
			if (files != null) {
				for (String file : files) {
					JCheckBoxMenuItem item = new JCheckBoxMenuItem(file, file.equals(current));
					item.addActionListener(e -> alerter.useFile(alert, file));
					menu.add(item);
				}
				if (!files.isEmpty()) menu.addSeparator();
			}
			JMenuItem hint = new JMenuItem(folder == null ? "Could not make the sounds folder" : "Put .wav files in the sounds folder");
			hint.setEnabled(false);
			menu.add(hint);
			if (folder != null) {
				JMenuItem copy = new JMenuItem("Copy folder path");
				copy.setToolTipText(folder);
				copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(folder), null));
				menu.add(copy);
			}
			menu.show(choose, 0, choose.getHeight());
		}
	}

	private static JComponent gap(int height) {
		JPanel gap = new JPanel();
		gap.setOpaque(false);
		gap.setPreferredSize(new Dimension(0, height));
		gap.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		return left(gap);
	}

	private class Chip extends JComponent {
		private static final int HEIGHT = 18;
		private static final int PAD = 6;
		private String text;
		private boolean on;
		private boolean hovered;

		Chip(String text, String tooltip, Consumer<Boolean> change) {
			this.text = text;
			setToolTipText(tooltip);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setPreferredSize(new Dimension(getFontMetrics(small).stringWidth(text) + PAD * 2, HEIGHT));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					if (isEnabled() && SwingUtilities.isLeftMouseButton(e)) change.accept(!on);
				}

				@Override
				public void mouseEntered(MouseEvent e) {
					hovered = isEnabled();
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e) {
					hovered = false;
					repaint();
				}
			});
		}

		void setOn(boolean on) {
			if (this.on == on) return;
			this.on = on;
			repaint();
		}

		void setText(String text) {
			if (this.text.equals(text)) return;
			this.text = text;
			setPreferredSize(new Dimension(getFontMetrics(small).stringWidth(text) + PAD * 2, HEIGHT));
			revalidate();
			repaint();
		}

		//A chip that cannot work is drawn dim and ignores clicks
		@Override
		public void setEnabled(boolean enabled) {
			if (enabled == isEnabled()) return;
			super.setEnabled(enabled);
			setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = smooth(g);
			int w = getWidth();
			int h = getHeight();
			if (!isEnabled()) {
				g2.setColor(DIVIDER);
				g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
				g2.setColor(new Color(MUTED.getRed(), MUTED.getGreen(), MUTED.getBlue(), 110));
			} else if (on) {
				g2.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), hovered ? 70 : 40));
				g2.fillRoundRect(0, 0, w, h, h, h);
				g2.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 170));
				g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
				g2.setColor(Color.WHITE);
			} else {
				g2.setColor(hovered ? CELL_ON : CELL_OFF);
				g2.fillRoundRect(0, 0, w, h, h, h);
				g2.setColor(hovered ? CELL_HOVER_BORDER : DIVIDER);
				g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
				g2.setColor(hovered ? TEXT : MUTED);
			}
			g2.setFont(small);
			FontMetrics metrics = g2.getFontMetrics();
			g2.drawString(text, PAD, (h + metrics.getAscent() - metrics.getDescent()) / 2);
			g2.dispose();
		}
	}

	private class DropCell extends JComponent {
		private final Drop drop;
		private final AsyncBufferedImage image;
		private boolean hovered;

		DropCell(Drop drop) {
			this.drop = drop;
			this.image = itemManager.getImage(drop.iconId);
			image.onLoaded(() -> SwingUtilities.invokeLater(this::repaint));
			setPreferredSize(new Dimension(36, 32));
			setCursor(Cursor.getPredefinedCursor(drop.isLocked() ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
			setToolTipText(drop.displayName + " · " + drop.rarity + (drop.isLocked() ? " · always shown" : ""));
		}

		void setHovered(boolean hovered) {
			this.hovered = hovered;
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			boolean shown = selection.contains(drop);
			Graphics2D g2 = smooth(g);
			int w = getWidth();
			int h = getHeight();
			g2.setColor(shown ? CELL_ON : CELL_OFF);
			g2.fillRoundRect(0, 0, w, h, CELL_ARC, CELL_ARC);

			g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, shown ? 1f : hovered ? 0.5f : 0.28f));
			g2.drawImage(image, (w - image.getWidth()) / 2, (h - image.getHeight()) / 2, null);
			g2.setComposite(AlphaComposite.SrcOver);

			if (shown) {
				g2.setColor(ACCENT);
				g2.drawRoundRect(0, 0, w - 1, h - 1, CELL_ARC, CELL_ARC);
			} else if (hovered) {
				g2.setColor(CELL_HOVER_BORDER);
				g2.drawRoundRect(0, 0, w - 1, h - 1, CELL_ARC, CELL_ARC);
			}
			g2.dispose();
		}
	}

	//Rounded background for grouped content
	private static class Card extends JPanel {
		Card() {
			setOpaque(false);
			setBorder(new EmptyBorder(10, 10, 10, 10));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = smooth(g);
			g2.setColor(CARD);
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), CARD_ARC, CARD_ARC);
			g2.dispose();
		}
	}

	private class FlatButton extends JButton {
		FlatButton(String text, String tooltip, Runnable action) {
			super(text);
			setToolTipText(tooltip);
			setFont(small);
			setForeground(TEXT);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setFocusable(false);
			setOpaque(false);
			setRolloverEnabled(true);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setPreferredSize(new Dimension(0, 26));
			addActionListener(e -> {
				action.run();
				updateStats();
			});
		}

		@Override
		protected void paintComponent(Graphics g) {
			ButtonModel model = getModel();
			Graphics2D g2 = smooth(g);
			g2.setColor(model.isPressed() ? BUTTON_PRESSED : model.isRollover() ? BUTTON_HOVER : BUTTON);
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), CELL_ARC, CELL_ARC);

			g2.setFont(getFont());
			FontMetrics metrics = g2.getFontMetrics();
			String text = getText();
			int x = (getWidth() - metrics.stringWidth(text)) / 2;
			int y = (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2;
			g2.setColor(!isEnabled() ? MUTED : model.isRollover() ? Color.WHITE : TEXT);
			g2.drawString(text, x, y);
			g2.dispose();
		}
	}

	//Thin rounded thumb, no arrow buttons, track blends into the panel
	private static class SlimScrollBarUI extends BasicScrollBarUI {
		@Override
		protected void configureScrollBarColors() {
			thumbColor = THUMB;
			trackColor = ColorScheme.DARK_GRAY_COLOR;
		}

		@Override
		protected JButton createDecreaseButton(int orientation) {
			return zeroButton();
		}

		@Override
		protected JButton createIncreaseButton(int orientation) {
			return zeroButton();
		}

		private static JButton zeroButton() {
			JButton button = new JButton();
			Dimension zero = new Dimension(0, 0);
			button.setPreferredSize(zero);
			button.setMinimumSize(zero);
			button.setMaximumSize(zero);
			return button;
		}

		@Override
		protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
			g.setColor(trackColor);
			g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
		}

		@Override
		protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
			if (bounds.isEmpty() || !scrollbar.isEnabled()) return;
			Graphics2D g2 = smooth(g);
			int width = 6;
			int x = bounds.x + (bounds.width - width) / 2;
			g2.setColor(isThumbRollover() || isDragging ? THUMB_HOVER : thumbColor);
			g2.fillRoundRect(x, bounds.y + 2, width, bounds.height - 4, width, width);
			g2.dispose();
		}
	}
}
