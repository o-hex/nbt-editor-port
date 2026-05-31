package com.luneruniverse.minecraft.mod.nbteditor.screens;

import java.lang.invoke.MethodType;
import java.util.function.Supplier;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.Reflection;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.Version;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

public class OverlayScreen extends OverlaySupportingScreen {

	// 1.21.11: Screen.init() takes (int, int) and client is accessed via getInstance()
	private static final Supplier<Reflection.FieldReference> Screen_client =
			Reflection.getOptionalField(Screen.class, "field_22785", "Lnet/minecraft/class_310;");
	private static final Supplier<Reflection.FieldReference> Screen_width =
			Reflection.getOptionalField(Screen.class, "field_22789", "I");
	private static final Supplier<Reflection.FieldReference> Screen_height =
			Reflection.getOptionalField(Screen.class, "field_22790", "I");
	private static final Supplier<Reflection.MethodInvoker> Screen_init_noArgs =
			Reflection.getOptionalMethod(Screen.class, "method_25426", MethodType.methodType(void.class));
	private static final Supplier<Reflection.MethodInvoker> Screen_init_withSize =
			Reflection.getOptionalMethod(Screen.class, "method_25426", MethodType.methodType(void.class, int.class, int.class));

	public static <T extends Drawable & Element & Selectable> T setOverlayOrScreen(T overlay, double z, boolean restoreParent) {
		if (MainUtil.client.currentScreen instanceof OverlaySupportingScreen screen)
			screen.setOverlay(overlay, z);
		else
			MainUtil.client.setScreen(new OverlayScreen(TextInst.of(overlay.getClass().getName()), overlay, z, restoreParent));
		return overlay;
	}
	public static <T extends Drawable & Element & Selectable> T setOverlayOrScreen(T overlay, boolean restoreParent) {
		return setOverlayOrScreen(overlay, 0, restoreParent);
	}
	
	private Screen parent;
	
	private <T extends Drawable & Element & Selectable> OverlayScreen(Text title, T widget, double z, boolean restoreParent) {
		super(title);
		setOverlay(widget, z);
		if (restoreParent)
			parent = MainUtil.client.currentScreen;
	}
	
	@Override
	public <T extends Drawable & Element> T setOverlay(T overlay, double z) {
		if (overlay == null)
			MainUtil.client.setScreen(parent);
		else
			parent = null;
		return super.setOverlay(overlay, z);
	}
	@Override
	public <T extends Screen> T setOverlayScreen(T overlay, double z) {
		if (overlay == null)
			MainUtil.client.setScreen(parent);
		else
			parent = null;
		return super.setOverlayScreen(overlay, z);
	}
	
	@Override
	protected void init() {
		if (parent != null) {
			Version.newSwitch()
					.range("1.21.11", null, () -> {
						// 1.21.11: Screen.init(int, int) is used directly
						Screen_init_withSize.get().invoke(parent, width, height);
					})
					.range(null, "1.21.10", () -> {
						// In older versions, set fields via reflection and call init()
						Screen_client.get().set(parent, client);
						Screen_width.get().set(parent, width);
						Screen_height.get().set(parent, height);
						Screen_init_noArgs.get().invoke(parent);
					})
					.run();
		}
		super.init();
	}
	
	@Override
	protected void renderMain(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		if (parent != null)
			parent.render(matrices, -314, -314, delta);
	}
	
}
