package com.luneruniverse.minecraft.mod.nbteditor.screens.util;

import java.lang.invoke.MethodType;
import java.util.function.Supplier;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IgnoreCloseScreenPacket;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVDrawableHelper;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.Reflection;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.Version;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

public class FancyConfirmScreen extends ConfirmScreen implements IgnoreCloseScreenPacket {

	// 1.21.11: Screen.init(int, int) public and client is final
	// In older versions, we need to set fields via reflection
	private static final Supplier<Reflection.MethodInvoker> Screen_init_dims =
			Reflection.getOptionalMethod(Screen.class, "method_25426", MethodType.methodType(void.class, int.class, int.class));
	// For older versions where we need to set fields
	private static final Supplier<Reflection.FieldReference> Screen_client =
			Reflection.getOptionalField(Screen.class, "field_22785", "Lnet/minecraft/class_310;");
	private static final Supplier<Reflection.FieldReference> Screen_width =
			Reflection.getOptionalField(Screen.class, "field_22789", "I");
	private static final Supplier<Reflection.FieldReference> Screen_height =
			Reflection.getOptionalField(Screen.class, "field_22790", "I");
	private static final Supplier<Reflection.MethodInvoker> Screen_init =
			Reflection.getOptionalMethod(Screen.class, "method_25426", MethodType.methodType(void.class));

	private Screen parent;
	
	public FancyConfirmScreen(BooleanConsumer callback, Text title, Text message, Text yesTranslated, Text noTranslated) {
		super(callback, title, message, yesTranslated, noTranslated);
		parent = MainUtil.client.currentScreen;
	}
	public FancyConfirmScreen(BooleanConsumer callback, Text title, Text message) {
		super(callback, title, message);
		parent = MainUtil.client.currentScreen;
	}
	
	public FancyConfirmScreen setParent(Screen parent) {
		this.parent = parent;
		return this;
	}
	
	@Override
	protected void init() {
		if (parent != null) {
			Version.newSwitch()
					.range("1.21.11", null, () -> {
						// 1.21.11: Screen.init(int, int) is public
						parent.init(width, height);
					})
					.range(null, "1.21.10", () -> {
						// In older versions, set fields via reflection and call init()
						Screen_client.get().set(parent, client);
						Screen_width.get().set(parent, width);
						Screen_height.get().set(parent, height);
						Screen_init.get().invoke(parent);
					})
					.run();
		}
		super.init();
	}
	
	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		if (parent != null)
			parent.render(matrices, -314, -314, delta);
		
		matrices.push();
		matrices.translate(0.0, 0.0, 500.0);
		MVDrawableHelper.super_render(FancyConfirmScreen.class, this, matrices, mouseX, mouseY, delta);
		MainUtil.renderLogo(matrices);
		matrices.pop();
	}
	public final void method_25394(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		render(matrices, mouseX, mouseY, delta);
	}
	@Override
	public final void render(DrawContext context, int mouseX, int mouseY, float delta) {
		render(MVDrawableHelper.getMatrices(context), mouseX, mouseY, delta);
	}
	
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		if (MainUtil.client.world == null) {
			super.renderBackground(context, mouseX, mouseY, delta);
		} else {
			context.fill(0, 0, width, height, 0xB8000000);
		}
		int cardW = Math.min(width - 32, 360);
		int cardH = Math.min(height - 32, 150);
		int x1 = (width - cardW) / 2;
		int y1 = (height - cardH) / 2;
		int x2 = x1 + cardW;
		int y2 = y1 + cardH;
		context.fill(x1, y1, x2, y2, 0xE8121216);
		context.fill(x1, y1, x2, y1 + 1, 0xFF3E3E4A);
		context.fill(x1, y2 - 1, x2, y2, 0xFF3E3E4A);
		context.fill(x1, y1, x1 + 1, y2, 0xFF3E3E4A);
		context.fill(x2 - 1, y1, x2, y2, 0xFF3E3E4A);
	}
	
}
