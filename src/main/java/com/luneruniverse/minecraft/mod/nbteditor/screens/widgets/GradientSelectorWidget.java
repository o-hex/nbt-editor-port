package com.luneruniverse.minecraft.mod.nbteditor.screens.widgets;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.EditableText;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVDrawable;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVDrawableHelper;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVElement;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVMisc;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVSliderWidget;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.client.gui.Click;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public class GradientSelectorWidget {

	public enum ColorSpace {
		OKLAB("OKLab"),
		RGB("RGB"),
		HSV("HSV");

		private final String label;
		ColorSpace(String label) { this.label = label; }
		public String getLabel() { return label; }
		public ColorSpace next() {
			ColorSpace[] vals = values();
			return vals[(ordinal() + 1) % vals.length];
		}
	}

	public static class Stop {
		public float pos;
		public int rgb;

		public Stop(float pos, int rgb) {
			this.pos = MathHelper.clamp(pos, 0.0f, 1.0f);
			this.rgb = rgb & 0xFFFFFF;
		}
	}

	public static class GradientSpec {
		public final boolean rainbow;
		public final ColorSpace colorSpace;
		public final List<Stop> stops;
		public final float startHue;
		public final float hueStep;
		public final float saturation;
		public final float brightness;

		public GradientSpec(boolean rainbow, ColorSpace colorSpace, List<Stop> stops,
				float startHue, float hueStep, float saturation, float brightness) {
			this.rainbow = rainbow;
			this.colorSpace = colorSpace;
			this.stops = new ArrayList<>();
			for (Stop s : stops)
				this.stops.add(new Stop(s.pos, s.rgb));
			this.stops.sort(Comparator.comparingDouble(s -> s.pos));
			this.startHue = startHue;
			this.hueStep = hueStep;
			this.saturation = saturation;
			this.brightness = brightness;
		}

		public int colorAt(int charIndex, int totalChars) {
			if (rainbow) {
				float hue = ((startHue + charIndex * hueStep) % 360.0f + 360.0f) % 360.0f;
				return Color.HSBtoRGB(hue / 360.0f, saturation, brightness) & 0xFFFFFF;
			}
			float t = totalChars <= 1 ? 0.0f : (float) charIndex / (float) (totalChars - 1);
			return sampleGradient(stops, t, colorSpace);
		}
	}

	// Remember last settings across modal opens
	private static boolean savedRainbow = false;
	private static ColorSpace savedSpace = ColorSpace.OKLAB;
	private static final List<Stop> savedStops = new ArrayList<>(List.of(
			new Stop(0.0f, 0xFF5555),
			new Stop(0.5f, 0xFFAA00),
			new Stop(1.0f, 0x55FFFF)));
	private static float savedStartHue = 0.0f;
	private static float savedHueStep = 15.0f;
	private static float savedSaturation = 0.85f;
	private static float savedBrightness = 1.0f;

	public static int sampleGradient(List<Stop> rawStops, float t, ColorSpace space) {
		if (rawStops.isEmpty()) return 0xFFFFFF;
		if (rawStops.size() == 1) return rawStops.get(0).rgb;
		List<Stop> sorted = new ArrayList<>(rawStops);
		sorted.sort(Comparator.comparingDouble(s -> s.pos));
		t = MathHelper.clamp(t, 0.0f, 1.0f);
		if (t <= sorted.get(0).pos) return sorted.get(0).rgb;
		Stop last = sorted.get(sorted.size() - 1);
		if (t >= last.pos) return last.rgb;

		for (int i = 0; i < sorted.size() - 1; i++) {
			Stop a = sorted.get(i);
			Stop b = sorted.get(i + 1);
			if (t >= a.pos && t <= b.pos) {
				float span = b.pos - a.pos;
				float local = span <= 1e-6f ? 0.0f : (t - a.pos) / span;
				return interpolate(a.rgb, b.rgb, local, space);
			}
		}
		return last.rgb;
	}

	private static int interpolate(int rgbA, int rgbB, float t, ColorSpace space) {
		t = MathHelper.clamp(t, 0.0f, 1.0f);
		int r1 = (rgbA >> 16) & 0xFF, g1 = (rgbA >> 8) & 0xFF, b1 = rgbA & 0xFF;
		int r2 = (rgbB >> 16) & 0xFF, g2 = (rgbB >> 8) & 0xFF, b2 = rgbB & 0xFF;

		if (space == ColorSpace.RGB) {
			int r = Math.round(r1 + (r2 - r1) * t);
			int g = Math.round(g1 + (g2 - g1) * t);
			int b = Math.round(b1 + (b2 - b1) * t);
			return (r << 16) | (g << 8) | b;
		}
		if (space == ColorSpace.HSV) {
			float[] h1 = Color.RGBtoHSB(r1, g1, b1, null);
			float[] h2 = Color.RGBtoHSB(r2, g2, b2, null);
			float dh = h2[0] - h1[0];
			if (dh > 0.5f) dh -= 1.0f;
			if (dh < -0.5f) dh += 1.0f;
			float h = (h1[0] + dh * t + 1.0f) % 1.0f;
			float s = h1[1] + (h2[1] - h1[1]) * t;
			float v = h1[2] + (h2[2] - h1[2]) * t;
			return Color.HSBtoRGB(h, s, v) & 0xFFFFFF;
		}
		// OKLab perceptual interpolation
		double[] lab1 = rgbToOklab(r1 / 255.0, g1 / 255.0, b1 / 255.0);
		double[] lab2 = rgbToOklab(r2 / 255.0, g2 / 255.0, b2 / 255.0);
		return oklabToRgb(
				lab1[0] + (lab2[0] - lab1[0]) * t,
				lab1[1] + (lab2[1] - lab1[1]) * t,
				lab1[2] + (lab2[2] - lab1[2]) * t);
	}

	private static double srgbToLinear(double c) {
		return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
	}
	private static double linearToSrgb(double c) {
		c = MathHelper.clamp(c, 0.0, 1.0);
		return c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055;
	}
	private static double[] rgbToOklab(double sr, double sg, double sb) {
		double r = srgbToLinear(sr), g = srgbToLinear(sg), b = srgbToLinear(sb);
		double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
		double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
		double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
		return new double[] {
				0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
				1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
				0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
		};
	}
	private static int oklabToRgb(double L, double a, double b) {
		double l = L + 0.3963377774 * a + 0.2158037573 * b;
		double m = L - 0.1055613458 * a - 0.0638541728 * b;
		double s = L - 0.0894841775 * a - 1.2914855480 * b;
		l = l * l * l;
		m = m * m * m;
		s = s * s * s;
		int r = (int) Math.round(linearToSrgb(+4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s) * 255.0);
		int g = (int) Math.round(linearToSrgb(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s) * 255.0);
		int bl = (int) Math.round(linearToSrgb(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s) * 255.0);
		return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (bl & 0xFF);
	}

	public static class GradientInput extends GroupWidget implements InputOverlay.Input<GradientSpec> {

		private static final Identifier HUES = IdentifierInst.of("nbteditor", "textures/hues.png");
		private static final int WIDTH = 264;
		private static final int HEIGHT = 236;

		private final String previewSample;
		private int rootX;
		private int rootY;

		private boolean rainbow = savedRainbow;
		private ColorSpace space = savedSpace;
		private final List<Stop> stops = new ArrayList<>();
		private int selectedStop = 0;
		private boolean draggingStop = false;

		private float startHue = savedStartHue;
		private float hueStep = savedHueStep;
		private float saturation = savedSaturation;
		private float brightness = savedBrightness;

		public GradientInput(String sampleText) {
			String clean = sampleText == null ? "" : sampleText.replace("\n", " ").trim();
			if (clean.isEmpty())
				clean = "Sample Gradient Text";
			if (clean.length() > 34)
				clean = clean.substring(0, 34);
			this.previewSample = clean;
			for (Stop s : savedStops)
				this.stops.add(new Stop(s.pos, s.rgb));
			if (this.stops.size() < 2) {
				this.stops.clear();
				this.stops.add(new Stop(0.0f, 0xFF5555));
				this.stops.add(new Stop(1.0f, 0x55FFFF));
			}
		}

		@Override
		public void init(int x, int y) {
			this.rootX = x;
			this.rootY = y;
			rebuild();
		}

		private void rebuild() {
			clearWidgets();
			selectedStop = MathHelper.clamp(selectedStop, 0, stops.size() - 1);

			// Row 1: Mode toggle + Space toggle
			addWidget(MVMisc.newButton(rootX, rootY, 128, 20,
					TextInst.of("Mode: " + (rainbow ? "Rainbow" : "Gradient")), btn -> {
						rainbow = !rainbow;
						rebuild();
					}));

			if (!rainbow) {
				addWidget(MVMisc.newButton(rootX + 132, rootY, 132, 20,
						TextInst.of("Blend: " + space.getLabel()), btn -> {
							space = space.next();
							rebuild();
						}));
			}

			// Row 2: Live Interactive Gradient / Rainbow Bar (y + 24, height 26)
			addWidget(new GradientBar(rootX, rootY + 24, WIDTH, 22));

			if (!rainbow) {
				// Row 3: Stop management buttons (y + 54)
				int btnY = rootY + 54;
				addWidget(MVMisc.newButton(rootX, btnY, 54, 18, TextInst.of("+ Add"), btn -> addStop()));
				addWidget(MVMisc.newButton(rootX + 58, btnY, 54, 18, TextInst.of("- Del"), btn -> removeSelectedStop()));
				addWidget(MVMisc.newButton(rootX + 116, btnY, 54, 18, TextInst.of("Even"), btn -> distributeEvenly()));
				addWidget(MVMisc.newButton(rootX + 174, btnY, 54, 18, TextInst.of("Reverse"), btn -> reverseStops()));
				addWidget(MVMisc.newButton(rootX + 232, btnY, 32, 18, TextInst.of("#" + (selectedStop + 1)), btn -> {
					selectedStop = (selectedStop + 1) % stops.size();
					rebuild();
				}));

				// Row 4: Selected stop position slider (y + 76)
				Stop sel = stops.get(selectedStop);
				addWidget(new MVSliderWidget(rootX, rootY + 76, WIDTH, 18, sel.pos,
						() -> TextInst.of("Stop #" + (selectedStop + 1) + " Position: " + Math.round(sel.pos * 100) + "%"),
						val -> sel.pos = val.floatValue()));

				// Row 5: HSV ColorSelectorWidget for selected stop (y + 98, areaSize 92)
				addWidget(new ColorSelectorWidget(rootX, rootY + 98, 92, sel.rgb, newColor -> {
					sel.rgb = newColor & 0xFFFFFF;
				}));
			} else {
				// Rainbow sliders
				addWidget(new MVSliderWidget(rootX, rootY + 56, WIDTH, 20, startHue / 359.0,
						() -> TextInst.of("Start Hue: " + Math.round(startHue) + "°"),
						val -> startHue = (float) (val * 359.0)) {
					@Override
					protected boolean renderSlider(MatrixStack matrices, int mouseX, int mouseY, float delta) {
						MVDrawableHelper.drawTexture(matrices, HUES, x + 4, y, 0, 0, width - 8, 20, width - 8, 20);
						return true;
					}
				});

				addWidget(new MVSliderWidget(rootX, rootY + 80, WIDTH, 20, (hueStep + 60.0) / 120.0,
						() -> TextInst.of(String.format("Hue Step: %+.1f°/char", hueStep)),
						val -> hueStep = (float) (val * 120.0 - 60.0)));

				addWidget(new MVSliderWidget(rootX, rootY + 104, WIDTH, 20, saturation,
						() -> TextInst.of("Saturation: " + Math.round(saturation * 100) + "%"),
						val -> saturation = val.floatValue()));

				addWidget(new MVSliderWidget(rootX, rootY + 128, WIDTH, 20, brightness,
						() -> TextInst.of("Brightness: " + Math.round(brightness * 100) + "%"),
						val -> brightness = val.floatValue()));
			}

			// Bottom: Live rendered text preview strip (y + 216)
			addWidget(new PreviewStrip(rootX, rootY + HEIGHT - 18, WIDTH, 18));
		}

		private void addStop() {
			stops.sort(Comparator.comparingDouble(s -> s.pos));
			selectedStop = MathHelper.clamp(selectedStop, 0, stops.size() - 1);
			float newPos;
			if (selectedStop < stops.size() - 1)
				newPos = (stops.get(selectedStop).pos + stops.get(selectedStop + 1).pos) * 0.5f;
			else
				newPos = (stops.get(selectedStop - 1).pos + stops.get(selectedStop).pos) * 0.5f;
			int col = sampleGradient(stops, newPos, space);
			Stop added = new Stop(newPos, col);
			stops.add(added);
			stops.sort(Comparator.comparingDouble(s -> s.pos));
			selectedStop = stops.indexOf(added);
			rebuild();
		}

		private void removeSelectedStop() {
			if (stops.size() <= 2) return;
			stops.remove(selectedStop);
			selectedStop = MathHelper.clamp(selectedStop, 0, stops.size() - 1);
			rebuild();
		}

		private void distributeEvenly() {
			stops.sort(Comparator.comparingDouble(s -> s.pos));
			for (int i = 0; i < stops.size(); i++)
				stops.get(i).pos = (float) i / (float) (stops.size() - 1);
			rebuild();
		}

		private void reverseStops() {
			for (Stop s : stops)
				s.pos = 1.0f - s.pos;
			stops.sort(Comparator.comparingDouble(s -> s.pos));
			selectedStop = MathHelper.clamp(stops.size() - 1 - selectedStop, 0, stops.size() - 1);
			rebuild();
		}

		@Override
		public GradientSpec getValue() {
			savedRainbow = rainbow;
			savedSpace = space;
			savedStops.clear();
			for (Stop s : stops)
				savedStops.add(new Stop(s.pos, s.rgb));
			savedStartHue = startHue;
			savedHueStep = hueStep;
			savedSaturation = saturation;
			savedBrightness = brightness;
			return new GradientSpec(rainbow, space, stops, startHue, hueStep, saturation, brightness);
		}

		@Override
		public boolean isValid() {
			return stops.size() >= 2;
		}

		@Override
		public int getWidth() {
			return WIDTH;
		}

		@Override
		public int getHeight() {
			return HEIGHT;
		}

		private class GradientBar implements MVDrawable, MVElement {
			private final int bx, by, bw, bh;

			GradientBar(int x, int y, int w, int h) {
				this.bx = x;
				this.by = y;
				this.bw = w;
				this.bh = h;
			}

			@Override
			public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
				// Border
				MVDrawableHelper.fill(matrices, bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF555566);
				// Live gradient / rainbow columns
				for (int px = 0; px < bw; px++) {
					float t = bw <= 1 ? 0.0f : (float) px / (float) (bw - 1);
					int rgb;
					if (rainbow) {
						float hue = ((startHue + t * previewSample.length() * hueStep) % 360.0f + 360.0f) % 360.0f;
						rgb = Color.HSBtoRGB(hue / 360.0f, saturation, brightness) & 0xFFFFFF;
					} else {
						rgb = sampleGradient(stops, t, space);
					}
					MVDrawableHelper.fill(matrices, bx + px, by, bx + px + 1, by + bh, 0xFF000000 | rgb);
				}
				// Draggable stop handles in Gradient mode
				if (!rainbow) {
					for (int i = 0; i < stops.size(); i++) {
						Stop s = stops.get(i);
						int hx = bx + Math.round(s.pos * (bw - 1));
						int hy = by + bh;
						boolean sel = (i == selectedStop);
						int border = sel ? 0xFFFFFFFF : 0xFF222228;
						// Marker pin below bar
						MVDrawableHelper.fill(matrices, hx - 4, hy - 2, hx + 5, hy + 6, border);
						MVDrawableHelper.fill(matrices, hx - 3, hy - 1, hx + 4, hy + 5, 0xFF000000 | s.rgb);
						if (sel)
							MVDrawableHelper.fill(matrices, hx, by, hx + 1, by + bh, 0xAAFFFFFF);
					}
				}
			}

			@Override
			public boolean mouseClicked(Click click, boolean handled) {
				if (rainbow || click.buttonInfo().button() != GLFW.GLFW_MOUSE_BUTTON_1)
					return false;
				double mx = click.x(), my = click.y();
				if (mx < bx - 6 || mx > bx + bw + 6 || my < by - 2 || my > by + bh + 8)
					return false;

				// Check if clicking an existing stop handle
				int closest = -1;
				double bestDist = 7.0;
				for (int i = 0; i < stops.size(); i++) {
					double hx = bx + stops.get(i).pos * (bw - 1);
					double dist = Math.abs(mx - hx);
					if (dist < bestDist) {
						bestDist = dist;
						closest = i;
					}
				}
				if (closest != -1) {
					selectedStop = closest;
					draggingStop = true;
					rebuild();
					return true;
				}
				// Otherwise add a new stop right where clicked
				float pos = (float) MathHelper.clamp((mx - bx) / (bw - 1), 0.0, 1.0);
				Stop added = new Stop(pos, sampleGradient(stops, pos, space));
				stops.add(added);
				stops.sort(Comparator.comparingDouble(s -> s.pos));
				selectedStop = stops.indexOf(added);
				draggingStop = true;
				rebuild();
				return true;
			}

			@Override
			public boolean mouseDragged(Click click, double deltaX, double deltaY) {
				if (rainbow || !draggingStop || click.buttonInfo().button() != GLFW.GLFW_MOUSE_BUTTON_1)
					return false;
				float pos = (float) MathHelper.clamp((click.x() - bx) / (bw - 1), 0.0, 1.0);
				stops.get(selectedStop).pos = pos;
				return true;
			}

			@Override
			public boolean mouseReleased(Click click) {
				if (draggingStop) {
					draggingStop = false;
					Stop sel = stops.get(selectedStop);
					stops.sort(Comparator.comparingDouble(s -> s.pos));
					selectedStop = stops.indexOf(sel);
					rebuild();
					return true;
				}
				return false;
			}

			@Override
			public boolean isMouseOver(double mouseX, double mouseY) {
				return mouseX >= bx - 6 && mouseX <= bx + bw + 6 && mouseY >= by - 2 && mouseY <= by + bh + 8;
			}
		}

		private class PreviewStrip implements MVDrawable, MVElement {
			private final int px, py, pw, ph;

			PreviewStrip(int x, int y, int w, int h) {
				this.px = x;
				this.py = y;
				this.pw = w;
				this.ph = h;
			}

			@Override
			public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
				MVDrawableHelper.fill(matrices, px, py, px + pw, py + ph, 0xCC101014);
				GradientSpec spec = new GradientSpec(rainbow, space, stops, startHue, hueStep, saturation, brightness);
				EditableText preview = TextInst.literal("");
				int visible = 0;
				for (int i = 0; i < previewSample.length(); i++) {
					if (!Character.isWhitespace(previewSample.charAt(i)))
						visible++;
				}
				int vi = 0;
				for (int i = 0; i < previewSample.length(); i++) {
					char c = previewSample.charAt(i);
					if (Character.isWhitespace(c)) {
						preview.append(TextInst.literal(String.valueOf(c)));
					} else {
						int rgb = spec.colorAt(vi++, Math.max(1, visible));
						preview.append(TextInst.literal(String.valueOf(c)).setStyle(Style.EMPTY.withColor(rgb)));
					}
				}
				int tw = MainUtil.client.textRenderer.getWidth(preview);
				MVDrawableHelper.drawText(matrices, MainUtil.client.textRenderer, (Text) preview,
						px + Math.max(4, (pw - tw) / 2), py + 5, 0xFFFFFFFF, true);
			}

			@Override
			public boolean isMouseOver(double mouseX, double mouseY) {
				return false;
			}
		}

	}

}
