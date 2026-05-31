package com.luneruniverse.minecraft.mod.nbteditor.multiversion;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

public class MVButtonWidget extends PressableWidget {

	@FunctionalInterface
	public interface PressAction {
		public void onPress(MVButtonWidget button);
	}

	private final PressAction onPress;
	private final MVTooltip tooltip;

	public MVButtonWidget(int x, int y, int width, int height, Text text, PressAction onPress, MVTooltip tooltip) {
		super(x, y, width, height, text);
		this.onPress = onPress;
		this.tooltip = tooltip;
		if (tooltip != null) {
			Version.newSwitch()
					.range("1.19.3", null, () -> setTooltip(tooltip.toNewTooltip()))
					.range(null, "1.19.2", () -> {})
					.run();
		}
	}
	public MVButtonWidget(int x, int y, int width, int height, Text text, PressAction onPress) {
		this(x, y, width, height, text, onPress, null);
	}

	@Override
	public void onPress(AbstractInput input) {
		onPress.onPress(this);
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		appendDefaultNarrations(builder);
	}

	@Override
	protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		// 1.21.11: drawIcon is abstract
		// Draw the button background
		drawButton(context);

		// Draw the label text centered on the button
		net.minecraft.client.font.TextRenderer textRenderer = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
		int textColor = this.active ? 0xFFFFFFFF : 0xFFA0A0A0;
		int textX = getX() + getWidth() / 2;
		int textY = getY() + (getHeight() - 8) / 2;
		context.drawCenteredTextWithShadow(textRenderer, getMessage(), textX, textY, textColor);
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// 1.21.11: apply MatrixStack translation to DrawContext's Matrix3x2fStack
					DrawContext context = MVDrawableHelper.getDrawContext(matrices);
					if (context != null) {
						org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
						float offsetX = matrix.m30();
						float offsetY = matrix.m31();

						org.joml.Matrix3x2fStack contextMatrices = context.getMatrices();
						contextMatrices.pushMatrix();
						contextMatrices.translate(offsetX, offsetY);
						try {
							// Call parent render with the DrawContext (which now has the translation)
							super.render(context, mouseX, mouseY, delta);
						} finally {
							contextMatrices.popMatrix();
						}

						// Call renderButton for subclasses that override it (e.g., ConfigValueDropdown)
						// This is called AFTER popping the DrawContext translation, so MVDrawableHelper
						// methods can apply translation from MatrixStack without double-translating
						renderButton(matrices, mouseX, mouseY, delta);
					}
				})
				.range(null, "1.21.10", () -> MVDrawableHelper.super_render(MVButtonWidget.class, this, matrices, mouseX, mouseY, delta))
				.run();
	}
	public final void method_25394(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		render(matrices, mouseX, mouseY, delta);
	}
	@Override
	public final void render(DrawContext context, int mouseX, int mouseY, float delta) {
		render(MVDrawableHelper.getMatrices(context), mouseX, mouseY, delta);
	}

	public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// 1.21.11: button already rendered by super.render() -> renderWidget() -> drawIcon()
					// This method is called after super.render() to allow subclasses to add custom rendering
					// (e.g., ConfigValueDropdown adds dropdown options)
					// Base implementation is a no-op - subclasses override to add their rendering
				})
				.range("1.20.0", "1.21.10", () -> super_renderButton("method_48579", matrices, mouseX, mouseY, delta))
				.range("1.19.4", "1.19.4", () -> super_renderButton("method_48579", matrices, mouseX, mouseY, delta))
				.range("1.19.3", "1.19.3", () -> super_renderButton("method_25359", matrices, mouseX, mouseY, delta))
				.range(null, "1.19.2", () -> {
					super_renderButton("method_25359", matrices, mouseX, mouseY, delta);
					if (hovered)
						method_25352(matrices, mouseX, mouseY);
				})
				.run();
	}
	// renderWidget is final in 1.21.11 - provide this for compatibility
	public final void method_48579(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		renderButton(matrices, mouseX, mouseY, delta);
	}
	public final void method_25359(MatrixStack matrices, int mouseX, int mouseY, float delta) { // renderButton <= 1.19.3
		renderButton(matrices, mouseX, mouseY, delta);
	}
	private void super_renderButton(String intermediary, MatrixStack matrices, int mouseX, int mouseY, float delta) {
		try {
			MethodHandles.lookup().findSpecial(ClickableWidget.class, intermediary,
					MethodType.methodType(void.class, MatrixStack.class, int.class, int.class, float.class),
					MVButtonWidget.class).invoke(this, matrices, mouseX, mouseY, delta);
		} catch (Throwable e) {
			throw new RuntimeException("Error calling super.renderButton (" + intermediary + ")", e);
		}
	}

	public void method_25352(MatrixStack matrices, int mouseX, int mouseY) { // renderTooltip
		if (tooltip != null)
			tooltip.render(matrices, mouseX, mouseY);
	}

}
