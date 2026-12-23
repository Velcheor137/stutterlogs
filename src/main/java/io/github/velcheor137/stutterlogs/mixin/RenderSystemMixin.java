package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.velcheor137.stutterlogs.FrameProbe;
import io.github.velcheor137.stutterlogs.StallWatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderSystem.class)
abstract class RenderSystemMixin {
	@WrapOperation(method = "flipFrame", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", remap = false))
	private static void stutterlogs$swap(long window, Operation<Void> original) {
		long start = System.nanoTime();
		original.call(window);
		FrameProbe.current.swapTime += System.nanoTime() - start;
	}

	@WrapMethod(method = "pollEvents")
	private static void stutterlogs$poll(Operation<Void> original) {
		long start = System.nanoTime();
		original.call();
		FrameProbe.current.pollEventsTime += System.nanoTime() - start;
	}

	@WrapMethod(method = "limitDisplayFPS")
	private static void stutterlogs$limit(int fps, Operation<Void> original) {
		StallWatcher.RENDER.exit(0); // a deliberate wait is not a stall
		long start = System.nanoTime();
		original.call(fps);
		FrameProbe.current.limiterTime += System.nanoTime() - start;
	}
}
