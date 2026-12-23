package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.velcheor137.stutterlogs.Events;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
abstract class PacketHandleMixin {
	@Shadow
	@Final
	private Packet<?> packet;

	@WrapMethod(method = "handle")
	private void stutterlogs$handle(Operation<Void> original) {
		Events.PacketHandled event = new Events.PacketHandled();
		event.begin();
		try {
			original.call();
		} finally {
			event.end();
			if (event.shouldCommit()) {
				event.packet = packet.type().toString();
				event.commit();
			}
		}
	}
}
