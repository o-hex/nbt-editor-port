package com.luneruniverse.minecraft.mod.nbteditor.multiversion;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.util.Identifier;

class MVTexturedButtonWidget_1_20_2 extends ButtonWidget {

	protected final Identifier texture;
	protected final int u;
	protected final int v;
	protected final int hoveredVOffset;
	protected final int textureWidth;
	protected final int textureHeight;

	public MVTexturedButtonWidget_1_20_2(int x, int y, int width, int height, int u, int v, int hoveredVOffset,
			Identifier texture, int textureWidth, int textureHeight, ButtonWidget.PressAction pressAction) {
		super(x, y, width, height, ScreenTexts.EMPTY, pressAction, DEFAULT_NARRATION_SUPPLIER);
		this.textureWidth = textureWidth;
		this.textureHeight = textureHeight;
		this.u = u;
		this.v = v;
		this.hoveredVOffset = hoveredVOffset;
		this.texture = texture;
	}

	@Override
	public void onPress(AbstractInput input) {
		super.onPress(input);
	}

	@Override
	protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
		// 1.21.11: drawIcon called by renderWidget
		int i = this.v;
		if (!isInteractable()) {
			i += hoveredVOffset * 2;
		} else if (isSelected()) {
			i += hoveredVOffset;
		}
		// Draw directly using DrawContext for 1.21.11
		context.drawTexture(RenderPipelines.GUI_TEXTURED, this.texture, getX(), getY(), this.u, i, this.width, this.height, this.textureWidth, this.textureHeight);
	}

	// For older versions that use render(MatrixStack, ...)
	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					DrawContext context = MVDrawableHelper.getDrawContext(matrices);
					if (context != null) {
						super.render(context, mouseX, mouseY, delta);
					}
				})
				.range(null, "1.21.10", () -> MVDrawableHelper.super_render(MVTexturedButtonWidget_1_20_2.class, this, matrices, mouseX, mouseY, delta))
				.run();
	}
	public final void method_25394(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		render(matrices, mouseX, mouseY, delta);
	}
	@Override
	public final void render(DrawContext context, int mouseX, int mouseY, float delta) {
		render(MVDrawableHelper.getMatrices(context), mouseX, mouseY, delta);
	}

}