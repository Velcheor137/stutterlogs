package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.velcheor137.stutterlogs.Events;
import io.github.velcheor137.stutterlogs.StallWatcher;
import io.github.velcheor137.stutterlogs.ZoneRecorder;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Unique
	private final ZoneRecorder stutterlogs$zones = new ZoneRecorder();

	@ModifyReturnValue(method = "createProfiler", at = @At("RETURN"))
	private ProfilerFiller stutterlogs$recordZones(ProfilerFiller original) {
		return ProfilerFiller.combine(original, stutterlogs$zones);
	}

	@WrapMethod(method = "tickServer")
	private void stutterlogs$tick(BooleanSupplier hasTime, Operation<Void> original) {
		MinecraftServer server = (MinecraftServer) (Object) this;
		Events.ServerTick event = new Events.ServerTick();
		long watch = StallWatcher.SERVER.enter();
		event.begin();
		try {
			original.call(hasTime);
		} finally {
			event.end();
			StallWatcher.SERVER.exit(watch);
		}
		event.tick = server.getTickCount();
		event.players = server.getPlayerCount();
		for (ServerLevel level : server.getAllLevels()) {
			event.loadedChunks += level.getChunkSource().getLoadedChunksCount();
		}
		event.commit();
	}
}
