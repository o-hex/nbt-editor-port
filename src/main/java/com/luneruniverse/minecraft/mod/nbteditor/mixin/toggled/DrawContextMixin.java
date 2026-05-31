package com.luneruniverse.minecraft.mod.nbteditor.mixin.toggled;

import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.gui.DrawContext;

// 1.21.11: DrawContext uses Matrix3x2fStack instead of MatrixStack
// The tooltip rendering has been refactored with lambdas, making injection difficult
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {

	@Shadow
	public abstract Matrix3x2fStack getMatrices();

	@ModifyVariable(method = "scissorContains", at = @At("HEAD"), ordinal = 0)
	private int scissorContainsX(int x) {
		Matrix3x2fStack matrices = getMatrices();
		return x + (int) matrices.m20();
	}

	@ModifyVariable(method = "scissorContains", at = @At("HEAD"), ordinal = 1)
	private int scissorContainsY(int y) {
		Matrix3x2fStack matrices = getMatrices();
		return y + (int) matrices.m21();
	}
}
