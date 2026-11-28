package com.vyrewatch;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.Notifier;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.FlashNotification;
import net.runelite.client.config.Notification;
import net.runelite.client.config.NotificationSound;
import net.runelite.client.config.RequestFocusType;
import net.runelite.client.ui.ClientUI;
import net.runelite.client.util.Filepath;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.awt.TrayIcon;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Singleton
class Alerter {
	//Resource folder of the built-in sounds, relative to this class
	private static final String SOUNDS = "sounds/";
	static final String FOLDER = "sounds";
	private static final String EXTENSION = ".wav";
	private static final long MIN_LOOP_MILLIS = 250;
	private static final long UNKNOWN_LOOP_MILLIS = 1000;
	private static final long FADE_MILLIS = 80;
	private static final int FADE_STEPS = 8;

	private final ConfigManager configManager;
	private final Notifier notifier;
	private final AudioPlayer audioPlayer;
	private final ScheduledExecutorService executor;
	private final ClientUI clientUI;
	private final EdgeFlashOverlay edgeFlash;
	private Callable<Filepath> folderSource;
	private Filepath folder;
	private Runnable onChange;
	@Getter
	private volatile List<String> soundFiles;
	@Getter
	private volatile String folderPath;
	private final Map<Alert, Integer> loops = new EnumMap<>(Alert.class);
	private int nextLoopId;
	private final Map<Alert, Clip> clips = new EnumMap<>(Alert.class);
	private final Map<Alert, String> clipSounds = new EnumMap<>(Alert.class);
	private final int[] stops = new int[Alert.values().length];
	private final int[] pending = new int[Alert.values().length];
	private volatile Supplier<Settings> settingsSource;

	@Inject
	Alerter(ConfigManager configManager, Notifier notifier, AudioPlayer audioPlayer, ScheduledExecutorService executor, ClientUI clientUI,
		EdgeFlashOverlay edgeFlash) {
		this.configManager = configManager;
		this.notifier = notifier;
		this.audioPlayer = audioPlayer;
		this.executor = executor;
		this.clientUI = clientUI;
		this.edgeFlash = edgeFlash;
	}

	void start(Callable<Filepath> folderSource, Runnable onChange) {
		synchronized (this) {
			this.folderSource = folderSource;
			this.folder = null;
		}
		this.onChange = onChange;
		rescan(null);
	}

	void rescan(Runnable then) {
		executor.execute(() -> {
			scan();
			if (then != null) then.run();
		});
	}

	private synchronized Filepath folder() {
		if (folder != null) return folder;
		if (folderSource == null) return null;
		try {
			Filepath dir = folderSource.call();
			dir.createDirectories();
			folder = dir;
			folderPath = dir.toString();
		} catch (Exception e) {
			log.debug("Vyre Watch cannot create the sounds folder", e);
		}
		return folder;
	}

	//Executor
	private void scan() {
		Filepath dir = folder();
		if (dir == null) return;
		List<String> names;
		try (Stream<Filepath> walk = dir.walk(1)) {
			names = walk.filter(f -> f.getFileName().toLowerCase(Locale.ROOT).endsWith(EXTENSION) && f.isFile())
				.map(Filepath::getFileName).sorted(String.CASE_INSENSITIVE_ORDER).collect(Collectors.toList());
		} catch (Exception e) {
			log.debug("Vyre Watch cannot read the sounds folder", e);
			return;
		}
		if (names.equals(soundFiles)) return;
		soundFiles = names;
		Runnable changed = onChange;
		if (changed != null) changed.run();
	}

	boolean popupPossible() {
		return clientUI.getTrayIcon() != null;
	}

	void fire(Alert alert, Settings settings, String message) {
		if (!settings.alertOn(alert)) return;
		play(alert, settings);
		boolean flash = settings.flash.contains(alert);
		boolean popup = settings.popup.contains(alert);
		if (flash && settings.edges.contains(alert)) {
			edgeFlash.start(alert, settings.flashColor(alert), settings.flashStyle);
			flash = false;
		}
		Notification notification = new Notification(true, true, true, popup, TrayIcon.MessageType.NONE, RequestFocusType.OFF,
			NotificationSound.OFF, null, 0, 0, false, flash ? settings.flashStyle : FlashNotification.DISABLED, settings.flashColor(alert), true);
		notifier.notify(notification, message);
	}

	void test(Alert alert, Settings settings) {
		fire(alert, settings, alert.sample);
		String sound = settings.sounds.get(alert);
		if (!alert.repeats() || sound == null || settings.soundVolume <= 0) return;
		executor.execute(() -> {
			long every;
			try {
				every = period(alert, sound);
			} catch (Exception e) {
				log.debug("Vyre Watch cannot time {} for {}", sound, alert, e);
				return;
			}
			executor.schedule(() -> play(alert, settings), every, TimeUnit.MILLISECONDS);
		});
	}

	synchronized void loop(Alert alert, Supplier<Settings> settings) {
		if (!alert.repeats() || loops.containsKey(alert)) return;
		settingsSource = settings;
		int id = ++nextLoopId;
		loops.put(alert, id);
		executor.execute(() -> startLoop(alert, settings, id));
	}

	synchronized void stopLoop(Alert alert) {
		if (loops.remove(alert) == null) return;
		stops[alert.ordinal()]++;
		Clip clip = clips.remove(alert);
		clipSounds.remove(alert);
		if (clip != null) executor.execute(() -> fadeOut(clip));
	}

	synchronized void stopLoops() {
		for (Alert alert : Alert.values()) stopLoop(alert);
	}

	void settingsChanged(Settings settings) {
		executor.execute(() -> {
			for (Alert alert : Alert.values()) {
				Clip clip;
				synchronized (this) {
					if (!loops.containsKey(alert)) continue;
					clip = clips.get(alert);
					String sound = settings.sounds.get(alert);
					if (clip != null && sound != null && settings.soundVolume > 0 && sound.equals(clipSounds.get(alert))) {
						setGain(clip, gain(settings.soundVolume));
						continue;
					}
					if (clip == null && pending[alert.ordinal()] > 0) continue;
					clips.remove(alert);
					clipSounds.remove(alert);
				}
				if (clip != null) fadeOut(clip);
				play(alert, settings);
			}
		});
	}

	//Executor
	private void startLoop(Alert alert, Supplier<Settings> source, int id) {
		Clip clip;
		synchronized (this) {
			if (!Integer.valueOf(id).equals(loops.get(alert))) return;
			clip = clips.get(alert);
			//Still loading, and loops once it starts
			if (clip == null && pending[alert.ordinal()] > 0) return;
		}
		if (clip != null) {
			clip.loop(Clip.LOOP_CONTINUOUSLY);
			return;
		}
		Settings settings = source.get();
		if (settings != null) play(alert, settings);
	}

	private void clipStopped(Alert alert, Clip clip) {
		synchronized (this) {
			if (clips.get(alert) != clip) return;
			clips.remove(alert);
			clipSounds.remove(alert);
			if (!loops.containsKey(alert) || pending[alert.ordinal()] > 0) return;
		}
		Settings settings = settingsSource == null ? null : settingsSource.get();
		if (settings != null) play(alert, settings);
	}

	private void fadeOut(Clip clip) {
		if (!clip.isOpen()) return;
		if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
			clip.stop();
			return;
		}
		FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
		fadeStep(clip, volume, volume.getValue(), 1);
	}

	private void fadeStep(Clip clip, FloatControl volume, float from, int step) {
		if (!clip.isOpen()) return;
		if (step >= FADE_STEPS) {
			clip.stop();
			return;
		}
		volume.setValue(Math.max(volume.getMinimum(), from + 20f * (float) Math.log10(1f - (float) step / FADE_STEPS)));
		executor.schedule(() -> fadeStep(clip, volume, from, step + 1), FADE_MILLIS / FADE_STEPS, TimeUnit.MILLISECONDS);
	}

	long period(Alert alert, String sound) throws Exception {
		return Math.max(MIN_LOOP_MILLIS, millis(alert, sound));
	}

	//Executor. How long the sound plays for
	long millis(Alert alert, String sound) throws Exception {
		try (InputStream in = open(alert, sound); AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
			long frames = audio.getFrameLength();
			return frames <= 0 ? UNKNOWN_LOOP_MILLIS : (long) (frames * 1000 / audio.getFormat().getFrameRate());
		}
	}

	private InputStream open(Alert alert, String sound) throws IOException {
		BuiltInSound builtIn = alert.builtIn(sound);
		if (builtIn != null) {
			InputStream in = Alerter.class.getResourceAsStream(SOUNDS + builtIn.file);
			if (in == null) throw new IOException("no built-in sound");
			return in;
		}
		Filepath dir = folder();
		if (dir == null) throw new IOException("no sounds folder");
		return dir.joinSegment(sound).openInputStream();
	}

	//Plays the alert's sound, if it has one and the volume is not 0
	private void play(Alert alert, Settings settings) {
		String sound = settings.sounds.get(alert);
		int volume = settings.soundVolume;
		if (sound == null || volume <= 0) return;
		//Loaded and started off the calling thread, as the notifier does
		float gain = gain(volume);
		boolean repeats = alert.repeats();
		int stop;
		synchronized (this) {
			stop = stops[alert.ordinal()];
			if (repeats) pending[alert.ordinal()]++;
		}
		executor.submit(() -> {
			try {
				BuiltInSound builtIn = alert.builtIn(sound);
				if (repeats) {
					playClip(alert, sound, gain, stop);
				} else if (builtIn != null) {
					audioPlayer.play(Alerter.class, SOUNDS + builtIn.file, gain);
				} else {
					Filepath dir = folder();
					if (dir != null) audioPlayer.play(dir.joinSegment(sound), gain);
				}
			} catch (Exception e) {
				log.warn("Could not play {} for {}", sound, alert, e);
			} finally {
				if (repeats) {
					synchronized (this) {
						pending[alert.ordinal()]--;
					}
				}
			}
		});
	}

	//Volume maps to decibels the same way the notifier's does
	private static float gain(int volume) {
		return 20f * (float) Math.log10(volume / 100f);
	}

	private static void setGain(Clip clip, float gain) {
		if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
		FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
		volume.setValue(Math.max(volume.getMinimum(), Math.min(volume.getMaximum(), gain)));
	}

	private void playClip(Alert alert, String sound, float gain, int stop) throws Exception {
		Clip clip = AudioSystem.getClip();
		try (InputStream in = open(alert, sound); AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
			clip.open(audio);
		} catch (Exception e) {
			clip.close();
			throw e;
		}
		setGain(clip, gain);
		clip.addLineListener(event -> {
			if (event.getType() != LineEvent.Type.STOP) return;
			clip.close();
			clipStopped(alert, clip);
		});
		synchronized (this) {
			if (stops[alert.ordinal()] != stop) {
				clip.close();
				return;
			}
			boolean looping = loops.containsKey(alert);
			if (looping && clips.containsKey(alert)) {
				clip.start();
				return;
			}
			//A one shot before it, if any, plays out and closes itself
			clips.put(alert, clip);
			clipSounds.put(alert, sound);
			if (looping) {
				clip.loop(Clip.LOOP_CONTINUOUSLY);
			} else {
				clip.start();
			}
		}
	}

	//A .wav in the sounds folder, by its file name
	void useFile(Alert alert, String name) {
		set(alert.soundKey, name);
	}

	void useBuiltIn(Alert alert, BuiltInSound sound) {
		if (sound == alert.defaultSound) {
			useDefault(alert);
		} else {
			set(alert.soundKey, sound.key);
		}
	}

	void useDefault(Alert alert) {
		if (alert.quietByDefault()) {
			set(alert.soundKey, Alert.DEFAULT);
		} else {
			configManager.unsetConfiguration(VyreWatchConfig.GROUP, alert.soundKey);
		}
	}

	void setSound(Alert alert, boolean on) {
		if (on) {
			useDefault(alert);
		} else if (alert.quietByDefault()) {
			configManager.unsetConfiguration(VyreWatchConfig.GROUP, alert.soundKey);
		} else {
			set(alert.soundKey, Alert.NONE);
		}
	}

	void cycleFlash(Alert alert, Settings settings) {
		boolean on = settings.flash.contains(alert);
		if (on && settings.edges.contains(alert)) {
			set(alert.flashKey, false);
			return;
		}
		Set<Alert> edges = EnumSet.copyOf(settings.edges);
		if (on) {
			edges.add(alert);
		} else {
			edges.remove(alert);
		}
		set(VyreWatchConfig.EDGE_FLASH, Alert.edgesKey(edges));
		if (!on) set(alert.flashKey, true);
	}

	void setPopup(Alert alert, boolean on) {
		set(alert.popupKey, on);
	}

	//Every alert back to stock
	void resetAll() {
		for (Alert alert : Alert.values()) {
			configManager.unsetConfiguration(VyreWatchConfig.GROUP, alert.soundKey);
			configManager.unsetConfiguration(VyreWatchConfig.GROUP, alert.flashKey);
			configManager.unsetConfiguration(VyreWatchConfig.GROUP, alert.popupKey);
		}
		configManager.unsetConfiguration(VyreWatchConfig.GROUP, VyreWatchConfig.EDGE_FLASH);
	}

	private void set(String key, Object value) {
		configManager.setConfiguration(VyreWatchConfig.GROUP, key, value);
	}
}
