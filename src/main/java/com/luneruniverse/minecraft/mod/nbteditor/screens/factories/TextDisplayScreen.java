package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalEntity;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVMisc;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValue;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;
import com.luneruniverse.minecraft.mod.nbteditor.screens.widgets.FormattedTextFieldWidget;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.TagNames;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class TextDisplayScreen<L extends LocalNBT> extends LocalEditorScreen<L> {

	public static boolean isSupported(NBTReference<?> ref) {
		LocalNBT nbt = ref.getLocalNBT();
		if (nbt instanceof LocalEntity le)
			return le.getEntityType() == EntityType.TEXT_DISPLAY;
		if (nbt instanceof LocalItem li)
			return li.getEditableItem().getItem() instanceof SpawnEggItem;
		return false;
	}

	private static final Map<String, String> BILLBOARD_MAP = new LinkedHashMap<>();
	private static final Map<String, String> ALIGN_MAP = new LinkedHashMap<>();
	static {
		BILLBOARD_MAP.put("Fixed", "fixed");
		BILLBOARD_MAP.put("Vertical", "vertical");
		BILLBOARD_MAP.put("Horizontal", "horizontal");
		BILLBOARD_MAP.put("Center", "center");

		ALIGN_MAP.put("Center", "center");
		ALIGN_MAP.put("Left", "left");
		ALIGN_MAP.put("Right", "right");
	}

	private static String labelFor(Map<String, String> map, String raw, String fallback) {
		if (raw == null) return fallback;
		for (Map.Entry<String, String> e : map.entrySet()) {
			if (e.getValue().equals(raw)) return e.getKey();
		}
		return fallback;
	}

	private FormattedTextFieldWidget textField;
	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public TextDisplayScreen(NBTReference<L> ref) {
		super(TextInst.of("Text Display"), ref);
		config = new ConfigCategory(TextInst.of("Display Settings"));

		// Ensure spawn egg points to minecraft:text_display
		if (localNBT instanceof LocalItem) {
			NbtCompound tag = readEntityTag();
			if (!"minecraft:text_display".equals(tag.getString("id").orElse(""))) {
				tag.putString("id", "minecraft:text_display");
				writeEntityTag(tag);
			}
		}

		NbtCompound tag = readEntityTag();

		// Toggles
		ConfigValueBoolean shadow = new ConfigValueBoolean(tag.getBoolean("shadow").orElse(false), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean seeThrough = new ConfigValueBoolean(tag.getBoolean("see_through").orElse(false), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean defaultBg = new ConfigValueBoolean(tag.getBoolean("default_background").orElse(false), false, 100, ScreenTexts.ON, ScreenTexts.OFF);

		shadow.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			if (src.getValidValue()) cur.putBoolean("shadow", true);
			else cur.remove("shadow");
			writeEntityTag(cur);
			checkSave();
		});
		seeThrough.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			if (src.getValidValue()) cur.putBoolean("see_through", true);
			else cur.remove("see_through");
			writeEntityTag(cur);
			checkSave();
		});
		defaultBg.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			if (src.getValidValue()) cur.putBoolean("default_background", true);
			else cur.remove("default_background");
			writeEntityTag(cur);
			checkSave();
		});

		// Dropdowns
		ConfigValueDropdown<String> billboard = ConfigValueDropdown.forList(
				labelFor(BILLBOARD_MAP, tag.getString("billboard").orElse(null), "Fixed"),
				"Fixed", List.of("Fixed", "Vertical", "Horizontal", "Center"));
		billboard.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			String val = BILLBOARD_MAP.get(src.getValidValue());
			if ("fixed".equals(val)) cur.remove("billboard");
			else cur.putString("billboard", val);
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueDropdown<String> alignment = ConfigValueDropdown.forList(
				labelFor(ALIGN_MAP, tag.getString("alignment").orElse(null), "Center"),
				"Center", List.of("Center", "Left", "Right"));
		alignment.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			String val = ALIGN_MAP.get(src.getValidValue());
			if ("center".equals(val)) cur.remove("alignment");
			else cur.putString("alignment", val);
			writeEntityTag(cur);
			checkSave();
		});

		// Fields (blank when unset)
		String bgInit = tag.contains("background") ? String.format("#%08X", tag.getInt("background").orElse(0x40000000)) : "";
		ConfigValueText bgHex = new ConfigValueText(200, bgInit, "#40000000 (00=transparent)");
		bgHex.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			NbtCompound cur = readEntityTag();
			if (raw.isEmpty()) {
				cur.remove("background");
				writeEntityTag(cur);
				checkSave();
				return;
			}
			String hex = raw.startsWith("#") ? raw.substring(1) : raw;
			try {
				int argb = (int) Long.parseLong(hex, 16);
				cur.putInt("background", argb);
				writeEntityTag(cur);
				checkSave();
			} catch (NumberFormatException ignored) {}
		});

		ConfigValueNumber<Integer> lineWidth = ConfigValueNumber.forInt(200, 200, 1, 10000);
		lineWidth.setText(tag.contains("line_width") ? String.valueOf(tag.getInt("line_width").orElse(200)) : "");
		lineWidth.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putInt("line_width", src.getValidValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> opacity = ConfigValueNumber.forInt(255, 255, 0, 255);
		opacity.setText(tag.contains("text_opacity") ? String.valueOf(tag.getByte("text_opacity").orElse((byte) -1) & 0xFF) : "");
		opacity.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putByte("text_opacity", (byte) (src.getValidValue() & 0xFF));
			writeEntityTag(cur);
			checkSave();
		});

		float[] initTransform = readTransform(tag); // [scale, tx, ty, tz]
		boolean hasTrans = tag.contains("transformation");

		ConfigValueNumber<Double> scaleField = ConfigValueNumber.forDouble(1.0, 1.0, 0.01, 100.0);
		scaleField.setText(hasTrans ? String.valueOf(initTransform[0]) : "");
		ConfigValueNumber<Double> offX = ConfigValueNumber.forDouble(0.0, 0.0, -64.0, 64.0);
		offX.setText(hasTrans && initTransform[1] != 0.0f ? String.valueOf(initTransform[1]) : "");
		ConfigValueNumber<Double> offY = ConfigValueNumber.forDouble(0.0, 0.0, -64.0, 64.0);
		offY.setText(hasTrans && initTransform[2] != 0.0f ? String.valueOf(initTransform[2]) : "");
		ConfigValueNumber<Double> offZ = ConfigValueNumber.forDouble(0.0, 0.0, -64.0, 64.0);
		offZ.setText(hasTrans && initTransform[3] != 0.0f ? String.valueOf(initTransform[3]) : "");

		Runnable syncTransform = () -> {
			if (updating) return;
			float sc = scaleField.isValueValid() ? scaleField.getValidValue().floatValue() : 1.0f;
			float tx = offX.isValueValid() ? offX.getValidValue().floatValue() : 0.0f;
			float ty = offY.isValueValid() ? offY.getValidValue().floatValue() : 0.0f;
			float tz = offZ.isValueValid() ? offZ.getValidValue().floatValue() : 0.0f;
			NbtCompound cur = readEntityTag();
			writeTransform(cur, sc, tx, ty, tz);
			writeEntityTag(cur);
			checkSave();
		};
		scaleField.addValueListener(src -> syncTransform.run());
		offX.addValueListener(src -> syncTransform.run());
		offY.addValueListener(src -> syncTransform.run());
		offZ.addValueListener(src -> syncTransform.run());

		Runnable refreshUI = () -> {
			updating = true;
			NbtCompound cur = readEntityTag();
			shadow.setValue(cur.getBoolean("shadow").orElse(false));
			seeThrough.setValue(cur.getBoolean("see_through").orElse(false));
			defaultBg.setValue(cur.getBoolean("default_background").orElse(false));
			billboard.setValue(labelFor(BILLBOARD_MAP, cur.getString("billboard").orElse(null), "Fixed"));
			alignment.setValue(labelFor(ALIGN_MAP, cur.getString("alignment").orElse(null), "Center"));
			bgHex.setValue(cur.contains("background") ? String.format("#%08X", cur.getInt("background").orElse(0x40000000)) : "");
			lineWidth.setText(cur.contains("line_width") ? String.valueOf(cur.getInt("line_width").orElse(200)) : "");
			opacity.setText(cur.contains("text_opacity") ? String.valueOf(cur.getByte("text_opacity").orElse((byte) -1) & 0xFF) : "");
			boolean ht = cur.contains("transformation");
			float[] tr = readTransform(cur);
			scaleField.setText(ht ? String.valueOf(tr[0]) : "");
			offX.setText(ht && tr[1] != 0.0f ? String.valueOf(tr[1]) : "");
			offY.setText(ht && tr[2] != 0.0f ? String.valueOf(tr[2]) : "");
			offZ.setText(ht && tr[3] != 0.0f ? String.valueOf(tr[3]) : "");
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actionBar = new ConfigBar();
		actionBar.setConfigurable("reset", new ConfigButton(120, TextInst.of("Reset to Defaults"), btn -> {
			NbtCompound cur = readEntityTag();
			cur.remove("shadow");
			cur.remove("see_through");
			cur.remove("default_background");
			cur.remove("billboard");
			cur.remove("alignment");
			cur.remove("background");
			cur.remove("line_width");
			cur.remove("text_opacity");
			cur.remove("transformation");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		actionBar.setConfigurable("copy_summon", new ConfigButton(110, TextInst.of("Copy /summon"), btn -> {
			String cmd = buildSummonCommand();
			MainUtil.client.keyboard.setClipboard(cmd);
			MainUtil.client.player.sendMessage(TextInst.literal("Copied /summon command to clipboard").formatted(Formatting.GREEN), false);
		}));
		actionBar.setConfigurable("summon_here", new ConfigButton(110, TextInst.of("Summon Here"), btn -> {
			String cmd = buildSummonCommand();
			if (MainUtil.client.player != null && MainUtil.client.player.networkHandler != null)
				MainUtil.client.player.networkHandler.sendChatCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd);
		}));
		config.setConfigurable("actions", actionBar);

		// 2. Toggles
		config.setConfigurable("shadow", new ConfigItem<>(TextInst.of("Text Shadow"), shadow));
		config.setConfigurable("see_through", new ConfigItem<>(TextInst.of("See Through Blocks"), seeThrough));
		config.setConfigurable("default_bg", new ConfigItem<>(TextInst.of("Default Background"), defaultBg));

		// 3. Dropdowns
		config.setConfigurable("billboard", new ConfigItem<>(TextInst.of("Billboard Mode"), billboard));
		config.setConfigurable("alignment", new ConfigItem<>(TextInst.of("Text Alignment"), alignment));

		// 4. Fields with Default buttons
		config.setConfigurable("bg", withDefault("Background (#AARRGGBB)", bgHex, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("background");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("line_width", withDefault("Line Width", lineWidth, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("line_width");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("opacity", withDefault("Text Opacity (0..255)", opacity, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("text_opacity");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("scale", withDefault("Uniform Scale", scaleField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("transformation");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("off_y", withDefault("Offset Y (Height)", offY, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("transformation");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("off_x", withDefault("Offset X", offX, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("transformation");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("off_z", withDefault("Offset Z", offZ, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("transformation");
			writeEntityTag(cur);
			refreshUI.run();
		}));
	}

	private String buildSummonCommand() {
		NbtCompound copy = readEntityTag().copy();
		copy.remove("id");
		return "/summon minecraft:text_display ~ ~1 ~ " + copy.toString();
	}

	private float[] readTransform(NbtCompound tag) {
		float[] out = new float[] { 1.0f, 0.0f, 0.0f, 0.0f };
		NbtCompound tr = tag.getCompound("transformation").orElse(null);
		if (tr == null) return out;
		NbtList sc = tr.getListOrEmpty("scale");
		if (!sc.isEmpty())
			out[0] = sc.getFloat(0).orElse(1.0f);
		NbtList tl = tr.getListOrEmpty("translation");
		if (tl.size() >= 3) {
			out[1] = tl.getFloat(0).orElse(0.0f);
			out[2] = tl.getFloat(1).orElse(0.0f);
			out[3] = tl.getFloat(2).orElse(0.0f);
		}
		return out;
	}

	private void writeTransform(NbtCompound tag, float scale, float tx, float ty, float tz) {
		NbtCompound tr = new NbtCompound();
		NbtList tl = new NbtList();
		tl.add(NbtFloat.of(tx));
		tl.add(NbtFloat.of(ty));
		tl.add(NbtFloat.of(tz));
		NbtList sc = new NbtList();
		sc.add(NbtFloat.of(scale));
		sc.add(NbtFloat.of(scale));
		sc.add(NbtFloat.of(scale));
		NbtList idQuat1 = new NbtList();
		idQuat1.add(NbtFloat.of(0.0f));
		idQuat1.add(NbtFloat.of(0.0f));
		idQuat1.add(NbtFloat.of(0.0f));
		idQuat1.add(NbtFloat.of(1.0f));
		NbtList idQuat2 = new NbtList();
		idQuat2.add(NbtFloat.of(0.0f));
		idQuat2.add(NbtFloat.of(0.0f));
		idQuat2.add(NbtFloat.of(0.0f));
		idQuat2.add(NbtFloat.of(1.0f));
		tr.put("translation", tl);
		tr.put("left_rotation", idQuat1);
		tr.put("scale", sc);
		tr.put("right_rotation", idQuat2);
		tag.put("transformation", tr);
	}

	private <T, V extends ConfigValue<T, V>> ConfigBar withDefault(String label, V field, Runnable onReset) {
		ConfigBar row = new ConfigBar();
		row.setConfigurable("val", new ConfigItem<>(TextInst.of(label), field));
		row.setConfigurable("def", new ConfigButton(60, TextInst.of("Default"), btn -> onReset.run()));
		return row;
	}

	private NbtCompound readEntityTag() {
		if (localNBT instanceof LocalEntity)
			return localNBT.getOrCreateNBT();
		if (localNBT instanceof LocalItem li) {
			NbtCompound nbt = li.getEditableItem().manager$getNbt();
			if (nbt != null)
				return nbt.getCompound(TagNames.ENTITY_TAG).orElse(new NbtCompound()).copy();
		}
		return new NbtCompound();
	}

	private void writeEntityTag(NbtCompound entityTag) {
		if (localNBT instanceof LocalEntity) {
			localNBT.setNBT(entityTag);
			return;
		}
		if (localNBT instanceof LocalItem li) {
			entityTag.putString("id", "minecraft:text_display");
			li.getEditableItem().manager$modifyNbt(nbt -> nbt.put(TagNames.ENTITY_TAG, entityTag));
		}
	}

	private Text readDisplayText() {
		NbtCompound tag = readEntityTag();
		NbtElement elem = tag.get("text");
		return elem == null ? TextInst.of("") : TextInst.fromNbtElement(elem);
	}

	@Override
	protected void initEditor() {
		MVMisc.setKeyboardRepeatEvents(true);

		int availH = Math.max(160, height - 80);
		int editorH = Math.max(110, (availH * 45) / 100);
		textField = FormattedTextFieldWidget.create(textField, 16, 64, width - 32, editorH,
				readDisplayText(), true, Style.EMPTY, text -> {
					NbtCompound tag = readEntityTag();
					if (text.getString().isEmpty())
						tag.remove("text");
					else
						tag.put("text", TextInst.toNbtElement(text));
					writeEntityTag(tag);
					checkSave();
				}).setOverscroll(false).setShadow(true);

		addSelectableChild(textField);

		int panelY = 64 + editorH + 6;
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, panelY, width - 32, Math.max(70, height - panelY - 12), config));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

	@Override
	protected void renderEditor(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		matrices.push();
		matrices.translate(0.0, 0.0, 1.0);
		textField.render(matrices, mouseX, mouseY, delta);
		matrices.pop();
	}

	@Override
	protected FactoryLink<L> getFactoryLink() {
		return null;
	}

	@Override
	public void removed() {
		MVMisc.setKeyboardRepeatEvents(false);
	}

}
