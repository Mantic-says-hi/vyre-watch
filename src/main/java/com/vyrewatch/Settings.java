package com.vyrewatch;

import net.runelite.api.Constants;
import net.runelite.client.config.FlashNotification;
import net.runelite.client.util.ColorUtil;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;

final class Settings {
	private static final int FILL_ALPHA = 70;

	final boolean hideNpcs;
	final boolean hideNpcHealthBars;
	final boolean hideTerrain;
	final boolean hideScenery;
	final boolean customSky;
	final int skyRgb;
	final boolean hideDrops;
	final Set<Drop> shownDrops;
	final boolean hidePlayers;
	final boolean hideFriends;
	final boolean outlinePlayers;
	final Color playerOutlineColor;
	final int playerOutlineWidth;

	final boolean showKillsRow;
	final VyreWatchConfig.RateMode rateMode;
	final long rollingMillis;
	final long breakMillis;
	final boolean showDryRow;
	final boolean showRingRow;
	final boolean showSipRow;
	final boolean showRegenRow;
	final boolean showGarlicRow;
	final boolean showNotFighting;
	final boolean showFreeSlots;
	final boolean showGpRow;
	final boolean showLootRow;
	final int bankAtSlots;
	//The bank is outlined at all, and whether or not it is time to bank
	final boolean outlineBank;
	final boolean alwaysOutlineBank;
	final boolean bankOnSlots;
	final boolean bankOnSupplies;
	final boolean horizontalPanel;
	//The rows as RuneLite infoboxes instead of the panel
	final boolean infoBoxes;

	final boolean pacedSips;
	final int resipAtBoost;
	final boolean highlightPotions;
	final VyreWatchConfig.LabelPosition potionLabelPosition;
	final Color sipColor;
	final Color sipFill;

	final boolean highlightRings;
	final int ringWarnCharges;
	final VyreWatchConfig.LabelPosition ringLabelPosition;
	final Color ringColor;
	final Color ringFill;

	final boolean showPrayerTimer;
	final int prayAtSeconds;
	final Color altarColor;
	//The altar hull fill and the badge fill while it is time to pray
	final Color prayerHullFill;
	final Color prayerBadgeFill;
	//A prayer regeneration potion's tint while it is time to sip one
	final Color prayerFill;

	final boolean warnMeleePrayer;
	final Color meleePrayerColor;

	final boolean highlightSpecOrb;
	final Color specColor;

	final boolean showSpots;
	final boolean showGuide;
	final boolean stillSpots;
	final Color spotColor;
	final Color onSpotColor;

	final EnumMap<Alert, String> sounds = new EnumMap<>(Alert.class);
	//The alerts whose flash and popup switches are on
	final Set<Alert> flash = EnumSet.noneOf(Alert.class);
	//Those of them that flash only the edges of the game
	final Set<Alert> edges;
	final Set<Alert> popup = EnumSet.noneOf(Alert.class);
	final int soundVolume;
	final FlashNotification flashStyle;
	final int flashAlpha;
	final Color lowHpColor;
	final Color idleColor;
	final boolean tickNotifications;
	final Color shardColor;
	//A drop worth this much or more is a valuable one; 0 for none
	final int lootValue;
	final Color lootColor;
	final boolean loopShard;
	final int lowHpAt;
	//The idle alert's wait, in game ticks
	final int idleTicks;
	final boolean muteSentinels;

	Settings(VyreWatchConfig config) {
		hideNpcs = config.hideNpcs();
		hideNpcHealthBars = config.hideNpcHealthBars();
		hideTerrain = config.hideTerrain();
		hideScenery = config.hideScenery();
		customSky = config.customSky();
		skyRgb = config.skyColor().getRGB() & 0xFFFFFF;
		hideDrops = config.hideDrops();
		shownDrops = Drop.parse(config.shownDrops());
		hidePlayers = config.hidePlayers();
		hideFriends = config.hideFriends();
		outlinePlayers = config.outlinePlayers();
		playerOutlineColor = config.playerOutlineColor();
		playerOutlineWidth = config.playerOutlineWidth();

		showKillsRow = config.showKills();
		rateMode = config.rateMode();
		rollingMillis = config.rollingMinutes() * 60_000L;
		breakMillis = config.breakMinutes() * 60_000L;
		showDryRow = config.showDryStreak();
		showRingRow = config.showRing();
		showSipRow = config.showSip();
		showRegenRow = config.showRegen();
		showGarlicRow = config.showGarlic();
		showNotFighting = config.showNotFighting();
		showFreeSlots = config.showFreeSlots();
		showGpRow = config.showGp();
		showLootRow = config.showGroundLoot();
		bankAtSlots = config.bankAtSlots();
		outlineBank = config.bankOutline() != VyreWatchConfig.BankOutline.NEVER;
		alwaysOutlineBank = config.bankOutline() == VyreWatchConfig.BankOutline.ALWAYS;
		bankOnSlots = config.bankOnSlots();
		bankOnSupplies = config.bankOnSupplies();
		VyreWatchConfig.PanelLayout layout = config.layout();
		horizontalPanel = layout == VyreWatchConfig.PanelLayout.HORIZONTAL;
		infoBoxes = layout == VyreWatchConfig.PanelLayout.INFOBOXES;

		pacedSips = config.sipMode() == VyreWatchConfig.SipMode.PACED;
		resipAtBoost = config.resipAtBoost();
		highlightPotions = config.highlightPotions();
		potionLabelPosition = config.potionLabelPosition();
		sipColor = config.sipColor();
		sipFill = ColorUtil.colorWithAlpha(sipColor, FILL_ALPHA);

		highlightRings = config.highlightRings();
		ringWarnCharges = config.ringWarnCharges();
		ringLabelPosition = config.ringLabelPosition();
		ringColor = config.ringColor();
		ringFill = ColorUtil.colorWithAlpha(ringColor, FILL_ALPHA);

		showPrayerTimer = config.showPrayerTimer();
		prayAtSeconds = config.prayAtSeconds();
		altarColor = config.altarColor();
		prayerHullFill = ColorUtil.colorWithAlpha(altarColor, 50);
		prayerFill = ColorUtil.colorWithAlpha(altarColor, FILL_ALPHA);
		prayerBadgeFill = blend(AltarOverlay.BADGE_FILL, altarColor);

		warnMeleePrayer = config.warnMeleePrayer();
		meleePrayerColor = config.meleePrayerColor();
		highlightSpecOrb = config.highlightSpecOrb();
		specColor = config.specColor();

		showSpots = config.showSpots();
		showGuide = config.showGuide();
		stillSpots = config.disableSpotAnimations();
		spotColor = config.spotColor();
		onSpotColor = config.onSpotColor();

		for (Alert alert : Alert.values()) {
			String sound = alert.soundOf(config);
			if (sound != null) sounds.put(alert, sound);
			if (alert.flashOf(config)) flash.add(alert);
			if (alert.popupOf(config)) popup.add(alert);
		}
		edges = Alert.edges(config.edgeFlash());
		soundVolume = config.soundVolume();
		flashStyle = config.flashStyle().flash;
		flashAlpha = config.flashOpacity() * 255 / 100;
		lowHpColor = config.lowHpColor();
		idleColor = config.idleColor();
		tickNotifications = alertOn(Alert.RING) || alertOn(Alert.BANK) || alertOn(Alert.SIP) || alertOn(Alert.PRAY)
			|| alertOn(Alert.MELEE) || alertOn(Alert.HP) || alertOn(Alert.IDLE);
		shardColor = config.shardColor();
		lootValue = config.lootValue();
		lootColor = config.lootColor();
		loopShard = config.loopShard();
		lowHpAt = config.lowHpAt();
		idleTicks = config.idleSeconds() * 1000 / Constants.GAME_TICK_LENGTH;
		muteSentinels = config.muteSentinels();
	}

	Color flashColor(Alert alert) {
		Color colour;
		switch (alert) {
			case SHARD: case OTHER: case YOINK: colour = shardColor; break;
			case LOOT: colour = lootColor; break;
			case RING: colour = ringColor; break;
			case BANK: case SIP: colour = sipColor; break;
			case PRAY: colour = altarColor; break;
			case MELEE: colour = meleePrayerColor; break;
			case HP: colour = lowHpColor; break;
			default: colour = idleColor; break;
		}
		return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), flashAlpha);
	}

	Color rowColor(HudRows.Kind kind) {
		switch (kind) {
			case RING: return ringColor;
			case REGEN: return altarColor;
			case RAMPAGE: return specColor;
			case AGGRO: case GARLIC: return idleColor;
			default: return sipColor;
		}
	}

	//An alert does something when any of its sound, flash and popup is on
	boolean alertOn(Alert alert) {
		return sounds.containsKey(alert) || flash.contains(alert) || popup.contains(alert);
	}

	//Three parts base to one part tint, keeping the base's alpha
	static Color blend(Color base, Color tint) {
		return new Color((base.getRed() * 3 + tint.getRed()) / 4, (base.getGreen() * 3 + tint.getGreen()) / 4,
			(base.getBlue() * 3 + tint.getBlue()) / 4, base.getAlpha());
	}
}
