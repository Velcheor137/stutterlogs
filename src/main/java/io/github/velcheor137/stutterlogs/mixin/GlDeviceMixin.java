package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderSource;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import io.github.velcheor137.stutterlogs.GpuProbe;
import java.nio.ByteBuffer;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GlDevice.class)
abstract class GlDeviceMixin {
	@WrapMethod(method = "compilePipeline")
	private GlRenderPipeline stutterlogs$compile(RenderPipeline pipeline, ShaderSource source, Operation<GlRenderPipeline> original) {
		return GpuProbe.time("compilePipeline", pipeline.getLocation(), 0, () -> original.call(pipeline, source));
	}

	@WrapMethod(method = "createTexture(Ljava/lang/String;ILcom/mojang/blaze3d/textures/TextureFormat;IIII)Lcom/mojang/blaze3d/textures/GpuTexture;")
	private GpuTexture stutterlogs$texture(String label, int usage, TextureFormat format, int width, int height, int layers, int mips, Operation<GpuTexture> original) {
		return GpuProbe.time("createTexture", label, (long) width * height * layers * format.pixelSize(), () -> original.call(label, usage, format, width, height, layers, mips));
	}

	@WrapMethod(method = "createBuffer(Ljava/util/function/Supplier;IJ)Lcom/mojang/blaze3d/buffers/GpuBuffer;")
	private GpuBuffer stutterlogs$buffer(Supplier<String> label, int usage, long size, Operation<GpuBuffer> original) {
		return GpuProbe.time("createBuffer", null, size, () -> original.call(label, usage, size));
	}

	@WrapMethod(method = "createBuffer(Ljava/util/function/Supplier;ILjava/nio/ByteBuffer;)Lcom/mojang/blaze3d/buffers/GpuBuffer;")
	private GpuBuffer stutterlogs$buffer(Supplier<String> label, int usage, ByteBuffer data, Operation<GpuBuffer> original) {
		return GpuProbe.time("createBuffer", null, data.remaining(), () -> original.call(label, usage, data));
	}
}
