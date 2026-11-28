package com.vyrewatch;

import lombok.RequiredArgsConstructor;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.FlashNotification;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

import java.awt.Color;

@ConfigGroup(VyreWatchConfig.GROUP)
public interface VyreWatchConfig extends Config {
	String GROUP = "vyrewatch";
	String SHOWN_DROPS = "shownDrops";
	Color DEFAULT_HIGHLIGHT = new Color(255, 140, 40);
	Color DEFAULT_SIP = new Color(0x4DE459);
	Color DEFAULT_RING = new Color(244, 43, 149);
	Color DEFAULT_ALTAR = new Color(240, 247, 129);
	Color DEFAULT_MELEE_PRAYER = new Color(135, 54, 247);
	Color DEFAULT_ON_SPOT = new Color(70, 215, 140);
	Color DEFAULT_SHARD = new Color(230, 46, 66);
	Color DEFAULT_LOOT = new Color(64, 200, 255);
	//A quiet grey, so other players never read as one of the alerts
	Color DEFAULT_PLAYER_OUTLINE = new Color(200, 200, 210, 150);
	//Neither near the shard's red nor the orange of the highlights
	Color DEFAULT_LOW_HP = new Color(0x992300);
	Color DEFAULT_IDLE = new Color(235, 235, 245);

	@RequiredArgsConstructor
	enum RateMode {
		SESSION("Whole session"),
		ACTIVE("Active time"),
		ROLLING("Rolling window");

		private final String name;

		@Override
		public String toString() {
			return name;
		}
	}

	@RequiredArgsConstructor
	enum PanelLayout {
		HORIZONTAL("Horizontal"),
		VERTICAL("Vertical"),
		INFOBOXES("RuneLite infoboxes");

		private final String name;

		@Override
		public String toString() {
			return name;
		}
	}

	@RequiredArgsConstructor
	enum BankOutline {
		NEVER("Never"),
		DUE("When it's time to bank"),
		ALWAYS("Always");

		private final String name;

		@Override
		public String toString() {
			return name;
		}
	}

	@RequiredArgsConstructor
	enum SipMode {
		PACED("Pace to ring charges"),
		BOOST("Re-sip at level");

		private final String name;

		@Override
		public String toString() {
			return name;
		}
	}

	@RequiredArgsConstructor
	enum LabelPosition {
		CENTRE("Middle"),
		TOP_LEFT("Top left"),
		TOP_RIGHT("Top right"),
		BOTTOM_LEFT("Bottom left"),
		BOTTOM_RIGHT("Bottom right");

		private final String name;

		@Override
		public String toString() {
			return name;
		}
	}

	@ConfigSection(name = "Hiding", description = "What is hidden or muted in Darkmeyer.", position = 1)
	String SECTION_HIDING = "hiding";

	@ConfigSection(name = "Panel", description = "The rows of the in-game panel.", position = 2)
	String SECTION_PANEL = "panel";

	@ConfigSection(name = "Potions", description = "When to sip.", position = 3)
	String SECTION_SIP = "sip";

	@ConfigSection(name = "Efaritay's aid", description = "Ring reminders.", position = 4)
	String SECTION_RING = "ring";

	@ConfigSection(name = "Prayer", description = "Prayer timer on the altar.", position = 5)
	String SECTION_PRAYER = "prayer";

	@ConfigSection(name = "Special attack", description = "Special attack reminder.", position = 6)
	String SECTION_SPEC = "spec";

	@ConfigSection(name = "Bank", description = "When to bank, and the bank outline.", position = 7)
	String SECTION_BANK = "bank";

	@ConfigSection(name = "Standing spots", description = "The two tiles to fight from.", position = 8)
	String SECTION_SPOTS = "spots";

	@ConfigSection(name = "Alerts", description = "Sound, flash and popup are set per alert in the side panel.", position = 9)
	String SECTION_NOTIFY = "notify";
	String SOUND_VOLUME = "soundVolume";
	String OPEN_ALERTS = "openAlerts";
	String FLASH_STYLE = "flashStyle";
	String FLASH_OPACITY = "flashOpacity";
	String EDGE_FLASH = "edgeFlash";
	//Leads the name of a setting that belongs to the one above it
	String SUB = " ↳ ";

	@ConfigItem(section = SECTION_HIDING, keyName = "hideNpcs", name = "Hide NPCs", position = 1,
		description = "Hide all NPCs but the sentinels you can fight.")
	default boolean hideNpcs() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "hideNpcHealthBars", name = SUB + "Hide their health bars", position = 2,
		description = "Hide their health bars and overhead text too.")
	default boolean hideNpcHealthBars() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "hidePlayers", name = "Hide other players", position = 3,
		description = "Hide everyone but you.")
	default boolean hidePlayers() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "hideFriends", name = SUB + "Hide friends and clan", position = 4,
		description = "Hide your friends and clan mates too.")
	default boolean hideFriends() { return false; }

	@ConfigItem(section = SECTION_HIDING, keyName = "outlinePlayers", name = "Outline other players", position = 5,
		description = "Outline the other players, even while hidden.")
	default boolean outlinePlayers() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "playerOutlineColor", name = SUB + "Colour", position = 6,
		description = "Colour of the player outline.")
	@Alpha
	default Color playerOutlineColor() { return DEFAULT_PLAYER_OUTLINE; }

	@ConfigItem(section = SECTION_HIDING, keyName = "playerOutlineWidth", name = SUB + "Width", position = 7,
		description = "Thickness of the player outline.")
	@Range(min = 1, max = 10)
	@Units(Units.PIXELS)
	default int playerOutlineWidth() { return 1; }

	@ConfigItem(section = SECTION_HIDING, keyName = "hideTerrain", name = "Hide terrain", position = 8,
		description = "Hide the ground. Needs the GPU plugin.")
	default boolean hideTerrain() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "hideScenery", name = "Hide scenery", position = 9,
		description = "Hide all but the bank, altar and doors. Needs the GPU plugin.")
	default boolean hideScenery() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "customSky", name = "Custom sky colour", position = 10,
		description = "Use the sky colour below.")
	default boolean customSky() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "skyColor", name = SUB + "Colour", position = 11,
		description = "Sky colour in Darkmeyer.")
	//A dark warm grey: a light backdrop was too bright for testers
	default Color skyColor() { return new Color(0x594C44); }

	@ConfigItem(section = SECTION_HIDING, keyName = "hideDrops", name = "Hide unselected drops", position = 12,
		description = "Hide drops you didn't pick in the side panel.")
	default boolean hideDrops() { return true; }

	@ConfigItem(section = SECTION_HIDING, keyName = "muteSentinels", name = "Mute sentinels", position = 13,
		description = "Mute their attack, hit and death sounds.")
	default boolean muteSentinels() { return true; }

	@ConfigItem(keyName = SHOWN_DROPS, name = "", description = "", hidden = true)
	default String shownDrops() { return Drop.defaultKeys(); }

	@ConfigItem(section = SECTION_PANEL, keyName = "layout", name = "Layout", position = 1,
		description = "A strip, a column, or RuneLite infoboxes.")
	default PanelLayout layout() { return PanelLayout.HORIZONTAL; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showKills", name = "Kills per hour", position = 2,
		description = "Show your kills per hour.")
	default boolean showKills() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "rateMode", name = SUB + "Mode", position = 3,
		description = "Whole session, active time only, or the last few minutes.")
	default RateMode rateMode() { return RateMode.ROLLING; }

	@ConfigItem(section = SECTION_PANEL, keyName = "rollingMinutes", name = SUB + "Rolling window", position = 4,
		description = "Minutes counted in Rolling window mode.")
	@Range(min = 1, max = 120)
	@Units(Units.MINUTES)
	default int rollingMinutes() { return 15; }

	@ConfigItem(section = SECTION_PANEL, keyName = "breakMinutes", name = SUB + "Break threshold", position = 5,
		description = "A longer gap between kills counts as a break.")
	@Range(min = 1, max = 60)
	@Units(Units.MINUTES)
	default int breakMinutes() { return 5; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showDryStreak", name = "Dry streak", position = 6,
		description = "Show kills since your last blood shard.")
	default boolean showDryStreak() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showNotFighting", name = "Not fighting", position = 7,
		description = "Warn when sentinels won't attack you or auto retaliate is off.")
	default boolean showNotFighting() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showRing", name = "Ring charges", position = 8,
		description = "Show the charges left on your ring.")
	default boolean showRing() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showSip", name = "Next sip", position = 9,
		description = "Show hits until your next sip.")
	default boolean showSip() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showRegen", name = "Prayer regeneration", position = 10,
		description = "Show how long your prayer regeneration doses will last.")
	default boolean showRegen() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showGarlic", name = "Missing garlic", position = 11,
		description = "Warn when you have no garlic cocktail.")
	default boolean showGarlic() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showFreeSlots", name = "Free slots", position = 12,
		description = "Show your free inventory slots.")
	default boolean showFreeSlots() { return false; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showGp", name = "GP", position = 13,
		description = "Show GP from drops you picked up.")
	default boolean showGp() { return true; }

	@ConfigItem(section = SECTION_PANEL, keyName = "showGroundLoot", name = "Loot on the ground", position = 14,
		description = "Show the picked drops lying on the ground.")
	default boolean showGroundLoot() { return true; }

	@ConfigItem(section = SECTION_SIP, keyName = "sipMode", name = "Sip timing", position = 1,
		description = "Spread doses over your ring charges, or sip at a boost level.")
	default SipMode sipMode() { return SipMode.PACED; }

	@ConfigItem(section = SECTION_SIP, keyName = "resipAtBoost", name = SUB + "Re-sip boost level", position = 2,
		description = "Sip when your boost falls to this.")
	@Range(min = 0, max = 25)
	default int resipAtBoost() { return 7; }

	@ConfigItem(section = SECTION_SIP, keyName = "highlightPotions", name = "Highlight potions", position = 3,
		description = "Outline your potions when it's time to sip.")
	default boolean highlightPotions() { return true; }

	@ConfigItem(section = SECTION_SIP, keyName = "sipColor", name = SUB + "Colour", position = 4,
		description = "Colour of the potion highlight.")
	default Color sipColor() { return DEFAULT_SIP; }

	@ConfigItem(section = SECTION_SIP, keyName = "potionLabelPosition", name = SUB + "Number position", position = 5,
		description = "Where the number sits on a highlighted potion.")
	default LabelPosition potionLabelPosition() { return LabelPosition.CENTRE; }

	@ConfigItem(section = SECTION_RING, keyName = "highlightRings", name = "Highlight spare rings", position = 1,
		description = "Outline your spare rings when you need a new one.")
	default boolean highlightRings() { return true; }

	@ConfigItem(section = SECTION_RING, keyName = "ringColor", name = SUB + "Colour", position = 2,
		description = "Colour of the ring highlight.")
	default Color ringColor() { return DEFAULT_RING; }

	@ConfigItem(section = SECTION_RING, keyName = "ringLabelPosition", name = SUB + "Number position", position = 3,
		description = "Where the number sits on a highlighted ring.")
	default LabelPosition ringLabelPosition() { return LabelPosition.TOP_LEFT; }

	@ConfigItem(section = SECTION_RING, keyName = "ringWarnCharges", name = "Warn at charges", position = 4,
		description = "Warn at this many charges or fewer.")
	@Range(min = 0, max = 200)
	default int ringWarnCharges() { return 5; }

	@ConfigItem(section = SECTION_PRAYER, keyName = "showPrayerTimer", name = "Prayer timer", position = 1,
		description = "Show your prayer time left above the altar.")
	default boolean showPrayerTimer() { return true; }

	@ConfigItem(section = SECTION_PRAYER, keyName = "prayAtSeconds", name = SUB + "Pray at", position = 2,
		description = "Pray with this much time left.")
	@Range(min = 0, max = 600)
	@Units(Units.SECONDS)
	default int prayAtSeconds() { return 135; }

	@ConfigItem(section = SECTION_PRAYER, keyName = "altarColor", name = SUB + "Altar colour", position = 3,
		description = "Colour of the altar highlight.")
	default Color altarColor() { return DEFAULT_ALTAR; }

	@ConfigItem(section = SECTION_PRAYER, keyName = "warnMeleePrayer", name = "Melee prayer warning", position = 4,
		description = "Highlight Protect from Melee while it's off.")
	default boolean warnMeleePrayer() { return true; }

	@ConfigItem(section = SECTION_PRAYER, keyName = "meleePrayerColor", name = SUB + "Colour", position = 5,
		description = "Colour of that highlight.")
	default Color meleePrayerColor() { return DEFAULT_MELEE_PRAYER; }

	@ConfigItem(section = SECTION_SPEC, keyName = "highlightSpecOrb", name = "Highlight spec orb", position = 1,
		description = "Light the spec orb when a special is ready.")
	default boolean highlightSpecOrb() { return true; }

	@ConfigItem(section = SECTION_SPEC, keyName = "specColor", name = SUB + "Colour", position = 2,
		description = "Colour of the orb highlight.")
	default Color specColor() { return DEFAULT_HIGHLIGHT; }

	@ConfigItem(section = SECTION_BANK, keyName = "bankOutline", name = "Outline the bank", position = 1,
		description = "Outline the bank booths and deposit box.")
	default BankOutline bankOutline() { return BankOutline.DUE; }

	@ConfigItem(section = SECTION_BANK, keyName = "bankOnSlots", name = "Bank when slots run low", position = 2,
		description = "Time to bank once your inventory is nearly full.")
	default boolean bankOnSlots() { return false; }

	@ConfigItem(section = SECTION_BANK, keyName = "bankAtSlots", name = SUB + "Free slots", position = 3,
		description = "Bank at this many free slots or fewer.")
	@Range(min = 0, max = 27)
	default int bankAtSlots() { return 2; }

	@ConfigItem(section = SECTION_BANK, keyName = "bankOnSupplies", name = "Bank when out of supplies", position = 4,
		description = "Time to bank once your rings, potions or prayer regeneration run out.")
	default boolean bankOnSupplies() { return true; }

	@ConfigItem(section = SECTION_SPOTS, keyName = "showSpots", name = "Mark standing spots", position = 1,
		description = "Mark the two tiles to fight from.")
	default boolean showSpots() { return true; }

	@ConfigItem(section = SECTION_SPOTS, keyName = "spotColor", name = SUB + "Colour", position = 2,
		description = "Colour of a spot you are not on.")
	default Color spotColor() { return DEFAULT_HIGHLIGHT; }

	@ConfigItem(section = SECTION_SPOTS, keyName = "onSpotColor", name = SUB + "On spot colour", position = 3,
		description = "Colour of the spot you are on.")
	default Color onSpotColor() { return DEFAULT_ON_SPOT; }

	@ConfigItem(section = SECTION_SPOTS, keyName = "showGuide", name = "Guide to a spot", position = 4,
		description = "Point the way to a spot when you're far from one.")
	default boolean showGuide() { return true; }

	@ConfigItem(section = SECTION_SPOTS, keyName = "disableSpotAnimations", name = "Disable animations", position = 5,
		description = "Keep the spots and the guide still.")
	default boolean disableSpotAnimations() { return false; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = OPEN_ALERTS, name = "Go to alert settings", position = 1,
		description = "Tick to open the side panel's alert rows.")
	default boolean openAlerts() { return false; }

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(section = SECTION_NOTIFY, keyName = SOUND_VOLUME, name = "Sound volume", position = 2,
		description = "Volume of every alert sound.")
	default int soundVolume() { return 100; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = "loopShard", name = "Repeat shard sound", position = 3,
		description = "Repeat until you pick the shard up.")
	default boolean loopShard() { return true; }

	//Twice a sentinel's max hit of 17
	@ConfigItem(section = SECTION_NOTIFY, keyName = "lowHpAt", name = "Low HP at", position = 4,
		description = "Alert at this many hitpoints or fewer.")
	@Range(min = 1, max = 99)
	default int lowHpAt() { return 34; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = "lowHpColor", name = SUB + "Colour", position = 5,
		description = "Colour of the low HP flash.")
	default Color lowHpColor() { return DEFAULT_LOW_HP; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = "idleSeconds", name = "Idle after", position = 6,
		description = "Alert after this long with no hits either way.")
	@Range(min = 5, max = 600)
	@Units(Units.SECONDS)
	default int idleSeconds() { return 8; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = "idleColor", name = SUB + "Colour", position = 7,
		description = "Colour of the idle flash.")
	default Color idleColor() { return DEFAULT_IDLE; }

	@RequiredArgsConstructor
	enum FlashStyle {
		FLASH_TWO_SECONDS("Flash for two seconds", FlashNotification.FLASH_TWO_SECONDS),
		SOLID_TWO_SECONDS("Solid for two seconds", FlashNotification.SOLID_TWO_SECONDS),
		FLASH_UNTIL_CLICK("Flash until you click", FlashNotification.FLASH_UNTIL_CANCELLED),
		SOLID_UNTIL_CLICK("Solid until you click", FlashNotification.SOLID_UNTIL_CANCELLED);

		private final String name;
		final FlashNotification flash;

		@Override
		public String toString() {
			return name;
		}
	}

	@ConfigItem(section = SECTION_NOTIFY, keyName = FLASH_STYLE, name = "Flash", position = 8,
		description = "How the screen flashes. Whole screen or edges is set per alert.")
	default FlashStyle flashStyle() { return FlashStyle.FLASH_UNTIL_CLICK; }

	//Each alert flashes in its own colour
	@ConfigItem(section = SECTION_NOTIFY, keyName = FLASH_OPACITY, name = SUB + "Opacity", position = 9,
		description = "How strong the flash is.")
	@Range(min = 1, max = 100)
	@Units(Units.PERCENT)
	default int flashOpacity() { return 30; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = "shardColor", name = "Shard colour", position = 11,
		description = "Colour of the blood shard outline and panel pulse.")
	default Color shardColor() { return DEFAULT_SHARD; }

	//A rune full helm alchs for 21,120 and a rune kiteshield for 32,640
	@ConfigItem(section = SECTION_NOTIFY, keyName = "lootValue", name = "Valuable drop at", position = 12,
		description = "Alert for a drop worth this much or more. 0 is off.")
	@Range(max = 10_000_000)
	default int lootValue() { return 30_000; }

	@ConfigItem(section = SECTION_NOTIFY, keyName = "lootColor", name = SUB + "Colour", position = 13,
		description = "Colour of the valuable drop outline.")
	default Color lootColor() { return DEFAULT_LOOT; }

	@ConfigItem(keyName = "soundShard", name = "", description = "", hidden = true)
	default String soundShard() { return ""; }

	@ConfigItem(keyName = "soundOther", name = "", description = "", hidden = true)
	default String soundOther() { return ""; }

	@ConfigItem(keyName = "soundYoink", name = "", description = "", hidden = true)
	default String soundYoink() { return ""; }

	@ConfigItem(keyName = "soundLoot", name = "", description = "", hidden = true)
	default String soundLoot() { return ""; }

	@ConfigItem(keyName = "soundRing", name = "", description = "", hidden = true)
	default String soundRing() { return ""; }

	@ConfigItem(keyName = "soundBank", name = "", description = "", hidden = true)
	default String soundBank() { return ""; }

	@ConfigItem(keyName = "soundSip", name = "", description = "", hidden = true)
	default String soundSip() { return ""; }

	@ConfigItem(keyName = "soundPray", name = "", description = "", hidden = true)
	default String soundPray() { return ""; }

	@ConfigItem(keyName = "soundMelee", name = "", description = "", hidden = true)
	default String soundMelee() { return ""; }

	@ConfigItem(keyName = "soundHp", name = "", description = "", hidden = true)
	default String soundHp() { return ""; }

	@ConfigItem(keyName = "soundIdle", name = "", description = "", hidden = true)
	default String soundIdle() { return ""; }

	@ConfigItem(keyName = "flashShard", name = "", description = "", hidden = true)
	default boolean flashShard() { return true; }

	@ConfigItem(keyName = "flashOther", name = "", description = "", hidden = true)
	default boolean flashOther() { return true; }

	@ConfigItem(keyName = "flashYoink", name = "", description = "", hidden = true)
	default boolean flashYoink() { return false; }

	@ConfigItem(keyName = "flashLoot", name = "", description = "", hidden = true)
	default boolean flashLoot() { return true; }

	@ConfigItem(keyName = "flashRing", name = "", description = "", hidden = true)
	default boolean flashRing() { return true; }

	@ConfigItem(keyName = "flashBank", name = "", description = "", hidden = true)
	default boolean flashBank() { return false; }

	@ConfigItem(keyName = "flashSip", name = "", description = "", hidden = true)
	default boolean flashSip() { return true; }

	@ConfigItem(keyName = "flashPray", name = "", description = "", hidden = true)
	default boolean flashPray() { return true; }

	@ConfigItem(keyName = "flashMelee", name = "", description = "", hidden = true)
	default boolean flashMelee() { return true; }

	@ConfigItem(keyName = "flashHp", name = "", description = "", hidden = true)
	default boolean flashHp() { return true; }

	@ConfigItem(keyName = "flashIdle", name = "", description = "", hidden = true)
	default boolean flashIdle() { return true; }

	@ConfigItem(keyName = EDGE_FLASH, name = "", description = "", hidden = true)
	default String edgeFlash() { return ""; }

	@ConfigItem(keyName = "popupShard", name = "", description = "", hidden = true)
	default boolean popupShard() { return false; }

	@ConfigItem(keyName = "popupOther", name = "", description = "", hidden = true)
	default boolean popupOther() { return false; }

	@ConfigItem(keyName = "popupYoink", name = "", description = "", hidden = true)
	default boolean popupYoink() { return false; }

	@ConfigItem(keyName = "popupLoot", name = "", description = "", hidden = true)
	default boolean popupLoot() { return false; }

	@ConfigItem(keyName = "popupRing", name = "", description = "", hidden = true)
	default boolean popupRing() { return false; }

	@ConfigItem(keyName = "popupBank", name = "", description = "", hidden = true)
	default boolean popupBank() { return false; }

	@ConfigItem(keyName = "popupSip", name = "", description = "", hidden = true)
	default boolean popupSip() { return false; }

	@ConfigItem(keyName = "popupPray", name = "", description = "", hidden = true)
	default boolean popupPray() { return false; }

	@ConfigItem(keyName = "popupMelee", name = "", description = "", hidden = true)
	default boolean popupMelee() { return false; }

	@ConfigItem(keyName = "popupHp", name = "", description = "", hidden = true)
	default boolean popupHp() { return false; }

	@ConfigItem(keyName = "popupIdle", name = "", description = "", hidden = true)
	default boolean popupIdle() { return false; }
}
