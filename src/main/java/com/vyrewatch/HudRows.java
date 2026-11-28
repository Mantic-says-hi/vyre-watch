package com.vyrewatch;

import javax.inject.Inject;
import javax.inject.Singleton;

import lombok.RequiredArgsConstructor;

import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Singleton
class HudRows {
	enum Kind {
		KILLS,
		DRY,
		AGGRO,
		RING,
		SIP,
		RAMPAGE,
		REGEN,
		GARLIC,
		SLOTS,
		GP,
		LOOT
	}

	@RequiredArgsConstructor
	static class Section {
		final String caption;
		final List<Row> rows;
	}

	@RequiredArgsConstructor
	static class Row {
		final Kind kind;
		final BufferedImage icon;
		final String value;
		final boolean alert;
		//Below zero means the row has no gauge
		final double gauge;
		final String tooltip;
		final Color color;
		//Set while the panel paints, for its tooltip hit test
		Rectangle area;
		//Set on the loot rows, which share a kind, to tell them apart
		Drop drop;

		Row(Kind kind, BufferedImage icon, String value, boolean alert, double gauge, String tooltip) {
			this(kind, icon, value, alert, gauge, tooltip, null);
		}

		Object key() {
			return drop != null ? drop : kind;
		}
	}

	private static final int SPRITE_WIDTH = 36;
	private static final int SPRITE_HEIGHT = 32;
	private static final int STACK_DX = 6;
	private static final int STACK_DY = 2;
	private static final int STACK_EXTRA_HEIGHT = 2;
	private static final int STACK_SLACK_X = 15;
	private static final int STACK_SLACK_Y = 4;
	private static final int[] COIN_PILES = {1, 2, 3, 4, 5, 25, 100, 250, 1000, 10000};
	private static final long[] COIN_PILE_GP = {0, 1_000, 5_000, 10_000, 25_000, 50_000, 100_000, 500_000, 1_000_000, 10_000_000};
	private static final Color GP_YELLOW = new Color(0xFFFF00);
	private static final Color GP_GREEN = new Color(0x00FF80);
	private static final long GP_WHITE_FROM = 100_000;
	private static final long GP_GREEN_FROM = 10_000_000;
	static final int MAX_LOOT_ROWS = 6;

	@RequiredArgsConstructor
	private final class InterfaceSprite {
		private final int id;
		private boolean requested;
		private BufferedImage image;

		BufferedImage get() {
			if (!requested) {
				requested = true;
				spriteManager.getSpriteAsync(id, 0, loaded ->
					image = ImageUtil.resizeCanvas(loaded, SPRITE_WIDTH, Math.max(SPRITE_HEIGHT, loaded.getHeight())));
			}
			return image;
		}
	}

	private final VyreWatchPlugin plugin;
	private final ItemManager itemManager;
	private final SpriteManager spriteManager;
	private final InterfaceSprite retaliateIcon = new InterfaceSprite(SpriteID.CombatAutoretaliate._0);
	private final InterfaceSprite slotsIcon = new InterfaceSprite(SpriteID.SideIcons.INVENTORY);
	private final BufferedImage dryIcon;
	private final BufferedImage ringIcon;
	private final BufferedImage garlicIcon;
	private final BufferedImage regenIcon;
	private final BufferedImage nobleIcon;
	private final BufferedImage battleaxeIcon;
	private final BufferedImage[] potionIcons = new BufferedImage[Potion.ALL.length];
	private int potionIconMask = -1;
	private BufferedImage potionIcon;
	private int weaponIconId = -1;
	private BufferedImage weaponIcon;
	//The GP row shows a pile of coins that grows with the amount
	private int coinsPile = -1;
	private BufferedImage coinsIcon;
	private final Map<Drop, BufferedImage> lootIcons = new EnumMap<>(Drop.class);

	@Inject
	HudRows(VyreWatchPlugin plugin, ItemManager itemManager, SpriteManager spriteManager) {
		this.plugin = plugin;
		this.itemManager = itemManager;
		this.spriteManager = spriteManager;
		dryIcon = itemManager.getImage(ItemID.BLOOD_SHARD);
		ringIcon = itemManager.getImage(VyreWatchPlugin.EFARITAYS_AID);
		garlicIcon = itemManager.getImage(ItemID.GARLIC_COCKTAIL);
		regenIcon = itemManager.getImage(ItemID._4DOSE1PRAYER_REGENERATION);
		nobleIcon = itemManager.getImage(ItemID.VYRELORD_TORSO);
		battleaxeIcon = itemManager.getImage(VyreWatchPlugin.DRAGON_BATTLEAXE);
		for (Potion potion : Potion.ALL) {
			AsyncBufferedImage icon = itemManager.getImage(potion.iconId);
			potionIcons[potion.ordinal()] = icon;
			icon.onLoaded(() -> potionIconMask = -1);
		}
	}

	private static int regenSeconds(int restores) {
		return restores * PrayerDrain.REGEN_TICKS * 6 / 10;
	}

	//Short enough for the panel: 47m, or 1h35 from an hour up
	static String regenTime(int seconds) {
		int minutes = seconds / 60;
		return minutes < 60 ? minutes + "m" : minutes / 60 + "h" + (minutes % 60 < 10 ? "0" : "") + minutes % 60;
	}

	private static String clock(int seconds) {
		return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}

	private BufferedImage potionIcon(int mask) {
		if (mask == potionIconMask) return potionIcon;
		potionIconMask = mask;
		int n = Integer.bitCount(mask);
		if (n <= 1) {
			potionIcon = n == 0 ? null : potionIcons[Integer.numberOfTrailingZeros(mask)];
			return potionIcon;
		}
		int dx = Math.min(STACK_DX, STACK_SLACK_X / (n - 1));
		int dy = Math.min(STACK_DY, STACK_SLACK_Y / (n - 1));
		BufferedImage image = new BufferedImage(SPRITE_WIDTH, SPRITE_HEIGHT + STACK_EXTRA_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		int i = 0;
		for (Potion potion : Potion.ALL) {
			if ((mask & 1 << potion.ordinal()) == 0) continue;
			float step = i++ - (n - 1) / 2f;
			g.drawImage(potionIcons[potion.ordinal()], Math.round(step * dx), Math.round(step * dy) + STACK_EXTRA_HEIGHT / 2, null);
		}
		g.dispose();
		potionIcon = image;
		return image;
	}

	private String drainLine(String action) {
		int ticks = plugin.getTicksUntilDrain();
		if (ticks < 0) return "";
		return ticks == 0 ? "</br>Boost just dropped: best tick to " + action : "</br>Boost drops in " + ticks + " ticks";
	}

	//Whatever is wielded, or a Sun spear when nothing is
	private BufferedImage weaponIcon() {
		int id = plugin.getWeaponId();
		int wanted = id < 0 ? ItemID.SUNSPEAR : id;
		if (wanted != weaponIconId) {
			weaponIconId = wanted;
			weaponIcon = itemManager.getImage(wanted);
		}
		return weaponIcon;
	}

	private BufferedImage coinsIcon(long gp) {
		int pile = coinPile(gp);
		if (pile != coinsPile) {
			coinsPile = pile;
			coinsIcon = itemManager.getImage(ItemID.COINS, pile, false);
		}
		return coinsIcon;
	}

	static int coinPile(long gp) {
		int pile = COIN_PILES[0];
		for (int i = 0; i < COIN_PILES.length; i++) {
			if (gp >= COIN_PILE_GP[i]) pile = COIN_PILES[i];
		}
		return pile;
	}

	static String gpText(long gp) {
		if (gp < GP_WHITE_FROM) return String.valueOf(gp);
		return gp < GP_GREEN_FROM ? gp / 1000 + "K" : gp / 1_000_000 + "M";
	}

	static Color gpColor(long gp) {
		return gp < GP_WHITE_FROM ? GP_YELLOW : gp < GP_GREEN_FROM ? Color.WHITE : GP_GREEN;
	}

	//Client thread only
	List<Section> build(Settings settings) {
		List<Row> combat = new ArrayList<>(3);
		if (settings.showKillsRow) {
			double rate = plugin.getKillRate();
			combat.add(new Row(Kind.KILLS, weaponIcon(), rate <= 0 ? "-" : String.valueOf(Math.round(rate)), false, -1,
				"Kills/hr (" + settings.rateMode + ")</br>Session kills: " + plugin.getKillTracker().getKills()));
		}
		if (settings.showDryRow) {
			int dry = plugin.getKillsSinceShard();
			int rate = VyreWatchPlugin.BLOOD_SHARD_RATE;
			//Going dry is not something to act on, so the row never alerts
			combat.add(new Row(Kind.DRY, dryIcon, String.valueOf(dry), false, Math.min(1, dry / (double) rate),
				String.format("Last shard: %d (%.2fx rate)</br>Lifetime: %d/%d",
					dry, dry / (double) rate, plugin.getTotalShards(), plugin.getTotalKills())));
		}
		boolean robes = !plugin.isBloodMoonRisen() && plugin.isWearingVyreNoble();
		boolean retaliateOff = plugin.isAutoRetaliateOff();
		if (settings.showNotFighting && (robes || retaliateOff)) {
			String tooltip = robes ? "Vyre noble clothing on</br>Sentinels won't attack you" : "Auto retaliate is off</br>You won't fight back";
			if (robes && retaliateOff) tooltip += "</br>Auto retaliate is off too";
			combat.add(new Row(Kind.AGGRO, robes ? nobleIcon : retaliateIcon.get(), robes ? "ROBES" : "RETAL", true, -1, tooltip));
		}

		List<Row> supplies = new ArrayList<>(5);
		boolean wearing = plugin.isWearingEfaritaysAid();
		if (settings.showRingRow && (wearing || plugin.getSpareRings() > 0)) {
			int charges = plugin.getWornRingCharges();
			String value = !wearing ? "EQUIP" : charges < 0 ? "CHECK" : String.valueOf(charges);
			double gauge = wearing && charges >= 0 ? charges / (double) VyreWatchPlugin.RING_MAX_CHARGES : -1;
			String worn = !wearing ? "No ring worn: put on a spare"
				: charges < 0 ? "Charges unknown: check the ring"
				: "Worn ring: " + charges + " charges";
			//Not worn, unknown or nearly gone all want a click, so they all alert
			supplies.add(new Row(Kind.RING, ringIcon, value, !wearing || charges < 0 || plugin.isRingLow(), gauge,
				worn + "</br>Spare rings: " + plugin.getSpareRings() + "</br>Total charges: " + String.format("%,d", plugin.getTotalRingCharges())));
		}
		if (settings.showSipRow && plugin.getSipDoses() > 0) {
			int boost = plugin.getSipBoost();
			boolean due = plugin.isSipDue();
			boolean paced = plugin.isPacingSips();
			String value = due ? "SIP" : paced ? String.valueOf(plugin.getHitsUntilSip()) : "+" + boost;
			double gauge = -1;
			int span = plugin.getSipDoseSpan();
			if (paced && span > 0) gauge = Math.min(1, plugin.getHitsUntilSip() / (double) span);
			boolean both = plugin.getAttackDoses() > 0 && plugin.getStrengthDoses() > 0;
			String stat = both ? "boost" : plugin.getStrengthDoses() > 0 ? "Strength" : "Attack";
			StringBuilder tooltip = new StringBuilder(paced ? plugin.isBehindPace() ? "Sip now: boost is below the pace" : "Next sip in " + plugin.getHitsUntilSip() + " hits"
				: "Sip at +" + settings.resipAtBoost + " " + stat);
			if (paced) tooltip.append("</br>Pace keeps the boost at +").append(plugin.getLowestPacedBoost()).append(" or more");
			for (Potion potion : Potion.ALL) {
				int doses = plugin.getPotionDoses(potion);
				if (doses > 0) tooltip.append("</br>").append(potion.label).append(": ").append(doses).append(doses == 1 ? " dose" : " doses");
			}
			if (both) {
				tooltip.append("</br>Attack boost: +").append(plugin.getAttackBoost()).append(", Strength boost: +").append(plugin.getStrengthBoost());
			} else {
				tooltip.append("</br>").append(stat).append(" boost: +").append(boost);
			}
			tooltip.append(drainLine("sip"));
			supplies.add(new Row(Kind.SIP, potionIcon(plugin.getPotionMask()), value, due, gauge, tooltip.toString()));
		}
		if (settings.showSipRow && plugin.isUsingDragonBattleaxe()) {
			int boost = plugin.getStrengthBoost();
			int energy = plugin.getSpecEnergy();
			boolean ready = plugin.isRampageReady();
			String tooltip = ready ? "Rampage now: Strength boost is +" + boost
				: plugin.isRampageWanted() ? "Rampage when your spec is full"
				: "Rampage at +" + settings.resipAtBoost + " Strength";
			tooltip += "</br>Special attack: " + energy / 10 + "%</br>Strength boost: +" + boost + drainLine("spec");
			supplies.add(new Row(Kind.RAMPAGE, battleaxeIcon, ready ? "SPEC" : "+" + boost, ready, energy / 1000.0, tooltip));
		}
		int regenDoses = plugin.getRegenDoses();
		int regenRestores = plugin.getRegenRestores();
		if (settings.showRegenRow && (regenDoses > 0 || regenRestores > 0)) {
			boolean due = plugin.isRegenSipDue();
			int perDose = PrayerDrain.REGEN_DOSE_RESTORES;
			int seconds = regenSeconds(regenRestores + regenDoses * perDose);
			String tooltip = (due ? "Sip prayer regeneration" : "Prayer regeneration lasts " + regenTime(seconds))
				+ "</br>This sip: " + (regenRestores > 0 ? clock(regenSeconds(regenRestores)) + " left" : "run out")
				+ "</br>Doses: " + regenDoses;
			supplies.add(new Row(Kind.REGEN, regenIcon, due ? "SIP" : regenTime(seconds), due, Math.min(1, regenRestores / (double) perDose), tooltip));
		}
		if (settings.showGarlicRow && plugin.isBloodMoonRisen() && !plugin.isHasGarlicCocktail()) supplies.add(new Row(Kind.GARLIC, garlicIcon, "NEED", true, -1, "No garlic cocktail"));
		//The gauge fills as the inventory does
		if (settings.showFreeSlots) {
			int free = plugin.getFreeSlots();
			int size = VyreWatchPlugin.INVENTORY_SIZE;
			supplies.add(new Row(Kind.SLOTS, slotsIcon.get(), String.valueOf(free), plugin.isSlotsLow(), (size - free) / (double) size,
				"Free slots: " + free + (settings.bankOnSlots ? "</br>Bank at " + settings.bankAtSlots + " free" : "")));
		}

		List<Section> sections = new ArrayList<>(3);
		if (!combat.isEmpty()) sections.add(new Section("COMBAT", combat));
		if (!supplies.isEmpty()) sections.add(new Section("SUPPLIES", supplies));
		if (settings.showGpRow) {
			long gp = plugin.getGp();
			long rate = plugin.getGpPerHour();
			List<Row> gold = new ArrayList<>(1);
			gold.add(new Row(Kind.GP, coinsIcon(gp), gpText(gp), false, -1,
				String.format("GP from drops picked up: %,d</br>GP/hr: %s", gp, rate < 0 ? "-" : String.format("%,d", rate)), gpColor(gp)));
			sections.add(new Section("GP", gold));
		}
		return sections;
	}

	List<Row> loot(Settings settings) {
		if (!settings.showLootRow) return Collections.emptyList();
		List<VyreWatchPlugin.Loot> loot = plugin.getGroundLoot();
		if (loot.isEmpty()) return Collections.emptyList();
		int shown = Math.min(MAX_LOOT_ROWS, loot.size());
		List<Row> rows = new ArrayList<>(shown);
		for (VyreWatchPlugin.Loot item : loot.subList(0, shown)) {
			BufferedImage icon = lootIcons.computeIfAbsent(item.drop, drop -> itemManager.getImage(drop.iconId));
			Row row = new Row(Kind.LOOT, icon, gpText(item.quantity), false, -1,
				String.format("%s x %,d on the ground</br>Worth %,d GP", item.drop.displayName, item.quantity, item.value));
			row.drop = item.drop;
			rows.add(row);
		}
		return rows;
	}

	//How many drops on the ground loot() left out
	int lootOverflow() {
		return Math.max(0, plugin.getGroundLoot().size() - MAX_LOOT_ROWS);
	}
}
