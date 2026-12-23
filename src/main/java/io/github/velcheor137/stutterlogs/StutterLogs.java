package io.github.velcheor137.stutterlogs;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.management.ObjectName;
import jdk.jfr.Configuration;
import jdk.jfr.FlightRecorder;
import jdk.jfr.Recording;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Starts one JFR recording per game session; it is written to disk when the game exits. */
public final class StutterLogs implements PreLaunchEntrypoint {
	public static final Logger LOGGER = LoggerFactory.getLogger("StutterLogs");

	private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024 * 1024;

	/** These contain the full command line (with the account access token) or environment variables. */
	static final List<String> SENSITIVE_EVENTS = List.of(
		"jdk.JVMInformation",
		"jdk.InitialSystemProperty",
		"jdk.InitialEnvironmentVariable",
		"jdk.SystemProcess"
	);

	/** Whole-VM walks at every chunk rotation: they can cause pauses themselves and say nothing about stutters. */
	private static final List<String> COSTLY_EVENTS = List.of("jdk.ThreadDump", "jdk.ClassLoaderStatistics");

	@Override
	public void onPreLaunch() {
		try {
			if (!FlightRecorder.isAvailable()) {
				LOGGER.error("Java Flight Recorder is not available in this Java, nothing will be recorded");
				return;
			}

			Path gameDir = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
			Path dir = Files.createDirectories(gameDir.resolve("stutterlogs"));
			configureJfr(gameDir);

			Recording recording = new Recording(settings());
			recording.setName("StutterLogs");
			recording.setToDisk(true);
			recording.setMaxSize(MAX_SIZE_BYTES);
			recording.setDumpOnExit(true);
			Path file = dir.resolve("stutterlog-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".jfr");
			recording.setDestination(file);
			FlightRecorder.addPeriodicEvent(Events.Info.class, SessionInfo::emit);
			recording.start();
			StallWatcher.start();
			ModCode.scanInBackground();
			LOGGER.info("Recording started, the file will appear after the game exits: {}", file);
		} catch (Exception e) {
			LOGGER.error("Could not start the recording", e);
		}
	}

	static Map<String, String> settings() throws Exception {
		Map<String, String> settings = new HashMap<>(Configuration.getConfiguration("profile").getSettings());
		settings.put("jdk.ExecutionSample#period", "10 ms");
		settings.put("jdk.NativeMethodSample#period", "10 ms");
		settings.put("jdk.ThreadCPULoad#period", "1 s");
		for (String event : List.of("jdk.FileRead", "jdk.FileWrite", "jdk.JavaMonitorEnter", "jdk.SafepointBegin", "jdk.ExecuteVMOperation", "jdk.ClassLoad")) {
			settings.put(event + "#enabled", "true");
			settings.put(event + "#threshold", "1 ms");
		}
		settings.put("jdk.Compilation#threshold", "10 ms");
		// Minecraft's own events that it leaves disabled by default
		for (String event : List.of("ChunkGeneration", "StructureGeneration", "ChunkRegionRead", "ChunkRegionWrite", "PacketReceived", "PacketSent")) {
			settings.put("minecraft." + event + "#enabled", "true");
		}
		for (String event : SENSITIVE_EVENTS) {
			settings.put(event + "#enabled", "false");
		}
		for (String event : COSTLY_EVENTS) {
			settings.put(event + "#enabled", "false");
		}
		return settings;
	}

	/** Only possible before JFR initializes. Not critical: on failure JFR keeps its defaults. */
	private static void configureJfr(Path gameDir) {
		try {
			// Modded stacks are deeper than the default 64 frames
			jfrConfigure("stackdepth=256");
			// Keep temporary chunks next to the result, so they can be found if the game is killed.
			// A relative path avoids quoting problems with spaces and non-ASCII user names.
			if (gameDir.equals(Path.of("").toAbsolutePath().normalize())) {
				Files.createDirectories(gameDir.resolve("stutterlogs/chunks"));
				jfrConfigure("repositorypath=stutterlogs/chunks");
			}
		} catch (Exception e) {
			LOGGER.warn("Could not configure JFR, using its defaults", e);
		}
	}

	private static void jfrConfigure(String argument) throws Exception {
		ManagementFactory.getPlatformMBeanServer().invoke(
			new ObjectName("com.sun.management:type=DiagnosticCommand"),
			"jfrConfigure",
			new Object[] {new String[] {argument}},
			new String[] {String[].class.getName()}
		);
	}
}
