package com.vyrewatch;

import com.google.common.collect.ImmutableSet;
import com.google.inject.Provides;
import javax.inject.Inject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.GraphicsObject;
import net.runelite.api.Hitsplat;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemLayer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Prayer;
import net.runelite.api.Projectile;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WorldView;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemQuantityChanged;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.game.NpcUtil;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@PluginDescriptor(
	name = "Vyre Watch",
	internalName = "vyre-watch",
	description = "Blood shard AFK/alting helper for Darkmeyer",
	tags = {"darkmeyer", "vyrewatch", "vyre", "sentinel", "vampyre", "vampire", "blood shard", "fury", "money", "profit", "gp", "sotf", "bmr",
		"efaritay", "aid", "garlic", "blisterwood", "flail", "ivandis", "sunspear", "kills per hour", "kills", "counter", "kc", "kph", "session",
		"loot", "tracker", "drops", "rng", "dry", "streak", "afk", "alt", "alting", "notifications", "entity hider",
		"blindfold"}
)
public class VyreWatchPlugin extends Plugin implements RenderCallback {
	static final String SENTINEL_NAME = "Vyrewatch Sentinel";

	static final Set<Integer> DARKMEYER_REGIONS = ImmutableSet.of(14387, 14388, 14389, 14643, 14644, 14645);

	private static final int SENTINEL_FIRST_ID = 9756;
	private static final int SENTINEL_LAST_ID = 9763;
	private static final int GRAVE_FIRST_ID = 9856;
	private static final int GRAVE_LAST_ID = 10053;
	private static final String GRAVE_NAME = "Grave";
	private static final int SOUND_SENTINEL_ATTACK = 888;
	private static final int SOUND_SENTINEL_HIT = 883;
	private static final int SOUND_SENTINEL_DEATH = 889;

	static final int DARKM_ALTAR = 39234; //The "Statue" south of the bank that restores prayer for hitpoints
	static final int DARKM_BANKBOOTH = 39238;
	static final int DARKM_DEPOSIT_BOX = 39239;

	private static final int BANK_MIN_X = 3600, BANK_MAX_X = 3611, BANK_MIN_Y = 3364, BANK_MAX_Y = 3372;
	private static final int CHANCEL_MIN_X = 3599, CHANCEL_MAX_X = 3612, CHANCEL_MIN_Y = 3351, CHANCEL_MAX_Y = 3361;

	static final WorldPoint[] SPOTS = {new WorldPoint(3605, 3361, 0), new WorldPoint(3595, 3360, 0)};
	static final int GUIDE_FROM_TILES = 8;
	private static final int COMBAT_LINGER_TICKS = 8;

	static final int EFARITAYS_AID = ItemID.VAMPYRE_RING;
	static final int RING_MAX_CHARGES = 200;
	static final int INVENTORY_SIZE = 28;
	private static final Set<Integer> VYRE_NOBLE = ImmutableSet.of(
		ItemID.VYRELORD_TORSO, ItemID.VYRELORD_LEGS, ItemID.VYRELORD_SHOES,
		ItemID.VYRELORD_TORSO_1, ItemID.VYRELORD_LEGS_1, ItemID.VYRELORD_TORSO_2, ItemID.VYRELORD_LEGS_2,
		ItemID.VYRELORD_TORSO_3, ItemID.VYRELORD_LEGS_3, ItemID.VYRELORD_TORSO_4, ItemID.VYRELORD_LEGS_4,
		ItemID.VYRELORD_TORSO_5, ItemID.VYRELORD_LEGS_5, ItemID.VYRELORD_TORSO_6, ItemID.VYRELORD_LEGS_6,
		ItemID.VYRELORD_TORSO_7, ItemID.VYRELORD_LEGS_7, ItemID.VYRELORD_TORSO_8, ItemID.VYRELORD_LEGS_8,
		ItemID.VYRELORD_TORSO_9, ItemID.VYRELORD_LEGS_9, ItemID.VYRELORD_TORSO_10, ItemID.VYRELORD_LEGS_10,
		ItemID.VYRELORD_TORSO_11, ItemID.VYRELORD_LEGS_11, ItemID.VYRELORD_TORSO_12, ItemID.VYRELORD_LEGS_12);
	private static final Set<Skill> BOOSTABLE_SKILLS = ImmutableSet.of(
		Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC,
		Skill.MINING, Skill.AGILITY, Skill.SMITHING, Skill.HERBLORE, Skill.FISHING, Skill.THIEVING,
		Skill.COOKING, Skill.CRAFTING, Skill.FIREMAKING, Skill.FLETCHING, Skill.WOODCUTTING, Skill.RUNECRAFT,
		Skill.SLAYER, Skill.FARMING, Skill.CONSTRUCTION, Skill.HUNTER, Skill.SAILING);

	private static final Pattern RING_CHARGES = Pattern.compile("Your (?:ring|Efaritay's aid) has (\\d+) charges? left");
	private static final Pattern RING_CRUMBLES = Pattern.compile("Your (?:ring|Efaritay's aid) crumbles to dust");
	private static final Pattern RING_SHATTERS = Pattern.compile("Your next Efaritay's aid ring will start afresh from (\\d+) charges?");

	static final int BLOOD_SHARD_RATE = 1500;
	private static final int SHARD_MATCH_TICKS = 5;
	private static final long KILL_RETAIN_MILLIS = 120 * 60_000L;
	//Hits between saves of the ring count, so a crash costs at most nine
	private static final int RING_SAVE_EVERY = 10;
	private static final int RING_HIT_DELAY_TICKS = 4;
	private static final int RING_CHECK_TICKS = 2;
	private static final int RING_ZERO_HITS = 3;
	private static final String KEY_TOTAL_KILLS = "totalKills";
	private static final String KEY_TOTAL_SHARDS = "totalShards";
	private static final String KEY_KILLS_SINCE_SHARD = "killsSinceShard";
	private static final String KEY_RING_CHARGES = "ringCharges";
	private static final int SPEC_READY_ENERGY = 500;
	private static final int SPEC_FULL_ENERGY = 1000;
	private static final int DEFAULT_WEAPON_SPEED = 4;
	static final int DRAGON_BATTLEAXE = ItemID.DRAGON_BATTLEAXE;
	private static final LocalPoint[] NO_TILES = new LocalPoint[0];

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private VyreWatchConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private RenderCallbackManager renderCallbackManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private AltarOverlay altarOverlay;

	@Inject
	private InventoryHighlightOverlay inventoryHighlightOverlay;

	@Inject
	private SpecOrbOverlay specOrbOverlay;

	@Inject
	private MeleePrayerOverlay meleePrayerOverlay;

	@Inject
	private HudOverlay hudOverlay;

	@Inject
	private LootOverlay lootOverlay;

	@Inject
	private HudInfoBoxes hudInfoBoxes;

	@Inject
	private SpotOverlay spotOverlay;

	@Inject
	private GuideOverlay guideOverlay;

	@Inject
	private GuideOverlay.Minimap guideMinimap;

	@Inject
	private ShardOverlay shardOverlay;

	@Inject
	private EdgeFlashOverlay edgeFlashOverlay;

	@Inject
	private BankOverlay bankOverlay;

	@Inject
	private PlayerOutlineOverlay playerOutlineOverlay;

	@Inject
	private Alerter alerter;

	@Inject
	private ItemManager itemManager;

	@Inject
	private NpcUtil npcUtil;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private VyreWatchPanel panel;

	private NavigationButton navButton;

	@Getter
	private volatile Settings settings;
	private final Map<Integer, Optional<Drop>> dropCache = new ConcurrentHashMap<>();

	@RequiredArgsConstructor
	private static final class Pile {
		final long key;
		final List<TileItem> items = new ArrayList<>(4);
		volatile boolean visible;
	}

	private final Map<Long, Pile> piles = new ConcurrentHashMap<>();
	private final Map<TileItem, Pile> itemPiles = new IdentityHashMap<>();

	@RequiredArgsConstructor
	static final class Loot {
		final Drop drop;
		final long quantity;
		final long value;
	}

	private List<Loot> groundLoot = Collections.emptyList();
	private boolean lootDirty;

	@Getter
	private volatile boolean inDarkmeyer;
	private volatile boolean cullScene;
	private boolean skyOverridden;

	@Getter
	private final KillTracker killTracker = new KillTracker();

	@Getter
	private volatile int totalKills;
	@Getter
	private volatile int totalShards;
	//Your own shards since the session began or was reset
	@Getter
	private volatile int sessionShards;
	@Getter
	private volatile int killsSinceShard;

	//Supplies, updated from the inventory and equipment change events
	@Getter
	private volatile int strengthBoost;
	@Getter
	private volatile int attackBoost;
	//Real levels, for the boost a fresh dose would give
	private volatile int strengthLevel;
	private volatile int attackLevel;
	private volatile int weaponSpeed = DEFAULT_WEAPON_SPEED;
	private volatile int[] potionDoses = new int[Potion.ALL.length];
	@Getter
	private volatile int attackDoses;
	@Getter
	private volatile int strengthDoses;
	//One bit per Potion ordinal, set while you carry a dose of it
	@Getter
	private volatile int potionMask;
	@Getter
	private volatile boolean hasGarlicCocktail;
	@Getter
	private volatile boolean autoRetaliateOff;
	@Getter
	private volatile boolean bloodMoonRisen = true;
	private boolean questRead;
	@Getter
	private volatile boolean wearingVyreNoble;
	@Getter
	private volatile int freeSlots = INVENTORY_SIZE;
	private volatile int shardsOnGround;
	private final Map<TileItem, LocalPoint> shardItems = new IdentityHashMap<>();
	private final Set<TileItem> ownShards = Collections.newSetFromMap(new IdentityHashMap<>());
	@Getter
	private volatile LocalPoint[] shardTiles = NO_TILES;
	//Your valuable drops on the ground and their tiles, kept the same way
	private final Map<TileItem, LocalPoint> lootItems = new IdentityHashMap<>();
	@Getter
	private volatile LocalPoint[] lootTiles = NO_TILES;
	private final SpawnGate spawnGate = new SpawnGate();
	private final Alerts alerts = new Alerts();
	@Getter
	private volatile boolean wearingEfaritaysAid;
	@Getter
	private volatile int spareRings;
	@Getter
	private volatile int wornRingCharges = -1;
	private boolean wieldingSunSpear;
	private volatile boolean carryingDragonBattleaxe;
	private volatile boolean wieldingDragonBattleaxe;
	//Wielded weapon, -1 when unarmed; the kill rate row shows it
	@Getter
	private volatile int weaponId = -1;
	//0 to 1000
	@Getter
	private volatile int specEnergy;
	private boolean specQueued;
	private boolean ringChargesDirty;
	private int ringSkipUntilTick = -1;
	private int lastRingHitTick = -1;
	private int ringCheckTick = -1;
	private int ringZeroHits;
	private final SipPacer sipPacer = new SipPacer();
	private final BoostDrainTimer boostDrainTimer = new BoostDrainTimer();
	private final int[] lastSkillLevels = new int[Skill.values().length];
	private boolean preserveActive;
	@Getter
	private volatile boolean meleePrayerOn;
	@Getter
	private volatile long meleeOffSince;
	private boolean bankOpen;
	private boolean hadRing;
	private boolean hadPotions;
	private boolean hadRegen;
	//-1 until a boost drop has been seen
	@Getter
	private volatile int ticksUntilDrain = -1;

	//Prayer, updated from the stat, varbit and equipment change events
	@Getter
	private volatile int prayerPoints;
	private int prayerBonus;
	private boolean prayerBonusPending;
	private int drainEffect;
	private int prayerLevel;
	@Getter
	private volatile int regenRestores;
	@Getter
	private volatile int regenDoses;
	private final PrayerCountdown prayerCountdown = new PrayerCountdown();
	@Getter
	private GameObject altar;
	@Getter
	private final List<GameObject> banks = new ArrayList<>();

	@Getter
	private long lastTickMillis;
	@Getter
	private volatile int standingSpot = -1;
	//Index into SPOTS of the spot you are being shown the way to, or -1
	@Getter
	private volatile int guideSpot = -1;
	@Getter
	private volatile int[] guidePath;
	private final int[][] spotSteps = new int[SPOTS.length][];
	private boolean spotStepsStale;
	private WorldPoint guideFrom;
	private boolean targetingSentinel;
	private int combatUntilTick = -1;
	private int enteredDarkmeyerTick;

	private volatile int hitpoints;
	@Getter
	private volatile long gp;
	private boolean ironman;
	private Map<Integer, Integer> carried;
	private Map<Integer, Integer> carriedBefore;
	private final Map<Integer, Integer> takenTicks = new HashMap<>();
	private final YoinkWatch yoinkWatch = new YoinkWatch();

	private final Set<Integer> damagedSentinels = new HashSet<>();
	private final Map<WorldPoint, Integer> recentKillTiles = new HashMap<>();

	@Provides
	VyreWatchConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(VyreWatchConfig.class);
	}

	@Override
	protected void startUp() {
		settings = new Settings(config);
		resetState();
		loadProfile();
		spawnGate.reset();
		alerts.clear();
		overlays().forEach(overlayManager::add);
		if (settings.outlineBank) overlayManager.add(bankOverlay);
		if (settings.outlinePlayers) overlayManager.add(playerOutlineOverlay);

		panel.refreshDrops(settings.shownDrops);
		panel.refreshSounds();
		alerter.start(() -> getPluginDirectory().joinSegment(Alerter.FOLDER), () -> SwingUtilities.invokeLater(panel::refreshSounds));
		navButton = NavigationButton.builder()
			.tooltip("Vyre Watch")
			.icon(createIcon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		clientThread.invokeLater(() -> {
			if (client.getGameState() == GameState.LOGGED_IN) readState();
			renderCallbackManager.register(this);
			if (cullScene && (settings.hideTerrain || settings.hideScenery)) reloadScene();
		});
	}

	@Override
	protected void shutDown() {
		overlays().forEach(overlayManager::remove);
		edgeFlashOverlay.stop();
		overlayManager.remove(bankOverlay);
		overlayManager.remove(playerOutlineOverlay);
		hudInfoBoxes.clear();
		clientToolbar.removeNavigation(navButton);
		inDarkmeyer = false;
		alerter.stopLoops();
		clientThread.invoke(() -> {
			renderCallbackManager.unregister(this);
			boolean culled = cullScene;
			cullScene = false;
			if (culled) reloadScene();
			if (skyOverridden) {
				client.setSkyboxColor(0);
				skyOverridden = false;
			}
			flushRingCharges();
			clearCombat();
			clearScene();
			takenTicks.clear();
			yoinkWatch.reset();
			dropCache.clear();
			sipPacer.reset();
			prayerCountdown.reset();
		});
	}

	private List<Overlay> overlays() {
		return Arrays.asList(altarOverlay, inventoryHighlightOverlay, specOrbOverlay, meleePrayerOverlay, hudOverlay, lootOverlay, spotOverlay, guideOverlay, guideMinimap, shardOverlay, edgeFlashOverlay);
	}

	private void toggleOverlay(Overlay overlay, boolean on) {
		if (on) {
			overlayManager.add(overlay);
		} else {
			overlayManager.remove(overlay);
		}
	}

	private void resetState() {
		hadRing = false;
		hadPotions = false;
		hadRegen = false;
		Arrays.fill(lastSkillLevels, -1);
		boostDrainTimer.clear();
		ticksUntilDrain = -1;
		strengthBoost = 0;
		attackBoost = 0;
		strengthLevel = 0;
		attackLevel = 0;
		weaponSpeed = DEFAULT_WEAPON_SPEED;
		prayerPoints = 0;
		hitpoints = 0;
		carried = null;
		carriedBefore = null;
		prayerBonus = 0;
		prayerBonusPending = false;
		prayerLevel = 0;
		regenDoses = 0;
		potionDoses = new int[Potion.ALL.length];
		attackDoses = 0;
		strengthDoses = 0;
		potionMask = 0;
		spareRings = 0;
		hasGarlicCocktail = false;
		wearingVyreNoble = false;
		freeSlots = INVENTORY_SIZE;
		wearingEfaritaysAid = false;
		weaponId = -1;
		wieldingSunSpear = false;
		carryingDragonBattleaxe = false;
		wieldingDragonBattleaxe = false;
		resetVarps();
	}

	private void resetVarps() {
		drainEffect = 0;
		regenRestores = 0;
		preserveActive = false;
		meleePrayerOn = false;
		meleeOffSince = 0;
		bankOpen = false;
		autoRetaliateOff = false;
		specEnergy = 0;
		specQueued = false;
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event) {
		if (!VyreWatchConfig.GROUP.equals(event.getGroup())) return;
		if (event.getProfile() != null) return;
		String key = event.getKey();
		if (VyreWatchConfig.OPEN_ALERTS.equals(key)) {
			if (!"true".equals(event.getNewValue())) return;
			configManager.setConfiguration(VyreWatchConfig.GROUP, VyreWatchConfig.OPEN_ALERTS, false);
			SwingUtilities.invokeLater(() -> {
				clientToolbar.openPanel(navButton);
				panel.showSounds();
			});
			return;
		}

		Settings previous = settings;
		Settings current = new Settings(config);
		settings = current;
		boolean cullingChanged = previous.hideTerrain != current.hideTerrain || previous.hideScenery != current.hideScenery;
		if (cullingChanged && cullScene) clientThread.invokeLater(this::reloadScene);
		if (current.outlineBank != previous.outlineBank) toggleOverlay(bankOverlay, current.outlineBank);
		if (current.outlinePlayers != previous.outlinePlayers) toggleOverlay(playerOutlineOverlay, current.outlinePlayers);

		if (VyreWatchConfig.SHOWN_DROPS.equals(key)) {
			SwingUtilities.invokeLater(() -> panel.refreshDrops(current.shownDrops));
			clientThread.invoke(this::refreshAllPiles);
		}
		if (previous.lootValue != current.lootValue) clientThread.invoke(this::rescanLoot);
		if (Alert.isKey(key)) {
			alerter.settingsChanged(current);
			SwingUtilities.invokeLater(panel::refreshSounds);
		}
		clientThread.invoke(this::updateShardLoops);
		clientThread.invoke(() -> {
			hudOverlay.update();
			lootOverlay.update();
			hudInfoBoxes.update();
		});
	}

	void setShownDrops(Set<Drop> drops) {
		EnumSet<Drop> shown = EnumSet.noneOf(Drop.class);
		shown.addAll(drops);
		shown.add(Drop.BLOOD_SHARD);
		configManager.setConfiguration(VyreWatchConfig.GROUP, VyreWatchConfig.SHOWN_DROPS, Drop.join(shown));
	}

	private void reloadScene() {
		if (client.getGameState() == GameState.LOGGED_IN) client.setGameState(GameState.LOADING);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		switch (event.getGameState()) {
			case LOADING:
				spawnGate.load();
				clearScene();
				break;
			case LOGGED_IN:
				spawnGate.loaded();
				break;
			case LOGIN_SCREEN:
			case HOPPING:
				spawnGate.load();
				alerts.clear();
				bankOpen = false;
				flushRingCharges();
				clearScene();
				clearCombat();
				sipPacer.reset();
				boostDrainTimer.reset();
				ticksUntilDrain = -1;
				Arrays.fill(lastSkillLevels, -1);
				prayerCountdown.reset();
				resetVarps();
				//The tick count can start over after a hop or log out
				ringSkipUntilTick = -1;
				lastRingHitTick = -1;
				ringCheckTick = -1;
				ringZeroHits = 0;
				inDarkmeyer = false;
				takenTicks.clear();
				yoinkWatch.reset();
				carried = null;
				carriedBefore = null;
				if (event.getGameState() == GameState.LOGIN_SCREEN) questRead = false;
				break;
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event) {
		loadProfile();
		questRead = false;
	}

	private void readState() {
		Player local = client.getLocalPlayer();
		WorldPoint location = local == null ? null : local.getWorldLocation();
		inDarkmeyer = isDarkmeyer(location);
		standingSpot = spotIndex(location);
		guideSpot = inDarkmeyer ? guideSpot(location, -1) : -1;
		updateGuidePath(location);
		cullScene = inDarkmeyer;
		if (inDarkmeyer) enteredDarkmeyerTick = client.getTickCount();
		bankOpen = client.getWidget(InterfaceID.Bankmain.UNIVERSE) != null;
		Actor fighting = local == null ? null : local.getInteracting();
		targetingSentinel = fighting instanceof NPC && isSentinel((NPC) fighting);

		strengthLevel = client.getRealSkillLevel(Skill.STRENGTH);
		attackLevel = client.getRealSkillLevel(Skill.ATTACK);
		strengthBoost = client.getBoostedSkillLevel(Skill.STRENGTH) - strengthLevel;
		attackBoost = client.getBoostedSkillLevel(Skill.ATTACK) - attackLevel;
		prayerPoints = client.getBoostedSkillLevel(Skill.PRAYER);
		prayerLevel = client.getRealSkillLevel(Skill.PRAYER);
		regenRestores = client.getVarbitValue(VarbitID.PRAYER_REGENERATION_POTION_TIMER);
		hitpoints = client.getBoostedSkillLevel(Skill.HITPOINTS);
		for (Skill skill : BOOSTABLE_SKILLS) lastSkillLevels[skill.ordinal()] = client.getBoostedSkillLevel(skill);
		specEnergy = client.getVarpValue(VarPlayerID.SA_ENERGY);
		specQueued = client.getVarpValue(VarPlayerID.SA_ATTACK) != 0;
		autoRetaliateOff = client.getVarpValue(VarPlayerID.OPTION_NODEF) == 1;
		updatePrayers();
	}

	@Subscribe(priority = -1)
	public void onBeforeRender(BeforeRender event) {
		Settings settings = this.settings;
		if (inDarkmeyer && settings.customSky) {
			client.setSkyboxColor(settings.skyRgb);
			skyOverridden = true;
		} else if (skyOverridden) {
			client.setSkyboxColor(0);
			skyOverridden = false;
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event) {
		GameObject object = event.getGameObject();
		int id = object.getId();
		if (id == DARKM_ALTAR) {
			altar = object;
		} else if (id == DARKM_BANKBOOTH || id == DARKM_DEPOSIT_BOX) {
			banks.add(object);
		}
		spotStepsStale = true;
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event) {
		GameObject object = event.getGameObject();
		if (object == altar) {
			altar = null;
		} else if (!banks.isEmpty()) {
			banks.remove(object);
		}
		spotStepsStale = true;
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned event) {
		spotStepsStale = true;
	}

	@Subscribe
	public void onWallObjectDespawned(WallObjectDespawned event) {
		spotStepsStale = true;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		lastTickMillis = System.currentTimeMillis();
		boolean settled = !spawnGate.isQuiet();
		spawnGate.tick();
		Player local = client.getLocalPlayer();
		WorldPoint location = local == null ? null : local.getWorldLocation();
		boolean wasIn = inDarkmeyer;
		inDarkmeyer = isDarkmeyer(location);
		standingSpot = spotIndex(location);
		guideSpot = inDarkmeyer ? guideSpot(location, guideSpot) : -1;
		updateGuidePath(location);
		if (!wasIn && inDarkmeyer) enteredDarkmeyerTick = client.getTickCount();
		if (wasIn && !inDarkmeyer) {
			flushRingCharges();
			hudInfoBoxes.clear();
			//Anything still wrong when you come back notifies again
			alerts.clear();
			alerter.stopLoops();
		}
		if (inDarkmeyer != cullScene) {
			cullScene = inDarkmeyer;
			Settings settings = this.settings;
			if (settings.hideTerrain || settings.hideScenery) reloadScene();
		}

		if (prayerBonusPending) {
			ItemContainer equipment = client.getItemContainer(InventoryID.WORN);
			if (equipment != null) updateEquipment(equipment);
		}

		//A countdown, so it moves every tick by nature
		ticksUntilDrain = boostDrainTimer.update(client.getTickCount(), preserveActive);

		if (ringChargesDirty && wornRingCharges % RING_SAVE_EVERY == 0) flushRingCharges();

		if (local != null && !questRead) {
			questRead = true;
			bloodMoonRisen = Quest.THE_BLOOD_MOON_RISES.getState(client) == QuestState.FINISHED;
			//Ironmen of every kind cannot sell on the Grand Exchange
			ironman = client.getVarbitValue(VarbitID.IRONMAN) != 0;
			lootDirty = true;
		}
		if (carried != carriedBefore) countPickUps();
		if (inDarkmeyer) noteSupplies();
		int needs = inDarkmeyer ? needs() : 0;

		if (!inDarkmeyer || !settled || meleePrayerOn || bankOpen) {
			meleeOffSince = 0;
		} else if (meleeOffSince == 0) {
			meleeOffSince = lastTickMillis;
		}
		if (inDarkmeyer) {
			hudOverlay.update();
			lootOverlay.update();
			hudInfoBoxes.update();
			Settings settings = this.settings;
			if (settings.tickNotifications && settled) notifyNeeds(settings, needs);
		}
	}

	private void notifyNeeds(Settings settings, int needs) {
		if (settings.alertOn(Alert.BANK) && alerts.arm(Need.BANK, Need.has(needs, Need.BANK))) alerter.fire(Alert.BANK, settings, Notices.BANK);
		if (settings.alertOn(Alert.SIP) && alerts.arm(Need.SIP, Need.has(needs, Need.SIP))) alerter.fire(Alert.SIP, settings, Notices.SIP);
		if (settings.alertOn(Alert.PRAY)) {
			boolean out = alerts.armOutOfPrayer(prayerPoints == 0);
			boolean sipDue = isRegenSipDue();
			boolean sip = alerts.armRegenOut(sipDue);
			boolean low = alerts.arm(Need.PRAY, isPrayerLow());
			if (out) {
				alerter.fire(Alert.PRAY, settings, Notices.OUT_OF_PRAYER);
			} else if (sip || low) {
				alerter.fire(Alert.PRAY, settings, sipDue ? Notices.SIP_REGEN : Notices.PRAY);
			}
		}
		boolean melee = !meleePrayerOn && !bankOpen;
		boolean idle = Need.has(needs, Need.IDLE) && !bankOpen;
		if (settings.alertOn(Alert.MELEE) && alerts.arm(Need.MELEE, melee)) alerter.fire(Alert.MELEE, settings, Notices.MELEE);
		if (settings.alertOn(Alert.HP) && alerts.arm(Need.HP, Need.has(needs, Need.HP))) alerter.fire(Alert.HP, settings, Notices.HP);
		if (settings.alertOn(Alert.IDLE) && alerts.arm(Need.IDLE, idle)) alerter.fire(Alert.IDLE, settings, Notices.IDLE);
		repeatWhile(settings, Alert.MELEE, melee);
		repeatWhile(settings, Alert.HP, Need.has(needs, Need.HP));
		repeatWhile(settings, Alert.IDLE, idle);
		if (settings.alertOn(Alert.RING) && alerts.arm(Need.RING, !wearingEfaritaysAid && spareRings > 0)) alerter.fire(Alert.RING, settings, Notices.RING);
	}

	private void repeatWhile(Settings settings, Alert alert, boolean holds) {
		if (holds && settings.sounds.containsKey(alert)) {
			alerter.loop(alert, this::getSettings);
		} else {
			alerter.stopLoop(alert);
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event) {
		if (event.getContainerId() == InventoryID.INV) {
			updateInventory(event.getItemContainer());
		} else if (event.getContainerId() == InventoryID.WORN) {
			updateEquipment(event.getItemContainer());
		} else {
			return;
		}
		refreshSipPacer();
	}

	private void updateInventory(ItemContainer inventory) {
		int[] doses = new int[Potion.ALL.length];
		int regen = 0;
		int rings = 0;
		boolean garlic = false;
		boolean battleaxe = false;
		int filled = 0;
		Map<Integer, Integer> counts = new HashMap<>();
		for (Item item : inventory.getItems()) {
			if (fillsSlot(item)) filled++;
			int id = item.getId();
			if (id >= 0) counts.merge(id, item.getQuantity(), Integer::sum);
			Potion potion = Potion.of(id);
			if (potion != null) doses[potion.ordinal()] += Potion.doses(id);
			regen += regenDosesIn(id);
			if (id == EFARITAYS_AID) rings++;
			if (id == ItemID.GARLIC_COCKTAIL) garlic = true;
			if (id == DRAGON_BATTLEAXE) battleaxe = true;
		}
		int attack = 0;
		int strength = 0;
		int mask = 0;
		for (Potion potion : Potion.ALL) {
			int n = doses[potion.ordinal()];
			if (n == 0) continue;
			mask |= 1 << potion.ordinal();
			if (potion.attack) attack += n;
			if (potion.strength) strength += n;
		}
		potionDoses = doses;
		attackDoses = attack;
		strengthDoses = strength;
		potionMask = mask;
		regenDoses = regen;
		spareRings = rings;
		hasGarlicCocktail = garlic;
		carryingDragonBattleaxe = battleaxe;
		freeSlots = INVENTORY_SIZE - filled;
		Map<Integer, Integer> before = carried;
		int gainedShards = before == null ? 0 : counts.getOrDefault(ItemID.BLOOD_SHARD, 0) - before.getOrDefault(ItemID.BLOOD_SHARD, 0);
		carried = counts;
		if (gainedShards > 0 && yoinkWatch.shardsGained(client.getTickCount(), gainedShards)) fireYoink();
	}

	private void countPickUps() {
		Map<Integer, Integer> before = carriedBefore;
		Map<Integer, Integer> now = carried;
		carriedBefore = now;
		int tick = client.getTickCount();
		takenTicks.values().removeIf(taken -> tick - taken > 1);
		if (before == null || now == null || takenTicks.isEmpty()) return;
		long gained = 0;
		for (Iterator<Integer> it = takenTicks.keySet().iterator(); it.hasNext(); ) {
			int id = it.next();
			int more = now.getOrDefault(id, 0) - before.getOrDefault(id, 0);
			Drop drop = more > 0 ? resolveDrop(id) : null;
			if (drop == null) continue;
			it.remove();
			gained += more * valueOf(id, drop);
		}
		if (gained > 0) gp += gained;
	}

	private long valueOf(int itemId, Drop drop) {
		if (drop == Drop.COINS) return 1;
		int unnoted = itemManager.canonicalize(itemId);
		if (ironman || drop.isAlched()) return itemManager.getItemComposition(unnoted).getHaPrice();
		return itemManager.getItemPrice(unnoted);
	}

	private void updateEquipment(ItemContainer equipment) {
		Item ring = equipment.getItem(EquipmentInventorySlot.RING.getSlotIdx());
		wearingEfaritaysAid = ring != null && ring.getId() == EFARITAYS_AID;
		Item weapon = equipment.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		weaponId = weapon == null ? -1 : weapon.getId();
		wieldingSunSpear = weaponId == ItemID.SUNSPEAR;
		ItemStats weaponStats = weapon == null ? null : itemManager.getItemStats(weaponId);
		weaponSpeed = weaponStats != null && weaponStats.getEquipment() != null ? weaponStats.getEquipment().getAspeed() : DEFAULT_WEAPON_SPEED;
		wieldingDragonBattleaxe = weaponId == DRAGON_BATTLEAXE;

		int bonus = 0;
		int worn = 0;
		int found = 0;
		boolean noble = false;
		for (Item item : equipment.getItems()) {
			if (item.getId() < 0) continue;
			worn++;
			if (VYRE_NOBLE.contains(item.getId())) noble = true;
			ItemStats stats = itemManager.getItemStats(item.getId());
			if (stats == null) continue;
			found++;
			if (stats.getEquipment() != null) bonus += stats.getEquipment().getPrayer();
		}
		wearingVyreNoble = noble;
		//Nothing worn has stats only while the stats have not loaded yet
		prayerBonusPending = worn > 0 && found == 0;
		prayerBonus = bonus;
		updatePrayerCountdown();
	}

	private void refreshSipPacer() {
		sipPacer.update(getTotalRingCharges(), getSipDoses(), spareRings);
	}

	@Subscribe
	public void onStatChanged(StatChanged event) {
		Skill skill = event.getSkill();
		if (skill == Skill.STRENGTH) {
			strengthLevel = event.getLevel();
			strengthBoost = event.getBoostedLevel() - strengthLevel;
		}
		if (skill == Skill.ATTACK) {
			attackLevel = event.getLevel();
			attackBoost = event.getBoostedLevel() - attackLevel;
		}
		if (skill == Skill.HITPOINTS) hitpoints = event.getBoostedLevel();
		if (skill == Skill.PRAYER) {
			prayerPoints = event.getBoostedLevel();
			prayerLevel = event.getLevel();
			updatePrayerCountdown();
		}
		if (!BOOSTABLE_SKILLS.contains(skill)) return;
		int last = lastSkillLevels[skill.ordinal()];
		int level = event.getBoostedLevel();
		if (level == last - 1) boostDrainTimer.onDrain(client.getTickCount());
		lastSkillLevels[skill.ordinal()] = level;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event) {
		if (event.getVarbitId() == -1) {
			//A plain varp; the same varp's varbits arrive as their own events
			if (event.getVarpId() == VarPlayerID.SA_ENERGY) {
				specEnergy = event.getValue();
			} else if (event.getVarpId() == VarPlayerID.SA_ATTACK) {
				specQueued = event.getValue() != 0;
			} else if (event.getVarpId() == VarPlayerID.OPTION_NODEF) {
				//1 while auto retaliate is off
				autoRetaliateOff = event.getValue() == 1;
			}
		} else if (PrayerDrain.isPrayerVarbit(event.getVarbitId())) {
			updatePrayers();
		} else if (event.getVarbitId() == VarbitID.PRAYER_REGENERATION_POTION_TIMER) {
			regenRestores = event.getValue();
			updatePrayerCountdown();
		}
	}

	private void updatePrayers() {
		preserveActive = PrayerDrain.isActive(client, Prayer.PRESERVE);
		meleePrayerOn = PrayerDrain.isActive(client, Prayer.PROTECT_FROM_MELEE);
		//At once, not on the next tick
		if (meleePrayerOn) alerter.stopLoop(Alert.MELEE);
		drainEffect = PrayerDrain.drainEffect(client);
		updatePrayerCountdown();
	}

	private void updatePrayerCountdown() {
		prayerCountdown.update(prayerPoints, drainEffect, prayerBonus, regenRestores, prayerLevel, System.nanoTime());
	}

	static int regenDosesIn(int itemId) {
		switch (itemId) {
			case ItemID._1DOSE1PRAYER_REGENERATION: return 1;
			case ItemID._2DOSE1PRAYER_REGENERATION: return 2;
			case ItemID._3DOSE1PRAYER_REGENERATION: return 3;
			case ItemID._4DOSE1PRAYER_REGENERATION: return 4;
			default: return 0;
		}
	}

	boolean isUsingDragonBattleaxe() {
		return carryingDragonBattleaxe || wieldingDragonBattleaxe;
	}

	boolean isRampageWanted() {
		return isUsingDragonBattleaxe() && strengthBoost <= settings.resipAtBoost;
	}

	//Rampage costs the whole special attack bar
	boolean isRampageReady() {
		return isRampageWanted() && specEnergy >= SPEC_FULL_ENERGY && !specQueued;
	}

	boolean isSpecReady() {
		if (isUsingDragonBattleaxe()) return isRampageReady();
		return wieldingSunSpear && specEnergy >= SPEC_READY_ENERGY && !specQueued;
	}

	double getPrayerSecondsLeft() {
		return prayerCountdown.secondsLeft(System.nanoTime());
	}

	boolean isPrayerLow() {
		if (prayerCountdown.isActive()) return getPrayerSecondsLeft() <= settings.prayAtSeconds;
		return prayerPoints == 0;
	}

	boolean isRegenSipDue() {
		return regenDoses > 0 && regenRestores <= 0;
	}

	long getGpPerHour() {
		Settings settings = this.settings;
		long now = System.currentTimeMillis();
		long millis = settings.rateMode == VyreWatchConfig.RateMode.SESSION ? killTracker.getSessionMillis(now) : killTracker.getActiveMillis(now, settings.breakMillis);
		return millis < 60_000 ? -1 : gp * 3_600_000L / millis;
	}

	double getKillRate() {
		Settings settings = this.settings;
		long now = System.currentTimeMillis();
		switch (settings.rateMode) {
			case SESSION:
				return killTracker.sessionRate(now);
			case ACTIVE:
				return killTracker.activeRate(now, settings.breakMillis);
			default:
				return killTracker.rollingRate(now, settings.rollingMillis);
		}
	}

	int getTotalRingCharges() {
		int worn = wearingEfaritaysAid ? Math.max(0, wornRingCharges) : 0;
		return worn + spareRings * RING_MAX_CHARGES;
	}

	int getPotionDoses(Potion potion) {
		return potionDoses[potion.ordinal()];
	}

	int getSipDoses() {
		return Math.max(attackDoses, strengthDoses);
	}

	int getSipBoost() {
		if (attackDoses > 0 && strengthDoses > 0) return Math.min(attackBoost, strengthBoost);
		return strengthDoses > 0 ? strengthBoost : attackBoost;
	}

	int getSipFullBoost() {
		int attack = Integer.MAX_VALUE;
		int strength = Integer.MAX_VALUE;
		for (Potion potion : Potion.ALL) {
			if (potionDoses[potion.ordinal()] == 0) continue;
			if (potion.attack) attack = Math.min(attack, potion.attackBoost(attackLevel));
			if (potion.strength) strength = Math.min(strength, potion.strengthBoost(strengthLevel));
		}
		if (attackDoses > 0 && strengthDoses > 0) return Math.min(attack, strength);
		return strengthDoses > 0 ? strength : attackDoses > 0 ? attack : 0;
	}

	//-1 while not pacing
	int getLowestPacedBoost() {
		if (!isPacingSips()) return -1;
		int period = preserveActive ? BoostDrainTimer.PRESERVE_PERIOD : BoostDrainTimer.PERIOD;
		return sipPacer.lowestPacedBoost(getSipFullBoost(), weaponSpeed, period);
	}

	boolean isBehindPace() {
		return isPacingSips() && getSipBoost() < getLowestPacedBoost();
	}

	int getHitsUntilSip() {
		return sipPacer.hitsUntilSip(getTotalRingCharges());
	}

	int getSipDoseSpan() {
		return sipPacer.doseSpan();
	}

	boolean isPacingSips() {
		return settings.pacedSips && sipPacer.isActive();
	}

	boolean isSipDue() {
		if (getSipDoses() <= 0) return false;
		//Not boosted at all, such as at the start of a trip
		if (getSipBoost() <= 0) return true;
		if (isPacingSips()) return getHitsUntilSip() == 0 || isBehindPace();
		return getSipBoost() <= settings.resipAtBoost;
	}

	boolean isRingLow() {
		return wearingEfaritaysAid && wornRingCharges >= 0 && wornRingCharges <= settings.ringWarnCharges;
	}

	boolean isAggroLost() {
		if (autoRetaliateOff) return true;
		return bloodMoonRisen ? !hasGarlicCocktail : wearingVyreNoble;
	}

	//0 until the first reading, and while dead
	boolean isHpLow() {
		return hitpoints > 0 && hitpoints <= settings.lowHpAt;
	}

	boolean isIdle() {
		int since = Math.max(enteredDarkmeyerTick, combatUntilTick - COMBAT_LINGER_TICKS);
		return client.getTickCount() - since >= settings.idleTicks;
	}

	boolean isSlotsLow() {
		Settings settings = this.settings;
		return settings.bankOnSlots && freeSlots <= settings.bankAtSlots;
	}

	boolean isOutOfSupplies() {
		if (hadRing && !wearingEfaritaysAid && spareRings == 0) return true;
		if (hadPotions && getSipDoses() == 0 && getSipBoost() <= settings.resipAtBoost) return true;
		return hadRegen && regenDoses == 0 && regenRestores <= 0;
	}

	private void noteSupplies() {
		boolean ring = wearingEfaritaysAid || spareRings > 0;
		boolean potions = getSipDoses() > 0;
		boolean regen = regenDoses > 0 || regenRestores > 0;
		hadRing = ring || hadRing && !bankOpen;
		hadPotions = potions || hadPotions && !bankOpen;
		hadRegen = regen || hadRegen && !bankOpen;
	}

	boolean isBankDue() {
		return isSlotsLow() || settings.bankOnSupplies && isOutOfSupplies();
	}

	boolean isShardOnGround() {
		return shardsOnGround > 0;
	}

	int needs() {
		int needs = 0;
		if (isShardOnGround()) needs |= Need.SHARD.bit;
		if (!wearingEfaritaysAid && spareRings > 0) needs |= Need.RING.bit;
		if (isSipDue()) needs |= Need.SIP.bit;
		if (isPrayerLow() || isRegenSipDue()) needs |= Need.PRAY.bit;
		if (settings.warnMeleePrayer && !meleePrayerOn) needs |= Need.MELEE.bit;
		if (isAggroLost()) needs |= Need.AGGRO.bit;
		if (isBankDue()) needs |= Need.BANK.bit;
		if (isHpLow()) needs |= Need.HP.bit;
		if (isIdle()) needs |= Need.IDLE.bit;
		return needs;
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		ChatMessageType type = event.getType();
		String message = Text.removeTags(event.getMessage());
		if (type == ChatMessageType.MESBOX) {
			//Confirming the Break option answers in a message box, not the chat
			Matcher shattered = RING_SHATTERS.matcher(message);
			if (shattered.find()) setRingCharges(Integer.parseInt(shattered.group(1)), message, false);
			return;
		}
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM) return;

		Matcher charges = RING_CHARGES.matcher(message);
		Matcher shatters = RING_SHATTERS.matcher(message);
		if (charges.find()) {
			boolean checked = client.getTickCount() - ringCheckTick <= RING_CHECK_TICKS;
			setRingCharges(Integer.parseInt(charges.group(1)), message, !checked);
		} else if (shatters.find()) {
			//Broken early with the Break option
			setRingCharges(Integer.parseInt(shatters.group(1)), message, false);
		} else if (RING_CRUMBLES.matcher(message).find()) {
			//The player's counter starts over for whichever ring goes on next
			setRingCharges(RING_MAX_CHARGES, message, true);
			Settings settings = this.settings;
			if (inDarkmeyer && settings.alertOn(Alert.RING)) {
				alerter.fire(Alert.RING, settings, Notices.RING);
				alerts.arm(Need.RING, true);
			}
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event) {
		if ("Check".equals(event.getMenuOption()) && Text.removeTags(event.getMenuTarget()).contains("Efaritay's aid")) {
			ringCheckTick = client.getTickCount();
		}
	}

	private void setRingCharges(int charges, String message, boolean fromAttack) {
		int tick = client.getTickCount();
		log.debug("Vyre Watch ring message on tick {}: '{}', count was {}, now {}, from attack {}",
			tick, message, wornRingCharges, charges, fromAttack);
		wornRingCharges = charges;
		ringZeroHits = 0;
		ringSkipUntilTick = fromAttack && lastRingHitTick != tick ? tick + RING_HIT_DELAY_TICKS : -1;
		ringChargesDirty = true;
		flushRingCharges();
		refreshSipPacer();
	}

	private void flushRingCharges() {
		if (!ringChargesDirty || configManager.getRSProfileKey() == null) return;
		ringChargesDirty = false;
		configManager.setRSProfileConfiguration(VyreWatchConfig.GROUP, KEY_RING_CHARGES, wornRingCharges);
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event) {
		Actor actor = event.getActor();
		Hitsplat hitsplat = event.getHitsplat();
		int tick = client.getTickCount();
		if (actor == client.getLocalPlayer()) {
			combatUntilTick = tick + COMBAT_LINGER_TICKS;
			return;
		}
		if (!(actor instanceof NPC) || hitsplat == null || !hitsplat.isMine()) return;
		NPC npc = (NPC) actor;
		if (!isSentinel(npc)) return;

		damagedSentinels.add(npc.getIndex());
		combatUntilTick = tick + COMBAT_LINGER_TICKS;
		sipPacer.hit();
		if (tick <= ringSkipUntilTick) {
			ringSkipUntilTick = -1;
			log.debug("Vyre Watch hit on tick {} already counted by the ring message", tick);
		} else if (wearingEfaritaysAid && wornRingCharges > 0) {
			wornRingCharges--;
			lastRingHitTick = tick;
			ringChargesDirty = true;
		} else if (wearingEfaritaysAid && wornRingCharges == 0 && ++ringZeroHits >= RING_ZERO_HITS) {
			log.debug("Vyre Watch {} hits with the ring counted at 0, so the count is off", ringZeroHits);
			wornRingCharges = -1;
			ringZeroHits = 0;
			ringChargesDirty = true;
			flushRingCharges();
			refreshSipPacer();
		}
	}

	@Subscribe
	public void onActorDeath(ActorDeath event) {
		if (!(event.getActor() instanceof NPC)) return;
		NPC npc = (NPC) event.getActor();
		if (!damagedSentinels.remove(npc.getIndex())) return;

		int tick = client.getTickCount();
		recentKillTiles.values().removeIf(killTick -> tick - killTick > SHARD_MATCH_TICKS);
		WorldPoint deathTile = npc.getWorldLocation();
		if (deathTile != null) recentKillTiles.put(deathTile, tick);

		killTracker.recordKill(System.currentTimeMillis(), settings.breakMillis, KILL_RETAIN_MILLIS);
		totalKills++;
		killsSinceShard++;
		saveTotals();
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event) {
		if (event.getGroupId() != InterfaceID.BANKMAIN) return;
		bankOpen = true;
		//Stopped now rather than on the next tick
		alerter.stopLoop(Alert.MELEE);
		alerter.stopLoop(Alert.IDLE);
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event) {
		if (event.getGroupId() == InterfaceID.BANKMAIN) bankOpen = false;
	}

	@Subscribe
	public void onInteractingChanged(InteractingChanged event) {
		Actor source = event.getSource();
		Actor target = event.getTarget();
		Player local = client.getLocalPlayer();
		int tick = client.getTickCount();
		if (source == local && local != null) {
			targetingSentinel = target instanceof NPC && isSentinel((NPC) target);
			if (targetingSentinel) combatUntilTick = tick + COMBAT_LINGER_TICKS;
		} else if (source instanceof NPC && target == local && local != null && isSentinel((NPC) source)) {
			combatUntilTick = tick + COMBAT_LINGER_TICKS;
		}
	}

	//Attacking a sentinel, or trading hits with one in the last few ticks
	boolean isInCombat() {
		return targetingSentinel || client.getTickCount() <= combatUntilTick;
	}

	private void clearCombat() {
		damagedSentinels.clear();
		recentKillTiles.clear();
		targetingSentinel = false;
		combatUntilTick = -1;
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event) {
		damagedSentinels.remove(event.getNpc().getIndex());
	}

	@Subscribe
	public void onItemSpawned(ItemSpawned event) {
		Tile tile = event.getTile();
		TileItem item = event.getItem();
		if (tile == null) return;
		//Only Darkmeyer's piles matter, not the Grand Exchange's
		WorldPoint location = tile.getWorldLocation();
		if (!isDarkmeyer(location)) return;

		Pile pile = piles.computeIfAbsent(pileKey(location.getX(), location.getY(), location.getPlane()), Pile::new);
		pile.items.add(item);
		itemPiles.put(item, pile);
		lootDirty = true;
		Integer lootKillTick = recentKillTiles.get(location);
		boolean lootFromKill = lootKillTick != null && client.getTickCount() - lootKillTick <= SHARD_MATCH_TICKS;
		if (isValuable(item, lootFromKill)) {
			lootItems.put(item, tile.getLocalLocation());
			refreshLootTiles();
			if (lootFromKill && inDarkmeyer && !spawnGate.isQuiet()) alerter.fire(Alert.LOOT, settings, Notices.LOOT);
		}
		//An item can only add to what a pile shows
		if (!pile.visible && isVisibleItem(item)) pile.visible = true;

		if (item.getId() != ItemID.BLOOD_SHARD) return;
		shardItems.put(item, tile.getLocalLocation());
		refreshShards();
		boolean replayed = spawnGate.isQuiet();
		Integer killTick = recentKillTiles.get(location);
		boolean fromKill = !replayed && killTick != null && client.getTickCount() - killTick <= SHARD_MATCH_TICKS;
		if (fromKill || isOwned(item)) ownShards.add(item);
		if (replayed) {
			updateShardLoops();
			return;
		}

		Settings settings = this.settings;
		if (fromKill) {
			totalShards++;
			sessionShards++;
			killsSinceShard = 0;
			saveTotals();
			if (inDarkmeyer) alerter.fire(Alert.SHARD, settings, Notices.SHARD);
		} else if (inDarkmeyer && !ironman && !isOwned(item)) {
			alerter.fire(Alert.OTHER, settings, Notices.OTHER);
		}
		//After the alert, which plays the sound the first time
		updateShardLoops();
	}

	private void updateShardLoops() {
		if (inDarkmeyer && settings.loopShard && !ownShards.isEmpty()) {
			alerter.loop(Alert.SHARD, this::getSettings);
		} else {
			alerter.stopLoop(Alert.SHARD);
		}
		if (inDarkmeyer && !ironman && shardItems.size() > ownShards.size()) {
			alerter.loop(Alert.OTHER, this::getSettings);
		} else {
			alerter.stopLoop(Alert.OTHER);
		}
	}

	//Sentinels screech when they attack, are hit and die
	@Subscribe
	public void onSoundEffectPlayed(SoundEffectPlayed event) {
		if (isSentinelSound(event.getSoundId())) event.consume();
	}

	@Subscribe
	public void onAreaSoundEffectPlayed(AreaSoundEffectPlayed event) {
		if (isSentinelSound(event.getSoundId())) event.consume();
	}

	private boolean isSentinelSound(int id) {
		return inDarkmeyer && settings.muteSentinels && (id == SOUND_SENTINEL_ATTACK || id == SOUND_SENTINEL_HIT || id == SOUND_SENTINEL_DEATH);
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event) {
		TileItem item = event.getItem();
		boolean shard = shardItems.remove(item) != null;
		if (shard) {
			refreshShards();
			if (isBesideYou(event.getTile()) && yoinkWatch.shardGone(client.getTickCount(), ownShards.contains(item) || isOwned(item))) fireYoink();
		}
		if (ownShards.remove(item) || shard) updateShardLoops();
		if (lootItems.remove(item) != null) refreshLootTiles();
		Pile pile = itemPiles.remove(item);
		if (pile == null) return;
		lootDirty = true;
		if (inDarkmeyer) takenTicks.put(item.getId(), client.getTickCount());
		List<TileItem> items = pile.items;
		for (int i = items.size() - 1; i >= 0; i--) {
			if (items.get(i) == item) items.remove(i);
		}
		if (items.isEmpty()) {
			piles.remove(pile.key, pile);
		} else {
			pile.visible = anyVisible(pile);
		}
	}

	//On your tile or next to it, where a pick up takes an item from
	private boolean isBesideYou(Tile tile) {
		Player local = client.getLocalPlayer();
		if (tile == null || local == null) return false;
		WorldPoint you = local.getWorldLocation();
		WorldPoint at = tile.getWorldLocation();
		return you.getPlane() == at.getPlane() && Math.abs(you.getX() - at.getX()) <= 1 && Math.abs(you.getY() - at.getY()) <= 1;
	}

	private void fireYoink() {
		if (inDarkmeyer && !ironman) alerter.fire(Alert.YOINK, settings, Notices.YOINK);
	}

	private boolean anyVisible(Pile pile) {
		for (TileItem item : pile.items) {
			if (isVisibleItem(item)) return true;
		}
		return false;
	}

	private void refreshAllPiles() {
		for (Pile pile : piles.values()) pile.visible = anyVisible(pile);
		lootDirty = true;
	}

	//A stack on the ground grew or shrank
	@Subscribe
	public void onItemQuantityChanged(ItemQuantityChanged event) {
		if (itemPiles.containsKey(event.getItem())) lootDirty = true;
	}

	List<Loot> getGroundLoot() {
		if (!lootDirty) return groundLoot;
		lootDirty = false;
		Set<Drop> shown = settings.shownDrops;
		Map<Drop, long[]> totals = new EnumMap<>(Drop.class);
		for (Pile pile : piles.values()) {
			for (TileItem item : pile.items) {
				if (ironman && item.getOwnership() == TileItem.OWNERSHIP_OTHER) continue;
				Drop drop = resolveDrop(item.getId());
				if (drop == null || !(drop.isLocked() || shown.contains(drop))) continue;
				long[] total = totals.computeIfAbsent(drop, d -> new long[2]);
				total[0] += item.getQuantity();
				total[1] += item.getQuantity() * valueOf(item.getId(), drop);
			}
		}
		List<Loot> loot = new ArrayList<>(totals.size());
		for (Map.Entry<Drop, long[]> entry : totals.entrySet()) loot.add(new Loot(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
		//The sort is stable, so drops worth the same stay in drop table order
		loot.sort((a, b) -> Long.compare(b.value, a.value));
		groundLoot = loot;
		return loot;
	}

	private void clearScene() {
		spotStepsStale = true;
		altar = null;
		banks.clear();
		itemPiles.clear();
		piles.clear();
		lootDirty = true;
		shardItems.clear();
		ownShards.clear();
		alerter.stopLoops();
		shardsOnGround = 0;
		shardTiles = NO_TILES;
		lootItems.clear();
		lootTiles = NO_TILES;
	}

	private boolean isValuable(TileItem item, boolean fromKill) {
		int from = settings.lootValue;
		if (from <= 0 || !(fromKill || isOwned(item))) return false;
		Drop drop = resolveDrop(item.getId());
		return drop != null && drop != Drop.BLOOD_SHARD && item.getQuantity() * valueOf(item.getId(), drop) >= from;
	}

	private void refreshLootTiles() {
		lootTiles = new LinkedHashSet<>(lootItems.values()).toArray(NO_TILES);
	}

	private void rescanLoot() {
		lootItems.clear();
		WorldView view = client.getTopLevelWorldView();
		for (Pile pile : piles.values()) {
			LocalPoint at = view == null ? null : LocalPoint.fromWorld(view, (int) (pile.key >> 20 & 0xFFFFF), (int) (pile.key & 0xFFFFF));
			if (at == null) continue;
			for (TileItem item : pile.items) {
				if (isValuable(item, false)) lootItems.put(item, at);
			}
		}
		refreshLootTiles();
		refreshAllPiles();
	}

	private void refreshShards() {
		shardsOnGround = shardItems.size();
		shardTiles = new LinkedHashSet<>(shardItems.values()).toArray(NO_TILES);
	}

	private static long pileKey(int x, int y, int plane) {
		return ((long) plane << 40) | ((long) x << 20) | y;
	}

	//Called from the side panel's buttons on the Swing thread
	public void resetSession() {
		killTracker.reset();
		gp = 0;
		sessionShards = 0;
	}

	public void resetDryStreak() {
		clientThread.invoke(() -> {
			killsSinceShard = 0;
			saveTotals();
		});
	}

	private void loadProfile() {
		totalKills = getProfileInt(KEY_TOTAL_KILLS, 0);
		totalShards = getProfileInt(KEY_TOTAL_SHARDS, 0);
		killsSinceShard = getProfileInt(KEY_KILLS_SINCE_SHARD, 0);
		wornRingCharges = getProfileInt(KEY_RING_CHARGES, -1);
		ringChargesDirty = false;
		refreshSipPacer();
	}

	private int getProfileInt(String key, int fallback) {
		Integer value = configManager.getRSProfileConfiguration(VyreWatchConfig.GROUP, key, Integer.class);
		return value == null ? fallback : value;
	}

	private void saveTotals() {
		configManager.setRSProfileConfiguration(VyreWatchConfig.GROUP, KEY_TOTAL_KILLS, totalKills);
		configManager.setRSProfileConfiguration(VyreWatchConfig.GROUP, KEY_TOTAL_SHARDS, totalShards);
		configManager.setRSProfileConfiguration(VyreWatchConfig.GROUP, KEY_KILLS_SINCE_SHARD, killsSinceShard);
	}

	static boolean isDarkmeyer(WorldPoint point) {
		return point != null && isDarkmeyer(point.getX(), point.getY());
	}

	static boolean isDarkmeyer(int worldX, int worldY) {
		return DARKMEYER_REGIONS.contains(((worldX >> 6) << 8) | (worldY >> 6));
	}

	static int guideSpot(WorldPoint point, int guiding) {
		if (point == null || spotIndex(point) >= 0) return -1;
		int nearest = 0;
		for (int i = 1; i < SPOTS.length; i++) {
			if (SPOTS[i].distanceTo2D(point) < SPOTS[nearest].distanceTo2D(point)) nearest = i;
		}
		return guiding < 0 && SPOTS[nearest].distanceTo2D(point) < GUIDE_FROM_TILES ? -1 : nearest;
	}

	private void updateGuidePath(WorldPoint location) {
		if (guideSpot < 0) {
			guidePath = null;
			guideFrom = null;
			return;
		}
		if (spotStepsStale) {
			spotStepsStale = false;
			Arrays.fill(spotSteps, null);
			guideFrom = null;
		}
		if (location.equals(guideFrom)) return;
		guideFrom = location;
		WorldView view = client.getTopLevelWorldView();
		CollisionData[] maps = view == null ? null : view.getCollisionMaps();
		LocalPoint here = view == null ? null : LocalPoint.fromWorld(view, location);
		CollisionData map = maps == null || here == null ? null : maps[location.getPlane()];
		if (map == null) {
			guidePath = null;
			return;
		}
		int[][] flags = map.getFlags();
		int[] best = null;
		for (int i = 0; i < SPOTS.length; i++) {
			if (spotSteps[i] == null) {
				LocalPoint spot = LocalPoint.fromWorld(view, SPOTS[i]);
				spotSteps[i] = spot == null ? new int[0] : SpotPath.distances(flags, spot.getSceneX(), spot.getSceneY());
			}
			int[] path = spotSteps[i].length == 0 ? null : SpotPath.path(flags, spotSteps[i], here.getSceneX(), here.getSceneY());
			if (path == null || best != null && path.length >= best.length) continue;
			best = path;
			guideSpot = i;
		}
		guidePath = best;
	}

	static int spotIndex(WorldPoint point) {
		if (point == null) return -1;
		for (int i = 0; i < SPOTS.length; i++) {
			if (SPOTS[i].equals(point)) return i;
		}
		return -1;
	}

	static boolean fillsSlot(Item item) {
		return item.getId() >= 0 && item.getQuantity() > 0;
	}

	static boolean isSentinel(NPC npc) {
		int id = npc.getId();
		if (id >= SENTINEL_FIRST_ID && id <= SENTINEL_LAST_ID) return true;
		return SENTINEL_NAME.equals(npc.getName());
	}

	static boolean isGrave(NPC npc) {
		int id = npc.getId();
		if (id >= GRAVE_FIRST_ID && id <= GRAVE_LAST_ID) return true;
		return GRAVE_NAME.equals(npc.getName());
	}

	private static boolean isKeptObject(int id) {
		return id == DARKM_ALTAR || id == DARKM_BANKBOOTH || id == DARKM_DEPOSIT_BOX;
	}

	//Darkmeyer's doors, kept only inside the bank and chancel footprints
	private static boolean isDoor(int id) {
		switch (id) {
			case 39372: //DARKM_POOR_DOOR_CLOSED
			case 39373: //DARKM_POOR_DOOR_OPEN
			case 39406: //DARKM_MIDDLE_DOOR_CLOSED
			case 39407: //DARKM_MIDDLE_DOOR_CLOSED_NOOP
			case 39408: //DARKM_MIDDLE_DOOR_OPEN
			case 39409: //DARKM_MIDDLE_DOOR_OPEN_NOOP
			case 39481: //DARKM_RICH_DOOR_CLOSED
			case 39482: //DARKM_RICH_DOOR_OPEN
				return true;
			default:
				return false;
		}
	}

	@Override
	public boolean addEntity(Renderable renderable, boolean ui) {
		if (!inDarkmeyer) return true;

		Settings settings = this.settings;
		if (renderable instanceof Player) {
			if (!settings.hidePlayers || renderable == client.getLocalPlayer()) return true;
			if (settings.hideFriends) return false;
			Player player = (Player) renderable;
			return player.isFriend() || player.isFriendsChatMember() || player.isClanMember();
		}

		if (renderable instanceof NPC) {
			if (!settings.hideNpcs) return true;
			if (ui && !settings.hideNpcHealthBars) return true;
			return isNpcAllowed((NPC) renderable);
		}

		if (renderable instanceof TileItem) {
			if (!settings.hideDrops) return true;
			return isGroundItemAllowed((TileItem) renderable);
		}

		//Projectiles and graphics are untouched
		return true;
	}

	private boolean isNpcAllowed(NPC npc) {
		if (npc == client.getFollower()) return true;
		//Your grave must stay clickable to loot it after a death
		if (isGrave(npc)) return true;
		Player local = client.getLocalPlayer();
		if (local != null && npc.getInteracting() == local) return true;
		if (!isSentinel(npc)) return false;
		if (local != null && local.getInteracting() == npc) return true;
		//A dying sentinel stays visible only if it was your kill
		if (npcUtil.isDying(npc)) return damagedSentinels.contains(npc.getIndex());
		return npc.getHealthRatio() < 0;
	}

	private boolean isGroundItemAllowed(TileItem item) {
		Pile pile = itemPiles.get(item);
		return pile == null ? isVisibleItem(item) : pile.visible;
	}

	private boolean isVisibleItem(TileItem item) {
		Drop drop = resolveDrop(item.getId());
		if (drop != null) return drop.isLocked() || settings.shownDrops.contains(drop) || lootItems.containsKey(item);
		return isOwned(item);
	}

	//Dropped by you or your group, or loot that is yours
	private static boolean isOwned(TileItem item) {
		int owner = item.getOwnership();
		return owner == TileItem.OWNERSHIP_SELF || owner == TileItem.OWNERSHIP_GROUP;
	}

	private Drop resolveDrop(int itemId) {
		return dropCache.computeIfAbsent(itemId, id -> {
			int unnoted = itemManager.canonicalize(id);
			String name = itemManager.getItemComposition(unnoted).getName();
			return Optional.ofNullable(Drop.forItem(unnoted, name));
		}).orElse(null);
	}

	@Override
	public boolean drawTile(Scene scene, Tile tile) {
		return !settings.hideTerrain || !cullScene || scene.isInstance();
	}

	@Override
	public boolean drawObject(Scene scene, TileObject object) {
		if (object instanceof ItemLayer) return shouldDrawPile(scene, (ItemLayer) object);

		if (object instanceof GameObject) {
			Renderable renderable = ((GameObject) object).getRenderable();
			if (renderable instanceof Actor || renderable instanceof Projectile || renderable instanceof TileItem
				|| renderable instanceof GraphicsObject || renderable instanceof RuneLiteObject) {
				return true;
			}
		}

		if (!settings.hideScenery || !cullScene || scene.isInstance()) return true;

		int id = object.getId();
		if (isKeptObject(id)) return true;
		if (!isDoor(id)) return false;
		WorldPoint location = WorldPoint.fromLocal(scene, object.getX(), object.getY(), 0);
		return isBankOrChancel(location.getX(), location.getY());
	}

	private boolean shouldDrawPile(Scene scene, ItemLayer layer) {
		if (!settings.hideDrops || !inDarkmeyer || scene.isInstance()) return true;
		long key = pileKey(scene.getBaseX() + (layer.getX() >> 7), scene.getBaseY() + (layer.getY() >> 7), layer.getPlane());
		Pile pile = piles.get(key);
		//A pile we have not seen spawn is left alone rather than hidden
		return pile == null || pile.visible;
	}

	private static boolean isBankOrChancel(int x, int y) {
		return (x >= BANK_MIN_X && x <= BANK_MAX_X && y >= BANK_MIN_Y && y <= BANK_MAX_Y)
			|| (x >= CHANCEL_MIN_X && x <= CHANCEL_MAX_X && y >= CHANCEL_MIN_Y && y <= CHANCEL_MAX_Y);
	}

	private static BufferedImage createIcon() {
		BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = icon.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(178, 34, 52));
		g.fillPolygon(new int[]{8, 14, 8, 2}, new int[]{1, 8, 15, 8}, 4);
		g.setColor(new Color(240, 120, 130));
		g.fillPolygon(new int[]{8, 11, 8, 5}, new int[]{4, 8, 12, 8}, 4);
		g.dispose();
		return icon;
	}
}
