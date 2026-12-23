package io.github.velcheor137.stutterlogs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class ModCodeTest {
	@Test
	void findsPackagesWithClasses(@TempDir Path root) throws Exception {
		for (String file : List.of("a/b/Main.class", "a/b/c/Inner.class", "assets/a/icon.png", "META-INF/versions/9/x/Y.class", "Root.class")) {
			Files.createDirectories(root.resolve(file).getParent());
			Files.createFile(root.resolve(file));
		}
		TreeSet<String> names = new TreeSet<>();
		ModCode.collectPackages(root, names);
		assertEquals(List.of("a.b", "a.b.c"), List.copyOf(names));
	}

	@Test
	void unreadableRootIsSkipped(@TempDir Path root) {
		TreeSet<String> names = new TreeSet<>();
		ModCode.collectPackages(root.resolve("missing"), names);
		assertEquals(0, names.size());
	}

	@Test
	void keepsOnlyTopmostPackages() {
		assertEquals(
			List.of("a.b", "a.bc", "x.y"),
			List.copyOf(ModCode.topmost(new TreeSet<>(List.of("a.b", "a.b.c", "a.b.c.d", "a.bc", "x.y"))))
		);
	}

	@Test
	void listsMethodsMergedByMixins() {
		ClassNode node = new ClassNode();
		MethodNode merged = new MethodNode(Opcodes.ACC_PRIVATE, "handler$abc$mod$tick", "()V", null, null);
		merged.visitAnnotation("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;", true).visit("mixin", "mod.mixin.TickMixin");
		node.methods.add(merged);
		node.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "tick", "()V", null, null));
		assertEquals("handler$abc$mod$tick()V mod.mixin.TickMixin\n", ModCode.mergedMethods(node));
	}
}
