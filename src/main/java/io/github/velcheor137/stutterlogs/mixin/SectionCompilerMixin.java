package io.github.velcheor137.stutterlogs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexSorting;
import io.github.velcheor137.stutterlogs.Events;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SectionCompiler.class)
abstract class SectionCompilerMixin {
	@WrapMethod(method = "compile")
	private SectionCompiler.Results stutterlogs$compile(SectionPos pos, RenderSectionRegion region, VertexSorting sorting, SectionBufferBuilderPack buffers, Operation<SectionCompiler.Results> original) {
		Events.SectionCompile event = new Events.SectionCompile();
		event.begin();
		SectionCompiler.Results results = original.call(pos, region, sorting, buffers);
		event.x = pos.x();
		event.y = pos.y();
		event.z = pos.z();
		event.commit();
		return results;
	}
}
