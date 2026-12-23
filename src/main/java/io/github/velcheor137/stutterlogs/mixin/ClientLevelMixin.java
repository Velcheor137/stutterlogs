package io.github.velcheor137.stutterlogs.mixin;

import io.github.velcheor137.stutterlogs.Events;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "onChunkLoaded", at = @At("HEAD"))
	private void stutterlogs$load(ChunkPos pos, CallbackInfo ci) {
		stutterlogs$commit(pos, true);
	}

	@Inject(method = "unload", at = @At("HEAD"))
	private void stutterlogs$unload(LevelChunk chunk, CallbackInfo ci) {
		stutterlogs$commit(chunk.getPos(), false);
	}

	@Unique
	private static void stutterlogs$commit(ChunkPos pos, boolean loaded) {
		Events.ClientChunk event = new Events.ClientChunk();
		event.x = pos.x;
		event.z = pos.z;
		event.loaded = loaded;
		event.commit();
	}
}
