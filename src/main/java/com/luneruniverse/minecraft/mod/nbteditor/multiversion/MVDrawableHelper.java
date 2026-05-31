package com.luneruniverse.minecraft.mod.nbteditor.multiversion;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class MVDrawableHelper {
	
	private static final Cache<MatrixStack, DrawContext> drawContexts = CacheBuilder.newBuilder().weakKeys().weakValues().build();
	public static MatrixStack getMatrices(DrawContext context) {
		// 1.21.11: DrawContext.getMatrices() returns Matrix3x2fStack
		// We create a new MatrixStack and associate it with the DrawContext
		MatrixStack matrices = new MatrixStack();
		drawContexts.put(matrices, context);
		return matrices;
	}
	public static DrawContext getDrawContext(MatrixStack matrices) {
		return drawContexts.getIfPresent(matrices);
	}
	
	public static void super_render(Class<?> callerClass, Drawable caller, MatrixStack matrices, int mouseX, int mouseY, float delta) {
		try {
			Class<?> matrixType;
			Object matrixValue;
			if (Version.<Boolean>newSwitch()
					.range("1.20.0", null, true)
					.range(null, "1.19.4", false)
					.get()) {
				matrixType = DrawContext.class;
				matrixValue = getDrawContext(matrices);
			} else {
				matrixType = MatrixStack.class;
				matrixValue = matrices;
			}
			MethodType methodType = MethodType.methodType(void.class, matrixType, int.class, int.class, float.class);
			String methodName = Reflection.getMethodName(Drawable.class, "method_25394", methodType);
			MethodHandles.privateLookupIn(callerClass, MethodHandles.lookup()).findSpecial(callerClass.getSuperclass(),
					methodName, methodType, callerClass).invokeWithArguments(caller, matrixValue, mouseX, mouseY, delta);
		} catch (Throwable e) {
			throw new RuntimeException("Error calling super.render (" + callerClass.getName() + ")", e);
		}
	}
	
	private static final Supplier<Reflection.MethodInvoker> Drawable_render =
			Reflection.getOptionalMethod(Drawable.class, "method_25394", MethodType.methodType(void.class, MatrixStack.class, int.class, int.class, float.class));
	public static void render(Drawable caller, MatrixStack matrices, int mouseX, int mouseY, float delta) {
		Version.newSwitch()
				.range("1.20.0", null, () -> caller.render(MVDrawableHelper.getDrawContext(matrices), mouseX, mouseY, delta))
				.range(null, "1.19.4", () -> Drawable_render.get().invoke(caller, matrices, mouseX, mouseY, delta))
				.run();
	}
	
	public static VertexConsumerProvider.Immediate getVertexConsumerProvider() {
		return MainUtil.client.gameRenderer.buffers.getEntityVertexConsumers();
	}
	
	
	private static final Cache<String, Reflection.MethodInvoker> methodCache = CacheBuilder.newBuilder().build();
	@SuppressWarnings("unchecked")
	private static <R> R call(String method, Class<?> rtype, Class<?>[] ptypes, MatrixStack matrices, Object... args) {
		try {
			DrawContext context;
			MethodType type;
			if (Version.<Boolean>newSwitch()
					.range("1.20.0", null, true)
					.range(null, "1.19.4", false)
					.get()) {
				context = MVDrawableHelper.getDrawContext(matrices);
				type = MethodType.methodType(rtype, ptypes);
			} else {
				context = null;
				type = MethodType.methodType(rtype, MatrixStack.class, ptypes);
				Object[] newArgs = new Object[args.length + 1];
				newArgs[0] = matrices;
				System.arraycopy(args, 0, newArgs, 1, args.length);
				args = newArgs;
			}
			return (R) methodCache.get(method, () -> Reflection.getMethod(DrawContext.class, method, type)).invoke(context, args);
		} catch (ExecutionException | UncheckedExecutionException e) {
			throw new RuntimeException("Error invoking method", e);
		}
	}
	
	
	public static void fill(MatrixStack matrices, int x1, int y1, int x2, int y2, int color) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					getDrawContext(matrices).fill(x1 + offset[0], y1 + offset[1], x2 + offset[0], y2 + offset[1], color);
				})
				.range(null, "1.21.10", () -> {
					call("method_25294", void.class, new Class<?>[] {int.class, int.class, int.class, int.class, int.class}, matrices, x1, y1, x2, y2, color);
				})
				.run();
	}
	
	public static void drawText(MatrixStack matrices, TextRenderer textRenderer, Text text, int x, int y, int color, boolean shadow) {
		if (shadow)
			drawTextWithShadow(matrices, textRenderer, text, x, y, color);
		else
			drawTextWithoutShadow(matrices, textRenderer, text, x, y, color);
	}
	
	/**
	 * Gets the current translation offset from the MatrixStack.
	 * Only returns offset if the MatrixStack has actual transformations applied (from List2D, etc.).
	 */
	private static int[] getTranslationOffset(MatrixStack matrices) {
		// Check MatrixStack for transformations applied via push/translate
		org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
		int offsetX = (int) matrix.m30();
		int offsetY = (int) matrix.m31();

		return new int[] { offsetX, offsetY };
	}

	private static final Supplier<Reflection.MethodInvoker> TextRenderer_draw =
			Reflection.getOptionalMethod(TextRenderer.class, "method_30883", MethodType.methodType(int.class, MatrixStack.class, Text.class, float.class, float.class, int.class));
	public static void drawTextWithoutShadow(MatrixStack matrices, TextRenderer textRenderer, Text text, int x, int y, int color) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					getDrawContext(matrices).drawText(textRenderer, text, x + offset[0], y + offset[1], color, false);
				})
				.range("1.20.0", "1.21.10", () -> getDrawContext(matrices).drawText(textRenderer, text, x, y, color, false))
				.range(null, "1.19.4", () -> TextRenderer_draw.get().invoke(textRenderer, matrices, text, x, y, color))
				.run();
	}

	public static void drawTextWithShadow(MatrixStack matrices, TextRenderer textRenderer, Text text, int x, int y, int color) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// 1.21.11: DrawContext.drawText is the unified method with shadow parameter
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					getDrawContext(matrices).drawText(textRenderer, text, x + offset[0], y + offset[1], color, true);
				})
				.range("1.20.0", "1.21.10", () -> {
					call("method_27535", int.class, new Class<?>[] {TextRenderer.class, Text.class, int.class, int.class, int.class}, matrices, textRenderer, text, x, y, color);
				})
				.range(null, "1.19.4", () -> {
					call("method_27535", void.class, new Class<?>[] {TextRenderer.class, Text.class, int.class, int.class, int.class}, matrices, textRenderer, text, x, y, color);
				})
				.run();
	}

	public static void drawCenteredTextWithShadow(MatrixStack matrices, TextRenderer textRenderer, Text text, int x, int y, int color) {
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// 1.21.11: use drawText with centered x position
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					int textWidth = textRenderer.getWidth(text);
					getDrawContext(matrices).drawText(textRenderer, text, x - textWidth / 2 + offset[0], y + offset[1], color, true);
				})
				.range("1.20.0", "1.21.10", () -> {
					call("method_27534", void.class, new Class<?>[] {TextRenderer.class, Text.class, int.class, int.class, int.class}, matrices, textRenderer, text, x, y, color);
				})
				.range(null, "1.19.4", () -> {
					call("method_27534", void.class, new Class<?>[] {TextRenderer.class, Text.class, int.class, int.class, int.class}, matrices, textRenderer, text, x, y, color);
				})
				.run();
	}
	
	private static final Supplier<Reflection.MethodInvoker> DrawContext_drawTexture =
			Reflection.getOptionalMethod(DrawContext.class, "method_25290", MethodType.methodType(void.class, Identifier.class, int.class, int.class, float.class, float.class, int.class, int.class, int.class, int.class));
	public static void drawTexture(MatrixStack matrices, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
		Version.newSwitch()
				// 1.21.11: use new RenderPipeline-based API
				// DrawContext doesn't use MatrixStack transformations, so we need to apply them manually
				.range("1.21.11", null, () -> {
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					getDrawContext(matrices).drawTexture(RenderPipelines.GUI_TEXTURED, texture, x + offset[0], y + offset[1], (int) u, (int) v, width, height, textureWidth, textureHeight);
				})
				.range("1.20.0", "1.21.10", () -> DrawContext_drawTexture.get().invoke(getDrawContext(matrices), texture, x, y, u, v, width, height, textureWidth, textureHeight))
				.range(null, "1.19.4", () -> {
					call("method_25290", void.class,
							new Class<?>[] {int.class, int.class, float.class, float.class, int.class, int.class, int.class, int.class},
							matrices, x, y, u, v, width, height, textureWidth, textureHeight);
				})
				.run();
	}
	public static void drawTexture(MatrixStack matrices, Identifier texture, int x, int y, float u, float v, int width, int height) {
		drawTexture(matrices, texture, x, y, u, v, width, height, 256, 256);
	}
	
	private static final Supplier<Reflection.MethodInvoker> Screen_renderTooltip_Text =
			Reflection.getOptionalMethod(Screen.class, "method_25424", MethodType.methodType(void.class, MatrixStack.class, Text.class, int.class, int.class));
	public static void renderTooltip(MatrixStack matrices, Text text, int x, int y) {
		Version.newSwitch()
				.range("1.20.0", null, () -> getDrawContext(matrices).drawTooltip(MainUtil.client.textRenderer, text, x, y))
				.range(null, "1.19.4", () -> Screen_renderTooltip_Text.get().invoke(MainUtil.client.currentScreen, matrices, text, x, y))
				.run();
	}
	
	private static final Supplier<Reflection.MethodInvoker> Screen_renderTooltip_List =
			Reflection.getOptionalMethod(Screen.class, "method_25417", MethodType.methodType(void.class, MatrixStack.class, List.class, int.class, int.class));
	public static void renderTooltip(MatrixStack matrices, List<OrderedText> lines, int x, int y) {
		Version.newSwitch()
				.range("1.20.0", null, () -> getDrawContext(matrices).drawOrderedTooltip(MainUtil.client.textRenderer, lines, x, y))
				.range(null, "1.19.4", () -> Screen_renderTooltip_List.get().invoke(MainUtil.client.currentScreen, matrices, lines, x, y))
				.run();
	}
	
	private static final Supplier<Reflection.MethodInvoker> ItemRenderer_renderInGuiWithOverrides_MatrixStack =
			Reflection.getOptionalMethod(ItemRenderer.class, "method_4023", MethodType.methodType(void.class, MatrixStack.class, ItemStack.class, int.class, int.class));
	private static final Supplier<Reflection.MethodInvoker> ItemRenderer_renderGuiItemOverlay_MatrixStack =
			Reflection.getOptionalMethod(ItemRenderer.class, "method_4025", MethodType.methodType(void.class, MatrixStack.class, TextRenderer.class, ItemStack.class, int.class, int.class));
	private static final Supplier<Reflection.MethodInvoker> DrawableHelper_setZOffset =
			Reflection.getOptionalMethod(DrawContext.class, "method_25304", MethodType.methodType(void.class, int.class));
	private static final Supplier<Reflection.FieldReference> ItemRenderer_zOffset =
			Reflection.getOptionalField(ItemRenderer.class, "field_4730", "F");
	private static final Supplier<Reflection.MethodInvoker> ItemRenderer_renderInGuiWithOverrides =
			Reflection.getOptionalMethod(ItemRenderer.class, "method_4023", MethodType.methodType(void.class, ItemStack.class, int.class, int.class));
	private static final Supplier<Reflection.MethodInvoker> ItemRenderer_renderGuiItemOverlay =
			Reflection.getOptionalMethod(ItemRenderer.class, "method_4025", MethodType.methodType(void.class, TextRenderer.class, ItemStack.class, int.class, int.class));
	public static void renderItem(MatrixStack matrices, float zOffset, boolean setScreenZOffset, ItemStack item, int x, int y) {
		renderItemScaled(matrices, zOffset, setScreenZOffset, item, x, y, 1.0f);
	}
	public static void renderItemScaled(MatrixStack matrices, float zOffset, boolean setScreenZOffset, ItemStack item, int x, int y, float scale) {
		ItemRenderer itemRenderer = MainUtil.client.getItemRenderer();
		TextRenderer textRenderer = MainUtil.client.textRenderer;
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					DrawContext context = getDrawContext(matrices);
					if (scale != 1.0f) {
						// Use Matrix3x2fStack for scaling in 1.21.11
						org.joml.Matrix3x2fStack contextMatrices = context.getMatrices();
						contextMatrices.pushMatrix();
						// Translate to position, scale, then translate back to draw at origin
						contextMatrices.translate(x + offset[0], y + offset[1]);
						contextMatrices.scale(scale, scale);
						context.drawItem(item, 0, 0);
						context.drawStackOverlay(textRenderer, item, 0, 0);
						contextMatrices.popMatrix();
					} else {
						context.drawItem(item, x + offset[0], y + offset[1]);
						context.drawStackOverlay(textRenderer, item, x + offset[0], y + offset[1]);
					}
				})
				.range("1.20.0", "1.21.10", () -> {
					DrawContext context = getDrawContext(matrices);
					context.drawItem(item, x, y);
					context.drawStackOverlay(textRenderer, item, x, y);
				})
				.range("1.19.4", "1.19.4", () -> {
					ItemRenderer_renderInGuiWithOverrides_MatrixStack.get().invoke(itemRenderer, matrices, item, x, y);
					ItemRenderer_renderGuiItemOverlay_MatrixStack.get().invoke(itemRenderer, matrices, textRenderer, item, x, y);
				})
				.range(null, "1.19.3", () -> {
					if (setScreenZOffset)
						DrawableHelper_setZOffset.get().invoke(MainUtil.client.currentScreen, (int) zOffset);
					ItemRenderer_zOffset.get().set(itemRenderer, zOffset);
					ItemRenderer_renderInGuiWithOverrides.get().invoke(itemRenderer, item, x, y);
					ItemRenderer_renderGuiItemOverlay.get().invoke(itemRenderer, textRenderer, item, x, y);
					ItemRenderer_zOffset.get().set(itemRenderer, 0.0F);
					if (setScreenZOffset)
						DrawableHelper_setZOffset.get().invoke(MainUtil.client.currentScreen, 0);
				})
				.run();
	}
	
	private static final Supplier<Reflection.MethodInvoker> Screen_renderBackground_MatrixStack =
			Reflection.getOptionalMethod(Screen.class, "method_25420", MethodType.methodType(void.class, MatrixStack.class));
	private static final Supplier<Reflection.MethodInvoker> Screen_renderBackground_DrawContext =
			Reflection.getOptionalMethod(Screen.class, "method_25420", MethodType.methodType(void.class, DrawContext.class));
	public static void renderBackground(Screen screen, MatrixStack matrices) {
		// 1.21.11: renderBackground called automatically by screen rendering system
		// Calling it again causes "Can only blur once per frame" error
		int[] mousePos = MainUtil.getMousePos();
		Version.newSwitch()
				.range("1.21.11", null, () -> {
					// No-op: background is rendered automatically in 1.21.11+
				})
				.range("1.20.5", "1.21.10", () -> {
					if (MainUtil.client.world == null)
						screen.renderBackground(getDrawContext(matrices), mousePos[0], mousePos[1], MVMisc.getTickDelta());
					else
						screen.renderInGameBackground(getDrawContext(matrices));
				})
				.range("1.20.2", "1.20.4", () -> screen.renderBackground(getDrawContext(matrices), mousePos[0], mousePos[1], MVMisc.getTickDelta()))
				.range("1.20.0", "1.20.1", () -> Screen_renderBackground_DrawContext.get().invoke(screen, MVDrawableHelper.getDrawContext(matrices)))
				.range(null, "1.19.4", () -> Screen_renderBackground_MatrixStack.get().invoke(screen, matrices))
				.run();
	}
	
	private static final Supplier<Reflection.MethodInvoker> DrawableHelper_fillGradient =
			Reflection.getOptionalMethod(DrawContext.class, "method_33284", MethodType.methodType(void.class, MatrixStack.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class));
	public static void drawSlotHighlight(MatrixStack matrices, int x, int y, int color) {
		Version.newSwitch()
				// 1.21.11: use simpler fillGradient API
				.range("1.21.11", null, () -> {
					// Extract translation from MatrixStack or DrawContext and apply to coordinates
					int[] offset = getTranslationOffset(matrices);
					getDrawContext(matrices).fillGradient(x + offset[0], y + offset[1], x + offset[0] + 16, y + offset[1] + 16, color, color);
				})
				.range("1.20.0", "1.21.10", () -> DrawableHelper_fillGradient.get().invoke(null, matrices, x, y, x + 16, y + 16, color, color, 0))
				.range(null, "1.19.4", () -> {
					DrawableHelper_fillGradient.get().invoke(null, matrices, x, y, x + 16, y + 16, color, color, 0);
				})
				.run();
	}
	
	private static final Supplier<Reflection.MethodInvoker> RenderSystem_applyModelViewMatrix =
			Reflection.getOptionalMethod(RenderSystem.class, "applyModelViewMatrix", MethodType.methodType(void.class));
	public static void applyModelViewMatrix() {
		Version.newSwitch()
				.range("1.21.2", null, () -> {})
				.range(null, "1.21.1", () -> RenderSystem_applyModelViewMatrix.get().invoke(null))
				.run();
	}
	
	public static void enableScissor(MatrixStack matrices, int x, int y, int width, int height) {
		// 1.21.11: RenderSystem scissor methods removed, use DrawContext methods
		getDrawContext(matrices).enableScissor(x, y, x + width, y + height);
	}
	public static void disableScissor(MatrixStack matrices) {
		getDrawContext(matrices).disableScissor();
	}
	
}
