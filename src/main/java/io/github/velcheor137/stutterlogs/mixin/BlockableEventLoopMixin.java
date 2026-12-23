package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.velcheor137.stutterlogs.Events;
import net.minecraft.util.thread.BlockableEventLoop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BlockableEventLoop.class)
abstract class BlockableEventLoopMixin {
	@Shadow
	public abstract String name();

	@WrapMethod(method = "doRunTask")
	private void stutterlogs$task(Runnable task, Operation<Void> original) {
		Events.Task event = new Events.Task();
		event.begin();
		try {
			original.call(task);
		} finally {
			event.end();
			if (event.shouldCommit()) {
				event.loop = name();
				event.task = task.getClass().getName();
				event.commit();
			}
		}
	}
}
