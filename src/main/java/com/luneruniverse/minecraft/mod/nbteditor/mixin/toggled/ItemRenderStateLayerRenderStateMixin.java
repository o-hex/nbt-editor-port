package com.luneruniverse.minecraft.mod.nbteditor.mixin.toggled;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.luneruniverse.minecraft.mod.nbteditor.MC_1_17_Link.ConfigScreen;
import com.luneruniverse.minecraft.mod.nbteditor.MC_1_17_Link.MixinLink;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.ItemRenderState.Glint;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;

// 1.21.11: Rendering system changed to use OrderedRenderCommandQueue with Glint enum
// instead of VertexConsumerProvider wrapping
@Mixin(ItemRenderState.LayerRenderState.class)
public class ItemRenderStateLayerRenderStateMixin {

	@Shadow
	private ItemRenderState.Glint glint;

	// Inject at HEAD to modify glint field before rendering
	@Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V", at = @At("HEAD"))
	private void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, int seed, CallbackInfo info) {
		ItemStack item = com.luneruniverse.minecraft.mod.nbteditor.misc.MixinLink.ITEM_BEING_RENDERED.get(Thread.currentThread());
		if (item == null)
			return;

		// Apply glint fix for block items when conditions are met
		if (item.getItem() instanceof BlockItem &&
				(MixinLink.ENCHANT_GLINT_FIX.contains(item) || ConfigScreen.isEnchantGlintFix())) {
			if (glint == Glint.NONE) {
				glint = Glint.STANDARD;
			}
		}
	}

}
