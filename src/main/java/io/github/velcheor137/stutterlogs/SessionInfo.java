package io.github.velcheor137.stutterlogs;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** Describes the environment: hardware, Java, mods and graphics settings. */
public final class SessionInfo {
	private static final List<String> CONFIG_FILES = List.of("sodium-options.json", "iris.properties");
	/** Irrelevant or personal: key bindings, volumes, last server address, headphones name. */
	private static final List<String> SKIPPED_OPTIONS = List.of("key_", "soundCategory_", "soundDevice", "lastServer");

	private static volatile String gpu = "unknown";

	private SessionInfo() {
	}

	/** The GPU name can only be read on the render thread. */
	public static void setGpu(String description) {
		gpu = description;
		info("system", "gpu", description);
	}

	static void emit() {
		FabricLoader loader = FabricLoader.getInstance();
		info("system", "os", System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
		info("system", "cpuThreads", String.valueOf(Runtime.getRuntime().availableProcessors()));
		info("system", "gpu", gpu);
		info("java", "version", System.getProperty("java.vendor") + " " + System.getProperty("java.vm.version"));
		info("java", "maxHeapMb", String.valueOf(Runtime.getRuntime().maxMemory() / 1024 / 1024));
		info("java", "gc", ManagementFactory.getGarbageCollectorMXBeans().stream().map(GarbageCollectorMXBean::getName).collect(Collectors.joining(", ")));
		info("java", "args", String.join(" ", tuningArgs(ManagementFactory.getRuntimeMXBean().getInputArguments())));
		for (ModContainer mod : loader.getAllMods()) {
			info("mod", mod.getMetadata().getId(), mod.getMetadata().getVersion().getFriendlyString());
		}
		for (String line : graphicsOptions(read(loader.getGameDir().resolve("options.txt")))) {
			int colon = line.indexOf(':');
			info("option", line.substring(0, colon), line.substring(colon + 1));
		}
		for (String name : CONFIG_FILES) {
			List<String> lines = read(loader.getConfigDir().resolve(name));
			if (!lines.isEmpty()) {
				info("config", name, String.join("\n", lines));
			}
		}
		ModCode.emit((category, values) -> values.forEach((key, value) -> info(category, key, value)));
	}

	/** Memory and GC flags only: -D properties set by launchers may contain secrets. */
	static List<String> tuningArgs(List<String> args) {
		return args.stream().filter(arg -> arg.startsWith("-X")).toList();
	}

	static List<String> graphicsOptions(List<String> lines) {
		return lines.stream()
			.filter(line -> line.indexOf(':') > 0 && SKIPPED_OPTIONS.stream().noneMatch(line::startsWith))
			.toList();
	}

	private static List<String> read(Path file) {
		if (!Files.isRegularFile(file)) {
			return List.of();
		}
		try {
			return Files.readAllLines(file);
		} catch (IOException e) {
			StutterLogs.LOGGER.warn("Could not read {}", file.getFileName(), e);
			return List.of();
		}
	}

	static void info(String category, String key, String value) {
		Events.Info event = new Events.Info();
		event.category = category;
		event.key = key;
		event.value = value;
		event.commit();
	}
}
