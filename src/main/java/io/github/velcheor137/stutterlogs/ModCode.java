package io.github.velcheor137.stutterlogs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Tells which mod a stack frame belongs to: by package, or by mixin for code merged into other classes. */
final class ModCode {
	private static final String MERGED = "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";

	private static volatile Map<String, String> packages = Map.of();
	private static final Map<String, String> MIXINS = new ConcurrentHashMap<>();

	private ModCode() {
	}

	/** Reading hundreds of jars takes a while, so it must not delay the launch. */
	static void scanInBackground() {
		Thread thread = new Thread(() -> {
			Map<String, String> found = new TreeMap<>();
			for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
				if (mod.getMetadata().getType().equals("builtin")) {
					continue; // Minecraft and Java
				}
				TreeSet<String> names = new TreeSet<>();
				for (Path root : mod.getRootPaths()) {
					collectPackages(root, names);
				}
				if (!names.isEmpty()) {
					found.put(mod.getMetadata().getId(), String.join(",", topmost(names)));
				}
			}
			packages = found;
			found.forEach((mod, value) -> SessionInfo.info("modPackages", mod, value));
		}, "StutterLogs Mod Scanner");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		thread.start();
	}

	static void collectPackages(Path root, Collection<String> names) {
		try (Stream<Path> files = Files.walk(root)) {
			files.filter(file -> file.toString().endsWith(".class") && file.getParent() != null)
				.map(file -> root.relativize(file.getParent()).toString().replace('\\', '/').replace('/', '.'))
				.filter(name -> !name.isEmpty() && !name.startsWith("META-INF"))
				.forEach(names::add);
		} catch (IOException e) {
			StutterLogs.LOGGER.warn("Could not list the classes of {}", root, e);
		}
	}

	/** Drops packages already covered by a parent package in the same mod. */
	static Collection<String> topmost(TreeSet<String> names) {
		TreeSet<String> result = new TreeSet<>();
		for (String name : names) {
			boolean covered = false;
			for (int dot = name.lastIndexOf('.'); dot > 0 && !covered; dot = name.lastIndexOf('.', dot - 1)) {
				covered = names.contains(name.substring(0, dot));
			}
			if (!covered) {
				result.add(name);
			}
		}
		return result;
	}

	static void emit(BiConsumer<String, Map<String, String>> sink) {
		sink.accept("modPackages", packages);
		sink.accept("mixinMethods", MIXINS);
	}

	/** One line per merged method: "methodName(descriptor) mixinClass". */
	static String mergedMethods(ClassNode node) {
		StringBuilder text = new StringBuilder();
		for (MethodNode method : node.methods) {
			if (method.visibleAnnotations == null) {
				continue;
			}
			for (AnnotationNode annotation : method.visibleAnnotations) {
				if (annotation.desc.equals(MERGED)) {
					int value = annotation.values.indexOf("mixin") + 1;
					text.append(method.name).append(method.desc).append(' ').append(annotation.values.get(value)).append('\n');
				}
			}
		}
		return text.toString();
	}

	static void mixinsApplied(ClassNode node) {
		String methods = mergedMethods(node);
		if (!methods.isEmpty()) {
			MIXINS.put(node.name.replace('/', '.'), methods);
		}
	}
}
