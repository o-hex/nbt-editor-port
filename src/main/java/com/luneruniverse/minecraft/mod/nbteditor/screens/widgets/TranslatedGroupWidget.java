package com.luneruniverse.minecraft.mod.nbteditor.screens.widgets;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.math.MatrixStack;

public class TranslatedGroupWidget extends GroupWidget {
	
	public static <T extends Drawable & Element> TranslatedGroupWidget forWidget(T widget, double x, double y, double z) {
		TranslatedGroupWidget output = new TranslatedGroupWidget(x, y, z) {
			@Override
			protected void renderPre(MatrixStack matrices, int mouseX, int mouseY, float delta) {
				setFocused(isMultiFocused() ? widget : null);
			}
		};
		output.addWidget(widget);
		return output;
	}
	
	private double x;
	private double y;
	private double z;
	
	public TranslatedGroupWidget(double x, double y, double z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}
	public TranslatedGroupWidget() {
		this(0, 0, 0);
	}
	
	public TranslatedGroupWidget setTranslation(double x, double y, double z) {
		this.x = x;
		this.y = y;
		this.z = z;
		return this;
	}
	
	public TranslatedGroupWidget addTranslation(double x, double y, double z) {
		this.x += x;
		this.y += y;
		this.z += z;
		return this;
	}
	
	@Override
	public final void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		matrices.push();
		matrices.translate(x, y, z);
		mouseX -= (int) x;
		mouseY -= (int) y;
		renderPre(matrices, mouseX, mouseY, delta);
		super.render(matrices, mouseX, mouseY, delta);
		renderPost(matrices, mouseX, mouseY, delta);
		matrices.pop();
	}
	protected void renderPre(MatrixStack matrices, int mouseX, int mouseY, float delta) {}
	protected void renderPost(MatrixStack matrices, int mouseX, int mouseY, float delta) {}
	
	@Override
	public boolean mouseClicked(Click click, boolean handled) {
		Click translatedClick = new Click(click.x() - x, click.y() - y, click.buttonInfo());
		return mouseClickedPre(translatedClick, handled) ||
				super.mouseClicked(translatedClick, handled) ||
				mouseClickedPost(translatedClick, handled);
	}
	protected boolean mouseClickedPre(Click click, boolean handled) {
		return false;
	}
	protected boolean mouseClickedPost(Click click, boolean handled) {
		return false;
	}
	
	@Override
	public boolean mouseReleased(Click click) {
		Click translatedClick = new Click(click.x() - x, click.y() - y, click.buttonInfo());
		return mouseReleasedPre(translatedClick) ||
				super.mouseReleased(translatedClick) ||
				mouseReleasedPost(translatedClick);
	}
	protected boolean mouseReleasedPre(Click click) {
		return false;
	}
	protected boolean mouseReleasedPost(Click click) {
		return false;
	}
	
	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		mouseX -= x;
		mouseY -= y;
		mouseMovedPre(mouseX, mouseY);
		super.mouseMoved(mouseX, mouseY);
		mouseMovedPost(mouseX, mouseY);
	}
	protected void mouseMovedPre(double mouseX, double mouseY) {}
	protected void mouseMovedPost(double mouseX, double mouseY) {}
	
	@Override
	public boolean mouseDragged(Click click, double deltaX, double deltaY) {
		Click translatedClick = new Click(click.x() - x, click.y() - y, click.buttonInfo());
		return mouseDraggedPre(translatedClick, deltaX, deltaY) ||
				super.mouseDragged(translatedClick, deltaX, deltaY) ||
				mouseDraggedPost(translatedClick, deltaX, deltaY);
	}
	protected boolean mouseDraggedPre(Click click, double deltaX, double deltaY) {
		return false;
	}
	protected boolean mouseDraggedPost(Click click, double deltaX, double deltaY) {
		return false;
	}
	
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double xAmount, double yAmount) {
		mouseX -= x;
		mouseY -= y;
		return mouseScrolledPre(mouseX, mouseY, xAmount, yAmount) ||
				super.mouseScrolled(mouseX, mouseY, xAmount, yAmount) ||
				mouseScrolledPost(mouseX, mouseY, xAmount, yAmount);
	}
	protected boolean mouseScrolledPre(double mouseX, double mouseY, double xAmount, double yAmount) {
		return false;
	}
	protected boolean mouseScrolledPost(double mouseX, double mouseY, double xAmount, double yAmount) {
		return false;
	}
	
	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		mouseX -= x;
		mouseY -= y;
		return isMouseOverPre(mouseX, mouseY) ||
				super.isMouseOver(mouseX, mouseY);
	}
	protected boolean isMouseOverPre(double mouseX, double mouseY) {
		return false;
	}
	
}
