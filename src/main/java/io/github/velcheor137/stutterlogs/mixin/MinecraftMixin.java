package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.velcheor137.stutterlogs.Events;
import io.github.velcheor137.stutterlogs.FrameProbe;
import io.github.velcheor137.stutterlogs.SessionInfo;
import io.github.velcheor137.stutterlogs.ZoneRecorder;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Unique
	private final ZoneRecorder stutterlogs$zones = new ZoneRecorder();

	@ModifyReturnValue(method = "constructProfiler", at = @At("RETURN"))
	private ProfilerFiller stutterlogs$recordZones(ProfilerFiller original) {
		return ProfilerFiller.combine(original, stutterlogs$zones);
	}

	@Inject(method = "run", at = @At("HEAD"))
	private void stutterlogs$describeGpu(CallbackInfo ci) {
		var device = RenderSystem.getDevice();
		SessionInfo.setGpu(device.getVendor() + " | " + device.getRenderer() + " | " + device.getVersion());
	}

	@WrapMethod(method = "runTick")
	private void stutterlogs$frame(boolean tick, Operation<Void> original) {
		FrameProbe.run(() -> original.call(tick));
	}

	@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;tick()V"))
	private void stutterlogs$tick(Minecraft minecraft, Operation<Void> original) {
		FrameProbe.tick(minecraft, () -> original.call(minecraft));
	}

	@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"))
	private void stutterlogs$render(GameRenderer renderer, DeltaTracker delta, boolean tick, Operation<Void> original) {
		long start = System.nanoTime();
		original.call(renderer, delta, tick);
		FrameProbe.current.renderTime += System.nanoTime() - start;
	}

	/** Minecraft measures GPU time only for the debug screen; keep the measurement always on. */
	@ModifyExpressionValue(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z"))
	private boolean stutterlogs$measureGpu(boolean original) {
		return true;
	}

	@ModifyExpressionValue(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/TimerQuery$FrameProfile;get()J"))
	private long stutterlogs$gpuTime(long nanos) {
		FrameProbe.lastGpuTime = nanos;
		return nanos;
	}

	@Inject(method = "setScreen", at = @At("HEAD"))
	private void stutterlogs$screen(Screen screen, CallbackInfo ci) {
		FrameProbe.change("screen", screen);
	}

	@Inject(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", at = @At("HEAD"))
	private void stutterlogs$level(ClientLevel level, boolean flag, CallbackInfo ci) {
		FrameProbe.change("level", level);
	}

	@ModifyReturnValue(method = "reloadResourcePacks(ZLnet/minecraft/client/Minecraft$GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
	private CompletableFuture<Void> stutterlogs$reload(CompletableFuture<Void> original) {
		Events.ResourceReload event = new Events.ResourceReload();
		event.begin();
		original.whenComplete((result, error) -> event.commit());
		return original;
	}
}
