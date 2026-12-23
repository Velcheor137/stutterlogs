package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuTexture;
import io.github.velcheor137.stutterlogs.GpuProbe;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GlCommandEncoder.class)
abstract class GlCommandEncoderMixin {
	@WrapMethod(method = "writeToBuffer")
	private void stutterlogs$writeBuffer(GpuBufferSlice slice, ByteBuffer data, Operation<Void> original) {
		GpuProbe.time("writeToBuffer", null, data.remaining(), () -> original.call(slice, data));
	}

	@WrapMethod(method = "mapBuffer(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;ZZ)Lcom/mojang/blaze3d/buffers/GpuBuffer$MappedView;")
	private GpuBuffer.MappedView stutterlogs$map(GpuBufferSlice slice, boolean read, boolean write, Operation<GpuBuffer.MappedView> original) {
		return GpuProbe.time("mapBuffer", null, slice.length(), () -> original.call(slice, read, write));
	}

	@WrapMethod(method = "writeToTexture(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/platform/NativeImage;IIIIIIII)V")
	private void stutterlogs$writeTexture(GpuTexture texture, NativeImage image, int mip, int layer, int x, int y, int width, int height, int sourceX, int sourceY, Operation<Void> original) {
		GpuProbe.time("writeToTexture", texture.getLabel(), 4L * width * height, () -> original.call(texture, image, mip, layer, x, y, width, height, sourceX, sourceY));
	}
}
